package com.semgravio.admin.aiplatform.application.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台账户运营动作回执——北向出口，逐字镜像 aiplatform {@code BackofficeActionView}（#535；
 * 父 spec #137 阶段 7，issue #144）：赠送、手动充值录入、余额调整、扣减源调整四写口回执同形
 * （计费运营参数调整口回 {@code data null}，无回执体）。<strong>动作留痕行／流水行／池三个行
 * 标识一次带回</strong>（供对账）——扣减源调整不动账，后三件（entryId/poolId/balanceAfter）
 * 如实 null。
 *
 * <p>四个行标识/余额为装箱 Long——金额类动作恒在场、扣减源调整口落 null（故不可用原生类型）；北向
 * 出 JSON string（cartisan-web 全局 Long→ToStringSerializer）。actionType 为 Integer code＋
 * actionTypeName 中文名随行（前端直读 *Name，不在端侧做枚举→中文映射）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformBillingActionResponse(

        /** 动作留痕行 id（bil_operator_actions） */
        @Schema(description = "动作留痕行 id（append-only 留痕，变更前后快照与账目变动同事务成对落）",
                example = "3869300001111111")
        Long actionId,

        /** 动作种类码（1=赠送 2=手动充值 3=余额调整 4=扣减源调整） */
        @Schema(description = "动作种类码（1=赠送 2=手动充值 3=余额调整 4=扣减源调整——与调用写口一一对应）",
                example = "1")
        Integer actionType,

        /** 动作种类名（直读展示） */
        @Schema(description = "动作种类名（直读展示）", example = "赠送")
        String actionTypeName,

        /** 流水行 id（bil_entries；扣减源调整不动账为 null） */
        @Schema(description = "流水行 id（bil_entries，append-only 流水；扣减源调整不动账为 null）",
                example = "3869300002222222")
        Long entryId,

        /** 池 id（bil_pools；扣减源调整不动池为 null） */
        @Schema(description = "池 id（bil_pools，账户池/项目池；扣减源调整不动池为 null）",
                example = "3869300003333333")
        Long poolId,

        /** 动作后池余额（分；扣减源调整不动账为 null） */
        @Schema(description = "动作后池余额（分；余额可为负；扣减源调整不动账为 null）",
                example = "10000")
        Long balanceAfter
) {
}
