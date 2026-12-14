package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform 能力候选 wire 响应行——与 aiplatform {@code BackofficeCapabilityCandidateResponse}
 * （#708）字段同构：候选队列读面与增/改/删三写口回执同形＝<strong>整队列</strong>，data 为
 * 裸 List 按 priority 升序（含停用行）。
 *
 * <p>{@code priority}/{@code enabled} 为原生 int/boolean（provider 恒在场）；{@code apiKeyMasked}
 * 掩码忠实透传（null＝未配置）。</p>
 *
 * @param priority     队列序（小者先；首位即首选）
 * @param providerKey  供应商账号行键
 * @param vendor       归一供应商（决定用哪份供应商实现）
 * @param baseUrl      账号行 baseUrl
 * @param apiKeyMasked 账号行 apiKey 掩码形（尾 4 位；null＝未配置）
 * @param enabled      行级启停（false＝读面保留但不参调用）
 * @param operatorId   最近写者 id（null＝种子/迁移写入）
 * @param operatorName 最近写者名（直读展示）
 * @param updatedAt    最近写入时刻
 */
public record AiplatformCapabilityCandidateWireResponse(
        int priority,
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
