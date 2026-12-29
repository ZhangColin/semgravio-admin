package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigInteger;
import java.time.Instant;

/**
 * aiplatform 后台单价行的 wire 镜像——与 aiplatform {@code UnitPriceEntryResponse}
 * （#160 成本运营；#709 计费项与每 N 个单位——issue #153 追平，清单行/改价回执/停用回执共形）
 * 字段同构：匹配键＋每 N 个单位价格＋生效区间＋操作者。与订单价目行
 * （{@code AiplatformPriceEntryWireResponse}，订单报价史）是两个域概念——本行为平台成本
 * 换算用的单价数据（met_price_entries）。
 *
 * <p>{@code billingItem} 为计费项 Integer code（1=输入（缓存未命中） 2=输出 3=输入（缓存命中）
 * 4=缓存写〔存量〕 5=思考〔参考数〕 6=按张〔存量〕 7=网页搜索）＋{@code billingItemName} 中文名
 * 随行＋{@code meteringUnit} 计量单位（token／张／次）；{@code unitPrice} 为<strong>每
 * {@code unitSize} 个计量单位的价格</strong>精确十进制串（provider 侧 stripTrailingZeros()
 * .toPlainString()——BigDecimal 直出 JSON 会落科学计数；改价入参侧为 number，两侧类型有意
 * 不对称照实各自呈现）；{@code unitSize} 为每 N 个计量单位的 N（int64，存量行＝1）——
 * 用 {@code BigInteger} 承接以保持 JSON number 型别（cartisan-web 全局 Long/long →
 * ToStringSerializer）；{@code band} 为时段带 Integer code（1=峰 2=谷，null＝不区分时段）
 * ＋{@code bandName} 中文名随行；{@code effectiveTo} 为 null 即当前行。行操作者两列＝该行
 * 最近管理动作（开行或停用）的留痕；存量行/早期种子行可为 null（平台 #755 起写口两头必填
 * 缺任一 400 METER_023，新落行两列恒有值）。</p>
 *
 * @param id              单价行标识（TSID 十进制字符串）
 * @param provider        模型提供方（供应商）
 * @param model           模型（非 token 计费项为能力固定键）
 * @param billingItem     计费项 code（1=输入（缓存未命中） 2=输出 3=输入（缓存命中） 4=缓存写
 *                        5=思考〔只记参考数，不可配价〕 6=按张〔存量〕 7=网页搜索）
 * @param billingItemName 计费项名（直读展示）
 * @param meteringUnit    计量单位（token／张／次）
 * @param band            时段带 code（1=峰 2=谷；null＝不区分时段，两列同 null）
 * @param bandName        时段带名（直读展示；同上落空口径）
 * @param unitPrice       每 N 个计量单位的价格（精确十进制串）
 * @param unitSize        每 N 个计量单位的 N（存量行＝1）
 * @param currency        币种（ISO 4217）
 * @param effectiveFrom   生效起点（含）
 * @param effectiveTo     生效终点（不含；null = 当前行）
 * @param operatorId      操作者标识（admin 侧管理员 TSID 十进制串；存量行/早期种子行为 null）
 * @param operatorName    操作者昵称（直读展示；同上）
 */
public record AiplatformUnitPriceEntryWireResponse(
        String id,
        String provider,
        String model,
        Integer billingItem,
        String billingItemName,
        String meteringUnit,
        Integer band,
        String bandName,
        String unitPrice,
        BigInteger unitSize,
        String currency,
        Instant effectiveFrom,
        Instant effectiveTo,
        String operatorId,
        String operatorName
) {
}
