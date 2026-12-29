package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台沉淀草稿标注队列行——北向出口，逐字镜像 aiplatform
 * {@code BackofficeSedimentDraftSummaryResponse}（#464「数据标注」面，issue #124 镜像；
 * 来源回溯四件随 issue #142 对接 aiplatform #641）：事后提炼产出的候选沉淀草稿分诊面
 * （人审队列），按创建时间倒序（最近先，provider 定死）。
 *
 * <p>{@code id} 为 TSID 十进制串——BFF 字符串透传不解析不预校验（勿做数值假设）；血统
 * 三件（来源项目/run/槽位）＋来源回溯四件（项目名快照/版本号/提交哈希/原句）为审核
 * 溯源锚——来源项目标识沿用 {@code projectId}，四件原样透传、存量行 null 不臆造；
 * {@code scanVerdict} 字符串透传不映射枚举；{@code status} Integer code＋
 * {@code statusName} 中文名随行。队列<strong>分页 1-based 含终态行</strong>（status
 * 缺省＝全量——终态留档可查；待办视角须显式 status=1）。错误面：kind 非法 400 KNW_011
 * （2011）、未知 status code 骑 provider 框架 400 带合法取值表、缺签名 401（机机签名由
 * BFF 出站承担）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformSedimentDraftSummaryResponse(

        /** 草稿柄（详情/三键寻址，TSID 十进制串，勿做数值假设；畸形/未寻址由 provider 判 404 KNW_008） */
        @Schema(description = "草稿柄（详情/三键寻址，TSID 十进制串，勿做数值假设——畸形/未寻址"
                + "由 provider 判 404 KNW_008＝数字业务码 2008）",
                example = "3853000001111111")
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

        /** 状态 code（1=在途 2=已激活 3=已拒绝；缺省队列含终态行——待办视角须显式 status=1） */
        @Schema(description = "状态 code（1=在途 2=已激活 3=已拒绝；队列缺省含终态行"
                + "——终态留档可查，待办视角须显式 status=1）", example = "1")
        Integer status,

        /** 状态名（直读展示） */
        String statusName,

        /** 创建时刻（提炼留档时刻——队列按此刻倒序，最近先） */
        @Schema(description = "创建时刻（提炼留档时刻——队列按此刻倒序，最近先，provider 定死）")
        LocalDateTime createdAt
) {
}
