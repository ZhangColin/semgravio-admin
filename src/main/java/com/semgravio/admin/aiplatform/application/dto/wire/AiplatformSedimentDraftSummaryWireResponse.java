package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform 后台沉淀草稿标注队列行的 wire 镜像——与 aiplatform
 * {@code BackofficeSedimentDraftSummaryResponse}（#464「数据标注」面）字段同构：
 * 分诊面一行＝类别/标题/摘要＋血统三件（来源项目/run/槽位）＋来源回溯四件（项目名
 * 快照/版本号/提交哈希/原句）＋扫描判定＋状态＋时间；正文与 findings 全文在详情。
 *
 * <p>{@code id} 为 TSID 十进制串（provider 顶层 Long→string 口径，消费方按 opaque 串
 * 回传——BFF 不解析不预校验）；{@code kind} 类别稳定键字符串透传（CASE/MODULE/RULE）
 * 不映射枚举；{@code scanVerdict} 字符串透传（SAFE/CAUTION——DANGEROUS 写入口已拒收
 * 不落库）。来源回溯四件（aiplatform #641）原样透传：来源项目标识沿用 {@code projectId}；
 * 四件皆可空——加列前存量行无回填（#641 前的旧产出路径已退场），null 如实出（版本号
 * Integer 装箱，不臆造 0）。{@code status} Integer code（1=在途 2=已激活 3=已拒绝）＋{@code statusName}
 * 中文名随行。队列<strong>含终态行</strong>（status 缺省＝全量——终态留档可查；待办
 * 视角须显式 status=1）。</p>
 *
 * @param id                草稿柄（详情/三键寻址，TSID 十进制串）
 * @param kind              沉淀物类别（CASE/MODULE/RULE）
 * @param title             标题
 * @param summary           一句话摘要
 * @param slot              来源槽位稳定键（main/executor/refinement）
 * @param projectId         来源项目 id（血统——软引用，项目删除后未终结草稿随清）
 * @param projectName       项目名（按 projectId 回查项目档案现名；项目缺档为 null，不报错；
 *                          与来源快照 sourceProjectName 并存——#755 平台最终契约加，issue #165）
 * @param runId             来源 run/批次标识（血统溯源锚）
 * @param sourceProjectName 来源项目名快照（项目改名/删除后仍可读；存量行 null）
 * @param sourceVersionNo   来源用户面版本号（存量行 null）
 * @param sourceCommitHash  来源提交哈希（存量行 null）
 * @param sourceSentence    来源用户原句（从该版本修改意见中提炼；存量行 null）
 * @param scanVerdict       扫描判定（SAFE/CAUTION；DANGEROUS 拒写不落库）
 * @param status            状态 code（1=在途 2=已激活 3=已拒绝）
 * @param statusName        状态名（直读展示）
 * @param createdAt         创建时刻（队列按此刻倒序——最近先）
 */
public record AiplatformSedimentDraftSummaryWireResponse(
        String id,
        String kind,
        String title,
        String summary,
        String slot,
        String projectId,
        String projectName,
        String runId,
        String sourceProjectName,
        Integer sourceVersionNo,
        String sourceCommitHash,
        String sourceSentence,
        String scanVerdict,
        Integer status,
        String statusName,
        LocalDateTime createdAt
) {
}
