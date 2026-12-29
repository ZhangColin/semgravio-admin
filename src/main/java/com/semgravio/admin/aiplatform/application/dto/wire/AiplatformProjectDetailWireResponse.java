package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * aiplatform 项目详情的 wire 镜像——与 aiplatform {@code BackofficeProjectDetailResponse}
 * （#159 项目域 + #164 成本指针 + #740/#741 保持运行四件 + #748 归属人四字段与预览/容器状态三件）
 * 字段同构：清单字段全量＋归属人四字段＋workspaceId＋订单引用＋成本指针＋保持运行四件＋
 * previewUrl/containerStatus/containerStatusName。{@code needsUserSupplement} 按 aiplatform #390
 * 契约先行——provider 发版前 wire 缺席＝null（未知），发版后同构恢复。
 *
 * <p>订单引用（照用户面先例，与订单域互链）：{@code activeOrder}＝未终结订单摘要（有值即冻结
 * 迭代）；{@code latestOrder}＝最近一张任意状态订单（支付归档后承接「完整记录」取单面）；从未
 * 下单两者皆 null。</p>
 *
 * <p>成本指针：{@code costSummary}＝总成本按币种分桶直读不折算（键 = ISO 4217 币种码、
 * 值 BigDecimal）＋{@code unpriced} 有无标记（true＝成本不完整）；无用量项目＝空 cost +
 * false（明确空态）。明细下钻走成本域端点。</p>
 *
 * <p>归属人四字段（#748 平台最终契约）：{@code ownerAccountId}（稳定账号标识；访客项目为 null）、
 * {@code ownerKind}（1=账号 2=访客）+ {@code ownerKindName}、{@code ownerDisplayName}（访客或
 * 缺档为 null）。{@code ownerExternalId} 已删。{@code previewUrl}/{@code containerStatus}/
 * {@code containerStatusName} 与清单同口径。</p>
 *
 * @since 0.1.0
 */
public record AiplatformProjectDetailWireResponse(

        /** 项目标识（TSID 十进制字符串） */
        String id,

        /** 项目名 */
        String name,

        /** 归属账号 id（稳定账号标识；访客项目为 null） */
        String ownerAccountId,

        /** 归属类型码（1=账号 2=访客） */
        Integer ownerKind,

        /** 归属类型名（账号／访客） */
        String ownerKindName,

        /** 归属账号显示名（访客项目或账号缺档为 null） */
        String ownerDisplayName,

        /** dev 工作区标识（排障时工作区互查的锚点） */
        String workspaceId,

        /** 项目类型（1=官网 2=电商） */
        Integer type,

        /** 项目类型名（provider 出口提供） */
        String typeName,

        /** 派生项目状态（1=进行中 3=已归档，归档优先） */
        Integer status,

        /** 派生状态名（provider 出口提供） */
        String statusName,

        /** 是否已归档（单向终点） */
        Boolean archived,

        /** 创建时间 */
        LocalDateTime createdAt,

        /** 更新时间（审计列） */
        LocalDateTime updatedAt,

        /** PRD 产出时点（null = 未产出） */
        LocalDateTime prdProducedAt,

        /** 首次生成时点（null = 从未生成） */
        LocalDateTime generatedAt,

        /** 未终结订单摘要（无 = null；跨 BC 软引用） */
        AiplatformOrderBriefWireResponse activeOrder,

        /** 最近一张订单摘要（任意状态；从未下单 = null） */
        AiplatformOrderBriefWireResponse latestOrder,

        /** 成本汇总指针（项目全量口径，明细下钻走成本域端点） */
        CostSummary costSummary,

        /**
         * 「需用户补充」项目级盖帽标志（#338 置位/清零写口的回读肢——对接 aiplatform #390
         * 读面增量）。Boolean 装箱：provider 发版前 wire 无此肢，缺席反序列化 null＝未下发
         * （未知），不冒充 false；发版后真值直读。
         */
        Boolean needsUserSupplement,

        /** 「保持运行」开关状态（#740：true=开着（平台不自动休眠/封存）/ false=关（默认）） */
        Boolean keepRunning,

        /** 当前生效的保持运行备注（#740；可选、至多 200 字；开关关着为 null） */
        String keepRunningNote,

        /** 保持运行打开时间（#740；首次打开那一刻，重复打开保持原值；开关关着为 null） */
        LocalDateTime keepRunningEnabledAt,

        /** 保持运行唤醒是否在途（#741，「正在启动」标记）：true=打开开关受理了唤醒或工作区正在置备中，
         * 尚未落定；false=无唤醒在途 */
        Boolean keepRunningStarting,

        /** 项目预览链接（#747）：按工作区 id 与预览配置纯计算拼出的绝对地址，不探测容器、不触发唤醒；
         * 项目未生成过系统为 null */
        String previewUrl,

        /** 容器状态码（#747 六档：1=未生成 2=启动中 3=已封存 4=休眠 5=运行中 6=异常） */
        Integer containerStatus,

        /** 容器状态名（#747） */
        String containerStatusName
) {

    /**
     * 成本汇总指针（#164）：总成本按币种（token × 事件时点生效单价，分桶直读不折算、
     * 键 = ISO 4217 币种码）＋unpriced 有无标记（有无量但时点无生效价的分量——
     * true 时成本不完整）。无用量项目＝空 cost + false（明确空态）。
     */
    public record CostSummary(
            Map<String, BigDecimal> cost,
            boolean unpriced
    ) {
    }
}
