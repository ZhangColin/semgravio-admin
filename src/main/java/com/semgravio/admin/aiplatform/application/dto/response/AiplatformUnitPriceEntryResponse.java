package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigInteger;
import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台单价行——北向出口，逐字镜像 aiplatform {@code UnitPriceEntryResponse}
 * （#160；#709 计费项与每 N 个单位——issue #153 追平，清单行/改价回执/停用回执共形）：
 * 匹配键＋每 N 个单位价格＋生效区间＋操作者。与订单价目行
 * （{@link AiplatformPriceEntryResponse}，订单报价史）是两个域概念——本行为平台成本换算用的
 * 单价数据（met_price_entries）。
 *
 * <p>{@code unitPrice} 为<strong>String 明文小数</strong>（BigDecimal 语义，provider 按
 * {@code stripTrailingZeros().toPlainString()} 精确十进制串交接——直出 JSON 数值会落科学计数，
 * 单价契约按十进制原串交接），语义为<strong>每 {@code unitSize} 个计量单位的价格</strong>；
 * {@code billingItem} 为 Integer code + {@code billingItemName} 中文名随行 + {@code meteringUnit}
 * 计量单位（1=输入（缓存未命中） 2=输出 3=输入（缓存命中） 4=缓存写 5=思考〔只记参考数，
 * 不可配价〕 6=按张〔存量〕 7=网页搜索）；{@code unitSize} 为每 N 个计量单位的 N（int64，
 * 存量行＝1）——用 {@code BigInteger} 承接并显式声明 {@code integer/int64}，确保北向 JSON
 * number 与 provider swagger 一致（cartisan-web 全局 Long/long → ToStringSerializer 会把
 * Long 序列化成字符串）；{@code band} 为时段带 Integer code + {@code bandName} 中文名随行
 * （1=峰 2=谷，null＝不区分时段）；{@code effectiveTo} 为 null 即当前行。操作者两肢为 admin
 * 侧管理员标识（X-User-Id/X-User-Name 透传落痕）；存量行/种子脚本种入行如实出 JSON null。</p>
 *
 * @since 0.1.0
 */
public record AiplatformUnitPriceEntryResponse(

        /** 单价行标识（TSID 十进制字符串） */
        String id,

        /** 模型提供方（供应商） */
        String provider,

        /** 模型（非 token 计费项为能力固定键） */
        String model,

        /** 计费项 code（1=输入（缓存未命中） 2=输出 3=输入（缓存命中） 4=缓存写 5=思考 6=按张 7=网页搜索） */
        @Schema(description = "计费项 code（1=输入（缓存未命中） 2=输出 3=输入（缓存命中） 4=缓存写 "
                + "5=思考（只记参考数，不可配价） 6=按张（存量） 7=网页搜索）；billingItemName 中文名"
                + "随行直读，meteringUnit 计量单位随行（token／张／次）", example = "7")
        Integer billingItem,

        /** 计费项名（直读展示） */
        String billingItemName,

        /** 计量单位（token／张／次） */
        @Schema(description = "计量单位（token／张／次；随计费项固定）", example = "次")
        String meteringUnit,

        /** 时段带 code（1=峰 2=谷；null＝不区分时段） */
        @Schema(description = "时段带（1=峰 2=谷；null＝不区分时段——按张/按次项不带时段维），"
                + "bandName 中文名随行直读", example = "1")
        Integer band,

        /** 时段带名（直读展示；同上落空口径） */
        String bandName,

        /** 每 N 个计量单位的价格（精确十进制串） */
        @Schema(description = "每 N 个计量单位的价格（响应侧为 string——精确十进制串交接，规避 BigDecimal"
                + " 直出 JSON 落科学计数；开行/改价入参侧为 number，类型照实各自呈现）",
                example = "\"5\"")
        String unitPrice,

        /** 每 N 个计量单位的 N（int64 JSON number；存量行＝1） */
        @Schema(type = "integer", format = "int64",
                description = "每 N 个计量单位的 N（存量行＝1；如网页搜索每 1000 次录价则＝1000）",
                example = "1000")
        BigInteger unitSize,

        /** 币种（ISO 4217） */
        String currency,

        /** 生效起点（含；ISO-8601 Instant，UTC 带 Z） */
        Instant effectiveFrom,

        /** 生效终点（不含；null = 当前行） */
        Instant effectiveTo,

        /** 操作者标识（admin 侧管理员 TSID 十进制串；存量行/无头为 null） */
        String operatorId,

        /** 操作者昵称（直读展示；同上落空口径） */
        String operatorName
) {
}
