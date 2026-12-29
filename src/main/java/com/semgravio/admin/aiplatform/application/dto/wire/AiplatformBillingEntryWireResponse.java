package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform 后台流水清单行的 wire 镜像——与 aiplatform {@code BackofficeBillingEntryResponse}
 * （#750，GET /api/backoffice/billing/entries）字段同构：append-only 账本单行投影（金额带符号、
 * 变动后余额、入账来源仅入账行有值、账户池归属账户与流水上的项目、备注、操作者与时间）。
 *
 * @param entryId      流水行 id（TSID 十进制字符串）
 * @param poolId       所属余额池 id（TSID 十进制字符串）
 * @param kind         行种类码（1=入账 2=扣减 3=调整）
 * @param kindName     行种类中文名
 * @param source       入账来源码（仅入账行：1=自助充值 2=赠送 3=手动充值；其余 null）
 * @param sourceName   入账来源中文名（仅入账行；其余 null）
 * @param amount       金额（分，带符号）
 * @param balanceAfter 行落定后池余额（分，可负）
 * @param currency     币种（ISO 4217，v1 恒 CNY）
 * @param accountId    账户池归属账号 id（仅账户池流水有值）
 * @param accountName  账户池归属账号显示名（仅账户池流水有值）
 * @param projectId    流水上的项目 id（扣减必有；项目池入账/调整也有）
 * @param projectName  流水上的项目名（软引用缺档为 null）
 * @param note         备注（可空）
 * @param operatorId   后台动作操作者标识（可空）
 * @param operatorName 后台动作操作者名（可空）
 * @param createdAt    落定时间
 */
public record AiplatformBillingEntryWireResponse(
        String entryId,
        String poolId,
        Integer kind,
        String kindName,
        Integer source,
        String sourceName,
        Long amount,
        Long balanceAfter,
        String currency,
        String accountId,
        String accountName,
        String projectId,
        String projectName,
        String note,
        String operatorId,
        String operatorName,
        LocalDateTime createdAt
) {
}
