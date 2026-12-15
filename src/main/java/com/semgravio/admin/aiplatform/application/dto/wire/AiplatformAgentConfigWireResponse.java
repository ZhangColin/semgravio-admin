package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * aiplatform 智能体配置读面的 wire 镜像——与 aiplatform {@code BackofficeAgentConfigResponse}
 * （#251 智能体运营配置；#714 内容安全审核开关＋#669 生成上限，issue #155）字段同构：生效值＋
 * 覆盖标记＋枚举默认预览＋增强工具开关＋内容安全审核开关＋生成上限三件（生效值＋覆盖标记＋
 * 默认预览）＋最近写者。GET 读面与 PUT 回执同形（provider 写入后重读同一视图）。
 *
 * <p>覆盖标记与开关 provider 恒在场（原生 boolean，wire 同型）；写者两肢与 updatedAt 可空
 * （null＝从未配置——无覆盖行＝全回落）。生成上限三件：轮数／时长 Integer（int32）、单场
 * prompt token 为 int64 JSON number——用 {@code BigInteger} 承接保持数字型别（cartisan-web
 * 全局 Long→ToStringSerializer 会把 Long 序列化成字符串，与 provider swagger 的 int64 不符）。</p>
 *
 * @param agentKey                          智能体稳定键（main=主智能体 / executor=run 执行体）
 * @param agentName                         展示名
 * @param systemPrompt                      生效 systemPrompt（库覆盖值或枚举默认——装配实取值）
 * @param modelConfigKey                    生效模型配置键（ADR-0031 语义键，如 flash/pro）
 * @param systemPromptOverridden            systemPrompt 是否库覆盖值
 * @param modelConfigKeyOverridden          模型配置是否库覆盖值
 * @param defaultSystemPrompt               枚举默认 systemPrompt（清空覆盖即落此值）
 * @param defaultModelConfigKey             枚举默认模型配置键（清空覆盖即落此值）
 * @param webSearchEnabled                  联网搜索开关生效态
 * @param fetchUrlEnabled                   网页抓取开关生效态
 * @param safetyCheckEnabled                内容安全审核开关生效态（#714，缺省 true 开）
 * @param roundsLimit                       生效轮数上限（0／非正＝不限）
 * @param durationLimitMinutes              生效时长上限·分钟（非正＝不限）
 * @param promptTokensLimit                 生效单场 prompt token 上限（非正＝不限）
 * @param roundsLimitOverridden             轮数上限是否库覆盖值
 * @param durationLimitMinutesOverridden    时长上限是否库覆盖值
 * @param promptTokensLimitOverridden       token 上限是否库覆盖值
 * @param defaultRoundsLimit                代码缺省轮数上限（清空覆盖即落此值；0＝不限）
 * @param defaultDurationLimitMinutes       代码缺省时长上限·分钟（清空覆盖即落此值）
 * @param defaultPromptTokensLimit          代码缺省单场 prompt token 上限（清空覆盖即落此值）
 * @param operatorId                        最近写者 id（null＝从未配置）
 * @param operatorName                      最近写者名
 * @param updatedAt                         最近写入时刻（null＝从未配置）
 */
public record AiplatformAgentConfigWireResponse(
        String agentKey,
        String agentName,
        String systemPrompt,
        String modelConfigKey,
        boolean systemPromptOverridden,
        boolean modelConfigKeyOverridden,
        String defaultSystemPrompt,
        String defaultModelConfigKey,
        boolean webSearchEnabled,
        boolean fetchUrlEnabled,
        boolean safetyCheckEnabled,
        Integer roundsLimit,
        Integer durationLimitMinutes,
        BigInteger promptTokensLimit,
        boolean roundsLimitOverridden,
        boolean durationLimitMinutesOverridden,
        boolean promptTokensLimitOverridden,
        Integer defaultRoundsLimit,
        Integer defaultDurationLimitMinutes,
        BigInteger defaultPromptTokensLimit,
        String operatorId,
        String operatorName,
        LocalDateTime updatedAt
) {
}
