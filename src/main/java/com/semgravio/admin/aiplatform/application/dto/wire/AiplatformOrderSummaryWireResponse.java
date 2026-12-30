package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform 订单清单条目的 wire 镜像——与 aiplatform {@code BackofficeOrderSummaryResponse}
 * （#156 四维检索；#755 平台最终契约加归属人四字段、删 ownerExternalId，issue #165）字段同构。用于 Jackson 反序列化
 * {@link com.cartisan.openapi.client.OpenApiClient} 响应，不与 aiplatform 内部 DTO 耦合。
 *
 * <p>类型口径（spec #62）：{@code id}/{@code projectId} 为 <strong>String</strong>（TSID 十进制串）；
 * {@code status} 为 <strong>Integer code</strong> + {@code statusName} 中文名（provider 已配对，
 * BFF 透传不做 code→中文映射）；{@code amount} 为 <strong>Long（分）</strong>，同型零换算。
 * 交付物类型字段对 {@code deliverableType}/{@code deliverableTypeName}（#96 镜像 provider
 * #297/#298；#611 收窄为系统单值——存量 1/3 行已收敛为 2=系统）同款 Integer code + 中文名随行。
 * 清单行不带版本引用（confirmedVersionNo/prdVersionNo/demoVersionNo 只在详情与写回执上）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformOrderSummaryWireResponse(

        /** 订单标识（TSID 十进制字符串） */
        String id,

        /** 所属项目标识（TSID 十进制字符串） */
        String projectId,

        /** 项目名（软引用缺档为 null） */
        String projectName,

        /** 归属账号 id（稳定账号标识，后台账号读口的寻址键；访客单为 null） */
        String ownerAccountId,

        /** 归属类型码（1=账号 2=访客） */
        Integer ownerKind,

        /** 归属类型名（账号／访客） */
        String ownerKindName,

        /** 下单用户显示名（访客单或账号缺档为 null） */
        String ownerDisplayName,

        /** 订单状态（1=待报价 2=已报价 3=已支付 4=已归档 5=已取消） */
        Integer status,

        /** 状态中文名（provider 出口提供） */
        String statusName,

        /**
         * 交付物类型（#297 下单冻结；#611 收窄为系统单值——交付物取件走 /{id}/source-package）。
         * Integer code 直通不建 typed enum（provider 枚举非本应用领域枚举，对齐 billingItem 先例）。
         */
        Integer deliverableType,

        /** 交付物类型中文名（provider 出口提供） */
        String deliverableTypeName,

        /** 当前总价（分；待报价 NULL） */
        Long amount,

        /** 币种（v1 恒 CNY；待报价 NULL） */
        String currency,

        /** 下单时间 */
        LocalDateTime createdAt,

        /** 首次报价时点（改价不刷新；待报价 NULL） */
        LocalDateTime quotedAt
) {
}
