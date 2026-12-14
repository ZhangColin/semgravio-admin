package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台页面顶部余额告警读面——北向出口，逐字镜像 aiplatform
 * {@code BackofficeProviderBalanceAlertsResponse}（issue #151 镜像 aiplatform #723）。
 * 只列低于阈值或已标红的账号（账号键序）；收件邮箱随包返回（null＝未配置）。
 *
 * @since 0.1.0
 */
public record AiplatformProviderAccountBalanceAlertsResponse(

        /** 低余额提醒收件邮箱（null＝未配置） */
        @Schema(description = "低余额提醒收件邮箱（null＝未配置）", example = "ops@example.com")
        String recipientEmail,

        /** 告警账号（低于阈值或已标红；账号键序） */
        @Schema(description = "告警账号（低于阈值或已标红；账号键序）")
        List<AlertEntry> alerts
) {

    /**
     * 告警账号行（与 provider swagger {@code AlertEntry} 逐字段同构）：余额与阈值原值透传，
     * low＝是否低于阈值、red＝是否已标红、checkedAt＝最近一次成功查询时刻。
     */
    public record AlertEntry(

            /** 账号键名 */
            @Schema(description = "账号键名", example = "deepseek")
            String providerKey,

            /** 最近查询余额（展示币种口径） */
            @Schema(description = "最近查询余额（展示币种口径）", example = "42.5")
            BigDecimal balanceAmount,

            /** 展示币种 */
            @Schema(description = "展示币种", example = "CNY")
            String balanceCurrency,

            /** 低余额阈值（元） */
            @Schema(description = "低余额阈值（元）", example = "100.0")
            BigDecimal balanceThreshold,

            /** 是否低于阈值 */
            @Schema(description = "是否低于阈值")
            boolean low,

            /** 是否已标红（余额不足失败或账户不可用） */
            @Schema(description = "是否已标红（余额不足失败或账户不可用）")
            boolean red,

            /** 最近一次成功查询时刻 */
            @Schema(description = "最近一次成功查询时刻")
            LocalDateTime checkedAt
    ) {
    }
}
