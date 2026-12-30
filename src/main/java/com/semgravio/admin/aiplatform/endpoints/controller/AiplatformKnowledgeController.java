package com.semgravio.admin.aiplatform.endpoints.controller;

import java.time.Instant;

import com.semgravio.admin.aiplatform.application.AiplatformKnowledgeAppService;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformKnowledgeRetrievalQuery;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformKnowledgeRetrievalResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformVectorHealthResponse;
import com.semgravio.admin.constants.AdminScopes;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.security.annotation.RequirePermission;
import com.cartisan.web.response.ApiResponse;
import com.cartisan.web.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

/**
 * AI 平台知识观测控制器——BFF 纯观测两读口（命中留痕清单＋向量服务健康探活），issue #145
 * （#137 阶段 8，镜像 provider aiplatform #639）。两读口同域同观测性质，共用一码
 * {@code knowledge:read}——「知识观测」一页（命中留痕＋向量健康状态卡）的读面。
 *
 * <p>北向 {@code /api/admin/aiplatform/knowledge-retrievals} 与
 * {@code /api/admin/aiplatform/knowledge-health} 逐字镜像 aiplatform
 * {@code /api/backoffice/knowledge-retrievals} 与 {@code /api/backoffice/knowledge-health}
 * ——provider 两控制器两顶层路径原形照跟（无统一子域段）；过滤维度（projectId 精确＋
 * from/to 检索时间<strong>闭区间</strong>，均可缺省）、分页基准（page 1-based，缺省 1/20）
 * 与 provider 同形；行序服务端定死＝检索时间倒序（sort 组件不镜像——排序不开放）。错误经
 * {@code AiplatformUpstreamErrorAdvice} 原样透传。</p>
 *
 * <p>权限码（父 spec #137）：读 {@code knowledge:read} 一码（两读口同码）。操作者身份透传
 * 不涉及（纯读口）。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform")
@Validated
@Tag(name = "Admin Aiplatform Knowledge", description = "AI 平台 · 知识观测")
public class AiplatformKnowledgeController {

    private final AiplatformKnowledgeAppService knowledgeAppService;

    public AiplatformKnowledgeController(AiplatformKnowledgeAppService knowledgeAppService) {
        this.knowledgeAppService = knowledgeAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏——spec #62）；本端点仅 provider 侧 400 框架信封（绑定失败）透传。
    @GetMapping("/knowledge-retrievals")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:knowledge:read",
            name = "AI 平台 / 知识观测查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "命中留痕清单（按项目/时间过滤，分页）——透传 aiplatform",
            description = "主智能体开场检索留痕（#639）：每次检索一条（项目、时间、命中条目、"
                    + "是否降级），检索成功但 0 条也记（hits 空、degraded=false）；向量服务不可用"
                    + "或检索异常时 degraded=true——「真没有」与「服务挂了」可区分。两过滤维度"
                    + "可组合、均可缺省（缺省＝全量）：① projectId 项目 id 精确（查无＝空清单 "
                    + "200）；② from/to 检索时间<strong>闭区间</strong>（闭区间含两端，ISO-8601 "
                    + "Instant，如 2026-09-01T00:00:00Z——区别于成本域半开窗口且必填，本域可"
                    + "缺省）。排序服务端定死＝检索时间倒序（id 倒序稳定；sort 参数不镜像——排序"
                    + "不开放）。行字段：项目／项目名 projectName（按 projectId 回查项目档案现名，"
                    + "缺档为 null 不报错）／时间／命中条目（类别、标题、来源项目展示名、片段）"
                    + "／是否降级。page 1 基（缺省 1）、size 缺省 20（provider 上界 100），clamp "
                    + "由 provider 执行、回显 provider 回报值。只读，不写任何表。绑定裁决：非 "
                    + "ISO-8601 Instant 或非整数 page/size 在本服务绑定层 404（框架类型不匹配"
                    + "口径，不到 provider）；provider 侧绑定失败 400 框架信封透传。")
    public ApiResponse<PageResponse<AiplatformKnowledgeRetrievalResponse>> retrievals(
            @RequestParam(required = false) String projectId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(knowledgeAppService.listRetrievals(
                new AiplatformKnowledgeRetrievalQuery(projectId, from, to), page, size));
    }

    @GetMapping("/knowledge-health")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:knowledge:read",
            name = "AI 平台 / 知识观测查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "向量服务健康探活（当次结果）——透传 aiplatform",
            description = "探活本机向量小服务（#639）：走服务已有健康路径、短超时，返回 "
                    + "available 可用／不可用、checkedAt 检查时间、elapsedMs 耗时（JSON string"
                    + "——cartisan-web 对 Long/long 均注册 ToStringSerializer）。探活失败只报不可用（available=false 照常 "
                    + "200），不影响检索或入库——命中留痕为空时可据此区分「真没有」与「服务"
                    + "挂了」。只读，不写任何表。")
    public ApiResponse<AiplatformVectorHealthResponse> health() {
        return ApiResponse.ok(knowledgeAppService.getVectorHealth());
    }
}
