package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台智能体配置读面——北向出口，逐字镜像 aiplatform {@code BackofficeAgentConfigResponse}
 * （#251 智能体运营配置）：生效值＋覆盖标记＋枚举默认预览＋增强工具开关存储态＋最近写者。
 * GET 读面与 PUT 回执同形（provider 写入后重读同一视图）。
 *
 * <p>生效值＝库覆盖值或枚举默认（装配实取值——对照覆盖标记知来源）；默认预览即清空覆盖的
 * 落点（恢复默认前可先看）。无覆盖行＝全回落：覆盖标记 false、写者两肢与 updatedAt null
 * 如实出 JSON null。modelConfigKey 语义＝<strong>模型配置语义键</strong>（ADR-0031，如
 * flash/pro——写口即时校验须在模型配置面 {@code /model-configs} 有行且启用，缺行 400
 * PRJ_074、停用 400 PRJ_075）。寻址稳定键两把：main=主智能体 / executor=run 执行体——
 * 边缘调用点（naming 等）走 /edge/{edgeKey} 配置端点，两座端点对边缘键 404 PRJ_033
 * （admin 字符串透传不预校验）。</p>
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

        @Schema(description = "最近写者 id（admin 侧 TSID；null＝从未配置）", example = "700200")
        String operatorId,

        @Schema(description = "最近写者名（直读展示）", example = "运营·技能管理员")
        String operatorName,

        @Schema(description = "最近写入时刻（null＝从未配置）")
        LocalDateTime updatedAt
) {
}
