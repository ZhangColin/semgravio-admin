package com.semgravio.admin.aiplatform.application;

import java.util.List;

import com.semgravio.admin.aiplatform.application.dto.command.AiplatformAgentConfigUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformEdgeModelUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformAgentConfigResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformAgentConfigTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformEdgeModelConfigResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentConfigTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentConfigUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentConfigWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformEdgeModelConfigWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformEdgeModelUpdateWireRequest;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import org.springframework.stereotype.Service;

/**
 * aiplatform 智能体配置域 BFF 应用服务——两座智能体（main=主智能体 / executor=run 执行体）
 * 的 systemPrompt/模型配置/两增强工具开关运营配置读、全量写与变更留痕读面，＋边缘调用点
 * 四点（naming=项目取名 / compaction=上下文压缩 / classification=入口分类 / refinement=
 * 候选经验提炼——一次性轻调用，值面仅模型配置键）的配置读/写/留痕。智能体运营配置归
 * aiplatform business.project 上下文——admin 不持业务逻辑、不持配置数据。
 *
 * <p>admin 作为 BFF 忠实透传：寻址键 {@code agentKey}/{@code edgeKey} 为字符串路径参数——
 * 透传不解析不预校验，未知键由 provider 判 404 PRJ_033（数字业务码 4033——配置面只有两座
 * 智能体）／404 PRJ_064（4064——边缘面只有四点）。modelConfigKey 语义＝模型配置语义键
 * （ADR-0031）；写口配置键即时校验（缺行 400 PRJ_074＝4074、停用 400 PRJ_075＝4075）归
 * provider 裁决。PUT 全量语义（请求体即覆盖态终态）；覆盖清空回落枚举/代码默认、同值重写
 * 幂等不落痕、回滚＝留痕旧值快照写回等语义全在 provider 侧，admin 零判断。内容安全审核
 * 开关（#714）与生成上限三件（#669，小数 400 PRJ_093＝4093）自 issue #155 起同组 DTO 补齐；
 * PUT 全量写高风险——缺省值会改写状态，调用方需先读后写、全量携带当前值，BFF 不服务端回填。
 * 写口操作者经框架 {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传落痕
 * （配置变更必留痕，缺头由 provider 域面守卫 PRJ_034＝4034 拦，admin 不拦）；错误经
 * {@link AiplatformClient} 统一翻译为 {@link AiplatformUpstreamException} 原样透传，本层不
 * try/catch。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformAgentConfigAppService {

    private final AiplatformClient aiplatformClient;

    public AiplatformAgentConfigAppService(AiplatformClient aiplatformClient) {
        this.aiplatformClient = aiplatformClient;
    }

    /**
     * 智能体配置读面——生效值（库覆盖或枚举默认）＋覆盖标记＋枚举默认预览＋增强工具开关＋
     * 最近写者。{@code agentKey} 字符串路径参数原样出站（admin 不解析不预校验）。
     */
    public AiplatformAgentConfigResponse getConfig(String agentKey) {
        return toConfig(aiplatformClient.getAgentConfig(agentKey));
    }

    /**
     * 智能体配置全量写——PUT 全量语义：请求体即该智能体覆盖态终态（覆盖两件 null/缺省/纯
     * 空白＝清空覆盖回落枚举默认；工具两开关与内容安全审核开关缺省 true＝开；生成上限三件
     * null／缺省＝清空覆盖回落代码缺省、非正＝显式不限；小数 400 PRJ_093 原样透传）。
     * <strong>缺省值会改写状态</strong>——调用方需先读后写、全量携带当前值，BFF 不做服务端
     * 回填。回执与 GET 同形。
     */
    public AiplatformAgentConfigResponse updateConfig(String agentKey, AiplatformAgentConfigUpdateCommand command) {
        return toConfig(aiplatformClient.updateAgentConfig(agentKey,
                new AiplatformAgentConfigUpdateWireRequest(
                        command.systemPrompt(), command.modelConfigKey(),
                        command.webSearchEnabled(), command.fetchUrlEnabled(),
                        command.safetyCheckEnabled(),
                        command.roundsLimit(), command.durationLimitMinutes(), command.promptTokensLimit())));
    }

    /**
     * 配置变更留痕读面——该智能体全部留痕，按时间倒序（最近先）；append-only 不随任何动作
     * 删除，旧值快照即回滚写回依据。
     */
    public List<AiplatformAgentConfigTraceResponse> listTraces(String agentKey) {
        return aiplatformClient.listAgentConfigTraces(agentKey).stream()
                .map(AiplatformAgentConfigAppService::toTrace)
                .toList();
    }

    /**
     * 边缘调用点配置读面——模型配置生效值（库覆盖值或代码缺省）＋覆盖标记＋缺省预览＋最近
     * 写者；值面仅配置键。{@code edgeKey} 字符串路径参数原样出站（admin 不解析不预校验）。
     */
    public AiplatformEdgeModelConfigResponse getEdgeModelConfig(String edgeKey) {
        return toEdgeConfig(aiplatformClient.getEdgeModelConfig(edgeKey));
    }

    /**
     * 边缘调用点配置写——PUT 全量语义、值面仅模型配置键：请求体 {@code {modelConfigKey}} 即
     * 该边缘点覆盖态终态（null/缺省/纯空白＝清空覆盖回落代码缺省 flash）。回执与 GET 同形。
     */
    public AiplatformEdgeModelConfigResponse updateEdgeModel(
            String edgeKey, AiplatformEdgeModelUpdateCommand command) {
        return toEdgeConfig(aiplatformClient.updateEdgeModel(edgeKey,
                new AiplatformEdgeModelUpdateWireRequest(command.modelConfigKey())));
    }

    /**
     * 边缘调用点留痕读面——该边缘点全部留痕，按时间倒序（最近先）；快照列与两座智能体同形。
     */
    public List<AiplatformAgentConfigTraceResponse> listEdgeModelTraces(String edgeKey) {
        return aiplatformClient.listEdgeModelTraces(edgeKey).stream()
                .map(AiplatformAgentConfigAppService::toTrace)
                .toList();
    }

    private static AiplatformAgentConfigResponse toConfig(AiplatformAgentConfigWireResponse wire) {
        return new AiplatformAgentConfigResponse(
                wire.agentKey(), wire.agentName(),
                wire.systemPrompt(), wire.modelConfigKey(),
                wire.systemPromptOverridden(), wire.modelConfigKeyOverridden(),
                wire.defaultSystemPrompt(), wire.defaultModelConfigKey(),
                wire.webSearchEnabled(), wire.fetchUrlEnabled(),
                wire.safetyCheckEnabled(),
                wire.roundsLimit(), wire.durationLimitMinutes(), wire.promptTokensLimit(),
                wire.roundsLimitOverridden(), wire.durationLimitMinutesOverridden(),
                wire.promptTokensLimitOverridden(),
                wire.defaultRoundsLimit(), wire.defaultDurationLimitMinutes(),
                wire.defaultPromptTokensLimit(),
                wire.operatorId(), wire.operatorName(), wire.updatedAt());
    }

    private static AiplatformAgentConfigTraceResponse toTrace(AiplatformAgentConfigTraceWireResponse wire) {
        return new AiplatformAgentConfigTraceResponse(
                wire.id(),
                wire.oldSystemPrompt(), wire.oldModelConfigKey(),
                wire.oldWebSearchEnabled(), wire.oldFetchUrlEnabled(),
                wire.oldSafetyCheckEnabled(),
                wire.oldRoundsLimit(), wire.oldDurationLimitMinutes(), wire.oldPromptTokensLimit(),
                wire.newSystemPrompt(), wire.newModelConfigKey(),
                wire.newWebSearchEnabled(), wire.newFetchUrlEnabled(),
                wire.newSafetyCheckEnabled(),
                wire.newRoundsLimit(), wire.newDurationLimitMinutes(), wire.newPromptTokensLimit(),
                wire.operatorId(), wire.operatorName(), wire.operatedAt());
    }

    private static AiplatformEdgeModelConfigResponse toEdgeConfig(AiplatformEdgeModelConfigWireResponse wire) {
        return new AiplatformEdgeModelConfigResponse(
                wire.agentKey(), wire.agentName(),
                wire.modelConfigKey(), wire.modelConfigKeyOverridden(), wire.defaultModelConfigKey(),
                wire.operatorId(), wire.operatorName(), wire.updatedAt());
    }
}
