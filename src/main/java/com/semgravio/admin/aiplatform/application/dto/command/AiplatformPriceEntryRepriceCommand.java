package com.semgravio.admin.aiplatform.application.dto.command;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台单价行原子改价北向命令——运营人员提交的改价意图，逐字镜像 aiplatform
 * {@code RepricePriceEntryCommand}（#160；#709 每 N 个单位——issue #153 追平）：单调用原子
 * 「关当前行＋开新行」——新行沿用被关行的匹配键（provider/model/billingItem/band），单价、
 * 计量单位数与币种取本命令。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>（与 provider 命令同款形制）：字段合法性（不完整/
 * 单价负数 METER_004、币种非 ISO 4217 METER_010、起点倒挂 METER_005、unitSize 非正整数
 * METER_019、参考数计费项配价 METER_020、按次/按张项带时段带 METER_022）由 provider 聚合
 * 守卫裁决，错误信封原样透传——BFF 不加戏不重复校验（忠实透传零加戏，spec #62）。操作者
 * 身份不在命令体——经框架 {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传落痕
 * 新行，前端无法伪造改价归属；平台 #755 起两头必填（缺任一 400 METER_023＝3023，由 provider
 * 裁决原样透传）。</p>
 *
 * <p>{@code unitPrice} 北向按 JSON 明文小数交接（BigDecimal 语义，前后端均无浮点），语义
 * 为每 {@code unitSize} 个计量单位的价格；{@code unitSize} 可空（null／缺省＝沿用被关行；
 * 正整数；int64 数字型别用 BigInteger 承接保持 JSON number）；{@code effectiveFrom} 为
 * ISO-8601 Instant（UTC 带 Z，如 2026-09-14T16:00:00Z），可空＝缺省即时（provider 裁决
 * now()，BFF 不代填）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformPriceEntryRepriceCommand(

        /** 新价格（每 N 个计量单位多少元；非负；0＝免费档——合法性归 provider 聚合守卫） */
        @Schema(description = "新价格（每 N 个计量单位多少元；入参侧为 number；非负，0＝免费。"
                + "响应侧读回为十进制字符串——两侧类型有意不对称，照实各自呈现）",
                example = "6")
        BigDecimal unitPrice,

        /** 每 N 个计量单位的 N（可空＝沿用被关行；须为正整数） */
        @Schema(type = "integer", format = "int64",
                description = "每 N 个计量单位的 N（缺省或 null＝沿用被关行；须为正整数）",
                example = "1000")
        BigInteger unitSize,

        /** 新币种（ISO 4217 代码，如 USD） */
        String currency,

        /** 新行生效起点（可空＝缺省即时；含未来时点＝预发布，对齐供应商凌晨调价） */
        Instant effectiveFrom
) {
}
