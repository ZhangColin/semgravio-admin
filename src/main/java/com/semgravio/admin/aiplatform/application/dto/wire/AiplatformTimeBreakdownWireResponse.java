package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDate;
import java.util.Map;

/**
 * aiplatform 耗时结构聚合的 wire 镜像——与 aiplatform {@code BackofficeTimeBreakdownResponse}
 * （#682 第一期）字段名与声明序逐字对齐：时间范围内各场 stats.time 的四桶合计与占比＋命令
 * 按动作类型分布＋完成检查交回次数合计。老档（无 stats）不进聚合（不报错不伪装）。
 *
 * @param from            窗口起日（yyyy-MM-dd，闭区间；缺省解析同 errors 读面）
 * @param to              窗口止日（闭区间）
 * @param runs            进聚合的场次数（携 stats 的终态记录；无 stats 老档不计入）
 * @param modelMs         模型等待毫秒合计（各场 stats.time.modelMs）
 * @param commandMs       命令执行毫秒合计（各场 stats.time.commandMs 各动作组合计之和）
 * @param toolMs          其余工具执行毫秒合计（各场 stats.time.toolMs 各工具合计之和）
 * @param platformMs      平台开销毫秒合计（各场 stats.time.platformMs）
 * @param totalMs         四桶合计（model＋command＋tool＋platform——非各场墙钟之和）
 * @param proportions     四桶各自占四桶合计的比重（0–1；合计 0 → 空对象，不伪装 0）
 * @param commandByAction 命令按动作类型分布（毫秒降序：install/build/typecheck/dev/test/db/http/script/other）
 * @param handbacks       完成检查交回次数合计（各场 stats.handbacks）
 */
public record AiplatformTimeBreakdownWireResponse(
        LocalDate from,
        LocalDate to,
        long runs,
        long modelMs,
        long commandMs,
        long toolMs,
        long platformMs,
        long totalMs,
        Map<String, Double> proportions,
        Map<String, Long> commandByAction,
        long handbacks) {
}
