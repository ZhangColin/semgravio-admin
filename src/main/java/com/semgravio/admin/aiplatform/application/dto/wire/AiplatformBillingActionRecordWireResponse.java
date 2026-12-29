package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * aiplatform 后台运营操作记录行的 wire 镜像——与 aiplatform {@code BackofficeBillingActionResponse}
 * （#751，GET /api/backoffice/billing/actions）字段同构：{@code bil_operator_actions} 单行投影
 * （动作种类码/名、账户/项目锚与名称、池锚、金额、变动前后余额、原始动作明细、操作者与时间）。
 *
 * <p>与写口回执 {@link AiplatformBillingActionWireResponse} 不同：那是动作回执六件（actionId/entryId/
 * poolId/balanceAfter 等行锚点）；本类是对账读面行（含账户、项目、detail、operator 等全量）。</p>
 *
 * @param id             动作留痕行 id（TSID 十进制字符串）
 * @param actionType     动作种类码（1=赠送 2=手动充值 3=余额调整 4=扣减源调整）
 * @param actionTypeName 动作种类中文名
 * @param accountId      账户锚 id（TSID 十进制字符串；可空）
 * @param accountName    账户锚显示名（可空）
 * @param projectId      项目锚 id（TSID 十进制字符串；可空）
 * @param projectName    项目锚项目名（可空）
 * @param poolId         池锚 id（TSID 十进制字符串；可空）
 * @param amount         金额（分；可空）
 * @param balanceBefore  变更前池余额快照（分；可空）
 * @param balanceAfter   变更后池余额快照（分；可空）
 * @param detail         动作明细（原样返回）
 * @param operatorId     后台操作者标识
 * @param operatorName   后台操作者名
 * @param createdAt      动作时间
 */
public record AiplatformBillingActionRecordWireResponse(
        String id,
        Integer actionType,
        String actionTypeName,
        String accountId,
        String accountName,
        String projectId,
        String projectName,
        String poolId,
        Long amount,
        Long balanceBefore,
        Long balanceAfter,
        Map<String, Object> detail,
        String operatorId,
        String operatorName,
        LocalDateTime createdAt
) {
}
