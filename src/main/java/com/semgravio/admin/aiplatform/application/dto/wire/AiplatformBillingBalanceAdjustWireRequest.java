package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 余额调整命令体的 wire 镜像——与 aiplatform {@code BalanceAdjustCommand}（#535）
 * 字段同构：{@code {accountId, projectId, delta, reason}}（字段序同 swagger）。issue #162 起由用户
 * 路径 {@code /users/{accountId}/billing/adjustments} 映射而来：{@code accountId} 取路径单目标、
 * {@code projectId} 恒 null。目标池须已存在
 * （BILL_022）、调整额非零带符号（BILL_003）、原因必填（BILL_005）归 provider 裁决。
 *
 * <p>出站序列化口径：三个 Long → JSON string（同赠送命令体），delta 带符号原样出站（正＝补入/
 * 返还、负＝追回——符号语义归 provider）；null 肢照常序列化在场（未选目标肢 null、delta 缺省 null
 * ＝provider 视 0 判 BILL_003，不伪造成显式 0）。</p>
 *
 * @param accountId 调整账户池（与 projectId 恰选其一——池须已存在）
 * @param projectId 调整项目池（与 accountId 恰选其一——池须已存在）
 * @param delta     调整额（分，非零带符号——BILL_003）
 * @param reason    原因（必填留痕——BILL_005，超 500 字 BILL_006）
 */
public record AiplatformBillingBalanceAdjustWireRequest(
        Long accountId,
        Long projectId,
        Long delta,
        String reason
) {
}
