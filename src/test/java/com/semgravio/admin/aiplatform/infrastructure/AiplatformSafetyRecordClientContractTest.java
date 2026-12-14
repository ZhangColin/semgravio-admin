package com.semgravio.admin.aiplatform.infrastructure;

import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformSafetyRecordWeeklyCountResponse;

/**
 * aiplatform 审核记录计数（safety-records）wire 契约测试（issue #157，父 spec #149 阶段 8，
 * 镜像 aiplatform #715；字段级口径＝运行实例 swagger {@code /v3/api-docs} 2026-12-15 实读
 * {@code BackofficeSafetyRecordController} / {@code BackofficeSafetyRecordWeeklyCountResponse}）。
 *
 * <p>契约事实：</p>
 * <ul>
 *   <li>单端点 {@code GET /api/backoffice/safety-records/weekly-counts}——四类审核记录按周一起始
 *       的 UTC 周与类型计数（1=用户的话被挡下、2=回答或图片被拦、3=超限后不带审核重发、
 *       4=供应商不支持所以没审核），按周倒序、同周按类型升序；无数据返回空数组。</li>
 *   <li>查询参数（均可缺省）：{@code type}（数字 1–4）、{@code from}、{@code to}（ISO-8601
 *       Instant，UTC 带 Z，半开区间 {@code [from, to)}）——null 肢不出站，参数名与平台逐字镜像。</li>
 *   <li>响应行三件：{@code type}（数字 1–4）/ {@code weekStart}（「YYYY-MM-DD」，UTC 周一起始日）/
 *       {@code count}（int64 JSON number——BigInteger 承接保持数字型别，避免全局
 *       Long→ToStringSerializer 出字符串）。</li>
 *   <li>错误信封原样透传（400 BAD_REQUEST / 404 NOT_FOUND，框架统一信封不映射）。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}，经 {@link AiplatformWireTestSupport}
 * 子类化 {@code OpenApiClient} 仅替换 HTTP 传输，真实 {@code TypeReference} 反序列化 + 真实
 * AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformSafetyRecordClientContractTest {

    private static final String WIRE_PATH =
            "http://stub-aiplatform/api/backoffice/safety-records/weekly-counts";

    /**
     * aiplatform GET /api/backoffice/safety-records/weekly-counts 的真实成功响应形状：
     * 三行——两周两类型与一周一类型，按周倒序、同周按类型升序；count 为 int64 JSON number
     * （含超 int32 的大计数）。data 为裸 List。
     */
    private static final String WEEKLY_COUNTS_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "type": 1,
                  "weekStart": "2026-12-07",
                  "count": 42
                },
                {
                  "type": 3,
                  "weekStart": "2026-12-07",
                  "count": 7
                },
                {
                  "type": 2,
                  "weekStart": "2026-11-30",
                  "count": 5000000000
                }
              ],
              "requestId": "req-sr1a2b",
              "errors": null
            }
            """;

    /** 无数据＝空数组（不是错误）。 */
    private static final String EMPTY_WEEKLY_COUNTS_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [],
              "requestId": "req-sr3c4d",
              "errors": null
            }
            """;

    /** provider 框架 400 信封（绑定失败——type/from/to 参数校验）。 */
    private static final String BAD_REQUEST_ENVELOPE = """
            {
              "code": 400,
              "message": "Parameter validation failed",
              "data": null,
              "requestId": "req-srb",
              "errors": [
                { "field": "type", "message": "Failed to convert value", "errorCode": "typeMismatch" }
              ]
            }
            """;

    /** provider 框架 404 信封（资源不存在——NOT_FOUND）。 */
    private static final String NOT_FOUND_ENVELOPE = """
            {
              "code": 404,
              "message": "Resource not found",
              "data": null,
              "requestId": "req-srn",
              "errors": null
            }
            """;

    // ========== 默认全缺省：URL 无查询串 ==========

    @Test
    void given_allParamsNull_when_weeklyCounts_then_wireUrlHasNoQueryString() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.safetyRecordAppServiceWithStubTransport(
                WEEKLY_COUNTS_ENVELOPE, wireUrl);

        appService.weeklyCounts(null, null, null);

        assertThat(wireUrl[0]).isEqualTo(WIRE_PATH);
    }

    // ========== 查询参数出站映射（type/from/to 逐字段，null 肢不携带）==========

    @Test
    void given_allFilters_when_weeklyCounts_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.safetyRecordAppServiceWithStubTransport(
                WEEKLY_COUNTS_ENVELOPE, wireUrl);

        appService.weeklyCounts(2, Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-12-01T00:00:00Z"));

        // ':' URL 编码为 %3A——与 provider 签名侧 raw query string 同形入签；参数名 type/from/to 逐字镜像
        assertThat(wireUrl[0]).isEqualTo(WIRE_PATH
                + "?type=2"
                + "&from=2026-11-01T00%3A00%3A00Z"
                + "&to=2026-12-01T00%3A00%3A00Z");
    }

    @Test
    void given_onlyType_when_weeklyCounts_then_onlyTypeCarried() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.safetyRecordAppServiceWithStubTransport(
                WEEKLY_COUNTS_ENVELOPE, wireUrl);

        appService.weeklyCounts(4, null, null);

        assertThat(wireUrl[0]).isEqualTo(WIRE_PATH + "?type=4");
    }

    @Test
    void given_onlyFromAndTo_when_weeklyCounts_then_typeOmittedAndWindowCarried() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.safetyRecordAppServiceWithStubTransport(
                WEEKLY_COUNTS_ENVELOPE, wireUrl);

        appService.weeklyCounts(null, Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-12-01T00:00:00Z"));

        assertThat(wireUrl[0]).isEqualTo(WIRE_PATH
                + "?from=2026-11-01T00%3A00%3A00Z"
                + "&to=2026-12-01T00%3A00%3A00Z");
    }

    @Test
    void given_InstantWithMillis_when_weeklyCounts_then_isoInstantCarriedAsIs() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.safetyRecordAppServiceWithStubTransport(
                WEEKLY_COUNTS_ENVELOPE, wireUrl);

        appService.weeklyCounts(1, Instant.parse("2026-11-01T08:30:15.500Z"), null);

        // Instant.toString() 默认分支：ISO_INSTANT 确定形（非零毫秒如实携带）
        assertThat(wireUrl[0]).isEqualTo(WIRE_PATH + "?type=1&from=2026-11-01T08%3A30%3A15.500Z");
    }

    // ========== 响应反序列化与映射（type/weekStart/count，顺序原样）==========

    @Test
    void given_weeklyCountsEnvelope_when_weeklyCounts_then_rowsMappedInProviderOrder() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.safetyRecordAppServiceWithStubTransport(
                WEEKLY_COUNTS_ENVELOPE, wireUrl);

        var rows = appService.weeklyCounts(null, null, null);

        // 三行按 provider 序（周倒序、同周类型升序）原样透传——BFF 零重排
        assertThat(rows).hasSize(3);

        AiplatformSafetyRecordWeeklyCountResponse first = rows.get(0);
        assertThat(first.type()).isEqualTo(1);
        assertThat(first.weekStart()).isEqualTo(LocalDate.parse("2026-12-07"));
        assertThat(first.count()).isEqualTo(BigInteger.valueOf(42));

        AiplatformSafetyRecordWeeklyCountResponse second = rows.get(1);
        assertThat(second.type()).isEqualTo(3);
        assertThat(second.weekStart()).isEqualTo(LocalDate.parse("2026-12-07"));
        assertThat(second.count()).isEqualTo(BigInteger.valueOf(7));

        // int64 JSON number 大计数（超 int32）不失真
        AiplatformSafetyRecordWeeklyCountResponse third = rows.get(2);
        assertThat(third.type()).isEqualTo(2);
        assertThat(third.weekStart()).isEqualTo(LocalDate.parse("2026-11-30"));
        assertThat(third.count()).isEqualTo(BigInteger.valueOf(5000000000L));
    }

    @Test
    void given_emptyEnvelope_when_weeklyCounts_then_emptyListBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.safetyRecordAppServiceWithStubTransport(
                EMPTY_WEEKLY_COUNTS_ENVELOPE, wireUrl);

        var rows = appService.weeklyCounts(1, null, null);

        assertThat(rows).isEmpty();
    }

    // ========== 错误信封原样透传（不映射）==========

    @Test
    void given_badRequestEnvelope_when_weeklyCounts_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.safetyRecordAppServiceWithErrorTransport(
                400, BAD_REQUEST_ENVELOPE, wireUrl);

        assertThatThrownBy(() -> appService.weeklyCounts(9, null, null))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(400);
                    assertThat(upstream.getMessage()).isEqualTo("Parameter validation failed");
                });
    }

    @Test
    void given_notFoundEnvelope_when_weeklyCounts_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.safetyRecordAppServiceWithErrorTransport(
                404, NOT_FOUND_ENVELOPE, wireUrl);

        assertThatThrownBy(() -> appService.weeklyCounts(null, null, null))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(404);
                    assertThat(upstream.getMessage()).isEqualTo("Resource not found");
                });
    }
}
