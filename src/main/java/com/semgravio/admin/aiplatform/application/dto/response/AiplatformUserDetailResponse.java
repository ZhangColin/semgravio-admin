package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台用户详情——北向出口，逐字镜像 aiplatform {@code BackofficeAccountDetailResponse}
 * （#745，GET /api/backoffice/accounts/{accountId}）：清单字段全量＋进行中/已归档项目数
 * （项目总数 projectCount ＝两者之和）。不存在或非数值 accountId 的 404 IDN_004 原样透传。
 *
 * @since 0.1.0
 */
public record AiplatformUserDetailResponse(

        /** 账号标识（TSID 十进制字符串） */
        @Schema(description = "账号标识（TSID 十进制字符串，后台唯一寻址键）", example = "123456789012345678")
        String accountId,

        /** 显示名 */
        @Schema(description = "显示名", example = "张三")
        String displayName,

        /** 登录标识列表（可多条：OIDC／邮箱／手机号） */
        @Schema(description = "登录标识列表（一个账号可多条：OIDC／邮箱／手机号）")
        List<AiplatformLoginIdentifierResponse> loginIdentifiers,

        /** 界面语言偏好（zh／en；未设置过为 null） */
        @Schema(description = "界面语言偏好（zh／en；未设置过为 null）", example = "zh")
        String language,

        /** 建档时间 */
        @Schema(description = "建档时间", example = "2026-12-29T10:00:00")
        LocalDateTime createdAt,

        /** 账户池余额（分；无池为 0） */
        @Schema(description = "账户池余额（分；无池为 0）", example = "0")
        long balance,

        /** 名下项目数（含已归档） */
        @Schema(description = "名下项目数（含已归档）", example = "2")
        long projectCount,

        /** 进行中项目数（未归档） */
        @Schema(description = "进行中项目数（未归档）", example = "1")
        long activeProjectCount,

        /** 已归档项目数 */
        @Schema(description = "已归档项目数", example = "1")
        long archivedProjectCount
) {
}
