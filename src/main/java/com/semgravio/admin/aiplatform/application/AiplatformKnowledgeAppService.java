package com.semgravio.admin.aiplatform.application;

import java.util.List;

import com.semgravio.admin.aiplatform.application.dto.query.AiplatformKnowledgeRetrievalQuery;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformKnowledgeRetrievalResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformVectorHealthResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKnowledgeRetrievalListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKnowledgeRetrievalWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformVectorHealthWireResponse;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import com.cartisan.web.response.PageResponse;
import org.springframework.stereotype.Service;

/**
 * aiplatform 知识观测域 BFF 应用服务——命中留痕清单＋向量服务健康两读口（同域同观测性质
 * 共用一码 {@code knowledge:read}），issue #145（#137 阶段 8，镜像 provider #639）。
 *
 * <p>admin 作为 BFF：调接口 + DTO 转换，不持业务逻辑、不持留痕数据（检索留痕与探活归
 * aiplatform）。下游错误已由 {@link AiplatformClient} 统一翻译为
 * {@link AiplatformUpstreamException}（provider 信封原样透传，spec #62 定稿），本层不再
 * try/catch。两读口纯读——无操作者透传。</p>
 *
 * <p>过滤（issue #145）：projectId/from/to 两维可组合、均可缺省（缺省＝全量）——from/to 为
 * 检索时间<strong>闭区间</strong>（区别于成本域半开 [from, to) 且北向必填），null 肢不出站。
 * 分页（平台分页统一决议目标态）：北向请求 page <strong>1-based</strong>，出站直传零换算；
 * 回显取 provider 回报的 page/size 原值（含 clamp 后的值），BFF 不重复夹取；行序服务端
 * 定死＝检索时间倒序（id 倒序稳定，sort 参数不镜像）。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformKnowledgeAppService {

    private final AiplatformClient aiplatformClient;

    public AiplatformKnowledgeAppService(AiplatformClient aiplatformClient) {
        this.aiplatformClient = aiplatformClient;
    }

    /**
     * 命中留痕清单（透传 aiplatform，检索时间倒序分页）——每次主智能体开场检索一条：
     * 项目／时间／命中条目（类别、来源项目展示名、标题、片段）／是否降级。检索成功但 0 条
     * 也记（hits 空、degraded=false）；降级行 degraded=true——「真没有」与「服务挂了」
     * 可区分。projectId 查无＝空清单 200。
     */
    public PageResponse<AiplatformKnowledgeRetrievalResponse> listRetrievals(
            AiplatformKnowledgeRetrievalQuery query, int page, int size) {
        PageResponse<AiplatformKnowledgeRetrievalWireResponse> wirePage =
                aiplatformClient.listKnowledgeRetrievals(toFilter(query), page, size);
        List<AiplatformKnowledgeRetrievalResponse> items = wirePage.items().stream()
                .map(AiplatformKnowledgeAppService::toRetrieval)
                .toList();
        // 回显 provider 的 page/size 原值（1-based，含 clamp 后值）——不是北向入参回声
        return new PageResponse<>(items, wirePage.total(), wirePage.page(), wirePage.size());
    }

    /**
     * 向量服务健康探活（透传 aiplatform，当次结果）——available/checkedAt/elapsedMs 三件；
     * 探活失败只报不可用（available=false 照常 200），不影响检索或入库。
     */
    public AiplatformVectorHealthResponse getVectorHealth() {
        return toHealth(aiplatformClient.getVectorHealth());
    }

    private static AiplatformKnowledgeRetrievalListWireRequest toFilter(
            AiplatformKnowledgeRetrievalQuery query) {
        return new AiplatformKnowledgeRetrievalListWireRequest(query.projectId(), query.from(), query.to());
    }

    private static AiplatformKnowledgeRetrievalResponse toRetrieval(
            AiplatformKnowledgeRetrievalWireResponse wire) {
        return new AiplatformKnowledgeRetrievalResponse(
                wire.id(), wire.projectId(), wire.projectName(), wire.recordedAt(), wire.degraded(),
                wire.hits() == null ? null : wire.hits().stream()
                        .map(AiplatformKnowledgeAppService::toHitItem).toList());
    }

    private static AiplatformKnowledgeRetrievalResponse.HitItem toHitItem(
            AiplatformKnowledgeRetrievalWireResponse.HitItem wire) {
        return new AiplatformKnowledgeRetrievalResponse.HitItem(
                wire.kind(), wire.sourceProjectName(), wire.title(), wire.chunk());
    }

    private static AiplatformVectorHealthResponse toHealth(AiplatformVectorHealthWireResponse wire) {
        return new AiplatformVectorHealthResponse(wire.available(), wire.checkedAt(), wire.elapsedMs());
    }
}
