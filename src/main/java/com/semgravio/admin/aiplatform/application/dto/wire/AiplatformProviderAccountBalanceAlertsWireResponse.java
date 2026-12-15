package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * aiplatform 余额告警读面 wire 响应——与 aiplatform
 * {@code BackofficeProviderBalanceAlertsResponse}（#723）字段同构：收件邮箱随包返回
 * （null＝未配置）＋告警账号行（低于阈值或已标红；账号键序）。
 *
 * @param recipientEmail 低余额提醒收件邮箱（null＝未配置）
 * @param alerts         告警账号（低于阈值或已标红；账号键序）
 */
public record AiplatformProviderAccountBalanceAlertsWireResponse(
        String recipientEmail,
        List<AlertEntryWire> alerts
) {

    /**
     * aiplatform 告警账号 wire 行——与 {@code AlertEntry} 字段同构（数值肢 BigDecimal，
     * checkedAt 可空时刻）。
     */
    public record AlertEntryWire(
            String providerKey,
            BigDecimal balanceAmount,
            String balanceCurrency,
            BigDecimal balanceThreshold,
            boolean low,
            boolean red,
            LocalDateTime checkedAt
    ) {
    }
}
