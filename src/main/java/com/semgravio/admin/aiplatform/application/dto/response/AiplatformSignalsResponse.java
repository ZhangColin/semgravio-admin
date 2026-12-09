package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 失控苗头触发率（BFF 北向出口）——逐字镜像 aiplatform {@code BackofficeSignalsResponse}
 * （issue #147，镜像 provider #683 第二期）。
 */
public record AiplatformSignalsResponse(
        @Schema(description = "窗口起日（yyyy-MM-dd，闭区间；缺省解析同 errors 读面——"
                + "to 缺省＝今天、from 缺省＝to 往前 6 天）", example = "2026-12-03")
        LocalDate from,
        @Schema(description = "窗口止日（闭区间）", example = "2026-12-09")
        LocalDate to,
        @Schema(description = "重复提醒＞0 的场（stats.repeatReminders——同参数连调"
                + " 3/5/8 阈值的提醒发出过）")
        SignalRate repeatReminders,
        @Schema(description = "最长连续出错＞3 的场（stats.longestErrorStreak——阈值 3"
                + " 对齐重复调用首档提醒阈值，同族失控防护首档）")
        SignalRate errorStreak,
        @Schema(description = "清单单项进行中超 30 分钟的场"
                + "（stats.longestTodoInProgress.minutes）")
        SignalRate todoStuck) {

    /** 单信号触发率：触发场数／可判定场数／占比。 */
    public record SignalRate(
            @Schema(description = "触发场数", example = "7")
            long triggered,
            @Schema(description = "可判定场数（携该键的场——老档与补记场缺键不进分母）",
                    example = "42")
            long runs,
            @Schema(description = "占比＝triggered÷runs（0–1；分母 0＝null，不伪装 0）",
                    example = "0.17")
            Double rate) {
    }
}
