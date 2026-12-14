package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform 能力候选编排留痕 wire 响应行——与 aiplatform
 * {@code BackofficeCapabilityCandidateTraceResponse}（#708）字段同构：前后快照＋操作者＋时刻，
 * 按时间倒序（最近先）。新增痕 old 全 null、删除痕 new 全 null。
 *
 * <p>{@code oldPriority}/{@code newPriority} 为 Integer 装箱、{@code oldEnabled}/{@code newEnabled}
 * 为 Boolean 装箱；{@code id} 为 TSID 十进制串。</p>
 *
 * @param id              留痕标识（TSID 十进制串）
 * @param oldPriority     变更前队列序（null＝新增痕）
 * @param oldProviderKey  变更前供应商账号键（null＝新增痕）
 * @param oldEnabled      变更前行级启停（null＝新增痕）
 * @param newPriority     变更后队列序（null＝删除痕）
 * @param newProviderKey  变更后供应商账号键（null＝删除痕）
 * @param newEnabled      变更后行级启停（null＝删除痕）
 * @param operatorId      变更操作者 id
 * @param operatorName    变更操作者名（直读展示）
 * @param operatedAt      变更动作时刻（留痕生成时刻）
 */
public record AiplatformCapabilityCandidateTraceWireResponse(
        String id,
        Integer oldPriority,
        String oldProviderKey,
        Boolean oldEnabled,
        Integer newPriority,
        String newProviderKey,
        Boolean newEnabled,
        String operatorId,
        String operatorName,
        LocalDateTime operatedAt
) {
}
