package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 赠送命令体的 wire 镜像——与 aiplatform {@code GrantCommand}（#535）字段同构：
 * {@code {accountId, projectId, amountFen, note}}（字段序同 swagger）。issue #162 起由用户路径
 * {@code /users/{accountId}/billing/grant} 映射而来：{@code accountId} 取路径单目标、{@code projectId}
 * 恒 null（原项目池混合入口已删除）。
 *
 * <p>出站序列化口径：accountId/projectId/amountFen 为 Long → JSON string（cartisan-web 全局
 * Long→ToStringSerializer，provider 默认可回读——同订单 quote 的 amount）；null 肢照常序列化
 * 在场（全局 Jackson 含 null）：目标恰选其一的另一肢 null、amountFen 缺省 null 不伪造成 0。
 * 字段合法性全由 provider 写用例裁决，BFF 不代判不代填。</p>
 *
 * @param accountId 入账账户（与 projectId 恰选其一）
 * @param projectId 入账项目（与 accountId 恰选其一——入项目池即选定项目扣减源）
 * @param amountFen 赠送金额（分，正整数——BILL_002）
 * @param note      备注（可空——留痕面，超 500 字 BILL_006）
 */
public record AiplatformBillingGrantWireRequest(
        Long accountId,
        Long projectId,
        Long amountFen,
        String note
) {
}
