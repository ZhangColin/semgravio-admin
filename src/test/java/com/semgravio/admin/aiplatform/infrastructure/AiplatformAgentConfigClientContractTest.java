package com.semgravio.admin.aiplatform.infrastructure;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformAgentConfigUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformEdgeModelUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformAgentConfigResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformAgentConfigTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformEdgeModelConfigResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * aiplatform 智能体配置域（读面＋全量写＋变更留痕读面＋边缘调用点三端点）的 wire 契约测试
 * （对接 aiplatform #251 技能线 T5，issue #84；#366 边缘调用点收编＋#367 配置键即时校验，
 * issue #112 spec #101 B 批 B3；平台重设后的现行面对接 aiplatform #660 第 2 节②；
 * #714 内容安全审核开关＋#669 生成上限，issue #155）。
 *
 * <p>契约事实（对照 aiplatform 运行实例 swagger {@code /v3/api-docs} 实读＋源码
 * {@code BackofficeAgentConfigController} / {@code BackofficeAgentConfigResponse} /
 * {@code BackofficeAgentConfigTraceResponse} / {@code BackofficeAgentConfigAppService} /
 * {@code AgentConfigUpdateCommand} / {@code EdgeModelUpdateCommand} / {@code AgentProfile} /
 * {@code AgentEdgePoint} / {@code ProjectMessage} 核实）：</p>
 * <ul>
 *   <li>六端点均包 {@code ApiResponse<T>} 信封，按信封反序列化取 {@code .data()}：GET
 *       {@code /agent-configs/{agentKey}} 与 PUT 回执同形（单对象——provider 写入后重读同一
 *       视图）；GET {@code /agent-configs/{agentKey}/traces} data 为<strong>裸 List</strong>
 *       （append-only 时间倒序、有界——与技能更新留痕 List 直出同形，不造分页）。</li>
 *   <li>读面 23 件（按 swagger 声明序）：{@code agentKey}（main=主智能体／executor=run 执行体
 *       两座——展示名分别为「主智能体」/「run 执行体」，枚举默认配置键均 flash，
 *       {@code AgentProfile} 枚举定死；边缘调用点走 /edge/{edgeKey}，两座端点对边缘键 404
 *       PRJ_033）＋生效值两件＋覆盖标记两件＋枚举默认预览两件＋增强工具开关两件＋内容安全
 *       审核开关（#714）＋生成上限三件生效值／三覆盖标记／三默认预览（#669；int64 件
 *       BigInteger 保持 JSON number）＋最近写者两肢＋{@code updatedAt}。modelConfigKey 语义＝
 *       <strong>模型配置语义键</strong>（ADR-0031，如 flash/pro）。覆盖标记与开关 provider
 *       恒在场（原生 boolean）；写者两肢与 updatedAt 可空（null＝从未配置——无覆盖行＝全
 *       回落，覆盖标记 false）。</li>
 *   <li>PUT 命令体 8 件：{@code {systemPrompt, modelConfigKey, webSearchEnabled,
 *       fetchUrlEnabled, safetyCheckEnabled, roundsLimit, durationLimitMinutes,
 *       promptTokensLimit}}——逐字镜像 {@code AgentConfigUpdateCommand}。覆盖两件 null/缺省/
 *       纯空白＝清空覆盖回落枚举默认；开关三件 Boolean 装箱——null 出站在场（全局 Jackson
 *       含 null）＝provider 回落缺省 true 开，原生 boolean 会把缺省绑成 false（关）语义反了；
 *       生成上限三件 BigDecimal 与 provider 命令同型（可空整数语义）——null＝清空覆盖回落
 *       代码缺省、非正＝显式不限、小数原样出站由 provider 整性校验拒 400 PRJ_093（4093）。
 *       配置键即时校验（#367）：modelConfigKey 非空时必须在模型配置面（/model-configs）有行
 *       且启用——缺行 400 PRJ_074、停用 400 PRJ_075（null＝清空回落缺省不校验），provider
 *       裁决，admin 不代判。PUT 全量写高风险：缺省值会改写状态，BFF 不服务端回填。</li>
 *   <li>留痕行 20 件：{@code id}（TSID 十进制串）＋old&#42;/new&#42; 对（prompt/配置/生成上限
 *       三件可空——null＝该侧即缺省回落，旧值快照即回滚写回依据；工具两开关与安全审核开关
 *       恒在场）＋操作者两肢＋{@code operatedAt}（LocalDateTime ISO）。每痕＝一次实际变更
 *       （同值幂等重写不落痕）。</li>
 *   <li>边缘调用点三端点（#366 同表收编——值面仅模型配置键，无 prompt/工具开关）：
 *       GET/PUT {@code /agent-configs/edge/{edgeKey}} 与 GET {@code /edge/{edgeKey}/traces}。
 *       寻址稳定键四把（{@code AgentEdgePoint} 实值）：naming=项目取名（code 11）／
 *       compaction=上下文压缩（code 12）／classification=入口分类（code 13）／
 *       refinement=候选经验提炼（code 14，#641 新增；precheck=技能预检随 #638 退场），缺省
 *       配置键全部 flash（一次性轻调用不默认占用较重的配置）。读面 8 件（agentKey/
 *       agentName/modelConfigKey/modelConfigKeyOverridden/defaultModelConfigKey/operatorId/
 *       operatorName/updatedAt——字段名对齐两座面，admin 侧同一渲染件可复用）；PUT 命令体 1 件
 *       {@code {modelConfigKey}}（窄形拒绝误带——null/缺省/纯空白＝清空覆盖回落代码缺省
 *       flash；即时校验同两座口径 PRJ_074/075；#155 请求体不变）；留痕行与两座同形（边缘行
 *       配置列之外快照件恒缺省态：prompt null、三开关 true、生成上限三件 null）。</li>
 *   <li>错误透传（PRJ 域码 4×1000＋序号）：PRJ_033→4033（404 智能体不存在——运营配置面
 *       只有 main/executor 两座智能体，边缘键与已退役的 designer 同此；两座三端点同语义）；
 *       PRJ_064→4064（404 边缘调用点不存在——配置面只有 naming/compaction/classification/
 *       refinement 四点，已退场的 precheck 同此；边缘三端点同语义）；PRJ_034→4034（400
 *       操作者不能为空——配置变更必留痕，缺头域面守卫拦，admin 不拦）；PRJ_074→4074（400
 *       绑定的模型配置不存在——先在模型配置面建行）；PRJ_075→4075（400 绑定的模型配置已
 *       停用——启用该配置或改绑其他配置）；PRJ_093→4093（400 生成上限小数——须为整数，issue
 *       #155）——fail-fast 原样透传，admin 不映射不翻译。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire 反序列化
 * ——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP
 * 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformAgentConfigClientContractTest {

    /** 智能体稳定键（AgentProfile 两把之一）：main=主智能体（枚举默认配置键 flash）。 */
    private static final String AGENT_KEY = "main";

    /**
     * aiplatform GET /api/backoffice/agent-configs/{agentKey} 的真实成功响应形状（有覆盖行
     * 代表面，23 件按 swagger 声明序）：生效值＝库覆盖（覆盖标记 true×2）、生效值≠默认预览、
     * 工具开关一开一关、内容安全审核关闭、生成上限覆盖 300／240／4 亿（覆盖标记 true×3）、
     * 最近写者两肢＋写入时刻俱全。PUT 回执与本信封同形。
     */
    private static final String CONFIG_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "agentKey": "main",
                "agentName": "主智能体",
                "systemPrompt": "你是英语学习助手的主智能体：先判意图，再编排执行体。（库覆盖全文）",
                "modelConfigKey": "pro",
                "systemPromptOverridden": true,
                "modelConfigKeyOverridden": true,
                "defaultSystemPrompt": "你是平台的主智能体，直接与用户对话……（枚举默认全文——清空覆盖即落此值）",
                "defaultModelConfigKey": "flash",
                "webSearchEnabled": true,
                "fetchUrlEnabled": false,
                "safetyCheckEnabled": false,
                "roundsLimit": 300,
                "durationLimitMinutes": 240,
                "promptTokensLimit": 400000000,
                "roundsLimitOverridden": true,
                "durationLimitMinutesOverridden": true,
                "promptTokensLimitOverridden": true,
                "defaultRoundsLimit": 0,
                "defaultDurationLimitMinutes": 180,
                "defaultPromptTokensLimit": 500000000,
                "operatorId": "700200",
                "operatorName": "运营·技能管理员",
                "updatedAt": "2026-09-22T14:30:00"
              },
              "requestId": "req-a1c2g",
              "errors": null
            }
            """;

    /**
     * 无覆盖行代表面（executor=run 执行体，从未配置）：全回落——覆盖标记 false×2、生效值＝
     * 枚举默认（flash 为 executor 枚举默认配置键；缺省 prompt 取 {@code AgentProfile}
     * EXECUTOR 实值）、开关缺省 true×2、写者两肢与 updatedAt 全 null（如实出 JSON null，
     * 全局 Jackson 含 null）。
     */
    private static final String CONFIG_UNTOUCHED_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "agentKey": "executor",
                "agentName": "run 执行体",
                "systemPrompt": "run 执行体（#604 起经内核装配形态派发：系统提示＝KernelSystemPrompt 权威版本，本缺省协议正文已退役无消费面）。",
                "modelConfigKey": "flash",
                "systemPromptOverridden": false,
                "modelConfigKeyOverridden": false,
                "defaultSystemPrompt": "run 执行体（#604 起经内核装配形态派发：系统提示＝KernelSystemPrompt 权威版本，本缺省协议正文已退役无消费面）。",
                "defaultModelConfigKey": "flash",
                "webSearchEnabled": true,
                "fetchUrlEnabled": true,
                "safetyCheckEnabled": true,
                "roundsLimit": 0,
                "durationLimitMinutes": 180,
                "promptTokensLimit": 500000000,
                "roundsLimitOverridden": false,
                "durationLimitMinutesOverridden": false,
                "promptTokensLimitOverridden": false,
                "defaultRoundsLimit": 0,
                "defaultDurationLimitMinutes": 180,
                "defaultPromptTokensLimit": 500000000,
                "operatorId": null,
                "operatorName": null,
                "updatedAt": null
              },
              "requestId": "req-a3u4e",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/agent-configs/{agentKey}/traces 的真实成功响应形状：
     * 裸 List、append-only 时间倒序（最近先），每痕 20 件按 swagger 声明序。首条＝清空覆盖
     * 变更（new prompt/配置/上限三件 null——本次清空回落枚举默认或代码缺省，三开关回缺省
     * 开）；次条＝首次配置（old prompt/配置/上限三件 null——此前即缺省回落，回滚即把 null
     * 写回）。可空件对 null 两侧各一面；留痕链衔接（次条 new＝首条 old）。
     */
    private static final String TRACES_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "id": "3900000002222222",
                  "oldSystemPrompt": "首次覆盖 prompt 全文",
                  "oldModelConfigKey": "pro",
                  "oldWebSearchEnabled": true,
                  "oldFetchUrlEnabled": false,
                  "oldSafetyCheckEnabled": false,
                  "oldRoundsLimit": 300,
                  "oldDurationLimitMinutes": 240,
                  "oldPromptTokensLimit": 400000000,
                  "newSystemPrompt": null,
                  "newModelConfigKey": null,
                  "newWebSearchEnabled": true,
                  "newFetchUrlEnabled": true,
                  "newSafetyCheckEnabled": true,
                  "newRoundsLimit": null,
                  "newDurationLimitMinutes": null,
                  "newPromptTokensLimit": null,
                  "operatorId": "700200",
                  "operatorName": "运营·技能管理员",
                  "operatedAt": "2026-09-22T14:30:00"
                },
                {
                  "id": "3900000001111111",
                  "oldSystemPrompt": null,
                  "oldModelConfigKey": null,
                  "oldWebSearchEnabled": true,
                  "oldFetchUrlEnabled": true,
                  "oldSafetyCheckEnabled": true,
                  "oldRoundsLimit": null,
                  "oldDurationLimitMinutes": null,
                  "oldPromptTokensLimit": null,
                  "newSystemPrompt": "首次覆盖 prompt 全文",
                  "newModelConfigKey": "pro",
                  "newWebSearchEnabled": true,
                  "newFetchUrlEnabled": false,
                  "newSafetyCheckEnabled": false,
                  "newRoundsLimit": 300,
                  "newDurationLimitMinutes": 240,
                  "newPromptTokensLimit": 400000000,
                  "operatorId": "700100",
                  "operatorName": "运营·平台管理员",
                  "operatedAt": "2026-09-10T09:05:00"
                }
              ],
              "requestId": "req-a5t6r",
              "errors": null
            }
            """;

    /** 智能体不存在（未知键——含已退役的 designer 与全部边缘键，边缘键走 /edge/{edgeKey}）：HTTP 404 + 信封 code=4033（PRJ_033，域码 4）。 */
    private static final String PRJ_033_ERROR_ENVELOPE = """
            {
              "code": 4033,
              "message": "智能体不存在（运营配置面只有 main/executor 两座智能体）",
              "data": null,
              "requestId": "req-a7n3f",
              "errors": null
            }
            """;

    /** 操作者缺头（配置变更必留痕——域面守卫拦）：HTTP 400 + 信封 code=4034（PRJ_034，域码 4）。 */
    private static final String PRJ_034_ERROR_ENVELOPE = """
            {
              "code": 4034,
              "message": "操作者不能为空",
              "data": null,
              "requestId": "req-a9o4r",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/agent-configs/edge/{edgeKey} 的真实成功响应形状（有覆盖行
     * 代表面，8 件按 swagger 声明序）：refinement=候选经验提炼（{@code AgentEdgePoint} 实值
     * code 14——#641 新增入列）、生效配置键＝库覆盖 pro（覆盖标记 true、生效值≠代码缺省）、
     * 代码缺省预览 flash（各点缺省同为 flash——一次性轻调用不默认占用较重的配置）、最近写者
     * 两肢＋写入时刻俱全。
     * 值面仅配置键一件——无 prompt/工具开关（字段名对齐两座面）。PUT 回执与本信封同形。
     */
    private static final String EDGE_CONFIG_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "agentKey": "refinement",
                "agentName": "候选经验提炼",
                "modelConfigKey": "pro",
                "modelConfigKeyOverridden": true,
                "defaultModelConfigKey": "flash",
                "operatorId": "700210",
                "operatorName": "运营·智能体管理员",
                "updatedAt": "2026-11-01T10:15:00"
              },
              "requestId": "req-e1b2c",
              "errors": null
            }
            """;

    /**
     * 无覆盖行代表面（classification=入口分类，从未配置）：全回落——覆盖标记 false、生效配置
     * 键＝代码缺省 flash（各点缺省同为 flash）、写者两肢与 updatedAt 全 null（如实出 JSON null）。
     */
    private static final String EDGE_CONFIG_UNTOUCHED_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "agentKey": "classification",
                "agentName": "入口分类",
                "modelConfigKey": "flash",
                "modelConfigKeyOverridden": false,
                "defaultModelConfigKey": "flash",
                "operatorId": null,
                "operatorName": null,
                "updatedAt": null
              },
              "requestId": "req-e3d4e",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/agent-configs/edge/{edgeKey}/traces 的真实成功响应形状：
     * 裸 List、append-only 时间倒序（最近先）——快照列与两座同形（同 DTO 复用），边缘行配置
     * 列之外的快照件恒缺省态：prompt null、开关 true（provider 边缘写把非配置覆盖列结构性
     * 归缺省）。首条＝换配置变更（flash→pro）；次条＝首次配置（old null）。
     */
    private static final String EDGE_TRACES_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "id": "3900000003333333",
                  "oldSystemPrompt": null,
                  "oldModelConfigKey": "flash",
                  "oldWebSearchEnabled": true,
                  "oldFetchUrlEnabled": true,
                  "oldSafetyCheckEnabled": true,
                  "oldRoundsLimit": null,
                  "oldDurationLimitMinutes": null,
                  "oldPromptTokensLimit": null,
                  "newSystemPrompt": null,
                  "newModelConfigKey": "pro",
                  "newWebSearchEnabled": true,
                  "newFetchUrlEnabled": true,
                  "newSafetyCheckEnabled": true,
                  "newRoundsLimit": null,
                  "newDurationLimitMinutes": null,
                  "newPromptTokensLimit": null,
                  "operatorId": "700210",
                  "operatorName": "运营·智能体管理员",
                  "operatedAt": "2026-11-01T10:15:00"
                },
                {
                  "id": "3900000003222222",
                  "oldSystemPrompt": null,
                  "oldModelConfigKey": null,
                  "oldWebSearchEnabled": true,
                  "oldFetchUrlEnabled": true,
                  "oldSafetyCheckEnabled": true,
                  "oldRoundsLimit": null,
                  "oldDurationLimitMinutes": null,
                  "oldPromptTokensLimit": null,
                  "newSystemPrompt": null,
                  "newModelConfigKey": "flash",
                  "newWebSearchEnabled": true,
                  "newFetchUrlEnabled": true,
                  "newSafetyCheckEnabled": true,
                  "newRoundsLimit": null,
                  "newDurationLimitMinutes": null,
                  "newPromptTokensLimit": null,
                  "operatorId": "700100",
                  "operatorName": "运营·平台管理员",
                  "operatedAt": "2026-10-22T16:40:00"
                }
              ],
              "requestId": "req-e5f6g",
              "errors": null
            }
            """;

    /** 边缘调用点不存在（未知键——配置面只有四点，含已退场的 precheck）：HTTP 404 + 信封 code=4064（PRJ_064，域码 4）。 */
    private static final String PRJ_064_ERROR_ENVELOPE = """
            {
              "code": 4064,
              "message": "边缘调用点不存在（配置面只有 naming/compaction/classification/refinement 四点）",
              "data": null,
              "requestId": "req-e7h8i",
              "errors": null
            }
            """;

    /** 绑定的模型配置不存在（缺行——先在模型配置面建行）：HTTP 400 + 信封 code=4074（PRJ_074，域码 4）。 */
    private static final String PRJ_074_ERROR_ENVELOPE = """
            {
              "code": 4074,
              "message": "绑定的模型配置不存在：doubao-ultra（先在模型配置面建行）",
              "data": null,
              "requestId": "req-e9j0k",
              "errors": null
            }
            """;

    /** 绑定的模型配置已停用（启用该配置或改绑其他配置）：HTTP 400 + 信封 code=4075（PRJ_075，域码 4）。 */
    private static final String PRJ_075_ERROR_ENVELOPE = """
            {
              "code": 4075,
              "message": "绑定的模型配置已停用：doubao-flagship（启用该配置或改绑其他配置）",
              "data": null,
              "requestId": "req-e1k2l",
              "errors": null
            }
            """;

    /** 生成上限写法不对（小数——须整数）：HTTP 400 + 信封 code=4093（PRJ_093，域码 4，issue #155）。 */
    private static final String PRJ_093_ERROR_ENVELOPE = """
            {
              "code": 4093,
              "message": "生成上限写法不对：轮数上限收到 1.5——必须是整数（不限写 0、清空不传）",
              "data": null,
              "requestId": "req-p9r3",
              "errors": null
            }
            """;

    // ========== 配置读面（GET /agent-configs/{agentKey}：agentKey 字符串路径参数透传 + 23 件全绑定）==========

    @Test
    void given_agentKey_when_getConfig_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, wireUrl, new String[1]);

        appService.getConfig(AGENT_KEY);

        // agentKey 为字符串路径参数透传（main/executor 两把稳定键），admin 不解析不预校验——
        // 未知键由 provider 判 404 PRJ_033（spec #79）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/agent-configs/" + AGENT_KEY);
    }

    @Test
    void given_configEnvelope_when_getConfig_then_effectiveFlagsDefaultsTogglesAndWriterBound() {
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, new String[1], new String[1]);

        AiplatformAgentConfigResponse config = appService.getConfig(AGENT_KEY);

        // 信封正确拆开——证明 AGENT_CONFIG_TYPEREF 按 ApiResponse<…> 单对象反序列化；
        // 键两肢（稳定键 + 展示名 provider 自带 *Name）
        assertThat(config.agentKey()).isEqualTo(AGENT_KEY);
        assertThat(config.agentName()).isEqualTo("主智能体");

        // 生效值＝库覆盖（装配实取值）＋覆盖标记 true×2——「现在跑的是覆盖」；modelConfigKey
        // 语义＝模型配置语义键（ADR-0031，如 flash/pro——pro 为 flash 之上的运营覆盖）
        assertThat(config.systemPrompt()).startsWith("你是英语学习助手的主智能体");
        assertThat(config.modelConfigKey()).isEqualTo("pro");
        assertThat(config.systemPromptOverridden()).isTrue();
        assertThat(config.modelConfigKeyOverridden()).isTrue();

        // 枚举默认预览——清空覆盖即落此值（恢复默认前可先看落点）：与生效值不同源
        assertThat(config.defaultSystemPrompt()).contains("枚举默认全文");
        assertThat(config.defaultModelConfigKey()).isEqualTo("flash");

        // 增强工具开关存储态（一开一关代表面）＋内容安全审核开关（#714 关代表面）
        assertThat(config.webSearchEnabled()).isTrue();
        assertThat(config.fetchUrlEnabled()).isFalse();
        assertThat(config.safetyCheckEnabled()).isFalse();

        // 生成上限三件（#669）：生效值＝库覆盖＋三覆盖标记 true＋代码缺省预览
        assertThat(config.roundsLimit()).isEqualTo(300);
        assertThat(config.durationLimitMinutes()).isEqualTo(240);
        assertThat(config.promptTokensLimit()).isEqualTo(new BigInteger("400000000"));
        assertThat(config.roundsLimitOverridden()).isTrue();
        assertThat(config.durationLimitMinutesOverridden()).isTrue();
        assertThat(config.promptTokensLimitOverridden()).isTrue();
        assertThat(config.defaultRoundsLimit()).isEqualTo(0);
        assertThat(config.defaultDurationLimitMinutes()).isEqualTo(180);
        assertThat(config.defaultPromptTokensLimit()).isEqualTo(new BigInteger("500000000"));

        // 最近写者两肢＋写入时刻（LocalDateTime ISO 反序列化）
        assertThat(config.operatorId()).isEqualTo("700200");
        assertThat(config.operatorName()).isEqualTo("运营·技能管理员");
        assertThat(config.updatedAt()).isEqualTo("2026-09-22T14:30:00");
    }

    @Test
    void given_untouchedEnvelope_when_getConfig_then_allFallbackFacetsBound() {
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                CONFIG_UNTOUCHED_ENVELOPE, new String[1], new String[1]);

        AiplatformAgentConfigResponse config = appService.getConfig("executor");

        // 无覆盖行＝全回落（「现在跑的是默认」）：覆盖标记 false×2、生效值＝枚举默认
        // （executor 枚举默认配置键 flash）、开关缺省 true×2
        assertThat(config.agentKey()).isEqualTo("executor");
        assertThat(config.agentName()).isEqualTo("run 执行体");
        assertThat(config.systemPromptOverridden()).isFalse();
        assertThat(config.modelConfigKeyOverridden()).isFalse();
        assertThat(config.systemPrompt()).isEqualTo(config.defaultSystemPrompt());
        assertThat(config.modelConfigKey()).isEqualTo(config.defaultModelConfigKey()).isEqualTo("flash");
        assertThat(config.webSearchEnabled()).isTrue();
        assertThat(config.fetchUrlEnabled()).isTrue();
        // 无覆盖行：安全审核缺省 true、生成上限全回落代码缺省（0／180／5 亿）、三覆盖标记 false
        assertThat(config.safetyCheckEnabled()).isTrue();
        assertThat(config.roundsLimit()).isEqualTo(0);
        assertThat(config.durationLimitMinutes()).isEqualTo(180);
        assertThat(config.promptTokensLimit()).isEqualTo(new BigInteger("500000000"));
        assertThat(config.roundsLimitOverridden()).isFalse();
        assertThat(config.durationLimitMinutesOverridden()).isFalse();
        assertThat(config.promptTokensLimitOverridden()).isFalse();
        assertThat(config.defaultRoundsLimit()).isEqualTo(0);
        assertThat(config.defaultDurationLimitMinutes()).isEqualTo(180);
        assertThat(config.defaultPromptTokensLimit()).isEqualTo(new BigInteger("500000000"));

        // 从未配置：写者两肢与 updatedAt 全 null 如实绑定（全局 Jackson 含 null——契约断言
        // isNull 而非缺省）
        assertThat(config.operatorId()).isNull();
        assertThat(config.operatorName()).isNull();
        assertThat(config.updatedAt()).isNull();
    }

    // ========== 全量写（PUT /agent-configs/{agentKey}：四件命令体 + 回执与 GET 同形）==========

    @Test
    void given_updateCommand_when_updateConfig_then_wireUrlAndBodyMirrorProviderContract() throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, wireUrl, wireBody);

        appService.updateConfig(AGENT_KEY, new AiplatformAgentConfigUpdateCommand(
                "你是英语学习助手的主智能体：先判意图，再编排执行体。（库覆盖全文）",
                "pro", true, false, false,
                new BigDecimal("300"), new BigDecimal("240"), new BigDecimal("400000000")));

        // 出站 wire 形状逐字镜像 provider 契约：PUT /api/backoffice/agent-configs/{agentKey}，
        // 命令体 8 字段（覆盖两件＋工具开关两件＋内容安全审核开关＋生成上限三件）按 swagger
        // 声明序——逐字镜像 AgentConfigUpdateCommand 无增删（PUT 全量语义：请求体即覆盖态终态；
        // 缺省值会改写状态，调用方需先读后写、全量携带当前值；BFF 不代填）；modelConfigKey
        // 非空须在模型配置面有行且启用（缺行 400 PRJ_074/停用 400 PRJ_075，provider 即时
        // 校验裁决，admin 不预判）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/agent-configs/" + AGENT_KEY);
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable()
                .containsExactly("systemPrompt", "modelConfigKey", "webSearchEnabled", "fetchUrlEnabled",
                        "safetyCheckEnabled", "roundsLimit", "durationLimitMinutes", "promptTokensLimit");
        assertThat(body.path("systemPrompt").asText()).contains("先判意图");
        assertThat(body.path("modelConfigKey").asText()).isEqualTo("pro");
        assertThat(body.path("webSearchEnabled").asBoolean()).isTrue();
        assertThat(body.path("fetchUrlEnabled").asBoolean()).isFalse();
        assertThat(body.path("safetyCheckEnabled").asBoolean()).isFalse();
        assertThat(body.path("roundsLimit").asInt()).isEqualTo(300);
        assertThat(body.path("durationLimitMinutes").asInt()).isEqualTo(240);
        assertThat(body.path("promptTokensLimit").asLong()).isEqualTo(400000000L);
    }

    @Test
    void given_clearingCommand_when_updateConfig_then_nullsSerializedPresentNotOmitted() throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, new String[1], wireBody);

        // 清空覆盖＋开关缺省＋生成上限缺省：八件全 null 出站——null 在场而非缺省（全局
        // Jackson 含 null，技能安装 excludeDirs 先例）；provider 侧 null＝覆盖清空回落枚举
        // 默认 / 开关（含内容安全审核）缺省 true 开 / 生成上限回落代码缺省（装箱 Boolean
        // 与 BigDecimal 与 provider 命令同型，原生 boolean 会把缺省绑成 false 关，对缺省开
        // 的字段语义反了；配置键 null＝清空回落默认，即时校验对 null 放行）。
        // 回执信封是带覆盖值的 CONFIG_ENVELOPE——出站仍是 null，钉死 BFF 不做服务端回填
        // （缺省值会改写状态，调用方需先读后写、全量携带当前值）
        appService.updateConfig(AGENT_KEY,
                new AiplatformAgentConfigUpdateCommand(null, null, null, null, null, null, null, null));

        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable()
                .containsExactly("systemPrompt", "modelConfigKey", "webSearchEnabled", "fetchUrlEnabled",
                        "safetyCheckEnabled", "roundsLimit", "durationLimitMinutes", "promptTokensLimit");
        assertThat(body.path("systemPrompt").isNull()).isTrue();
        assertThat(body.path("modelConfigKey").isNull()).isTrue();
        assertThat(body.path("webSearchEnabled").isNull()).isTrue();
        assertThat(body.path("fetchUrlEnabled").isNull()).isTrue();
        assertThat(body.path("safetyCheckEnabled").isNull()).isTrue();
        assertThat(body.path("roundsLimit").isNull()).isTrue();
        assertThat(body.path("durationLimitMinutes").isNull()).isTrue();
        assertThat(body.path("promptTokensLimit").isNull()).isTrue();
    }

    @Test
    void given_fullWriteCommandWithDecimalLimit_when_updateConfig_then_decimalForwardedVerbatimForProviderPrj093()
            throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, new String[1], wireBody);

        // 生成上限三件照 provider 命令用 BigDecimal 承接：0／非负与小数原样出站（不截断、
        // 不预校验——小数由 provider 域面整性校验拒 400 PRJ_093 原文透传）
        appService.updateConfig(AGENT_KEY,
                new AiplatformAgentConfigUpdateCommand("新 prompt", "pro", true, true, true,
                        BigDecimal.ZERO, new BigDecimal("-1"), new BigDecimal("1.5")));

        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable()
                .containsExactly("systemPrompt", "modelConfigKey", "webSearchEnabled", "fetchUrlEnabled",
                        "safetyCheckEnabled", "roundsLimit", "durationLimitMinutes", "promptTokensLimit");
        assertThat(body.path("safetyCheckEnabled").asBoolean()).isTrue();
        assertThat(body.path("roundsLimit").decimalValue()).isEqualByComparingTo("0");
        assertThat(body.path("durationLimitMinutes").decimalValue()).isEqualByComparingTo("-1");
        assertThat(body.path("promptTokensLimit").decimalValue()).isEqualByComparingTo("1.5");
    }

    @Test
    void given_updateReceiptEnvelope_when_updateConfig_then_receiptSameShapeAsGet() {
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, new String[1], new String[1]);

        AiplatformAgentConfigResponse receipt = appService.updateConfig(AGENT_KEY,
                new AiplatformAgentConfigUpdateCommand("新 prompt", "pro", true, null, false,
                        new BigDecimal("300"), null, null));

        // 回执＝写入后读面（与 GET 同形——provider 落库后重读同一视图，admin 同形镜像）：
        // 23 件全绑定（覆盖行代表面）
        assertThat(receipt.agentKey()).isEqualTo(AGENT_KEY);
        assertThat(receipt.systemPromptOverridden()).isTrue();
        assertThat(receipt.modelConfigKey()).isEqualTo("pro");
        assertThat(receipt.modelConfigKeyOverridden()).isTrue();
        assertThat(receipt.defaultModelConfigKey()).isEqualTo("flash");
        assertThat(receipt.fetchUrlEnabled()).isFalse();
        assertThat(receipt.safetyCheckEnabled()).isFalse();
        assertThat(receipt.roundsLimit()).isEqualTo(300);
        assertThat(receipt.durationLimitMinutes()).isEqualTo(240);
        assertThat(receipt.promptTokensLimit()).isEqualTo(new BigInteger("400000000"));
        assertThat(receipt.roundsLimitOverridden()).isTrue();
        assertThat(receipt.promptTokensLimitOverridden()).isTrue();
        assertThat(receipt.defaultPromptTokensLimit()).isEqualTo(new BigInteger("500000000"));
        assertThat(receipt.operatorId()).isEqualTo("700200");
        assertThat(receipt.updatedAt()).isEqualTo("2026-09-22T14:30:00");
    }

    // ========== 变更留痕读面（GET /agent-configs/{agentKey}/traces：old*/new* 对 + 时间倒序裸 List）==========

    @Test
    void given_agentKey_when_listTraces_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                TRACES_ENVELOPE, wireUrl, new String[1]);

        appService.listTraces(AGENT_KEY);

        // 寻址同 GET 配置读面（agentKey 透传不预校验），留痕子路径 /traces 直挂
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/agent-configs/" + AGENT_KEY + "/traces");
    }

    @Test
    void given_tracesEnvelope_when_listTraces_then_oldNewPairsBoundInDescOrder() {
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                TRACES_ENVELOPE, new String[1], new String[1]);

        List<AiplatformAgentConfigTraceResponse> traces = appService.listTraces(AGENT_KEY);

        // 信封正确拆开——data 为裸 List（append-only 时间倒序，最近先；同技能更新留痕
        // List 直出同形）
        assertThat(traces).hasSize(2);

        // 首条最近（清空覆盖变更）：new prompt/配置/上限三件 null＝本次清空回落枚举默认或
        // 代码缺省（如实在场，全局 Jackson 含 null），old 快照＝此前覆盖值（回滚写回依据——
        // 读面可改就必须可回滚）＋开关五件＋操作者两肢＋时刻——20 件全绑定
        var latest = traces.get(0);
        assertThat(latest.id()).isEqualTo("3900000002222222");
        assertThat(latest.oldSystemPrompt()).isEqualTo("首次覆盖 prompt 全文");
        assertThat(latest.oldModelConfigKey()).isEqualTo("pro");
        assertThat(latest.oldWebSearchEnabled()).isTrue();
        assertThat(latest.oldFetchUrlEnabled()).isFalse();
        assertThat(latest.oldSafetyCheckEnabled()).isFalse();
        assertThat(latest.oldRoundsLimit()).isEqualTo(300);
        assertThat(latest.oldDurationLimitMinutes()).isEqualTo(240);
        assertThat(latest.oldPromptTokensLimit()).isEqualTo(new BigInteger("400000000"));
        assertThat(latest.newSystemPrompt()).isNull();
        assertThat(latest.newModelConfigKey()).isNull();
        assertThat(latest.newWebSearchEnabled()).isTrue();
        assertThat(latest.newFetchUrlEnabled()).isTrue();
        assertThat(latest.newSafetyCheckEnabled()).isTrue();
        assertThat(latest.newRoundsLimit()).isNull();
        assertThat(latest.newDurationLimitMinutes()).isNull();
        assertThat(latest.newPromptTokensLimit()).isNull();
        assertThat(latest.operatorId()).isEqualTo("700200");
        assertThat(latest.operatorName()).isEqualTo("运营·技能管理员");
        assertThat(latest.operatedAt()).isEqualTo("2026-09-22T14:30:00");

        // 次条更早（首次配置）：old prompt/配置/上限三件 null＝此前即缺省回落（回滚即把
        // null 写回），new 快照＝首条 old 的 prompt/配置/开关/上限各组——append-only 时间线
        // 首尾衔接（读面可改的各件同链）
        var earlier = traces.get(1);
        assertThat(earlier.id()).isEqualTo("3900000001111111");
        assertThat(earlier.oldSystemPrompt()).isNull();
        assertThat(earlier.oldModelConfigKey()).isNull();
        assertThat(earlier.oldWebSearchEnabled()).isTrue();
        assertThat(earlier.oldFetchUrlEnabled()).isTrue();
        assertThat(earlier.oldSafetyCheckEnabled()).isTrue();
        assertThat(earlier.oldRoundsLimit()).isNull();
        assertThat(earlier.oldDurationLimitMinutes()).isNull();
        assertThat(earlier.oldPromptTokensLimit()).isNull();
        assertThat(earlier.newSystemPrompt()).isEqualTo("首次覆盖 prompt 全文");
        assertThat(earlier.newModelConfigKey()).isEqualTo("pro");
        assertThat(earlier.newWebSearchEnabled()).isTrue();
        assertThat(earlier.newFetchUrlEnabled()).isFalse();
        assertThat(earlier.newSafetyCheckEnabled()).isFalse();
        assertThat(earlier.newRoundsLimit()).isEqualTo(300);
        assertThat(earlier.newDurationLimitMinutes()).isEqualTo(240);
        assertThat(earlier.newPromptTokensLimit()).isEqualTo(new BigInteger("400000000"));
        assertThat(earlier.operatorId()).isEqualTo("700100");
        assertThat(earlier.operatorName()).isEqualTo("运营·平台管理员");
        assertThat(earlier.operatedAt()).isEqualTo("2026-09-10T09:05:00");
    }

    // ========== 错误族透传（PRJ_033/034 数字业务码，不映射）==========

    @Test
    void given_prj033ErrorEnvelope_when_anyEndpoint_then_passThroughWithoutMapping() {
        // 两座以外 agentKey（代表键取已退役的第三座 designer）由 provider 裁决（admin 不预检
        // agentKey 字符串路径参数）：读面/全量写/留痕读面三端点同语义——HTTP 404 + 数字
        // 业务码 4033（PRJ_033＝域码 4×1000＋33）+ provider message 原样
        assertPrj033Passthrough("config");
        assertPrj033Passthrough("update");
        assertPrj033Passthrough("traces");
    }

    /** 断言 PRJ_033 经指定端点族透传：HTTP 404＋数字业务码 4033＋message 原样。 */
    private static void assertPrj033Passthrough(String endpoint) {
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithErrorTransport(
                404, PRJ_033_ERROR_ENVELOPE, new String[1]);

        var invocation = switch (endpoint) {
            case "config" -> (Runnable) () -> appService.getConfig("designer");
            case "update" -> (Runnable) () -> appService.updateConfig("designer",
                    new AiplatformAgentConfigUpdateCommand(null, null, null, null, null, null, null, null));
            case "traces" -> (Runnable) () -> appService.listTraces("designer");
            default -> throw new IllegalArgumentException("未知端点族: " + endpoint);
        };

        assertThatThrownBy(invocation::run)
                .as("PRJ_033（数字业务码 4033）应经 %s 透传", endpoint)
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4033);
                    assertThat(upstream.getMessage())
                            .isEqualTo("智能体不存在（运营配置面只有 main/executor 两座智能体）");
                });
    }

    @Test
    void given_prj034ErrorEnvelope_when_updateConfig_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithErrorTransport(
                400, PRJ_034_ERROR_ENVELOPE, new String[1]);

        // 操作者缺头由 provider 域面守卫拦截（配置变更必留痕，admin 不拦——透传断言即证据）：
        // HTTP 400 + 数字业务码 4034（PRJ_034＝域码 4×1000＋34）+ provider message 原样
        assertThatThrownBy(() -> appService.updateConfig(AGENT_KEY,
                new AiplatformAgentConfigUpdateCommand("新 prompt", null, null, null, null, null, null, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4034);
                    assertThat(upstream.getMessage()).isEqualTo("操作者不能为空");
                });
    }

    @Test
    void given_prj093ErrorEnvelope_when_updateConfig_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithErrorTransport(
                400, PRJ_093_ERROR_ENVELOPE, new String[1]);

        // 生成上限小数（#669）由 provider 域面整性校验拦——admin 不预校验不映射：HTTP 400 +
        // 数字业务码 4093（PRJ_093＝域码 4×1000＋93）+ provider message 原文
        assertThatThrownBy(() -> appService.updateConfig(AGENT_KEY,
                new AiplatformAgentConfigUpdateCommand("新 prompt", null, null, null, null,
                        new BigDecimal("1.5"), null, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4093);
                    assertThat(upstream.getMessage())
                            .isEqualTo("生成上限写法不对：轮数上限收到 1.5——必须是整数（不限写 0、清空不传）");
                });
    }

    // ========== 边缘调用点配置读面（GET /agent-configs/edge/{edgeKey}：值面仅配置键，8 件全绑定）==========

    @Test
    void given_edgeKey_when_getEdgeModelConfig_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                EDGE_CONFIG_ENVELOPE, wireUrl, new String[1]);

        appService.getEdgeModelConfig("refinement");

        // edgeKey 为字符串路径参数透传（四把稳定键 naming/compaction/classification/refinement），
        // 子路径 /edge/ 直挂两座端点同前缀——admin 不解析不预校验，未知键（含已退场的
        // precheck）由 provider 判 404 PRJ_064（#366）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/agent-configs/edge/refinement");
    }

    @Test
    void given_edgeConfigEnvelope_when_getEdgeModelConfig_then_eightFacetsBound() {
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                EDGE_CONFIG_ENVELOPE, new String[1], new String[1]);

        var config = appService.getEdgeModelConfig("refinement");

        // 值面仅配置键一件（#366 同表收编——无 prompt/工具开关）：键两肢＋生效值＝库覆盖
        // pro＋覆盖标记 true＋代码缺省预览 flash（AgentEdgePoint 定死——一次性轻调用不默认
        // 占用较重的配置）＋
        // 最近写者两肢＋写入时刻（LocalDateTime ISO 反序列化）
        assertThat(config.agentKey()).isEqualTo("refinement");
        assertThat(config.agentName()).isEqualTo("候选经验提炼");
        assertThat(config.modelConfigKey()).isEqualTo("pro");
        assertThat(config.modelConfigKeyOverridden()).isTrue();
        assertThat(config.defaultModelConfigKey()).isEqualTo("flash");
        assertThat(config.operatorId()).isEqualTo("700210");
        assertThat(config.operatorName()).isEqualTo("运营·智能体管理员");
        assertThat(config.updatedAt()).isEqualTo("2026-11-01T10:15:00");
    }

    @Test
    void given_untouchedEdgeEnvelope_when_getEdgeModelConfig_then_allFallbackFacetsBound() {
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                EDGE_CONFIG_UNTOUCHED_ENVELOPE, new String[1], new String[1]);

        var config = appService.getEdgeModelConfig("classification");

        // 无覆盖行＝全回落：覆盖标记 false、生效配置键＝代码缺省 flash、写者两肢与 updatedAt
        // 全 null 如实绑定（全局 Jackson 含 null——契约断言 isNull 而非缺省）
        assertThat(config.agentKey()).isEqualTo("classification");
        assertThat(config.agentName()).isEqualTo("入口分类");
        assertThat(config.modelConfigKeyOverridden()).isFalse();
        assertThat(config.modelConfigKey()).isEqualTo(config.defaultModelConfigKey()).isEqualTo("flash");
        assertThat(config.operatorId()).isNull();
        assertThat(config.operatorName()).isNull();
        assertThat(config.updatedAt()).isNull();
    }

    // ========== 边缘调用点配置写（PUT /agent-configs/edge/{edgeKey}：单字段窄命令体 + 回执与 GET 同形）==========

    @Test
    void given_edgeUpdateCommand_when_updateEdgeModel_then_wireUrlAndBodyMirrorProviderContract() throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                EDGE_CONFIG_ENVELOPE, wireUrl, wireBody);

        appService.updateEdgeModel("refinement", new AiplatformEdgeModelUpdateCommand("pro"));

        // 出站 wire 形状逐字镜像 provider 契约：PUT /api/backoffice/agent-configs/edge/{edgeKey}，
        // 命令体 {modelConfigKey} 单字段——窄形拒绝误带（边缘点无 prompt/开关语义，provider
        // EdgeModelUpdateCommand 同形）；配置键即时校验同两座口径（缺行 400 PRJ_074、停用
        // 400 PRJ_075——provider 裁决，admin 不预判）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/agent-configs/edge/refinement");
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly("modelConfigKey");
        assertThat(body.path("modelConfigKey").asText()).isEqualTo("pro");
    }

    @Test
    void given_clearingEdgeCommand_when_updateEdgeModel_then_nullSerializedPresentNotOmitted() throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                EDGE_CONFIG_UNTOUCHED_ENVELOPE, new String[1], wireBody);

        // 清空覆盖：modelConfigKey null 出站——null 在场而非缺省（全局 Jackson 含 null）；
        // provider 侧 null/缺省/纯空白＝清空覆盖回落代码缺省 flash（即时校验对 null 放行）
        appService.updateEdgeModel("refinement", new AiplatformEdgeModelUpdateCommand(null));

        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly("modelConfigKey");
        assertThat(body.path("modelConfigKey").isNull()).isTrue();
    }

    @Test
    void given_edgeReceiptEnvelope_when_updateEdgeModel_then_receiptSameShapeAsGet() {
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                EDGE_CONFIG_ENVELOPE, new String[1], new String[1]);

        var receipt = appService.updateEdgeModel("refinement", new AiplatformEdgeModelUpdateCommand("pro"));

        // 回执＝写入后读面（与 GET 同形——provider 落库后重读同一视图，admin 同形镜像）
        assertThat(receipt.agentKey()).isEqualTo("refinement");
        assertThat(receipt.modelConfigKey()).isEqualTo("pro");
        assertThat(receipt.modelConfigKeyOverridden()).isTrue();
        assertThat(receipt.defaultModelConfigKey()).isEqualTo("flash");
        assertThat(receipt.operatorId()).isEqualTo("700210");
    }

    // ========== 边缘调用点留痕读面（GET /agent-configs/edge/{edgeKey}/traces：快照列与两座同形）==========

    @Test
    void given_edgeKey_when_listEdgeModelTraces_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                EDGE_TRACES_ENVELOPE, wireUrl, new String[1]);

        appService.listEdgeModelTraces("refinement");

        // 寻址同 edge 读面（edgeKey 透传不预校验），留痕子路径 /traces 直挂——快照列与两座
        // 同形（provider 同 DTO 复用，边缘行非配置快照件恒缺省态）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/agent-configs/edge/refinement/traces");
    }

    @Test
    void given_edgeTracesEnvelope_when_listEdgeModelTraces_then_configColumnOnlyChangesMapped() {
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithStubTransport(
                EDGE_TRACES_ENVELOPE, new String[1], new String[1]);

        List<AiplatformAgentConfigTraceResponse> traces = appService.listEdgeModelTraces("refinement");

        // data 为裸 List（append-only 时间倒序，最近先）；快照列与两座同形——只有配置列在动
        // （首条 flash→pro），prompt null、三开关恒 true、生成上限三件 null＝边缘行结构性缺省态（provider 边缘写
        // 把非配置覆盖列结构性归缺省）
        assertThat(traces).hasSize(2);

        var latest = traces.get(0);
        assertThat(latest.id()).isEqualTo("3900000003333333");
        assertThat(latest.oldModelConfigKey()).isEqualTo("flash");
        assertThat(latest.newModelConfigKey()).isEqualTo("pro");
        assertThat(latest.oldSystemPrompt()).isNull();
        assertThat(latest.newSystemPrompt()).isNull();
        assertThat(latest.oldWebSearchEnabled()).isTrue();
        assertThat(latest.newWebSearchEnabled()).isTrue();
        assertThat(latest.oldFetchUrlEnabled()).isTrue();
        assertThat(latest.newFetchUrlEnabled()).isTrue();
        // #714／#669 新增留痕件在边缘行恒缺省态：安全审核 true、生成上限三件 null
        assertThat(latest.oldSafetyCheckEnabled()).isTrue();
        assertThat(latest.newSafetyCheckEnabled()).isTrue();
        assertThat(latest.oldRoundsLimit()).isNull();
        assertThat(latest.newRoundsLimit()).isNull();
        assertThat(latest.oldDurationLimitMinutes()).isNull();
        assertThat(latest.newDurationLimitMinutes()).isNull();
        assertThat(latest.oldPromptTokensLimit()).isNull();
        assertThat(latest.newPromptTokensLimit()).isNull();
        assertThat(latest.operatorId()).isEqualTo("700210");
        assertThat(latest.operatorName()).isEqualTo("运营·智能体管理员");
        assertThat(latest.operatedAt()).isEqualTo("2026-11-01T10:15:00");

        // 次条更早（首次配置）：old 配置 null＝此前即代码缺省 flash（回滚即把 null 写回）——
        // 留痕链衔接：次条 new flash＝首条 old（换配置前值）
        var earlier = traces.get(1);
        assertThat(earlier.oldModelConfigKey()).isNull();
        assertThat(earlier.newModelConfigKey()).isEqualTo("flash");
        assertThat(earlier.oldSafetyCheckEnabled()).isTrue();
        assertThat(earlier.newSafetyCheckEnabled()).isTrue();
        assertThat(earlier.oldRoundsLimit()).isNull();
        assertThat(earlier.newRoundsLimit()).isNull();
        assertThat(earlier.oldDurationLimitMinutes()).isNull();
        assertThat(earlier.newDurationLimitMinutes()).isNull();
        assertThat(earlier.oldPromptTokensLimit()).isNull();
        assertThat(earlier.newPromptTokensLimit()).isNull();
        assertThat(earlier.operatorId()).isEqualTo("700100");
        assertThat(earlier.operatedAt()).isEqualTo("2026-10-22T16:40:00");
    }

    // ========== 错误族透传（PRJ_064 边缘点不存在 / PRJ_074 缺行 / PRJ_075 停用——数字业务码，不映射）==========

    @Test
    void given_prj064ErrorEnvelope_when_anyEdgeEndpoint_then_passThroughWithoutMapping() {
        // 未知键（代表键取已退场的 precheck）由 provider 裁决（admin 不预检 edgeKey 字符串
        // 路径参数，不内置键域清单）：边缘三端点同语义——HTTP 404 + 数字业务码 4064
        // （PRJ_064＝域码 4×1000＋64）+ provider message 原样
        assertPrj064Passthrough("config");
        assertPrj064Passthrough("update");
        assertPrj064Passthrough("traces");
    }

    /** 断言 PRJ_064 经指定边缘端点族透传：HTTP 404＋数字业务码 4064＋message 原样。 */
    private static void assertPrj064Passthrough(String endpoint) {
        var appService = AiplatformWireTestSupport.agentConfigAppServiceWithErrorTransport(
                404, PRJ_064_ERROR_ENVELOPE, new String[1]);

        var invocation = switch (endpoint) {
            case "config" -> (Runnable) () -> appService.getEdgeModelConfig("precheck");
            case "update" -> (Runnable) () -> appService.updateEdgeModel("precheck",
                    new AiplatformEdgeModelUpdateCommand(null));
            case "traces" -> (Runnable) () -> appService.listEdgeModelTraces("precheck");
            default -> throw new IllegalArgumentException("未知端点族: " + endpoint);
        };

        assertThatThrownBy(invocation::run)
                .as("PRJ_064（数字业务码 4064）应经边缘 %s 透传", endpoint)
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4064);
                    assertThat(upstream.getMessage()).isEqualTo(
                            "边缘调用点不存在（配置面只有 naming/compaction/classification/refinement 四点）");
                });
    }

    @Test
    void given_prj074Or075ErrorEnvelope_when_configBindingRejected_then_passThroughWithoutMapping() {
        // 配置键即时校验（#367）的负例契约：错值配置键写不进去（不再靠留痕回滚兜底）——
        // 两座全量写与边缘写同口径。
        // 缺行（PRJ_074＝4074）：HTTP 400 + provider message 原样
        var missingConfig = AiplatformWireTestSupport.agentConfigAppServiceWithErrorTransport(
                400, PRJ_074_ERROR_ENVELOPE, new String[1]);
        assertThatThrownBy(() -> missingConfig.updateConfig(AGENT_KEY,
                new AiplatformAgentConfigUpdateCommand("新 prompt", "doubao-ultra", null, null, null,
                        null, null, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4074);
                    assertThat(upstream.getMessage())
                            .isEqualTo("绑定的模型配置不存在：doubao-ultra（先在模型配置面建行）");
                });

        // 停用（PRJ_075＝4075）：边缘写腿同口径——HTTP 400 + provider message 原样
        var disabledConfig = AiplatformWireTestSupport.agentConfigAppServiceWithErrorTransport(
                400, PRJ_075_ERROR_ENVELOPE, new String[1]);
        assertThatThrownBy(() -> disabledConfig.updateEdgeModel("refinement",
                new AiplatformEdgeModelUpdateCommand("doubao-flagship")))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4075);
                    assertThat(upstream.getMessage())
                            .isEqualTo("绑定的模型配置已停用：doubao-flagship（启用该配置或改绑其他配置）");
                });
    }
}
