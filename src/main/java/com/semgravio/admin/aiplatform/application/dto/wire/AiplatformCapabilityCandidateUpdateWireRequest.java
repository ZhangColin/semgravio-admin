package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 能力候选改命令体的 wire 镜像——与 aiplatform
 * {@code CapabilityCandidateUpdateCommand}（#708）字段同构：{@code {providerKey, enabled, priority}}
 * （字段序同 swagger——priority 在 enabled 之后，与创建命令体序不同，逐字镜像不归一）。
 * <strong>三肢皆缺省＝保持现值/原地</strong>：providerKey 缺省＝保持现值（换指向撞既有账号
 * 409 PRJ_099、账号不存在 400 PRJ_071）；enabled 缺省＝保持、显式 true/false 才翻转；
 * priority 缺省＝原地，显式值＝移动目标队列序（区间候选顺移补位，越界 400 PRJ_098）。
 *
 * <p>缺省肢语义在 wire 请求体上保真：三肢皆可空（Integer/Boolean 装箱）——null 出站在场＝
 * 保持现值，不臆造默认值。判定全在 provider 侧，BFF 零推导。</p>
 *
 * @param providerKey 换指向供应商账号行键（缺省＝保持现值）
 * @param enabled     行级启停（缺省＝保持现值；显式 true/false 才翻转）
 * @param priority    移动目标队列序（缺省＝原地不动）
 */
public record AiplatformCapabilityCandidateUpdateWireRequest(
        String providerKey,
        Boolean enabled,
        Integer priority
) {
}
