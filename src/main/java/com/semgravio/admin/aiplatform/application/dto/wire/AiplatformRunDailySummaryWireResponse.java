package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * aiplatform 每场记录按日期汇总的 wire 镜像——与 aiplatform
 * {@code BackofficeRunDailySummaryResponse}（#677）字段名与声明序逐字对齐：窗口内终态记录
 * （工作总结＋失败留账）按服务器本地日期分组——场数/各结束方式场数/总用时/总费用。费用只
 * 出自各场 stats.cost（#677 之前的老档无 stats，只进场数与用时——不伪装 0）；结束方式缺席的
 * 老档归 unknown 桶（byEnding 各桶合计恒等于 runs）。
 *
 * @param from 窗口起（含，yyyy-MM-dd 服务器本地日期）
 * @param to   窗口止（含，yyyy-MM-dd 服务器本地日期）
 * @param days 逐日汇总（日期升序；无场次的日期不出现——用量驱动，不伪装 0）
 */
public record AiplatformRunDailySummaryWireResponse(
        LocalDate from,
        LocalDate to,
        List<DaySummary> days) {

    /**
     * 单日汇总：场数＋结束方式分桶＋总用时＋总费用（币种分桶直读不折算）。
     *
     * @param date      日期（yyyy-MM-dd 服务器本地日期）
     * @param runs      当日场数（工作总结＋失败留账条目数）
     * @param byEnding  各结束方式场数（键＝结束方式原值；无 ending 的老档归 unknown 桶）
     * @param durationMs 当日总用时（毫秒；各场载荷顶层 durationMs 合计，缺席跳过）
     * @param cost      当日总费用（币种分桶直读不折算，键 = ISO 4217 币种码；当日无费用为空对象）
     */
    public record DaySummary(
            LocalDate date,
            long runs,
            Map<String, Long> byEnding,
            long durationMs,
            Map<String, BigDecimal> cost) {
    }
}
