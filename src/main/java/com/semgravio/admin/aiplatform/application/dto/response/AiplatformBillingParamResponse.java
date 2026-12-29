package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台计费参数清单行——北向出口，逐字镜像 aiplatform {@code BackofficeBillingParamResponse}
 * （#751，GET /api/backoffice/billing/params）：{@code bil_params} 现值面全量行——参数键、值、
 * 最近调整操作者与更新时间（非流水，行 UPDATE 自带操作者留痕）。
 *
 * @since 0.1.0
 */
public record AiplatformBillingParamResponse(

        /** 参数键（自然键，如 conversion_rate） */
        @Schema(description = "参数键（自然键，如 conversion_rate）", example = "conversion_rate")
        String paramKey,

        /** 参数值（无量纲正数，精度 20,10） */
        @Schema(description = "参数值（无量纲正数，精度 20,10）", example = "1.0000000000")
        BigDecimal paramValue,

        /** 最近调整操作者标识（存量种子行/早期无操作者写入为 null；平台 #754 起写口两头必填） */
        @Schema(description = "最近调整操作者标识（存量种子行/早期无操作者写入为 null；平台 #754 起写口两头必填，缺任一 400 BILL_028）", example = "7001")
        String operatorId,

        /** 最近调整操作者名（直读展示） */
        @Schema(description = "最近调整操作者名（直读展示）", example = "运营·账务")
        String operatorName,

        /** 最近更新时间 */
        @Schema(description = "最近更新时间", example = "2026-12-05T10:00:00")
        LocalDateTime updatedAt
) {
}
