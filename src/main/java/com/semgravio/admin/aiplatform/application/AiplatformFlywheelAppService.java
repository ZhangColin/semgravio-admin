package com.semgravio.admin.aiplatform.application;

import com.semgravio.admin.aiplatform.application.dto.response.AiplatformFlywheelStatsResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformFlywheelStatsWireResponse;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import org.springframework.stereotype.Service;

/**
 * aiplatform 飞轮域 BFF 应用服务——飞轮三个数统计单读口（按项目分页＋有命中／无命中分组
 * 汇总），issue #145（#137 阶段 8，镜像 provider #643／ADR-0058）。
 *
 * <p>admin 作为 BFF：调接口 + DTO 转换，不持业务逻辑、不持飞轮数据（统计归 aiplatform
 * 现算——只看趋势、不打分不设目标）。下游错误已由 {@link AiplatformClient} 统一翻译为
 * {@link AiplatformUpstreamException}（provider 信封原样透传，spec #62 定稿），本层不再
 * try/catch。纯读口——无操作者透传。</p>
 *
 * <p>分页（平台分页统一决议目标态）：北向请求 page <strong>1-based</strong>，出站直传零换算；
 * 回显取 provider 回报的 page/size 原值（含 clamp 后的值），BFF 不重复夹取；行序服务端
 * 定死＝项目 id 倒序（sort 参数不镜像——排序不开放）。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformFlywheelAppService {

    private final AiplatformClient aiplatformClient;

    public AiplatformFlywheelAppService(AiplatformClient aiplatformClient) {
        this.aiplatformClient = aiplatformClient;
    }

    /**
     * 飞轮三个数统计（透传 aiplatform）——每个项目一行：修改轮数／没做对轮数／命中次数／
     * 最近命中时间／是否有命中；summary 给有命中／无命中两组项目数与两组平均（全量项目
     * 口径，不随分页变化）。没有版本或没有提炼记录的项目返回 0；空数据返回零值，不报错。
     * {@code keyword} 项目名包含匹配（#755 平台最终契约——total/summary 按筛选后项目口径，issue #165）。
     */
    public AiplatformFlywheelStatsResponse getStats(String keyword, int page, int size) {
        return toStats(aiplatformClient.getFlywheelStats(keyword, page, size));
    }

    private static AiplatformFlywheelStatsResponse toStats(AiplatformFlywheelStatsWireResponse wire) {
        return new AiplatformFlywheelStatsResponse(
                wire.items().stream().map(AiplatformFlywheelAppService::toProjectRow).toList(),
                wire.total(), wire.page(), wire.size(),
                wire.summary() == null ? null : toSummary(wire.summary()));
    }

    private static AiplatformFlywheelStatsResponse.ProjectRow toProjectRow(
            AiplatformFlywheelStatsWireResponse.ProjectRow wire) {
        return new AiplatformFlywheelStatsResponse.ProjectRow(
                wire.projectId(), wire.projectName(), wire.modificationRounds(), wire.missedRounds(),
                wire.hitCount(), wire.latestHitAt(), wire.hasHit());
    }

    private static AiplatformFlywheelStatsResponse.GroupSummary toSummary(
            AiplatformFlywheelStatsWireResponse.Summary wire) {
        return new AiplatformFlywheelStatsResponse.GroupSummary(
                wire.withHitProjectCount(), wire.withoutHitProjectCount(),
                wire.withHitAverageModificationRounds(), wire.withHitAverageMissedRounds(),
                wire.withoutHitAverageModificationRounds(), wire.withoutHitAverageMissedRounds());
    }
}
