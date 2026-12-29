package com.semgravio.admin.aiplatform.application.dto.command;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台计费运营参数调整北向命令——运营人员提交的「调参」意图，逐字镜像 aiplatform
 * {@code AdjustParamCommand}（#535 计费⑤；父 spec #137 阶段 7，issue #144）：全局折算率等计费运营
 * 参数的值调整。参数行 UPDATE 自带操作者留痕（bil_params 非 append-only——参数非流水）；
 * <strong>调整只影响此后结算</strong>（扣减行带快照，历史不漂移）。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>（照赠送命令先例）：值须为正数 400 BILL_016＝数字业务码
 * 8016 归 provider 聚合守卫。{@code value} 北向按 JSON 明文小数交接（BigDecimal，前后端均无浮点），
 * 缺省 null 出站在场（provider 判 BILL_016，不伪造成 0）。操作者经框架透传头落痕（平台 #754 起
 * 两头必填，缺任一 400 BILL_028＝8028 由 provider 裁决原样透传；admin 不前置拦截）。
 * 回执＝{@code data null}（信封即回执，无回读面）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformBillingAdjustParamCommand(

        /** 参数值（正数） */
        @Schema(description = "参数值（正数，无量纲——如全局折算率 conversion_rate 初值 1；入参侧为 number；"
                + "缺省、0 或负数 400 BILL_016＝数字业务码 8016）", example = "1.25")
        BigDecimal value
) {
}
