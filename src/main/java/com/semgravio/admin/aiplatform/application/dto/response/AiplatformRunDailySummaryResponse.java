package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 每场记录按日期汇总（BFF 北向出口）——逐字镜像 aiplatform
 * {@code BackofficeRunDailySummaryResponse}（issue #147，镜像 provider #677）。
 */
public record AiplatformRunDailySummaryResponse(
        @Schema(description = "窗口起（含，yyyy-MM-dd 服务器本地日期）", example = "2026-12-01")
        LocalDate from,
        @Schema(description = "窗口止（含，yyyy-MM-dd 服务器本地日期）", example = "2026-12-07")
        LocalDate to,
        @Schema(description = "逐日汇总（日期升序；无场次的日期不出现——用量驱动，不伪装 0）")
        List<DaySummary> days) {

    /** 单日汇总：场数＋结束方式分桶＋总用时＋总费用（币种分桶直读不折算）。 */
    public record DaySummary(
            @Schema(description = "日期（yyyy-MM-dd 服务器本地日期）", example = "2026-12-01")
            LocalDate date,
            @Schema(description = "当日场数（工作总结＋失败留账条目数）", example = "3")
            long runs,
            @Schema(description = "各结束方式场数（键＝结束方式原值；无 ending 的老档归 "
                    + "unknown 桶——各桶合计恒等于 runs）",
                    example = "{\"natural\": 2, \"platform_interrupted\": 1}")
            Map<String, Long> byEnding,
            @Schema(description = "当日总用时（毫秒；各场载荷顶层 durationMs 合计，缺席跳过）",
                    example = "600000")
            long durationMs,
            @Schema(description = "当日总费用（币种分桶直读不折算，键 = ISO 4217 币种码；"
                    + "只合计各场 stats.cost——无 stats 的老档不进；当日无费用为空对象，"
                    + "不伪装 0）",
                    example = "{\"USD\": 0.012}")
            Map<String, BigDecimal> cost) {
    }
}
