package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigDecimal;

/**
 * aiplatform 计费运营参数调整命令体的 wire 镜像——与 aiplatform {@code AdjustParamCommand}（#535）
 * 字段同构：{@code {value}} 单字段。值须为正数 BILL_016 归 provider 聚合守卫。
 *
 * <p>出站序列化口径：value BigDecimal → JSON 明文小数（cartisan-web 全局 WRITE_BIGDECIMAL_AS_PLAIN
 * 已启用，不落科学计数——同单价改价 unitPrice）；null 照常序列化在场（缺省由 provider 判 BILL_016），
 * BFF 不代填。</p>
 *
 * @param value 参数值（正数——BILL_016）
 */
public record AiplatformBillingAdjustParamWireRequest(
        BigDecimal value
) {
}
