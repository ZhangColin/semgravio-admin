package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * aiplatform 平台成本全局总览的 wire 镜像——与 aiplatform
 * {@code BackofficeCostOverviewResponse}（#161 成本运营；#536 增 byBucket）字段同构：窗口回显 +
 * 五档总量 + 平台成本（币种分桶）+ 分模型/分智能体两分解 + 分模型按带拆 + 成本观测切片桶。
 *
 * <p>纯平台成本观测——与报价脱钩（无建议售价推导）、按币种分桶直读不折算（键 =
 * ISO 4217 币种码）。<strong>cost 桶含图片生成成本</strong>（aiplatform #288 计量事件新增按张一类：
 * 张数 × 时点生效单价〔tokenKind=6 单价行〕，与 token 成本同桶混算不单列——provider 六档档位
 * 展开同一换算公式）；按张事件 token 五档为零，不进 total/byModel/byAgentKind 的五档分解
 * （张与 token 并列不混算——张数无独立出口，仅经 cost 桶与 unpriced 档位呈现）。无生效单价的
 * 分量不进 {@code cost}（不伪装 0，按张档同口径），未配价观测走 unpriced 端点；
 * 窗口内无事件时 total 全零、各分桶为空，不是错误。</p>
 *
 * @param from        窗口起点（含；原样回显）
 * @param to          窗口终点（不含；原样回显）
 * @param total       总量（五档分列，全平台跨项目；按张用量不在五档）
 * @param cost        平台成本（币种分桶；含图片生成成本同桶混算；全未配价/无事件时为空 Map）
 * @param byModel     分模型聚合（provider + model 为单价表匹配键）
 * @param byAgentKind 分智能体聚合（dims.agentKind 原值 + agentKindName 随行——aiplatform#186 已落）
 * @param byModelCost 分模型金额按带拆（#499 峰谷维度：band/bandName 随附，null＝不区分时段
 *                    分量——无规则行通道与按张行恒落此桶；cost 按币种分桶与全局 cost 同源
 *                    互补不重叠）
 * @param byBucket    成本观测切片桶（#536：1=获客成本 2=用户费用——按付费状态翻转时点对事件
 *                    时间戳分桶，翻转前＝获客成本、翻转后＝用户费用，未翻转项目全量获客成本桶；
 *                    按用量产生、没用量的桶不出现；各桶 tokens/cost 直加即回 total/cost）
 */
public record AiplatformCostOverviewWireResponse(
        Instant from,
        Instant to,
        AiplatformTokenUsageWireResponse total,
        Map<String, BigDecimal> cost,
        List<ModelUsage> byModel,
        List<AgentKindUsage> byAgentKind,
        List<ModelBandCost> byModelCost,
        List<BucketCost> byBucket
) {

    /**
     * 分模型聚合项（provider + model 为单价表匹配键）。
     */
    public record ModelUsage(String provider, String model, AiplatformTokenUsageWireResponse tokens) {
    }

    /**
     * 分智能体聚合项（agentKind = dims 透传原值，写侧终态口径 main/executor，非主链用途标记照原样；
     * agentKindName 中文名随行——#186 经 {@code AgentKindNames} 端口回解正本 AgentProfile，
     * naming/classify 等辅助标记为 null，消费端落「—」桶）。
     */
    public record AgentKindUsage(String agentKind, String agentKindName, AiplatformTokenUsageWireResponse tokens) {
    }

    /**
     * 分模型金额按带拆项（#499 峰谷维度，ADR-0044 读时归段）：band 为 Integer code＋bandName
     * 随附（1=峰 2=谷，tokenKind 房规同款 Integer code 直通；{@code null}＝不区分时段分量——
     * 无规则行通道与按张行恒落此桶）；cost＝该 (provider, model, 带) 已配价分量按币种分桶，
     * 与全局 cost 同源互补不重叠。
     */
    public record ModelBandCost(
            String provider,
            String model,
            Integer band,
            String bandName,
            Map<String, BigDecimal> cost
    ) {
    }

    /**
     * 成本观测切片桶项（#536）：bucket 为 Integer code＋bucketName 随附（1=获客成本 2=用户费用，
     * 房规同款 Integer code 直通）；tokens＝该桶五档用量；cost＝该桶已配价分量按币种分桶
     * （有用量无价分量时为空 Map，不伪装 0）。总览 byBucket 维与项目成本清单行内共用本项。
     */
    public record BucketCost(
            Integer bucket,
            String bucketName,
            AiplatformTokenUsageWireResponse tokens,
            Map<String, BigDecimal> cost
    ) {
    }
}
