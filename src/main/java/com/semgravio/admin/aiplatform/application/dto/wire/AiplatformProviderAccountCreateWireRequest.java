package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 供应商账号创建命令体的 wire 镜像——与 aiplatform
 * {@code ProviderAccountCreateCommand}（#367 账号落库）字段同构：键名（＝协议路由前缀）
 * 随体、vendor 归一供应商（缺省＝providerKey 同值，由 provider 落定——BFF 不代填）、
 * baseUrl 必填、apiKey 写收全量值（null/空白＝暂不配置）、enabled 缺省 true。
 *
 * <p>字段合法性（键名已存在 409 PRJ_067、baseUrl 必填 400 PRJ_069、vendor 受控值
 * 400 PRJ_087、操作者缺头 400 PRJ_034）由 provider 聚合守卫裁决，BFF 不代判不代填
 * ——同 {@link AiplatformAgentConfigUpdateWireRequest} 形制。{@code vendor} 与
 * {@code enabled} 为可空肢（String/Boolean 装箱）——null 出站在场＝provider 缺省，不
 * 臆造默认值。</p>
 *
 * @param providerKey 键名＝协议路由前缀（volcengine/deepseek 等）
 * @param vendor      归一供应商（null＝provider 落 providerKey 同值）
 * @param baseUrl     账号 baseUrl（必填）
 * @param apiKey      凭证全量值（null/空白＝暂不配置）
 * @param enabled     启用态（缺省 true）
 */
public record AiplatformProviderAccountCreateWireRequest(
        String providerKey,
        String vendor,
        String baseUrl,
        String apiKey,
        Boolean enabled
) {
}
