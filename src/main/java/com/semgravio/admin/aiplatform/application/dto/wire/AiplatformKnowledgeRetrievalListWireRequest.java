package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.Instant;

/**
 * aiplatform 命中留痕清单的 wire 过滤参数——与 aiplatform {@code GET
 * /api/backoffice/knowledge-retrievals} 查询参数逐字镜像（#639）：两过滤维度可组合、均可
 * 缺省（缺省＝全量）；null 字段不出站（该维不参与过滤）。
 *
 * <p>{@code from}/{@code to} 为检索时间<strong>闭区间</strong>（含两端，ISO-8601 Instant）——
 * 区别于成本域时间窗的半开 [from, to) 且北向必填，本域可缺省。</p>
 *
 * @param projectId 项目 id 精确（TSID 十进制串透传——查无＝空清单 200）
 * @param from      检索时间下界（闭区间含端点）
 * @param to        检索时间上界（闭区间含端点）
 */
public record AiplatformKnowledgeRetrievalListWireRequest(
        String projectId,
        Instant from,
        Instant to
) {
}
