package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDate;

/**
 * aiplatform 失控苗头触发率的 wire 镜像——与 aiplatform {@code BackofficeSignalsResponse}
 * （#683 第二期）字段名与声明序逐字对齐：窗口内三个苗头信号各「触发场数／可判定场数／占比」
 * ——单场事实 #677 已记，本面给跨场发生率（失控防护松紧调节的依据）。可判定＝携该键的场
 * （老档与 #675 补记场的最小 stats 缺这些键，不进分母、如实跳过）；分母 0＝占比 null，
 * 不伪装 0。
 *
 * @param from            窗口起日（yyyy-MM-dd，闭区间；缺省解析同 errors 读面）
 * @param to              窗口止日（闭区间）
 * @param repeatReminders 重复提醒＞0 的场（stats.repeatReminders）
 * @param errorStreak     最长连续出错＞3 的场（stats.longestErrorStreak——阈值 3 对齐重复调用首档提醒阈值）
 * @param todoStuck       清单单项进行中超 30 分钟的场（stats.longestTodoInProgress.minutes）
 */
public record AiplatformSignalsWireResponse(
        LocalDate from,
        LocalDate to,
        SignalRate repeatReminders,
        SignalRate errorStreak,
        SignalRate todoStuck) {

    /**
     * 单信号触发率：触发场数／可判定场数／占比。
     *
     * @param triggered 触发场数
     * @param runs      可判定场数（携该键的场——老档与补记场缺键不进分母）
     * @param rate      占比＝triggered÷runs（0–1；分母 0＝null，不伪装 0）
     */
    public record SignalRate(
            long triggered,
            long runs,
            Double rate) {
    }
}
