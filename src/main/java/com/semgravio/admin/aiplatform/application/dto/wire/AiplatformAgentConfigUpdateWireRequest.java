package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigDecimal;

/**
 * aiplatform 智能体配置全量写命令体的 wire 镜像——与 aiplatform {@code AgentConfigUpdateCommand}
 * （#251 智能体运营配置；#714 内容安全审核开关＋#669 生成上限，issue #155）字段同构：覆盖两件
 * （systemPrompt/modelConfigKey）＋增强工具开关两件＋内容安全审核开关＋生成上限三件。
 *
 * <p>出站序列化口径：开关<strong>Boolean 装箱</strong>（与 provider 命令同型）——北向缺省＝
 * null 出站在场（全局 Jackson 含 null）＝provider 回落缺省 true 开，原生 boolean 会把缺省绑成
 * false（关）语义反了。生成上限三件<strong>BigDecimal</strong>（与 provider 命令同型，语义为
 * 可空整数）：null／缺省＝清空覆盖回落代码缺省，非正值＝显式不限；小数由平台域面整性校验拒
 * 400 PRJ_093（4034 族外 PRJ_093＝数字业务码 4093）——若在 admin 用 Integer 承接，小数会被
 * 绑定层拦成框架 400 而非平台 PRJ_093 原文，故照 provider 用 BigDecimal 原样透传。覆盖两件
 * null＝清空回落枚举默认；配置键非空须在模型配置面有行且启用（PRJ_074/075），由 provider 写
 * 用例裁决，admin 不代判不预校验。<strong>PUT 全量语义</strong>：BFF 不做服务端回填——缺省值
 * 会改写状态，调用方需先读后写、全量携带当前值。</p>
 *
 * @param systemPrompt        覆盖 systemPrompt（null＝清空回落枚举默认）
 * @param modelConfigKey      覆盖模型配置键（null＝清空回落枚举默认）
 * @param webSearchEnabled    联网搜索开关（null＝provider 缺省 true 开）
 * @param fetchUrlEnabled     网页抓取开关（null＝provider 缺省 true 开）
 * @param safetyCheckEnabled  内容安全审核开关（null＝provider 缺省 true 开）
 * @param roundsLimit         生成上限·轮数（null＝清空覆盖回落缺省〔不限〕；非正＝显式不限；须为整数）
 * @param durationLimitMinutes 生成上限·时长分钟（null＝清空覆盖回落缺省 180；非正＝显式不限；须为整数）
 * @param promptTokensLimit   生成上限·单场 prompt token（null＝清空覆盖回落缺省 5 亿；非正＝显式不限；须为整数）
 */
public record AiplatformAgentConfigUpdateWireRequest(
        String systemPrompt,
        String modelConfigKey,
        Boolean webSearchEnabled,
        Boolean fetchUrlEnabled,
        Boolean safetyCheckEnabled,
        BigDecimal roundsLimit,
        BigDecimal durationLimitMinutes,
        BigDecimal promptTokensLimit
) {
}
