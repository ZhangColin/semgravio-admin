package com.semgravio.admin.aiplatform.application.dto.command;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台用户赠送北向命令——运营人员提交的「给平台用户账户池赠送」意图（用户路径
 * {@code /users/{accountId}/billing/grant}，父 spec #160，issue #162）。入账目标账户由路径
 * {@code accountId} 携带（出站映射到平台原路径 {@code /api/backoffice/billing/grant} 的
 * {@code accountId} 单目标、{@code projectId} 恒 null），命令体只承载金额与备注。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>（照候选增命令先例）：全部判定归 provider 写用例，BFF
 * 不加戏不重复校验。两件皆 <strong>装箱可空</strong>：amountFen 缺省 null 出站在场，provider
 * 视 0 判 400 BILL_002（8002），不伪造成显式 0；note 缺省 null 在场（无备注）。操作者身份不在
 * 命令体——经框架 {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传出站落痕，缺任一
 * 由 provider 400 BILL_028（8028）拒。回执＝动作回执六件（见 {@code AiplatformBillingActionResponse}）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformBillingGrantCommand(

        /** 赠送金额（分，正整数；缺省/非正 400 BILL_002） */
        @Schema(description = "赠送金额（分，正整数；缺省或非正 400 BILL_002＝数字业务码 8002）", example = "10000")
        Long amountFen,

        /** 备注（可空——留痕面；至多 500 字） */
        @Schema(description = "备注（可空——随流水行与动作留痕落档；超 500 字 400 BILL_006＝数字业务码 8006）",
                example = "演示赠送")
        String note
) {
}
