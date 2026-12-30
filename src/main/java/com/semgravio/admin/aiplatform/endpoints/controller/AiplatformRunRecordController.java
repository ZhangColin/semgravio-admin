package com.semgravio.admin.aiplatform.endpoints.controller;

import java.time.LocalDate;

import com.semgravio.admin.aiplatform.application.AiplatformRunRecordAppService;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformDistributionResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformErrorSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformRunDailySummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformRunRecordResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformSignalsResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformTimeBreakdownResponse;
import com.semgravio.admin.constants.AdminScopes;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.security.annotation.RequirePermission;
import com.cartisan.web.response.ApiResponse;
import com.cartisan.web.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

/**
 * AI 平台生成过程统计控制器——BFF 纯观测六读口（run-records 面），issue #147（镜像 provider
 * aiplatform #677 逐场与按日汇总＋#682 错误类别与耗时结构＋#683 分位数与失控苗头）。六口
 * 同域同只读观测性质，共用一码 {@code run-records:read}——「生成过程统计」一页（错误类别＋
 * 失控苗头＋耗时结构＋分位，页面呈现优先级建议 errors→signals→time-breakdown/distributions）
 * 的读面；按项目逐场列表为项目维度下钻（不单独成叶，入口位置归 admin-web 呈现自理）。
 *
 * <p>北向 {@code /api/admin/aiplatform/run-records/**} 与 provider
 * {@code /api/backoffice/run-records/**} 同构镜像。窗口口径（from/to 为 yyyy-MM-dd
 * <strong>闭区间</strong>，均可缺省——缺省＝近 7 天：to 缺省＝今天、from 缺省＝to 往前 6 天，
 * 窗口解析归 provider、回执 from/to 回显实际生效窗口）与 provider 同形；runType／version
 * 筛选键取自 stats（不携该键的老场只在未筛选时进聚合，provider 裁决、admin 不预校验）；
 * 行序服务端定死（逐场列表 id 倒序——sort 组件不镜像）。错误经
 * {@code AiplatformUpstreamErrorAdvice} 原样透传。</p>
 *
 * <p>权限码（issue #147）：读 {@code run-records:read} 一码（六口同码——逐场下钻同域同码，
 * 先例＝成本下钻同 {@code cost:read}）。操作者身份透传不涉及（纯读口）。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/run-records")
@Validated
@Tag(name = "Admin Aiplatform Run Records", description = "AI 平台 · 生成过程统计")
public class AiplatformRunRecordController {

    private final AiplatformRunRecordAppService runRecordAppService;

    public AiplatformRunRecordController(AiplatformRunRecordAppService runRecordAppService) {
        this.runRecordAppService = runRecordAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏——spec #62）；本面读口仅 provider 侧 400 框架信封（绑定失败）透传。
    @GetMapping("/projects/{projectId}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:run-records:read",
            name = "AI 平台 / 生成过程统计查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "按项目列出每场记录（id 倒序分页）——透传 aiplatform",
            description = "该项目每场生成/迭代的终态记录（#677）——工作总结（kind=5）与失败"
                    + "留账（kind=8）两类，最新在前。行内 stats 为每场统计载荷原样（结束情况/"
                    + "用量/时间拆分/token 与折算费用/报错/失控苗头/任务清单/之后——字段口径见"
                    + "SSE 事件清单 closing.stats 节；含 stats.runType 首建 generate 含「接着做」"
                    + "续场／迭代 fix、stats.platformVersion 平台版本戳——构建期 git 短哈希与部署包"
                    + " REVISION 前缀一致可缺省、stats.errorCategories/recoveredByCategory/"
                    + "unclassifiedReasons 错误类别三键；#677 之前的老档无 stats 为 null，不伪装），"
                    + "ending 为载荷顶层结束方式原值（老档可能缺席），continued 为「之后有没有"
                    + "接着做」位（true＝用户选了「继续做完」并派发接着做）。projectId 不解释"
                    + "存在性：无记录/查无此号返回空清单 200（同成本下钻口径），项目名归 admin 侧"
                    + "按 id 互查。page 1 基（缺省 1）、size 缺省 20（provider 上界 100），clamp "
                    + "由 provider 执行、回显 provider 回报值。只读，不写任何表。绑定裁决：非数值 "
                    + "projectId／非整数分页 404（本服务绑定层框架类型不匹配口径——区别于 provider "
                    + "侧 Pagination 绑定的 400 带字段明细信封）；provider 侧绑定失败 400 框架信封"
                    + "透传。")
    public ApiResponse<PageResponse<AiplatformRunRecordResponse>> projectRuns(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(runRecordAppService.projectRuns(projectId, page, size));
    }

    @GetMapping("/daily")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:run-records:read",
            name = "AI 平台 / 生成过程统计查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "按日期汇总（场数/各结束方式场数/总用时/总费用）——透传 aiplatform",
            description = "窗口内全部项目的终态记录按服务器本地日期分组（日期升序，#677）："
                    + "runs＝当日场数（工作总结＋失败留账条目数）；byEnding＝各结束方式场数"
                    + "（键＝ending 原值，无 ending 的老档归 unknown 桶，各桶合计恒等 runs）；"
                    + "durationMs＝总用时（各场载荷顶层 durationMs 合计，缺席跳过）；cost＝总费用"
                    + "（币种分桶直读不折算、键 = ISO 4217 币种码——只合计各场 stats.cost，"
                    + "#677 之前无 stats 的老档只进场数与用时、不进费用；当日无费用为空对象，"
                    + "不伪装 0）。from/to 为 yyyy-MM-dd 闭区间 [from, to]，均可缺省——to 缺省＝"
                    + "今天、from 缺省＝to 往前 6 天（近 7 天）；from 晚于 to＝空窗（days 空，"
                    + "不报错）。无场次的日期不出现（用量驱动，不伪装 0）。runType／version 可选"
                    + "（runType=generate（首建，含「接着做」续场）／fix（迭代修改）、version＝"
                    + "平台版本戳精确匹配；筛选键取自 stats，不携该键的场只在未筛选时进汇总）。"
                    + "查询参数绑定失败（非 yyyy-MM-dd 日期）404（类型不匹配，框架统一信封）。"
                    + "只读，不写任何表。")
    public ApiResponse<AiplatformRunDailySummaryResponse> dailySummary(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) String runType,
            @RequestParam(required = false) String version) {
        return ApiResponse.ok(runRecordAppService.dailySummary(from, to, runType, version));
    }

    @GetMapping("/errors")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:run-records:read",
            name = "AI 平台 / 生成过程统计查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "错误类别聚合（跨项目按类别归总，总次数降序＋未归类排前文案）——透传 aiplatform",
            description = "窗口内跨项目按错误类别聚合（#682 第一期——错误在记录时已归成稳定"
                    + "类别码随每场 stats 落库，本面只归总不分类）。行＝类别码（总次数降序、"
                    + "同次数按码升序），每行五项指标：count＝总次数；projects＝涉及项目数；"
                    + "recovered＝恢复次数（错误后下一次调用即成功——归属该类别）；"
                    + "wastedMsApprox＝错误关联白烧时间近似（各场「该类别次数×本场平均一轮耗时"
                    + " durationMs÷modelCalls」合计——高频但秒恢复的与低频但拖时间的可分优先级；"
                    + "modelCalls 缺席或 0 的场无可近似不计入）；byProject＝按项目分布（次数降序，"
                    + "projectId 与项目名 projectName 成对给出——按项目 id 回查项目档案，缺档为"
                    + " null 不报错）。unclassifiedTopReasons＝未归类错误里排前"
                    + "的原始文案（次数降序取前 10——类别体系有意识地长大的依据；没有未归类错误"
                    + "为空数组）。类别码清单（按错误来源机制，跨场次同名同义、新机制加新类别而"
                    + "老记录保持原码）：timeout=bash 执行超时 / guard_rejected=平台守卫拒命"
                    + "（Windows 宿主 argv 守卫）/ invalid_params=工具参数校验失败 / "
                    + "replacement_not_found=替换目标未找到或不唯一 / read_out_of_range=读取越界 / "
                    + "file_not_found=目标文件不存在 / non_utf8=非 UTF-8 文本 / env_failure=环境故障"
                    + "（写文件失败）/ unclassified=未归类。对比口径：同一查询跑两个时间窗、按 "
                    + "category 码对齐（码稳定；某窗缺席的类别在该窗结果中无行，对比呈现按 0 记，"
                    + "不伪造行）。老档兼容：#677 之前无 stats、#677–#681 之间与 #675 打断补记场的"
                    + "最小 stats 同属有 stats 无类别键——这些场如实跳过（不归 unclassified 不伪装）。"
                    + "from/to 为 yyyy-MM-dd 闭区间，均可缺省（缺省＝近 7 天）；from 晚于 to＝空窗"
                    + "（rows 空，不报错）。projectId 可选（弱引用：无记录＝空 rows 200）；runKind"
                    + "可选（记录种类编码：5=工作总结 8=失败留账——与逐场列表行内 kind 同值；其它值"
                    + "匹配不到记录＝空 rows）；runType／version 可选（#683——筛选键取自 stats，"
                    + "不携该键的场只在未筛选时进聚合）。查询参数绑定失败（非 yyyy-MM-dd 日期／"
                    + "非数值）404（类型不匹配，框架统一信封）。只读，不写任何表。")
    public ApiResponse<AiplatformErrorSummaryResponse> errorSummary(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Integer runKind,
            @RequestParam(required = false) String runType,
            @RequestParam(required = false) String version) {
        return ApiResponse.ok(runRecordAppService.errorSummary(from, to, projectId, runKind, runType, version));
    }

    @GetMapping("/time-breakdown")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:run-records:read",
            name = "AI 平台 / 生成过程统计查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "耗时结构聚合（四桶合计与占比＋命令按动作类型分布＋交回次数合计）——透传 aiplatform",
            description = "窗口内各场每场统计 stats.time 的聚合（#682 第一期，读侧既有数据）："
                    + "modelMs/commandMs/toolMs/platformMs＝模型等待／命令执行／其余工具执行／"
                    + "平台开销四桶毫秒合计；totalMs＝四桶合计（非各场墙钟之和——墙钟含未归因"
                    + "差值不在此）；proportions＝四桶各自占四桶合计的比重（0–1；合计 0 → 空对象，"
                    + "不伪装 0）；commandByAction＝命令按动作类型分布（毫秒降序：install/build/"
                    + "typecheck/dev/test/db/http/script/other，归组口径同 stats.time.commandMs——"
                    + "与 #681 构建超时两档的修后验证直接对上）；handbacks＝完成检查交回次数合计。"
                    + "runs＝进聚合的场次数（携 stats 的终态记录；#677 之前无 stats 的老档不进"
                    + "聚合——不报错不伪装）。runType／version 可选（#683——runType=generate"
                    + "（首建，含「接着做」续场）／fix（迭代修改）、version＝平台版本戳精确匹配；"
                    + "筛选键取自 stats，不携该键的场只在未筛选时进聚合）。from/to 为 yyyy-MM-dd "
                    + "闭区间，均可缺省（缺省＝近 7 天）；from 晚于 to＝空窗（全 0＋空对象，"
                    + "不报错）。查询参数绑定失败（非 yyyy-MM-dd 日期）404（类型不匹配，框架统一"
                    + "信封）。只读，不写任何表。")
    public ApiResponse<AiplatformTimeBreakdownResponse> timeBreakdown(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) String runType,
            @RequestParam(required = false) String version) {
        return ApiResponse.ok(runRecordAppService.timeBreakdown(from, to, runType, version));
    }

    @GetMapping("/distributions")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:run-records:read",
            name = "AI 平台 / 生成过程统计查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "时长与费用分位数（中位数＋90 分位，最近秩法——不取平均）——透传 aiplatform",
            description = "窗口内各场每场统计 stats 的时长与费用分位数（#683 第二期——同类活"
                    + "波动大、均值会骗人：#678 实测同类活 19.1 对 45.9 分钟，故用中位数＋90 "
                    + "分位呈现）。runs＝进分位窗口的场次数（携 stats 的终态记录；#677 之前无 "
                    + "stats 的老档不进——不报错不伪装）。durationMs＝总用时中位数与 90 分位"
                    + "（毫秒；最近秩法＝升序取第 ceil(p×n) 个、1 基——n 为进窗口场数，中位取 "
                    + "p=0.5、90 分位取 p=0.9；窗口无场＝null 不伪装）。cost＝费用分位数按币种"
                    + "各算（键＝ISO 4217 币种码；每币种 runs＝携该币种费用的场数、median／p90＝"
                    + "该币种各场 stats.cost 值的中位数与 90 分位——原值直读不折算；未配价等没有"
                    + "费用的场不进、全窗无费用＝空对象）。首建与迭代基准完全不同（迭代分钟级、"
                    + "首建几十分钟，混在一起互相污染）——runType 筛选分开看；version 精确匹配 "
                    + "stats.platformVersion（平台版本戳——优化前后按版本分段对比归因）。runType／"
                    + "version 筛选键取自 stats——不携该键的场（#683 之前的老场）只在未筛选时进"
                    + "窗口。from/to 为 yyyy-MM-dd 闭区间，均可缺省（缺省＝近 7 天）；from 晚于 "
                    + "to＝空窗（runs 0＋时长分位 null＋费用空对象，不报错）。查询参数绑定失败"
                    + "（非 yyyy-MM-dd 日期）404（类型不匹配，框架统一信封）。只读，不写任何表。")
    public ApiResponse<AiplatformDistributionResponse> distributions(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) String runType,
            @RequestParam(required = false) String version) {
        return ApiResponse.ok(runRecordAppService.distributions(from, to, runType, version));
    }

    @GetMapping("/signals")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:run-records:read",
            name = "AI 平台 / 生成过程统计查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "失控苗头触发率（重复提醒／最长连错／清单单项卡住的跨场占比）——透传 aiplatform",
            description = "窗口内三个失控苗头信号各携 triggered／runs／rate（#683 第二期——"
                    + "单场事实 #677 已记，本面给跨场发生率：失控防护松紧调节的依据）。"
                    + "triggered＝触发场数；runs＝可判定场数（携该键的场——老档与 #675 补记场的"
                    + "最小 stats 缺这些键，不进分母、如实跳过）；rate＝triggered÷runs（0–1；"
                    + "分母 0＝null，不伪装 0）。信号定义：repeatReminders＝重复提醒发出次数＞0 "
                    + "的场（stats.repeatReminders——同参数连调 3/5/8 阈值的提醒）；errorStreak＝"
                    + "最长连续出错＞3 的场（stats.longestErrorStreak——阈值 3 对齐重复调用首档"
                    + "提醒阈值，同族失控防护首档）；todoStuck＝清单单项进行中超 30 分钟的场"
                    + "（stats.longestTodoInProgress.minutes）。runType＝generate（首建，含「接着"
                    + "做」续场）／fix（迭代修改）、version＝平台版本戳精确匹配——筛选键取自 "
                    + "stats，不携该键的场只在未筛选时进聚合。from/to 为 yyyy-MM-dd 闭区间，均可"
                    + "缺省（缺省＝近 7 天）；from 晚于 to＝空窗（三信号 triggered／runs 0、rate "
                    + "null，不报错）。查询参数绑定失败（非 yyyy-MM-dd 日期）404（类型不匹配，"
                    + "框架统一信封）。只读，不写任何表。")
    public ApiResponse<AiplatformSignalsResponse> signals(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) String runType,
            @RequestParam(required = false) String version) {
        return ApiResponse.ok(runRecordAppService.signals(from, to, runType, version));
    }
}
