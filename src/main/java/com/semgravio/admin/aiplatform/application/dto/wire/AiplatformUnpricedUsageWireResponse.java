package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigInteger;
import java.time.Instant;
import java.util.List;

/**
 * aiplatform unpriced 全局警示的 wire 镜像——与 aiplatform {@code BackofficeUnpricedUsageResponse}
 * （#161 成本运营；#710 按计费项列——issue #153 追平，用量驱动）字段同构：窗口回显 + 未配价
 * 计费项清单。
 *
 * <p>窗口内有用量且事件时点无生效单价的 (provider, model, 计费项, 带) 逐项列出——
 * {@code quantity} 只累计无价分量（同计费项部分有价部分无价时只计无价部分），单位随
 * {@code meteringUnit}（token／张／次），跨单位不合计数量。静态配价缺口不做：已配价计费项
 * 与无用量计费项不出现；思考参考数不出现；窗口内无未配价用量时 {@code items} 为空清单，
 * 不是错误。</p>
 *
 * @param from  窗口起点（含；原样回显）
 * @param to    窗口终点（不含；原样回显）
 * @param items 未配价计费项清单（provider/model/计费项码序）
 */
public record AiplatformUnpricedUsageWireResponse(
        Instant from,
        Instant to,
        List<UnpricedTier> items
) {

    /**
     * 未配价计费项（#710：billingItem 为 Integer code + billingItemName 随附，
     * meteringUnit＝token／张／次；quantity 只计无价分量，单位随计量单位、跨单位不合计；
     * BigInteger 承接保持 JSON number 型别）；band/bandName 随附 #499（ADR-0044 读时归段）：
     * 事件时点归带，1=峰 2=谷，{@code null}＝不区分时段——通道无生效规则行/按张、按次项不受
     * 带影响；峰行有谷行无时谷段分量按 band=2 单列进缺价面——不伪装 0、不阻断聚合。
     */
    public record UnpricedTier(
            String provider,
            String model,
            Integer billingItem,
            String billingItemName,
            String meteringUnit,
            Integer band,
            String bandName,
            BigInteger quantity
    ) {
    }
}
