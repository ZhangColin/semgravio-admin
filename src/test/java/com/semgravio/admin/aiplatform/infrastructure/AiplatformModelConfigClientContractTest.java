package com.semgravio.admin.aiplatform.infrastructure;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformModelConfigResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformModelConfigTraceResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * aiplatform 模型配置域（语义键 CRUD＋变更留痕）的 wire 契约测试（对接 aiplatform #554 改名，
 * 父 spec #137 阶段 1——issue #138；字段级口径＝#660 成稿评论＋运行实例 swagger
 * {@code /v3/api-docs} 2026-12-01 实读）。
 *
 * <p>本测试是 #111 B2 {@code AiplatformModelTierClientContractTest} 的整体替换面：旧路径
 * {@code /model-tiers} 六端点平台已拆，由 {@code /model-configs} 六个同形端点顶替——路径段与
 * 载荷字段 {@code tierKey→configKey}，并随 #370 深度思考开关扩 {@code thinkingEnabled} 一族。</p>
 *
 * <p>契约事实（2026-12-01 对照 swagger {@code BackofficeModelConfigController} /
 * {@code BackofficeModelConfigResponse} / {@code BackofficeModelConfigTraceResponse} /
 * {@code ModelConfigCreateCommand} / {@code ModelConfigUpdateCommand}，provider 源
 * {@code ProjectMessage} 错误文案现行字串，开发库 {@code prj_model_configs} 种子行实值）：</p>
 * <ul>
 *   <li>六端点均包 {@code ApiResponse<T>} 信封，按信封反序列化取 {@code .data()}：清单/
 *       留痕 data 为<strong>裸 List</strong>（配置行/留痕行有界，List 直出不造分页）；
 *       单行/创建/更新回执同形（单对象）；删除回执 {@code ApiResponse<Void>}（data null
 *       ——信封即回执，同通道删除口形制）。</li>
 *   <li>读面行（10 件）：{@code configKey}（语义键＝引用腿——绑定面〔两座智能体/边缘点〕
 *       绑定的就是它）＋{@code providerKey}（所属通道键＝模型串前缀腿）＋{@code modelName}
 *       （实际模型名——版本升级改此处指向、全部引用自动跟上）＋{@code displayName}
 *       （运营显示名，null＝回落语义键展示）＋{@code enabled}（原生 boolean 恒在场——
 *       停用＝既有绑定装配报错 PRJ_061、新绑定被即时校验拒绝 PRJ_075）＋
 *       {@code thinkingEnabled}（原生 boolean——深度思考开关 #370，跟配置/模型走、缺省
 *       false＝显式关）＋{@code inputModalities}（#154/#711 支持输入模态 string[]，空数组＝
 *       未填＝当作不支持看图）＋最近写者两肢（null＝种子/迁移写入）＋{@code updatedAt}。</li>
 *   <li>创建命令体（7 件）：{@code {configKey, providerKey, modelName, displayName, enabled,
 *       thinkingEnabled, inputModalities}}——逐字镜像 {@code ModelConfigCreateCommand}（#154
 *       补 inputModalities）。语义键随体（已存在
 *       409 PRJ_068）；所属通道必须已有行（400 PRJ_071——先建通道再挂配置）；modelName
 *       必填（400 PRJ_070）；displayName 可空（＝回落语义键）；enabled/thinkingEnabled
 *       <strong>Boolean 装箱</strong>——null 出站在场＝provider 缺省（enabled 缺省 true、
 *       thinkingEnabled 缺省 false），若北向用原生 boolean 缺省会落成 false（enabled 语义
 *       反了）。创建即落痕（old 全 null）；建行即可被绑定。</li>
 *   <li>更新命令体（6 件）：{@code {providerKey, modelName, displayName, enabled,
 *       thinkingEnabled, inputModalities}}——逐字镜像 {@code ModelConfigUpdateCommand}（#154
 *       补 inputModalities）。providerKey/modelName/displayName 终态全量替换（displayName
 *       null/空白＝清显示名回落语义键）；enabled/thinkingEnabled <strong>缺省＝保持现值</strong>
 *       （可空肢在 wire 请求体上保真——null 出站在场＝保持现值，不臆造默认值；停用档换模型名
 *       /换通道不被意外复启、开思考的档换模型名不被意外关，显式 true/false 才翻转）；
 *       inputModalities null／缺省＝保持现值、显式空数组＝清空为不支持（两态在 wire 上原样
 *       区分，不归一不代填）。判定全在 provider 侧，admin 零推导。</li>
 *   <li>留痕行（16 件）：{@code id}（TSID 十进制串）＋old&#42;/new&#42; 六件对（providerKey/
 *       modelName/displayName/enabled/thinkingEnabled/inputModalities——oldEnabled/
 *       oldThinkingEnabled/newEnabled/newThinkingEnabled 为 Boolean 装箱、inputModalities
 *       为可空字符串数组，创建痕 old 全 null、删除痕 new 全 null；newDisplayName null＝本次
 *       清空回落语义键）＋操作者两肢＋{@code operatedAt}。
 *       append-only 跨行存活（行删除后留痕仍可读）；<strong>留痕读面不要求行存在</strong>
 *       ——未知键空清单 200 非 404（空清单＝从未有行，行读面负责 404 判别）。</li>
 *   <li>错误透传（PRJ 域码 4×1000＋序号）：PRJ_066→4066（404 配置不存在——单行/更新/删除
 *       三端点同语义；留痕读面不 404）；PRJ_068→4068（409 语义键已存在——创建）；PRJ_070→
 *       4070（400 字段不完整 providerKey/modelName 必填——创建/更新）；PRJ_071→4071
 *       （400 所属通道不存在——创建/更新，先建通道行）；PRJ_073→4073（409 仍被智能体
 *       运营配置绑定——删除，先改绑或清空绑定再删）；PRJ_034→4034（400 操作者不能为
 *       空——创建/更新/删除写操作必留痕，admin 不拦）——fail-fast 原样透传，admin 不映射
 *       不翻译。文案随改名换词（「模型档位」→「模型配置」/「档位配置」→「配置」）。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire 反序列化
 * ——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP
 * 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformModelConfigClientContractTest {

    /** 配置语义键（开发库种子两档之一）：flash 快模型档（两座智能体 modelConfigKey 的现行引用腿）。 */
    private static final String CONFIG_KEY = "flash";

    /**
     * aiplatform GET /api/backoffice/model-configs 的真实成功响应形状（开发库种子两档
     * 代表面，按键序）：flash（快模型档）/pro（强模型档）——均挂 deepseek 现役唯一通道、
     * enabled true、thinkingEnabled false（#370 缺省显式关）、最近写者 null＝种子写入。
     * data 为裸 List。
     */
    private static final String CONFIGS_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "configKey": "flash",
                  "providerKey": "deepseek",
                  "modelName": "deepseek-flash",
                  "displayName": "快模型档",
                  "enabled": true,
                  "thinkingEnabled": false,
                  "inputModalities": ["text", "image"],
                  "operatorId": null,
                  "operatorName": null,
                  "updatedAt": "2026-11-20T13:37:22"
                },
                {
                  "configKey": "pro",
                  "providerKey": "deepseek",
                  "modelName": "deepseek-v4-pro",
                  "displayName": "强模型档",
                  "enabled": true,
                  "thinkingEnabled": false,
                  "inputModalities": [],
                  "operatorId": null,
                  "operatorName": null,
                  "updatedAt": "2026-11-20T13:37:22"
                }
              ],
              "requestId": "req-mc1a2b",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/model-configs/{configKey} 与 POST/PUT 回执的真实成功响应
     * 形状（运维中代表面）：flash 升版＋开思考后现值＋最近写者两肢俱全（区别于种子行 null）。
     */
    private static final String CONFIG_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "configKey": "flash",
                "providerKey": "deepseek",
                "modelName": "deepseek-v4-flash-ga-261031",
                "displayName": "快模型档",
                "enabled": true,
                "thinkingEnabled": true,
                "inputModalities": ["text", "image"],
                "operatorId": "700210",
                "operatorName": "运营·智能体管理员",
                "updatedAt": "2026-11-02T15:20:00"
              },
              "requestId": "req-mc3c4d",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/model-configs/{configKey}/traces 的真实成功响应形状：
     * 裸 List、append-only 时间倒序（最近先）。四痕覆盖四形且留痕链衔接：首条＝开思考痕
     * （thinkingEnabled false→true，其余四肢两侧同值——#370 开关跟配置走的独立变更）；
     * 次条＝升模型版本痕（modelName 260501→260731，换通道/显示名/启用态/思考开关不动
     * ——语义键与模型版本解耦的核心语义）；三条＝创建痕（old 五件全 null——行此前不存在）；
     * 四条＝删除痕（new 五件全 null——行已不存在，留痕跨行存活）。oldEnabled/
     * oldThinkingEnabled/newEnabled/newThinkingEnabled 为 Boolean 装箱。
     */
    private static final String CONFIG_TRACES_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "id": "3910000006666666",
                  "oldProviderKey": "deepseek",
                  "oldModelName": "deepseek-v4-flash-ga-260731",
                  "oldDisplayName": "快模型档",
                  "oldEnabled": true,
                  "oldThinkingEnabled": false,
                  "oldInputModalities": ["text", "image"],
                  "newProviderKey": "deepseek",
                  "newModelName": "deepseek-v4-flash-ga-260731",
                  "newDisplayName": "快模型档",
                  "newEnabled": true,
                  "newThinkingEnabled": true,
                  "newInputModalities": ["text", "image"],
                  "operatorId": "700210",
                  "operatorName": "运营·智能体管理员",
                  "operatedAt": "2026-11-02T15:20:00"
                },
                {
                  "id": "3910000005555555",
                  "oldProviderKey": "deepseek",
                  "oldModelName": "deepseek-v4-flash-ga-260501",
                  "oldDisplayName": "快模型档",
                  "oldEnabled": true,
                  "oldThinkingEnabled": false,
                  "oldInputModalities": ["text"],
                  "newProviderKey": "deepseek",
                  "newModelName": "deepseek-v4-flash-ga-260731",
                  "newDisplayName": "快模型档",
                  "newEnabled": true,
                  "newThinkingEnabled": false,
                  "newInputModalities": ["text", "image"],
                  "operatorId": "700210",
                  "operatorName": "运营·智能体管理员",
                  "operatedAt": "2026-11-02T15:00:00"
                },
                {
                  "id": "3910000004444444",
                  "oldProviderKey": null,
                  "oldModelName": null,
                  "oldDisplayName": null,
                  "oldEnabled": null,
                  "oldThinkingEnabled": null,
                  "oldInputModalities": null,
                  "newProviderKey": "deepseek",
                  "newModelName": "deepseek-v4-flash-ga-260501",
                  "newDisplayName": "快模型档",
                  "newEnabled": true,
                  "newThinkingEnabled": false,
                  "newInputModalities": ["text"],
                  "operatorId": "700100",
                  "operatorName": "运营·平台管理员",
                  "operatedAt": "2026-10-20T10:00:00"
                },
                {
                  "id": "3910000007777777",
                  "oldProviderKey": "deepseek",
                  "oldModelName": "deepseek-v4-flash-ga-260731",
                  "oldDisplayName": "快模型档",
                  "oldEnabled": true,
                  "oldThinkingEnabled": true,
                  "oldInputModalities": ["text", "image"],
                  "newProviderKey": null,
                  "newModelName": null,
                  "newDisplayName": null,
                  "newEnabled": null,
                  "newThinkingEnabled": null,
                  "newInputModalities": null,
                  "operatorId": "700210",
                  "operatorName": "运营·智能体管理员",
                  "operatedAt": "2026-11-01T09:30:00"
                }
              ],
              "requestId": "req-mc5e6f",
              "errors": null
            }
            """;

    /** 删除回执（ApiResponse<Void>——data null，信封即回执）：删成无面。 */
    private static final String VOID_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": null,
              "requestId": "req-mc7g8h",
              "errors": null
            }
            """;

    /** 配置不存在：HTTP 404 + 信封 code=4066（PRJ_066，域码 4——单行/更新/删除同语义；留痕读面不 404）。 */
    private static final String PRJ_066_ERROR_ENVELOPE = """
            {
              "code": 4066,
              "message": "模型配置不存在",
              "data": null,
              "requestId": "req-mci1j2",
              "errors": null
            }
            """;

    /** 语义键已存在：HTTP 409 + 信封 code=4068（PRJ_068——创建）。 */
    private static final String PRJ_068_ERROR_ENVELOPE = """
            {
              "code": 4068,
              "message": "模型配置已存在（语义键唯一——改既有档走 PUT）",
              "data": null,
              "requestId": "req-mck3l4",
              "errors": null
            }
            """;

    /** 字段不完整：HTTP 400 + 信封 code=4070（PRJ_070——创建/更新，providerKey/modelName 必填）。 */
    private static final String PRJ_070_ERROR_ENVELOPE = """
            {
              "code": 4070,
              "message": "配置字段不完整（providerKey/modelName 必填）",
              "data": null,
              "requestId": "req-mcm5n6",
              "errors": null
            }
            """;

    /** 所属通道不存在：HTTP 400 + 信封 code=4071（PRJ_071——创建/更新，先建通道行）。 */
    private static final String PRJ_071_ERROR_ENVELOPE = """
            {
              "code": 4071,
              "message": "配置所属的模型供应商通道不存在：kimi（先建通道行）",
              "data": null,
              "requestId": "req-mco7p8",
              "errors": null
            }
            """;

    /** 仍被绑定引用（悬空绑定拦截）：HTTP 409 + 信封 code=4073（PRJ_073——删除）。 */
    private static final String PRJ_073_ERROR_ENVELOPE = """
            {
              "code": 4073,
              "message": "该配置仍被智能体运营配置绑定，先改绑或清空绑定再删（临时下线用停用不删行）",
              "data": null,
              "requestId": "req-mcq9r0",
              "errors": null
            }
            """;

    /** 操作者缺头（写操作必留痕——域面守卫拦）：HTTP 400 + 信封 code=4034（PRJ_034）。 */
    private static final String PRJ_034_ERROR_ENVELOPE = """
            {
              "code": 4034,
              "message": "操作者不能为空",
              "data": null,
              "requestId": "req-mcs1t2",
              "errors": null
            }
            """;

    // ========== 清单读面（GET /model-configs：裸 List + enabled=true 键集＝绑定下拉数据源）==========

    @Test
    void given_configsRead_when_listConfigs_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                CONFIGS_ENVELOPE, wireUrl, new String[1]);

        appService.listConfigs();

        // 出站 wire 形状逐字镜像 provider 契约：GET /api/backoffice/model-configs（裸顶层、
        // 无查询参数——配置行有界不造分页；键序归 provider 排序，admin 不重排）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/model-configs");
    }

    @Test
    void given_configsEnvelope_when_listConfigs_then_configRowShapeBoundWithSeedValues() {
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                CONFIGS_ENVELOPE, new String[1], new String[1]);

        List<AiplatformModelConfigResponse> configs = appService.listConfigs();

        // 信封正确拆开——证明 MODEL_CONFIG_LIST_TYPEREF 按 ApiResponse<List<…>> 裸 List
        // 反序列化；两档行（开发库种子：flash/pro 按键序）
        assertThat(configs).hasSize(2);

        // 配置行形态钉死：语义键/实际模型名/所属通道/显示名/启用态/深度思考开关——
        // enabled=true 键集即绑定下拉数据源与改配置写口即时校验放行值域
        var flash = configs.get(0);
        assertThat(flash.configKey()).isEqualTo("flash");
        assertThat(flash.providerKey()).isEqualTo("deepseek");
        assertThat(flash.modelName()).isEqualTo("deepseek-flash");
        assertThat(flash.displayName()).isEqualTo("快模型档");
        assertThat(flash.enabled()).isTrue();
        assertThat(flash.thinkingEnabled()).isFalse();
        assertThat(flash.inputModalities()).containsExactly("text", "image");
        // 种子写入：最近写者两肢 null
        assertThat(flash.operatorId()).isNull();
        assertThat(flash.operatorName()).isNull();
        assertThat(flash.updatedAt()).isEqualTo("2026-11-20T13:37:22");

        // pro 强模型档：语义键与实际模型名解耦——版本升级改 modelName 指向、configKey 不动
        var pro = configs.get(1);
        assertThat(pro.configKey()).isEqualTo("pro");
        assertThat(pro.modelName()).isEqualTo("deepseek-v4-pro");
        assertThat(pro.displayName()).isEqualTo("强模型档");
        assertThat(pro.enabled()).isTrue();
        assertThat(pro.thinkingEnabled()).isFalse();
        // 空数组＝未填＝当作不支持看图（#711 三态：有值/空数组）
        assertThat(pro.inputModalities()).isEmpty();
    }

    // ========== 单行读面（GET /model-configs/{configKey}：configKey 路径参数透传）==========

    @Test
    void given_configKey_when_getConfig_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, wireUrl, new String[1]);

        appService.getConfig(CONFIG_KEY);

        // configKey 为字符串路径参数透传（寻址键即绑定引用腿），admin 不解析不预校验——
        // 未知键由 provider 判 404 PRJ_066
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/model-configs/" + CONFIG_KEY);
    }

    @Test
    void given_configEnvelope_when_getConfig_then_nineFacetsBound() {
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, new String[1], new String[1]);

        AiplatformModelConfigResponse config = appService.getConfig(CONFIG_KEY);

        // 信封正确拆开——证明 MODEL_CONFIG_TYPEREF 按 ApiResponse<…> 单对象反序列化；
        // 九件全绑定（运维中代表面：升版＋开思考后现值＋最近写者俱全）
        assertThat(config.configKey()).isEqualTo("flash");
        assertThat(config.providerKey()).isEqualTo("deepseek");
        assertThat(config.modelName()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(config.displayName()).isEqualTo("快模型档");
        assertThat(config.enabled()).isTrue();
        assertThat(config.thinkingEnabled()).isTrue();
        assertThat(config.inputModalities()).containsExactly("text", "image");
        assertThat(config.operatorId()).isEqualTo("700210");
        assertThat(config.operatorName()).isEqualTo("运营·智能体管理员");
        assertThat(config.updatedAt()).isEqualTo("2026-11-02T15:20:00");
    }

    // ========== 创建（POST /model-configs：六件命令体——语义键随体、displayName 可空、两开关装箱）==========

    @Test
    void given_createCommand_when_createConfig_then_wireUrlAndBodyMirrorProviderContract() throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, wireUrl, wireBody);

        // 勾选入库复用配置创建写口（remote-models 口径）：modelName 填所选条目 modelId、
        // 语义键人工命名——远端清单建议入库条的落库正路
        appService.createConfig(new AiplatformModelConfigCreateCommand(
                "doubao-lite", "deepseek", "doubao-seed-2-1-flash-250615", "豆包轻量", true, true,
                List.of("text", "image")));

        // 出站 wire 形状逐字镜像 provider 契约：POST /api/backoffice/model-configs，
        // 命令体 {configKey, providerKey, modelName, displayName, enabled, thinkingEnabled,
        // inputModalities} 七字段——逐字镜像 ModelConfigCreateCommand（字段序同 swagger），无增删
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/model-configs");
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly(
                "configKey", "providerKey", "modelName", "displayName", "enabled", "thinkingEnabled",
                "inputModalities");
        assertThat(body.path("configKey").asText()).isEqualTo("doubao-lite");
        assertThat(body.path("providerKey").asText()).isEqualTo("deepseek");
        assertThat(body.path("modelName").asText()).isEqualTo("doubao-seed-2-1-flash-250615");
        assertThat(body.path("displayName").asText()).isEqualTo("豆包轻量");
        assertThat(body.path("enabled").asBoolean()).isTrue();
        assertThat(body.path("thinkingEnabled").asBoolean()).isTrue();
        assertThat(body.path("inputModalities").size()).isEqualTo(2);
        assertThat(body.path("inputModalities").get(0).asText()).isEqualTo("text");
        assertThat(body.path("inputModalities").get(1).asText()).isEqualTo("image");
    }

    @Test
    void given_createCommandWithDefaults_when_createConfig_then_nullsSerializedPresentNotOmitted() throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, new String[1], wireBody);

        // 暂不配显示名（＝回落语义键）＋enabled/thinkingEnabled 缺省（provider 缺省 true/
        // false）：三肢 null 出站——null 在场而非缺省（全局 Jackson 含 null，通道创建先例）；
        // 两开关装箱 Boolean 与 provider 命令同型——原生 boolean 会把 enabled 缺省绑成
        // false 停用，语义反了
        appService.createConfig(new AiplatformModelConfigCreateCommand(
                "doubao-lite", "deepseek", "doubao-seed-2-1-flash-250615", null, null, null, null));

        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly(
                "configKey", "providerKey", "modelName", "displayName", "enabled", "thinkingEnabled",
                "inputModalities");
        assertThat(body.path("displayName").isNull()).isTrue();
        assertThat(body.path("enabled").isNull()).isTrue();
        assertThat(body.path("thinkingEnabled").isNull()).isTrue();
        assertThat(body.path("inputModalities").isNull()).isTrue();
    }

    @Test
    void given_createReceiptEnvelope_when_createConfig_then_receiptBoundAsGet() {
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, new String[1], new String[1]);

        AiplatformModelConfigResponse receipt = appService.createConfig(
                new AiplatformModelConfigCreateCommand(
                        "flash", "deepseek", "deepseek-v4-flash-ga-261031", "快模型档", null, null,
                        List.of("text", "image")));

        // 回执与 GET 同形（provider 落库后重读同一视图）：十件全绑定
        assertThat(receipt.configKey()).isEqualTo("flash");
        assertThat(receipt.modelName()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(receipt.enabled()).isTrue();
        assertThat(receipt.thinkingEnabled()).isTrue();
        assertThat(receipt.inputModalities()).containsExactly("text", "image");
        assertThat(receipt.operatorId()).isEqualTo("700210");
    }

    // ========== 更新（PUT /model-configs/{configKey}：终态替换＋两开关缺省＝保持现值，wire 保真）==========

    @Test
    void given_updateCommandWithExplicitLimbs_when_updateConfig_then_wireUrlAndBodyMirrorProviderContract()
            throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, wireUrl, wireBody);

        // 升模型版本（方舟名带日期后缀、季度级更新）＝改配置行指向，全部引用自动跟上；
        // 显式 false＝有意停用；显式 true＝有意开思考
        appService.updateConfig(CONFIG_KEY, new AiplatformModelConfigUpdateCommand(
                "deepseek", "deepseek-v4-flash-ga-261031", "快模型档", false, true,
                List.of("text", "image")));

        // 出站 wire 形状逐字镜像 provider 契约：PUT /api/backoffice/model-configs/{configKey}，
        // 命令体 {providerKey, modelName, displayName, enabled, thinkingEnabled, inputModalities}
        // 六字段——逐字镜像 ModelConfigUpdateCommand（字段序同 swagger）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/model-configs/" + CONFIG_KEY);
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly(
                "providerKey", "modelName", "displayName", "enabled", "thinkingEnabled",
                "inputModalities");
        assertThat(body.path("providerKey").asText()).isEqualTo("deepseek");
        assertThat(body.path("modelName").asText()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(body.path("displayName").asText()).isEqualTo("快模型档");
        assertThat(body.path("enabled").asBoolean()).isFalse();
        assertThat(body.path("thinkingEnabled").asBoolean()).isTrue();
        assertThat(body.path("inputModalities").size()).isEqualTo(2);
        assertThat(body.path("inputModalities").get(0).asText()).isEqualTo("text");
        assertThat(body.path("inputModalities").get(1).asText()).isEqualTo("image");
    }

    @Test
    void given_updateCommandWithDefaultedLimbs_when_updateConfig_then_displayNameClearsAndTwoSwitchesKeepCurrentOnWire()
            throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, new String[1], wireBody);

        // 只升模型版本：displayName null＝清显示名回落语义键（终态替换语义——null 即清空，
        // 区别于通道 apiKey 的「null＝保持现值」）；enabled/thinkingEnabled 缺省＝保持现值
        // ——null 出站在场（全局 Jackson 含 null），不臆造默认值；停用档升版不被意外复启、
        // 开思考的档升版不被意外关
        appService.updateConfig(CONFIG_KEY, new AiplatformModelConfigUpdateCommand(
                "deepseek", "deepseek-v4-flash-ga-261031", null, null, null, null));

        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly(
                "providerKey", "modelName", "displayName", "enabled", "thinkingEnabled",
                "inputModalities");
        assertThat(body.path("providerKey").asText()).isEqualTo("deepseek");
        assertThat(body.path("modelName").asText()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(body.path("displayName").isNull()).isTrue();
        assertThat(body.path("enabled").isNull()).isTrue();
        assertThat(body.path("thinkingEnabled").isNull()).isTrue();
        assertThat(body.path("inputModalities").isNull()).isTrue();
    }

    @Test
    void given_updateCommandWithNullVsEmptyInputModalities_when_updateConfig_then_wireDistinguishesNullKeepFromEmptyClear()
            throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, new String[1], wireBody);

        // null／缺省＝保持现值：原样出站 null 在场（不归一成 []）
        appService.updateConfig(CONFIG_KEY, new AiplatformModelConfigUpdateCommand(
                "deepseek", "deepseek-v4-flash-ga-261031", "快模型档", null, null, null));
        var keepBody = new ObjectMapper().readTree(wireBody[0]);
        assertThat(keepBody.has("inputModalities")).isTrue();
        assertThat(keepBody.path("inputModalities").isNull()).isTrue();

        // 显式空数组＝清空为不支持：原样出站 []（不归一成 null）
        appService.updateConfig(CONFIG_KEY, new AiplatformModelConfigUpdateCommand(
                "deepseek", "deepseek-v4-flash-ga-261031", "快模型档", null, null, List.of()));
        var clearBody = new ObjectMapper().readTree(wireBody[0]);
        assertThat(clearBody.path("inputModalities").isArray()).isTrue();
        assertThat(clearBody.path("inputModalities")).isEmpty();
        assertThat(clearBody.path("inputModalities").isNull()).isFalse();
    }

    @Test
    void given_updateReceiptEnvelope_when_updateConfig_then_receiptSameShapeAsGet() {
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                CONFIG_ENVELOPE, new String[1], new String[1]);

        AiplatformModelConfigResponse receipt = appService.updateConfig(CONFIG_KEY,
                new AiplatformModelConfigUpdateCommand("deepseek",
                        "deepseek-v4-flash-ga-261031", "快模型档", null, null, null));

        // 回执＝写入后读面（与 GET 同形——provider 落库后重读同一视图）：十件全绑定
        assertThat(receipt.modelName()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(receipt.thinkingEnabled()).isTrue();
        assertThat(receipt.inputModalities()).containsExactly("text", "image");
        assertThat(receipt.operatorName()).isEqualTo("运营·智能体管理员");
    }

    // ========== 删除（DELETE /model-configs/{configKey}：DELETE 动词＋无请求体）==========

    @Test
    void given_configKey_when_deleteConfig_then_wireUrlMirrorsProviderContractWithNoBody() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                VOID_ENVELOPE, wireUrl, wireBody);

        appService.deleteConfig(CONFIG_KEY);

        // DELETE 动词唯一出口（openApiClient.delete 无 body 参数）、无请求体（wireBody 记 null
        // ——stub delete 分支钉死）；回执 ApiResponse<Void> data null 信封即回执
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/model-configs/" + CONFIG_KEY);
        assertThat(wireBody[0]).isNull();
    }

    // ========== 留痕读面（GET /model-configs/{configKey}/traces：前后快照＋创建/删除痕 null 形）==========

    @Test
    void given_configKey_when_listConfigTraces_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                CONFIG_TRACES_ENVELOPE, wireUrl, new String[1]);

        appService.listTraces(CONFIG_KEY);

        // 寻址同 GET 单行读面（configKey 透传不预校验），留痕子路径 /traces 直挂——
        // 留痕读面不要求行存在（未知键空清单 200 非 404，行读面负责 404 判别）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/model-configs/" + CONFIG_KEY + "/traces");
    }

    @Test
    void given_configTracesEnvelope_when_listConfigTraces_then_fourFormsBoundWithCreateDeleteNullShapes() {
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithStubTransport(
                CONFIG_TRACES_ENVELOPE, new String[1], new String[1]);

        List<AiplatformModelConfigTraceResponse> traces = appService.listTraces(CONFIG_KEY);

        // 信封正确拆开——data 为裸 List（append-only 时间倒序，最近先）；四痕覆盖四形
        assertThat(traces).hasSize(4);

        // 首条最近（开思考痕）：thinkingEnabled false→true 独立变更——其余四肢两侧同值在场
        //（#370 开关跟配置走：开态影响首轮延迟/质量/token，按档细测后开启）
        var thinkingOn = traces.get(0);
        assertThat(thinkingOn.id()).isEqualTo("3910000006666666");
        assertThat(thinkingOn.oldThinkingEnabled()).isFalse();
        assertThat(thinkingOn.newThinkingEnabled()).isTrue();
        assertThat(thinkingOn.oldProviderKey()).isEqualTo(thinkingOn.newProviderKey());
        assertThat(thinkingOn.oldModelName()).isEqualTo(thinkingOn.newModelName());
        assertThat(thinkingOn.oldDisplayName()).isEqualTo("快模型档");
        assertThat(thinkingOn.newDisplayName()).isEqualTo("快模型档");
        assertThat(thinkingOn.oldEnabled()).isTrue();
        assertThat(thinkingOn.newEnabled()).isTrue();
        assertThat(thinkingOn.oldInputModalities()).containsExactly("text", "image");
        assertThat(thinkingOn.newInputModalities()).containsExactly("text", "image");
        assertThat(thinkingOn.operatorId()).isEqualTo("700210");
        assertThat(thinkingOn.operatorName()).isEqualTo("运营·智能体管理员");
        assertThat(thinkingOn.operatedAt()).isEqualTo("2026-11-02T15:20:00");

        // 次条（升模型版本痕）：modelName 260501→260731、providerKey/displayName/enabled/
        // thinkingEnabled 两侧同值——语义键与模型版本解耦的核心证据（改一处指向、全部引用
        // 自动跟上）
        var upgraded = traces.get(1);
        assertThat(upgraded.id()).isEqualTo("3910000005555555");
        assertThat(upgraded.oldModelName()).isEqualTo("deepseek-v4-flash-ga-260501");
        assertThat(upgraded.newModelName()).isEqualTo("deepseek-v4-flash-ga-260731");
        assertThat(upgraded.oldProviderKey()).isEqualTo("deepseek");
        assertThat(upgraded.newProviderKey()).isEqualTo("deepseek");
        assertThat(upgraded.newDisplayName()).isEqualTo("快模型档");
        assertThat(upgraded.newEnabled()).isTrue();
        assertThat(upgraded.oldThinkingEnabled()).isFalse();
        assertThat(upgraded.newThinkingEnabled()).isFalse();
        assertThat(upgraded.oldInputModalities()).containsExactly("text");
        assertThat(upgraded.newInputModalities()).containsExactly("text", "image");

        // 三条（创建痕）：old 五件全 null——行此前不存在（创建即落痕 old 全 null）；
        // 留痕链衔接：创建痕 new modelName＝升版痕 old modelName（append-only 时间线诚实可查）
        var created = traces.get(2);
        assertThat(created.id()).isEqualTo("3910000004444444");
        assertThat(created.oldProviderKey()).isNull();
        assertThat(created.oldModelName()).isNull();
        assertThat(created.oldDisplayName()).isNull();
        assertThat(created.oldEnabled()).isNull();
        assertThat(created.oldThinkingEnabled()).isNull();
        assertThat(created.oldInputModalities()).isNull();
        assertThat(created.newProviderKey()).isEqualTo("deepseek");
        assertThat(created.newModelName()).isEqualTo("deepseek-v4-flash-ga-260501");
        assertThat(created.newDisplayName()).isEqualTo("快模型档");
        assertThat(created.newEnabled()).isTrue();
        assertThat(created.newThinkingEnabled()).isFalse();
        assertThat(created.newInputModalities()).containsExactly("text");
        assertThat(created.newModelName()).isEqualTo(upgraded.oldModelName());
        assertThat(created.operatorId()).isEqualTo("700100");
        assertThat(created.operatedAt()).isEqualTo("2026-10-20T10:00:00");

        // 四条（删除痕）：new 五件全 null——行已不存在；留痕跨行存活（append-only 历史事实
        // 不随行消失）；开思考痕 new thinkingEnabled true＝删除痕 old thinkingEnabled true（链衔接）
        var deleted = traces.get(3);
        assertThat(deleted.id()).isEqualTo("3910000007777777");
        assertThat(deleted.oldProviderKey()).isEqualTo("deepseek");
        assertThat(deleted.oldModelName()).isEqualTo("deepseek-v4-flash-ga-260731");
        assertThat(deleted.oldDisplayName()).isEqualTo("快模型档");
        assertThat(deleted.oldEnabled()).isTrue();
        assertThat(deleted.oldThinkingEnabled()).isTrue();
        assertThat(deleted.oldThinkingEnabled()).isEqualTo(thinkingOn.newThinkingEnabled());
        assertThat(deleted.oldInputModalities()).containsExactly("text", "image");
        assertThat(deleted.newProviderKey()).isNull();
        assertThat(deleted.newModelName()).isNull();
        assertThat(deleted.newDisplayName()).isNull();
        assertThat(deleted.newEnabled()).isNull();
        assertThat(deleted.newThinkingEnabled()).isNull();
        assertThat(deleted.newInputModalities()).isNull();
        assertThat(deleted.operatedAt()).isEqualTo("2026-11-01T09:30:00");
    }

    // ========== 错误族透传（PRJ_066/068/070/071/073/034 数字业务码，不映射）==========

    @Test
    void given_prj073ErrorEnvelope_when_deleteConfig_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithErrorTransport(
                409, PRJ_073_ERROR_ENVELOPE, new String[1]);

        // 悬空绑定拦截（先改绑或清空绑定再删——临时下线用停用不删行）：HTTP 409 +
        // 数字业务码 4073（PRJ_073＝域码 4×1000＋73）+ provider message 原样——admin
        // 不映射不翻译（绑定引用面在 provider 的 prj_agent_configs，BFF 不前置查询不代判）
        assertThatThrownBy(() -> appService.deleteConfig(CONFIG_KEY))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(4073);
                    assertThat(upstream.getMessage())
                            .isEqualTo("该配置仍被智能体运营配置绑定，先改绑或清空绑定再删（临时下线用停用不删行）");
                });
    }

    @Test
    void given_prj068ErrorEnvelope_when_createConfig_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithErrorTransport(
                409, PRJ_068_ERROR_ENVELOPE, new String[1]);

        // 语义键已存在（语义键唯一——改既有档走 PUT）：HTTP 409 + 数字业务码 4068（PRJ_068）
        assertThatThrownBy(() -> appService.createConfig(new AiplatformModelConfigCreateCommand(
                "flash", "deepseek", "deepseek-v4-flash-ga-261031", null, null, null, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(4068);
                    assertThat(upstream.getMessage())
                            .isEqualTo("模型配置已存在（语义键唯一——改既有档走 PUT）");
                });
    }

    @Test
    void given_prj071ErrorEnvelope_when_createOrUpdateConfig_then_passThroughWithoutMapping() {
        // 所属通道不存在（FK 裸错的读面化——先建通道行再挂配置）：创建/更新同语义——
        // HTTP 400 + 数字业务码 4071（PRJ_071）
        assertPrj071Passthrough("create");
        assertPrj071Passthrough("update");
    }

    /** 断言 PRJ_071 经创建/更新透传：HTTP 400＋数字业务码 4071＋message 原样。 */
    private static void assertPrj071Passthrough(String endpoint) {
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithErrorTransport(
                400, PRJ_071_ERROR_ENVELOPE, new String[1]);

        var invocation = switch (endpoint) {
            case "create" -> (Runnable) () -> appService.createConfig(
                    new AiplatformModelConfigCreateCommand("kimi-lite", "kimi", "kimi-k2-261031", null, null, null, null));
            case "update" -> (Runnable) () -> appService.updateConfig("flash",
                    new AiplatformModelConfigUpdateCommand("kimi", "kimi-k2-261031", null, null, null, null));
            default -> throw new IllegalArgumentException("未知端点族: " + endpoint);
        };

        assertThatThrownBy(invocation::run)
                .as("PRJ_071（数字业务码 4071）应经 %s 透传", endpoint)
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4071);
                    assertThat(upstream.getMessage())
                            .isEqualTo("配置所属的模型供应商通道不存在：kimi（先建通道行）");
                });
    }

    @Test
    void given_prj070ErrorEnvelope_when_createOrUpdateConfig_then_passThroughWithoutMapping() {
        // 字段不完整（providerKey/modelName 必填）——创建/更新同语义：HTTP 400 +
        // 数字业务码 4070（PRJ_070）
        assertPrj070Passthrough("create");
        assertPrj070Passthrough("update");
    }

    /** 断言 PRJ_070 经创建/更新透传：HTTP 400＋数字业务码 4070＋message 原样。 */
    private static void assertPrj070Passthrough(String endpoint) {
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithErrorTransport(
                400, PRJ_070_ERROR_ENVELOPE, new String[1]);

        var invocation = switch (endpoint) {
            case "create" -> (Runnable) () -> appService.createConfig(
                    new AiplatformModelConfigCreateCommand("doubao-lite", "deepseek", null, null, null, null, null));
            case "update" -> (Runnable) () -> appService.updateConfig("flash",
                    new AiplatformModelConfigUpdateCommand(null, null, null, null, null, null));
            default -> throw new IllegalArgumentException("未知端点族: " + endpoint);
        };

        assertThatThrownBy(invocation::run)
                .as("PRJ_070（数字业务码 4070）应经 %s 透传", endpoint)
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4070);
                    assertThat(upstream.getMessage()).isEqualTo("配置字段不完整（providerKey/modelName 必填）");
                });
    }

    @Test
    void given_prj066ErrorEnvelope_when_configRowEndpoints_then_passThroughWithoutMapping() {
        // 未知键由 provider 裁决（admin 不预检 configKey 字符串路径参数）：单行/更新/删除
        // 三端点同语义——HTTP 404 + 数字业务码 4066（PRJ_066）+ message 原样。留痕读面
        // 不在族内（provider 行为：不要求行存在——未知键空清单 200 非 404，空清单＝
        // 从未有行，行读面负责 404 判别）
        assertPrj066Passthrough("detail");
        assertPrj066Passthrough("update");
        assertPrj066Passthrough("delete");
    }

    /** 断言 PRJ_066 经行族端点透传：HTTP 404＋数字业务码 4066＋message 原样。 */
    private static void assertPrj066Passthrough(String endpoint) {
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithErrorTransport(
                404, PRJ_066_ERROR_ENVELOPE, new String[1]);

        var invocation = switch (endpoint) {
            case "detail" -> (Runnable) () -> appService.getConfig("doubao-lite");
            case "update" -> (Runnable) () -> appService.updateConfig("doubao-lite",
                    new AiplatformModelConfigUpdateCommand("deepseek",
                            "doubao-seed-2-1-flash-250615", null, null, null, null));
            case "delete" -> (Runnable) () -> appService.deleteConfig("doubao-lite");
            default -> throw new IllegalArgumentException("未知端点族: " + endpoint);
        };

        assertThatThrownBy(invocation::run)
                .as("PRJ_066（数字业务码 4066）应经 %s 透传", endpoint)
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4066);
                    assertThat(upstream.getMessage()).isEqualTo("模型配置不存在");
                });
    }

    @Test
    void given_prj034ErrorEnvelope_when_writeActions_then_passThroughWithoutMapping() {
        // 操作者缺头由 provider 域面守卫拦截（写操作必留痕，admin 不拦——透传断言即证据）：
        // 创建/更新/删除三写口同语义——HTTP 400 + 数字业务码 4034（PRJ_034）
        assertPrj034Passthrough("create");
        assertPrj034Passthrough("update");
        assertPrj034Passthrough("delete");
    }

    /** 断言 PRJ_034 经三写口透传：HTTP 400＋数字业务码 4034＋message 原样。 */
    private static void assertPrj034Passthrough(String endpoint) {
        var appService = AiplatformWireTestSupport.modelConfigAppServiceWithErrorTransport(
                400, PRJ_034_ERROR_ENVELOPE, new String[1]);

        var invocation = switch (endpoint) {
            case "create" -> (Runnable) () -> appService.createConfig(
                    new AiplatformModelConfigCreateCommand(
                            "doubao-lite", "deepseek", "doubao-seed-2-1-flash-250615", null, null, null, null));
            case "update" -> (Runnable) () -> appService.updateConfig("flash",
                    new AiplatformModelConfigUpdateCommand("deepseek",
                            "deepseek-v4-flash-ga-261031", null, null, null, null));
            case "delete" -> (Runnable) () -> appService.deleteConfig("flash");
            default -> throw new IllegalArgumentException("未知端点族: " + endpoint);
        };

        assertThatThrownBy(invocation::run)
                .as("PRJ_034（数字业务码 4034）应经 %s 透传", endpoint)
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4034);
                    assertThat(upstream.getMessage()).isEqualTo("操作者不能为空");
                });
    }
}
