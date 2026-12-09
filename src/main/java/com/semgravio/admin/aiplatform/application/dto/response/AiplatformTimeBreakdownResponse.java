package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDate;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 耗时结构聚合（BFF 北向出口）——逐字镜像 aiplatform {@code BackofficeTimeBreakdownResponse}
 * （issue #147，镜像 provider #682 第一期）。
 */
public record AiplatformTimeBreakdownResponse(
        @Schema(description = "窗口起日（yyyy-MM-dd，闭区间；缺省解析同 errors 读面——"
                + "to 缺省＝今天、from 缺省＝to 往前 6 天）", example = "2026-12-03")
        LocalDate from,
        @Schema(description = "窗口止日（闭区间）", example = "2026-12-09")
        LocalDate to,
        @Schema(description = "进聚合的场次数（携 stats 的终态记录；无 stats 老档不计入）", example = "42")
        long runs,
        @Schema(description = "模型等待毫秒合计（各场 stats.time.modelMs）", example = "150000")
        long modelMs,
        @Schema(description = "命令执行毫秒合计（各场 stats.time.commandMs 各动作组合计之和）",
                example = "80000")
        long commandMs,
        @Schema(description = "其余工具执行毫秒合计（各场 stats.time.toolMs 各工具合计之和）",
                example = "5000")
        long toolMs,
        @Schema(description = "平台开销毫秒合计（各场 stats.time.platformMs）", example = "1500")
        long platformMs,
        @Schema(description = "四桶合计（model＋command＋tool＋platform——非各场墙钟之和，"
                + "墙钟含未归因差值不在此）", example = "236500")
        long totalMs,
        @Schema(description = "四桶各自占四桶合计的比重（0–1；合计 0 → 空对象，不伪装 0）")
        Map<String, Double> proportions,
        @Schema(description = "命令按动作类型分布（毫秒降序：install/build/typecheck/dev/test/db/"
                + "http/script/other——归组口径同 stats.time.commandMs，与 #681 构建超时两档的"
                + "修后验证直接对上）")
        Map<String, Long> commandByAction,
        @Schema(description = "完成检查交回次数合计（各场 stats.handbacks）", example = "17")
        long handbacks) {
}
