package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.Instant;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 命中留痕行响应（BFF 北向出口）——逐字镜像 aiplatform {@code BackofficeKnowledgeRetrievalResponse}
 * （issue #145，#137 阶段 8——provider #639）：一次主智能体开场检索一条——项目、时间、命中
 * 条目、是否降级。检索成功但 0 条也记（hits 空、degraded=false）；向量服务不可用或检索异常
 * 时 degraded=true——「真没有」与「服务挂了」由此可区分。
 *
 * @since 0.1.0
 */
public record AiplatformKnowledgeRetrievalResponse(

        /** 留痕记录 id（TSID 十进制串） */
        String id,

        /** 检索所属项目（TSID 十进制串） */
        String projectId,

        /** 项目名（按 projectId 回查项目档案现名；项目缺档或非数值 id 为 null，不报错） */
        @Schema(description = "项目名（按 projectId 回查项目档案现名；项目缺档或非数值 id 为 null，不报错）",
                example = "智慧园区一期")
        String projectName,

        /** 检索时间 */
        Instant recordedAt,

        /** 是否降级（向量服务不可用或检索异常 true；检索成功但 0 条为 false） */
        @Schema(description = "是否降级（向量服务不可用或检索异常＝true；检索成功但 0 条＝false"
                + " 且 hits 空——「真没有」与「服务挂了」由此可区分）")
        boolean degraded,

        /** 命中条目（类别／来源项目展示名／标题／片段）；检索成功但 0 条与降级时为空 */
        List<HitItem> hits
) {

    /**
     * 命中条目（与 provider {@code HitItem} 同构四件）——类别／来源项目展示名／标题／片段。
     */
    public record HitItem(

            /** 素材类别（provider 入库时的 kind 原值透出） */
            @Schema(description = "素材类别（provider 入库时的 kind 原值透出，如 CASE/MODULE/RULE）",
                    example = "CASE")
            String kind,

            /** 来源项目展示名 */
            String sourceProjectName,

            /** 素材标题 */
            String title,

            /** 命中片段 */
            String chunk) {
    }
}
