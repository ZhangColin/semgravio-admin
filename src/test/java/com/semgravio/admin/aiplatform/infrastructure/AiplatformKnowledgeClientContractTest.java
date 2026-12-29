package com.semgravio.admin.aiplatform.infrastructure;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformKnowledgeRetrievalQuery;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformKnowledgeRetrievalResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformVectorHealthResponse;
import com.cartisan.web.response.PageResponse;

/**
 * aiplatform 知识观测域（命中留痕清单＋向量服务健康）的 wire 契约测试（issue #145，
 * #137 阶段 8——镜像 provider aiplatform #639）。
 *
 * <p>契约事实（2026-12-01 对照运行实例 {@code http://localhost:8888/v3/api-docs} 与 aiplatform
 * 源码 {@code BackofficeKnowledgeRetrievalController} / {@code BackofficeKnowledgeHealthController} /
 * {@code BackofficeKnowledgeRetrievalResponse} / {@code BackofficeVectorHealthResponse} 核实）：</p>
 * <ul>
 *   <li>命中留痕 {@code GET /api/backoffice/knowledge-retrievals}：data 为 cartisan
 *       {@code PageResponse{items,total,page,size}}（page 1-based、total 为 Long——JSON string，
 *       cartisan-web 全局 Long→ToStringSerializer；飞轮三个数的 primitive long total 因
 *       Long.TYPE 同注册亦出 JSON string，同口径）。行五件：id/projectId（TSID 十进制串）/recordedAt（检索时间
 *       Instant）/degraded（是否降级——向量服务不可用或检索异常 true，与「真没有」可区分）/
 *       projectName 项目名（#755 加，issue #165——按 projectId 回查项目档案现名，缺档为 null）／
 *       hits 命中条目四件（kind 素材类别原值／sourceProjectName 来源项目展示名／title 标题／
 *       chunk 片段）。检索成功但 0 条也记（hits 空、degraded=false）。</li>
 *   <li>过滤两维可组合、均可缺省（缺省＝全量）：projectId 精确（查无＝空清单 200）＋
 *       from/to 检索时间<strong>闭区间</strong>（含两端，ISO-8601 Instant）——区别于成本域
 *       半开 [from, to) 且北向必填，本域可缺省、null 不出站。排序服务端定死＝检索时间倒序
 *       （id 倒序稳定），sort 参数不镜像。</li>
 *   <li>向量服务健康 {@code GET /api/backoffice/knowledge-health}：data 裸对象三件——
 *       available（当次探活结果）/checkedAt（检查时间 Instant）/elapsedMs（耗时毫秒，
 *       primitive long——cartisan-web 对 Long/long 均注册 ToStringSerializer，JSON string）。
 *       只读；探活失败不影响检索或入库。</li>
 *   <li>错误：400 BAD_REQUEST（框架信封）原样透传不映射。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire 反序列化
 * ——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP
 * 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformKnowledgeClientContractTest {

    private static final Instant FROM = Instant.parse("2026-11-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-11-30T23:59:59Z");

    /**
     * aiplatform GET /api/backoffice/knowledge-retrievals 的真实成功响应形状：两行——首行
     * 两条命中（HitItem 四件：kind 素材类别原值／来源项目展示名／标题／片段）；次行降级行
     * （degraded=true、hits 空——与「检索成功但 0 条」〔degraded=false、hits 空〕可区分，
     * 本 fixture 首行即命中、另以单测钉零命中行）。total 为 Long——JSON string。
     */
    private static final String RETRIEVAL_PAGE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [
                  {
                    "id": "3830001111222233",
                    "projectId": "3829492007654321",
                    "projectName": "智慧园区一期",
                    "recordedAt": "2026-11-20T08:30:00Z",
                    "degraded": false,
                    "hits": [
                      {
                        "kind": "CASE",
                        "sourceProjectName": "智慧园区一期",
                        "title": "门禁对接踩坑",
                        "chunk": "海康门禁 SDK 回调线程不能直写库……"
                      },
                      {
                        "kind": "RULE",
                        "sourceProjectName": "旧商城重构",
                        "title": "订单号生成规则",
                        "chunk": "订单号必须带业务前缀……"
                      }
                    ]
                  },
                  {
                    "id": "3830001111222200",
                    "projectId": "3829492005555444",
                    "projectName": null,
                    "recordedAt": "2026-11-19T02:10:00Z",
                    "degraded": true,
                    "hits": []
                  }
                ],
                "total": "2",
                "page": 1,
                "size": 20
              },
              "requestId": "req-knr1",
              "errors": null
            }
            """;

    /** 检索成功但 0 条也记（#639）：hits 空、degraded=false——与降级行（degraded=true）可区分。 */
    private static final String ZERO_HIT_RETRIEVAL_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [
                  {
                    "id": "3830001111222111",
                    "projectId": "3829492007654321",
                    "projectName": "智慧园区一期",
                    "recordedAt": "2026-11-18T09:00:00Z",
                    "degraded": false,
                    "hits": []
                  }
                ],
                "total": "1",
                "page": 1,
                "size": 20
              },
              "requestId": "req-knr2",
              "errors": null
            }
            """;

    /** projectId 查无＝空清单 200（不是错误）。 */
    private static final String EMPTY_RETRIEVAL_PAGE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": { "items": [], "total": "0", "page": 1, "size": 20 },
              "requestId": "req-knr3",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/knowledge-health 的真实成功响应形状：当次探活三件——
     * available/checkedAt/elapsedMs（primitive long——cartisan-web 对 Long/long 均注册
     * ToStringSerializer，出 JSON string）。
     */
    private static final String VECTOR_HEALTH_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "available": true,
                "checkedAt": "2026-12-01T03:20:10Z",
                "elapsedMs": "17"
              },
              "requestId": "req-knh1",
              "errors": null
            }
            """;

    /** 探活失败只报不可用（不影响检索或入库）——available=false 照常 200。 */
    private static final String VECTOR_UNAVAILABLE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "available": false,
                "checkedAt": "2026-12-01T03:21:00Z",
                "elapsedMs": "2000"
              },
              "requestId": "req-knh2",
              "errors": null
            }
            """;

    /** provider 框架 400 信封（cartisan-web 绑定失败口径）——原样透传不映射。 */
    private static final String BAD_REQUEST_ENVELOPE = """
            {
              "code": 400,
              "message": "Parameter validation failed",
              "data": null,
              "requestId": "req-knrb",
              "errors": [
                { "field": "from", "message": "Failed to convert value", "errorCode": "typeMismatch" }
              ]
            }
            """;

    // ========== 命中留痕清单（按项目/时间过滤，分页）==========

    @Test
    void given_allFiltersAndPage_when_listRetrievals_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.knowledgeAppServiceWithStubTransport(
                RETRIEVAL_PAGE_ENVELOPE, wireUrl);

        appService.listRetrievals(
                new AiplatformKnowledgeRetrievalQuery("3829492007654321", FROM, TO), 1, 20);

        // page 1-based 直传零换算；过滤参数名与 provider 逐字一致（projectId/from/to），
        // Instant 出站 ISO-8601 UTC 带 Z；sort 参数不镜像（排序服务端定死不开放）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/knowledge-retrievals"
                + "?page=1&size=20"
                + "&projectId=3829492007654321"
                + "&from=2026-11-01T00%3A00%3A00Z"
                + "&to=2026-11-30T23%3A59%3A59Z");
    }

    @Test
    void given_noFilters_when_listRetrievals_then_nullFiltersAbsentFromWireUrl() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.knowledgeAppServiceWithStubTransport(
                RETRIEVAL_PAGE_ENVELOPE, wireUrl);

        appService.listRetrievals(new AiplatformKnowledgeRetrievalQuery(null, null, null), 2, 50);

        // 均可缺省（缺省＝全量）——null 过滤肢不出站；page/size 原样直传
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/knowledge-retrievals?page=2&size=50");
    }

    @Test
    void given_retrievalPageEnvelope_when_listRetrievals_then_rowsAndHitsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.knowledgeAppServiceWithStubTransport(
                RETRIEVAL_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformKnowledgeRetrievalResponse> page = appService.listRetrievals(
                new AiplatformKnowledgeRetrievalQuery(null, null, null), 1, 20);

        // 信封正确拆开——KNOWLEDGE_RETRIEVAL_PAGE_TYPEREF 按 ApiResponse<PageResponse<…>>
        // 反序列化；total JSON string → long；分页回显 provider 回报值
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(20);

        // 首行：两条命中——HitItem 四件逐字段（kind 素材类别原值直通零枚举）
        var hitRow = page.items().get(0);
        assertThat(hitRow.id()).isEqualTo("3830001111222233");
        assertThat(hitRow.projectId()).isEqualTo("3829492007654321");
        // #755 平台最终契约：行补 projectName（按 projectId 回查项目档案现名；缺档为 null 不报错）
        assertThat(hitRow.projectName()).isEqualTo("智慧园区一期");
        assertThat(hitRow.recordedAt()).isEqualTo("2026-11-20T08:30:00Z");
        assertThat(hitRow.degraded()).isFalse();
        assertThat(hitRow.hits()).hasSize(2);
        var caseHit = hitRow.hits().get(0);
        assertThat(caseHit.kind()).isEqualTo("CASE");
        assertThat(caseHit.sourceProjectName()).isEqualTo("智慧园区一期");
        assertThat(caseHit.title()).isEqualTo("门禁对接踩坑");
        assertThat(caseHit.chunk()).isEqualTo("海康门禁 SDK 回调线程不能直写库……");
        assertThat(hitRow.hits().get(1).kind()).isEqualTo("RULE");

        // 次行：降级行——degraded=true 与「真没有」可区分；hits 空
        var degradedRow = page.items().get(1);
        assertThat(degradedRow.projectName()).isNull();
        assertThat(degradedRow.degraded()).isTrue();
        assertThat(degradedRow.hits()).isEmpty();
    }

    @Test
    void given_zeroHitEnvelope_when_listRetrievals_then_zeroHitRowDistinguishableFromDegraded() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.knowledgeAppServiceWithStubTransport(
                ZERO_HIT_RETRIEVAL_ENVELOPE, wireUrl);

        PageResponse<AiplatformKnowledgeRetrievalResponse> page = appService.listRetrievals(
                new AiplatformKnowledgeRetrievalQuery(null, null, null), 1, 20);

        // 检索成功但 0 条也记：hits 空 + degraded=false（区别于降级行 degraded=true）
        var row = page.items().get(0);
        assertThat(row.degraded()).isFalse();
        assertThat(row.hits()).isEmpty();
    }

    @Test
    void given_emptyPageEnvelope_when_listRetrievals_then_emptyItemsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.knowledgeAppServiceWithStubTransport(
                EMPTY_RETRIEVAL_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformKnowledgeRetrievalResponse> page = appService.listRetrievals(
                new AiplatformKnowledgeRetrievalQuery("9999999999999999", null, null), 1, 20);

        // projectId 查无＝空清单 200（不是错误）
        assertThat(page.items()).isEmpty();
        assertThat(page.total()).isZero();
    }

    // ========== 向量服务健康探活（当次结果）==========

    @Test
    void given_healthEnvelope_when_getVectorHealth_then_wireUrlAndFieldsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.knowledgeAppServiceWithStubTransport(
                VECTOR_HEALTH_ENVELOPE, wireUrl);

        AiplatformVectorHealthResponse health = appService.getVectorHealth();

        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/knowledge-health");
        assertThat(health.available()).isTrue();
        assertThat(health.checkedAt()).isEqualTo("2026-12-01T03:20:10Z");
        assertThat(health.elapsedMs()).isEqualTo(17L);
    }

    @Test
    void given_unavailableEnvelope_when_getVectorHealth_then_unavailableBoundAsIs() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.knowledgeAppServiceWithStubTransport(
                VECTOR_UNAVAILABLE_ENVELOPE, wireUrl);

        AiplatformVectorHealthResponse health = appService.getVectorHealth();

        // 探活失败只报不可用（不影响检索或入库）——available=false 照常读回，不是错误
        assertThat(health.available()).isFalse();
        assertThat(health.elapsedMs()).isEqualTo(2000L);
    }

    // ========== 错误透传（框架 400 信封，不映射）==========

    @Test
    void given_badRequestEnvelope_when_listRetrievals_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.knowledgeAppServiceWithErrorTransport(
                400, BAD_REQUEST_ENVELOPE, wireUrl);

        assertThatThrownBy(() -> appService.listRetrievals(
                new AiplatformKnowledgeRetrievalQuery(null, FROM, null), 1, 20))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(400);
                    assertThat(upstream.getMessage()).isEqualTo("Parameter validation failed");
                });
    }
}
