package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigInteger;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台余额提醒配置变更留痕行——北向出口，逐字镜像 aiplatform
 * {@code BackofficeProviderBalanceAlertTraceResponse}（issue #151 镜像 aiplatform #723）。
 * append-only、最近先；每次实际变更一条（阈值带账号键、收件邮箱带 null），含前后值、
 * 操作者与时刻；值无动的幂等写不落痕。
 *
 * <p><strong>{@code id} 为数字型别</strong>：平台契约是 int64 JSON number（区别于其他域
 * TSID 字符串惯例——本字段不套字符串）。cartisan-web 全局 {@code Long/long →
 * ToStringSerializer} 会把 Long 序列化成字符串，故此处用 {@code BigInteger} 承接并显式
 * 声明 {@code integer/int64}，确保北向 JSON number 与 provider swagger 一致。</p>
 *
 * @since 0.1.0
 */
public record AiplatformProviderAccountBalanceAlertTraceResponse(

        /** 留痕标识（int64 JSON number——不套 TSID 字符串口径） */
        @Schema(type = "integer", format = "int64", description = "留痕标识（int64 JSON number——"
                + "不套其它域 TSID 字符串惯例）", example = "700300000000001")
        BigInteger id,

        /** 变更类型 code：1 收件邮箱、2 阈值 */
        @Schema(description = "变更类型 code：1 收件邮箱、2 阈值", example = "2")
        Integer kind,

        /** 变更类型中文名 */
        @Schema(description = "变更类型中文名", example = "阈值")
        String kindName,

        /** 阈值变更的账号键；收件邮箱变更为 null */
        @Schema(description = "阈值变更的账号键；收件邮箱变更为 null", example = "deepseek")
        String providerKey,

        /** 变更前值 */
        @Schema(description = "变更前值", example = "100.0")
        String oldValue,

        /** 变更后值 */
        @Schema(description = "变更后值", example = "80.0")
        String newValue,

        /** 操作者 id */
        @Schema(description = "操作者 id", example = "700210")
        String operatorId,

        /** 操作者名 */
        @Schema(description = "操作者名", example = "运营·余额管理员")
        String operatorName,

        /** 变更时刻 */
        @Schema(description = "变更时刻")
        LocalDateTime createdAt
) {
}
