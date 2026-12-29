package com.semgravio.admin.aiplatform.infrastructure;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformDistributionResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformErrorSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformRunDailySummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformRunRecordResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformSignalsResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformTimeBreakdownResponse;
import com.cartisan.web.response.PageResponse;

/**
 * aiplatform 生成过程统计域（run-records 六读口）的 wire 契约测试（issue #147——镜像
 * provider #677 逐场与按日汇总＋#682 错误类别与耗时结构＋#683 分位数与失控苗头）。
 *
 * <p>契约事实（2026-12-09 对照 aiplatform 源码 {@code BackofficeRunRecordController} 与
 * 六响应 record（{@code BackofficeRunRecordResponse}／{@code BackofficeRunDailySummaryResponse}／
 * {@code BackofficeErrorSummaryResponse}／{@code BackofficeTimeBreakdownResponse}／
 * {@code BackofficeDistributionResponse}／{@code BackofficeSignalsResponse}）核实）：</p>
 * <ul>
 *   <li>按项目逐场 {@code GET /api/backoffice/run-records/projects/{projectId}}：data 为
 *       cartisan {@code PageResponse{items,total,page,size}}（page 1-based、total Long——JSON
 *       string，cartisan-web 全局 Long→ToStringSerializer）。行七件：runId（字符串）/kind
 *       （int 记录种类编码：5=工作总结 8=失败留账）/kindName/createdAt（服务器本地
 *       LocalDateTime）/ending（载荷顶层原值，老档可缺席 null）/continued（「之后有没有
 *       接着做」位）/stats（每场统计载荷原样 Map——含 #683 runType/platformVersion 与
 *       #682 errorCategories 等新键；#677 之前老档 null 不伪装）。projectId 不解释存在性：
 *       查无＝空清单 200。行序服务端定死＝id 倒序。</li>
 *   <li>五聚合口（daily/errors/time-breakdown/distributions/signals）data 均裸对象：
 *       from/to 回显实际生效窗口（yyyy-MM-dd，闭区间、可缺省＝近 7 天——窗口解析归
 *       provider）；long 字段 JSON string（ToStringSerializer 对 Long/long 均注册）、
 *       int（如 errors rows.projects）JSON number、Double（rate/占比）JSON number、
 *       BigDecimal（费用）明文小数。</li>
 *   <li>筛选参数：daily/time-breakdown/distributions/signals 四口 runType＋version；
 *       errors 另有 projectId（弱引用）＋runKind（记录种类编码——与逐场行内 kind 同值）。
 *       null 肢不出站（缺省解析归 provider）。</li>
 *   <li>老档兼容（呈现别伪装）：#677 前无 stats 场不进聚合；分位空窗＝runs 0＋时长分位
 *       null＋费用空对象；苗头分母 0＝rate null 不伪装 0。</li>
 *   <li>错误：400 BAD_REQUEST（框架信封）原样透传不映射。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire 反序列化
 * ——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP
 * 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformRunRecordClientContractTest {

    private static final LocalDate FROM = LocalDate.parse("2026-12-03");
    private static final LocalDate TO = LocalDate.parse("2026-12-09");

    /**
     * aiplatform GET /api/backoffice/run-records/projects/{projectId} 的真实成功响应形状：
     * 两行——首行 kind=5 工作总结（stats 含 #683 runType/platformVersion 与 #682
     * errorCategories/recoveredByCategory 新键）；次行 #677 之前的老档（stats null、ending
     * null 不伪装）。total 为 Long——JSON string。
     */
    private static final String RUN_RECORD_PAGE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [
                  {
                    "runId": "6750001",
                    "kind": 5,
                    "kindName": "工作总结",
                    "createdAt": "2026-12-08T16:40:12",
                    "ending": "natural",
                    "continued": true,
                    "stats": {
                      "runType": "generate",
                      "platformVersion": "e14b9c02",
                      "durationMs": "1146000",
                      "modelCalls": "42",
                      "handbacks": "1",
                      "repeatReminders": "0",
                      "errorCategories": { "timeout": "2", "file_not_found": "1" },
                      "recoveredByCategory": { "timeout": "2" }
                    }
                  },
                  {
                    "runId": "6740120",
                    "kind": 5,
                    "kindName": "工作总结",
                    "createdAt": "2026-11-02T09:10:00",
                    "ending": null,
                    "continued": null,
                    "stats": null
                  }
                ],
                "total": "2",
                "page": 1,
                "size": 20
              },
              "requestId": "req-rr1",
              "errors": null
            }
            """;

    /** projectId 查无（或无记录）＝空清单 200（不是错误）。 */
    private static final String EMPTY_RUN_RECORD_PAGE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": { "items": [], "total": "0", "page": 1, "size": 20 },
              "requestId": "req-rr2",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/run-records/daily 的真实成功响应形状：两日——首日
     * byEnding 两桶＋费用一币种；次日无费用（cost 空对象不伪装 0）。runs/durationMs 为
     * long——JSON string；byEnding/cost 键值各自成 Map。
     */
    private static final String DAILY_SUMMARY_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "from": "2026-12-03",
                "to": "2026-12-09",
                "days": [
                  {
                    "date": "2026-12-08",
                    "runs": "3",
                    "byEnding": { "natural": "2", "platform_interrupted": "1" },
                    "durationMs": "3600000",
                    "cost": { "USD": 0.012 }
                  },
                  {
                    "date": "2026-12-07",
                    "runs": "1",
                    "byEnding": { "unknown": "1" },
                    "durationMs": "600000",
                    "cost": {}
                  }
                ]
              },
              "requestId": "req-rd1",
              "errors": null
            }
            """;

    /** from 晚于 to＝空窗：days 空数组（不报错、不伪装 0 行）。 */
    private static final String EMPTY_WINDOW_DAYS_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": { "from": "2026-12-09", "to": "2026-12-03", "days": [] },
              "requestId": "req-rd2",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/run-records/errors 的真实成功响应形状：两类别行
     * （count/recovered/wastedMsApprox 为 long——JSON string；projects 为 int——JSON number；
     * byProject 次数降序）＋未归类排前文案两条。
     */
    private static final String ERROR_SUMMARY_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "from": "2026-12-03",
                "to": "2026-12-09",
                "rows": [
                  {
                    "category": "timeout",
                    "count": "40",
                    "projects": 2,
                    "recovered": "29",
                    "wastedMsApprox": "4600000",
                    "byProject": [
                      { "projectId": "9677001", "projectName": "智慧园区一期", "count": "30" },
                      { "projectId": "9677002", "projectName": null, "count": "10" }
                    ]
                  },
                  {
                    "category": "file_not_found",
                    "count": "7",
                    "projects": 1,
                    "recovered": "7",
                    "wastedMsApprox": "0",
                    "byProject": [
                      { "projectId": "9677001", "projectName": "智慧园区一期", "count": "7" }
                    ]
                  }
                ],
                "unclassifiedTopReasons": [
                  { "tool": "bash", "reason": "command not found", "count": "3" },
                  { "tool": "write_file", "reason": "磁盘已满", "count": "1" }
                ]
              },
              "requestId": "req-re1",
              "errors": null
            }
            """;

    /** 没有未归类错误＝unclassifiedTopReasons 空数组（不是 null）。 */
    private static final String NO_UNCLASSIFIED_ERROR_SUMMARY_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "from": "2026-12-03",
                "to": "2026-12-09",
                "rows": [],
                "unclassifiedTopReasons": []
              },
              "requestId": "req-re2",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/run-records/time-breakdown 的真实成功响应形状：四桶
     * 合计＋totalMs（long——JSON string）、proportions（0–1 Double）、commandByAction
     * （毫秒降序）、handbacks。
     */
    private static final String TIME_BREAKDOWN_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "from": "2026-12-03",
                "to": "2026-12-09",
                "runs": "42",
                "modelMs": "1500000",
                "commandMs": "800000",
                "toolMs": "50000",
                "platformMs": "15000",
                "totalMs": "2365000",
                "proportions": { "modelMs": 0.634, "commandMs": 0.338, "toolMs": 0.021, "platformMs": 0.006 },
                "commandByAction": { "install": "500000", "build": "200000", "typecheck": "60000", "other": "40000" },
                "handbacks": "17"
              },
              "requestId": "req-rt1",
              "errors": null
            }
            """;

    /** 四桶合计 0 → proportions 空对象（不伪装 0）。 */
    private static final String ZERO_TOTAL_TIME_BREAKDOWN_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "from": "2026-12-03",
                "to": "2026-12-09",
                "runs": "0",
                "modelMs": "0",
                "commandMs": "0",
                "toolMs": "0",
                "platformMs": "0",
                "totalMs": "0",
                "proportions": {},
                "commandByAction": {},
                "handbacks": "0"
              },
              "requestId": "req-rt2",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/run-records/distributions 的真实成功响应形状：时长
     * 分位对（medianMs/p90Ms long——JSON string）＋费用按币种各算（runs long、median/p90
     * BigDecimal 明文小数）。
     */
    private static final String DISTRIBUTION_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "from": "2026-12-03",
                "to": "2026-12-09",
                "runs": "42",
                "durationMs": { "medianMs": "1146000", "p90Ms": "2750400" },
                "cost": {
                  "USD": { "runs": "12", "median": 0.02, "p90": 0.03 },
                  "CNY": { "runs": "30", "median": 0.15, "p90": 0.22 }
                }
              },
              "requestId": "req-rq1",
              "errors": null
            }
            """;

    /** 空窗＝runs 0＋时长分位 null＋费用空对象（不伪装）。 */
    private static final String EMPTY_WINDOW_DISTRIBUTION_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "from": "2026-12-09",
                "to": "2026-12-03",
                "runs": "0",
                "durationMs": null,
                "cost": {}
              },
              "requestId": "req-rq2",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/run-records/signals 的真实成功响应形状：三信号各携
     * triggered/runs（long——JSON string）/rate（Double 0–1）；todoStuck 分母 0＝rate null
     * 不伪装 0。
     */
    private static final String SIGNALS_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "from": "2026-12-03",
                "to": "2026-12-09",
                "repeatReminders": { "triggered": "7", "runs": "42", "rate": 0.17 },
                "errorStreak": { "triggered": "2", "runs": "42", "rate": 0.05 },
                "todoStuck": { "triggered": "0", "runs": "0", "rate": null }
              },
              "requestId": "req-rs1",
              "errors": null
            }
            """;

    /** provider 框架 400 信封（cartisan-web 绑定失败口径）——原样透传不映射。 */
    private static final String BAD_REQUEST_ENVELOPE = """
            {
              "code": 400,
              "message": "Parameter validation failed",
              "data": null,
              "requestId": "req-rrb",
              "errors": [
                { "field": "from", "message": "Failed to convert value", "errorCode": "typeMismatch" }
              ]
            }
            """;

    // ========== 按项目列出每场记录（id 倒序分页）==========

    @Test
    void given_projectIdAndPage_when_listRunRecords_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                RUN_RECORD_PAGE_ENVELOPE, wireUrl);

        appService.projectRuns(9677001L, 1, 20);

        // page 1-based 直传零换算；路径参数 projectId 原样入径；sort 参数不镜像（行序服务端定死）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/run-records/projects/9677001?page=1&size=20");
    }

    @Test
    void given_runRecordPageEnvelope_when_listRunRecords_then_rowsAndStatsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                RUN_RECORD_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformRunRecordResponse> page = appService.projectRuns(9677001L, 1, 20);

        // 信封正确拆开——RUN_RECORD_PAGE_TYPEREF 按 ApiResponse<PageResponse<…>> 反序列化；
        // total JSON string → long；分页回显 provider 回报值
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(20);

        // 首行 kind=5 工作总结：行七件逐字段——stats 原样透出（含 #683 runType/
        // platformVersion 与 #682 errorCategories 新键），continued=true（选了「继续做完」）
        var closingRow = page.items().get(0);
        assertThat(closingRow.runId()).isEqualTo("6750001");
        assertThat(closingRow.kind()).isEqualTo(5);
        assertThat(closingRow.kindName()).isEqualTo("工作总结");
        assertThat(closingRow.createdAt()).isEqualTo("2026-12-08T16:40:12");
        assertThat(closingRow.ending()).isEqualTo("natural");
        assertThat(closingRow.continued()).isTrue();
        assertThat(closingRow.stats())
                .containsEntry("runType", "generate")
                .containsEntry("platformVersion", "e14b9c02")
                .containsKey("errorCategories")
                .containsKey("recoveredByCategory");

        // 次行 #677 之前的老档：stats null、ending null、continued null——不伪装
        var legacyRow = page.items().get(1);
        assertThat(legacyRow.stats()).isNull();
        assertThat(legacyRow.ending()).isNull();
        assertThat(legacyRow.continued()).isNull();
    }

    @Test
    void given_emptyPageEnvelope_when_listRunRecords_then_emptyItemsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                EMPTY_RUN_RECORD_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformRunRecordResponse> page = appService.projectRuns(9999999L, 1, 20);

        // projectId 查无＝空清单 200（不是错误——不解释存在性）
        assertThat(page.items()).isEmpty();
        assertThat(page.total()).isZero();
    }

    // ========== 按日汇总 ==========

    @Test
    void given_allFilters_when_dailySummary_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                DAILY_SUMMARY_ENVELOPE, wireUrl);

        appService.dailySummary(FROM, TO, "fix", "e14b9c02");

        // 过滤参数名与 provider 逐字一致（from/to/runType/version）；LocalDate 出站 ISO
        // yyyy-MM-dd；null 肢不出站
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/run-records/daily"
                + "?from=2026-12-03&to=2026-12-09&runType=fix&version=e14b9c02");
    }

    @Test
    void given_noFilters_when_dailySummary_then_nullLimbsAbsentFromWireUrl() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                DAILY_SUMMARY_ENVELOPE, wireUrl);

        appService.dailySummary(null, null, null, null);

        // 均可缺省（缺省＝近 7 天，窗口解析归 provider）——null 肢不出站
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/run-records/daily");
    }

    @Test
    void given_dailyEnvelope_when_dailySummary_then_daysBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                DAILY_SUMMARY_ENVELOPE, wireUrl);

        AiplatformRunDailySummaryResponse summary = appService.dailySummary(FROM, TO, null, null);

        // 回执 from/to 回显实际生效窗口
        assertThat(summary.from()).isEqualTo(FROM);
        assertThat(summary.to()).isEqualTo(TO);

        // 首日：byEnding 两桶＋费用一币种（BigDecimal 明文直读不折算）
        var firstDay = summary.days().get(0);
        assertThat(firstDay.date()).isEqualTo(LocalDate.parse("2026-12-08"));
        assertThat(firstDay.runs()).isEqualTo(3L);
        assertThat(firstDay.byEnding())
                .containsEntry("natural", 2L)
                .containsEntry("platform_interrupted", 1L);
        assertThat(firstDay.durationMs()).isEqualTo(3600000L);
        assertThat(firstDay.cost().get("USD")).isEqualByComparingTo("0.012");

        // 次日：老档 ending 缺席归 unknown 桶；当日无费用＝空对象（不伪装 0）
        var secondDay = summary.days().get(1);
        assertThat(secondDay.byEnding()).containsEntry("unknown", 1L);
        assertThat(secondDay.cost()).isEmpty();
    }

    @Test
    void given_emptyWindowDailyEnvelope_when_dailySummary_then_emptyDaysBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                EMPTY_WINDOW_DAYS_ENVELOPE, wireUrl);

        AiplatformRunDailySummaryResponse summary = appService.dailySummary(
                LocalDate.parse("2026-12-09"), LocalDate.parse("2026-12-03"), null, null);

        // from 晚于 to＝空窗——days 空数组（不报错、不伪装 0 行）
        assertThat(summary.days()).isEmpty();
    }

    // ========== 错误类别聚合 ==========

    @Test
    void given_allFilters_when_errorSummary_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                ERROR_SUMMARY_ENVELOPE, wireUrl);

        appService.errorSummary(FROM, TO, 9677001L, 8, "generate", "e14b9c02");

        // 六过滤参数名与 provider 逐字一致（from/to/projectId/runKind/runType/version）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/run-records/errors"
                + "?from=2026-12-03&to=2026-12-09&projectId=9677001&runKind=8"
                + "&runType=generate&version=e14b9c02");
    }

    @Test
    void given_noFilters_when_errorSummary_then_nullLimbsAbsentFromWireUrl() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                ERROR_SUMMARY_ENVELOPE, wireUrl);

        appService.errorSummary(null, null, null, null, null, null);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/run-records/errors");
    }

    @Test
    void given_errorSummaryEnvelope_when_errorSummary_then_rowsAndTopReasonsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                ERROR_SUMMARY_ENVELOPE, wireUrl);

        AiplatformErrorSummaryResponse summary = appService.errorSummary(FROM, TO, null, null, null, null);

        // 首行：类别码＋五项指标＋按项目分布（次数降序）
        var timeoutRow = summary.rows().get(0);
        assertThat(timeoutRow.category()).isEqualTo("timeout");
        assertThat(timeoutRow.count()).isEqualTo(40L);
        assertThat(timeoutRow.projects()).isEqualTo(2);
        assertThat(timeoutRow.recovered()).isEqualTo(29L);
        assertThat(timeoutRow.wastedMsApprox()).isEqualTo(4600000L);
        assertThat(timeoutRow.byProject()).hasSize(2);
        // #755 平台最终契约：byProject[] 补 projectName（按项目 id 回查档案；缺档为 null 不报错）
        assertThat(timeoutRow.byProject().get(0).projectId()).isEqualTo(9677001L);
        assertThat(timeoutRow.byProject().get(0).projectName()).isEqualTo("智慧园区一期");
        assertThat(timeoutRow.byProject().get(0).count()).isEqualTo(30L);
        assertThat(timeoutRow.byProject().get(1).projectName()).isNull();

        // 未归类排前文案（前 10）
        assertThat(summary.unclassifiedTopReasons()).hasSize(2);
        var topReason = summary.unclassifiedTopReasons().get(0);
        assertThat(topReason.tool()).isEqualTo("bash");
        assertThat(topReason.reason()).isEqualTo("command not found");
        assertThat(topReason.count()).isEqualTo(3L);
    }

    @Test
    void given_noUnclassifiedEnvelope_when_errorSummary_then_emptyRowsAndReasonsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                NO_UNCLASSIFIED_ERROR_SUMMARY_ENVELOPE, wireUrl);

        AiplatformErrorSummaryResponse summary = appService.errorSummary(FROM, TO, null, null, null, null);

        // 没有未归类错误＝空数组（不是 null）；行空＝空数组
        assertThat(summary.rows()).isEmpty();
        assertThat(summary.unclassifiedTopReasons()).isEmpty();
    }

    // ========== 耗时结构聚合 ==========

    @Test
    void given_filters_when_timeBreakdown_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                TIME_BREAKDOWN_ENVELOPE, wireUrl);

        appService.timeBreakdown(FROM, TO, "generate", null);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/run-records/time-breakdown"
                + "?from=2026-12-03&to=2026-12-09&runType=generate");
    }

    @Test
    void given_timeBreakdownEnvelope_when_timeBreakdown_then_bucketsAndActionsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                TIME_BREAKDOWN_ENVELOPE, wireUrl);

        AiplatformTimeBreakdownResponse breakdown = appService.timeBreakdown(FROM, TO, null, null);

        assertThat(breakdown.runs()).isEqualTo(42L);
        assertThat(breakdown.modelMs()).isEqualTo(1500000L);
        assertThat(breakdown.commandMs()).isEqualTo(800000L);
        assertThat(breakdown.toolMs()).isEqualTo(50000L);
        assertThat(breakdown.platformMs()).isEqualTo(15000L);
        assertThat(breakdown.totalMs()).isEqualTo(2365000L);
        assertThat(breakdown.proportions().get("modelMs")).isEqualTo(0.634);
        assertThat(breakdown.commandByAction())
                .containsEntry("install", 500000L)
                .containsEntry("build", 200000L);
        assertThat(breakdown.handbacks()).isEqualTo(17L);
    }

    @Test
    void given_zeroTotalEnvelope_when_timeBreakdown_then_emptyProportionsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                ZERO_TOTAL_TIME_BREAKDOWN_ENVELOPE, wireUrl);

        AiplatformTimeBreakdownResponse breakdown = appService.timeBreakdown(FROM, TO, null, null);

        // 合计 0 → proportions/commandByAction 空对象（不伪装 0）
        assertThat(breakdown.totalMs()).isZero();
        assertThat(breakdown.proportions()).isEmpty();
        assertThat(breakdown.commandByAction()).isEmpty();
    }

    // ========== 时长与费用分位数 ==========

    @Test
    void given_filters_when_distributions_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                DISTRIBUTION_ENVELOPE, wireUrl);

        appService.distributions(FROM, TO, "generate", "e14b9c02");

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/run-records/distributions"
                + "?from=2026-12-03&to=2026-12-09&runType=generate&version=e14b9c02");
    }

    @Test
    void given_distributionEnvelope_when_distributions_then_quantilesByCurrencyBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                DISTRIBUTION_ENVELOPE, wireUrl);

        AiplatformDistributionResponse distribution = appService.distributions(FROM, TO, null, null);

        // 时长分位对（最近秩法值直读）
        assertThat(distribution.runs()).isEqualTo(42L);
        assertThat(distribution.durationMs().medianMs()).isEqualTo(1146000L);
        assertThat(distribution.durationMs().p90Ms()).isEqualTo(2750400L);

        // 费用按币种各算（runs＝携该币种场数；median/p90 原值直读不折算）
        assertThat(distribution.cost()).containsKeys("USD", "CNY");
        var usd = distribution.cost().get("USD");
        assertThat(usd.runs()).isEqualTo(12L);
        assertThat(usd.median()).isEqualByComparingTo("0.02");
        assertThat(usd.p90()).isEqualByComparingTo("0.03");
    }

    @Test
    void given_emptyWindowEnvelope_when_distributions_then_nullQuantileAndEmptyCostBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                EMPTY_WINDOW_DISTRIBUTION_ENVELOPE, wireUrl);

        AiplatformDistributionResponse distribution = appService.distributions(
                LocalDate.parse("2026-12-09"), LocalDate.parse("2026-12-03"), null, null);

        // 空窗＝runs 0＋时长分位 null＋费用空对象——不伪装
        assertThat(distribution.runs()).isZero();
        assertThat(distribution.durationMs()).isNull();
        assertThat(distribution.cost()).isEmpty();
    }

    // ========== 失控苗头触发率 ==========

    @Test
    void given_filters_when_signals_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                SIGNALS_ENVELOPE, wireUrl);

        appService.signals(FROM, TO, "fix", null);

        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/run-records/signals"
                + "?from=2026-12-03&to=2026-12-09&runType=fix");
    }

    @Test
    void given_signalsEnvelope_when_signals_then_threeSignalRatesBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithStubTransport(
                SIGNALS_ENVELOPE, wireUrl);

        AiplatformSignalsResponse signals = appService.signals(FROM, TO, null, null);

        assertThat(signals.repeatReminders().triggered()).isEqualTo(7L);
        assertThat(signals.repeatReminders().runs()).isEqualTo(42L);
        assertThat(signals.repeatReminders().rate()).isEqualTo(0.17);
        assertThat(signals.errorStreak().triggered()).isEqualTo(2L);

        // 分母 0＝rate null 不伪装 0
        assertThat(signals.todoStuck().runs()).isZero();
        assertThat(signals.todoStuck().rate()).isNull();
    }

    // ========== 错误透传（框架 400 信封，不映射）==========

    @Test
    void given_badRequestEnvelope_when_dailySummary_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.runRecordAppServiceWithErrorTransport(
                400, BAD_REQUEST_ENVELOPE, wireUrl);

        assertThatThrownBy(() -> appService.dailySummary(FROM, null, null, null))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(400);
                    assertThat(upstream.getMessage()).isEqualTo("Parameter validation failed");
                });
    }
}
