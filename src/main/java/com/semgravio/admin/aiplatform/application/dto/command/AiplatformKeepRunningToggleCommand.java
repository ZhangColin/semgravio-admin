package com.semgravio.admin.aiplatform.application.dto.command;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台「保持运行」开关北向命令——运营人员提交的开关目标态与备注，逐字镜像 aiplatform
 * {@code KeepRunningToggleCommand}（#740，issue #159 镜像 aiplatform #739–#743）。
 *
 * <p>目标态必须显式（无缺省翻转语义——幂等写面）；备注可选、至多 200 字（空白归一 null）。
 * <strong>刻意不带 bean 校验注解</strong>（照 {@code AiplatformAgentToolToggleCommand} 先例）：
 * {@code enabled} 缺省（400 PRJ_112）、备注超长（400 PRJ_110）、操作者缺失（400 PRJ_109）、
 * 未生成过系统的项目打开（409 PRJ_111）均由 provider 写用例裁决，错误信封原样透传——
 * BFF 不加戏不重复校验。{@code enabled} 为 <strong>Boolean 装箱</strong>（与 provider 命令
 * 同型）：缺省＝null 透传＝provider 判目标态必填违例（400 PRJ_112＝数字业务码 4112）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformKeepRunningToggleCommand(

        /** 开关目标态（必填、无缺省翻转语义：true=打开 / false=关闭） */
        @Schema(description = "开关目标态（必填、无缺省翻转语义）：true=打开「保持运行」——"
                + "平台不再对该项目自动休眠、自动封存；false=关闭——恢复正常回收。"
                + "缺省 null 透传＝provider 判 400 PRJ_112", example = "true")
        Boolean enabled,

        /** 本次操作备注（可选、至多 200 字；空白归一 null，超长 400 PRJ_110） */
        @Schema(description = "本次操作备注（可选、至多 200 字；空白归一 null，超长 400 PRJ_110）",
                example = "给客户A演示")
        String note
) {
}
