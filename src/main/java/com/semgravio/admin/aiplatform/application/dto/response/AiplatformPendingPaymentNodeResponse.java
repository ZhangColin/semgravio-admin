package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台待核验付款节点清单行——北向出口，逐字镜像 aiplatform
 * {@code BackofficePendingPaymentNodeResponse}（GET /api/backoffice/payment-nodes/pending，
 * #749 平台最终契约，issue #168）：跨订单活跃付款计划中「线下转账待核验」（status=4）节点，
 * 按最近一张凭证上传时间（submittedAt）升序＝等待最久在前；旧计划留痕行的节点不进入本清单。
 *
 * <p>项目名/归属人字段口径同后台订单清单（#746/#748）：{@code projectName} 软引用缺档为
 * null，访客单 {@code ownerAccountId}/{@code ownerDisplayName} 为 null、{@code ownerKind=2}
 * 访客；{@code ownerKind} 为 Integer code + {@code ownerKindName} 中文名随行。金额类
 * （amount/settledAmount/remainingAmount）为 Long（分），{@code voucherCount} 为凭证张数。</p>
 *
 * @since 0.1.0
 */
public record AiplatformPendingPaymentNodeResponse(

        /** 所属订单标识（TSID 十进制字符串） */
        @Schema(description = "所属订单 id（TSID 十进制字符串）", example = "5001")
        String orderId,

        /** 所属项目标识（经所属订单换算，TSID 十进制字符串） */
        @Schema(description = "所属项目 id（经所属订单换算，TSID 十进制字符串）", example = "100")
        String projectId,

        /** 项目名（软引用缺档为 null） */
        @Schema(description = "项目名（软引用缺档为 null）", example = "宠物店官网")
        String projectName,

        /** 归属账号 id（稳定账号标识；访客单为 null） */
        @Schema(description = "归属账号 id（稳定账号标识，后台账号读面寻址键；访客单为 null）",
                example = "1001")
        String ownerAccountId,

        /** 归属用户显示名（访客单或账号缺档为 null） */
        @Schema(description = "归属用户显示名（访客单或账号缺档为 null）", example = "文野")
        String ownerDisplayName,

        /** 归属类型码（1=账号 2=访客） */
        @Schema(description = "归属类型码（1=账号 2=访客）", example = "1")
        Integer ownerKind,

        /** 归属类型名（账号／访客） */
        @Schema(description = "归属类型名（账号／访客）", example = "账号")
        String ownerKindName,

        /** 合同号（计划行定格，附言码正源） */
        @Schema(description = "合同号（计划行定格，附言码正源）", example = "SG-3ukqz0c0")
        String contractNo,

        /** 付款节点标识（TSID 十进制字符串） */
        @Schema(description = "付款节点 id（TSID 十进制字符串）", example = "911")
        String nodeId,

        /** 付款节点名称 */
        @Schema(description = "付款节点名称", example = "首期开工款")
        String nodeName,

        /** 节点应付金额（分） */
        @Schema(description = "节点应付金额（分）", example = "1920000")
        Long amount,

        /** 累计已核到账（分） */
        @Schema(description = "累计已核到账（分）", example = "0")
        Long settledAmount,

        /** 还需支付（分）＝ amount − settledAmount */
        @Schema(description = "还需支付（分）＝ amount − settledAmount", example = "1920000")
        Long remainingAmount,

        /** 该节点凭证张数（追加保留全量） */
        @Schema(description = "该节点凭证张数（追加保留全量）", example = "1")
        int voucherCount,

        /** 最近一张凭证上传时间（等待最久在前＝本字段升序） */
        @Schema(description = "最近一张凭证上传时间（等待最久在前＝本字段升序）",
                example = "2026-10-17T10:00:00")
        LocalDateTime submittedAt
) {
}
