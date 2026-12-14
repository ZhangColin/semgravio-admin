package com.semgravio.admin.aiplatform.application;

import java.util.List;

import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformModelConfigResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformModelConfigTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCreateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigWireResponse;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import org.springframework.stereotype.Service;

/**
 * aiplatform 模型配置域 BFF 应用服务——配置（语义键）全生命周期管理（父 spec #137 阶段 1，
 * issue #138，镜像 aiplatform #554 改名后的配置 CRUD＋留痕）：配置行的清单/单行/创建/更新/
 * 删除/变更留痕读面。整体替换 #111 B2 的 {@code AiplatformModelTierAppService}——旧路径
 * {@code /model-tiers} 平台已拆、旧名「模型档位」已停用，路径段与载荷字段 {@code tierKey→
 * configKey}，并随 #370 深度思考开关扩 {@code thinkingEnabled} 一族。配置归 aiplatform
 * business.project 上下文——admin 不持业务逻辑、不持配置数据（与供应商账号域独立
 * controller 面，通道/配置分权）。
 *
 * <p>admin 作为 BFF 忠实透传：寻址键 {@code configKey} 为字符串路径参数——透传不解析不
 * 预校验（寻址键即绑定引用腿），未知键由 provider 判 404 PRJ_066（数字业务码 4066；留痕
 * 读面不要求行存在——未知键空清单 200 非 404）。创建守卫（语义键已存在 409 PRJ_068、
 * 字段不完整 400 PRJ_070、所属通道不存在 400 PRJ_071）、删除被绑定引用 409 PRJ_073 等
 * 错误经 {@link AiplatformClient} 统一翻译为 {@link AiplatformUpstreamException} 原样
 * 透传，本层不 try/catch。PUT 缺省肢（enabled/thinkingEnabled null＝保持现值；
 * displayName null＝终态清空回落语义键）在 wire 请求体上保真（可空肢不臆造默认值）。
 * 「勾选入库」（远端清单建议入库条）复用创建写口：modelName 填所选条目 modelId、
 * 语义键人工命名。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformModelConfigAppService {

    private final AiplatformClient aiplatformClient;

    public AiplatformModelConfigAppService(AiplatformClient aiplatformClient) {
        this.aiplatformClient = aiplatformClient;
    }

    /**
     * 配置清单读面（透传 aiplatform）——全部配置行按语义键序：语义键/实际模型名/所属
     * 通道/显示名/启用态/深度思考开关/支持输入模态＋最近写者。清单 {@code enabled=true} 键集＝绑定
     * 下拉数据源与改配置写口即时校验放行值域（agent-configs 面的 modelConfigKey 语义
     * 即配置键）。
     */
    public List<AiplatformModelConfigResponse> listConfigs() {
        return aiplatformClient.listConfigs().stream()
                .map(AiplatformModelConfigAppService::toConfig)
                .toList();
    }

    /**
     * 配置单行读面（透传 aiplatform）——该配置行。{@code configKey} 字符串路径参数原样
     * 出站（寻址键即绑定引用腿——flash/pro 这类运营短名，不解析不预校验），未知键由
     * provider 判 404 PRJ_066（数字业务码 4066）。
     */
    public AiplatformModelConfigResponse getConfig(String configKey) {
        return toConfig(aiplatformClient.getConfig(configKey));
    }

    /**
     * 配置创建（透传 aiplatform）——新建配置：语义键随体（已存在 409 PRJ_068——语义键
     * 唯一，改既有档走 PUT）；所属通道必须已有行（PRJ_071——先建通道再挂配置）；实际
     * 模型名必填（PRJ_070）；显示名可空（＝回落语义键）；enabled 缺省 true、
     * thinkingEnabled 缺省 false；inputModalities 可带（未填/空＝不支持看图）。
     * 创建即落痕（old 全 null）；建行即可被绑定。「勾选入库」
     * 复用本写口（远端清单建议入库条：modelName 填所选条目 modelId、语义键人工命名）。
     */
    public AiplatformModelConfigResponse createConfig(AiplatformModelConfigCreateCommand command) {
        return toConfig(aiplatformClient.createConfig(
                new AiplatformModelConfigCreateWireRequest(
                        command.configKey(), command.providerKey(), command.modelName(),
                        command.displayName(), command.enabled(), command.thinkingEnabled(),
                        command.inputModalities())));
    }

    /**
     * 配置更新（透传 aiplatform）——PUT 全量语义：providerKey/modelName/displayName 终态
     * 替换（displayName null/空白＝清显示名回落语义键）；enabled/thinkingEnabled 缺省＝
     * 保持现值（终态字段不因缺省翻转——停用档换模型名/换通道不被意外复启、开思考的档
     * 换模型名不被意外关）；inputModalities null／缺省＝保持现值、显式空数组＝清空为不支持
     * （两态在 wire 请求体上独立保真，不归一）。缺省肢在 wire 请求体上保真（可空肢 null 在场＝保持现值）。
     * 换通道/升模型版本/停启用/开思考皆此一处改指向——全部引用自动跟上（改指向下一轮
     * 命令构建即生效，装配动态查库）。值面无动＝幂等回执不落痕；回滚＝留痕旧值快照写回
     * （行在＝PUT、行已删＝按旧值重建行）。
     */
    public AiplatformModelConfigResponse updateConfig(
            String configKey, AiplatformModelConfigUpdateCommand command) {
        return toConfig(aiplatformClient.updateConfig(configKey,
                new AiplatformModelConfigUpdateWireRequest(
                        command.providerKey(), command.modelName(),
                        command.displayName(), command.enabled(), command.thinkingEnabled(),
                        command.inputModalities())));
    }

    /**
     * 配置删除（透传 aiplatform）——删除配置行；仍被智能体运营配置绑定
     * （model_config_key＝该语义键）即 409 PRJ_073（先改绑或清空绑定再删——悬空引用
     * 不留静默坑；临时下线用停用不删行）。删成落痕（new 全 null，留痕跨行存活）。操作者
     * 经框架透传头落痕（缺头由 provider 域面守卫 PRJ_034 拦，admin 不拦）。
     */
    public void deleteConfig(String configKey) {
        aiplatformClient.deleteConfig(configKey);
    }

    /**
     * 配置变更留痕读面（透传 aiplatform）——该配置全部变更留痕按时间倒序（最近先）。
     * 每痕＝一次实际变更（幂等重写不落痕）：前后全量值快照（含支持输入模态新旧两肢）
     * ＋操作者＋时刻。创建痕 old
     * 全 null、删除痕 new 全 null、newDisplayName null＝本次清空回落语义键；append-only
     * 跨行存活——行删除后留痕仍可读（留痕读面不要求行存在：空清单＝从未有行，行读面
     * 负责 404 判别）。回滚＝把某痕旧值快照写回（行在＝PUT、行已删＝按旧值重建行，
     * 皆一次新变更留新痕）。
     */
    public List<AiplatformModelConfigTraceResponse> listTraces(String configKey) {
        return aiplatformClient.listConfigTraces(configKey).stream()
                .map(AiplatformModelConfigAppService::toTrace)
                .toList();
    }

    /** wire 行 → 北向行（七要素含 inputModalities＋最近写者——逐字段直通，BFF 零推导）。 */
    private static AiplatformModelConfigResponse toConfig(AiplatformModelConfigWireResponse wire) {
        return new AiplatformModelConfigResponse(
                wire.configKey(), wire.providerKey(), wire.modelName(), wire.displayName(),
                wire.enabled(), wire.thinkingEnabled(), wire.inputModalities(),
                wire.operatorId(), wire.operatorName(), wire.updatedAt());
    }

    /** wire 留痕行 → 北向留痕行（old/new 六件对快照含输入模态——逐字段直通，BFF 零推导）。 */
    private static AiplatformModelConfigTraceResponse toTrace(AiplatformModelConfigTraceWireResponse wire) {
        return new AiplatformModelConfigTraceResponse(
                wire.id(),
                wire.oldProviderKey(), wire.oldModelName(), wire.oldDisplayName(),
                wire.oldEnabled(), wire.oldThinkingEnabled(), wire.oldInputModalities(),
                wire.newProviderKey(), wire.newModelName(), wire.newDisplayName(),
                wire.newEnabled(), wire.newThinkingEnabled(), wire.newInputModalities(),
                wire.operatorId(), wire.operatorName(), wire.operatedAt());
    }
}
