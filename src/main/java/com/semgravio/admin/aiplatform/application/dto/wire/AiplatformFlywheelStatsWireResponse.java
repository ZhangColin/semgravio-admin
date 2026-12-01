package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.Instant;
import java.util.List;

/**
 * aiplatform 飞轮三个数统计的 wire 镜像——与 aiplatform {@code BackofficeFlywheelStatsResponse}
 * （#643／ADR-0058，父票 #637）字段同构：自定义分页对象（items/total/page/size）＋有命中／
 * 无命中分组汇总 summary——<strong>非</strong> cartisan {@code PageResponse}（多 summary 段）。
 *
 * <p>类型逐字镜像 provider 源码：{@code total} 为 primitive long——但 cartisan-web 的
 * JacksonConfiguration 对 {@code Long.class} 与 {@code Long.TYPE} 均注册
 * ToStringSerializer，故 provider 出参与本服务北向出口同为 JSON string（与知识命中留痕
 * PageResponse total 同口径）；行内 int/boolean、summary 内 double 全 primitive。
 * 行序服务端定死＝项目 id 倒序；summary 为全量项目口径，不随分页变化。</p>
 *
 * @param items   当页项目行（项目 id 倒序，新项目在前）
 * @param total   项目总行数（全量，非当页）
 * @param page    页码（1 基，provider 回显）
 * @param size    每页条数（provider 回显）
 * @param summary 有命中／无命中分组汇总（全量项目口径）
 * @since 0.1.0
 */
public record AiplatformFlywheelStatsWireResponse(
        List<ProjectRow> items,
        long total,
        int page,
        int size,
        Summary summary) {

    /**
     * 项目行 wire 镜像（与 provider {@code ProjectRow} 同构七件）：没有版本或没有提炼记录的
     * 项目三个数按 0 呈现；{@code latestHitAt} 从未命中为 null；{@code hasHit}——检索成功
     * 但 0 条与降级都算无命中。
     */
    public record ProjectRow(
            String projectId,
            String projectName,
            int modificationRounds,
            int missedRounds,
            int hitCount,
            Instant latestHitAt,
            boolean hasHit) {
    }

    /**
     * 分组汇总 wire 镜像（与 provider {@code Summary} 同构六件）：两组各自的平均修改轮数、
     * 平均没做对轮数——组内项目数求和相除；组内零项目时平均值为 0。
     */
    public record Summary(
            int withHitProjectCount,
            int withoutHitProjectCount,
            double withHitAverageModificationRounds,
            double withHitAverageMissedRounds,
            double withoutHitAverageModificationRounds,
            double withoutHitAverageMissedRounds) {
    }
}
