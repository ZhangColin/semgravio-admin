package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform 供应商账号 wire 响应——与 aiplatform
 * {@code BackofficeProviderAccountResponse}（#367 账号维护）字段同构：GET 清单/单行、
 * POST 创建、PUT 更新回执同形。
 *
 * <p><strong>apiKey 一律掩码回显</strong>（{@code apiKeyMasked} 尾 4 位——provider
 * {@code ProviderAccount#maskApiKey} 单点；null＝未配置）：接口回显面零明文 key。admin
 * 忠实透传掩码值——不二次处理、不尝试解掩（spec #101）。{@code vendor} 归一供应商
 * 原样透传（同供应商多账号行同填，不等同 providerKey——不从 providerKey 推导）。
 * {@code enabled} 为原生 boolean（provider 恒在场）。</p>
 *
 * @param providerKey  键名＝协议路由前缀
 * @param vendor       归一供应商（计量/单价匹配的维度腿；同供应商多账号行同填）
 * @param baseUrl      账号 baseUrl
 * @param apiKeyMasked apiKey 掩码形（尾 4 位；null＝未配置）
 * @param enabled      启用态
 * @param operatorId   最近写者 id（null＝种子/迁移写入）
 * @param operatorName 最近写者名（直读展示）
 * @param updatedAt    最近写入时刻
 */
public record AiplatformProviderAccountWireResponse(
        String providerKey,
        String vendor,
        String baseUrl,
        String apiKeyMasked,
        boolean enabled,
        String operatorId,
        String operatorName,
        LocalDateTime updatedAt
) {
}
