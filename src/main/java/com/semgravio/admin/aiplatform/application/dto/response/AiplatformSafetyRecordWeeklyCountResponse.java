package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigInteger;
import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台审核记录按周计数行——北向出口，逐字镜像 aiplatform
 * {@code BackofficeSafetyRecordWeeklyCountResponse}（issue #157，父 spec #149 阶段 8，
 * 镜像 provider #715）：四类审核记录按周一起始的 UTC 周与类型计数，按周倒序、同周按类型
 * 升序；无数据返回空数组。
 *
 * <p><strong>{@code count} 为数字型别</strong>：平台契约是 int64 JSON number。cartisan-web
 * 全局 {@code Long/long → ToStringSerializer} 会把 Long 序列化成字符串，故此处用
 * {@code BigInteger} 承接并显式声明 {@code integer/int64}，确保北向 JSON number 与 provider
 * swagger 一致。</p>
 *
 * @since 0.1.0
 */
public record AiplatformSafetyRecordWeeklyCountResponse(

        /** 审核记录类型 code：1=用户的话被挡下、2=回答或图片被拦、3=超限后不带审核重发、4=供应商不支持所以没审核 */
        @Schema(description = "审核记录类型 code：1=用户的话被挡下、2=回答或图片被拦、"
                + "3=超限后不带审核重发、4=供应商不支持所以没审核", example = "1")
        Integer type,

        /** 周起始日（UTC 周一起始，YYYY-MM-DD） */
        @Schema(description = "周起始日（UTC 周一起始，YYYY-MM-DD）", example = "2026-12-07")
        LocalDate weekStart,

        /** 该周该类型审核记录条数（int64 JSON number） */
        @Schema(type = "integer", format = "int64",
                description = "该周该类型审核记录条数（int64 JSON number）", example = "42")
        BigInteger count
) {
}
