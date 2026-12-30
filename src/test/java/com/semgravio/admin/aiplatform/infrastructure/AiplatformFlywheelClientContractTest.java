package com.semgravio.admin.aiplatform.infrastructure;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformFlywheelStatsResponse;

/**
 * aiplatform 飞轮域（飞轮三个数统计）的 wire 契约测试（issue #145，#137 阶段 8——
 * 镜像 provider aiplatform #643／ADR-0058）。
 *
 * <p>契约事实（2026-12-01 对照运行实例 {@code http://localhost:8888/v3/api-docs} 与 aiplatform
 * 源码 {@code BackofficeFlywheelController} / {@code BackofficeFlywheelStatsResponse} 核实）：</p>
 * <ul>
 *   <li>单端点 {@code GET /api/backoffice/flywheel-stats} 包 {@code ApiResponse<T>} 信封，
 *       data 为自定义分页对象 {@code BackofficeFlywheelStatsResponse{items,total,page,size,summary}}
 *       ——<strong>非</strong> cartisan {@code PageResponse}（多 summary 段）；{@code total} 为
 *       primitive long，但 cartisan-web 的 JacksonConfiguration 对 {@code Long.class} 与
 *       {@code Long.TYPE} 均注册 ToStringSerializer——provider 出参为 JSON string，与知识
 *       命中留痕的 PageResponse total（Long→JSON string）同口径。</li>
 *   <li>行七件：projectId（TSID 十进制串）/projectName（项目名快照——取最新提炼记录，无记录
 *       回落当前项目名）/modificationRounds（修改轮数＝用户面版本 v2、v3……条数）/missedRounds
 *       （没做对轮数——同一轮多条只算一轮）/hitCount（含命中条目的留痕条数）/latestHitAt
 *       （从未命中为 null）/hasHit（检索成功但 0 条与降级都算无命中）——int/boolean 全
 *       primitive（JSON 数字/布尔）。</li>
 *   <li>summary 六件：有命中／无命中两组项目数＋两组平均修改轮数、平均没做对轮数（double
 *       JSON 数字）——<strong>全量项目口径，不随分页变化</strong>；组内零项目平均值为 0。</li>
 *   <li>行序服务端定死＝项目 id 倒序；page 1 基（缺省 1）、size 缺省 20（上界 100），clamp
 *       归 provider、回显 provider 回报值；空数据返回零值，不报错。只读不写表；sort 参数
 *       （cartisan Pagination 组件）不镜像——排序服务端定死不开放（房规）。</li>
 *   <li>错误：400 BAD_REQUEST（框架信封——page/size 非数值在 provider 侧 BindException 400
 *       field-error 信封；北向绑定层先行 404，见 RBAC 缝）原样透传不映射。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire 反序列化
 * ——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP
 * 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformFlywheelClientContractTest {

    /**
     * aiplatform GET /api/backoffice/flywheel-stats 的真实成功响应形状：两项目行（首行有命中
     * ——latestHitAt 有值 hasHit=true；次行无命中——latestHitAt 如实 null、hasHit=false，
     * 没有版本或没有提炼记录的项目三个数返回 0）＋ summary 两组（各组项目数＋双平均，
     * double JSON 数字）。total 为 primitive long——cartisan-web 对 Long/long 均注册
     * ToStringSerializer，出 JSON string（与 PageResponse total 同口径）。
     */
    private static final String FLYWHEEL_STATS_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [
                  {
                    "projectId": "3829492007654321",
                    "projectName": "智慧园区一期",
                    "modificationRounds": 3,
                    "missedRounds": 1,
                    "hitCount": 2,
                    "latestHitAt": "2026-11-20T08:30:00Z",
                    "hasHit": true
                  },
                  {
                    "projectId": "3829492005555444",
                    "projectName": "旧商城重构",
                    "modificationRounds": 0,
                    "missedRounds": 0,
                    "hitCount": 0,
                    "latestHitAt": null,
                    "hasHit": false
                  }
                ],
                "total": "2",
                "page": 1,
                "size": 20,
                "summary": {
                  "withHitProjectCount": 1,
                  "withoutHitProjectCount": 1,
                  "withHitAverageModificationRounds": 3.0,
                  "withHitAverageMissedRounds": 1.0,
                  "withoutHitAverageModificationRounds": 0.0,
                  "withoutHitAverageMissedRounds": 0.0
                }
              },
              "requestId": "req-f1yw",
              "errors": null
            }
            """;

    /** 空数据返回零值（provider 口径：不报错）——空 items、total 0、summary 六件全零。 */
    private static final String EMPTY_STATS_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [],
                "total": "0",
                "page": 1,
                "size": 20,
                "summary": {
                  "withHitProjectCount": 0,
                  "withoutHitProjectCount": 0,
                  "withHitAverageModificationRounds": 0.0,
                  "withHitAverageMissedRounds": 0.0,
                  "withoutHitAverageModificationRounds": 0.0,
                  "withoutHitAverageMissedRounds": 0.0
                }
              },
              "requestId": "req-f1ye",
              "errors": null
            }
            """;

    /**
     * provider 框架 400 信封（cartisan-web BindException 口径——page/size 非数值绑定失败）：
     * code=400 + message="Parameter validation failed" + errors 字段级清单。
     */
    private static final String BAD_REQUEST_ENVELOPE = """
            {
              "code": 400,
              "message": "Parameter validation failed",
              "data": null,
              "requestId": "req-f1yb",
              "errors": [
                { "field": "page", "message": "Failed to convert value", "errorCode": "typeMismatch" }
              ]
            }
            """;

    // ========== 飞轮三个数统计（按项目分页＋分组汇总）==========

    @Test
    void given_pageAndSize_when_getStats_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.flywheelAppServiceWithStubTransport(
                FLYWHEEL_STATS_ENVELOPE, wireUrl);

        appService.getStats(null, 1, 20);

        // page 1-based 直传零换算（同成本/单价表）；sort 参数不镜像（排序服务端定死不开放）；
        // keyword 缺省不出站
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/flywheel-stats?page=1&size=20");
    }

    @Test
    void given_keyword_when_getStats_then_keywordAppendedForProjectNameMatch() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.flywheelAppServiceWithStubTransport(
                FLYWHEEL_STATS_ENVELOPE, wireUrl);

        appService.getStats("park", 2, 50);

        // #755 平台最终契约：keyword 项目名包含匹配（total/summary 按筛选后项目口径——provider 裁决）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/flywheel-stats?page=2&size=50&keyword=park");
    }

    @Test
    void given_statsEnvelope_when_getStats_then_rowsAndSummaryBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.flywheelAppServiceWithStubTransport(
                FLYWHEEL_STATS_ENVELOPE, wireUrl);

        AiplatformFlywheelStatsResponse stats = appService.getStats(null, 1, 20);

        // 分页三件回显 provider 回报值（total JSON string——ToStringSerializer 口径反序列化回 long）
        assertThat(stats.total()).isEqualTo(2L);
        assertThat(stats.page()).isEqualTo(1);
        assertThat(stats.size()).isEqualTo(20);

        // 首行：有命中项目——三个数 + 命中两件（latestHitAt Instant 带 Z 解析、hasHit=true）
        var hitRow = stats.items().get(0);
        assertThat(hitRow.projectId()).isEqualTo("3829492007654321");
        assertThat(hitRow.projectName()).isEqualTo("智慧园区一期");
        assertThat(hitRow.modificationRounds()).isEqualTo(3);
        assertThat(hitRow.missedRounds()).isEqualTo(1);
        assertThat(hitRow.hitCount()).isEqualTo(2);
        assertThat(hitRow.latestHitAt()).isEqualTo("2026-11-20T08:30:00Z");
        assertThat(hitRow.hasHit()).isTrue();

        // 次行：无命中项目——latestHitAt 如实 null（从未命中）、hasHit=false、三个数 0
        // （没有版本或没有提炼记录的项目返回 0，不报错）
        var noHitRow = stats.items().get(1);
        assertThat(noHitRow.projectId()).isEqualTo("3829492005555444");
        assertThat(noHitRow.modificationRounds()).isZero();
        assertThat(noHitRow.missedRounds()).isZero();
        assertThat(noHitRow.hitCount()).isZero();
        assertThat(noHitRow.latestHitAt()).isNull();
        assertThat(noHitRow.hasHit()).isFalse();

        // summary 六件：有命中／无命中两组项目数＋两组平均（double——全量口径不随分页变化）
        var summary = stats.summary();
        assertThat(summary.withHitProjectCount()).isEqualTo(1);
        assertThat(summary.withoutHitProjectCount()).isEqualTo(1);
        assertThat(summary.withHitAverageModificationRounds()).isEqualTo(3.0);
        assertThat(summary.withHitAverageMissedRounds()).isEqualTo(1.0);
        assertThat(summary.withoutHitAverageModificationRounds()).isEqualTo(0.0);
        assertThat(summary.withoutHitAverageMissedRounds()).isEqualTo(0.0);
    }

    @Test
    void given_emptyStatsEnvelope_when_getStats_then_zeroValuesBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.flywheelAppServiceWithStubTransport(
                EMPTY_STATS_ENVELOPE, wireUrl);

        AiplatformFlywheelStatsResponse stats = appService.getStats(null, 1, 20);

        // 空数据返回零值（不报错）：空 items、total 0、summary 六件全零（组内零项目平均值为 0）
        assertThat(stats.items()).isEmpty();
        assertThat(stats.total()).isZero();
        assertThat(stats.summary().withHitProjectCount()).isZero();
        assertThat(stats.summary().withoutHitProjectCount()).isZero();
        assertThat(stats.summary().withHitAverageModificationRounds()).isZero();
        assertThat(stats.summary().withoutHitAverageMissedRounds()).isZero();
    }

    // ========== 错误透传（框架 400 信封，不映射）==========

    @Test
    void given_badRequestEnvelope_when_getStats_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.flywheelAppServiceWithErrorTransport(
                400, BAD_REQUEST_ENVELOPE, wireUrl);

        // 忠实透传（spec #62）：HTTP 400 + code=400 + provider message 原样（不映射）
        assertThatThrownBy(() -> appService.getStats(null, 1, 20))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(400);
                    assertThat(upstream.getMessage()).isEqualTo("Parameter validation failed");
                });
    }
}
