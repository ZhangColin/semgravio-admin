package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.Instant;

/**
 * aiplatform 手动充值录入命令体的 wire 镜像——与 aiplatform {@code ManualTopupCommand}（#535）
 * 字段同构：{@code {accountId, projectId, receivedAmountFen, receivedAt, evidence, note}}（字段序同
 * swagger）。凭证三字段必填（缺失即拒 BILL_021）归 provider 裁决。issue #162 起由用户路径
 * {@code /users/{accountId}/billing/manual-topups} 映射而来：{@code accountId} 取路径单目标、
 * {@code projectId} 恒 null。
 *
 * <p>出站序列化口径：三个 Long → JSON string（同赠送命令体）；{@code receivedAt} Instant → ISO-8601
 * （UTC 带 Z，生产 mapper WRITE_DATES_AS_TIMESTAMPS 关——同单价改价 effectiveFrom）；null 肢照常
 * 序列化在场（receivedAmountFen 缺省 null＝provider 判 BILL_021、note 缺省 null＝provider 落缺省
 * 备注），BFF 不代判不代填。</p>
 *
 * @param accountId         入账账户（与 projectId 恰选其一）
 * @param projectId         入账项目（与 accountId 恰选其一——入项目池即选定项目扣减源）
 * @param receivedAmountFen 实到金额（分，正整数——必填 BILL_021、非正 BILL_002）
 * @param receivedAt        实到时间（ISO-8601 Instant——必填 BILL_021）
 * @param evidence          依据（必填 BILL_021——银行回单号/转账备注等）
 * @param note              备注（可空——缺省落「对公转账手动充值」，超 500 字 BILL_006）
 */
public record AiplatformBillingManualTopupWireRequest(
        Long accountId,
        Long projectId,
        Long receivedAmountFen,
        Instant receivedAt,
        String evidence,
        String note
) {
}
