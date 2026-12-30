package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台用户清单行——北向出口，逐字镜像 aiplatform {@code BackofficeAccountSummaryResponse}
 * （#745，GET /api/backoffice/accounts）：稳定寻址键 accountId、显示名、全部登录标识、语言、
 * 注册时间、账户池余额、名下项目数。只列平台账号（idn_accounts），不含访客。
 *
 * @since 0.1.0
 */
public record AiplatformUserSummaryResponse(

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
        long projectCount
) {
}
