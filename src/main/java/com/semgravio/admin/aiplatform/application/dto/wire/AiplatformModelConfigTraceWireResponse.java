package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;
import java.util.List;

/**
 * aiplatform 模型配置变更留痕 wire 响应行——与 aiplatform
 * {@code BackofficeModelConfigTraceResponse}（#554 改名，#370 深度思考开关）字段同构：
 * 一次实际变更的前后全量值快照＋操作者＋时刻，按时间倒序（最近先）。append-only——留痕
 * 不随任何动作删除（创建痕 old 六件全 null、删除痕 new 六件全 null，跨行存活；留痕读面
 * 不要求行存在——未知键空清单 200 非 404）。#711 扩 {@code inputModalities} 前后快照。
 *
 * <p>{@code newDisplayName} null＝本次清空回落语义键（终态替换语义）；
 * {@code oldEnabled/newEnabled/oldThinkingEnabled/newThinkingEnabled} 为 Boolean 装箱
 * （创建痕/删除痕对应侧 null）。</p>
 *
 * @param id                  留痕标识（TSID 十进制串）
 * @param oldProviderKey      变更前所属通道键（创建痕＝null）
 * @param oldModelName        变更前实际模型名（创建痕＝null）
 * @param oldDisplayName      变更前显示名（创建痕/此前无显示名＝null）
 * @param oldEnabled          变更前启用态（创建痕＝null）
 * @param oldThinkingEnabled  变更前深度思考开关（创建痕＝null）
 * @param oldInputModalities  变更前支持输入模态（创建痕＝null）
 * @param newProviderKey      变更后所属通道键（删除痕＝null）
 * @param newModelName        变更后实际模型名（删除痕＝null）
 * @param newDisplayName      变更后显示名（本次清空回落语义键/删除痕＝null）
 * @param newEnabled          变更后启用态（删除痕＝null）
 * @param newThinkingEnabled  变更后深度思考开关（删除痕＝null）
 * @param newInputModalities  变更后支持输入模态（删除痕＝null）
 * @param operatorId          变更操作者 id
 * @param operatorName        变更操作者名（直读展示）
 * @param operatedAt          变更动作时刻
 */
public record AiplatformModelConfigTraceWireResponse(
        String id,
        String oldProviderKey,
        String oldModelName,
        String oldDisplayName,
        Boolean oldEnabled,
        Boolean oldThinkingEnabled,
        List<String> oldInputModalities,
        String newProviderKey,
        String newModelName,
        String newDisplayName,
        Boolean newEnabled,
        Boolean newThinkingEnabled,
        List<String> newInputModalities,
        String operatorId,
        String operatorName,
        LocalDateTime operatedAt
) {
}
