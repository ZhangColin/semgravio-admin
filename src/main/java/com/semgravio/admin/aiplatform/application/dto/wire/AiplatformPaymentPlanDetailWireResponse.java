package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;
import java.util.List;

/**
 * aiplatform 后台付款计划详情 wire 响应——与 aiplatform
 * {@code BackofficePaymentPlanDetailResponse}（#337 核验承接全量面；#749 顶层补项目与归属人
 * 六字段，issue #168）字段同构：顶层 projectId／projectName／ownerAccountId／
 * ownerDisplayName／ownerKind／ownerKindName（经所属订单换算；项目名缺档 null，访客单归属
 * 账号与显示名为 null、ownerKind=2 访客）＋活跃计划全量（节点＋凭证＋留痕时间线）＋历史
 * 计划行摘要（旧计划随旧合同留痕——撤回重建/范围重冻后旧行定格可见）。
 *
 * @param projectId        所属项目标识（顶层，经所属订单换算，TSID 十进制字符串）
 * @param projectName      项目名（顶层，软引用缺档为 null）
 * @param ownerAccountId   归属账号 id（稳定账号标识；访客单为 null）
 * @param ownerDisplayName 归属用户显示名（访客单或账号缺档为 null）
 * @param ownerKind        归属类型码（1=账号 2=访客）
 * @param ownerKindName    归属类型名（账号／访客）
 * @param plan             活跃计划（用户面同构响应）
 * @param trails           核验留痕时间线（新 → 旧，跨节点全量）
 * @param history          历史计划行摘要（新 → 旧，不含活跃行）
 */
public record AiplatformPaymentPlanDetailWireResponse(
        String projectId,
        String projectName,
        String ownerAccountId,
        String ownerDisplayName,
        Integer ownerKind,
        String ownerKindName,
        AiplatformPaymentPlanWireResponse plan,
        List<AiplatformPaymentVerificationWireResponse> trails,
        List<HistoryPlanWireResponse> history
) {

    /** 历史计划行摘要（留痕面——节点细节不在本面，行身份与冻结集指向足矣）。 */
    public record HistoryPlanWireResponse(
            String id,
            String contractId,
            String contractNo,
            int nodeCount,
            Long totalAmount,
            Long totalSettled,
            LocalDateTime createdAt
    ) {
    }
}
