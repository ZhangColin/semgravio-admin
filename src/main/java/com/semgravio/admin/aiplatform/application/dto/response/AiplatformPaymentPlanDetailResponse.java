package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台后台付款计划详情——北向出口，逐字镜像 aiplatform
 * {@code BackofficePaymentPlanDetailResponse}（#337 核验承接全量面；#749 顶层补项目与归属人
 * 六字段，issue #168），无增删字段、无换型：顶层所属项目与归属人六字段（经所属订单换算；
 * 项目名缺档 null，访客单归属账号与显示名为 null、ownerKind=2 访客）＋活跃计划全量（节点
 * 五态/凭证清单/核验留痕时间线）＋历史计划行摘要（旧计划随旧合同留痕——撤回重建/范围重冻
 * 后旧行定格可见）。
 *
 * @since 0.1.0
 */
public record AiplatformPaymentPlanDetailResponse(

        /** 所属项目标识（顶层，经所属订单换算，TSID 十进制字符串） */
        @Schema(description = "所属项目 id（顶层，经所属订单换算，TSID 十进制字符串）",
                example = "100")
        String projectId,

        /** 项目名（顶层，软引用缺档为 null） */
        @Schema(description = "项目名（顶层，软引用缺档为 null）", example = "宠物店官网")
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

        /** 活跃计划（订单名下最新行——用户面同构响应） */
        AiplatformPaymentPlanResponse plan,

        /** 核验留痕时间线（新 → 旧，跨节点全量——到账核验/打回各一行 append-only） */
        List<AiplatformPaymentVerificationResponse> trails,

        /** 历史计划行摘要（新 → 旧，不含活跃行——节点细节不在本面） */
        List<HistoryPlanResponse> history
) {

    /** 历史计划行摘要（留痕面——行身份与冻结集指向足矣，节点细节归活跃计划）。 */
    public record HistoryPlanResponse(

            /** 计划标识（TSID 十进制字符串） */
            String id,

            /** 创建时点的合同（TSID 十进制字符串） */
            String contractId,

            /** 合同号定格 */
            String contractNo,

            /** 节点数（旧计划节点定格保留） */
            int nodeCount,

            /** 计划总额（分） */
            Long totalAmount,

            /** 累计已核到账（分） */
            Long totalSettled,

            /** 创建时间（＝合同冻结同刻） */
            LocalDateTime createdAt
    ) {
    }
}
