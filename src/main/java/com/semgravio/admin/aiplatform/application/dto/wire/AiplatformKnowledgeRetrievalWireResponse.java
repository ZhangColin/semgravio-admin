package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.Instant;
import java.util.List;

/**
 * aiplatform 命中留痕行的 wire 镜像——与 aiplatform {@code BackofficeKnowledgeRetrievalResponse}
 * （#639，主智能体开场检索留痕）字段同构五件：一次检索一条——项目、时间、命中条目、是否降级。
 *
 * <p>「检索成功但 0 条」（{@code hits} 空、{@code degraded=false}）与「向量服务不可用/检索
 * 异常」（{@code degraded=true}）由此可区分；{@code kind} 为素材类别原值直通（provider
 * 入库时的 kind 透出，零枚举改造）。</p>
 *
 * @param id         留痕记录 id（TSID 十进制字符串）
 * @param projectId   检索所属项目（TSID 十进制字符串）
 * @param projectName 项目名（按 projectId 回查项目档案现名；项目缺档或非数值 id 为 null，不报错——
 *                    #755 平台最终契约加，issue #165）
 * @param recordedAt  检索时间
 * @param degraded   是否降级
 * @param hits       命中条目
 * @since 0.1.0
 */
public record AiplatformKnowledgeRetrievalWireResponse(
        String id,
        String projectId,
        String projectName,
        Instant recordedAt,
        boolean degraded,
        List<HitItem> hits) {

    /**
     * 命中条目 wire 镜像（与 provider {@code HitItem} 同构四件）：类别／来源项目展示名／
     * 标题／片段。
     */
    public record HitItem(
            String kind,
            String sourceProjectName,
            String title,
            String chunk) {
    }
}
