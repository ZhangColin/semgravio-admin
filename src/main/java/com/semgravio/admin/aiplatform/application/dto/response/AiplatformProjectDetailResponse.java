package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台项目详情——北向出口，逐字镜像 aiplatform {@code BackofficeProjectDetailResponse}
 * （#159 项目域 + #164 成本指针 + #740/#741 保持运行四件，issue #159），无增删字段、无换型
 * （spec #62 忠实透传）。唯一超前肢：{@code needsUserSupplement}（#119 盖帽回读）按
 * aiplatform #390 契约先行。字段声明序对齐平台运行实例 swagger（保持运行四件居末）。
 *
 * <p>订单引用：{@code activeOrder}＝未终结订单摘要（有值即冻结迭代），{@code latestOrder}＝
 * 最近一张任意状态订单（支付归档后承接「完整记录」取单面）；从未下单两者皆 null。成本指针：
 * {@code costSummary}＝总成本按币种（BigDecimal）＋{@code unpriced} 标记，明细下钻走成本域。
 * 保持运行四件：{@code keepRunning} 开关状态、{@code keepRunningNote} 当前生效备注（关着为
 * null）、{@code keepRunningEnabledAt} 打开时间（关着为 null）、{@code keepRunningStarting}
 * 唤醒在途「正在启动」标记。</p>
 *
 * @since 0.1.0
 */
public record AiplatformProjectDetailResponse(

        /** 项目标识（TSID 十进制字符串） */
        String id,

        /** 项目名 */
        String name,

        /** 归属账号对外正身（OIDC sub——账号档案读口的寻址键；无主/缺档为 null） */
        String ownerExternalId,

        /** 归属账号显示名（无主/缺档为 null） */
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

        /** 未终结订单摘要（无 = null） */
        AiplatformOrderBriefResponse activeOrder,

        /** 最近一张订单摘要（任意状态；从未下单 = null） */
        AiplatformOrderBriefResponse latestOrder,

        /** 成本汇总指针（项目全量口径，明细下钻走成本域端点） */
        CostSummary costSummary,

        /**
         * 「需用户补充」项目级盖帽标志（#119——盖帽动作可写不可读的回读肢，镜像 provider
         * 读面增量 aiplatform #390）。Boolean 装箱：null＝读面未下发（provider 发版前窗口，
         * 与缺席同形＝未知），非 null＝真值——三态语义对齐 admin-web 开关降级契约。
         */
        Boolean needsUserSupplement,

        /** 「保持运行」开关状态（#740）：true=开着——平台不对该项目自动休眠、自动封存，容器和应用保持运行；
         * false=关（默认，照常按闲置回收） */
        @Schema(description = "「保持运行」开关状态（#740）：true=开着——平台不对该项目自动休眠、自动封存，"
                + "容器和应用保持运行；false=关（默认，照常按闲置回收）", example = "true")
        Boolean keepRunning,

        /** 当前生效的保持运行备注（#740；可选、至多 200 字；开关关着为 null） */
        @Schema(description = "当前生效的保持运行备注（#740；可选、至多 200 字；开关关着为 null）",
                example = "给客户A演示")
        String keepRunningNote,

        /** 保持运行打开时间（#740；首次打开那一刻，重复打开保持原值；开关关着为 null） */
        @Schema(description = "保持运行打开时间（#740；首次打开那一刻，重复打开保持原值；开关关着为 null）",
                example = "2026-12-29T10:00:00")
        LocalDateTime keepRunningEnabledAt,

        /** 保持运行唤醒是否在途（#741，「正在启动」标记）：true=打开开关受理了唤醒或工作区正在置备中，
         * 唤醒尚未落定；false=无唤醒在途 */
        @Schema(description = "保持运行唤醒是否在途（#741，「正在启动」标记）：true=打开开关受理了唤醒"
                + "或工作区正在置备中，唤醒尚未落定；false=无唤醒在途", example = "false")
        Boolean keepRunningStarting
) {

    /**
     * 成本汇总指针（#164）：总成本按币种（键 = ISO 4217 币种码、值 BigDecimal，分桶直读
     * 不折算）＋unpriced 有无标记（true＝成本不完整）。无用量项目＝空 cost + false（明确空态）。
     */
    public record CostSummary(
            @Schema(description = "总成本按币种分桶直读不折算：键 = ISO 4217 币种码、值 = 金额；"
                    + "无用量（或全未配价）为空对象",
                    example = "{\"USD\": 12.34}")
            Map<String, BigDecimal> cost,
            boolean unpriced
    ) {
    }
}
