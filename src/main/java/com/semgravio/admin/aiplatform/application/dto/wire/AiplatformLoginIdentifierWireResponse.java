package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 平台账号登录标识的 wire 镜像——与 aiplatform {@code BackofficeAccountLoginIdentifierResponse}
 * （#745）字段同构：方式码＋方式名＋标识原文。一个账号可有多条登录标识（OIDC／邮箱／手机号）。
 *
 * @param provider     登录方式码（1=OIDC 2=EMAIL 3=PHONE）
 * @param providerName 登录方式名（OIDC／邮箱／手机号）
 * @param identifier   登录标识原文（OIDC sub／邮箱／手机号）
 */
public record AiplatformLoginIdentifierWireResponse(
        Integer provider,
        String providerName,
        String identifier
) {
}
