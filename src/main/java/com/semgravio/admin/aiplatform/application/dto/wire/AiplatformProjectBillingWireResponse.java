package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.Instant;

/**
 * aiplatform 项目余额与扣减源只读响应的 wire 镜像——与 aiplatform
 * {@code BackofficeProjectBillingResponse}（#750，GET /api/backoffice/projects/{projectId}/billing）
 * 字段同构：项目余额池（从未入池为 null）、扣减源与定格账户、选定时间、翻转时间与付费状态。
 * 从未入池/未选源各字段为 null 不报错。
 *
 * @param projectId           项目 id（TSID 十进制字符串）
 * @param pool                项目余额池（从未入池为 null）
 * @param deductionSource     扣减源码（1=账户余额 2=项目余额；未选为 null）
 * @param deductionSourceName 扣减源名（账户余额／项目余额；未选为 null）
 * @param sourceAccountId     选「账户余额」时的账户定格 id（未选/项目源为 null）
 * @param sourceAccountName   定格账户显示名（未选/项目源/账号缺档为 null）
 * @param sourceSelectedAt    扣减源选定/最近调整时点（未选为 null）
 * @param flippedAt           付费状态翻转时点（null＝未翻转即试用）
 * @param paid                付费状态（true＝已翻转付费）
 */
public record AiplatformProjectBillingWireResponse(
        String projectId,
        Pool pool,
        Integer deductionSource,
        String deductionSourceName,
        String sourceAccountId,
        String sourceAccountName,
        Instant sourceSelectedAt,
        Instant flippedAt,
        boolean paid
) {

    /**
     * 项目余额池摘要（{@code BackofficeProjectBillingPoolResponse}）：池 id、余额（分，可为负）与币种。
     */
    public record Pool(
            String poolId,
            Long balance,
            String currency
    ) {
    }
}
