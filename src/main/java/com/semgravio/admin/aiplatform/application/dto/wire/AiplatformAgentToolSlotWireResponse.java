package com.semgravio.admin.aiplatform.application.dto.wire;

import java.util.List;

/**
 * aiplatform 工具面清单槽位分组的 wire 镜像——与 aiplatform {@code BackofficeAgentToolSlotResponse}
 * （#252 工具面；#721 生成内核行，issue #156）字段同构：职能槽位稳定键＋展示名＋该槽位工具行集。
 *
 * <p>槽位与技能槽位同键，取值集两座（main=主智能体／executor=生成内核（run 执行体））——
 * #721 起两槽均有实行集：main 列骨架＋增强，executor 列同名增强两件（开关各自独立、缺省开）。
 * admin 不解析槽位键（清单由 provider 组装直出，无路径参数），原样保序透传。</p>
 *
 * @param slot     职能槽位稳定键（与技能槽位同键）：main／executor
 * @param slotName 槽位展示名
 * @param tools    该槽位工具面（呈现序＝平台资产在前、harness 内建在后）
 */
public record AiplatformAgentToolSlotWireResponse(
        String slot,
        String slotName,
        List<AiplatformAgentToolWireResponse> tools
) {
}
