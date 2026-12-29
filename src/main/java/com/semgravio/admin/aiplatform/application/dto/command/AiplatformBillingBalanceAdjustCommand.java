package com.semgravio.admin.aiplatform.application.dto.command;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台余额调整北向命令——运营人员提交的「给平台用户账户池做余额调整」意图（用户路径
 * {@code /users/{accountId}/billing/adjustments}，父 spec #160，issue #162）：<strong>平台故障
 * 退款返还与运营纠错的同载体</strong>——目标账户池必须已存在（从未入账 404 BILL_022＝数字业务码
 * 8022，调整不是入账）；调整额非零带符号（0 400 BILL_003＝8003——正＝补入/返还、负＝追回）；
 * 原因必填（400 BILL_005＝8005）。池变动＋流水调整行＋动作留痕三行同事务。入账目标账户由路径
 * {@code accountId} 携带（出站映射到平台原路径 {@code /api/backoffice/billing/adjustments} 的
 * {@code accountId} 单目标、{@code projectId} 恒 null）。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>（照赠送命令先例）：全部判定归 provider 写用例，BFF 不加戏。
 * 两件皆 <strong>装箱可空</strong>：delta 装箱——缺省 null 出站在场，provider 视 0 判 400 BILL_003，
 * 不伪造成显式 0。操作者经框架透传头落痕，缺任一由 provider 400 BILL_028 拒。回执＝动作回执六件。</p>
 *
 * @since 0.1.0
 */
public record AiplatformBillingBalanceAdjustCommand(

        /** 调整额（分，非零带符号——正＝补入/返还、负＝追回） */
        @Schema(description = "调整额（分，非零带符号：正＝补入/返还、负＝追回；缺省或 0 400 BILL_003＝数字业务码 8003）",
                example = "-3000")
        Long delta,

        /** 原因（必填留痕；至多 500 字） */
        @Schema(description = "原因（<strong>必填</strong>——随流水调整行与动作留痕落档；缺失或空白 400 BILL_005"
                + "＝数字业务码 8005，超 500 字 400 BILL_006＝8006）", example = "平台故障退款返还：多扣部分追回")
        String reason
) {
}
