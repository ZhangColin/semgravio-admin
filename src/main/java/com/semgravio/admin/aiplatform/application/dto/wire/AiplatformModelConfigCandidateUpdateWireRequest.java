package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 候选改命令体的 wire 镜像——与 aiplatform {@code ModelConfigCandidateUpdateCommand}
 * （#559）字段同构：{@code {providerKey, modelName, enabled, priority}}（字段序同 swagger——
 * priority 在 enabled 之后，与创建命令体序不同，逐字镜像不归一）。<strong>四肢皆缺省＝保持
 * 现值/原地</strong>：providerKey/modelName 各自缺省＝保持现值（换指向即换候选身份——撞既有
 * 身份 409 PRJ_091、通道不存在 400 PRJ_071）；enabled 缺省＝保持、显式 true/false 才翻转；
 * priority 缺省＝原地（与创建的「缺省＝队尾」不同属——改是寻址动词缺省不动位），显式值＝移动
 * 目标队列序（区间候选顺移补位，越界 400 PRJ_090）。
 *
 * <p><strong>缺省肢语义在 wire 请求体上保真</strong>：四肢皆可空（Integer/Boolean 装箱）——null
 * 出站在场＝保持现值，不臆造默认值；值面无动＝幂等回执不落痕。判定全在 provider 侧，BFF
 * 零推导。</p>
 *
 * @param providerKey 换指向通道键（缺省＝保持现值）
 * @param modelName   换指向实际模型名（缺省＝保持现值）
 * @param enabled     行级启停（缺省＝保持现值；显式 true/false 才翻转）
 * @param priority    移动目标队列序（缺省＝原地不动）
 */
public record AiplatformModelConfigCandidateUpdateWireRequest(
        String providerKey,
        String modelName,
        Boolean enabled,
        Integer priority
) {
}
