package com.semgravio.admin.aiplatform.infrastructure;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformCapabilityCandidateCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformCapabilityCandidateUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformCapabilityCandidateResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformCapabilityCandidateTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformCapabilityConfigResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * aiplatform 能力配置（独立接口类能力的候选队列）wire 契约测试（issue #152，镜像
 * aiplatform #708，父 spec #149 阶段 3；字段级口径＝运行实例 swagger
 * {@code /v3/api-docs} 2026-12-15 实读 {@code BackofficeCapabilityConfigController} /
 * {@code BackofficeCapabilityConfigResponse} / {@code BackofficeCapabilityCandidateResponse} /
 * {@code BackofficeCapabilityCandidateTraceResponse} / {@code CapabilityCandidateCreateCommand} /
 * {@code CapabilityCandidateUpdateCommand}）。
 *
 * <p>六端点全挂 {@code /api/backoffice/capability-configs} 下（清单 GET、候选队列 GET/POST
 * {@code /{capabilityKey}/candidates}、候选改/删 PUT/DELETE {@code /{capabilityKey}/candidates/{priority}}、
 * 留痕 GET {@code /{capabilityKey}/traces}），寻址段 {@code capabilityKey} 字符串路径参数＋
 * {@code priority} 队列序 int 路径参数——均透传不解析不预校验。</p>
 *
 * <p>契约事实：</p>
 * <ul>
 *   <li>六端点均包 {@code ApiResponse<T>} 信封，按信封反序列化取 {@code .data()}：清单为
 *       {@code List<能力配置>}；候选队列读面与增/改/删三写口回执同形＝<strong>整队列</strong>
 *       {@code List<候选行>}（允许删空）；留痕读面为 {@code List<留痕行>}，最近先。</li>
 *   <li>能力配置（3 件）：{@code capabilityKey}/{@code displayName}/{@code candidates}（候选队列，
 *       priority 升序，含停用行）。固定能力键 {@code web_search} 联网搜索、{@code web_fetch} 网页抓取。</li>
 *   <li>候选行（9 件）：{@code priority}（原生 int）＋{@code providerKey}＋{@code vendor}＋
 *       {@code baseUrl}＋{@code apiKeyMasked}（掩码忠实透传，null＝未配置）＋{@code enabled}
 *       （原生 boolean，false＝读面保留但不参调用）＋最近写者两肢＋{@code updatedAt}。</li>
 *   <li>创建命令体（3 件）：{@code {providerKey, priority, enabled}}（字段序同 swagger）。
 *       {@code priority} Integer 装箱——null 出站在场＝追加队尾，显式 1..队尾+1＝插位；
 *       {@code enabled} Boolean 装箱——null＝provider 缺省 true。</li>
 *   <li>更新命令体（3 件）：{@code {providerKey, enabled, priority}}（字段序同 swagger——priority
 *       在 enabled 之后）。三肢皆可空、缺省＝保持现值/原地，不臆造默认值。</li>
 *   <li>留痕行（10 件）：{@code id}（TSID 十进制串）＋old/new 三件对（priority/providerKey/enabled
 *       ——新增痕 old 全 null、删除痕 new 全 null）＋操作者两肢＋{@code operatedAt}。</li>
 *   <li>错误透传（PRJ 域码 4×1000＋序号）：PRJ_034→4034、PRJ_071→4071、PRJ_095→4095（404 能力
 *       不存在）、PRJ_096→4096（400 候选配置字段不完整）、PRJ_097→4097（404 该能力无此队列序的
 *       候选）、PRJ_098→4098（400 队列序越界）、PRJ_099→4099（409 候选已在队列）——fail-fast
 *       原样透传，admin 不映射不翻译。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire 反序列化
 * ——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP
 * 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformCapabilityConfigClientContractTest {

    /** 能力键（固定能力键之一）：web_search 联网搜索。 */
    private static final String CAPABILITY_KEY = "web_search";

    /** 队列序寻址代表值：2（改/删 .../candidates/{priority} 路径参数）。 */
    private static final int PRIORITY = 2;

    /**
     * aiplatform GET /api/backoffice/capability-configs 的真实成功响应形状：两能力固定键——
     * web_search 联网搜索两候选（priority 1 首选种子写入写者 null；priority 2 停用行含停用行）；
     * web_fetch 网页抓取一候选（掩码 null＝未配置）。data 为裸 List。
     */
    private static final String CAPABILITIES_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "capabilityKey": "web_search",
                  "displayName": "联网搜索",
                  "candidates": [
                    {
                      "priority": 1,
                      "providerKey": "deepseek",
                      "vendor": "deepseek",
                      "baseUrl": "https://api.deepseek.com",
                      "apiKeyMasked": "****ab12",
                      "enabled": true,
                      "operatorId": null,
                      "operatorName": null,
                      "updatedAt": "2026-11-20T13:37:22"
                    },
                    {
                      "priority": 2,
                      "providerKey": "bocha",
                      "vendor": "bocha",
                      "baseUrl": "https://api.bochaai.com",
                      "apiKeyMasked": null,
                      "enabled": false,
                      "operatorId": "700220",
                      "operatorName": "运营·能力配置管理员",
                      "updatedAt": "2026-12-14T09:00:00"
                    }
                  ]
                },
                {
                  "capabilityKey": "web_fetch",
                  "displayName": "网页抓取",
                  "candidates": [
                    {
                      "priority": 1,
                      "providerKey": "bocha",
                      "vendor": "bocha",
                      "baseUrl": "https://api.bochaai.com",
                      "apiKeyMasked": null,
                      "enabled": true,
                      "operatorId": "700220",
                      "operatorName": "运营·能力配置管理员",
                      "updatedAt": "2026-12-14T09:05:00"
                    }
                  ]
                }
              ],
              "requestId": "req-cc1a2b",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/capability-configs/{capabilityKey}/candidates 的真实成功
     * 响应形状（亦为 POST/PUT/DELETE 三写口回执同形——整队列）：两候选按队列序。
     */
    private static final String CANDIDATES_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "priority": 1,
                  "providerKey": "deepseek",
                  "vendor": "deepseek",
                  "baseUrl": "https://api.deepseek.com",
                  "apiKeyMasked": "****ab12",
                  "enabled": true,
                  "operatorId": null,
                  "operatorName": null,
                  "updatedAt": "2026-11-20T13:37:22"
                },
                {
                  "priority": 2,
                  "providerKey": "bocha",
                  "vendor": "bocha",
                  "baseUrl": "https://api.bochaai.com",
                  "apiKeyMasked": null,
                  "enabled": false,
                  "operatorId": "700220",
                  "operatorName": "运营·能力配置管理员",
                  "updatedAt": "2026-12-14T09:00:00"
                }
              ],
              "requestId": "req-cc2c3d",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/capability-configs/{capabilityKey}/traces 的真实成功响应
     * 形状：裸 List、append-only 时间倒序（最近先）。三痕覆盖三形：启停痕（同身份 enabled
     * true→false）、新增痕（old 全 null）、删除痕（new 全 null）。
     */
    private static final String TRACES_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "id": "3930000003333333",
                  "oldPriority": 2,
                  "oldProviderKey": "bocha",
                  "oldEnabled": true,
                  "newPriority": 2,
                  "newProviderKey": "bocha",
                  "newEnabled": false,
                  "operatorId": "700220",
                  "operatorName": "运营·能力配置管理员",
                  "operatedAt": "2026-12-14T09:00:00"
                },
                {
                  "id": "3930000002222222",
                  "oldPriority": null,
                  "oldProviderKey": null,
                  "oldEnabled": null,
                  "newPriority": 2,
                  "newProviderKey": "bocha",
                  "newEnabled": true,
                  "operatorId": "700220",
                  "operatorName": "运营·能力配置管理员",
                  "operatedAt": "2026-12-14T08:30:00"
                },
                {
                  "id": "3930000001111111",
                  "oldPriority": 2,
                  "oldProviderKey": "bocha",
                  "oldEnabled": false,
                  "newPriority": null,
                  "newProviderKey": null,
                  "newEnabled": null,
                  "operatorId": "700220",
                  "operatorName": "运营·能力配置管理员",
                  "operatedAt": "2026-12-14T08:00:00"
                }
              ],
              "requestId": "req-cc3e4f",
              "errors": null
            }
            """;

    // ========== 清单读面（GET /capability-configs：两能力＋各自候选队列）==========

    @Test
    void given_capabilityConfigsEnvelope_when_listCapabilities_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.capabilityConfigAppServiceWithStubTransport(
                CAPABILITIES_ENVELOPE, wireUrl, new String[1]);

        appService.listCapabilities();

        // 出站 wire 形状逐字镜像 provider 契约：GET /api/backoffice/capability-configs（无查询参数）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/capability-configs");
    }

    @Test
    void given_capabilityConfigsEnvelope_when_listCapabilities_then_twoCapabilitiesWithCandidateQueuesBound() {
        var appService = AiplatformWireTestSupport.capabilityConfigAppServiceWithStubTransport(
                CAPABILITIES_ENVELOPE, new String[1], new String[1]);

        List<AiplatformCapabilityConfigResponse> capabilities = appService.listCapabilities();

        // 信封正确拆开；两能力固定键与展示名
        assertThat(capabilities).hasSize(2);
        var webSearch = capabilities.get(0);
        assertThat(webSearch.capabilityKey()).isEqualTo("web_search");
        assertThat(webSearch.displayName()).isEqualTo("联网搜索");
        // 候选队列两行：9 字段全量绑定——provider 序即队列序，停用行如实在场
        assertThat(webSearch.candidates()).hasSize(2);
        var head = webSearch.candidates().get(0);
        assertThat(head.priority()).isEqualTo(1);
        assertThat(head.providerKey()).isEqualTo("deepseek");
        assertThat(head.vendor()).isEqualTo("deepseek");
        assertThat(head.baseUrl()).isEqualTo("https://api.deepseek.com");
        assertThat(head.apiKeyMasked()).isEqualTo("****ab12");
        assertThat(head.enabled()).isTrue();
        assertThat(head.operatorId()).isNull();
        assertThat(head.operatorName()).isNull();
        assertThat(head.updatedAt()).isEqualTo("2026-11-20T13:37:22");
        var disabled = webSearch.candidates().get(1);
        assertThat(disabled.priority()).isEqualTo(2);
        assertThat(disabled.providerKey()).isEqualTo("bocha");
        assertThat(disabled.apiKeyMasked()).isNull();
        assertThat(disabled.enabled()).isFalse();
        assertThat(disabled.operatorId()).isEqualTo("700220");
        assertThat(disabled.operatorName()).isEqualTo("运营·能力配置管理员");
        // 第二能力 web_fetch
        var webFetch = capabilities.get(1);
        assertThat(webFetch.capabilityKey()).isEqualTo("web_fetch");
        assertThat(webFetch.displayName()).isEqualTo("网页抓取");
        assertThat(webFetch.candidates()).hasSize(1);
        assertThat(webFetch.candidates().get(0).providerKey()).isEqualTo("bocha");
        assertThat(webFetch.candidates().get(0).enabled()).isTrue();
    }

    // ========== 候选队列读面（GET /{capabilityKey}/candidates）==========

    @Test
    void given_capabilityKey_when_listCandidates_then_wireUrlMirrorsProviderContractAndQueueBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.capabilityConfigAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, wireUrl, new String[1]);

        List<AiplatformCapabilityCandidateResponse> candidates = appService.listCandidates(CAPABILITY_KEY);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/capability-configs/" + CAPABILITY_KEY + "/candidates");
        assertThat(candidates).hasSize(2);
        assertThat(candidates.get(0).priority()).isEqualTo(1);
        assertThat(candidates.get(0).providerKey()).isEqualTo("deepseek");
        assertThat(candidates.get(1).priority()).isEqualTo(2);
        assertThat(candidates.get(1).enabled()).isFalse();
    }

    // ========== 候选增（POST /{capabilityKey}/candidates：三件命令体，priority/enabled 装箱缺省保真）==========

    @Test
    void given_createCommandWithExplicitLimbs_when_addCandidate_then_wireUrlAndBodyMirrorProviderContract()
            throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.capabilityConfigAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, wireUrl, wireBody);

        appService.addCandidate(CAPABILITY_KEY,
                new AiplatformCapabilityCandidateCreateCommand("bocha", 2, false));

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/capability-configs/" + CAPABILITY_KEY + "/candidates");
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly("providerKey", "priority", "enabled");
        assertThat(body.path("providerKey").asText()).isEqualTo("bocha");
        assertThat(body.path("priority").asInt()).isEqualTo(2);
        assertThat(body.path("enabled").asBoolean()).isFalse();
    }

    @Test
    void given_createCommandWithDefaults_when_addCandidate_then_nullsSerializedPresentNotOmitted() throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.capabilityConfigAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, new String[1], wireBody);

        appService.addCandidate(CAPABILITY_KEY,
                new AiplatformCapabilityCandidateCreateCommand("bocha", null, null));

        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly("providerKey", "priority", "enabled");
        assertThat(body.path("providerKey").asText()).isEqualTo("bocha");
        assertThat(body.path("priority").isNull()).isTrue();
        assertThat(body.path("enabled").isNull()).isTrue();
    }

    @Test
    void given_candidatesEnvelope_when_addCandidate_then_receiptBoundAsWholeQueue() {
        var appService = AiplatformWireTestSupport.capabilityConfigAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, new String[1], new String[1]);

        List<AiplatformCapabilityCandidateResponse> receipt = appService.addCandidate(CAPABILITY_KEY,
                new AiplatformCapabilityCandidateCreateCommand("bocha", null, null));

        // 回执＝整队列（provider 落库后重读同一视图）
        assertThat(receipt).hasSize(2);
        assertThat(receipt.get(0).priority()).isEqualTo(1);
        assertThat(receipt.get(0).providerKey()).isEqualTo("deepseek");
        assertThat(receipt.get(1).priority()).isEqualTo(2);
        assertThat(receipt.get(1).enabled()).isFalse();
    }

    // ========== 候选改（PUT /{capabilityKey}/candidates/{priority}：三件命令体序 providerKey/enabled/priority）==========

    @Test
    void given_updateCommandWithExplicitLimbs_when_updateCandidate_then_wireUrlAndBodyMirrorProviderContract()
            throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.capabilityConfigAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, wireUrl, wireBody);

        appService.updateCandidate(CAPABILITY_KEY, PRIORITY,
                new AiplatformCapabilityCandidateUpdateCommand("deepseek", true, 1));

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/capability-configs/" + CAPABILITY_KEY
                        + "/candidates/" + PRIORITY);
        var body = new ObjectMapper().readTree(wireBody[0]);
        // 字段序照 swagger：providerKey, enabled, priority（priority 在 enabled 之后）
        assertThat(body.fieldNames()).toIterable().containsExactly("providerKey", "enabled", "priority");
        assertThat(body.path("providerKey").asText()).isEqualTo("deepseek");
        assertThat(body.path("enabled").asBoolean()).isTrue();
        assertThat(body.path("priority").asInt()).isEqualTo(1);
    }

    @Test
    void given_updateCommandWithDefaultedLimbs_when_updateCandidate_then_threeLimbsKeepCurrentOnWire()
            throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.capabilityConfigAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, new String[1], wireBody);

        appService.updateCandidate(CAPABILITY_KEY, PRIORITY,
                new AiplatformCapabilityCandidateUpdateCommand(null, false, null));

        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly("providerKey", "enabled", "priority");
        assertThat(body.path("providerKey").isNull()).isTrue();
        assertThat(body.path("enabled").asBoolean()).isFalse();
        assertThat(body.path("priority").isNull()).isTrue();
    }

    @Test
    void given_candidatesEnvelope_when_updateCandidate_then_receiptBoundAsWholeQueue() {
        var appService = AiplatformWireTestSupport.capabilityConfigAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, new String[1], new String[1]);

        List<AiplatformCapabilityCandidateResponse> receipt = appService.updateCandidate(CAPABILITY_KEY, PRIORITY,
                new AiplatformCapabilityCandidateUpdateCommand(null, false, null));

        assertThat(receipt).hasSize(2);
        assertThat(receipt.get(1).priority()).isEqualTo(PRIORITY);
        assertThat(receipt.get(1).enabled()).isFalse();
        assertThat(receipt.get(1).vendor()).isEqualTo("bocha");
    }

    // ========== 候选删（DELETE /{capabilityKey}/candidates/{priority}：无请求体＋回执＝整队列）==========

    @Test
    void given_priority_when_deleteCandidate_then_wireUrlMirrorsProviderContractWithNoBodyAndQueueReceipt() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.capabilityConfigAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, wireUrl, wireBody);

        List<AiplatformCapabilityCandidateResponse> receipt = appService.deleteCandidate(CAPABILITY_KEY, PRIORITY);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/capability-configs/" + CAPABILITY_KEY
                        + "/candidates/" + PRIORITY);
        assertThat(wireBody[0]).isNull();
        assertThat(receipt).hasSize(2);
        assertThat(receipt.get(0).priority()).isEqualTo(1);
    }

    // ========== 留痕读面（GET /{capabilityKey}/traces）==========

    @Test
    void given_capabilityKey_when_listTraces_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.capabilityConfigAppServiceWithStubTransport(
                TRACES_ENVELOPE, wireUrl, new String[1]);

        appService.listTraces(CAPABILITY_KEY);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/capability-configs/" + CAPABILITY_KEY + "/traces");
    }

    @Test
    void given_tracesEnvelope_when_listTraces_then_threeTracesBoundWithThreeForms() {
        var appService = AiplatformWireTestSupport.capabilityConfigAppServiceWithStubTransport(
                TRACES_ENVELOPE, new String[1], new String[1]);

        List<AiplatformCapabilityCandidateTraceResponse> traces = appService.listTraces(CAPABILITY_KEY);

        assertThat(traces).hasSize(3);
        // 首条启停痕：同身份 priority 同值 enabled true→false
        var toggled = traces.get(0);
        assertThat(toggled.id()).isEqualTo("3930000003333333");
        assertThat(toggled.oldPriority()).isEqualTo(2);
        assertThat(toggled.oldProviderKey()).isEqualTo("bocha");
        assertThat(toggled.oldEnabled()).isTrue();
        assertThat(toggled.newPriority()).isEqualTo(2);
        assertThat(toggled.newProviderKey()).isEqualTo("bocha");
        assertThat(toggled.newEnabled()).isFalse();
        assertThat(toggled.operatorId()).isEqualTo("700220");
        assertThat(toggled.operatorName()).isEqualTo("运营·能力配置管理员");
        assertThat(toggled.operatedAt()).isEqualTo("2026-12-14T09:00:00");
        // 次条新增痕：old 全 null
        var added = traces.get(1);
        assertThat(added.id()).isEqualTo("3930000002222222");
        assertThat(added.oldPriority()).isNull();
        assertThat(added.oldProviderKey()).isNull();
        assertThat(added.oldEnabled()).isNull();
        assertThat(added.newPriority()).isEqualTo(2);
        assertThat(added.newProviderKey()).isEqualTo("bocha");
        assertThat(added.newEnabled()).isTrue();
        // 三条删除痕：new 全 null
        var removed = traces.get(2);
        assertThat(removed.id()).isEqualTo("3930000001111111");
        assertThat(removed.oldPriority()).isEqualTo(2);
        assertThat(removed.oldProviderKey()).isEqualTo("bocha");
        assertThat(removed.oldEnabled()).isFalse();
        assertThat(removed.newPriority()).isNull();
        assertThat(removed.newProviderKey()).isNull();
        assertThat(removed.newEnabled()).isNull();
    }

    // ========== 错误族透传（PRJ_034/071/095/096/097/098/099，不映射）==========

    private static final String PRJ_034_ERROR_ENVELOPE = """
            {"code":4034,"message":"操作者不能为空","data":null,"requestId":"req-cc5g6h","errors":null}
            """;

    private static final String PRJ_071_ERROR_ENVELOPE = """
            {"code":4071,"message":"配置所属的供应商账号不存在：kimi（先建账号行）","data":null,
             "requestId":"req-cc7i8j","errors":null}
            """;

    private static final String PRJ_095_ERROR_ENVELOPE = """
            {"code":4095,"message":"能力不存在或不是独立接口类能力（可配候选队列的能力：web_search、web_fetch）",
             "data":null,"requestId":"req-cc9k1l","errors":null}
            """;

    private static final String PRJ_096_ERROR_ENVELOPE = """
            {"code":4096,"message":"候选配置字段不完整（providerKey 必填）","data":null,
             "requestId":"req-cc2m3n","errors":null}
            """;

    private static final String PRJ_097_ERROR_ENVELOPE = """
            {"code":4097,"message":"该能力无此队列序的候选：web_search#9","data":null,
             "requestId":"req-cc4p5q","errors":null}
            """;

    private static final String PRJ_098_ERROR_ENVELOPE = """
            {"code":4098,"message":"候选队列序越界：9（须为 1..3 的整数）","data":null,
             "requestId":"req-cc6r7s","errors":null}
            """;

    private static final String PRJ_099_ERROR_ENVELOPE = """
            {"code":4099,"message":"候选已在队列：bocha（同一供应商账号的重复候选无备胎价值——换账号行）",
             "data":null,"requestId":"req-cc8t9u","errors":null}
            """;

    @Test
    void given_prj095ErrorEnvelope_when_capabilityScopedEndpoints_then_passThroughWithoutMapping() {
        // 能力键不存在或非独立接口类能力：候选读/增/改/删/留痕五端点同语义——HTTP 404 + 4095
        assertUpstream(404, PRJ_095_ERROR_ENVELOPE, 4095,
                "能力不存在或不是独立接口类能力（可配候选队列的能力：web_search、web_fetch）",
                "candidates", "add", "update", "delete", "traces");
    }

    @Test
    void given_prj096ErrorEnvelope_when_addCandidate_then_passThroughWithoutMapping() {
        assertUpstream(400, PRJ_096_ERROR_ENVELOPE, 4096,
                "候选配置字段不完整（providerKey 必填）", "add");
    }

    @Test
    void given_prj097ErrorEnvelope_when_updateOrDeleteCandidate_then_passThroughWithoutMapping() {
        assertUpstream(404, PRJ_097_ERROR_ENVELOPE, 4097,
                "该能力无此队列序的候选：web_search#9", "update", "delete");
    }

    @Test
    void given_prj098ErrorEnvelope_when_addOrUpdateCandidate_then_passThroughWithoutMapping() {
        assertUpstream(400, PRJ_098_ERROR_ENVELOPE, 4098,
                "候选队列序越界：9（须为 1..3 的整数）", "add", "update");
    }

    @Test
    void given_prj099ErrorEnvelope_when_addOrUpdateCandidate_then_passThroughWithoutMapping() {
        assertUpstream(409, PRJ_099_ERROR_ENVELOPE, 4099,
                "候选已在队列：bocha（同一供应商账号的重复候选无备胎价值——换账号行）", "add", "update");
    }

    @Test
    void given_prj071ErrorEnvelope_when_addOrUpdateCandidate_then_passThroughWithoutMapping() {
        assertUpstream(400, PRJ_071_ERROR_ENVELOPE, 4071,
                "配置所属的供应商账号不存在：kimi（先建账号行）", "add", "update");
    }

    @Test
    void given_prj034ErrorEnvelope_when_threeWriteEndpoints_then_passThroughWithoutMapping() {
        assertUpstream(400, PRJ_034_ERROR_ENVELOPE, 4034, "操作者不能为空", "add", "update", "delete");
    }

    /**
     * 按端点族断言错误信封透传：HTTP 状态＋数字业务码＋message 原样。{@code endpoints} 取
     * {@code candidates}/{@code add}/{@code update}/{@code delete}/{@code traces}。
     */
    private static void assertUpstream(
            int httpStatus, String errorEnvelope, int envelopeCode, String message, String... endpoints) {
        for (String endpoint : endpoints) {
            var appService = AiplatformWireTestSupport.capabilityConfigAppServiceWithErrorTransport(
                    httpStatus, errorEnvelope, new String[1]);

            Runnable invocation = switch (endpoint) {
                case "candidates" -> () -> appService.listCandidates("unknown-capability");
                case "add" -> () -> appService.addCandidate("unknown-capability",
                        new AiplatformCapabilityCandidateCreateCommand("kimi", null, null));
                case "update" -> () -> appService.updateCandidate("unknown-capability", 9,
                        new AiplatformCapabilityCandidateUpdateCommand("kimi", null, null));
                case "delete" -> () -> appService.deleteCandidate("unknown-capability", 9);
                case "traces" -> () -> appService.listTraces("unknown-capability");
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
