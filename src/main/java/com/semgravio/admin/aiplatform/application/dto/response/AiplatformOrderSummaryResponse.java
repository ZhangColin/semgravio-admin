package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台订单清单条目——北向出口，逐字镜像 aiplatform {@code BackofficeOrderSummaryResponse}
 * （#156 四维检索＋#297/#298 交付物类型字段对），无增删字段、无换型（spec #62 忠实透传）。
 *
 * <p>归属人四字段（#755 平台最终契约，issue #165）：{@code ownerAccountId}（稳定账号标识；
 * 访客单为 null）、{@code ownerKind}（1=账号 2=访客）+ {@code ownerKindName}、
 * {@code ownerDisplayName}（访客单或账号缺档为 null）；{@code ownerExternalId} 已删。</p>
 *
 * <p>类型口径：{@code id}/{@code projectId} 为 String（TSID 十进制串）；{@code status} 为
 * Integer code + {@code statusName} 中文名（前端直读 *Name）；{@code deliverableType} 为
 * Integer code + {@code deliverableTypeName} 中文名（#297 下单冻结；#611 收窄为系统单值——
 * 交付物取件走 /{id}/source-package）；{@code amount} 为 Long（分）。清单行不带版本引用
 * （confirmedVersionNo/prdVersionNo/demoVersionNo 只在详情与写回执上——provider 事实）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformOrderSummaryResponse(

        /** 订单标识（TSID 十进制字符串） */
        String id,

        /** 所属项目标识（TSID 十进制字符串） */
        String projectId,

        /** 项目名（软引用缺档为 null） */
        String projectName,

        /** 归属账号 id（稳定账号标识；访客单为 null） */
        @Schema(description = "归属账号 id（稳定账号标识；访客单为 null）", example = "1001")
        String ownerAccountId,

        /** 归属类型码（1=账号 2=访客） */
        @Schema(description = "归属类型码（1=账号 2=访客——访客单无账号 id、显示名为 null）", example = "1")
        Integer ownerKind,

        /** 归属类型名（账号／访客） */
        String ownerKindName,

        /** 下单用户显示名（访客单或账号缺档为 null） */
        @Schema(description = "下单用户显示名（访客单或账号缺档为 null）", example = "文野")
        String ownerDisplayName,

        /** 订单状态（1=待报价 2=已报价 3=已支付 4=已归档 5=已取消） */
        Integer status,

        /** 状态中文名（provider 出口提供） */
        String statusName,

        /** 交付物类型（#297 下单冻结；#611 收窄为系统单值——交付物取件走 /{id}/source-package） */
        @Schema(description = "交付物类型（#297 下单冻结；#611 收窄为系统单值 2=系统——交付物取件走"
                + " /{id}/source-package）", example = "2")
        Integer deliverableType,

        /** 交付物类型中文名（前端直读展示） */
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
