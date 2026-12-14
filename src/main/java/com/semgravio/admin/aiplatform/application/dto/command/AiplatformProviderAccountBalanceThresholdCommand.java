package com.semgravio.admin.aiplatform.application.dto.command;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台单账号低余额阈值修改北向命令——逐字镜像 aiplatform
 * {@code ProviderBalanceThresholdCommand}（issue #151 镜像 aiplatform #723）。
 * 阈值单位元、须大于 0（非法 400 PRJ_107）、入库保留两位小数——校验与舍入全归
 * provider，BFF 按 BigDecimal 明文小数原样透传。
 *
 * @since 0.1.0
 */
public record AiplatformProviderAccountBalanceThresholdCommand(

        /** 低余额提醒阈值（元，须大于 0；入库保留两位小数） */
        @Schema(description = "低余额提醒阈值（元，须大于 0；入库保留两位小数；非正值 400 "
                + "PRJ_107 由 provider 拒并透传）", example = "100.0")
        BigDecimal threshold
) {
}
