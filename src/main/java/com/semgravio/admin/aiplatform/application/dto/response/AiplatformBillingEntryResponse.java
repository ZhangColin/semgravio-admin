package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台流水清单行——北向出口，逐字镜像 aiplatform {@code BackofficeBillingEntryResponse}
 * （#750，GET /api/backoffice/billing/entries）：append-only 账本单行投影——金额带符号、
 * 变动后余额、入账来源（仅入账行）、账户池归属账户与流水上的项目名称（软引用缺档为 null）、
 * 备注、操作者与时间。
 *
 * @since 0.1.0
 */
public record AiplatformBillingEntryResponse(

        /** 流水行 id（TSID 十进制字符串） */
        @Schema(description = "流水行 id（TSID 十进制字符串）", example = "7201")
        String entryId,

        /** 所属余额池 id（TSID 十进制字符串） */
        @Schema(description = "所属余额池 id（TSID 十进制字符串）", example = "7101")
        String poolId,

        /** 行种类码（1=入账 2=扣减 3=调整） */
        @Schema(description = "行种类码（1=入账 2=扣减 3=调整）", example = "1")
        Integer kind,

        /** 行种类中文名（入账／扣减／调整） */
        @Schema(description = "行种类中文名（入账／扣减／调整）", example = "入账")
        String kindName,

        /** 入账来源码（仅入账行有值：1=自助充值 2=赠送 3=手动充值；扣减与调整行为 null） */
        @Schema(description = "入账来源码（仅入账行有值：1=自助充值 2=赠送 3=手动充值；"
                + "扣减与调整行为 null）", example = "1")
        Integer source,

        /** 入账来源中文名（自助充值／赠送／手动充值；扣减与调整行为 null） */
        @Schema(description = "入账来源中文名（自助充值／赠送／手动充值；扣减与调整行为 null）",
                example = "自助充值")
        String sourceName,

        /** 金额（分，带符号：入账正、扣减负、调整可正可负） */
        @Schema(description = "金额（分，带符号：入账正、扣减负、调整可正可负）", example = "20000")
        Long amount,

        /** 行落定后池余额（分，可负） */
        @Schema(description = "行落定后池余额（分，可负）", example = "20000")
        Long balanceAfter,

        /** 币种（ISO 4217，v1 恒 CNY） */
        @Schema(description = "币种（ISO 4217，v1 恒 CNY）", example = "CNY")
        String currency,

        /** 账户池归属账号 id（仅账户池流水有值） */
        @Schema(description = "账户池归属账号 id（仅账户池流水有值，TSID 十进制字符串；"
                + "项目池流水为 null）", example = "1001")
        String accountId,

        /** 账户池归属账号显示名（仅账户池流水有值） */
        @Schema(description = "账户池归属账号显示名（仅账户池流水有值；账号缺档或项目池流水为 null）",
                example = "文野")
        String accountName,

        /** 流水上的项目 id（扣减必有；项目池入账/调整也有） */
        @Schema(description = "流水上的项目 id（段归属项目，TSID 十进制字符串；扣减必有，"
                + "项目池入账/调整也有，账户池入账/调整为 null）", example = "100")
        String projectId,

        /** 流水上的项目名（软引用缺档为 null） */
        @Schema(description = "流水上的项目名（项目软引用缺档为 null）", example = "宠物店官网")
        String projectName,

        /** 备注（可空） */
        @Schema(description = "备注（充值/调整留痕面，可空）", example = "模拟收银台充值")
        String note,

        /** 后台动作操作者标识（无操作者/平台动作为 null） */
        @Schema(description = "后台动作操作者标识（无操作者/平台动作为 null）", example = "7001")
        String operatorId,

        /** 后台动作操作者名（可空） */
        @Schema(description = "后台动作操作者名（可空）", example = "运营·账务")
        String operatorName,

        /** 落定时间 */
        @Schema(description = "落定时间", example = "2026-12-01T10:00:00")
        LocalDateTime createdAt
) {
}
