package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigInteger;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台智能体配置读面——北向出口，逐字镜像 aiplatform {@code BackofficeAgentConfigResponse}
 * （#251 智能体运营配置；#714 内容安全审核开关＋#669 生成上限，issue #155）：生效值＋覆盖
 * 标记＋枚举默认预览＋增强工具开关存储态＋内容安全审核开关存储态＋生成上限三件（生效值＋
 * 覆盖标记＋默认预览）＋最近写者。GET 读面与 PUT 回执同形（provider 写入后重读同一视图）。
 *
 * <p>生效值＝库覆盖值或枚举默认（装配实取值——对照覆盖标记知来源）；默认预览即清空覆盖的
 * 落点（恢复默认前可先看）。无覆盖行＝全回落：覆盖标记 false、写者两肢与 updatedAt null
 * 如实出 JSON null。modelConfigKey 语义＝<strong>模型配置语义键</strong>（ADR-0031，如
 * flash/pro——写口即时校验须在模型配置面 {@code /model-configs} 有行且启用，缺行 400
 * PRJ_074、停用 400 PRJ_075）。寻址稳定键两把：main=主智能体 / executor=run 执行体——
 * 边缘调用点（naming 等）走 /edge/{edgeKey} 配置端点，两座端点对边缘键 404 PRJ_033
 * （admin 字符串透传不预校验）。</p>
 *
 * <p>生成上限口径（#669）：{@code roundsLimit} 0／非正＝不限（代码缺省 0＝不限）；
 * {@code durationLimitMinutes} 缺省 180；{@code promptTokensLimit} 缺省 500000000（5 亿），
 * 均只影响之后新起的场次、改完即生效。int64 件用 {@code BigInteger} 承接保持 JSON number
 * （避免全局 Long→ToStringSerializer）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformAgentConfigResponse(

        @Schema(description = "智能体稳定键（main=主智能体 / executor=run 执行体；边缘调用点走 "
                + "/edge/{edgeKey}——两座端点对边缘键同 404 PRJ_033＝数字业务码 4033）", example = "main")
        String agentKey,

        @Schema(description = "展示名", example = "主智能体")
        String agentName,

        @Schema(description = "生效 systemPrompt（库覆盖值或枚举默认——装配实取值，"
                + "对照 systemPromptOverridden 知来源）")
        String systemPrompt,

        @Schema(description = "生效模型配置键（ADR-0031 语义键，如 flash/pro——对照 "
                + "modelConfigKeyOverridden 知来源）", example = "flash")
        String modelConfigKey,

        @Schema(description = "systemPrompt 是否库覆盖值（true＝覆盖；false＝枚举默认）")
        boolean systemPromptOverridden,

        @Schema(description = "模型配置是否库覆盖值（true＝覆盖；false＝枚举默认）")
        boolean modelConfigKeyOverridden,

        @Schema(description = "枚举默认 systemPrompt（预览：清空覆盖即落此值——身份与配置分治的缺省正本）")
        String defaultSystemPrompt,

        @Schema(description = "枚举默认模型配置（清空覆盖即落此值）", example = "flash")
        String defaultModelConfigKey,

        @Schema(description = "联网搜索开关生效态（关即退出槽位装配面；无覆盖行语境＝true 开）")
        boolean webSearchEnabled,

        @Schema(description = "网页抓取开关生效态（生效语义同 webSearchEnabled；无覆盖行语境＝true 开）")
        boolean fetchUrlEnabled,

        @Schema(description = "内容安全审核开关生效态（#714：缺省 true 开；消费面＝需求梳理对话与"
                + "生成后的对话区，共用主智能体行；生成内核与边缘调用点不带审核）")
        boolean safetyCheckEnabled,

        @Schema(description = "生效轮数上限（#669：库覆盖值或代码缺省——装配实取值；"
                + "0／非正＝不限；消费面＝生成内核装配，改了即生效、进行中场次不受影响）", example = "0")
        Integer roundsLimit,

        @Schema(description = "生效时长上限·分钟（库覆盖值或代码缺省；非正＝不限）", example = "180")
        Integer durationLimitMinutes,

        @Schema(type = "integer", format = "int64",
                description = "生效单场 prompt token 上限（库覆盖值或代码缺省；非正＝不限）",
                example = "500000000")
        BigInteger promptTokensLimit,

        @Schema(description = "轮数上限是否库覆盖值（true＝覆盖；false＝代码缺省）")
        boolean roundsLimitOverridden,

        @Schema(description = "时长上限是否库覆盖值（true＝覆盖；false＝代码缺省）")
        boolean durationLimitMinutesOverridden,

        @Schema(description = "token 上限是否库覆盖值（true＝覆盖；false＝代码缺省）")
        boolean promptTokensLimitOverridden,

        @Schema(description = "代码缺省轮数上限（清空覆盖即落此值；0＝不限）", example = "0")
        Integer defaultRoundsLimit,

        @Schema(description = "代码缺省时长上限·分钟（清空覆盖即落此值）", example = "180")
        Integer defaultDurationLimitMinutes,

        @Schema(type = "integer", format = "int64",
                description = "代码缺省单场 prompt token 上限（清空覆盖即落此值）",
                example = "500000000")
        BigInteger defaultPromptTokensLimit,

        @Schema(description = "最近写者 id（admin 侧 TSID；null＝从未配置）", example = "700200")
        String operatorId,

        @Schema(description = "最近写者名（直读展示）", example = "运营·技能管理员")
        String operatorName,

        @Schema(description = "最近写入时刻（null＝从未配置）")
        LocalDateTime updatedAt
) {
}
