package com.semgravio.admin.aiplatform.application.dto.wire;

import java.util.List;

/**
 * aiplatform 能力配置 wire 响应行——与 aiplatform {@code BackofficeCapabilityConfigResponse}
 * （#708）字段同构：{@code {capabilityKey, displayName, candidates}}，candidates 为候选队列
 * （priority 升序，含停用行；空＝无可用供应商）。
 *
 * @param capabilityKey 独立接口类能力键（web_search／web_fetch）
 * @param displayName   能力展示名
 * @param candidates    候选队列（priority 升序＝队列序，含停用行）
 */
public record AiplatformCapabilityConfigWireResponse(
        String capabilityKey,
        String displayName,
        List<AiplatformCapabilityCandidateWireResponse> candidates
) {
}
