package com.semgravio.admin.aiplatform.application.dto.response;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台工具面清单槽位分组——北向出口，逐字镜像 aiplatform
 * {@code BackofficeAgentToolSlotResponse}（#252 工具面）：职能槽位稳定键＋展示名＋该槽位
 * 工具行集。
 *
 * <p>槽位与技能槽位同键，取值集两座（main=主智能体／executor=run 执行体）——当前实行集只有
 * main 一行（生成执行体不挂工具，不进清单）。清单由 provider 组装，admin 无路径参数无过滤
 * 原样保序透传。List 直出（有界，不造分页）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformAgentToolSlotResponse(

        @Schema(description = "职能槽位稳定键（与技能槽位同键）：main=主智能体 / "
                + "executor=run 执行体", example = "main")
        String slot,

        @Schema(description = "槽位展示名", example = "主智能体")
        String slotName,

        @Schema(description = "该槽位工具面（呈现序＝平台资产在前、harness 内建在后）")
        List<AiplatformAgentToolResponse> tools
) {
}
