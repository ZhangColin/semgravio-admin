package com.semgravio.admin.aiplatform.infrastructure;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformAgentToolToggleCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformAgentToolResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformAgentToolSlotResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * aiplatform 工具面域（槽位清单＋增强工具开关）的 wire 契约测试（对接 aiplatform
 * #252 技能线 T6，issue #85；#721 生成内核行＋槽位写口，issue #156）。
 *
 * <p>契约事实（2026-12-15 对照运行实例 swagger {@code /v3/api-docs} 实读＋源码
 * {@code BackofficeAgentToolController} / {@code BackofficeAgentToolAppService} /
 * {@code BackofficeAgentToolResponse} / {@code BackofficeAgentToolSlotResponse} /
 * {@code AgentToolToggleCommand} / {@code AgentTool} / {@code AgentToolKind} 核实；
 * #721 起清单返回两行：main（主智能体：骨架＋增强）与 executor（run 执行体／生成内核：
 * 同名增强两件，开关与 main 各自独立、缺省开））：</p>
 * <ul>
 *   <li>三端点均包 {@code ApiResponse<T>} 信封，按信封反序列化取 {@code .data()}：GET
 *       {@code /agent-tools} data 为<strong>裸 List</strong>（main＋executor 两行，有界——
 *       List 直出同形，不造分页）；PUT {@code /agent-tools/{toolName}}（旧路径，等价 main
 *       行）与 PUT {@code /agent-tools/{slot}/{toolName}}（按槽位）回执均为单工具行
 *       （与清单嵌套行同形——provider 回执即该工具行）。</li>
 *   <li>槽位行（3 件）：{@code slot}（与技能槽位同键，main/executor 两座）＋
 *       {@code slotName}＋{@code tools[]}。呈现序 provider 定死＝平台资产
 *       （{@code AgentTool} 枚举声明序）——admin 原样保序。</li>
 *   <li>工具行（4 件）：{@code name}（注册名＝按名寻址键）＋{@code kind}（类别名<strong>字符串</strong>
 *       SKELETON／ENHANCEMENT／HARNESS_BUILTIN——开关判定正本，admin 不映射枚举）＋
 *       {@code enabled}（provider 原生 boolean <strong>恒在场</strong>：骨架/harness 内建恒
 *       true；增强按运营配置生效态——false＝在册但退出装配面）＋{@code description}。</li>
 *   <li>PUT 命令体（1 件）：{@code {enabled}}——逐字镜像 {@code AgentToolToggleCommand}，
 *       <strong>Boolean 装箱</strong>（provider 命令同型）＋provider 侧 {@code @RequestBody(required=false)}
 *       缺 body 容忍：null 出站在场（全局 Jackson 含 null）＝provider 判缺目标态 400
 *       PRJ_037（无缺省翻转语义），若北向用原生 boolean 缺省会落成 false（关）凭空制造一次写。</li>
 *   <li>错误透传（PRJ 域码 4×1000＋序号）：PRJ_035→4035（404 该槽位工具不存在——清单读面
 *       即全集）；PRJ_036→4036（403 骨架/harness 内建不开放开关——ADR-0021 编排权不下放配置）；
 *       PRJ_037→4037（400 开关目标态必填）；PRJ_034→4034（400 操作者不能为空——开关写必留痕，
 *       缺头域面守卫拦，admin 不拦）——fail-fast 原样透传，admin 不映射不翻译。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire 反序列化
 *——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP
 * 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformAgentToolClientContractTest {

    /** 增强工具注册名之一（AgentTool 枚举实值）：web_search=联网搜索——开关代表面。 */
    private static final String TOOL_NAME = "web_search";
    /** 生成内核槽位稳定键（AgentProfile.EXECUTOR）：#721 起同名增强两件独立开关。 */
    private static final String SLOT_EXECUTOR = "executor";

    /**
     * aiplatform GET /api/backoffice/agent-tools 的真实成功响应形状（#721 两行代表面）：
     * main 槽平台资产八件——六骨架（问答 ask_user、需求文档落盘 savePrd、列/读工作区文件、
     * 查项目事实、读文档 read_document）恒挂载＋两增强（fetch_url 关态代表：在册但退出装配面、
     * web_search 开）；executor 槽生成内核两件同名增强（开关各自独立、本例两件开态）。
     * 行值全取 provider 源码实值（AgentTool 枚举声明序/名/描述）。
     */
    private static final String INVENTORY_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "slot": "main",
                  "slotName": "主智能体",
                  "tools": [
                    {"name": "ask_user", "kind": "SKELETON", "enabled": true,
                     "description": "每轮一问的澄清工具（问答挂起的唯一起源——编排链路）"},
                    {"name": "savePrd", "kind": "SKELETON", "enabled": true,
                     "description": "PRD 产出/修订落盘＋业务登记（需求侧判定的观测面——编排链路）"},
                    {"name": "list_workspace_files", "kind": "SKELETON", "enabled": true,
                     "description": "工作区文件清单（答询查证只读件）"},
                    {"name": "read_workspace_file", "kind": "SKELETON", "enabled": true,
                     "description": "读工作区文件内容（答询查证只读件）"},
                    {"name": "query_project_facts", "kind": "SKELETON", "enabled": true,
                     "description": "查项目事实含系统访问地址（答询查证只读件）"},
                    {"name": "fetch_url", "kind": "ENHANCEMENT", "enabled": false,
                     "description": "读用户贴的 http/https 地址内容（外部资料，取数口安全底线兜底——增强可关）"},
                    {"name": "web_search", "kind": "ENHANCEMENT", "enabled": true,
                     "description": "自主搜索调研补缺口（增强可关——成本与滥用可控）"},
                    {"name": "read_document", "kind": "SKELETON", "enabled": true,
                     "description": "读项目资料与消息附件中的文档（缺省转文字、长文档目录分次读、可指定页/图——三处共用，不设开关）"}
                  ]
                },
                {
                  "slot": "executor",
                  "slotName": "run 执行体",
                  "tools": [
                    {"name": "fetch_url", "kind": "ENHANCEMENT", "enabled": true,
                     "description": "生成内核读网页（与主智能体同一工具；后台内核行单独开关，缺省开）"},
                    {"name": "web_search", "kind": "ENHANCEMENT", "enabled": true,
                     "description": "生成内核联网搜索（与主智能体同一工具；后台内核行单独开关，缺省开——用量归这一场生成）"}
                  ]
                }
              ],
              "requestId": "req-at1i2o",
              "errors": null
            }
            """;

    /**
     * aiplatform PUT /api/backoffice/agent-tools/{toolName} 的真实成功回执形状：开关后工具行
     * （与清单嵌套行同形）——本例 web_search 关（enabled=false＝退出装配面）。
     */
    private static final String TOGGLE_RECEIPT_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "name": "web_search",
                "kind": "ENHANCEMENT",
                "enabled": false,
                "description": "自主搜索调研补缺口（增强可关——成本与滥用可控）"
              },
              "requestId": "req-at3t4g",
              "errors": null
            }
            """;

    /**
     * aiplatform PUT /api/backoffice/agent-tools/executor/web_search 的真实成功回执形状：
     * 开关后生成内核工具行（与清单 executor 行嵌套元素同形）——本例关态。
     */
    private static final String SLOT_TOGGLE_RECEIPT_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "name": "web_search",
                "kind": "ENHANCEMENT",
                "enabled": false,
                "description": "生成内核联网搜索（与主智能体同一工具；后台内核行单独开关，缺省开——用量归这一场生成）"
              },
              "requestId": "req-at3t4h",
              "errors": null
            }
            """;

    /** 工具不存在（清单读面即全集）：HTTP 404 + 信封 code=4035（PRJ_035，域码 4）。 */
    private static final String PRJ_035_ERROR_ENVELOPE = """
            {
              "code": 4035,
              "message": "工具不存在（工具面按注册名寻址，清单读面即全集）",
              "data": null,
              "requestId": "req-at5o5l",
              "errors": null
            }
            """;

    /** 骨架/harness 内建不开放开关（编排权不下放配置）：HTTP 403 + 信封 code=4036（PRJ_036，域码 4）。 */
    private static final String PRJ_036_ERROR_ENVELOPE = """
            {
              "code": 4036,
              "message": "该工具不开放开关（骨架/harness 内建结构性锁死——编排权不下放配置）",
              "data": null,
              "requestId": "req-at7s6e",
              "errors": null
            }
            """;

    /** 开关目标态必填（无缺省翻转语义）：HTTP 400 + 信封 code=4037（PRJ_037，域码 4）。 */
    private static final String PRJ_037_ERROR_ENVELOPE = """
            {
              "code": 4037,
              "message": "开关目标态必填（enabled=true/false）",
              "data": null,
              "requestId": "req-at9e7a",
              "errors": null
            }
            """;

    /** 操作者缺头（开关写必留痕——域面守卫拦）：HTTP 400 + 信封 code=4034（PRJ_034，域码 4）。 */
    private static final String PRJ_034_ERROR_ENVELOPE = """
            {
              "code": 4034,
              "message": "操作者不能为空",
              "data": null,
              "requestId": "req-at1r4c",
              "errors": null
            }
            """;

    // ========== 工具面清单（GET /agent-tools：main＋executor 两行裸 List + 嵌套工具行全绑定）==========

    @Test
    void given_noParams_when_listToolSlots_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithStubTransport(
                INVENTORY_ENVELOPE, wireUrl, new String[1]);

        appService.listToolSlots();

        // 清单无路径参数无查询参数——根路径直出（有界 List，admin 不造分页不过滤）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/agent-tools");
    }

    @Test
    void given_inventoryEnvelope_when_listToolSlots_then_mainAndExecutorSlotsWithKindsAndToggleStatesBound() {
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithStubTransport(
                INVENTORY_ENVELOPE, new String[1], new String[1]);

        List<AiplatformAgentToolSlotResponse> slots = appService.listToolSlots();

        // 信封正确拆开——data 为裸 List，保序透传（呈现序 provider 定死＝main 后 executor）。
        // #721 起两槽均有实行集；已拆的 subagent 槽不得回潮
        assertThat(slots).hasSize(2);
        assertThat(slots.get(0).slot()).isEqualTo("main");
        assertThat(slots.get(0).slotName()).isEqualTo("主智能体");

        // main 槽平台资产八件（呈现序＝AgentTool 枚举声明序）：六骨架恒挂载＋
        // 两增强按运营配置生效态——fetch_url 关态代表（false＝在册但退出装配面）
        List<AiplatformAgentToolResponse> tools = slots.get(0).tools();
        assertThat(tools.stream().map(AiplatformAgentToolResponse::name)).containsExactly(
                "ask_user", "savePrd", "list_workspace_files", "read_workspace_file",
                "query_project_facts", "fetch_url", "web_search", "read_document");
        assertThat(tools.stream().map(AiplatformAgentToolResponse::kind)).containsExactly(
                "SKELETON", "SKELETON", "SKELETON", "SKELETON", "SKELETON", "ENHANCEMENT",
                "ENHANCEMENT", "SKELETON");
        assertThat(tools.get(0).enabled()).isTrue();
        assertThat(tools.get(0).description()).contains("澄清工具");
        assertThat(tools.get(5).enabled()).isFalse();
        assertThat(tools.get(5).description()).contains("增强可关");
        assertThat(tools.get(6).enabled()).isTrue();
        assertThat(tools.get(7).description()).contains("读项目资料");

        // executor 槽（生成内核，run 执行体）：同名增强两件、各自开关行——本 fixture 两件开态，
        // 与 main 行 fetch_url 关态互不影响（两行原样透传不合并）
        var executor = slots.get(1);
        assertThat(executor.slot()).isEqualTo(SLOT_EXECUTOR);
        assertThat(executor.slotName()).isEqualTo("run 执行体");
        assertThat(executor.tools().stream().map(AiplatformAgentToolResponse::name))
                .containsExactly("fetch_url", "web_search");
        assertThat(executor.tools().stream().map(AiplatformAgentToolResponse::kind))
                .containsExactly("ENHANCEMENT", "ENHANCEMENT");
        assertThat(executor.tools().get(0).enabled()).isTrue();
        assertThat(executor.tools().get(0).description()).contains("生成内核读网页");
        assertThat(executor.tools().get(1).enabled()).isTrue();
        assertThat(executor.tools().get(1).description()).contains("生成内核联网搜索");
    }

    // ========== 增强工具开关（旧 PUT /agent-tools/{toolName} 等价 main 行：单字段命令体 + 回执同形清单行）==========

    @Test
    void given_toggleCommand_when_toggleTool_then_wireUrlAndBodyMirrorProviderContract() throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithStubTransport(
                TOGGLE_RECEIPT_ENVELOPE, wireUrl, wireBody);

        appService.toggleTool(TOOL_NAME, new AiplatformAgentToolToggleCommand(false));

        // 出站 wire 形状逐字镜像 provider 契约：旧路径 PUT /api/backoffice/agent-tools/{toolName}
        // （等价 main 行——toolName 注册名字符串路径参数透传，admin 不预校验），命令体 {enabled}
        // 单字段——逐字镜像 AgentToolToggleCommand，无增删
        assertThat(wireUrl[0])
                .isEqualTo("http://stub-aiplatform/api/backoffice/agent-tools/" + TOOL_NAME);
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly("enabled");
        assertThat(body.path("enabled").asBoolean()).isFalse();
    }

    @Test
    void given_missingEnabled_when_toggleTool_then_nullSerializedPresentNotOmitted() throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithStubTransport(
                TOGGLE_RECEIPT_ENVELOPE, new String[1], wireBody);

        // 缺 body（provider @RequestBody(required=false) 形态——可选绑定不前置拦截）与
        // 缺 enabled（装箱 Boolean null）两形都 null 透传——null 在场而非缺省（全局
        // Jackson 含 null），provider 侧判 400 PRJ_037（无缺省翻转语义）
        appService.toggleTool(TOOL_NAME, new AiplatformAgentToolToggleCommand(null));
        var explicitNull = new ObjectMapper().readTree(wireBody[0]);
        assertThat(explicitNull.fieldNames()).toIterable().containsExactly("enabled");
        assertThat(explicitNull.path("enabled").isNull()).isTrue();

        appService.toggleTool(TOOL_NAME, null);
        var missingBody = new ObjectMapper().readTree(wireBody[0]);
        assertThat(missingBody.fieldNames()).toIterable().containsExactly("enabled");
        assertThat(missingBody.path("enabled").isNull()).isTrue();
    }

    @Test
    void given_toggleReceiptEnvelope_when_toggleTool_then_receiptSameShapeAsInventoryRow() {
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithStubTransport(
                TOGGLE_RECEIPT_ENVELOPE, new String[1], new String[1]);

        AiplatformAgentToolResponse receipt = appService.toggleTool(
                TOOL_NAME, new AiplatformAgentToolToggleCommand(false));

        // 回执＝开关后工具行（与清单嵌套行同形）：四件全绑定——关态代表面
        // （enabled=false＝退出槽位装配面——模型不可见）
        assertThat(receipt.name()).isEqualTo(TOOL_NAME);
        assertThat(receipt.kind()).isEqualTo("ENHANCEMENT");
        assertThat(receipt.enabled()).isFalse();
        assertThat(receipt.description()).contains("增强可关");
    }

    // ========== 增强工具开关·按槽位（PUT /agent-tools/{slot}/{toolName}：#721 生成内核行）==========

    @Test
    void given_slotToggleCommand_when_toggleToolInSlot_then_wireUrlAndBodyMirrorProviderContract() throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithStubTransport(
                SLOT_TOGGLE_RECEIPT_ENVELOPE, wireUrl, wireBody);

        appService.toggleToolInSlot(SLOT_EXECUTOR, TOOL_NAME,
                new AiplatformAgentToolToggleCommand(false));

        // 出站 wire 形状逐字镜像 provider 契约：PUT /api/backoffice/agent-tools/{slot}/{toolName}
        // （slot 与 toolName 均为字符串路径参数原样透传，admin 不预校验），命令体 {enabled} 单字段
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/agent-tools/" + SLOT_EXECUTOR + "/" + TOOL_NAME);
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly("enabled");
        assertThat(body.path("enabled").asBoolean()).isFalse();
    }

    @Test
    void given_missingEnabled_when_toggleToolInSlot_then_nullSerializedPresentNotOmitted() throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithStubTransport(
                SLOT_TOGGLE_RECEIPT_ENVELOPE, new String[1], wireBody);

        // 按槽位路径同口径：缺 enabled（装箱 null）与缺 body 均 null 在场透传，provider 判 PRJ_037
        appService.toggleToolInSlot(SLOT_EXECUTOR, TOOL_NAME,
                new AiplatformAgentToolToggleCommand(null));
        var explicitNull = new ObjectMapper().readTree(wireBody[0]);
        assertThat(explicitNull.fieldNames()).toIterable().containsExactly("enabled");
        assertThat(explicitNull.path("enabled").isNull()).isTrue();

        appService.toggleToolInSlot(SLOT_EXECUTOR, TOOL_NAME, null);
        var missingBody = new ObjectMapper().readTree(wireBody[0]);
        assertThat(missingBody.fieldNames()).toIterable().containsExactly("enabled");
        assertThat(missingBody.path("enabled").isNull()).isTrue();
    }

    @Test
    void given_slotToggleReceiptEnvelope_when_toggleToolInSlot_then_receiptSameShapeAsExecutorRow() {
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithStubTransport(
                SLOT_TOGGLE_RECEIPT_ENVELOPE, new String[1], new String[1]);

        AiplatformAgentToolResponse receipt = appService.toggleToolInSlot(
                SLOT_EXECUTOR, TOOL_NAME, new AiplatformAgentToolToggleCommand(false));

        // 回执＝生成内核槽开关后工具行（与清单 executor 行嵌套元素同形）：四件全绑定
        assertThat(receipt.name()).isEqualTo(TOOL_NAME);
        assertThat(receipt.kind()).isEqualTo("ENHANCEMENT");
        assertThat(receipt.enabled()).isFalse();
        assertThat(receipt.description()).contains("生成内核联网搜索");
    }

    // ========== 错误族透传（PRJ_035/036/037/034 数字业务码，不映射）==========

    @Test
    void given_prj035ErrorEnvelope_when_toggleUnknownTool_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithErrorTransport(
                404, PRJ_035_ERROR_ENVELOPE, new String[1]);

        // 未知名由 provider 裁决（admin 不预检 toolName 字符串路径参数——清单读面即全集）：
        // HTTP 404 + 数字业务码 4035（PRJ_035＝域码 4×1000＋35）+ provider message 原样
        assertThatThrownBy(() -> appService.toggleTool("no_such_tool",
                new AiplatformAgentToolToggleCommand(true)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4035);
                    assertThat(upstream.getMessage())
                            .isEqualTo("工具不存在（工具面按注册名寻址，清单读面即全集）");
                });
    }

    @Test
    void given_prj036ErrorEnvelope_when_toggleSkeletonTool_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithErrorTransport(
                403, PRJ_036_ERROR_ENVELOPE, new String[1]);

        // 骨架锁死判定归 provider（ADR-0021 编排权不下放配置——admin 不代判 kind）：
        // HTTP 403 + 数字业务码 4036（PRJ_036＝域码 4×1000＋36）+ provider message 原样
        assertThatThrownBy(() -> appService.toggleTool("ask_user",
                new AiplatformAgentToolToggleCommand(false)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(403);
                    assertThat(upstream.envelopeCode()).isEqualTo(4036);
                    assertThat(upstream.getMessage())
                            .isEqualTo("该工具不开放开关（骨架/harness 内建结构性锁死——编排权不下放配置）");
                });
    }

    @Test
    void given_prj037ErrorEnvelope_when_toggleWithoutTarget_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithErrorTransport(
                400, PRJ_037_ERROR_ENVELOPE, new String[1]);

        // 缺目标态由 provider 裁决（enabled 必填、无缺省翻转语义——admin 不前置拦截）：
        // HTTP 400 + 数字业务码 4037（PRJ_037＝域码 4×1000＋37）+ provider message 原样
        assertThatThrownBy(() -> appService.toggleTool(TOOL_NAME,
                new AiplatformAgentToolToggleCommand(null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4037);
                    assertThat(upstream.getMessage()).isEqualTo("开关目标态必填（enabled=true/false）");
                });
    }

    @Test
    void given_prj034ErrorEnvelope_when_toggle_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithErrorTransport(
                400, PRJ_034_ERROR_ENVELOPE, new String[1]);

        // 操作者缺头由 provider 域面守卫拦截（开关写必留痕，admin 不拦——透传断言即证据）：
        // HTTP 400 + 数字业务码 4034（PRJ_034＝域码 4×1000＋34）+ provider message 原样
        assertThatThrownBy(() -> appService.toggleTool(TOOL_NAME,
                new AiplatformAgentToolToggleCommand(true)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4034);
                    assertThat(upstream.getMessage()).isEqualTo("操作者不能为空");
                });
    }

    @Test
    void given_prj035ErrorEnvelope_when_toggleToolInSlot_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithErrorTransport(
                404, PRJ_035_ERROR_ENVELOPE, new String[1]);

        // 按槽位写口：该槽位未知工具名 404 PRJ_035——admin 不预检 slot/toolName 直接透传
        assertThatThrownBy(() -> appService.toggleToolInSlot(SLOT_EXECUTOR, "no_such_tool",
                new AiplatformAgentToolToggleCommand(true)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4035);
                    assertThat(upstream.getMessage())
                            .isEqualTo("工具不存在（工具面按注册名寻址，清单读面即全集）");
                });
    }

    @Test
    void given_prj036ErrorEnvelope_when_toggleToolInSlot_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.agentToolAppServiceWithErrorTransport(
                403, PRJ_036_ERROR_ENVELOPE, new String[1]);

        // 按槽位写口：骨架/harness 内建锁死 403 PRJ_036（如 main 槽 ask_user）原样透传
        assertThatThrownBy(() -> appService.toggleToolInSlot("main", "ask_user",
                new AiplatformAgentToolToggleCommand(false)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(403);
                    assertThat(upstream.envelopeCode()).isEqualTo(4036);
                    assertThat(upstream.getMessage())
                            .isEqualTo("该工具不开放开关（骨架/harness 内建结构性锁死——编排权不下放配置）");
                });
    }
}
