package com.semgravio.admin.aiplatform.application.dto.command;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台账户赠送北向命令——运营人员提交的「赠送」意图，逐字镜像 aiplatform {@code GrantCommand}
 * （#535 计费⑤，ADR-0047「后台账户运营」；父 spec #137 阶段 7，issue #144）：目标账户与项目
 * <strong>恰选其一</strong>（显式 accountId＝入账户池，即缺省去向；显式 projectId＝入项目池——
 * <strong>动作即选定该项目扣减源</strong>；双缺省/双给 400 BILL_001＝数字业务码 8001）。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>（照候选增命令先例）：全部判定归 provider 写用例，BFF
 * 不加戏不重复校验。四件皆 <strong>装箱可空</strong>：accountId/projectId 装箱承载「恰选其一」
 * （原生类型会把缺省绑成 0——变成对 id=0 目标的操作）；amountFen 装箱——缺省 null 出站在场，
 * provider 视 0 判 400 BILL_002（8002），不伪造成显式 0。操作者身份不在命令体——经框架
 * {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传出站落痕；<strong>缺头落空
 * NULL</strong>（provider 账户运营面无操作者守卫，照常受理留空——与 PRJ 域「缺头 400 PRJ_034」
 * 不同属；admin 同样不拦）。回执＝动作回执六件（见 {@code AiplatformBillingActionResponse}）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformBillingGrantCommand(

        /** 入账账户（与 projectId 恰选其一——显式即入账户池） */
        @Schema(description = "入账账户 id（与 projectId 恰选其一——显式即入账户池，账户余额池惰性建：首笔入账"
                + "才出现；双缺省/双给 400 BILL_001＝数字业务码 8001）", example = "3869300001000101")
        Long accountId,

        /** 入账项目（与 accountId 恰选其一——显式即入项目池并选定项目扣减源） */
        @Schema(description = "入账项目 id（与 accountId 恰选其一——显式即入项目池，<strong>动作即选定该项目"
                + "扣减源</strong>：已选账户源的项目被后台动作对齐为项目源；双缺省/双给 400 BILL_001＝8001）",
                example = "3869300001000202")
        Long projectId,

        /** 赠送金额（分，正整数；缺省/非正 400 BILL_002） */
        @Schema(description = "赠送金额（分，正整数；缺省或非正 400 BILL_002＝数字业务码 8002）", example = "10000")
        Long amountFen,

        /** 备注（可空——留痕面；至多 500 字） */
        @Schema(description = "备注（可空——随流水行与动作留痕落档；超 500 字 400 BILL_006＝数字业务码 8006）",
                example = "演示赠送")
        String note
) {
}
