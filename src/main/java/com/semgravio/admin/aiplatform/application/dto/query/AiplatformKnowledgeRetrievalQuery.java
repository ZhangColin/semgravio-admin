package com.semgravio.admin.aiplatform.application.dto.query;

import java.time.Instant;

/**
 * AI 平台命中留痕清单查询参数（BFF 透传 aiplatform）——北向两过滤维度，字段名与 aiplatform
 * {@code GET /api/backoffice/knowledge-retrievals} 查询参数逐字镜像（issue #145，provider
 * aiplatform #639 主智能体开场检索留痕）。
 *
 * <p>两维度可组合、均可缺省（缺省＝全量）：① {@code projectId} 项目 id 精确（TSID 十进制
 * 串透传——查无＝空清单 200，不是错误）；② {@code from}/{@code to} 检索时间<strong>闭区间</strong>
 * （含两端，ISO-8601 Instant，如 2026-09-01T00:00:00Z）——区别于成本域时间窗的半开
 * [from, to) 且北向必填，本域可缺省。排序服务端定死＝检索时间倒序（id 倒序稳定），
 * 无 sort 参数。</p>
 *
 * <p>分页参数 {@code page}/{@code size} 不在此（controller 独立绑定，缺省 1/20 镜像
 * provider {@code Pagination}——clamp 归 provider，BFF 不重复夹取）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformKnowledgeRetrievalQuery(

        /** 项目 id 精确（TSID 十进制串透传）；null = 全部项目 */
        String projectId,

        /** 检索时间下界（闭区间含端点，ISO-8601 Instant）；null = 不限 */
        Instant from,

        /** 检索时间上界（闭区间含端点，ISO-8601 Instant）；null = 不限 */
        Instant to
) {
}
