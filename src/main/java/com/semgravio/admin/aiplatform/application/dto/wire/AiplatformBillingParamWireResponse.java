package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * aiplatform 计费参数清单行的 wire 镜像——与 aiplatform {@code BackofficeBillingParamResponse}
 * （#751，GET /api/backoffice/billing/params）字段同构：{@code bil_params} 现值面全量行——
 * 参数键、值、最近调整操作者与更新时间（非流水，行 UPDATE 自带操作者留痕）。
 *
 * @param paramKey     参数键（自然键，如 conversion_rate）
 * @param paramValue   参数值（无量纲正数）
 * @param operatorId   最近调整操作者标识（存量种子行/早期无操作者写入为 null）
 * @param operatorName 最近调整操作者名（直读展示）
 * @param updatedAt    最近更新时间
 */
public record AiplatformBillingParamWireResponse(
        String paramKey,
        BigDecimal paramValue,
        String operatorId,
        String operatorName,
        LocalDateTime updatedAt
) {
}
