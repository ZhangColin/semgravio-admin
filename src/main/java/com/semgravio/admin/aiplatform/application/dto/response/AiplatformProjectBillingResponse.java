package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台项目余额与扣减源只读响应——北向出口，逐字镜像 aiplatform
 * {@code BackofficeProjectBillingResponse}（#750，GET /api/backoffice/projects/{projectId}/billing）：
 * 项目余额池（从未入池为 null）、扣减源与定格账户、选定时间、翻转时间与付费状态。从未入池/
 * 未选源各字段为 null 不报错；项目不存在或畸形 id 404 PRJ_001 原样透传。
 *
 * @since 0.1.0
 */
public record AiplatformProjectBillingResponse(

        /** 项目 id（TSID 十进制字符串） */
        @Schema(description = "项目 id（TSID 十进制字符串）", example = "100")
        String projectId,

        /** 项目余额池（从未入池为 null） */
        @Schema(description = "项目余额池（从未入池为 null）")
        Pool pool,

        /** 扣减源码（1=账户余额 2=项目余额；未选为 null） */
        @Schema(description = "扣减源码（1=账户余额 2=项目余额；未选为 null）", example = "1")
        Integer deductionSource,

        /** 扣减源名（账户余额／项目余额；未选为 null） */
        @Schema(description = "扣减源名（账户余额／项目余额；未选为 null）", example = "账户余额")
        String deductionSourceName,

        /** 选「账户余额」时的账户定格 id（TSID 十进制字符串；未选或项目源为 null） */
        @Schema(description = "选「账户余额」时的账户定格 id（TSID 十进制字符串；未选或项目源为 null）",
                example = "1001")
        String sourceAccountId,

        /** 定格账户显示名（未选/项目源/账号缺档为 null） */
        @Schema(description = "定格账户显示名（未选/项目源/账号缺档为 null）", example = "文野")
        String sourceAccountName,

        /** 扣减源选定/最近调整时点（未选为 null） */
        @Schema(description = "扣减源选定/最近调整时点（未选为 null）",
                example = "2026-12-02T10:00:00Z")
        Instant sourceSelectedAt,

        /** 付费状态翻转时点（null＝未翻转即试用） */
        @Schema(description = "付费状态翻转时点（null＝未翻转即试用）",
                example = "2026-12-03T09:00:00Z")
        Instant flippedAt,

        /** 付费状态（true＝已翻转付费；false＝试用） */
        @Schema(description = "付费状态（true＝已翻转付费；false＝试用）", example = "false")
        boolean paid
) {

    /**
     * 项目余额池摘要：池 id、余额（分，可为负）与币种。
     */
    public record Pool(

            /** 项目余额池 id（TSID 十进制字符串） */
            @Schema(description = "项目余额池 id（TSID 十进制字符串）", example = "7103")
            String poolId,

            /** 余额（分，可为负——负余额软模型） */
            @Schema(description = "余额（分，可为负——负余额软模型）", example = "4000")
            Long balance,

            /** 币种（ISO 4217，v1 恒 CNY） */
            @Schema(description = "币种（ISO 4217，v1 恒 CNY）", example = "CNY")
            String currency
    ) {
    }
}
