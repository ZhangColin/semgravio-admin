package com.semgravio.admin.aiplatform.application.dto.command;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台手动充值录入北向命令——运营人员提交的「对公转账手动充值」意图，逐字镜像 aiplatform
 * {@code ManualTopupCommand}（#535 计费⑤；父 spec #137 阶段 7，issue #144）：<strong>仿凭证核验
 * 留痕</strong>——实到金额/到账时间/依据三字段必填（任一缺失即拒 400 BILL_021＝数字业务码 8021、
 * 零副作用），核验字段随动作明细落痕。入账口径与赠送同（目标恰选其一 400 BILL_001＝8001；项目池
 * 入账即选定项目扣减源）。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>（照赠送命令先例）：三字段必填归 provider 写用例裁决
 * （「必填字段缺失即拒」单一口径在 provider），BFF 不前置拦截。六件皆 <strong>装箱可空</strong>：
 * receivedAmountFen 缺省 null 出站在场（provider 判 BILL_021，不伪造成显式 0）；receivedAt 为
 * ISO-8601 Instant（UTC 带 Z），出站原形序列化；note 缺省 null 在场——provider 落缺省备注
 * 「对公转账手动充值」，BFF 不代填。操作者经框架透传头落痕（缺头落空 NULL，admin 不拦）。
 * 回执＝动作回执六件。</p>
 *
 * @since 0.1.0
 */
public record AiplatformBillingManualTopupCommand(

        /** 入账账户（与 projectId 恰选其一——显式即入账户池） */
        @Schema(description = "入账账户 id（与 projectId 恰选其一——显式即入账户池；双缺省/双给 400 BILL_001"
                + "＝数字业务码 8001）", example = "3869300001000101")
        Long accountId,

        /** 入账项目（与 accountId 恰选其一——显式即入项目池并选定项目扣减源） */
        @Schema(description = "入账项目 id（与 accountId 恰选其一——显式即入项目池，入账即选定该项目扣减源；"
                + "双缺省/双给 400 BILL_001＝8001）", example = "3869300001000202")
        Long projectId,

        /** 实到金额（分，正整数；必填） */
        @Schema(description = "实到金额（分，正整数；<strong>必填</strong>——缺失 400 BILL_021＝数字业务码 8021、"
                + "显式非正 400 BILL_002＝8002）", example = "500000")
        Long receivedAmountFen,

        /** 实到时间（ISO-8601 Instant，UTC 带 Z；必填） */
        @Schema(description = "实到时间（ISO-8601 Instant，UTC 带 Z；<strong>必填</strong>——缺失 400 BILL_021"
                + "＝数字业务码 8021；随动作明细落痕）", example = "2026-11-15T09:30:00Z")
        Instant receivedAt,

        /** 依据（银行回单号/转账备注等；必填） */
        @Schema(description = "依据（银行回单号/转账备注等；<strong>必填</strong>——缺失或空白 400 BILL_021"
                + "＝数字业务码 8021；随动作明细落痕）", example = "银行回单 HX20261115001")
        String evidence,

        /** 备注（可空——缺省由 provider 落「对公转账手动充值」；至多 500 字） */
        @Schema(description = "备注（可空——缺省由 provider 落「对公转账手动充值」；超 500 字 400 BILL_006"
                + "＝数字业务码 8006）")
        String note
) {
}
