package com.semgravio.admin.aiplatform.application;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import com.semgravio.admin.aiplatform.application.dto.response.AiplatformDistributionResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformErrorSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformRunDailySummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformRunRecordResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformSignalsResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformTimeBreakdownResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformDistributionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformErrorSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformRunDailySummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformRunRecordWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSignalsWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTimeBreakdownWireResponse;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import com.cartisan.web.response.PageResponse;
import org.springframework.stereotype.Service;

/**
 * aiplatform 生成过程统计域 BFF 应用服务——run-records 六读口（issue #147，镜像 provider
 * #677/#682/#683）：按项目逐场记录／按日汇总／错误类别聚合／耗时结构聚合／时长费用分位数／
 * 失控苗头触发率。六口同域同只读观测性质共用一码 {@code run-records:read}。
 *
 * <p>admin 作为 BFF：调接口 + DTO 转换，不持业务逻辑、不持统计数据（每场 stats 落库与聚合
 * 归 aiplatform）。下游错误已由 {@link AiplatformClient} 统一翻译为
 * {@link AiplatformUpstreamException}（provider 信封原样透传），本层不再 try/catch。六读口
 * 纯读——无操作者透传。</p>
 *
 * <p>窗口与筛选（issue #147）：from/to 为 yyyy-MM-dd <strong>闭区间</strong>、均可缺省
 * （缺省＝近 7 天——to 缺省＝今天、from 缺省＝to 往前 6 天，窗口解析归 provider，回执
 * from/to 回显实际生效窗口）；null 肢不出站。runType（首建 generate 含「接着做」续场／
 * 迭代 fix）与 version（平台版本戳精确匹配）筛选键取自 stats——不携该键的场只在未筛选时
 * 进聚合（provider 裁决，admin 不预校验）。分页：北向 page 1-based 直传零换算、回显
 * provider 回报值（含 clamp 后的值），BFF 不重复夹取；行序服务端定死（逐场列表 id 倒序）。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformRunRecordAppService {

    private final AiplatformClient aiplatformClient;

    public AiplatformRunRecordAppService(AiplatformClient aiplatformClient) {
        this.aiplatformClient = aiplatformClient;
    }

    /**
     * 按项目列出每场记录（透传 aiplatform，id 倒序分页）——该项目每场生成/迭代的终态记录：
     * 工作总结（kind=5）与失败留账（kind=8）两类，最新在前；行内 stats 为每场统计载荷原样
     * （含 runType/platformVersion/errorCategories 等 #682/#683 新键；#677 之前的老档为
     * null 不伪装）。projectId 不解释存在性：无记录/查无此号返回空清单 200。
     */
    public PageResponse<AiplatformRunRecordResponse> projectRuns(long projectId, int page, int size) {
        PageResponse<AiplatformRunRecordWireResponse> wirePage =
                aiplatformClient.listRunRecords(projectId, page, size);
        return new PageResponse<>(
                wirePage.items().stream().map(AiplatformRunRecordAppService::toRunRecord).toList(),
                wirePage.total(), wirePage.page(), wirePage.size());
    }

    /**
     * 按日汇总（透传 aiplatform）——窗口内全部项目的终态记录按服务器本地日期分组（日期
     * 升序）：场数/各结束方式场数/总用时/总费用（币种分桶直读不折算）。无场次的日期不出现。
     */
    public AiplatformRunDailySummaryResponse dailySummary(
            LocalDate from, LocalDate to, String runType, String version) {
        return toDailySummary(aiplatformClient.getRunDailySummary(from, to, runType, version));
    }

    /**
     * 错误类别聚合（透传 aiplatform）——窗口内跨项目按错误类别归总（行＝类别码，总次数
     * 降序）：每行总次数/涉及项目数/恢复次数/白烧时间近似/按项目分布；另携未归类排前
     * 原始文案（前 10）。
     */
    public AiplatformErrorSummaryResponse errorSummary(
            LocalDate from, LocalDate to, Long projectId, Integer runKind,
            String runType, String version) {
        return toErrorSummary(
                aiplatformClient.getRunErrorSummary(from, to, projectId, runKind, runType, version));
    }

    /**
     * 耗时结构聚合（透传 aiplatform）——窗口内各场 stats.time 的四桶合计与占比＋命令按
     * 动作类型分布＋完成检查交回次数合计。
     */
    public AiplatformTimeBreakdownResponse timeBreakdown(
            LocalDate from, LocalDate to, String runType, String version) {
        return toTimeBreakdown(
                aiplatformClient.getRunTimeBreakdown(from, to, runType, version));
    }

    /**
     * 时长与费用分位数（透传 aiplatform）——窗口内各场总用时的中位数＋90 分位（最近秩法，
     * 不取平均）＋费用按币种各算（原值直读不折算）。
     */
    public AiplatformDistributionResponse distributions(
            LocalDate from, LocalDate to, String runType, String version) {
        return toDistribution(
                aiplatformClient.getRunDistributions(from, to, runType, version));
    }

    /**
     * 失控苗头触发率（透传 aiplatform）——三信号（重复提醒/最长连错＞3/清单单项卡住
     * ＞30 分钟）各携 triggered/runs/rate（分母 0＝null 不伪装 0）。
     */
    public AiplatformSignalsResponse signals(
            LocalDate from, LocalDate to, String runType, String version) {
        return toSignals(aiplatformClient.getRunSignals(from, to, runType, version));
    }

    private static AiplatformRunRecordResponse toRunRecord(AiplatformRunRecordWireResponse wire) {
        return new AiplatformRunRecordResponse(
                wire.runId(), wire.kind(), wire.kindName(), wire.createdAt(),
                wire.ending(), wire.continued(), wire.stats());
    }

    private static AiplatformRunDailySummaryResponse toDailySummary(
            AiplatformRunDailySummaryWireResponse wire) {
        return new AiplatformRunDailySummaryResponse(
                wire.from(), wire.to(),
                wire.days() == null ? null : wire.days().stream()
                        .map(AiplatformRunRecordAppService::toDaySummary).toList());
    }

    private static AiplatformRunDailySummaryResponse.DaySummary toDaySummary(
            AiplatformRunDailySummaryWireResponse.DaySummary wire) {
        return new AiplatformRunDailySummaryResponse.DaySummary(
                wire.date(), wire.runs(), wire.byEnding(), wire.durationMs(), wire.cost());
    }

    private static AiplatformErrorSummaryResponse toErrorSummary(
            AiplatformErrorSummaryWireResponse wire) {
        return new AiplatformErrorSummaryResponse(
                wire.from(), wire.to(),
                wire.rows() == null ? null : wire.rows().stream()
                        .map(AiplatformRunRecordAppService::toCategoryRow).toList(),
                wire.unclassifiedTopReasons() == null ? null : wire.unclassifiedTopReasons().stream()
                        .map(AiplatformRunRecordAppService::toTopReason).toList());
    }

    private static AiplatformErrorSummaryResponse.CategoryRow toCategoryRow(
            AiplatformErrorSummaryWireResponse.CategoryRow wire) {
        return new AiplatformErrorSummaryResponse.CategoryRow(
                wire.category(), wire.count(), wire.projects(), wire.recovered(),
                wire.wastedMsApprox(),
                wire.byProject() == null ? null : wire.byProject().stream()
                        .map(AiplatformRunRecordAppService::toProjectCount).toList());
    }

    private static AiplatformErrorSummaryResponse.ProjectCount toProjectCount(
            AiplatformErrorSummaryWireResponse.ProjectCount wire) {
        return new AiplatformErrorSummaryResponse.ProjectCount(wire.projectId(), wire.projectName(), wire.count());
    }

    private static AiplatformErrorSummaryResponse.TopReason toTopReason(
            AiplatformErrorSummaryWireResponse.TopReason wire) {
        return new AiplatformErrorSummaryResponse.TopReason(wire.tool(), wire.reason(), wire.count());
    }

    private static AiplatformTimeBreakdownResponse toTimeBreakdown(
            AiplatformTimeBreakdownWireResponse wire) {
        return new AiplatformTimeBreakdownResponse(
                wire.from(), wire.to(), wire.runs(), wire.modelMs(), wire.commandMs(),
                wire.toolMs(), wire.platformMs(), wire.totalMs(), wire.proportions(),
                wire.commandByAction(), wire.handbacks());
    }

    private static AiplatformDistributionResponse toDistribution(
            AiplatformDistributionWireResponse wire) {
        return new AiplatformDistributionResponse(
                wire.from(), wire.to(), wire.runs(),
                wire.durationMs() == null ? null : new AiplatformDistributionResponse.Quantile(
                        wire.durationMs().medianMs(), wire.durationMs().p90Ms()),
                wire.cost() == null ? null : wire.cost().entrySet().stream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                e -> new AiplatformDistributionResponse.CostQuantile(
                                        e.getValue().runs(), e.getValue().median(), e.getValue().p90()),
                                (a, b) -> a,
                                LinkedHashMap::new)));
    }

    private static AiplatformSignalsResponse toSignals(AiplatformSignalsWireResponse wire) {
        return new AiplatformSignalsResponse(
                wire.from(), wire.to(),
                toSignalRate(wire.repeatReminders()), toSignalRate(wire.errorStreak()),
                toSignalRate(wire.todoStuck()));
    }

    private static AiplatformSignalsResponse.SignalRate toSignalRate(
            AiplatformSignalsWireResponse.SignalRate wire) {
        return wire == null ? null
                : new AiplatformSignalsResponse.SignalRate(
                        wire.triggered(), wire.runs(), wire.rate());
    }
}
