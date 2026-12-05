package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 候选增命令体的 wire 镜像——与 aiplatform {@code ModelConfigCandidateCreateCommand}
 * （#559）字段同构：{@code {providerKey, modelName, priority, enabled}}（字段序同 swagger）。
 * providerKey/modelName 必填（400 PRJ_088）、通道须已有行（400 PRJ_071）、候选身份队列内唯一
 * （409 PRJ_091）。
 *
 * <p>{@code priority} <strong>Integer 装箱</strong>——null 出站在场＝provider 缺省追加队尾；显式
 * 1..队尾+1＝插位（既有候选顺移，越界 400 PRJ_090）。{@code enabled} <strong>Boolean 装箱</strong>
 * ——null 出站在场＝provider 缺省 true（若用原生 boolean，北向缺省会被绑定层落成 false＝候选
 * 入队即不参队，语义反了）。字段合法性全由 provider 聚合守卫裁决，BFF 不代判不代填。</p>
 *
 * @param providerKey 通道键（必须已在通道面建行）
 * @param modelName   实际模型名（必填）
 * @param priority    队列序（缺省＝追加队尾；显式值＝插位）
 * @param enabled     行级启停（缺省 true）
 */
public record AiplatformModelConfigCandidateCreateWireRequest(
        String providerKey,
        String modelName,
        Integer priority,
        Boolean enabled
) {
}
