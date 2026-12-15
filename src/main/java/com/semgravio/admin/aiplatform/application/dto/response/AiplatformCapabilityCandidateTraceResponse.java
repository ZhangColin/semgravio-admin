package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台能力候选编排留痕读面行——北向出口，逐字镜像 aiplatform
 * {@code BackofficeCapabilityCandidateTraceResponse}（#708；父 spec #149 阶段 3，issue #152）：
 * 一次实际编排的前后快照＋操作者＋时刻，按时间倒序（最近先）。
 *
 * <p><strong>身份轴前后快照</strong>：新增痕 old 全 null、删除痕 new 全 null、移动/启停/换指向＝
 * 同身份 priority/enabled 前后可见。append-only 跨行存活。{@code oldPriority}/{@code newPriority}
 * 为 Integer 装箱、{@code oldEnabled}/{@code newEnabled} 为 Boolean 装箱，admin 同型镜像。</p>
 *
 * @since 0.1.0
 */
public record AiplatformCapabilityCandidateTraceResponse(

        /** 留痕标识（TSID 十进制串） */
        @Schema(description = "留痕标识（TSID 十进制串）")
        String id,

        /** 变更前队列序（null＝新增痕） */
        @Schema(description = "变更前队列序（null＝新增痕）", example = "2")
        Integer oldPriority,

        /** 变更前供应商账号键（null＝新增痕） */
        @Schema(description = "变更前供应商账号键（null＝新增痕）", example = "bocha")
        String oldProviderKey,

        /** 变更前行级启停（null＝新增痕） */
        @Schema(description = "变更前行级启停（null＝新增痕）")
        Boolean oldEnabled,

        /** 变更后队列序（null＝删除痕） */
        @Schema(description = "变更后队列序（null＝删除痕）", example = "2")
        Integer newPriority,

        /** 变更后供应商账号键（null＝删除痕） */
        @Schema(description = "变更后供应商账号键（null＝删除痕）", example = "bocha")
        String newProviderKey,

        /** 变更后行级启停（null＝删除痕） */
        @Schema(description = "变更后行级启停（null＝删除痕）")
        Boolean newEnabled,

        /** 变更操作者 id */
        @Schema(description = "变更操作者 id", example = "700220")
        String operatorId,

        /** 变更操作者名（直读展示） */
        @Schema(description = "变更操作者名（直读展示）", example = "运营·能力配置管理员")
        String operatorName,

        /** 变更动作时刻（留痕生成时刻） */
        @Schema(description = "变更动作时刻（留痕生成时刻）")
        LocalDateTime operatedAt
) {
}
