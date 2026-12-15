package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 单项目成本下钻响应（BFF 北向出口）——逐字镜像 aiplatform {@code BackofficeProjectCostDetailResponse}
 * （issue #67；#710 按计费项——issue #153 追平）：subject 回显 + 窗口回显 + 五档总量 + 成本分桶 +
 * 未配价计费项 + 分模型/分智能体两分解 + 按计费项聚合。
 *
 * <p>复用 bySubject 聚合口径（与全局总览/项目清单同一换算规则）；无生效单价的分量不进 {@code cost}，
 * 其 (provider, model, 计费项, 带) 集合与无价数量在 {@code unpriced} 如实呈现（互补不重叠）。
 * 无用量/查无此号返回全零 total 与空结构，不是错误（明确空态、不 404）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformProjectCostDetailResponse(

        /** 项目标识（计量 subject 原值回显） */
        String projectId,

        /** 窗口起点（含；原样回显） */
        Instant from,

        /** 窗口终点（不含；原样回显） */
        Instant to,

        /** 总量（五档分列） */
        AiplatformTokenUsageResponse total,

        /** 平台成本（币种分桶；含按张/按次成本同桶混算；全未配价/无事件时空 Map） */
        @Schema(description = "平台成本（币种分桶直读不折算：键 = ISO 4217 币种码、值 = 金额；"
                + "token 与按张/按次计费项成本同桶混算不单列；"
                + "无生效单价的分量不进本桶——其集合在 unpriced 呈现，互补不重叠）",
                example = "{\"USD\": 12.34}")
        Map<String, BigDecimal> cost,

        /** 未配价计费项清单（provider/model/计费项码序，含无价数量与计量单位；与 cost 互补不重叠） */
        List<UnpricedTier> unpriced,

        /** 分模型聚合（provider + model 为单价表匹配键） */
        List<ModelUsage> byModel,

        /** 分智能体聚合（agentKind 裸维度串 + agentKindName 随行） */
        List<AgentKindUsage> byAgentKind,

        /** 按计费项聚合（#710：每项量与已配价金额，口径同全局总览） */
        @Schema(description = "按计费项聚合（#710）：每项各自的量（含缺价分量，只同项内合计）、"
                + "计量单位 meteringUnit（token/张/次）与已配价金额，口径同全局总览；缺价项 cost"
                + " 为空对象不伪装 0；思考参考数不单列")
        List<AiplatformCostOverviewResponse.BillingItemUsage> byBillingItem
) {

    /** 未配价计费项（#710 新形）：billingItem Integer code + billingItemName 随附，
     * meteringUnit＝token／张／次，quantity＝该 (provider, model, 计费项, 带) 在窗口内的无价
     * 用量（int64 JSON number——BigInteger 承接保持数字型别，避免 Long→ToStringSerializer）；
     * band/bandName 随附 #499（1=峰 2=谷，null＝不区分时段）。 */
    public record UnpricedTier(
            String provider,
            String model,
            @Schema(description = "计费项 code（1=输入（缓存未命中） 2=输出 3=输入（缓存命中） 4=缓存写 "
                    + "5=思考（只记参考数，不出现） 6=按张 7=网页搜索）；billingItemName 中文名随行",
                    example = "1")
            Integer billingItem,
            String billingItemName,
            @Schema(description = "计量单位（token／张／次）", example = "token")
            String meteringUnit,
            Integer band,
            String bandName,
            @Schema(type = "integer", format = "int64",
                    description = "该计费项窗口内无价用量（只计无价分量；单位随 meteringUnit）",
                    example = "700")
            BigInteger quantity
    ) {
    }

    /** 分模型聚合项。 */
    public record ModelUsage(String provider, String model, AiplatformTokenUsageResponse tokens) {
    }

    /** 分智能体聚合项（agentKind 原值 + agentKindName 中文名，辅助标记为 null）。 */
    public record AgentKindUsage(String agentKind, String agentKindName, AiplatformTokenUsageResponse tokens) {
    }
}
