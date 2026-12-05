package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform 候选编排留痕 wire 响应行——与 aiplatform
 * {@code BackofficeModelConfigCandidateTraceResponse}（#559）字段同构：一次实际编排的前后快照
 * ＋操作者＋时刻，按时间倒序（最近先）。<strong>身份轴 diff</strong>（候选身份＝通道×实际模型名）：
 * 新增痕 old 四件全 null、删除痕 new 四件全 null、移动/启停痕＝同身份 priority/enabled 两侧前后
 * 可见；换指向即换身份（旧身份删除痕＋新身份新增痕两痕成对）。append-only 跨行存活；留痕读面
 * 不要求配置存在——未知键空清单 200 非 404。
 *
 * <p>{@code oldPriority}/{@code newPriority} 为 Integer 装箱、{@code oldEnabled}/{@code newEnabled}
 * 为 Boolean 装箱（新增痕/删除痕对应侧 null）。</p>
 *
 * @param id              留痕标识（TSID 十进制串）
 * @param oldPriority     变更前队列序（null＝新增痕——候选此前不在队列）
 * @param oldProviderKey  变更前通道键（null＝新增痕）
 * @param oldModelName    变更前实际模型名（null＝新增痕）
 * @param oldEnabled      变更前行级启停（null＝新增痕）
 * @param newPriority     变更后队列序（null＝删除痕——候选已出队列）
 * @param newProviderKey  变更后通道键（null＝删除痕）
 * @param newModelName    变更后实际模型名（null＝删除痕）
 * @param newEnabled      变更后行级启停（null＝删除痕）
 * @param operatorId      变更操作者 id
 * @param operatorName    变更操作者名（直读展示）
 * @param operatedAt      变更动作时刻（留痕生成时刻）
 */
public record AiplatformModelConfigCandidateTraceWireResponse(
        String id,
        Integer oldPriority,
        String oldProviderKey,
        String oldModelName,
        Boolean oldEnabled,
        Integer newPriority,
        String newProviderKey,
        String newModelName,
        Boolean newEnabled,
        String operatorId,
        String operatorName,
        LocalDateTime operatedAt
) {
}
