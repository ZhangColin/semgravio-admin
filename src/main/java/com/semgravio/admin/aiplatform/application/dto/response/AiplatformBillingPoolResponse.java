package com.semgravio.admin.aiplatform.application.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台余额池清单行——北向出口，逐字镜像 aiplatform {@code BackofficeBillingPoolResponse}
 * （#750，GET /api/backoffice/billing/pools）：账户池填账户字段、项目池填项目字段（互斥，
 * 另一侧为 null）；余额可为负。
 *
 * @since 0.1.0
 */
public record AiplatformBillingPoolResponse(

        /** 余额池 id（TSID 十进制字符串） */
        @Schema(description = "余额池 id（TSID 十进制字符串）", example = "7101")
        String poolId,

        /** 池种类码（1=账户池 2=项目池） */
        @Schema(description = "池种类码（1=账户池 2=项目池）", example = "1")
        Integer kind,

        /** 池种类中文名（账户池／项目池） */
        @Schema(description = "池种类中文名（账户池／项目池）", example = "账户池")
        String kindName,

        /** 归属账号 id（仅账户池有值，TSID 十进制字符串；项目池为 null） */
        @Schema(description = "归属账号 id（仅账户池有值，TSID 十进制字符串；项目池为 null）",
                example = "1001")
        String accountId,

        /** 归属账号显示名（仅账户池有值；账号缺档为 null） */
        @Schema(description = "归属账号显示名（仅账户池有值；账号缺档为 null）", example = "文野")
        String accountName,

        /** 归属项目 id（仅项目池有值，TSID 十进制字符串；账户池为 null） */
        @Schema(description = "归属项目 id（仅项目池有值，TSID 十进制字符串；账户池为 null）",
                example = "100")
        String projectId,

        /** 归属项目名（仅项目池有值；项目缺档为 null） */
        @Schema(description = "归属项目名（仅项目池有值；项目缺档为 null）", example = "宠物店官网")
        String projectName,

        /** 余额（分，可为负——负余额软模型） */
        @Schema(description = "余额（分，可为负——负余额软模型）", example = "-1200")
        Long balance,

        /** 币种（ISO 4217，v1 恒 CNY） */
        @Schema(description = "币种（ISO 4217，v1 恒 CNY）", example = "CNY")
        String currency
) {
}
