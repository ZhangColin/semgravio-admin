package com.semgravio.admin.aiplatform.application.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 平台账号的登录标识行——北向出口，逐字镜像 aiplatform {@code BackofficeAccountLoginIdentifierResponse}
 * （#745）：方式码＋方式名＋标识原文。一个账号可有多条登录标识（OIDC／邮箱／手机号），
 * 同一方式同一标识全局唯一。
 *
 * @since 0.1.0
 */
public record AiplatformLoginIdentifierResponse(

        /** 登录方式码（1=OIDC 2=EMAIL 3=PHONE） */
        @Schema(description = "登录方式码（1=OIDC 2=EMAIL 3=PHONE）", example = "2")
        Integer provider,

        /** 登录方式名（OIDC／邮箱／手机号） */
        @Schema(description = "登录方式名（OIDC／邮箱／手机号）", example = "邮箱")
        String providerName,

        /** 登录标识原文（OIDC sub／邮箱／手机号） */
        @Schema(description = "登录标识原文（OIDC sub／邮箱／手机号；同一方式同一标识全局唯一）",
                example = "user@example.com")
        String identifier
) {
}
