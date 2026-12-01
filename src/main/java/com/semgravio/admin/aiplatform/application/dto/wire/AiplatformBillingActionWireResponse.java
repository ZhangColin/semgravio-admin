package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 账户运营动作回执的 wire 镜像——与 aiplatform {@code BackofficeActionView}（#535）
 * 字段同构：赠送/手动充值录入/余额调整/扣减源调整四写口回执共形（动作留痕行／流水行／池
 * 三个行标识一次带回，供对账）。四个行标识/余额为装箱 Long——provider 出 JSON string（cartisan-web 全局
 * Long→ToStringSerializer），扣减源调整口后三件 null（不动账）。
 *
 * @param actionId      动作留痕行 id（bil_operator_actions）
 * @param actionType    动作种类码（1=赠送 2=手动充值 3=余额调整 4=扣减源调整）
 * @param actionTypeName 动作种类名（直读展示）
 * @param entryId       流水行 id（bil_entries；扣减源调整不动账为 null）
 * @param poolId        池 id（bil_pools；扣减源调整不动池为 null）
 * @param balanceAfter  动作后池余额（分；扣减源调整不动账为 null）
 */
public record AiplatformBillingActionWireResponse(
        Long actionId,
        Integer actionType,
        String actionTypeName,
        Long entryId,
        Long poolId,
        Long balanceAfter
) {
}
