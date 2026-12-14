package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigInteger;
import java.time.Instant;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * unpriced 全局警示响应（BFF 北向出口）——逐字镜像 aiplatform {@code BackofficeUnpricedUsageResponse}
 * （issue #67；#710 按计费项列——issue #153 追平）：窗口回显 + 未配价计费项清单（用量驱动）。
 *
 * <p>据此发现漏配价并及时补价（补价只影响此后事件，历史成本不漂移）；窗口内无未配价用量时
 * {@code items} 为空清单，不是错误。</p>
 *
 * @since 0.1.0
 */
public record AiplatformUnpricedUsageResponse(

        /** 窗口起点（含；原样回显） */
        Instant from,

        /** 窗口终点（不含；原样回显） */
        Instant to,

        /** 未配价计费项清单（provider/model/计费项码序；quantity 只计无价分量） */
        List<UnpricedTier> items
) {

    /** 未配价计费项（#710 新形）：billingItem Integer code + billingItemName 随附，
     * meteringUnit＝token／张／次，quantity＝无价数量（只计无价分量，单位随计量单位、跨单位
     * 不合计；int64 JSON number——BigInteger 承接保持数字型别，避免 Long→ToStringSerializer）；
     * band/bandName 随附 #499（1=峰 2=谷，null＝不区分时段——按张/按次项不受带影响；峰行有谷
     * 行无时谷段分量按 band=2 单列进缺价面，不伪装 0）。 */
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
}
