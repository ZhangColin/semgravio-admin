package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * aiplatform 项目成本清单行的 wire 镜像——与 aiplatform {@code BackofficeProjectCostResponse}
 * （#164 成本运营；#536 增行内 byBucket；#710 计费项改造不改本行字段——issue #153 追平）
 * 字段同构：窗口内该项目的总量 + 平台成本（币种分桶）+ 全未配价标注 + 成本观测切片桶。
 *
 * <p>用量驱动：窗口内无用量的项目不出现在清单；{@code allUnpriced} = 有用量但无任何已配价分量
 * ——清单排后标注（成本标量缺失不伪装 0），明细走单项目下钻端点。{@code byBucket} 行内两桶
 * 互补不重叠、直加即回行 total/cost；未翻转项目全量落获客成本桶（窗口内无翻转后用量时用户
 * 费用桶缺席，不伪装 0）。{@code projectId} = 计量
 * subject 原值（写侧口径 projectId 十进制串，provider 不解释存在性；已删项目的历史花费照列，
 * 项目名等档案信息归 admin 侧按 id 自行互查）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformProjectCostWireResponse(

        /** 项目标识（计量 subject 原值回显，TSID 十进制串） */
        String projectId,

        /** 项目名（按 subject 回查项目档案；项目缺档或非数值 subject 为 null，不报错——#755 加，issue #165） */
        String projectName,

        /** 总量（五档分列） */
        AiplatformTokenUsageWireResponse total,

        /** 平台成本（币种分桶；全未配价时为空 Map） */
        Map<String, BigDecimal> cost,

        /** 全未配价标注（有用量但无任何已配价分量——true 时成本不完整） */
        boolean allUnpriced,

        /** 成本观测切片桶（1=获客成本 2=用户费用；按用量产生、没用量的桶不出现——总览同形项） */
        List<AiplatformCostOverviewWireResponse.BucketCost> byBucket
) {
}
