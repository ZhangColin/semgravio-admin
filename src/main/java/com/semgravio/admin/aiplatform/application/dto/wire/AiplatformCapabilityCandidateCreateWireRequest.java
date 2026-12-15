package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 能力候选增命令体的 wire 镜像——与 aiplatform
 * {@code CapabilityCandidateCreateCommand}（#708）字段同构：{@code {providerKey, priority, enabled}}
 * （字段序同 swagger）。providerKey 必填（400 PRJ_096）、账号须已有行（400 PRJ_071）、账号行
 * 队列内唯一（409 PRJ_099）。
 *
 * <p>{@code priority} <strong>Integer 装箱</strong>——null 出站在场＝provider 缺省追加队尾；
 * 显式 1..队尾+1＝插位（越界 400 PRJ_098）。{@code enabled} <strong>Boolean 装箱</strong>——
 * null 出站在场＝provider 缺省 true。</p>
 *
 * @param providerKey 供应商账号行键（必填）
 * @param priority    队列序（缺省＝追加队尾；显式值＝插位）
 * @param enabled     行级启停（缺省 true）
 */
public record AiplatformCapabilityCandidateCreateWireRequest(
        String providerKey,
        Integer priority,
        Boolean enabled
) {
}
