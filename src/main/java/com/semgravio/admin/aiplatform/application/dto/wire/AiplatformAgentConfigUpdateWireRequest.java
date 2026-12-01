package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 智能体配置全量写命令体的 wire 镜像——与 aiplatform {@code AgentConfigUpdateCommand}
 * （#251 智能体运营配置）字段同构：覆盖两件（systemPrompt/modelConfigKey）＋增强工具开关两件。
 *
 * <p>出站序列化口径：字段全 String/Boolean 无 Long/BigDecimal 特殊口径；开关<strong>Boolean
 * 装箱</strong>（与 provider 命令同型）——北向缺省＝null 出站在场（全局 Jackson 含 null）＝
 * provider 回落缺省 true 开，原生 boolean 会把缺省绑成 false（关）语义反了。覆盖两件 null＝
 * 清空回落枚举默认；配置键非空须在模型配置面有行且启用（PRJ_074/075），由 provider 写用例
 * 裁决，admin 不代判不预校验。</p>
 *
 * @param systemPrompt     覆盖 systemPrompt（null＝清空回落枚举默认）
 * @param modelConfigKey   覆盖模型配置键（null＝清空回落枚举默认）
 * @param webSearchEnabled 联网搜索开关（null＝provider 缺省 true 开）
 * @param fetchUrlEnabled  网页抓取开关（null＝provider 缺省 true 开）
 */
public record AiplatformAgentConfigUpdateWireRequest(
        String systemPrompt,
        String modelConfigKey,
        Boolean webSearchEnabled,
        Boolean fetchUrlEnabled
) {
}
