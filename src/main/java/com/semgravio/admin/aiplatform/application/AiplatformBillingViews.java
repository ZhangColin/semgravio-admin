package com.semgravio.admin.aiplatform.application;

import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingActionRecordResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingEntryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingParamResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingPoolResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectBillingResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingActionRecordWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingEntryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingParamWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingPoolWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectBillingWireResponse;

/**
 * 余额与流水域 wire → 北向响应的逐字段映射（父 spec #160 第 6 节「余额与流水」，issue #163）——
 * 流水/操作记录两读面在平台用户路径（{@link AiplatformUserAppService}，issue #162）与
 * 余额与流水路径（{@link AiplatformBillingAppService}）共用同一行形，映射收在这里避免两处漂移。
 * BFF 零推导：字段直通、可空肢照原样 null、金额单位分、枚举中文名随行。
 *
 * @since 0.1.0
 */
final class AiplatformBillingViews {

    private AiplatformBillingViews() {
    }

    static AiplatformBillingEntryResponse toBillingEntry(AiplatformBillingEntryWireResponse wire) {
        return new AiplatformBillingEntryResponse(
                wire.entryId(), wire.poolId(), wire.kind(), wire.kindName(),
                wire.source(), wire.sourceName(), wire.amount(), wire.balanceAfter(),
                wire.currency(), wire.accountId(), wire.accountName(),
                wire.projectId(), wire.projectName(), wire.note(),
                wire.operatorId(), wire.operatorName(), wire.createdAt());
    }

    static AiplatformBillingActionRecordResponse toBillingActionRecord(
            AiplatformBillingActionRecordWireResponse wire) {
        return new AiplatformBillingActionRecordResponse(
                wire.id(), wire.actionType(), wire.actionTypeName(),
                wire.accountId(), wire.accountName(), wire.projectId(), wire.projectName(),
                wire.poolId(), wire.amount(), wire.balanceBefore(), wire.balanceAfter(),
                wire.detail(), wire.operatorId(), wire.operatorName(), wire.createdAt());
    }

    static AiplatformBillingPoolResponse toPool(AiplatformBillingPoolWireResponse wire) {
        return new AiplatformBillingPoolResponse(
                wire.poolId(), wire.kind(), wire.kindName(),
                wire.accountId(), wire.accountName(), wire.projectId(), wire.projectName(),
                wire.balance(), wire.currency());
    }

    static AiplatformBillingParamResponse toParam(AiplatformBillingParamWireResponse wire) {
        return new AiplatformBillingParamResponse(
                wire.paramKey(), wire.paramValue(), wire.operatorId(), wire.operatorName(),
                wire.updatedAt());
    }

    static AiplatformProjectBillingResponse toProjectBilling(AiplatformProjectBillingWireResponse wire) {
        AiplatformProjectBillingWireResponse.Pool pool = wire.pool();
        return new AiplatformProjectBillingResponse(
                wire.projectId(),
                pool == null ? null
                        : new AiplatformProjectBillingResponse.Pool(
                                pool.poolId(), pool.balance(), pool.currency()),
                wire.deductionSource(), wire.deductionSourceName(),
                wire.sourceAccountId(), wire.sourceAccountName(),
                wire.sourceSelectedAt(), wire.flippedAt(), wire.paid());
    }
}
