package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台运营操作记录行——北向出口，逐字镜像 aiplatform {@code BackofficeBillingActionResponse}
 * （#751，GET /api/backoffice/billing/actions）：{@code bil_operator_actions} 单行投影——
 * 动作种类码/名、账户/项目锚与名称（软引用缺档为 null）、池锚、金额、变动前后余额、原始
 * 动作明细、操作者与时间。
 *
 * @since 0.1.0
 */
public record AiplatformBillingActionRecordResponse(

        /** 动作留痕行 id（TSID 十进制字符串） */
        @Schema(description = "动作留痕行 id（TSID 十进制字符串）", example = "751101")
        String id,

        /** 动作种类码（1=赠送 2=手动充值 3=余额调整 4=扣减源调整） */
        @Schema(description = "动作种类码（1=赠送 2=手动充值 3=余额调整 4=扣减源调整）", example = "1")
        Integer actionType,

        /** 动作种类中文名（赠送／手动充值／余额调整／扣减源调整） */
        @Schema(description = "动作种类中文名（赠送／手动充值／余额调整／扣减源调整）", example = "赠送")
        String actionTypeName,

        /** 账户锚 id（可空） */
        @Schema(description = "账户锚 id（TSID 十进制字符串；项目池动作与项目扣减源调整为 null）",
                example = "1001")
        String accountId,

        /** 账户锚显示名（可空） */
        @Schema(description = "账户锚显示名（账号软引用缺档或非账户池动作为 null）", example = "文野")
        String accountName,

        /** 项目锚 id（可空） */
        @Schema(description = "项目锚 id（TSID 十进制字符串；账户池动作为 null）", example = "100")
        String projectId,

        /** 项目锚项目名（可空） */
        @Schema(description = "项目锚项目名（项目软引用缺档或非项目动作为 null）", example = "宠物店官网")
        String projectName,

        /** 池锚 id（可空） */
        @Schema(description = "池锚 id（TSID 十进制字符串；扣减源调整不动池为 null）", example = "7101")
        String poolId,

        /** 金额（分；赠送/充值恒正、调整带符号、扣减源调整为 null） */
        @Schema(description = "金额（分；赠送/充值恒正、调整带符号、扣减源调整为 null）", example = "2000")
        Long amount,

        /** 变更前池余额快照（分；扣减源调整为 null） */
        @Schema(description = "变更前池余额快照（分；扣减源调整为 null）", example = "1000")
        Long balanceBefore,

        /** 变更后池余额快照（分；扣减源调整为 null） */
        @Schema(description = "变更后池余额快照（分；扣减源调整为 null）", example = "3000")
        Long balanceAfter,

        /** 动作明细（原样返回：手动充值=receivedAmount/receivedAt/evidence；余额调整=reason；
         * 扣减源调整=oldSource/oldSourceName/oldAccountId/newSource/newSourceName/newAccountId；赠送=null） */
        @Schema(description = "动作明细（原样返回）：手动充值=receivedAmount/receivedAt/"
                + "evidence；余额调整=reason；扣减源调整=oldSource/oldSourceName/"
                + "oldAccountId/newSource/newSourceName/newAccountId；赠送=null",
                example = "{\"reason\":\"平台故障返还\"}")
        Map<String, Object> detail,

        /** 后台操作者标识（admin 侧标识） */
        @Schema(description = "后台操作者标识（admin 侧标识）", example = "7001")
        String operatorId,

        /** 后台操作者名 */
        @Schema(description = "后台操作者名", example = "运营·账务")
        String operatorName,

        /** 动作时间 */
        @Schema(description = "动作时间", example = "2026-12-05T10:00:00")
        LocalDateTime createdAt
) {
}
