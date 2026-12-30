package com.semgravio.admin.aiplatform.infrastructure;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformPriceEntryRepriceCommand;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformPriceEntryQuery;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUnitPriceEntryRepriceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUnitPriceEntryResponse;
import com.cartisan.web.response.PageResponse;

/**
 * aiplatform 单价表域（清单含历史行 / 原子改价 / 停用——开行不暴露）的 wire 契约测试
 * （对接 aiplatform #160/#165 契约，issue #68；#288 档位维度扩第 6 档按张——issue #98 追平；
 * #709/#710 计费项改造——issue #153 追平：tokenKind/tokenKindName 移除，新增
 * billingItem/billingItemName/meteringUnit/unitSize，改价命令体新增可空 unitSize）。
 *
 * <p>契约事实（2026-12-15 对照运行实例 swagger {@code UnitPriceEntryResponse} /
 * {@code UnitPriceEntryRepriceResponse} / {@code RepricePriceEntryCommand} 核实）：</p>
 * <ul>
 *   <li>三端点均包 {@code ApiResponse<T>} 信封，按信封反序列化取 {@code .data()}；清单 data 为
 *       {@code PageResponse{items,total,page,size}}（page 1-based、total JSON string——cartisan-web
 *       全局 Long→ToStringSerializer），改价回执 data 为 {@code {closed, opened}} 双行，停用回执
 *       data 为被关行单行。</li>
 *   <li>行字段：{@code id} String（TSID 十进制串）；{@code billingItem} Integer code（1=输入（缓存未命中）
 *       2=输出 3=输入（缓存命中） 4=缓存写 5=思考（只记参考数，不可配价） 6=按张（存量） 7=网页搜索）
 *       ＋{@code billingItemName} 中文名随行＋{@code meteringUnit}（token／张／次）；{@code band}
 *       Integer code（1=峰 2=谷，null＝不区分时段）＋{@code bandName} 中文名随行；{@code unitPrice}
 *       String 精确十进制串（每 {@code unitSize} 个计量单位的价格）；{@code unitSize} 数字（每 N 个
 *       计量单位，存量行＝1）；{@code effectiveTo} null＝当前行；{@code operatorId/operatorName}
 *       留痕（存量行/种子脚本种入行为 null）。</li>
 *   <li>改价命令体 {@code {unitPrice, unitSize, currency, effectiveFrom}}：unitSize 可空 Integer
 *       （数字型别；null＝沿用被关行）；unitPrice BigDecimal→JSON 明文小数（入参侧 number；响应侧
 *       读回为十进制字符串——两侧类型有意不对称）；effectiveFrom Instant→ISO-8601（UTC 带 Z），
 *       null 照常序列化在场——「缺省即时」由 provider 裁决（null→now()），BFF 不代填时点。
 *       停用无请求体（null body）。</li>
 *   <li>错误透传（数字业务码＝域码 3×1000＋序号）：METER_004→3004（400）、METER_005→3005（400）、
 *       METER_006→3006（404，含畸形 id——provider lenient 解析）、METER_007→3007（409）、
 *       METER_008→3008（409）、METER_009→3009（400）、METER_010→3010（400）、
 *       METER_019→3019（400，unitSize 非正整数）、METER_020→3020（400，参考数计费项不可配价）、
 *       METER_022→3022（400，按次/按张项带时段带）、
 *       METER_023→3023（400，操作者必填——平台 #755 起两头必填缺任一即拒——改价/停用共用）。</li>
 *   <li>provider 的「开行」端点（POST /price-entries，#165 种子脚本通道）不建北向（spec #62）——
 *       {@code AiplatformClient} 无对应方法，wire 面无从误调。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire 反序列化
 * ——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP
 * 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留；改价命令体在 stub
 * 里按生产 mapper 口径（WRITE_BIGDECIMAL_AS_PLAIN）序列化断言出站 JSON 形状。</p>
 *
 * @since 0.1.0
 */
class AiplatformPriceEntryClientContractTest {

    /**
     * aiplatform GET /api/backoffice/price-entries 的真实成功响应形状（信封 + PageResponse）：
     * 生效起点倒序四行——首行当前行（effectiveTo=null、带开行操作者留痕、band=1 峰），次行历史行
     * （区间两端俱全、存量形制操作者 null 且 band null），第三行按张档当前行（billingItem=6 按张、
     * meteringUnit=张、band null），第四行网页搜索按次项（billingItem=7 网页搜索、meteringUnit=次、
     * unitSize=1000 每 1000 次、band null）；total 为 JSON string。
     */
    private static final String PRICE_ENTRY_PAGE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [
                  {
                    "id": "3830100002222222",
                    "provider": "anthropic",
                    "model": "claude-fable-5",
                    "billingItem": 1,
                    "billingItemName": "输入（缓存未命中）",
                    "meteringUnit": "token",
                    "band": 1,
                    "bandName": "峰",
                    "unitPrice": "0.000002",
                    "unitSize": 1,
                    "currency": "USD",
                    "effectiveFrom": "2026-08-01T00:00:00Z",
                    "effectiveTo": null,
                    "operatorId": "700160",
                    "operatorName": "运营·单价管理员"
                  },
                  {
                    "id": "3830100001111111",
                    "provider": "anthropic",
                    "model": "claude-fable-5",
                    "billingItem": 1,
                    "billingItemName": "输入（缓存未命中）",
                    "meteringUnit": "token",
                    "band": null,
                    "bandName": null,
                    "unitPrice": "0.00000132",
                    "unitSize": 1,
                    "currency": "USD",
                    "effectiveFrom": "2026-07-01T00:00:00Z",
                    "effectiveTo": "2026-08-01T00:00:00Z",
                    "operatorId": null,
                    "operatorName": null
                  },
                  {
                    "id": "3830100004444444",
                    "provider": "imgprov",
                    "model": "qwen-image",
                    "billingItem": 6,
                    "billingItemName": "按张",
                    "meteringUnit": "张",
                    "band": null,
                    "bandName": null,
                    "unitPrice": "0.18",
                    "unitSize": 1,
                    "currency": "CNY",
                    "effectiveFrom": "2026-01-01T00:00:00Z",
                    "effectiveTo": null,
                    "operatorId": null,
                    "operatorName": null
                  },
                  {
                    "id": "3830100005555555",
                    "provider": "searchprov",
                    "model": "web-search",
                    "billingItem": 7,
                    "billingItemName": "网页搜索",
                    "meteringUnit": "次",
                    "band": null,
                    "bandName": null,
                    "unitPrice": "5",
                    "unitSize": 1000,
                    "currency": "CNY",
                    "effectiveFrom": "2026-01-01T00:00:00Z",
                    "effectiveTo": null,
                    "operatorId": null,
                    "operatorName": null
                  }
                ],
                "total": "4",
                "page": 1,
                "size": 20
              },
              "requestId": "req-p1e2l",
              "errors": null
            }
            """;

    /**
     * aiplatform POST /api/backoffice/price-entries/{id}/reprice 的真实成功响应形状：
     * {closed, opened} 双行回执——closed 落 effectiveTo＝新起点、保留原开行留痕（不被改写）、
     * unitSize 沿用存量 1；opened 沿用匹配键（含 band——带是匹配键成分，改价新行沿用被关行 band
     * 不可漂移，#498）、新单价、unitSize 取命令 1000、敞口、带改价操作者。两行同 band=2 谷。
     */
    private static final String REPRICE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "closed": {
                  "id": "3830100002222222",
                  "provider": "anthropic",
                  "model": "claude-fable-5",
                  "billingItem": 1,
                  "billingItemName": "输入（缓存未命中）",
                  "meteringUnit": "token",
                  "band": 2,
                  "bandName": "谷",
                  "unitPrice": "0.000002",
                  "unitSize": 1,
                  "currency": "USD",
                  "effectiveFrom": "2026-08-01T00:00:00Z",
                  "effectiveTo": "2026-09-20T00:00:00Z",
                  "operatorId": "700160",
                  "operatorName": "运营·单价管理员"
                },
                "opened": {
                  "id": "3830100003333333",
                  "provider": "anthropic",
                  "model": "claude-fable-5",
                  "billingItem": 1,
                  "billingItemName": "输入（缓存未命中）",
                  "meteringUnit": "token",
                  "band": 2,
                  "bandName": "谷",
                  "unitPrice": "0.0000018",
                  "unitSize": 1000,
                  "currency": "USD",
                  "effectiveFrom": "2026-09-20T00:00:00Z",
                  "effectiveTo": null,
                  "operatorId": "3829492001234567",
                  "operatorName": "调价运营"
                }
              },
              "requestId": "req-p3r4p",
              "errors": null
            }
            """;

    /**
     * aiplatform POST /api/backoffice/price-entries/{id}/deactivate 的真实成功响应形状：
     * 被关行单行回执——effectiveTo 已落（≈现在）、停用操作者落被关行（唯一落点）；
     * 存量行 band null＝不区分时段（停用语义不变、band 如实透传）。
     */
    private static final String DEACTIVATE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "id": "3830100002222222",
                "provider": "anthropic",
                "model": "claude-fable-5",
                "billingItem": 1,
                "billingItemName": "输入（缓存未命中）",
                "meteringUnit": "token",
                "band": null,
                "bandName": null,
                "unitPrice": "0.000002",
                "unitSize": 1,
                "currency": "USD",
                "effectiveFrom": "2026-08-01T00:00:00Z",
                "effectiveTo": "2026-09-16T10:30:00Z",
                "operatorId": "3829492001234567",
                "operatorName": "调价运营"
              },
              "requestId": "req-p5d6a",
              "errors": null
            }
            """;

    /** 区间重叠（跨区间或同起点）：HTTP 409 + 信封 code=3008（METER_008，域码 3）。 */
    private static final String METER_008_ERROR_ENVELOPE = """
            {
              "code": 3008,
              "message": "同匹配键生效区间重叠（跨区间或同起点）",
              "data": null,
              "requestId": "req-p7o8v",
              "errors": null
            }
            """;

    /** 行不存在（含畸形 id）：HTTP 404 + 信封 code=3006（METER_006）。 */
    private static final String METER_006_ERROR_ENVELOPE = """
            {
              "code": 3006,
              "message": "单价行不存在",
              "data": null,
              "requestId": "req-p9n0f",
              "errors": null
            }
            """;

    /** unitSize 非正整数：HTTP 400 + 信封 code=3019（METER_019，域码 3）。 */
    private static final String METER_019_ERROR_ENVELOPE = """
            {
              "code": 3019,
              "message": "单价计量单位数（每 N 个单位）必须为正整数",
              "data": null,
              "requestId": "req-p1900",
              "errors": null
            }
            """;

    /** 思考等参考数计费项不可配价：HTTP 400 + 信封 code=3020（METER_020，域码 3）。 */
    private static final String METER_020_ERROR_ENVELOPE = """
            {
              "code": 3020,
              "message": "思考与安全审核 token 只记参考数，不单独定价",
              "data": null,
              "requestId": "req-p2000",
              "errors": null
            }
            """;

    /** 按次/按张项带时段带：HTTP 400 + 信封 code=3022（METER_022，域码 3）。 */
    private static final String METER_022_ERROR_ENVELOPE = """
            {
              "code": 3022,
              "message": "按次/按张计费项不分时段，单价行时段带须为空",
              "data": null,
              "requestId": "req-p2200",
              "errors": null
            }
            """;

    private static final String ENTRY_ID = "3830100002222222";

    // ========== 清单（含历史行 + provider/model 过滤 + 1-based 回显）==========

    @Test
    void given_filtersAndPage_when_listPriceEntries_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithStubTransport(
                PRICE_ENTRY_PAGE_ENVELOPE, wireUrl, new String[1]);

        appService.list(new AiplatformPriceEntryQuery("anthropic", "claude-fable-5"), 1, 20);

        // 出站 wire 形状逐字镜像 provider 契约：page 1-based 直传零换算，provider/model 精确过滤
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/price-entries"
                + "?page=1&size=20&provider=anthropic&model=claude-fable-5");
    }

    @Test
    void given_nullFilters_when_listPriceEntries_then_filtersOmittedFromWireUrl() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithStubTransport(
                PRICE_ENTRY_PAGE_ENVELOPE, wireUrl, new String[1]);

        appService.list(new AiplatformPriceEntryQuery(null, null), 2, 50);

        // 缺省＝全量行：null 过滤维度不出站（provider 空白归一口径同）；page 直传
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/price-entries?page=2&size=50");
    }

    @Test
    void given_priceEntryPageEnvelope_when_list_then_envelopeUnwrappedAndRowsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithStubTransport(
                PRICE_ENTRY_PAGE_ENVELOPE, wireUrl, new String[1]);

        PageResponse<AiplatformUnitPriceEntryResponse> page =
                appService.list(new AiplatformPriceEntryQuery("anthropic", "claude-fable-5"), 1, 20);

        // 信封正确拆开——证明 PRICE_ENTRY_PAGE_TYPEREF 按 ApiResponse<PageResponse<…>> 反序列化；
        // total JSON string→long、分页回显 provider 回报值（1-based）——BFF 不夹取不换算
        assertThat(page.total()).isEqualTo(4L);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(20);

        // 首行：当前行（effectiveTo=null）——billingItem Integer code + billingItemName +
        // meteringUnit 随行、unitPrice String 精确十进制串、unitSize 数字、操作者留痕两肢；
        // band=1 峰 Integer code + bandName「峰」随行
        var current = page.items().get(0);
        assertThat(current.id()).isEqualTo(ENTRY_ID);
        assertThat(current.provider()).isEqualTo("anthropic");
        assertThat(current.model()).isEqualTo("claude-fable-5");
        assertThat(current.billingItem()).isEqualTo(1);
        assertThat(current.billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(current.meteringUnit()).isEqualTo("token");
        assertThat(current.band()).isEqualTo(1);
        assertThat(current.bandName()).isEqualTo("峰");
        assertThat(current.unitPrice()).isEqualTo("0.000002");
        assertThat(current.unitSize()).isEqualTo(BigInteger.ONE);
        assertThat(current.currency()).isEqualTo("USD");
        assertThat(current.effectiveFrom()).isEqualTo(Instant.parse("2026-08-01T00:00:00Z"));
        assertThat(current.effectiveTo()).isNull();
        assertThat(current.operatorId()).isEqualTo("700160");
        assertThat(current.operatorName()).isEqualTo("运营·单价管理员");

        // 次行：历史行（区间两端俱全）——存量形制操作者两列 null、band 两列 null 如实绑定
        var historical = page.items().get(1);
        assertThat(historical.id()).isEqualTo("3830100001111111");
        assertThat(historical.unitPrice()).isEqualTo("0.00000132");
        assertThat(historical.unitSize()).isEqualTo(BigInteger.ONE);
        assertThat(historical.band()).isNull();
        assertThat(historical.bandName()).isNull();
        assertThat(historical.effectiveFrom()).isEqualTo(Instant.parse("2026-07-01T00:00:00Z"));
        assertThat(historical.effectiveTo()).isEqualTo(Instant.parse("2026-08-01T00:00:00Z"));
        assertThat(historical.operatorId()).isNull();
        assertThat(historical.operatorName()).isNull();

        // 第三行：按张档当前行（billingItem=6 按张存量档）——billingItemName「按张」、meteringUnit「张」、
        // unitPrice 为每张单价、unitSize 存量 1、band null（按张行无峰谷通道）
        var perImage = page.items().get(2);
        assertThat(perImage.provider()).isEqualTo("imgprov");
        assertThat(perImage.model()).isEqualTo("qwen-image");
        assertThat(perImage.billingItem()).isEqualTo(6);
        assertThat(perImage.billingItemName()).isEqualTo("按张");
        assertThat(perImage.meteringUnit()).isEqualTo("张");
        assertThat(perImage.band()).isNull();
        assertThat(perImage.bandName()).isNull();
        assertThat(perImage.unitPrice()).isEqualTo("0.18");
        assertThat(perImage.unitSize()).isEqualTo(BigInteger.ONE);
        assertThat(perImage.currency()).isEqualTo("CNY");
        assertThat(perImage.effectiveFrom()).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
        assertThat(perImage.effectiveTo()).isNull();
        assertThat(perImage.operatorId()).isNull();
        assertThat(perImage.operatorName()).isNull();

        // 第四行：网页搜索按次项（billingItem=7 网页搜索）——meteringUnit「次」、unitSize=1000
        // （每 1000 次 5 元）、unitPrice 为每 unitSize 个单位的价格、band null（按次项不分时段）
        var webSearch = page.items().get(3);
        assertThat(webSearch.provider()).isEqualTo("searchprov");
        assertThat(webSearch.model()).isEqualTo("web-search");
        assertThat(webSearch.billingItem()).isEqualTo(7);
        assertThat(webSearch.billingItemName()).isEqualTo("网页搜索");
        assertThat(webSearch.meteringUnit()).isEqualTo("次");
        assertThat(webSearch.band()).isNull();
        assertThat(webSearch.bandName()).isNull();
        assertThat(webSearch.unitPrice()).isEqualTo("5");
        assertThat(webSearch.unitSize()).isEqualTo(BigInteger.valueOf(1000));
        assertThat(webSearch.currency()).isEqualTo("CNY");
    }

    // ========== 原子改价（命令体序列化 + closed/opened 双行回执）==========

    @Test
    void given_repriceCommand_when_reprice_then_wireUrlAndCommandBodyMirrorProvider() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithStubTransport(
                REPRICE_ENVELOPE, wireUrl, wireBody);

        appService.reprice(ENTRY_ID, new AiplatformPriceEntryRepriceCommand(
                new BigDecimal("0.0000018"), BigInteger.valueOf(1000), "USD",
                Instant.parse("2026-09-20T00:00:00Z")));

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/price-entries/" + ENTRY_ID + "/reprice");
        // 命令体出站形状（生产 mapper 口径）：unitPrice JSON 明文小数（不落科学计数）、
        // unitSize JSON number（int64 数字型别）、effectiveFrom ISO-8601（UTC 带 Z）——
        // 逐字镜像 provider RepricePriceEntryCommand {unitPrice, unitSize, currency, effectiveFrom}
        assertThat(wireBody[0]).isEqualTo(
                "{\"unitPrice\":0.0000018,\"unitSize\":1000,\"currency\":\"USD\","
                        + "\"effectiveFrom\":\"2026-09-20T00:00:00Z\"}");
    }

    @Test
    void given_repriceCommandWithoutUnitSizeAndEffectiveFrom_when_reprice_then_nullFieldsSerializedProviderDecidesDefaults() {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithStubTransport(
                REPRICE_ENVELOPE, new String[1], wireBody);

        appService.reprice(ENTRY_ID, new AiplatformPriceEntryRepriceCommand(
                new BigDecimal("0.0000018"), null, "USD", null));

        // unitSize 缺省＝沿用被关行、effectiveFrom 缺省＝provider 裁决即时（null→now()）：
        // BFF 不代填，null 照常序列化在场（全局 Jackson 含 null）
        assertThat(wireBody[0]).isEqualTo(
                "{\"unitPrice\":0.0000018,\"unitSize\":null,\"currency\":\"USD\","
                        + "\"effectiveFrom\":null}");
    }

    @Test
    void given_repriceEnvelope_when_reprice_then_closedOpenedReceiptBound() {
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithStubTransport(
                REPRICE_ENVELOPE, new String[1], new String[1]);

        AiplatformUnitPriceEntryRepriceResponse receipt = appService.reprice(ENTRY_ID,
                new AiplatformPriceEntryRepriceCommand(
                        new BigDecimal("0.0000018"), BigInteger.valueOf(1000), "USD",
                        Instant.parse("2026-09-20T00:00:00Z")));

        // closed：被关旧行——effectiveTo 落＝新行起点；保留原开行留痕（不被改写为改价者）；
        // band=2 谷保留、billingItem/meteringUnit/unitSize 存量如实回显
        var closed = receipt.closed();
        assertThat(closed.id()).isEqualTo(ENTRY_ID);
        assertThat(closed.billingItem()).isEqualTo(1);
        assertThat(closed.billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(closed.meteringUnit()).isEqualTo("token");
        assertThat(closed.unitPrice()).isEqualTo("0.000002");
        assertThat(closed.unitSize()).isEqualTo(BigInteger.ONE);
        assertThat(closed.band()).isEqualTo(2);
        assertThat(closed.bandName()).isEqualTo("谷");
        assertThat(closed.effectiveFrom()).isEqualTo(Instant.parse("2026-08-01T00:00:00Z"));
        assertThat(closed.effectiveTo()).isEqualTo(Instant.parse("2026-09-20T00:00:00Z"));
        assertThat(closed.operatorId()).isEqualTo("700160");

        // opened：所开新行——新 id、沿用匹配键（billingItem/band）、新单价与 unitSize、敞口、
        // 带改价操作者；band 沿用被关行（带是匹配键成分，改价命令不含 band、不可漂移）
        var opened = receipt.opened();
        assertThat(opened.id()).isEqualTo("3830100003333333");
        assertThat(opened.provider()).isEqualTo("anthropic");
        assertThat(opened.model()).isEqualTo("claude-fable-5");
        assertThat(opened.billingItem()).isEqualTo(1);
        assertThat(opened.billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(opened.meteringUnit()).isEqualTo("token");
        assertThat(opened.band()).isEqualTo(2);
        assertThat(opened.bandName()).isEqualTo("谷");
        assertThat(opened.unitPrice()).isEqualTo("0.0000018");
        assertThat(opened.unitSize()).isEqualTo(BigInteger.valueOf(1000));
        assertThat(opened.effectiveFrom()).isEqualTo(Instant.parse("2026-09-20T00:00:00Z"));
        assertThat(opened.effectiveTo()).isNull();
        assertThat(opened.operatorId()).isEqualTo("3829492001234567");
        assertThat(opened.operatorName()).isEqualTo("调价运营");
    }

    // ========== 停用（无请求体 + 单行回执）==========

    @Test
    void given_entryId_when_deactivate_then_wireUrlMirrorsProviderAndNoBody() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithStubTransport(
                DEACTIVATE_ENVELOPE, wireUrl, wireBody);

        appService.deactivate(ENTRY_ID);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/price-entries/" + ENTRY_ID + "/deactivate");
        // 无请求体（provider 端只读路径参数——同沙箱四动作先例）
        assertThat(wireBody[0]).isNull();
    }

    @Test
    void given_deactivateEnvelope_when_deactivate_then_singleRowReceiptBound() {
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithStubTransport(
                DEACTIVATE_ENVELOPE, new String[1], new String[1]);

        AiplatformUnitPriceEntryResponse closed = appService.deactivate(ENTRY_ID);

        // 被关行单行回执：effectiveTo 已落（≈现在）、停用操作者落被关行（唯一落点）；
        // band null＝不区分时段、billingItem/meteringUnit/unitSize 照实回显
        assertThat(closed.id()).isEqualTo(ENTRY_ID);
        assertThat(closed.billingItem()).isEqualTo(1);
        assertThat(closed.billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(closed.meteringUnit()).isEqualTo("token");
        assertThat(closed.unitSize()).isEqualTo(BigInteger.ONE);
        assertThat(closed.effectiveTo()).isEqualTo(Instant.parse("2026-09-16T10:30:00Z"));
        assertThat(closed.band()).isNull();
        assertThat(closed.bandName()).isNull();
        assertThat(closed.operatorId()).isEqualTo("3829492001234567");
        assertThat(closed.operatorName()).isEqualTo("调价运营");
    }

    // ========== 错误透传（METER_ 数字业务码，不映射）==========

    @Test
    void given_meter008ErrorEnvelope_when_reprice_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithErrorTransport(
                409, METER_008_ERROR_ENVELOPE, new String[1]);

        // 忠实透传（spec #62）：HTTP 409 + 数字业务码 3008（METER_008＝域码 3×1000＋8）+ provider message 原样
        assertThatThrownBy(() -> appService.reprice(ENTRY_ID, new AiplatformPriceEntryRepriceCommand(
                new BigDecimal("0.0000018"), BigInteger.valueOf(1000), "USD",
                Instant.parse("2026-09-20T00:00:00Z"))))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(3008);
                    assertThat(upstream.getMessage()).isEqualTo("同匹配键生效区间重叠（跨区间或同起点）");
                });
    }

    @Test
    void given_meter006ErrorEnvelope_when_deactivate_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithErrorTransport(
                404, METER_006_ERROR_ENVELOPE, new String[1]);

        assertThatThrownBy(() -> appService.deactivate("999999999"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(3006);
                    assertThat(upstream.getMessage()).isEqualTo("单价行不存在");
                });
    }

    @Test
    void given_meter019ErrorEnvelope_when_reprice_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithErrorTransport(
                400, METER_019_ERROR_ENVELOPE, new String[1]);

        assertThatThrownBy(() -> appService.reprice(ENTRY_ID, new AiplatformPriceEntryRepriceCommand(
                new BigDecimal("0.0000018"), BigInteger.ZERO, "USD",
                Instant.parse("2026-09-20T00:00:00Z"))))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(3019);
                    assertThat(upstream.getMessage()).isEqualTo("单价计量单位数（每 N 个单位）必须为正整数");
                });
    }

    @Test
    void given_meter020ErrorEnvelope_when_reprice_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithErrorTransport(
                400, METER_020_ERROR_ENVELOPE, new String[1]);

        assertThatThrownBy(() -> appService.reprice(ENTRY_ID, new AiplatformPriceEntryRepriceCommand(
                new BigDecimal("0.0000018"), null, "USD",
                Instant.parse("2026-09-20T00:00:00Z"))))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(3020);
                    assertThat(upstream.getMessage()).isEqualTo("思考与安全审核 token 只记参考数，不单独定价");
                });
    }

    @Test
    void given_meter022ErrorEnvelope_when_reprice_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithErrorTransport(
                400, METER_022_ERROR_ENVELOPE, new String[1]);

        assertThatThrownBy(() -> appService.reprice(ENTRY_ID, new AiplatformPriceEntryRepriceCommand(
                new BigDecimal("5"), BigInteger.valueOf(1000), "CNY",
                Instant.parse("2026-09-20T00:00:00Z"))))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(3022);
                    assertThat(upstream.getMessage()).isEqualTo("按次/按张计费项不分时段，单价行时段带须为空");
                });
    }

    @Test
    void given_meter023ErrorEnvelope_when_repriceOrDeactivate_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.priceEntryAppServiceWithErrorTransport(
                400, """
                        {
                          "code": 3023,
                          "message": "操作者必填（单价表与时段规则写动作须携带操作者身份）",
                          "data": null,
                          "requestId": "req-met23",
                          "errors": null
                        }
                        """, wireUrl);

        // 平台 #755 统一操作者必填：改价/停用两写口缺任一透传头 400 METER_023→3023 原样透传
        List<String> expectedUrls = List.of(
                "http://stub-aiplatform/api/backoffice/price-entries/" + ENTRY_ID + "/reprice",
                "http://stub-aiplatform/api/backoffice/price-entries/" + ENTRY_ID + "/deactivate");
        List<Runnable> calls = List.of(
                () -> appService.reprice(ENTRY_ID, new AiplatformPriceEntryRepriceCommand(
                        new BigDecimal("0.0000018"), BigInteger.valueOf(1000), "USD",
                        Instant.parse("2026-09-20T00:00:00Z"))),
                () -> appService.deactivate(ENTRY_ID));
        for (int i = 0; i < calls.size(); i++) {
            Runnable call = calls.get(i);
            int index = i;
            assertThatThrownBy(call::run)
                    .as("METER_023 应经第 %d 个单价表写口透传", index)
                    .isInstanceOf(AiplatformUpstreamException.class)
                    .satisfies(e -> {
                        var upstream = (AiplatformUpstreamException) e;
                        assertThat(upstream.httpStatus()).isEqualTo(400);
                        assertThat(upstream.envelopeCode()).isEqualTo(3023);
                        assertThat(upstream.getMessage())
                                .isEqualTo("操作者必填（单价表与时段规则写动作须携带操作者身份）");
                    });
            assertThat(wireUrl[0]).isEqualTo(expectedUrls.get(index));
        }
    }
}
