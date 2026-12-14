package com.semgravio.admin.aiplatform.endpoints.controller;

import java.util.List;

import com.semgravio.admin.aiplatform.application.AiplatformAgentConfigAppService;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformAgentConfigUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformEdgeModelUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformAgentConfigResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformAgentConfigTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformEdgeModelConfigResponse;
import com.semgravio.admin.constants.AdminScopes;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.security.annotation.RequirePermission;
import com.cartisan.web.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 平台智能体配置控制器——两座智能体的运营配置读／全量写／变更留痕读面＋边缘调用点配置
 * 三端点，镜像 aiplatform #251／#366。独立 controller 面（与技能库面零代码交集）。
 *
 * <p>北向 {@code /api/admin/aiplatform/agent-configs/**} 逐字镜像 aiplatform
 * {@code /api/backoffice/agent-configs/**}（机机签名出站）。寻址键 {@code agentKey}/{@code edgeKey}
 * 为字符串路径参数——admin 透传不解析不预校验，未知键由 provider 判 404 PRJ_033（数字业务码
 * 4033——配置面只有 main/executor 两座智能体）／404 PRJ_064（4064——边缘面只有四点）经
 * {@code AiplatformUpstreamErrorAdvice} 原样还原。读面/留痕均无分页（provider 单对象/List
 * 直出——同形不造分页）。</p>
 *
 * <p>modelConfigKey 语义＝<strong>模型配置语义键</strong>（ADR-0031，如 flash/pro——模型配置面
 * {@code GET /model-configs} 的 enabled=true 键集即值域正本与下拉数据源）。写口配置键即时校验
 * （aiplatform #367）：非空须在模型配置面有行且启用——缺行 400 PRJ_074（4074）、停用 400
 * PRJ_075（4075）；null＝清空回落缺省不校验。内容安全审核开关（#714）与生成上限三件（#669，
 * 小数 400 PRJ_093＝4093）自 issue #155 随 aiplatform #714／#669 补齐；PUT 全量写高风险——
 * 缺省值会改写状态，调用方需先读后写、全量携带当前值，BFF 不服务端回填。</p>
 *
 * <p>权限码：读 {@code agent-config:read} 挂两座读面/留痕读面＋边缘读面/留痕读面四端点；写
 * {@code agent-config:update} 独立成码（两座全量写与边缘配置写共用）。写口操作者经框架
 * {@code OpenApiClient} 自动透传 {@code X-User-Id/X-User-Name} 出站头，provider 落痕——缺头由
 * provider 域面守卫 400 PRJ_034（数字业务码 4034）拦截，admin 不拦。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/agent-configs")
@Validated
@Tag(name = "Admin Aiplatform Agent Config", description = "AI 平台 · 智能体配置")
public class AiplatformAgentConfigController {

    private final AiplatformAgentConfigAppService agentConfigAppService;

    public AiplatformAgentConfigController(AiplatformAgentConfigAppService agentConfigAppService) {
        this.agentConfigAppService = agentConfigAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏——spec #79）；错误码以 description 文档化（PRJ_033/034/064/074/075 等）。
    @GetMapping("/{agentKey}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:agent-config:read",
            name = "AI 平台 / 智能体配置查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "智能体配置读面（生效值＋覆盖标记＋默认预览）——透传 aiplatform",
            description = "该智能体生效配置：systemPrompt／模型配置生效值（库覆盖值或枚举默认"
                    + "——装配实取值）＋覆盖标记（systemPromptOverridden/modelConfigKeyOverridden，"
                    + "运营要看到「现在跑的是覆盖还是默认」）＋枚举默认预览（defaultSystemPrompt/"
                    + "defaultModelConfigKey——清空覆盖即落此值，恢复默认前可先看落点）＋增强工具"
                    + "开关存储态（webSearchEnabled/fetchUrlEnabled，#252 起生效装配——工具面清单"
                    + "与窄幅开关另见 /agent-tools 两端点）＋内容安全审核开关存储态"
                    + "（safetyCheckEnabled，#714 缺省 true 开——只作用于需求梳理对话与生成后的"
                    + "对话区，共用主智能体行；生成内核与边缘调用点不带审核）＋生成上限三件"
                    + "（roundsLimit／durationLimitMinutes／promptTokensLimit 生效值、"
                    + "三覆盖标记 roundsLimitOverridden／durationLimitMinutesOverridden／"
                    + "promptTokensLimitOverridden、三默认预览 defaultRoundsLimit／"
                    + "defaultDurationLimitMinutes／defaultPromptTokensLimit；0／非正＝不限，"
                    + "代码缺省 0／180／500000000；#669 改了即生效、只影响之后新起的场次）＋最近"
                    + "写者。无覆盖行＝全回落（覆盖标记 false、写者 null）。寻址稳定键两把："
                    + "main=主智能体 / executor=run 执行体；边缘调用点（naming 等）走 "
                    + "/edge/{edgeKey} 配置端点，两座端点对边缘键 404 PRJ_033（数字业务码 4033"
                    + "——运营配置面只有 main/executor 两座智能体，其余键同此）。")
    public ApiResponse<AiplatformAgentConfigResponse> config(@PathVariable String agentKey) {
        return ApiResponse.ok(agentConfigAppService.getConfig(agentKey));
    }

    @PutMapping("/{agentKey}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:agent-config:update",
            name = "AI 平台 / 智能体配置维护",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "智能体配置全量写（覆盖态终态＋变更留痕）——透传 aiplatform",
            description = "PUT 全量语义：请求体即该智能体覆盖态终态——systemPrompt/"
                    + "modelConfigKey 全文替换（null/缺省/纯空白＝清空覆盖，装配回落枚举默认"
                    + "——调整工作协议、换模型不发版）；webSearchEnabled/fetchUrlEnabled 工具开关"
                    + "缺省 true＝开（#252 起生效装配：关即退出槽位装配面、开即回归——工具面窄幅"
                    + "写口另见 PUT /agent-tools/{toolName}）；safetyCheckEnabled 内容安全审核开关"
                    + "（#714 缺省 true＝开——只作用于需求梳理对话与生成后的对话区，共用主智能体"
                    + "行；生成内核与边缘调用点不带审核；改完下一轮对话生效）；roundsLimit/"
                    + "durationLimitMinutes/promptTokensLimit 生成上限三件（#669 可空整数：null/"
                    + "缺省＝清空覆盖回落代码缺省 0／180／500000000、非正值＝显式不限、正值＝"
                    + "到顶；小数 400 PRJ_093＝数字业务码 4093 由平台拒并透传）。"
                    + "高风险：缺省值会改写状态，调用方需先读后写、全量携带当前值——admin wire "
                    + "与北向命令原样携带这些字段，BFF 不做服务端回填。"
                    + "装配生效语义：动态查库，变更后下一轮"
                    + "命令构建自然取新值（智能体工厂缓存键含 sysPrompt、模型串与工具面规格——"
                    + "新值即新实例，进行中 run 不定格）。变更留痕 append-only：值面有动必落痕"
                    + "（变更前后全量值快照＋操作者，traces 读面可查）；同值重写＝幂等回执不落痕；"
                    + "回滚＝把留痕旧值快照写回（即一次新变更、留新痕，不做版本树）。配置键即时"
                    + "校验（aiplatform #367）：modelConfigKey 非空时必须在模型配置面（GET "
                    + "/model-configs，enabled=true 键集即放行值域与改配置下拉数据源）有行且启用"
                    + "——缺行 400 PRJ_074（数字业务码 4074）、停用 400 PRJ_075（4075），错值写"
                    + "不进去不再靠留痕回滚兜底；null＝清空回落缺省不校验。X-User-Id/X-User-Name "
                    + "透传头必留痕（缺头 400 PRJ_034＝数字业务码 4034）。寻址同 GET（未知键 404 "
                    + "PRJ_033＝4033）。回执与 GET 同形。HTTP <strong>PUT</strong> 动词。")
    public ApiResponse<AiplatformAgentConfigResponse> update(
            @PathVariable String agentKey, @RequestBody AiplatformAgentConfigUpdateCommand command) {
        return ApiResponse.ok(agentConfigAppService.updateConfig(agentKey, command));
    }

    @GetMapping("/{agentKey}/traces")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:agent-config:read",
            name = "AI 平台 / 智能体配置查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "配置变更留痕读面（历史可查，回滚依据）——透传 aiplatform",
            description = "该智能体全部配置变更留痕，按时间倒序（最近先）。每痕＝一次实际变更"
                    + "（同值幂等重写不落痕）：变更前后全量值快照（old*/new* 对——prompt/配置/"
                    + "生成上限三件可空、工具两开关与内容安全审核开关恒在场，旧值快照即回滚写回"
                    + "的依据——读面可改就必须可回滚；#714／#669 起含 oldSafetyCheckEnabled/"
                    + "newSafetyCheckEnabled 与 oldRoundsLimit／oldDurationLimitMinutes／"
                    + "oldPromptTokensLimit／newRoundsLimit／newDurationLimitMinutes／"
                    + "newPromptTokensLimit）＋操作者＋时刻。append-only：留痕不随任何动作删除，"
                    + "历史事实不随配置行消失。回滚＝把某痕旧值快照 PUT 回写（即一次新变更、留"
                    + "新痕，不做版本树）。寻址同 GET（未知键 404 PRJ_033＝数字业务码 4033）。")
    public ApiResponse<List<AiplatformAgentConfigTraceResponse>> traces(@PathVariable String agentKey) {
        return ApiResponse.ok(agentConfigAppService.listTraces(agentKey));
    }

    @GetMapping("/edge/{edgeKey}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:agent-config:read",
            name = "AI 平台 / 智能体配置查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "边缘调用点配置读面（生效值＋覆盖标记＋默认预览）——透传 aiplatform",
            description = "边缘调用点（一次性轻调用）的模型配置生效值：库覆盖值或代码缺省配置"
                    + "键（#366 同表收编——值面仅模型配置，无 prompt/工具开关；字段名对齐两座面，"
                    + "前端同一渲染件可复用）。寻址稳定键四把：naming=项目取名 / compaction=上下文"
                    + "压缩 / classification=入口分类 / refinement=候选经验提炼（#641；#638 技能"
                    + "预检边缘点已退场）。缺省配置键全部 flash（一次性轻调用，不默认占用较重的"
                    + "配置）。改配置下一轮"
                    + "命令构建即生效（装配动态查库，进行中 run 不定格）。未知键 404 PRJ_064"
                    + "（数字业务码 4064——配置面只有 naming/compaction/classification/refinement "
                    + "四点；两座智能体键对本端点同 404）。")
    public ApiResponse<AiplatformEdgeModelConfigResponse> edgeConfig(@PathVariable String edgeKey) {
        return ApiResponse.ok(agentConfigAppService.getEdgeModelConfig(edgeKey));
    }

    @PutMapping("/edge/{edgeKey}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:agent-config:update",
            name = "AI 平台 / 智能体配置维护",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "边缘调用点配置写（窄值面＋变更留痕）——透传 aiplatform",
            description = "PUT 全量语义、值面仅模型配置：请求体 {modelConfigKey} 即该边缘点覆盖"
                    + "态终态——null/缺省/纯空白＝清空覆盖回落代码缺省 flash；换配置不发版"
                    + "（装配库值优先，下一轮命令构建即生效）。留痕与两座智能体全量写同机制："
                    + "值面有动必落痕（前后快照＋操作者），同值幂等重写不落痕，回滚＝旧值快照"
                    + "写回（一次新变更、留新痕，不做版本树）。配置键即时校验与两座同口径"
                    + "（aiplatform #367）：非空须在模型配置面（GET /model-configs）有行且启用"
                    + "——缺行 400 PRJ_074（数字业务码 4074）、停用 400 PRJ_075（4075）；null＝"
                    + "清空回落缺省不校验。X-User-Id/X-User-Name 透传头必留痕（缺头 400 "
                    + "PRJ_034＝4034）。寻址同 GET（未知键 404 PRJ_064＝4064）。回执与 GET 同形。"
                    + "HTTP <strong>PUT</strong> 动词。")
    public ApiResponse<AiplatformEdgeModelConfigResponse> updateEdgeModel(
            @PathVariable String edgeKey, @RequestBody AiplatformEdgeModelUpdateCommand command) {
        return ApiResponse.ok(agentConfigAppService.updateEdgeModel(edgeKey, command));
    }

    @GetMapping("/edge/{edgeKey}/traces")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:agent-config:read",
            name = "AI 平台 / 智能体配置查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "边缘调用点配置留痕读面（历史可查，回滚依据）——透传 aiplatform",
            description = "该边缘点全部配置变更留痕，按时间倒序（最近先）——快照列与两座智能体"
                    + "同形（边缘行配置列之外的快照件恒缺省态：prompt null、工具两开关与内容"
                    + "安全审核开关 true、生成上限三件 null）。回滚＝把某痕旧值快照的 "
                    + "modelConfigKey PUT 回写（即一次新变更、留新痕，不做版本树）。"
                    + "寻址同 GET（未知键 404 PRJ_064＝数字业务码 4064）。")
    public ApiResponse<List<AiplatformAgentConfigTraceResponse>> edgeTraces(@PathVariable String edgeKey) {
        return ApiResponse.ok(agentConfigAppService.listEdgeModelTraces(edgeKey));
    }
}
