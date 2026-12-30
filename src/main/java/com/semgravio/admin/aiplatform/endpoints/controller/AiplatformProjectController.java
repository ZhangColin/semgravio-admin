package com.semgravio.admin.aiplatform.endpoints.controller;

import java.time.LocalDateTime;
import java.util.List;

import com.semgravio.admin.aiplatform.application.AiplatformProjectAppService;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformKeepRunningToggleCommand;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformProjectQuery;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformConversationEntryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformKeepRunningActionResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformPrdResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectFileContentResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectFilesPackageResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectFilesResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformReclaimResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformVersionDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformVersionResponse;
import com.semgravio.admin.constants.AdminScopes;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.security.annotation.RequirePermission;
import com.cartisan.web.response.ApiResponse;
import com.cartisan.web.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

/**
 * AI 平台项目控制器——BFF 读路径（清单/详情/对话史/PRD/版本/文件区三端点），issue #65 + #71。
 *
 * <p>北向 {@code /api/admin/aiplatform/projects/**} 逐字镜像 aiplatform
 * {@code /api/backoffice/projects/**}（#159 清单+详情 / #162 深读三组 / #163 文件区；#740/#741
 * 保持运行开关写口与读面字段，issue #159 镜像 aiplatform #739–#743）——查询
 * 参数名、缺省值、分页基准（page 1-based，缺省 1/20）与 provider controller 同形。错误经
 * {@code AiplatformUpstreamErrorAdvice} 原样透传（如 404 PRJ_001→4001、400 PRJ_014→4014、
 * 404 PRJ_015→4015、404 PRJ_028→4028、400 PRJ_020~023→4020~4023、404 WSP_016→1016、
 * 500 WSP_002→1002）。</p>
 *
 * <p>归档项目全读面照读（provider 工作区保留）；已删项目不可见（provider 真删无墓碑）——语义
 * 透传，BFF 不二次过滤。对话史/PRD/版本/文件区（文件树/文件内容/文件包）归
 * {@code project:read} 同一权限码（spec #62：深读三组与文件区是项目全貌的组成面，不设独立码）。
 * 「保持运行」开关写口挂 {@code project:write}（与回收写码 {@code project:reclaim} 分权）。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/projects")
@Validated
@Tag(name = "Admin Aiplatform Project", description = "AI 平台 · 项目")
public class AiplatformProjectController {

    private final AiplatformProjectAppService projectAppService;

    public AiplatformProjectController(AiplatformProjectAppService projectAppService) {
        this.projectAppService = projectAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏——spec #62）；错误码以 description 文档化（PRJ_014 等）。
    @GetMapping
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:project:read",
            name = "AI 平台 / 项目查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "项目清单（七维检索，分页 1-based）——透传 aiplatform",
            description = "监管工作清单：新项目在前（TSID 倒序，provider 定死）。七维可组合、均可缺省"
                    + "（缺省＝全量）：① status 状态三档<strong>单选</strong>，Integer code（1=进行中 "
                    + "3=已归档；缺省＝全部，归档项目缺省含——照用户面状态过滤先例，与订单清单状态"
                    + "多选有意不同）；② createdFrom/createdTo 创建时间区间（ISO-8601，含两端，如 "
                    + "2026-09-01T00:00:00）；③ ownerAccountId 归属账号 id 精确（查无/非数值＝空清单 "
                    + "200）；④ projectId 项目 id 精确（TSID 十进制，用户报障贴链接场景；查无/非数值"
                    + "→空清单 200）；⑤ keepRunning 保持运行开关（#740：true=只看开着 / false=只看关闭，"
                    + "缺省不筛、null 肢不出站）；⑥ keyword 关键字（项目名或所属用户显示名包含匹配，"
                    + "不匹配登录标识）；⑦ containerStatus 容器状态六档（1=未生成 2=启动中 3=已封存 "
                    + "4=休眠 5=运行中 6=异常；非法码 400 原样透传）。externalId 参数已随平台最终契约"
                    + "删除。行带归属人四字段（ownerAccountId＋ownerKind 1=账号 2=访客＋ownerKindName＋"
                    + "ownerDisplayName，访客 ownerAccountId/ownerDisplayName 为 null、ownerKind=2）、"
                    + "keepRunning（开关状态）、previewUrl（纯计算不探测不唤醒，未生成 null）与 "
                    + "containerStatus/containerStatusName（六档）。page 1 基（缺省 1）、size 缺省 20"
                    + "（provider 上界 100），clamp 由 provider 执行、回显 provider 回报值。已删项目不可见"
                    + "（provider 真删无墓碑，BFF 不二次过滤）。绑定裁决两段：非整数 code/非法时间在本"
                    + "服务绑定层 400（框架信封）；数值但未知的 code（如 2——码位注销、或 99、containerStatus"
                    + " 非法码）由 provider 裁决 400 PRJ_014（数字业务码 4014）透传。")
    public ApiResponse<PageResponse<AiplatformProjectSummaryResponse>> projects(
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime createdFrom,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime createdTo,
            @RequestParam(required = false) String ownerAccountId,
            @RequestParam(required = false) String projectId,
            @RequestParam(required = false) Boolean keepRunning,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer containerStatus,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(projectAppService.list(
                new AiplatformProjectQuery(status, createdFrom, createdTo, ownerAccountId, projectId,
                        keepRunning, keyword, containerStatus),
                page, size));
    }

    @GetMapping("/{id}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:project:read",
            name = "AI 平台 / 项目查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "项目详情（带订单引用＋成本指针）——透传 aiplatform",
            description = "项目全貌一屏：清单字段全量（含归属人四字段 ownerAccountId＋ownerKind 1=账号 "
                    + "2=访客＋ownerKindName＋ownerDisplayName、previewUrl 纯计算不探测不唤醒未生成 null、"
                    + "containerStatus/containerStatusName 六档 1=未生成 2=启动中 3=已封存 4=休眠 "
                    + "5=运行中 6=异常）＋workspaceId（工作区互查锚点）＋"
                    + "订单引用（activeOrder＝未终结订单摘要，1=待报价 2=已报价，有值即冻结迭代；"
                    + "latestOrder＝最近一张任意状态订单，支付归档后承接完整记录取单面；从未下单两者"
                    + "皆空）＋成本指针（costSummary：总成本按币种分桶直读不折算（键=ISO 4217 币种码、"
                    + "值 BigDecimal）+ unpriced 标记——true 时成本不完整；无用量＝空 cost + false "
                    + "明确空态；明细下钻走成本域端点）＋保持运行四件（keepRunning 开关状态、"
                    + "keepRunningNote 当前生效备注〔开关关着为 null〕、keepRunningEnabledAt 打开时间"
                    + "〔首次打开那一刻，关着为 null〕、keepRunningStarting 唤醒在途「正在启动」标记"
                    + "——#740/#741）。type/status 配 *Name。归档项目照读；"
                    + "项目不存在（含已删）404 PRJ_001（数字业务码 4001）。")
    public ApiResponse<AiplatformProjectDetailResponse> detail(@PathVariable String id) {
        return ApiResponse.ok(projectAppService.getDetail(id));
    }

    @GetMapping("/{id}/keep-running-actions")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:project:read",
            name = "AI 平台 / 项目查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "项目「保持运行」开关操作记录（分页，新在前）——透传 aiplatform",
            description = "项目治理留痕：每次打开/关闭「保持运行」开关（含重复同态调用）落一条动作记录，"
                    + "新在前（actedAt 倒序，服务端定死）。行字段：id（动作记录 id）、action（Integer "
                    + "code：1=打开 2=关闭）+ actionName 中文名、note（本次调用所附备注，可选、空白"
                    + "归一 null）、operatorId/operatorName（操作者两肢，admin 侧 TSID 十进制字符串）、"
                    + "actedAt（动作时间）。page 1 基（缺省 1）、size 缺省 20（上界 100），clamp 由 "
                    + "provider 执行、回显 provider 回报值。项目不存在或畸形 id 404 PRJ_001（数字业务码 "
                    + "4001）原样透传。只读不写表。")
    public ApiResponse<PageResponse<AiplatformKeepRunningActionResponse>> keepRunningActions(
            @PathVariable String id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(projectAppService.listKeepRunningActions(id, page, size));
    }

    @PutMapping("/{id}/keep-running")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:project:write",
            name = "AI 平台 / 项目维护",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "打开/关闭项目「保持运行」开关（写后回更新后的项目详情）——透传 aiplatform",
            description = "后台运营给单个项目手动打开/关闭「保持运行」开关（#740，issue #159 镜像 "
                    + "aiplatform #739–#743）：开着期间平台不对该项目自动休眠、自动封存，容器和应用"
                    + "保持运行；打开时若项目已休眠/封存，平台后台异步唤醒（详情 keepRunningStarting=true"
                    + " 表示「正在启动」）；关闭即恢复正常回收（不重置闲置时间，下一次扫描按原闲置时间"
                    + "照常回收）。请求体 { enabled, note? }：enabled 必填（无缺省翻转语义，缺即 400 "
                    + "PRJ_112＝数字业务码 4112）；note 可选、至多 200 字，超长 400 PRJ_110＝4110"
                    + "（空白归一 null）。操作人经 X-User-Id/X-User-Name 透传头携带且必填，缺失 400 "
                    + "PRJ_109＝4109。从没生成过系统的项目打开开关被拒 409 PRJ_111＝4111（先完成一次"
                    + "生成；关闭不受限）。每次调用（含重复打开/重复关闭）都落一条操作记录；重复同态"
                    + "调用幂等成功，重复打开保持原打开时间。响应＝更新后的项目详情（含 keepRunning / "
                    + "keepRunningNote / keepRunningEnabledAt / keepRunningStarting）。项目不存在或畸形 "
                    + "id 404 PRJ_001（数字业务码 4001）。BFF 不额外收紧校验，错误信封原样透传。"
                    + "本接口不触发休眠或唤醒。HTTP <strong>PUT</strong> 动词。")
    public ApiResponse<AiplatformProjectDetailResponse> setKeepRunning(
            @PathVariable String id,
            @RequestBody(required = false) AiplatformKeepRunningToggleCommand command) {
        return ApiResponse.ok(projectAppService.setKeepRunning(id, command));
    }

    @GetMapping("/{id}/conversation")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:project:read",
            name = "AI 平台 / 项目查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "项目对话史（全量同序）——透传 aiplatform",
            description = "还原用户与系统的交互过程：用户发言/智能体回复/问答卡/问答作答/收尾卡/"
                    + "平台轻引导，按写入序（id 升序＝对话序）全量返回；过程明细（解说段/动作卡流水）"
                    + "不在其中。kind Integer code（1=用户发言 2=智能体回复 3=问答卡 4=问答作答 "
                    + "5=收尾卡 6=平台轻引导 7=报价卡）+ kindName 中文名随行（aiplatform#186 已落"
                    + "——provider 出口提供，BFF 透传）。question＝question-raised 事件载荷原样"
                    + "（answered=false 即挂起待答），同条携 questionOrdinal「第 N 问」序号"
                    + "（#140：kind=3 携带、其余 kind 为 null——provider 读口按对话史重算服务端单源，"
                    + "前端仅试用访谈期渲染序号徽标）；closing＝run-finish 收口扩载同载荷（收尾卡内容"
                    + "只在本端点——版本详情的 closing 载荷位恒为 null）；attachments＝圈选附件数组；"
                    + "quote＝报价卡载荷——载荷 JSON 原样"
                    + "透传。sessionSource/sessionSourceName 会话来源对随设计线退役<strong>已删</strong>"
                    + "（#140 镜像 aiplatform #611）。归档项目照读（对话区只读终态）。"
                    + "项目不存在 404 PRJ_001（数字业务码 4001）。")
    public ApiResponse<List<AiplatformConversationEntryResponse>> conversation(@PathVariable String id) {
        return ApiResponse.ok(projectAppService.getConversation(id));
    }

    @GetMapping("/{id}/prd")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:project:read",
            name = "AI 平台 / 项目查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "项目 PRD（工作区直读，只最新版）——透传 aiplatform",
            description = "了解交付物内容：直读项目 dev 工作区 docs/PRD.md（事实源，v1 无版本链只"
                    + "最新版），返回 markdown 正文 + updatedAt（文件 mtime，ISO-8601 秒精度）。"
                    + "未产出（工作区无该文件）404 PRJ_015（数字业务码 4015，与项目不存在 PRJ_001 "
                    + "的 4001 区分）。归档项目照读（工作区保留）；环境故障 500 WSP_002（1002）。")
    public ApiResponse<AiplatformPrdResponse> prd(@PathVariable String id) {
        return ApiResponse.ok(projectAppService.getPrd(id));
    }

    @GetMapping("/{id}/versions")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:project:read",
            name = "AI 平台 / 项目查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "项目版本列表（新→旧）——透传 aiplatform",
            description = "「上周五还好好的」按版本锚点回看的入口：git log 即版本序列（正本＝容器内 "
                    + "git log 直读，无库表）——每轮生成（首建／迭代）<strong>探活通过即自动记一个用户面"
                    + "版本</strong>（#626：带 Platform-Version 提交标记与成版 run 标识；回到某版成功"
                    + "同样记为新版本，主题一般为「回到 vN」）。每条另带三个标记字段：versionNo＝版本号"
                    + "（vN）；current＝当前版（序列首条＝<strong>最新交付</strong>）；confirmed＝已确认"
                    + "（项目确认指针所指的那一版，<strong>已用于签约</strong>——下单时冻结为订单的 "
                    + "confirmedVersionNo；换选后标记随移，未确认过为 false）。旧回滚版本（历史数据，带 "
                    + "Rollback-From trailer）同在序列：<strong>versionNo 为空</strong>、runId 空、"
                    + "rollbackFrom 锚定源版本。排序新→旧定死；零版本（尚无收口）＝空列表非错误。"
                    + "归档项目照读。项目不存在 404 PRJ_001（数字业务码 4001）；环境故障 500 WSP_002"
                    + "（1002）。")
    public ApiResponse<List<AiplatformVersionResponse>> versions(@PathVariable String id) {
        return ApiResponse.ok(projectAppService.listVersions(id));
    }

    @GetMapping("/{id}/versions/{ref}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:project:read",
            name = "AI 平台 / 项目查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "项目版本详情（版本元数据）——透传 aiplatform",
            description = "版本元数据（commit hash / 提交主题 / 成版 run 标识 / 成版时刻）＋closing＋"
                    + "rollbackFrom。<strong>closing 恒为 null</strong>（版本不挂收尾卡——收尾卡内容看"
                    + "对话史 GET /api/admin/aiplatform/projects/{id}/conversation 的 kind=5 条目）。"
                    + "runId＝成版 run 标识（用户面版本携带；旧回滚版本为 null）；rollbackFrom＝源版本 "
                    + "commit hash（仅旧回滚版本携带，其余为 null）。ref＝commit hash（hex 40 位）——"
                    + "非 hash 形态 404 PRJ_028（数字业务码 4028，provider 裁决且不触工作区）。"
                    + "项目不存在 404 PRJ_001（4001）；环境故障 500 WSP_002（1002）。")
    public ApiResponse<AiplatformVersionDetailResponse> versionDetail(
            @PathVariable String id, @PathVariable String ref) {
        return ApiResponse.ok(projectAppService.getVersion(id, ref));
    }

    @GetMapping("/{id}/files")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:project:read",
            name = "AI 平台 / 项目查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "项目文件树（交付文件只读浏览）——透传 aiplatform",
            description = "验收交付物的入口：交付文件视图＝项目 dev 工作区剔除非交付物（data/、"
                    + ".platform/、node_modules/ 与 .env——与源码包同口径）后的文件清单 "
                    + "[{path, size}]，path 为工作区相对路径、按路径稳定排序，只列文件（目录由"
                    + "前端按路径段合成），直读工作区实时状态。size 为 Long（字节，JSON string）。"
                    + "文件区挂项目不挂订单——未下单项目可浏览（排障不依赖成交）。归档项目照读"
                    + "（工作区保留）。项目不存在（含已删）404 PRJ_001（数字业务码 4001）；"
                    + "环境故障 500 WSP_002（1002）。")
    public ApiResponse<AiplatformProjectFilesResponse> files(@PathVariable String id) {
        return ApiResponse.ok(projectAppService.getFiles(id));
    }

    @GetMapping("/{id}/files/content")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:project:read",
            name = "AI 平台 / 项目查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "项目文本文件内容（点看）——透传 aiplatform",
            description = "path＝工作区相对路径（文件树条目原样回传），provider 只收文本且限大小"
                    + "——<strong>只读策略全归 provider 裁决、BFF 不预检不解释</strong>："
                    + "非交付物/机密（根级 .env）/逃逸路径 400 PRJ_020（4020，判定层拒绝、"
                    + "工作区不被触达）；文件不存在 404 PRJ_021（4021）；超在线查看上限"
                    + "（1 MiB，容器侧拦截不读取）400 PRJ_022（4022）；非文本（正文含 NUL）"
                    + "400 PRJ_023（4023）。返回 {path, content}——path 原样回显、content 为"
                    + "工作区文件原样文本。未下单/归档项目照读。项目不存在 404 PRJ_001（4001）；"
                    + "环境故障 500 WSP_002（1002）。")
    public ApiResponse<AiplatformProjectFileContentResponse> fileContent(
            @PathVariable String id, @RequestParam String path) {
        return ApiResponse.ok(projectAppService.getFileContent(id, path));
    }

    @GetMapping("/{id}/files/package")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:project:read",
            name = "AI 平台 / 项目查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "项目文件包（tar.gz 二进制流，无 ApiResponse 信封）——透传 aiplatform",
            description = "整体归档核验：取走项目工作区内容——已封存项目直取封存包（整卷口径："
                    + "含数据库与机密，卷已删、包是唯一事实，文件名 {id}-archive.tar.gz）；"
                    + "未封存项目即时导出源码包（交付口径：排 node_modules/.env 等，与订单源码包"
                    + "同一导出实现，文件名 {id}-source.tar.gz）。sealed/source 两态文件名由"
                    + "<strong>provider 决定</strong>（Content-Disposition 原值透传，BFF 不判"
                    + "封存态、不重构文件名）。沙箱休眠中会先同步唤醒重建再打包（分钟内）。"
                    + "归档项目照取。项目不存在 404 PRJ_001（数字业务码 4001）；封存态无包记录/"
                    + "包不可读 404 WSP_016（1016）；环境故障 500 WSP_002（1002）。")
    public ResponseEntity<byte[]> filesPackage(@PathVariable String id) {
        AiplatformProjectFilesPackageResponse pkg = projectAppService.getFilesPackage(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, pkg.contentType())
                .header(HttpHeaders.CONTENT_DISPOSITION, pkg.contentDisposition())
                .body(pkg.content());
    }

    @PostMapping("/{id}/reclaim")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:project:reclaim",
            name = "AI 平台 / 项目回收",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "项目级一键回收（删除＋清残＋四面报告）——透传 aiplatform",
            description = "删除＋清残＋对账报告一次完成（#473 故事 6，issue #129 镜像 aiplatform "
                    + "#490）：在飞 run <strong>先级联停止</strong>（承 #477 停止面——置停＋"
                    + "cancel(true) 中断在途，不留僵尸任务对着已删容器自救）→ 工作区销毁"
                    + "（复用 #485 销毁终态一致内核）→ prj_* 真删级联（受理即删语义与用户面 "
                    + "DELETE 同内核）。用途：账户属主无会话凭证的项目不再裸操改挂属主；生成中"
                    + "项目回收不留僵尸任务。回执＝同形回收报告：四面（注册表行/项目行/容器/卷）"
                    + "逐面 CLEAN/RESIDUE/UNKNOWN＋residueFree 零残留判据（<strong>UNKNOWN 不算"
                    + "清</strong>——销毁未全成/探查未成不冒充清，回执如实红不报错重试，残留归"
                    + "扫描轮/手动清扫收编——建议前端展示「残留待收编」提示而非报错重试）＋"
                    + "runsStopped。运维通道不经用户会话凭证——无凭证属主的账户项目照收（归属"
                    + "不查，签名面担保调用应用）。动刀类走 admin 手动＋留痕（ADR-0045）：操作者"
                    + "经 X-User-Id/X-User-Name 透传头落 append-only wsp_reclaim_actions（平台 #755 "
                    + "起两头必填，缺任一 400 <strong>PRJ_114</strong>＝数字业务码 4114——被拒不落行；"
                    + "未成不留痕）；确认弹窗建议展示回收范围（项目级＝项目连同工作区"
                    + "全删）。项目不存在 404 PRJ_001（数字业务码 4001）；销毁自身失败 500（未成"
                    + "不留痕，可重试）。")
    public ApiResponse<AiplatformReclaimResponse> reclaim(@PathVariable String id) {
        return ApiResponse.ok(projectAppService.reclaim(id));
    }
}
