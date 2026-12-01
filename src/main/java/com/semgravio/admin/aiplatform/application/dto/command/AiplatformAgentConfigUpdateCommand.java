package com.semgravio.admin.aiplatform.application.dto.command;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台智能体配置全量写北向命令——运营人员提交的「该智能体覆盖态终态」意图，逐字镜像
 * aiplatform {@code AgentConfigUpdateCommand}（#251 智能体运营配置）。PUT 全量语义：请求体
 * 即覆盖态终态——值面全量替换。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>（照 {@code AiplatformSkillUpdateCommand} 先例）：
 * 字段合法性由 provider 写用例裁决（覆盖两件 null/缺省/纯空白＝清空覆盖回落枚举默认；配置键
 * 即时校验——非空时必须在模型配置面 {@code /model-configs} 有行且启用，缺行 400 PRJ_074、
 * 停用 400 PRJ_075——错值当场拦截归 provider，错误信封原样透传，BFF 不加戏不重复校验）。
 * 开关<strong>Boolean 装箱</strong>（与 provider 命令同型）：缺省＝null 出站在场——若用原生
 * boolean，北向缺省会被绑定层落成 false（关），对缺省开的字段语义反了。操作者身份不在命令体
 * ——经框架 {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传落痕（配置变更必
 * 留痕，缺头由 provider 域面守卫 PRJ_034 拦，admin 不拦）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformAgentConfigUpdateCommand(

        @Schema(description = "覆盖 systemPrompt 全文（PUT 全量语义：null/缺省/纯空白＝"
                + "清空覆盖，装配回落枚举默认——GET 回执的 defaultSystemPrompt 即回落落点）")
        String systemPrompt,

        @Schema(description = "覆盖模型配置键（如 pro；null/缺省/纯空白＝清空覆盖回落枚举默认。"
                + "即时校验：非空须在模型配置面有行且启用——缺行 400 PRJ_074＝数字业务码 4074、"
                + "停用 400 PRJ_075＝4075，错值当场拦截）", example = "pro")
        String modelConfigKey,

        @Schema(description = "增强工具开关：联网搜索（缺省 true＝开；关即退出槽位装配面、"
                + "开即回归——工具面窄幅写口见 PUT /agent-tools/{toolName}）")
        Boolean webSearchEnabled,

        @Schema(description = "增强工具开关：网页抓取（缺省 true＝开；生效语义同 webSearchEnabled）")
        Boolean fetchUrlEnabled
) {
}
