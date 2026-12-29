package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台沉淀草稿标注详情——北向出口，逐字镜像 aiplatform
 * {@code BackofficeSedimentDraftDetailResponse}（#464「数据标注」面，issue #124 镜像；
 * 来源回溯四件随 issue #142 对接 aiplatform #641）：队列行同形字段（含来源回溯四件）＋
 * 正文全文＋载荷＋扫描回执全文＋终态留痕字段。「数据标注」人审判读承载面（真伪/重叠/
 * 血统可溯）；<strong>任意状态可查</strong>（终态留档）。
 *
 * <p>{@code content} 正文全文 markdown——激活<strong>原样升格不改稿</strong>（审核面
 * 所见即入库内容；升格 knw_materials 随激活链）——语义陷阱：素材检索在升格端点落地前
 * 不命中已激活沉淀，标注面文案不得暗示「激活即可被检索」。{@code payload} untyped
 * {@code Map}（一期恒空面，kind 开放生长面）；{@code scanFindings} untyped
 * {@code List<Map>} 逐条留档（patternId/severity/category/file/line/matchText/
 * description，空列表＝无发现——provider 源即 untyped，照 untyped 透传不造 typed
 * record）。终态留痕四字段在途恒 null、三键审结后回填（operatorId/operatorName＝
 * 标注操作者，经 X-User-* 透传头落痕）。草稿不存在（含畸形/未寻址 TSID）404 KNW_008
 * （数字业务码 2008）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformSedimentDraftDetailResponse(

        /** 草稿柄（TSID 十进制串，勿做数值假设） */
        @Schema(description = "草稿柄（TSID 十进制串，勿做数值假设——畸形/未寻址由 provider"
                + "判 404 KNW_008＝数字业务码 2008）", example = "3853000001111111")
        String id,

        /** 沉淀物类别（CASE=需求案例 MODULE=功能模块 RULE=业务规则） */
        @Schema(description = "沉淀物类别（CASE=需求案例 MODULE=功能模块 RULE=业务规则）",
                example = "CASE")
        String kind,

        /** 标题 */
        String title,

        /** 一句话摘要 */
        String summary,

        /** 来源槽位稳定键（main=主智能体 executor=run 执行体 refinement=候选经验提炼） */
        @Schema(description = "来源槽位稳定键（main=主智能体 executor=run 执行体 "
                + "refinement=候选经验提炼）", example = "refinement")
        String slot,

        /** 来源项目 id（血统——审核溯源与项目删除清理入口） */
        @Schema(description = "来源项目 id（血统——审核溯源与项目删除清理入口）")
        String projectId,

        /** 项目名（按 projectId 回查项目档案现名；项目缺档为 null 不报错；与来源快照 sourceProjectName 并存） */
        @Schema(description = "项目名（按 projectId 回查项目档案现名；项目缺档为 null，不报错；"
                + "与来源快照 sourceProjectName 并存）", example = "校园排课系统")
        String projectName,

        /** 来源 run/批次标识（血统——批次级溯源锚） */
        @Schema(description = "来源 run/批次标识（血统——批次级溯源锚）")
        String runId,

        /** 来源项目名快照（项目改名/删除后仍可读；存量行 null） */
        @Schema(description = "来源项目名快照（项目改名/删除后仍可读；存量行 null）",
                example = "宠物店官网")
        String sourceProjectName,

        /** 来源用户面版本号（存量行 null——装箱如实透传，不臆造 0） */
        @Schema(description = "来源用户面版本号（存量行 null——装箱如实透传，不臆造 0）",
                example = "2")
        Integer sourceVersionNo,

        /** 来源提交哈希（存量行 null） */
        @Schema(description = "来源提交哈希（存量行 null）")
        String sourceCommitHash,

        /** 来源用户原句（从该版本修改意见中提炼；存量行 null） */
        @Schema(description = "来源用户原句（从该版本修改意见中提炼；存量行 null）")
        String sourceSentence,

        /** 写入前静态扫描判定（SAFE/CAUTION；DANGEROUS 已在写入口拒收不落库） */
        @Schema(description = "写入前静态扫描判定（SAFE/CAUTION——DANGEROUS 已在写入口"
                + "拒收不落库）", example = "SAFE")
        String scanVerdict,

        /** 状态 code（1=在途 2=已激活 3=已拒绝） */
        @Schema(description = "状态 code（1=在途 2=已激活 3=已拒绝）", example = "1")
        Integer status,

        /** 状态名（直读展示） */
        String statusName,

        /** 创建时刻 */
        @Schema(description = "创建时刻")
        LocalDateTime createdAt,

        /** 正文全文 markdown（激活升格时原样入库——审核者不改稿，所见即入库内容） */
        @Schema(description = "正文全文 markdown（激活升格时原样入库——审核者不改稿，"
                + "所见即入库内容）")
        String content,

        /** 扩展载荷（一期恒空面；kind 开放＋载荷 JSONB 生长面，untyped 透传） */
        @Schema(description = "扩展载荷（一期恒空面；kind 开放＋载荷 JSONB 生长面——"
                + "untyped 逐字透传不做形状断言）")
        Map<String, Object> payload,

        /** 扫描 findings 留档（untyped 逐条；空列表＝无发现） */
        @Schema(description = "扫描 findings 留档：每条 patternId/severity/category/file/"
                + "line/matchText/description（空列表＝无发现——untyped 逐字透传）")
        List<Map<String, Object>> scanFindings,

        /** 终态审核操作者 id（在途为 null） */
        @Schema(description = "终态审核操作者 id（在途为 null——三键审结后回填）")
        String operatorId,

        /** 终态审核操作者名（在途为 null） */
        @Schema(description = "终态审核操作者名（在途为 null——直读展示）")
        String operatorName,

        /** 终态时刻（在途为 null） */
        @Schema(description = "终态时刻（在途为 null）")
        LocalDateTime reviewedAt,

        /** 拒绝理由（已拒绝态携带；其余 null） */
        @Schema(description = "拒绝理由（已拒绝态携带；其余 null——终态留档拒绝须有据）")
        String rejectReason
) {
}
