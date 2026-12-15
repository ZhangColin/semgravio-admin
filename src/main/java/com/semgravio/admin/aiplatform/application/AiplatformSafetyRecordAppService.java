package com.semgravio.admin.aiplatform.application;

import java.time.Instant;
import java.util.List;

import com.semgravio.admin.aiplatform.application.dto.response.AiplatformSafetyRecordWeeklyCountResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSafetyRecordWeeklyCountWireResponse;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import org.springframework.stereotype.Service;

/**
 * aiplatform 审核记录计数域 BFF 应用服务——{@code safety-records} 单读口（issue #157，父 spec
 * #149 阶段 8，镜像 provider #715）：按类型与 UTC 周聚合计数。
 *
 * <p>admin 作为 BFF 忠实透传：{@code type}/{@code from}/{@code to} 查询参数均可缺省、缺省肢
 * 不出站；参数名、缺省与绑定行为逐字镜像平台（type 数字 1–4、from/to ISO-8601 Instant UTC
 * 带 Z 半开区间 {@code [from, to)}），BFF 不额外收紧校验（非法枚举值等由 provider 裁决）。
 * 响应按周倒序、同周按类型升序，行序由 provider 定死、BFF 零重排零缓存；无数据返回空数组。
 * 下游错误已由 {@link AiplatformClient} 统一翻译为 {@link AiplatformUpstreamException}
 * （provider 信封原样透传），本层不再 try/catch。纯读口——无操作者透传。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformSafetyRecordAppService {

    private final AiplatformClient aiplatformClient;

    public AiplatformSafetyRecordAppService(AiplatformClient aiplatformClient) {
        this.aiplatformClient = aiplatformClient;
    }

    /**
     * 审核记录按类型与周聚合计数（透传 aiplatform）——四类审核记录（1=用户的话被挡下、
     * 2=回答或图片被拦、3=超限后不带审核重发、4=供应商不支持所以没审核）按周一起始的 UTC 周
     * 与类型计数，按周倒序、同周按类型升序；无数据返回空数组。type 可缺省（全部类型）；
     * from/to 为半开时间窗 {@code [from, to)}（ISO-8601 Instant，UTC 带 Z），均可缺省。
     */
    public List<AiplatformSafetyRecordWeeklyCountResponse> weeklyCounts(
            Integer type, Instant from, Instant to) {
        return aiplatformClient.getSafetyRecordWeeklyCounts(type, from, to).stream()
                .map(AiplatformSafetyRecordAppService::toWeeklyCount)
                .toList();
    }

    /** wire 计数行 → 北向计数行（type/weekStart/count 三件逐字段直通，list 序即 provider 序）。 */
    private static AiplatformSafetyRecordWeeklyCountResponse toWeeklyCount(
            AiplatformSafetyRecordWeeklyCountWireResponse wire) {
        return new AiplatformSafetyRecordWeeklyCountResponse(
                wire.type(), wire.weekStart(), wire.count());
    }
}
