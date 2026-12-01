package com.semgravio.admin.aiplatform.application.dto.command;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台边缘调用点配置写北向命令——运营人员提交的「该边缘点覆盖态终态」意图，逐字镜像
 * aiplatform {@code EdgeModelUpdateCommand}（#366 边缘调用点同表收编）。PUT 全量语义、值面仅
 * 模型配置键一件（边缘点无 systemPrompt/工具开关语义，窄形拒绝误带）：null/缺省/纯空白＝清空
 * 覆盖，装配回落代码缺省配置键 flash。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>（照 {@code AiplatformAgentConfigUpdateCommand}
 * 先例）：配置键即时校验与两座同口径（#367：非空须在模型配置面 {@code /model-configs} 有行
 * 且启用——缺行 400 PRJ_074、停用 400 PRJ_075，错值写不进去不再靠留痕回滚兜底；null＝清空
 * 回落缺省不校验），错误信封原样透传——BFF 不加戏不预校验。操作者身份不在命令体——经框架
 * {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传落痕（配置变更必留痕，缺头由
 * provider 域面守卫 PRJ_034 拦，admin 不拦）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformEdgeModelUpdateCommand(

        @Schema(description = "覆盖模型配置键（如 pro；null/缺省/纯空白＝清空覆盖，装配回落代码"
                + "缺省 flash。即时校验：非空须在模型配置面有行且启用——缺行 400 PRJ_074＝数字"
                + "业务码 4074、停用 400 PRJ_075＝4075）", example = "pro")
        String modelConfigKey
) {
}
