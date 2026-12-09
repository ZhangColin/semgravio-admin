package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * aiplatform 时长与费用分位数的 wire 镜像——与 aiplatform {@code BackofficeDistributionResponse}
 * （#683 第二期）字段名与声明序逐字对齐：窗口内各场 stats.durationMs 与 stats.cost 的中位数＋
 * 90 分位（最近秩法——升序取第 ceil(p×n) 个、1 基；不取平均：同类活波动大、均值会骗人）。
 *
 * @param from       窗口起日（yyyy-MM-dd，闭区间；缺省解析同 errors 读面）
 * @param to         窗口止日（闭区间）
 * @param runs       进分位窗口的场次数（携 stats 的终态记录；#677 之前无 stats 的老档不计入）
 * @param durationMs 总用时毫秒分位对（窗口无场＝null 不伪装）
 * @param cost       费用分位数按币种各算（键＝ISO 4217 币种码，原值直读不折算；全窗无费用＝空对象）
 */
public record AiplatformDistributionWireResponse(
        LocalDate from,
        LocalDate to,
        long runs,
        Quantile durationMs,
        Map<String, CostQuantile> cost) {

    /**
     * 总用时毫秒分位对（中位数／90 分位）。
     *
     * @param medianMs 中位数（毫秒）
     * @param p90Ms    90 分位（毫秒）
     */
    public record Quantile(
            long medianMs,
            long p90Ms) {
    }

    /**
     * 单币种费用分位对（runs＝该币种进分位的场数）。
     *
     * @param runs   该币种进分位的场数（携该币种费用的场）
     * @param median 中位数（该币种原值）
     * @param p90    90 分位（该币种原值）
     */
    public record CostQuantile(
            long runs,
            BigDecimal median,
            BigDecimal p90) {
    }
}
