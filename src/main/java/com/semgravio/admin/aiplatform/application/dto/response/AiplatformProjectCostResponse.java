package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 项目成本清单行响应（BFF 北向出口）——逐字镜像 aiplatform {@code BackofficeProjectCostResponse}
 * （issue #67）：窗口内该项目的总量 + 平台成本（币种分桶）+ 全未配价标注 + 成本观测切片桶。
 *
 * <p>排序服务端定死成本降序（全未配价项目排后且 allUnpriced=true、同序按 projectId 升序稳定）；
 * 用量驱动：无用量项目不出现在清单（空窗＝空清单）。{@code projectId} 为计量 subject 原值
 * （已删项目的历史花费照列——成本观测不抹历史；项目名归 admin 侧按 id 互查）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformProjectCostResponse(

        /** 项目标识（计量 subject 原值回显，TSID 十进制串） */
        String projectId,

        /** 项目名（按 subject 回查项目档案；项目缺档或非数值 subject 为 null，不报错） */
        @Schema(description = "项目名（按 subject 回查项目档案；项目缺档或非数值 subject 为 null，不报错）",
                example = "宠物诊所系统")
        String projectName,

        /** 总量（五档分列） */
        AiplatformTokenUsageResponse total,

        /** 平台成本（币种分桶；含按张/按次计费项成本同桶混算；全未配价时空 Map——不伪装 0） */
        @Schema(description = "平台成本（币种分桶直读不折算：键 = ISO 4217 币种码、值 = 金额；"
                + "token 与按张/按次计费项成本同桶混算不单列；"
                + "全未配价时为空对象，成本标量缺失不伪装 0——allUnpriced 同行为 true）",
                example = "{\"USD\": 12.34}")
        Map<String, BigDecimal> cost,

        /** 全未配价标注（有用量但无任何已配价分量——true 时成本不完整） */
        boolean allUnpriced,

        /** 成本观测切片桶（#536：1=获客成本 2=用户费用——按付费状态翻转时点对事件时间戳分桶，
         * 未翻转项目全量获客成本桶〔该桶 cost 与行 cost 同源相等〕；按用量产生、没用量的桶不出现） */
        @Schema(description = "行内成本观测切片桶（1=获客成本 2=用户费用——按付费状态翻转时点对事件"
                + "时间戳分桶，翻转前＝获客成本、翻转后＝用户费用；未翻转项目全量获客成本桶〔该桶 cost"
                + " 与行 cost 同源相等〕；按用量产生，窗口内没用量的桶不出现、不伪装 0）")
        List<AiplatformCostOverviewResponse.BucketCost> byBucket
) {
}
