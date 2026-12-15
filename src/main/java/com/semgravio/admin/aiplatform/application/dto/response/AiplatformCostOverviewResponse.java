package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 平台成本全局总览响应（BFF 北向出口）——逐字镜像 aiplatform {@code BackofficeCostOverviewResponse}
 * （issue #67，spec #62 忠实透传；#710 按计费项 byBillingItem——issue #153 追平）：窗口回显 +
 * 五档总量 + 平台成本（币种分桶）+ 分模型/分智能体两分解 + 按计费项聚合 + 分模型按带拆 +
 * 成本观测切片桶。
 *
 * <p>纯平台成本观测（与报价脱钩）；改价不溯及（历史事件按当时价）。<strong>cost 桶含按张/按次
 * 计费项</strong>（billingItem=6 按张存量、billingItem=7 网页搜索按次——各自按事件时点生效
 * 单价 ÷ 每 N 单位换算，与 token 成本<strong>同桶混算</strong>不单列）；按张/按次事件 token
 * 五档为零，<strong>不进 total/byModel/byAgentKind 的五档分解</strong>（张/次与 token 并列不
 * 混算——只经 byBillingItem、cost 桶与 unpriced 计费项呈现）；无生效单价的分量不进 cost
 * （不伪装 0），其计费项在 unpriced 端点如实呈现（quantity＝无价数量、meteringUnit 随计费项）。
 * {@code byAgentKind} 的 {@code agentKind} 为裸维度串原值透传（dims 原值，不臆造映射）、
 * {@code agentKindName} 中文名随行（aiplatform#186 已落——辅助标记为 null，前端落「—」桶）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformCostOverviewResponse(

        /** 窗口起点（含；ISO-8601 Instant UTC 带 Z，原样回显） */
        Instant from,

        /** 窗口终点（不含；原样回显） */
        Instant to,

        /** 总量（五档分列，全平台跨项目；按张/按次用量不在五档——与 token 并列不混算） */
        AiplatformTokenUsageResponse total,

        /** 平台成本（币种分桶直读不折算，键 = ISO 4217 币种码；含按张/按次成本同桶混算；全未配价/无事件时空 Map） */
        @Schema(description = "平台成本（币种分桶直读不折算：键 = ISO 4217 币种码、值 = 金额；"
                + "token 与按张/按次计费项成本同桶混算不单列；无生效单价的分量不进本桶，"
                + "全未配价/无事件为空对象）",
                example = "{\"USD\": 12.34}")
        Map<String, BigDecimal> cost,

        /** 分模型聚合（provider + model 为单价表匹配键） */
        List<ModelUsage> byModel,

        /** 分智能体聚合（agentKind 裸维度串 + agentKindName 随行） */
        List<AgentKindUsage> byAgentKind,

        /** 按计费项聚合（#710：每项各自量〔含缺价分量〕、计量单位 meteringUnit〔token/张/次〕与
         * 已配价金额——各计费项单位不同，数量只在同项内合计、跨项只合计金额；缺价项 cost 为空
         * 对象不伪装 0；思考参考数不单列） */
        @Schema(description = "按计费项聚合（#710）：每项各自的量（含缺价分量，只同项内合计）、"
                + "计量单位 meteringUnit（token/张/次）与已配价金额——跨项只合计金额；缺价项 cost"
                + " 为空对象不伪装 0；思考参考数不单列")
        List<BillingItemUsage> byBillingItem,

        /** 分模型金额按带拆（#499 峰谷维度：band/bandName 随附，null＝不区分时段分量——无规则行
         * 通道与按张行恒落此桶；cost 按币种分桶与全局 cost 同源互补不重叠——各带行币种金额
         * 分桶直加即回全局 cost，不重复计数） */
        List<ModelBandCost> byModelCost,

        /** 成本观测切片桶（#536：1=获客成本 2=用户费用——按付费状态翻转时点对事件时间戳分桶，
         * 翻转前＝获客成本、翻转后＝用户费用，未翻转项目全量获客成本桶；按用量产生、没用量的桶
         * 不出现；各桶 tokens/cost 直加即回 total/cost） */
        @Schema(description = "成本观测切片桶（1=获客成本 2=用户费用——按付费状态翻转时点对事件时间戳"
                + "分桶，翻转前＝获客成本、翻转后＝用户费用；未翻转项目全量获客成本桶；按用量产生，"
                + "没用量的桶不出现、不伪装 0；各桶用量/成本直加即回 total/cost）")
        List<BucketCost> byBucket
) {

    /** 分模型聚合项。 */
    public record ModelUsage(String provider, String model, AiplatformTokenUsageResponse tokens) {
    }

    /** 分智能体聚合项（agentKind 原值 + agentKindName 中文名，辅助标记为 null）。 */
    public record AgentKindUsage(String agentKind, String agentKindName, AiplatformTokenUsageResponse tokens) {
    }

    /** 按计费项聚合项（#710 计费项改造）：billingItem Integer code＋billingItemName 随附，
     * meteringUnit＝token／张／次（各计费项单位不同、数量只同项内合计）；quantity 为 int64
     * JSON number（BigInteger 承接保持数字型别，避免 Long→ToStringSerializer）；cost＝该项
     * 已配价分量按币种分桶（全缺价为空对象，不伪装 0）。思考参考数不进本栏。 */
    public record BillingItemUsage(
            @Schema(description = "计费项 code（1=输入（缓存未命中） 2=输出 3=输入（缓存命中） 4=缓存写 "
                    + "5=思考（只记参考数，不单列） 6=按张 7=网页搜索）；billingItemName 中文名随行",
                    example = "1")
            Integer billingItem,
            String billingItemName,
            @Schema(description = "计量单位（token／张／次；随计费项固定）", example = "token")
            String meteringUnit,
            @Schema(type = "integer", format = "int64",
                    description = "该项窗口内用量（含缺价分量；只同项内合计、跨项不合计数量）",
                    example = "5000")
            BigInteger quantity,
            @Schema(description = "该项已配价分量按币种分桶（键 = ISO 4217 币种码、值 BigDecimal；"
                    + "缺价项为空对象，不伪装 0）",
                    example = "{\"CNY\": 6.0}")
            Map<String, BigDecimal> cost
    ) {
    }

    /** 分模型金额按带拆项（#499 峰谷维度，ADR-0044 读时归段）：band Integer code（1=峰 2=谷）
     * ＋bandName 中文名随行，{@code null}＝不区分时段分量（无规则行通道与按张行恒落此桶——
     * 消费端展示落「不区分时段」桶）；cost＝该 (provider, model, 带) 已配价分量按币种分桶，
     * 与全局 cost 同源互补不重叠。 */
    public record ModelBandCost(
            String provider,
            String model,
            Integer band,
            String bandName,
            @Schema(description = "该 (provider, model, 带) 已配价分量按币种分桶（键 = ISO 4217 币种码、"
                    + "值 BigDecimal；与全局 cost 同源互补不重叠——各带行分桶直加即回全局 cost）",
                    example = "{\"CNY\": 3.00}")
            Map<String, BigDecimal> cost
    ) {
    }

    /** 成本观测切片桶项（#536）：bucket Integer code（1=获客成本 2=用户费用）＋bucketName 中文名
     * 随行；tokens＝该桶五档用量；cost＝该桶已配价分量按币种分桶（有用量无价分量时为空对象，
     * 不伪装 0）。总览 byBucket 维与项目成本清单行内共用本项。 */
    public record BucketCost(
            @Schema(description = "成本观测切片桶 code（1=获客成本 2=用户费用）", example = "1")
            Integer bucket,
            String bucketName,
            AiplatformTokenUsageResponse tokens,
            @Schema(description = "该桶已配价分量按币种分桶（键 = ISO 4217 币种码、值 BigDecimal；"
                    + "有用量但无已配价分量时为空对象，不伪装 0）",
                    example = "{\"CNY\": 9.00}")
            Map<String, BigDecimal> cost
    ) {
    }
}
