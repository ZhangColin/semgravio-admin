package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台余额提醒全局设置读面／写口回执——北向出口，逐字镜像 aiplatform
 * {@code BackofficeProviderBalanceAlertSettingsResponse}（issue #151 镜像 aiplatform
 * #723）。收件邮箱全平台一个（null＝未配置，只提示不发邮件）＋最近调整操作者与时刻。
 *
 * @since 0.1.0
 */
public record AiplatformProviderAccountBalanceAlertSettingsResponse(

        /** 低余额提醒收件邮箱（全平台一个；null＝未配置，只提示不发邮件） */
        @Schema(description = "低余额提醒收件邮箱（全平台一个；null＝未配置，只提示不发邮件）",
                example = "ops@example.com")
        String recipientEmail,

        /** 最近调整操作者 id（null＝种子/迁移写入） */
        @Schema(description = "最近调整操作者 id（null＝种子/迁移写入）", example = "700210")
        String operatorId,

        /** 最近调整操作者名 */
        @Schema(description = "最近调整操作者名", example = "运营·余额管理员")
        String operatorName,

        /** 最近调整时刻 */
        @Schema(description = "最近调整时刻")
        LocalDateTime updatedAt
) {
}
