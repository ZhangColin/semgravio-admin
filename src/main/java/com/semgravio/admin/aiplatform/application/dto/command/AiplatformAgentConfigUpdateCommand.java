package com.semgravio.admin.aiplatform.application.dto.command;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台智能体配置全量写北向命令——运营人员提交的「该智能体覆盖态终态」意图，逐字镜像
 * aiplatform {@code AgentConfigUpdateCommand}（#251 智能体运营配置；#714 内容安全审核开关＋
 * #669 生成上限，issue #155）。PUT 全量语义：请求体即覆盖态终态——值面全量替换。
 *
 * <p><strong>缺省值会改写状态，调用方需先读后写、全量携带当前值</strong>：PUT 为全量写，
 * 未传/传 null 的开关回落 true（会把已关闭的审核或工具重新打开）、未传的生成上限回落代码
 * 缺省（会清掉运营已设的覆盖）；admin 的 wire 与北向命令原样携带这些字段，BFF 不做服务端
 * 回填。<strong>刻意不带 bean 校验注解</strong>（照 {@code AiplatformSkillUpdateCommand}
 * 先例）：字段合法性由 provider 写用例裁决（覆盖两件 null/缺省/纯空白＝清空覆盖回落枚举默认；
 * 配置键即时校验——非空时必须在模型配置面 {@code /model-configs} 有行且启用，缺行 400
 * PRJ_074、停用 400 PRJ_075——错值当场拦截归 provider，错误信封原样透传，BFF 不加戏不重复
 * 校验）。开关<strong>Boolean 装箱</strong>（与 provider 命令同型）：缺省＝null 出站在场——
 * 若用原生 boolean，北向缺省会被绑定层落成 false（关），对缺省开的字段语义反了。生成上限
 * 三件<strong>BigDecimal</strong>（与 provider 命令同型，语义为可空整数）：null／缺省＝
 * 清空覆盖回落代码缺省，非正值＝显式不限；小数由平台整性校验拒 400 PRJ_093（数字业务码
 * 4093）原样透传——用 Integer 会把小数拦在 admin 绑定层，失掉 PRJ_093 原文。操作者身份
 * 不在命令体——经框架 {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传落痕
 * （配置变更必留痕，缺头由 provider 域面守卫 PRJ_034 拦，admin 不拦）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformAgentConfigUpdateCommand(

        @Schema(description = "覆盖 systemPrompt 全文（PUT 全量语义：null/缺省/纯空白＝"
                + "清空覆盖，装配回落枚举默认——GET 回执的 defaultSystemPrompt 即回落落点。"
                + "缺省值会改写状态，调用方需先读后写、全量携带当前值）")
        String systemPrompt,

        @Schema(description = "覆盖模型配置键（如 pro；null/缺省/纯空白＝清空覆盖回落枚举默认。"
                + "即时校验：非空须在模型配置面有行且启用——缺行 400 PRJ_074＝数字业务码 4074、"
                + "停用 400 PRJ_075＝4075，错值当场拦截）", example = "pro")
        String modelConfigKey,

        @Schema(description = "增强工具开关：联网搜索（缺省 true＝开；关即退出槽位装配面、"
                + "开即回归——工具面窄幅写口见 PUT /agent-tools/{toolName}）。"
                + "缺省值会改写状态，调用方需先读后写、全量携带当前值")
        Boolean webSearchEnabled,

        @Schema(description = "增强工具开关：网页抓取（缺省 true＝开；生效语义同 webSearchEnabled）。"
                + "缺省值会改写状态，调用方需先读后写、全量携带当前值")
        Boolean fetchUrlEnabled,

        @Schema(description = "内容安全审核开关（#714）：缺省 true＝开；只作用于需求梳理对话与"
                + "生成后的对话区（共用主智能体行配置），生成内核与边缘调用点不带审核；"
                + "改完下一轮对话生效，不发版不重启。缺省值会改写状态，调用方需先读后写、"
                + "全量携带当前值")
        Boolean safetyCheckEnabled,

        @Schema(description = "生成上限·轮数（#669）：null/缺省＝清空覆盖回落代码缺省〔不限〕；"
                + "非正值＝显式不限；正值＝该轮数到顶（到顶＝关工具、让模型如实汇报，之后按"
                + "异常结束处理）。改了即生效不发版、只影响之后新起的场次。须为整数（小数 400 "
                + "PRJ_093 拒）。缺省值会改写状态，调用方需先读后写、全量携带当前值",
                example = "300")
        BigDecimal roundsLimit,

        @Schema(description = "生成上限·时长（分钟）：null/缺省＝清空覆盖回落缺省 180；非正"
                + "值＝显式不限；正值＝该时长到顶。须为整数（小数 400 PRJ_093 拒）。缺省值会"
                + "改写状态，调用方需先读后写、全量携带当前值", example = "180")
        BigDecimal durationLimitMinutes,

        @Schema(description = "生成上限·单场 prompt token：null/缺省＝清空覆盖回落缺省 "
                + "500000000（5 亿）；非正值＝显式不限；正值＝累计到顶。须为整数（小数 400 "
                + "PRJ_093 拒）。缺省值会改写状态，调用方需先读后写、全量携带当前值",
                example = "500000000")
        BigDecimal promptTokensLimit
) {
}
