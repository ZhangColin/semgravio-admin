package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform 边缘调用点配置读面的 wire 镜像——与 aiplatform
 * {@code BackofficeEdgeModelConfigResponse}（#366 边缘调用点同表收编）字段同构：生效值＋覆盖
 * 标记＋缺省预览＋最近写者（值面仅模型配置键——字段名对齐两座智能体面）。GET 读面与 PUT
 * 回执同形（provider 写入后重读同一视图）。
 *
 * <p>覆盖标记 provider 恒在场（原生 boolean，wire 同型）；写者两肢与 updatedAt 可空（null＝
 * 从未配置——无覆盖行＝全回落）。</p>
 *
 * @param agentKey                边缘点稳定键（naming/compaction/classification/refinement）
 * @param agentName               展示名
 * @param modelConfigKey          生效模型配置键（库覆盖值或代码缺省）
 * @param modelConfigKeyOverridden 模型配置是否库覆盖值
 * @param defaultModelConfigKey   代码缺省配置键（清空覆盖即落此值）
 * @param operatorId              最近写者 id（null＝从未配置）
 * @param operatorName            最近写者名
 * @param updatedAt               最近写入时刻（null＝从未配置）
 */
public record AiplatformEdgeModelConfigWireResponse(
        String agentKey,
        String agentName,
        String modelConfigKey,
        boolean modelConfigKeyOverridden,
        String defaultModelConfigKey,
        String operatorId,
        String operatorName,
        LocalDateTime updatedAt
) {
}
