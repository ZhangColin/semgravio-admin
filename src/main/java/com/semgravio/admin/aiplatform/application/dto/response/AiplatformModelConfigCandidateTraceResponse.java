package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台候选编排留痕读面行——北向出口，逐字镜像 aiplatform
 * {@code BackofficeModelConfigCandidateTraceResponse}（#559；父 spec #137 阶段 2，issue #139）：
 * 一次实际编排的前后快照＋操作者＋时刻，按时间倒序（最近先）。
 *
 * <p><strong>身份轴 diff</strong>（候选身份＝通道×实际模型名，队列内唯一）：新增痕 old 四件全
 * null、删除痕 new 四件全 null、移动/启停痕＝同身份 priority/enabled 两侧前后可见；换指向即换
 * 身份（旧身份删除痕＋新身份新增痕两痕成对——同一编排多痕按生成序逆序）。append-only 跨行
 * 存活；<strong>留痕读面不要求配置存在</strong>——未知键空清单 200 非 404（空清单＝从未编排
 * 过，行读面负责 404 判别）。回滚＝按痕旧值写回（重排/重建候选＝一次新编排留新痕，不做版本树）。
 * {@code oldPriority}/{@code newPriority} 为 Integer 装箱、{@code oldEnabled}/{@code newEnabled}
 * 为 Boolean 装箱，admin 同型镜像。</p>
 *
 * @since 0.1.0
 */
public record AiplatformModelConfigCandidateTraceResponse(

        /** 留痕标识（TSID 十进制串） */
        @Schema(description = "留痕标识（TSID 十进制串）")
        String id,

        /** 变更前队列序（null＝新增痕——候选此前不在队列） */
        @Schema(description = "变更前队列序（null＝新增痕——候选此前不在队列）", example = "3")
        Integer oldPriority,

        /** 变更前通道键（null＝新增痕） */
        @Schema(description = "变更前通道键（null＝新增痕）", example = "deepseek")
        String oldProviderKey,

        /** 变更前实际模型名（null＝新增痕） */
        @Schema(description = "变更前实际模型名（null＝新增痕）")
        String oldModelName,

        /** 变更前行级启停（null＝新增痕） */
        @Schema(description = "变更前行级启停（null＝新增痕）")
        Boolean oldEnabled,

        /** 变更后队列序（null＝删除痕——候选已出队列） */
        @Schema(description = "变更后队列序（null＝删除痕——候选已出队列）", example = "2")
        Integer newPriority,

        /** 变更后通道键（null＝删除痕） */
        @Schema(description = "变更后通道键（null＝删除痕）", example = "deepseek")
        String newProviderKey,

        /** 变更后实际模型名（null＝删除痕） */
        @Schema(description = "变更后实际模型名（null＝删除痕）")
        String newModelName,

        /** 变更后行级启停（null＝删除痕） */
        @Schema(description = "变更后行级启停（null＝删除痕）")
        Boolean newEnabled,

        /** 变更操作者 id */
        @Schema(description = "变更操作者 id", example = "700214")
        String operatorId,

        /** 变更操作者名（直读展示） */
        @Schema(description = "变更操作者名（直读展示）", example = "运营·候选队列管理员")
        String operatorName,

        /** 变更动作时刻（留痕生成时刻） */
        @Schema(description = "变更动作时刻（留痕生成时刻——同一编排多痕 µs 步进，读面倒序＝生成序逆）")
        LocalDateTime operatedAt
) {
}
