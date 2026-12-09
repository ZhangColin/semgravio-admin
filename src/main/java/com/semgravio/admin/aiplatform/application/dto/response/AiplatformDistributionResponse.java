package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 时长与费用分位数（BFF 北向出口）——逐字镜像 aiplatform {@code BackofficeDistributionResponse}
 * （issue #147，镜像 provider #683 第二期）。
 */
public record AiplatformDistributionResponse(
        @Schema(description = "窗口起日（yyyy-MM-dd，闭区间；缺省解析同 errors 读面——"
                + "to 缺省＝今天、from 缺省＝to 往前 6 天）", example = "2026-12-03")
        LocalDate from,
        @Schema(description = "窗口止日（闭区间）", example = "2026-12-09")
        LocalDate to,
        @Schema(description = "进分位窗口的场次数（携 stats 的终态记录；#677 之前无 stats"
                + " 的老档不计入——不报错不伪装）", example = "42")
        long runs,
        @Schema(description = "总用时中位数与 90 分位（毫秒，最近秩法＝升序取第"
                + " ceil(p×n) 个、1 基；窗口无场＝null 不伪装）")
        Quantile durationMs,
        @Schema(description = "费用分位数按币种各算（键＝ISO 4217 币种码，值＝该币种"
                + "各场 stats.cost 的中位数与 90 分位，原值直读不折算；全窗无费用＝"
                + "空对象，不伪装）")
        Map<String, CostQuantile> cost) {

    /** 总用时毫秒分位对（中位数／90 分位）。 */
    public record Quantile(
            @Schema(description = "中位数（毫秒）", example = "1146000")
            long medianMs,
            @Schema(description = "90 分位（毫秒）", example = "2750400")
            long p90Ms) {
    }

    /** 单币种费用分位对（runs＝该币种进分位的场数）。 */
    public record CostQuantile(
            @Schema(description = "该币种进分位的场数（携该币种费用的场）", example = "12")
            long runs,
            @Schema(description = "中位数（该币种原值）", example = "0.02")
            BigDecimal median,
            @Schema(description = "90 分位（该币种原值）", example = "0.03")
            BigDecimal p90) {
    }
}
