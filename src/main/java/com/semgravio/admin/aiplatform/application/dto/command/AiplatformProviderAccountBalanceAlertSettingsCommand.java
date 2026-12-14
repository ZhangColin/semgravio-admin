package com.semgravio.admin.aiplatform.application.dto.command;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台余额提醒收件邮箱修改北向命令——逐字镜像 aiplatform
 * {@code ProviderBalanceAlertSettingsCommand}（issue #151 镜像 aiplatform #723）。
 * 全平台一个收件邮箱；空＝清空（只提示不发邮件）。格式校验（非法 400 PRJ_108）与
 * 操作者守卫（缺头 400 PRJ_034）全归 provider，BFF 零校验原样透传。
 *
 * @since 0.1.0
 */
public record AiplatformProviderAccountBalanceAlertSettingsCommand(

        /** 低余额提醒收件邮箱（全平台一个；空＝只提示不发邮件） */
        @Schema(description = "低余额提醒收件邮箱（全平台一个；空＝清空，只提示不发邮件；"
                + "邮箱格式非法 400 PRJ_108 由 provider 拒并透传）", example = "ops@example.com")
        String recipientEmail
) {
}
