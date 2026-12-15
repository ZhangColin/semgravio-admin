package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigDecimal;

/**
 * aiplatform 单账号低余额阈值修改命令体的 wire 镜像——与 aiplatform
 * {@code ProviderBalanceThresholdCommand}（#723）字段同构：单字段 {@code threshold}。
 * BigDecimal → JSON 明文小数（cartisan-web 全局 WRITE_BIGDECIMAL_AS_PLAIN）；阈值须
 * 大于 0（400 PRJ_107）与入库两位小数归 provider；操作者头由框架自动透传（缺头 400
 * PRJ_034）。
 *
 * @param threshold 低余额提醒阈值（元，须大于 0）
 */
public record AiplatformProviderAccountBalanceThresholdWireRequest(
        BigDecimal threshold
) {
}
