package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 余额池清单行的 wire 镜像——与 aiplatform {@code BackofficeBillingPoolResponse}
 * （#750，GET /api/backoffice/billing/pools）字段同构：账户池填账户字段、项目池填项目字段
 * （互斥，另一侧为 null）；余额可为负。
 *
 * @param poolId      余额池 id（TSID 十进制字符串）
 * @param kind        池种类码（1=账户池 2=项目池）
 * @param kindName    池种类中文名（账户池／项目池）
 * @param accountId   归属账号 id（仅账户池有值；项目池为 null）
 * @param accountName 归属账号显示名（仅账户池有值；账号缺档为 null）
 * @param projectId   归属项目 id（仅项目池有值；账户池为 null）
 * @param projectName 归属项目名（仅项目池有值；项目缺档为 null）
 * @param balance     余额（分，可为负）
 * @param currency    币种（ISO 4217，v1 恒 CNY）
 */
public record AiplatformBillingPoolWireResponse(
        String poolId,
        Integer kind,
        String kindName,
        String accountId,
        String accountName,
        String projectId,
        String projectName,
        Long balance,
        String currency
) {
}
