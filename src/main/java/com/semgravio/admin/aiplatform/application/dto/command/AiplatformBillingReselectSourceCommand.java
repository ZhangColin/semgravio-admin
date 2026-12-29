package com.semgravio.admin.aiplatform.application.dto.command;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台扣减源调整北向命令——运营人员提交的「改选项目扣减源」意图，逐字镜像 aiplatform
 * {@code ReselectSourceCommand}（#535 计费⑤；父 spec #137 阶段 7，issue #144）：<strong>用户选错池的
 * 后台救济通道</strong>——覆盖既有选定＋操作者留痕（动作行落旧/新源快照）。源调整<strong>不动账</strong>
 * （流水/池/余额三列落空）。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>（照赠送命令先例）：源码缺失/未知 400 BILL_024＝数字业务码
 * 8024、选「账户余额」缺账户定格 400 BILL_009＝8009，全归 provider 裁决。{@code source} 为扣减源
 * Integer code（1=账户余额 2=项目余额）<strong>装箱直通零 typed enum</strong>——provider 枚举非本应用
 * 领域枚举（对齐 deliverableType/billingItem 先例），缺失 null 出站在场。操作者经框架透传头落痕
 * （平台 #754 起两头必填，缺任一 400 BILL_028＝8028 由 provider 裁决原样透传；admin 不前置拦截）。
 * 回执＝动作回执六件，其中流水/池/余额三件如实 null。</p>
 *
 * @since 0.1.0
 */
public record AiplatformBillingReselectSourceCommand(

        /** 新扣减源（Integer code：1=账户余额 2=项目余额；必填） */
        @Schema(description = "新扣减源（Integer code：<strong>1=账户余额 2=项目余额</strong>；<strong>必填</strong>——"
                + "缺失或未知 400 BILL_024＝数字业务码 8024）", example = "2")
        Integer source,

        /** 选「账户余额」时的账户定格（该源必填；项目源忽略） */
        @Schema(description = "选「账户余额」时的账户定格 id（source=1 时<strong>必填</strong>——缺失 400 BILL_009"
                + "＝数字业务码 8009；source=2 项目源忽略本肢）", example = "3869300001000101")
        Long accountId
) {
}
