package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.Instant;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 飞轮三个数统计响应（BFF 北向出口）——逐字镜像 aiplatform {@code BackofficeFlywheelStatsResponse}
 * （issue #145，#137 阶段 8——provider #643／ADR-0058）：按项目分页＋有命中／无命中分组汇总。
 * 只看趋势、不打分不设目标；数据来自命中留痕与事后提炼处理记录，空数据返回零值不报错。
 *
 * @since 0.1.0
 */
public record AiplatformFlywheelStatsResponse(

        /** 当页项目行（行序服务端定死＝项目 id 倒序，新项目在前） */
        List<ProjectRow> items,

        /** 项目总行数（全量，非当页；long——cartisan-web 对 Long/long 均注册 ToStringSerializer，出 JSON string） */
        long total,

        /** 页码（1 基，回显 provider 回报值） */
        int page,

        /** 每页条数（回显 provider 回报值，provider 上界 100） */
        int size,

        /** 有命中／无命中分组汇总（全量项目口径，不随分页变化；组内零项目平均值为 0） */
        GroupSummary summary
) {

    /**
     * 项目行（与 provider {@code ProjectRow} 同构七件）——三个数＋命中两件：没有版本或没有
     * 提炼记录的项目三个数按 0 呈现；从未命中 latestHitAt 为 null。
     */
    public record ProjectRow(

            /** 项目标识（TSID 十进制串） */
            String projectId,

            /** 项目名快照（取最新提炼记录，无记录回落当前项目名） */
            String projectName,

            /** 修改轮数（第一次生成之后的用户面版本 v2、v3……条数） */
            @Schema(description = "修改轮数＝第一次生成之后的用户面版本 v2、v3……条数"
                    + "（取提炼处理记录里版本号大于 1 的条数）", example = "3")
            int modificationRounds,

            /** 没做对轮数（其中判定「需求写明了但没做对」的轮数，同一轮多条只算一轮） */
            @Schema(description = "没做对轮数＝修改轮中判定「需求写明了但没做对」的轮数"
                    + "（同一轮多条只算一轮）", example = "1")
            int missedRounds,

            /** 命中次数（含命中条目的留痕条数） */
            int hitCount,

            /** 最近命中时间（从未命中为 null） */
            Instant latestHitAt,

            /** 是否有命中（检索成功但 0 条与降级都算无命中） */
            @Schema(description = "是否有命中（至少一条留痕含命中条目；检索成功但 0 条与降级都算无命中）")
            boolean hasHit) {
    }

    /**
     * 分组汇总（与 provider {@code Summary} 同构六件）——全量项目口径，不随分页变化；
     * 组内零项目时平均值为 0。命名 {@code GroupSummary} 而非 provider 的 {@code Summary}：
     * springdoc 嵌套 record 平铺命名，payment 域已有两个 {@code Summary} 撞名（schema 互相
     * 覆盖），北向 schema 名须唯一——JSON 字段名不受影响（类名不进 wire）。
     */
    public record GroupSummary(

            /** 有命中项目数（全量口径） */
            int withHitProjectCount,

            /** 无命中项目数（全量口径） */
            int withoutHitProjectCount,

            /** 有命中组平均修改轮数（组内零项目为 0） */
            double withHitAverageModificationRounds,

            /** 有命中组平均没做对轮数（组内零项目为 0） */
            double withHitAverageMissedRounds,

            /** 无命中组平均修改轮数（组内零项目为 0） */
            double withoutHitAverageModificationRounds,

            /** 无命中组平均没做对轮数（组内零项目为 0） */
            double withoutHitAverageMissedRounds) {
    }
}
