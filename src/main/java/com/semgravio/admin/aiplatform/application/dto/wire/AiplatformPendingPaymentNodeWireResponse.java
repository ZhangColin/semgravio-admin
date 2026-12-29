package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform {@code GET /api/backoffice/payment-nodes/pending} 列表条目的 wire 镜像——与
 * aiplatform {@code BackofficePendingPaymentNodeResponse}（#749 平台最终契约，issue #168）
 * 字段同构：跨订单活跃付款计划中「线下转账待核验」（status=4）节点，submittedAt 升序＝等待
 * 最久在前。
 *
 * <p>行字段声明序与平台 swagger 逐字一致：{@code orderId}／{@code projectId}／
 * {@code projectName}（项目缺档 null）／{@code ownerAccountId}／{@code ownerDisplayName}
 * （访客单或账号缺档 null）／{@code ownerKind}（Integer code：1=账号 2=访客）／
 * {@code ownerKindName}／{@code contractNo}／{@code nodeId}／{@code nodeName}／
 * {@code amount}／{@code settledAmount}／{@code remainingAmount}（Long 分）／
 * {@code voucherCount}（int 凭证张数）／{@code submittedAt}（LocalDateTime）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformPendingPaymentNodeWireResponse(

        /** 所属订单标识（TSID 十进制字符串） */
        String orderId,

        /** 所属项目标识（经所属订单换算，TSID 十进制字符串） */
        String projectId,

        /** 项目名（软引用缺档为 null） */
        String projectName,

        /** 归属账号 id（稳定账号标识；访客单为 null） */
        String ownerAccountId,

        /** 归属用户显示名（访客单或账号缺档为 null） */
        String ownerDisplayName,

        /** 归属类型码（1=账号 2=访客） */
        Integer ownerKind,

        /** 归属类型名（账号／访客） */
        String ownerKindName,

        /** 合同号（计划行定格，附言码正源） */
        String contractNo,

        /** 付款节点标识（TSID 十进制字符串） */
        String nodeId,

        /** 付款节点名称 */
        String nodeName,

        /** 节点应付金额（分） */
        Long amount,

        /** 累计已核到账（分） */
        Long settledAmount,

        /** 还需支付（分）＝ amount − settledAmount */
        Long remainingAmount,

        /** 该节点凭证张数（追加保留全量） */
        int voucherCount,

        /** 最近一张凭证上传时间（等待最久在前＝本字段升序） */
        LocalDateTime submittedAt
) {
}
