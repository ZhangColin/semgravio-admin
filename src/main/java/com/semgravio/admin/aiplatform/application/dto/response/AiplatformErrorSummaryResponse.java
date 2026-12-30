package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDate;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 错误类别聚合（BFF 北向出口）——逐字镜像 aiplatform {@code BackofficeErrorSummaryResponse}
 * （issue #147，镜像 provider #682 第一期）。
 */
public record AiplatformErrorSummaryResponse(
        @Schema(description = "窗口起日（yyyy-MM-dd，闭区间；缺省解析——to 缺省＝今天、"
                + "from 缺省＝to 往前 6 天）", example = "2026-12-03")
        LocalDate from,
        @Schema(description = "窗口止日（闭区间）", example = "2026-12-09")
        LocalDate to,
        @Schema(description = "类别行（总次数降序；只含有类别数据的场次贡献的类别）")
        List<CategoryRow> rows,
        @Schema(description = "未归类错误里排前的原始文案（次数降序取前 10；没有未归类错误为空数组）")
        List<TopReason> unclassifiedTopReasons) {

    /** 单类别行：五项指标＋按项目分布。 */
    public record CategoryRow(
            @Schema(description = "错误类别码（按来源机制的稳定码，跨场次同名同义）："
                    + "timeout=bash 执行超时 / guard_rejected=平台守卫拒命（Windows 宿主 argv 守卫）"
                    + " / invalid_params=工具参数校验失败 / replacement_not_found=替换目标未找到或不唯一"
                    + " / read_out_of_range=读取越界 / file_not_found=目标文件不存在"
                    + " / non_utf8=非 UTF-8 文本 / env_failure=环境故障（写文件失败）"
                    + " / unclassified=未归类", example = "guard_rejected")
            String category,
            @Schema(description = "总次数（窗口内各场 stats.errorCategories 同类合计）", example = "40")
            long count,
            @Schema(description = "涉及项目数（出现该类别的不同项目个数）", example = "2")
            int projects,
            @Schema(description = "恢复次数（错误后下一次调用即成功——归属该类别，各场 "
                    + "recoveredByCategory 合计）", example = "29")
            long recovered,
            @Schema(description = "错误关联白烧时间近似（毫秒）——各场「该类别次数×本场平均一轮耗时"
                    + "（durationMs÷modelCalls）」合计；高频但秒恢复的与低频但拖时间的可分优先级",
                    example = "4600000")
            long wastedMsApprox,
            @Schema(description = "按项目分布（次数降序；projectId 与项目名成对给出，项目档案缺档时 projectName 为 null 不报错）")
            List<ProjectCount> byProject) {
    }

    /** 单项目计数。 */
    public record ProjectCount(
            @Schema(description = "项目 id", example = "9677001")
            Long projectId,
            @Schema(description = "项目名（按项目 id 回查项目档案；项目缺档为 null，不报错）",
                    example = "智慧园区一期")
            String projectName,
            @Schema(description = "该项目该类别次数", example = "30")
            long count) {
    }

    /** 未归类排前文案。 */
    public record TopReason(
            @Schema(description = "工具名", example = "bash")
            String tool,
            @Schema(description = "原始错误文案（结果文本首行截 80——与 stats.errors 同口径）",
                    example = "command not found")
            String reason,
            @Schema(description = "窗口内合计次数", example = "3")
            long count) {
    }
}
