package com.semgravio.admin.aiplatform.infrastructure;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingAdjustParamCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingBalanceAdjustCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingGrantCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingManualTopupCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingReselectSourceCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingActionResponse;

/**
 * aiplatform 账户运营（赠送/手动充值录入/余额调整/扣减源调整/计费运营参数调整）的 wire 契约测试（对接
 * aiplatform #535 计费⑤／ADR-0047，父 spec #137 阶段 7——issue #144；字段级口径＝#660 成稿评论第 3 节＋
 * 运行实例 swagger {@code /v3/api-docs} 2026-12-01 实读，信封形态与错误族经同日 live 真链冒烟实查）。
 *
 * <p>五端点全 {@code POST}，路径逐字镜像 provider {@code /api/backoffice/billing/**}。契约事实：</p>
 * <ul>
 *   <li>五端点均包 {@code ApiResponse<T>} 信封（成功 {@code code=200}、{@code message=Success}），按信封
 *       反序列化取 {@code .data()}：四个账务动作（赠送/手动充值录入/余额调整/扣减源调整）回执同形＝
 *       <strong>动作回执六件</strong>（provider {@code BackofficeActionView}）；计费运营参数调整口回执
 *       {@code ApiResponse<Void>}（data null——信封即回执，无回读面）。</li>
 *   <li>动作回执六件：{@code actionId}（留痕行 id）＋{@code actionType}（Integer code：1=赠送 2=手动充值
 *       3=余额调整 4=扣减源调整）＋{@code actionTypeName}（中文名随行）＋{@code entryId}（流水行）＋
 *       {@code poolId}（池）＋{@code balanceAfter}（动作后余额，分——余额可负）。四个锚点/余额为装箱 Long，
 *       provider 出 JSON string；扣减源调整不动账——后三件 null。</li>
 *   <li>赠送命令体（4 件）{@code {accountId, projectId, amountFen, note}}：目标账户与项目<strong>恰选其一</strong>
 *       （双缺省/双给 400 BILL_001），向项目池入账即选定该项目扣减源；amountFen 缺省 null 在场、provider
 *       视 0 判 400 BILL_002。</li>
 *   <li>手动充值命令体（6 件）{@code {accountId, projectId, receivedAmountFen, receivedAt, evidence, note}}：
 *       凭证三字段（实到金额/到账时间/依据）必填，任一缺失 400 BILL_021；{@code receivedAt} Instant 出站
 *       ISO-8601（UTC 带 Z）；note 缺省 null 在场（provider 落缺省备注「对公转账手动充值」）。</li>
 *   <li>余额调整命令体（4 件）{@code {accountId, projectId, delta, reason}}：目标池须已存在（404 BILL_022
 *       ——调整不是入账）；delta 非零带符号（正＝补入/返还、负＝追回，缺省或 0 400 BILL_003）；reason 必填
 *       （400 BILL_005）。</li>
 *   <li>扣减源调整命令体（2 件）{@code {source, accountId}}，寻址 {@code projects/{projectId}}（Long 路径
 *       参数）：source Integer code 1=账户余额 2=项目余额（缺失/未知 400 BILL_024），选账户余额须带账户
 *       定格 accountId（400 BILL_009）。</li>
 *   <li>计费运营参数命令体（1 件）{@code {value}}，寻址 {@code params/{paramKey}}（字符串透传不预校验）：
 *       键不存在 404 BILL_015、值缺省/非正 400 BILL_016。</li>
 *   <li>出站序列化口径：Long → JSON string（生产 mapper 口径，provider 默认可回读）、Instant → ISO-8601、
 *       BigDecimal → 明文小数（WRITE_BIGDECIMAL_AS_PLAIN）、Integer → JSON number；null 肢照常序列化在场
 *       （可空肢一律装箱，不臆造默认值）。</li>
 *   <li>错误透传（BILL 域码 8×1000＋序号）：BILL_001→8001、002→8002、003→8003、005→8005、006→8006
 *       （备注/原因超长至多 500 字——上游源码实有、swagger 端点错误清单漏列，live 冒烟实查可达）、
 *       009→8009、015→8015（404）、016→8016、021→8021、022→8022（404）、024→8024、028→8028（400，
 *       缺操作者头）——fail-fast 原样透传，admin 不映射不翻译。</li>
 *   <li>操作者不在命令体：经框架 {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传出站落痕；
 *       平台 #754 起五写口两头必填，缺任一 400 BILL_028→8028 由 provider 裁决原样透传（admin 不前置拦截）。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire 反序列化
 * ——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP
 * 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformBillingClientContractTest {

    /** 入账账户（TSID 十进制串——provider 侧 Long）：账户池目标代表面。 */
    private static final long ACCOUNT_ID = 3869300001000101L;

    /** 入账/调整项目（TSID 十进制串——provider 侧 Long）：项目池目标代表面。 */
    private static final long PROJECT_ID = 3869300001000202L;

    /**
     * aiplatform POST /api/backoffice/billing/grant 的真实成功响应形状：动作回执六件——留痕行锚点
     * actionId＋动作种类码/名（1=赠送）＋流水行锚点 entryId＋池锚点 poolId＋动作后池余额 balanceAfter
     * （分）。四个锚点/余额为装箱 Long，provider 出 JSON string（cartisan-web 全局 Long→ToStringSerializer）；
     * 成功信封 code=200（cartisan ApiResponse.ok 取 SUCCESS.httpStatus）。
     */
    private static final String GRANT_RECEIPT_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": {
                "actionId": "3869300001111111",
                "actionType": 1,
                "actionTypeName": "赠送",
                "entryId": "3869300002222222",
                "poolId": "3869300003333333",
                "balanceAfter": "10000"
              },
              "requestId": "req-bl1a2b3",
              "errors": null
            }
            """;

    @Test
    void given_accountGrant_when_grant_then_wireUrlAndBodyMirrorProviderContract() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                GRANT_RECEIPT_ENVELOPE, wireUrl, wireBody);

        appService.grant(ACCOUNT_ID, new AiplatformBillingGrantCommand(10000L, "演示赠送"));

        // 出站 wire 形状逐字镜像 provider 契约：POST /api/backoffice/billing/grant，命令体
        // {accountId, projectId, amountFen, note} 四字段——逐字镜像 GrantCommand（字段序同 swagger）；
        // Long 出站 JSON string（生产 mapper 口径，provider 默认可回读）、未选目标肢 null 在场
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/billing/grant");
        assertThat(wireBody[0]).isEqualTo(
                "{\"accountId\":\"3869300001000101\",\"projectId\":null,\"amountFen\":\"10000\",\"note\":\"演示赠送\"}");
    }

    @Test
    void given_userPathAccount_when_grant_then_accountSingleTargetAndProjectLimbNull() {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                GRANT_RECEIPT_ENVELOPE, new String[1], wireBody);

        // 用户路径单目标：出站 accountId 取自路径、projectId 恒 null（原项目池混合入口已删除）
        appService.grant(ACCOUNT_ID, new AiplatformBillingGrantCommand(10000L, "客户个人预充"));

        assertThat(wireBody[0]).isEqualTo(
                "{\"accountId\":\"3869300001000101\",\"projectId\":null,\"amountFen\":\"10000\",\"note\":\"客户个人预充\"}");
    }

    @Test
    void given_grantWithDefaultedLimbs_when_grant_then_nullsSerializedPresentNotCoerced() {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                GRANT_RECEIPT_ENVELOPE, new String[1], wireBody);

        // 金额与备注缺省：null 出站在场而非缺省/0/空串——amountFen 缺省由 provider 视 0 判 400
        // BILL_002（原生 long 会把缺省伪造成显式 0）、note 缺省＝无备注（不臆造空串）
        appService.grant(ACCOUNT_ID, new AiplatformBillingGrantCommand(null, null));

        assertThat(wireBody[0]).isEqualTo(
                "{\"accountId\":\"3869300001000101\",\"projectId\":null,\"amountFen\":null,\"note\":null}");
    }

    @Test
    void given_grantReceiptEnvelope_when_grant_then_sixFieldReceiptBound() {
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                GRANT_RECEIPT_ENVELOPE, new String[1], new String[1]);

        AiplatformBillingActionResponse receipt = appService.grant(
                ACCOUNT_ID, new AiplatformBillingGrantCommand(10000L, null));

        // 信封正确拆开——证明 BILLING_ACTION_TYPEREF 按 ApiResponse<BackofficeActionView> 反序列化；
        // 回执六件逐字段直通（四个装箱 Long 自 JSON string 回读——provider 全局 Long→String）
        assertThat(receipt.actionId()).isEqualTo(3869300001111111L);
        assertThat(receipt.actionType()).isEqualTo(1);
        assertThat(receipt.actionTypeName()).isEqualTo("赠送");
        assertThat(receipt.entryId()).isEqualTo(3869300002222222L);
        assertThat(receipt.poolId()).isEqualTo(3869300003333333L);
        assertThat(receipt.balanceAfter()).isEqualTo(10000L);
    }

    // ========== 手动充值录入（POST /billing/manual-topups：凭证三字段＋入账肢体——回执同赠送口）==========

    /**
     * aiplatform POST /api/backoffice/billing/manual-topups 的真实成功响应形状：动作种类 2=手动充值，
     * 余五件与赠送口回执同形（账户池入账 500 元后余额 500000 分）。
     */
    private static final String MANUAL_TOPUP_RECEIPT_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": {
                "actionId": "3869300004444444",
                "actionType": 2,
                "actionTypeName": "手动充值",
                "entryId": "3869300005555555",
                "poolId": "3869300003333333",
                "balanceAfter": "500000"
              },
              "requestId": "req-bl3c4d",
              "errors": null
            }
            """;

    @Test
    void given_manualTopupWithVoucher_when_recordManualTopup_then_wireUrlAndBodyMirrorProviderContract() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                MANUAL_TOPUP_RECEIPT_ENVELOPE, wireUrl, wireBody);

        appService.recordManualTopup(ACCOUNT_ID, new AiplatformBillingManualTopupCommand(
                500000L, Instant.parse("2026-11-15T09:30:00Z"),
                "银行回单 HX20261115001", null));

        // 出站 wire 形状逐字镜像 provider 契约：POST /api/backoffice/billing/manual-topups，命令体
        // {accountId, projectId, receivedAmountFen, receivedAt, evidence, note} 六字段——逐字镜像
        // ManualTopupCommand（字段序同 swagger）；receivedAt Instant 出站 ISO-8601（UTC 带 Z——生产
        // mapper WRITE_DATES_AS_TIMESTAMPS 关，同单价改价 effectiveFrom）；note 缺省 null 在场
        // （provider 落缺省备注「对公转账手动充值」，BFF 不代填）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/billing/manual-topups");
        assertThat(wireBody[0]).isEqualTo("{\"accountId\":\"3869300001000101\",\"projectId\":null,"
                + "\"receivedAmountFen\":\"500000\",\"receivedAt\":\"2026-11-15T09:30:00Z\","
                + "\"evidence\":\"银行回单 HX20261115001\",\"note\":null}");
    }

    @Test
    void given_manualTopupReceiptEnvelope_when_recordManualTopup_then_receiptBoundWithTopupActionType() {
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                MANUAL_TOPUP_RECEIPT_ENVELOPE, new String[1], new String[1]);

        AiplatformBillingActionResponse receipt = appService.recordManualTopup(
                ACCOUNT_ID, new AiplatformBillingManualTopupCommand(500000L,
                        Instant.parse("2026-11-15T09:30:00Z"), "银行回单 HX20261115001", null));

        // 回执六件逐字段直通：动作种类 2=手动充值＋中文名随行（同一 BILLING_ACTION_TYPEREF 四写口共用）
        assertThat(receipt.actionId()).isEqualTo(3869300004444444L);
        assertThat(receipt.actionType()).isEqualTo(2);
        assertThat(receipt.actionTypeName()).isEqualTo("手动充值");
        assertThat(receipt.entryId()).isEqualTo(3869300005555555L);
        assertThat(receipt.poolId()).isEqualTo(3869300003333333L);
        assertThat(receipt.balanceAfter()).isEqualTo(500000L);
    }

    // ========== 余额调整（POST /billing/adjustments：带符号调整额＋原因必填——目标池须已存在）==========

    /**
     * aiplatform POST /api/backoffice/billing/adjustments 的真实成功响应形状：动作种类 3=余额调整，
     * 追回后池余额为负（余额可为负），余五件与赠送口回执同形。
     */
    private static final String ADJUST_RECEIPT_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": {
                "actionId": "3869300006666666",
                "actionType": 3,
                "actionTypeName": "余额调整",
                "entryId": "3869300007777777",
                "poolId": "3869300003333333",
                "balanceAfter": "-500"
              },
              "requestId": "req-bl5e6f",
              "errors": null
            }
            """;

    @Test
    void given_signedDeltaAdjust_when_adjustBalance_then_wireUrlAndBodyMirrorProviderContract() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                ADJUST_RECEIPT_ENVELOPE, wireUrl, wireBody);

        // 账户池追回（负号带符号——正＝补入/返还、负＝追回，符号语义归 provider，BFF 原样出站）
        appService.adjustBalance(ACCOUNT_ID, new AiplatformBillingBalanceAdjustCommand(
                -3000L, "平台故障退款返还：多扣部分追回"));

        // 出站 wire 形状逐字镜像 provider 契约：POST /api/backoffice/billing/adjustments，命令体
        // {accountId, projectId, delta, reason} 四字段——逐字镜像 BalanceAdjustCommand（字段序同
        // swagger）；用户路径 accountId 单目标（projectId 恒 null）；delta Long 带符号出站 JSON string
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/billing/adjustments");
        assertThat(wireBody[0]).isEqualTo("{\"accountId\":\"3869300001000101\",\"projectId\":null,"
                + "\"delta\":\"-3000\",\"reason\":\"平台故障退款返还：多扣部分追回\"}");
    }

    @Test
    void given_adjustReceiptEnvelope_when_adjustBalance_then_receiptBoundWithNegativeBalance() {
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                ADJUST_RECEIPT_ENVELOPE, new String[1], new String[1]);

        AiplatformBillingActionResponse receipt = appService.adjustBalance(ACCOUNT_ID, new AiplatformBillingBalanceAdjustCommand(
                -3000L, "平台故障退款返还：多扣部分追回"));

        // 回执六件逐字段直通：动作种类 3=余额调整；balanceAfter 负值自 JSON string 回读不截断
        assertThat(receipt.actionId()).isEqualTo(3869300006666666L);
        assertThat(receipt.actionType()).isEqualTo(3);
        assertThat(receipt.actionTypeName()).isEqualTo("余额调整");
        assertThat(receipt.entryId()).isEqualTo(3869300007777777L);
        assertThat(receipt.poolId()).isEqualTo(3869300003333333L);
        assertThat(receipt.balanceAfter()).isEqualTo(-500L);
    }

    @Test
    void given_adjustWithDefaultedDelta_when_adjustBalance_then_deltaNullSerializedPresent() {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                ADJUST_RECEIPT_ENVELOPE, new String[1], wireBody);

        // 调整额缺省：null 出站在场——provider 视 0 判 400 BILL_003（原生 long 会把缺省伪造成显式 0）
        appService.adjustBalance(ACCOUNT_ID, new AiplatformBillingBalanceAdjustCommand(null, "纠错"));

        assertThat(wireBody[0]).isEqualTo(
                "{\"accountId\":\"3869300001000101\",\"projectId\":null,\"delta\":null,\"reason\":\"纠错\"}");
    }

    // ========== 扣减源调整（POST /billing/projects/{projectId}/deduction-source：不动账——回执后三件 null）==========

    /**
     * aiplatform POST /api/backoffice/billing/projects/{projectId}/deduction-source 的真实成功响应形状：
     * 动作种类 4=扣减源调整；源调整不动账——流水行/池/余额三件如实 null（回执只带回留痕行锚点）。
     */
    private static final String SOURCE_RESELECT_RECEIPT_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": {
                "actionId": "3869300008888888",
                "actionType": 4,
                "actionTypeName": "扣减源调整",
                "entryId": null,
                "poolId": null,
                "balanceAfter": null
              },
              "requestId": "req-bl7g8h",
              "errors": null
            }
            """;

    @Test
    void given_projectSourceReselect_when_reselectDeductionSource_then_wireUrlAndBodyMirrorProviderContract() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                SOURCE_RESELECT_RECEIPT_ENVELOPE, wireUrl, wireBody);

        // 改选「项目余额」（source=2——项目源忽略 accountId 肢）
        appService.reselectDeductionSource(PROJECT_ID, new AiplatformBillingReselectSourceCommand(2, null));

        // 出站 wire 形状逐字镜像 provider 契约：POST /api/backoffice/billing/projects/{projectId}/
        // deduction-source（projectId Long 路径参数直接拼入 URL），命令体 {source, accountId} 两字段
        // ——逐字镜像 ReselectSourceCommand（字段序同 swagger）；source Integer code 出站 JSON number
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/billing/projects/3869300001000202/deduction-source");
        assertThat(wireBody[0]).isEqualTo("{\"source\":2,\"accountId\":null}");
    }

    @Test
    void given_accountSourceReselect_when_reselectDeductionSource_then_accountPinCarriedOnWire() {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                SOURCE_RESELECT_RECEIPT_ENVELOPE, new String[1], wireBody);

        // 改选「账户余额」（source=1）须带账户定格 accountId——缺失由 provider 判 400 BILL_009
        appService.reselectDeductionSource(PROJECT_ID, new AiplatformBillingReselectSourceCommand(1, ACCOUNT_ID));

        assertThat(wireBody[0]).isEqualTo("{\"source\":1,\"accountId\":\"3869300001000101\"}");
    }

    @Test
    void given_sourceReselectReceiptEnvelope_when_reselectDeductionSource_then_threeAccountingAnchorsNull() {
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                SOURCE_RESELECT_RECEIPT_ENVELOPE, new String[1], new String[1]);

        AiplatformBillingActionResponse receipt = appService.reselectDeductionSource(
                PROJECT_ID, new AiplatformBillingReselectSourceCommand(2, null));

        // 回执六件逐字段直通：动作种类 4=扣减源调整；源调整不动账——流水/池/余额三件如实 null
        // （四个 Long 装箱不可原生——原生类型会把 null 回读成 0 伪装成「余额为 0」）
        assertThat(receipt.actionId()).isEqualTo(3869300008888888L);
        assertThat(receipt.actionType()).isEqualTo(4);
        assertThat(receipt.actionTypeName()).isEqualTo("扣减源调整");
        assertThat(receipt.entryId()).isNull();
        assertThat(receipt.poolId()).isNull();
        assertThat(receipt.balanceAfter()).isNull();
    }

    // ========== 计费运营参数调整（POST /billing/params/{paramKey}：回执 data null——信封即回执）==========

    /**
     * aiplatform POST /api/backoffice/billing/params/{paramKey} 的真实成功响应形状：
     * {@code ApiResponse<Void>}（data null——参数行 UPDATE 自带操作者留痕，非 append-only，无回读面）。
     */
    private static final String PARAM_VOID_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": null,
              "requestId": "req-bl9i0j",
              "errors": null
            }
            """;

    @Test
    void given_conversionRateAdjust_when_adjustParam_then_wireUrlAndBodyMirrorProviderContract() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                PARAM_VOID_ENVELOPE, wireUrl, wireBody);

        // 全局折算率调为 1.25（开发库种子键 conversion_rate、初值 1）
        appService.adjustParam("conversion_rate", new AiplatformBillingAdjustParamCommand(new BigDecimal("1.25")));

        // 出站 wire 形状逐字镜像 provider 契约：POST /api/backoffice/billing/params/{paramKey}（paramKey
        // 字符串路径参数透传不预校验），命令体 {value} 单字段——逐字镜像 AdjustParamCommand；value
        // BigDecimal 出站 JSON 明文小数（生产 mapper WRITE_BIGDECIMAL_AS_PLAIN，同单价改价 unitPrice）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/billing/params/conversion_rate");
        assertThat(wireBody[0]).isEqualTo("{\"value\":1.25}");
    }

    @Test
    void given_tinyParamValue_when_adjustParam_then_bigDecimalSerializedPlainNotScientific() {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                PARAM_VOID_ENVELOPE, new String[1], wireBody);

        // 折算率无量纲、可取极小正数：1E-6 不落科学计数（Spring Boot 默认 mapper 会出 1.0E-6）
        appService.adjustParam("conversion_rate",
                new AiplatformBillingAdjustParamCommand(new BigDecimal("0.000001")));

        assertThat(wireBody[0]).isEqualTo("{\"value\":0.000001}");
    }

    @Test
    void given_paramVoidEnvelope_when_adjustParam_then_voidReceiptBoundWithoutException() {
        var appService = AiplatformWireTestSupport.billingAppServiceWithStubTransport(
                PARAM_VOID_ENVELOPE, new String[1], new String[1]);

        // 回执＝ApiResponse<Void>（data null——信封即回执）：BILLING_VOID_TYPEREF 按信封反序列化、
        // 不对 data 造回执体
        assertThatCode(() -> appService.adjustParam("conversion_rate",
                new AiplatformBillingAdjustParamCommand(new BigDecimal("1.25"))))
                .doesNotThrowAnyException();
    }

    // ========== 错误族透传（BILL 域码 8：BILL_nnn→8nnn 数字业务码，不映射）==========

    /** 入账目标非法：HTTP 400 + 信封 code=8001（BILL_001——账户与项目双缺省/双给）。 */
    private static final String BILL_001_ERROR_ENVELOPE = """
            {
              "code": 8001,
              "message": "入账目标非法（账户与项目恰选其一）",
              "data": null,
              "requestId": "req-bl4d5e",
              "errors": null
            }
            """;

    /** 入账金额无效：HTTP 400 + 信封 code=8002（BILL_002——金额缺省〔provider 视 0〕或非正）。 */
    private static final String BILL_002_ERROR_ENVELOPE = """
            {
              "code": 8002,
              "message": "入账金额无效（须为正整数，单位分）",
              "data": null,
              "requestId": "req-bl7g8h",
              "errors": null
            }
            """;

    /** 流水备注超长：HTTP 400 + 信封 code=8006（BILL_006——上游源码实有，swagger 端点错误清单漏列）。 */
    private static final String BILL_006_ERROR_ENVELOPE = """
            {
              "code": 8006,
              "message": "流水备注超长（至多 500 字）",
              "data": null,
              "requestId": "req-blj1k2",
              "errors": null
            }
            """;

    @Test
    void given_bill001ErrorEnvelope_when_grantOrManualTopup_then_passThroughWithoutMapping() {
        // 目标恰选其一由 provider 入账口/余额调整用例守卫裁决（admin 不预判 accountId XOR projectId）：
        // HTTP 400 + 数字业务码 8001（BILL_001＝域码 8×1000＋1）+ provider message 原样——admin 不映射
        // 不翻译；赠送与手动充值录入共用同一入账口，余额调整用例同守卫——三口同语义
        assertUpstream(400, BILL_001_ERROR_ENVELOPE, 8001, "入账目标非法（账户与项目恰选其一）",
                "grant", "manualTopup", "adjust");
    }

    @Test
    void given_bill002ErrorEnvelope_when_grantOrManualTopup_then_passThroughWithoutMapping() {
        // 金额非正（赠送缺省亦视 0）归 provider 裁决：HTTP 400 + 数字业务码 8002（BILL_002）
        assertUpstream(400, BILL_002_ERROR_ENVELOPE, 8002, "入账金额无效（须为正整数，单位分）",
                "grant", "manualTopup");
    }

    @Test
    void given_bill006ErrorEnvelope_when_grantOrManualTopupOrAdjust_then_passThroughWithoutMapping() {
        // 备注/原因超长由 provider 流水行守卫裁决（BillingEntry.build）：赠送 note、手动充值 note、
        // 余额调整 reason 同落流水行 note 列——三口同语义
        assertUpstream(400, BILL_006_ERROR_ENVELOPE, 8006, "流水备注超长（至多 500 字）",
                "grant", "manualTopup", "adjust");
    }

    /** 手动充值凭证字段不完整：HTTP 400 + 信封 code=8021（BILL_021——实到金额/到账时间/依据任一缺失即拒）。 */
    private static final String BILL_021_ERROR_ENVELOPE = """
            {
              "code": 8021,
              "message": "手动充值凭证字段不完整（实到金额/到账时间/依据必填）",
              "data": null,
              "requestId": "req-blm3n4",
              "errors": null
            }
            """;

    @Test
    void given_bill021ErrorEnvelope_when_recordManualTopup_then_passThroughWithoutMapping() {
        // 凭证三字段必填（仿凭证核验留痕——缺失即拒、零副作用）归 provider 裁决：HTTP 400 +
        // 数字业务码 8021（BILL_021）；BFF 不在前置拦截缺失字段
        assertUpstream(400, BILL_021_ERROR_ENVELOPE, 8021,
                "手动充值凭证字段不完整（实到金额/到账时间/依据必填）", "manualTopup");
    }

    /** 余额调整金额无效：HTTP 400 + 信封 code=8003（BILL_003——调整额缺省〔provider 视 0〕或 0）。 */
    private static final String BILL_003_ERROR_ENVELOPE = """
            {
              "code": 8003,
              "message": "余额调整金额无效（须为非零整数，单位分）",
              "data": null,
              "requestId": "req-blp5q6",
              "errors": null
            }
            """;

    /** 流水行字段不完整：HTTP 400 + 信封 code=8005（BILL_005——调整原因缺失或空白）。 */
    private static final String BILL_005_ERROR_ENVELOPE = """
            {
              "code": 8005,
              "message": "流水行字段不完整",
              "data": null,
              "requestId": "req-bls8t9",
              "errors": null
            }
            """;

    /** 余额池不存在：HTTP 404 + 信封 code=8022（BILL_022——目标账户/项目从未入账，调整不是入账）。 */
    private static final String BILL_022_ERROR_ENVELOPE = """
            {
              "code": 8022,
              "message": "余额池不存在（目标账户/项目从未入账）",
              "data": null,
              "requestId": "req-blv1w2",
              "errors": null
            }
            """;

    @Test
    void given_bill003ErrorEnvelope_when_adjust_then_passThroughWithoutMapping() {
        assertUpstream(400, BILL_003_ERROR_ENVELOPE, 8003, "余额调整金额无效（须为非零整数，单位分）", "adjust");
    }

    @Test
    void given_bill005ErrorEnvelope_when_adjust_then_passThroughWithoutMapping() {
        assertUpstream(400, BILL_005_ERROR_ENVELOPE, 8005, "流水行字段不完整", "adjust");
    }

    @Test
    void given_bill022ErrorEnvelope_when_adjust_then_passThroughWithoutMapping() {
        // 目标池是否已存在只有 provider 知道（admin 不持池数据、不前置查询）：HTTP 404 + 数字业务码
        // 8022（BILL_022）+ provider message 原样
        assertUpstream(404, BILL_022_ERROR_ENVELOPE, 8022, "余额池不存在（目标账户/项目从未入账）", "adjust");
    }

    /** 扣减源码无效：HTTP 400 + 信封 code=8024（BILL_024——source 缺失或未知码）。 */
    private static final String BILL_024_ERROR_ENVELOPE = """
            {
              "code": 8024,
              "message": "扣减源码无效（1=账户余额 2=项目余额）",
              "data": null,
              "requestId": "req-bly4z5",
              "errors": null
            }
            """;

    /** 选择账户余额缺账户定格：HTTP 400 + 信封 code=8009（BILL_009）。 */
    private static final String BILL_009_ERROR_ENVELOPE = """
            {
              "code": 8009,
              "message": "选择账户余额为扣减源须先登录绑定账号",
              "data": null,
              "requestId": "req-blb7c8",
              "errors": null
            }
            """;

    @Test
    void given_bill024ErrorEnvelope_when_reselectDeductionSource_then_passThroughWithoutMapping() {
        // 扣减源码取值域（1/2）由 provider 枚举裁决（admin Integer code 直通零 typed enum、不预校验）：
        // HTTP 400 + 数字业务码 8024（BILL_024）
        assertUpstream(400, BILL_024_ERROR_ENVELOPE, 8024, "扣减源码无效（1=账户余额 2=项目余额）",
                "reselectSource");
    }

    @Test
    void given_bill009ErrorEnvelope_when_reselectDeductionSource_then_passThroughWithoutMapping() {
        assertUpstream(400, BILL_009_ERROR_ENVELOPE, 8009, "选择账户余额为扣减源须先登录绑定账号",
                "reselectSource");
    }

    /** 计费参数不存在：HTTP 404 + 信封 code=8015（BILL_015——paramKey 未知）。 */
    private static final String BILL_015_ERROR_ENVELOPE = """
            {
              "code": 8015,
              "message": "计费参数不存在",
              "data": null,
              "requestId": "req-ble1f2",
              "errors": null
            }
            """;

    /** 计费参数值无效：HTTP 400 + 信封 code=8016（BILL_016——值缺省或非正）。 */
    private static final String BILL_016_ERROR_ENVELOPE = """
            {
              "code": 8016,
              "message": "计费参数值无效（须为正数）",
              "data": null,
              "requestId": "req-blh3i4",
              "errors": null
            }
            """;

    /** 操作者必填（#754）：HTTP 400 + 信封 code=8028（BILL_028——X-User-Id/X-User-Name 两头缺任一）。 */
    private static final String BILL_028_ERROR_ENVELOPE = """
            {
              "code": 8028,
              "message": "操作者必填（计费后台写动作须携带操作者身份）",
              "data": null,
              "requestId": "req-b028",
              "errors": null
            }
            """;

    @Test
    void given_bill028ErrorEnvelope_when_fiveWrites_then_passThroughWithoutMapping() {
        // 平台 #754 统一操作者必填：五写口（user 路径赠送/手动充值/余额调整＋扣减源/参数）
        // 缺任一透传头 400 BILL_028→8028 原样透传，admin 不前置拦截不翻译
        assertUpstream(400, BILL_028_ERROR_ENVELOPE, 8028,
                "操作者必填（计费后台写动作须携带操作者身份）",
                "grant", "manualTopup", "adjust", "reselectSource", "adjustParam");
    }

    @Test
    void given_bill015ErrorEnvelope_when_adjustParam_then_passThroughWithoutMapping() {
        // 参数键域归 provider（admin 字符串透传不预校验）：HTTP 404 + 数字业务码 8015（BILL_015）
        assertUpstream(404, BILL_015_ERROR_ENVELOPE, 8015, "计费参数不存在", "adjustParam");
    }

    @Test
    void given_bill016ErrorEnvelope_when_adjustParam_then_passThroughWithoutMapping() {
        // 值非正归 provider 聚合守卫（平台侧参数校验错误族——原样透传不映射）：HTTP 400 + 数字业务码
        // 8016（BILL_016）
        assertUpstream(400, BILL_016_ERROR_ENVELOPE, 8016, "计费参数值无效（须为正数）", "adjustParam");
    }

    /**
     * 按端点族断言错误信封透传：HTTP 状态＋数字业务码＋message 原样。{@code endpoints} 取
     * {@code grant}/{@code manualTopup}/{@code adjust}/{@code reselectSource}/{@code adjustParam}。
     */
    private static void assertUpstream(
            int httpStatus, String errorEnvelope, int envelopeCode, String message, String... endpoints) {
        for (String endpoint : endpoints) {
            var appService = AiplatformWireTestSupport.billingAppServiceWithErrorTransport(
                    httpStatus, errorEnvelope, new String[1]);

            Runnable invocation = switch (endpoint) {
                case "grant" -> () -> appService.grant(ACCOUNT_ID,
                        new AiplatformBillingGrantCommand(1000L, null));
                case "manualTopup" -> () -> appService.recordManualTopup(ACCOUNT_ID, new AiplatformBillingManualTopupCommand(
                        1000L, Instant.parse("2026-11-15T09:30:00Z"), "回单", null));
                case "adjust" -> () -> appService.adjustBalance(ACCOUNT_ID,
                        new AiplatformBillingBalanceAdjustCommand(1000L, "纠错"));
                case "reselectSource" -> () -> appService.reselectDeductionSource(
                        PROJECT_ID, new AiplatformBillingReselectSourceCommand(2, null));
                case "adjustParam" -> () -> appService.adjustParam(
                        "conversion_rate", new AiplatformBillingAdjustParamCommand(new BigDecimal("1.25")));
                default -> throw new IllegalArgumentException("未知端点族: " + endpoint);
            };

            assertThatThrownBy(invocation::run)
                    .as("数字业务码 %d 应经 %s 透传", envelopeCode, endpoint)
                    .isInstanceOf(AiplatformUpstreamException.class)
                    .satisfies(e -> {
                        var upstream = (AiplatformUpstreamException) e;
                        assertThat(upstream.httpStatus()).isEqualTo(httpStatus);
                        assertThat(upstream.envelopeCode()).isEqualTo(envelopeCode);
                        assertThat(upstream.getMessage()).isEqualTo(message);
                    });
        }
    }
}
