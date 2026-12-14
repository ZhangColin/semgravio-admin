package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * aiplatform 余额提醒配置变更留痕 wire 响应行——与 aiplatform
 * {@code BackofficeProviderBalanceAlertTraceResponse}（#723）字段同构：append-only、
 * 最近先；阈值变更带账号键、收件邮箱变更为 null。
 *
 * <p>{@code id} 是 int64 JSON number（不套 TSID 字符串惯例）；用 BigInteger 承接可避免
 * cartisan-web 全局 {@code Long/long → ToStringSerializer} 把它序列化为字符串。</p>
 *
 * @param id           留痕标识（int64 JSON number）
 * @param kind         变更类型 code：1 收件邮箱、2 阈值
 * @param kindName     变更类型中文名
 * @param providerKey  阈值变更的账号键；收件邮箱变更为 null
 * @param oldValue     变更前值
 * @param newValue     变更后值
 * @param operatorId   操作者 id
 * @param operatorName 操作者名
 * @param createdAt    变更时刻
 */
public record AiplatformProviderAccountBalanceAlertTraceWireResponse(
        BigInteger id,
        Integer kind,
        String kindName,
        String providerKey,
        String oldValue,
        String newValue,
        String operatorId,
        String operatorName,
        LocalDateTime createdAt
) {
}
