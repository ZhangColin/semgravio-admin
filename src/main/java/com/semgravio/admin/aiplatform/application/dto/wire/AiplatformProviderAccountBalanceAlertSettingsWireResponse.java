package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform 余额提醒全局设置 wire 响应——与 aiplatform
 * {@code BackofficeProviderBalanceAlertSettingsResponse}（#723）字段同构：收件邮箱
 * （null＝未配置）＋最近调整操作者两肢＋时刻。
 *
 * @param recipientEmail 低余额提醒收件邮箱（null＝未配置）
 * @param operatorId     最近调整操作者 id（null＝种子/迁移写入）
 * @param operatorName   最近调整操作者名
 * @param updatedAt      最近调整时刻
 */
public record AiplatformProviderAccountBalanceAlertSettingsWireResponse(
        String recipientEmail,
        String operatorId,
        String operatorName,
        LocalDateTime updatedAt
) {
}
