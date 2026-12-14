package com.semgravio.admin.aiplatform.endpoints.controller;

import java.util.List;

import com.semgravio.admin.aiplatform.application.AiplatformProviderAccountAppService;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountBalanceAlertSettingsCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountBalanceThresholdCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountBalanceAlertSettingsResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountBalanceAlertTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountBalanceAlertsResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformRemoteModelCatalogResponse;
import com.semgravio.admin.constants.AdminScopes;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.security.annotation.RequirePermission;
import com.cartisan.web.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 平台供应商账号控制器——BFF 供应商账号域十三端点（issue #110 B1，spec #101 B 批，
 * 镜像 provider aiplatform #367 账号 CRUD＋留痕 / #368 远端清单拉取；issue #150 随
 * aiplatform #724 路径/类全链改名；issue #151 镜像 aiplatform #723 余额提醒六口的
 * {@code BackofficeProviderAccountController}）。
 *
 * <p>北向路径逐字镜像 aiplatform {@code /api/backoffice/provider-accounts/**}（前缀换
 * {@code /api/admin/aiplatform}）。账号语义（键名＝协议路由前缀、vendor 归一供应商、
 * 掩码单点、缺省肢＝保持现值、删除引用拦截、留痕 append-only）全由 provider 裁决，BFF
 * 零推导零校验。{@code vendor} 归一供应商为计量按模型统计与单价/峰谷匹配的维度腿——
 * 同供应商多账号行同填（不等同 providerKey），admin 原样透传不推导。
 * <strong>apiKey 全链只写不读明文</strong>：写口收全量原样出站；读面与留痕快照 provider
 * 已掩码（尾 4 位）——admin 忠实透传掩码值，不二次处理不尝试解掩。错误经
 * {@code AiplatformUpstreamErrorAdvice} 原样透传（如 404 PRJ_065→4065、409 PRJ_067→
 * 4067、400 PRJ_069/087/034/076/107/108→4069/4087/4034/4076/4107/4108、409 PRJ_072→
 * 4072、502 PRJ_077→4077）。</p>
 *
 * <p>权限码（spec #101 B 批，V23 已一次记账——本票落账号四码；#151 余额提醒三写码）：
 * 读 {@code provider-account:read} 一码挂七读端点（清单/单行/远端清单拉取/账号留痕
 * 与余额告警读面/余额提醒设置读面/余额提醒配置留痕读面——remote-models 是只读探测
 * 不动库，勾选入库复用配置创建写口、权限在彼处自然拦截；traces 复用 read）；写
 * {@code provider-account:create/update/delete} 三码——读写分权、每写操作一码惯例
 * （最小授权）；余额提醒另三写码 {@code provider-account:balance-refresh}（POST
 * balances/refresh 触发上游查询并更新余额快照／告警，非幂等只读探测）、
 * {@code provider-account:balance-alert-settings}（PUT balance-alert-settings）、
 * {@code provider-account:balance-threshold}（PUT {providerKey}/balance-threshold），
 * 三读口复用 read、与账号四码互不串。写口操作者身份由框架 {@code OpenApiClient}
 * 自动透传 {@code X-User-Id/X-User-Name} 出站头（写操作必留痕，缺头由 provider 域面
 * 守卫 PRJ_034 拦，admin 不拦）。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/provider-accounts")
@Validated
@Tag(name = "Admin Aiplatform Provider Account", description = "AI 平台 · 供应商账号维护（CRUD＋apiKey 掩码＋远端清单拉取＋变更留痕＋余额提醒）")
public class AiplatformProviderAccountController {

    private final AiplatformProviderAccountAppService providerAccountAppService;

    public AiplatformProviderAccountController(AiplatformProviderAccountAppService providerAccountAppService) {
        this.providerAccountAppService = providerAccountAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏——spec #101）；错误码以 description 文档化（PRJ_065 等）。
    @GetMapping
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:provider-account:read",
            name = "AI 平台 / 供应商账号查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "账号清单读面（apiKey 一律掩码）——透传 aiplatform",
            description = "全部账号行按键序；apiKey 只出掩码形（尾 4 位，null＝"
                    + "未配置）——provider 已掩码、admin 忠实透传不二次处理不尝试"
                    + "解掩，接口回显面零明文 key。种子单账号：deepseek 官方"
                    + "（provider V79 收敛后净效果）。换账号、换 key、换 baseUrl "
                    + "皆不发版不重启——下一轮命令构建即生效（模型实例缓存键含"
                    + "账号指纹）。")
    public ApiResponse<List<AiplatformProviderAccountResponse>> list() {
        return ApiResponse.ok(providerAccountAppService.listProviders());
    }

    @GetMapping("/{providerKey}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:provider-account:read",
            name = "AI 平台 / 供应商账号查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "账号单行读面（掩码形）——透传 aiplatform",
            description = "该账号行（掩码形同清单）。寻址键即协议路由前缀"
                    + "（volcengine/deepseek 等——透传不解析不预校验）。账号不存在"
                    + " 404 <strong>PRJ_065</strong>（数字业务码 4065）。")
    public ApiResponse<AiplatformProviderAccountResponse> detail(@PathVariable String providerKey) {
        return ApiResponse.ok(providerAccountAppService.getProvider(providerKey));
    }

    @PostMapping
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:provider-account:create",
            name = "AI 平台 / 供应商账号创建",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "账号创建（apiKey 收全量值，创建即留痕）——透传 aiplatform",
            description = "新建接入账号：键名（＝协议路由前缀，OpenAI 兼容统一接、"
                    + "SDK 内置前缀走原生 provider）随体、已存在 409 <strong>PRJ_067"
                    + "</strong>（数字业务码 4067）；baseUrl 必填（400 <strong>PRJ_069"
                    + "</strong>＝4069）；vendor 归一供应商（受控值：小写字母/数字/连字符 "
                    + "1-50 位，非法 400 <strong>PRJ_087</strong>＝4087；<strong>缺省＝"
                    + "providerKey 同值</strong>由 provider 落定——同供应商多账号行显式"
                    + "同填，BFF <strong>不从 providerKey 推导</strong>）；apiKey 收"
                    + "<strong>全量值</strong>（写面唯一"
                    + "明文入口——null/空白＝暂不配置，装配按 PRJ_063〔HTTP 503，数字业务码 "
                    + "4063〕明确报错）；"
                    + "enabled 缺省 true（Boolean 装箱——null 出站在场＝provider 缺省"
                    + " true）。回执 apiKey 已掩码（尾 4 位忠实透传）。创建即落痕"
                    + "（old 全 null）。新账号接入＝建账号行＋配置行两步（配置面 "
                    + "POST /model-configs），不动结构。X-User-Id/X-User-Name 透传头"
                    + "必留痕（缺头 400 <strong>PRJ_034</strong>＝4034）。")
    public ApiResponse<AiplatformProviderAccountResponse> create(
            @RequestBody AiplatformProviderAccountCreateCommand command) {
        return ApiResponse.ok(providerAccountAppService.createProvider(command));
    }

    @PutMapping("/{providerKey}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:provider-account:update",
            name = "AI 平台 / 供应商账号维护",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "账号更新（换 key/换地址/停启用；留痕）——透传 aiplatform",
            description = "PUT 全量语义：<strong>baseUrl 终态替换</strong>；vendor、"
                    + "apiKey 与 enabled <strong>缺省＝保持现值</strong>（apiKey 读面只出掩码、"
                    + "缺省清空＝读一次即丢 key；enabled 是有意状态、缺省翻转会把停用"
                    + "账号在换 key 时意外复启——三肢皆显式写才动；缺省肢在 wire 请求体"
                    + "上保真——可空肢 null 在场＝保持现值，不臆造默认值）。vendor <strong>"
                    + "归一供应商</strong>缺省不动——<strong>换归一</strong>＝显式写新值（受控值"
                    + "校验同创建，非法 400 <strong>PRJ_087</strong>＝4087；计量/单价匹配维度"
                    + "随之切换，留痕前后快照可回滚）。换 key 携"
                    + "全量新值（写面唯一明文入口；携现值掩码形如 ****abcd 同判保持"
                    + "＝round-trip 安全）；清除 key 无写面（下线账号走 enabled=false"
                    + "——停用＝引用它的装配明确报错，不静默换道）。<strong>换 key/换 "
                    + "baseUrl 不重启</strong>：下一轮命令构建即生效（模型实例缓存键含"
                    + "账号指纹——同模型串换 key 换地址＝新实例，进行中 run 不定格）。"
                    + "值面无动＝幂等回执不落痕；回滚＝留痕旧值快照写回（换 key 回滚＝"
                    + "操作者重输旧 key 全量值——留痕只出掩码，不作密钥找回面）。账号"
                    + "不存在 404 <strong>PRJ_065</strong>（4065）；baseUrl 缺 400 "
                    + "<strong>PRJ_069</strong>（4069）；X-User-Id/X-User-Name 必留痕"
                    + "（缺头 400 <strong>PRJ_034</strong>＝4034）。回执与 GET 同形。"
                    + "HTTP <strong>PUT</strong> 动词。")
    public ApiResponse<AiplatformProviderAccountResponse> update(
            @PathVariable String providerKey, @RequestBody AiplatformProviderAccountUpdateCommand command) {
        return ApiResponse.ok(providerAccountAppService.updateProvider(providerKey, command));
    }

    @DeleteMapping("/{providerKey}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:provider-account:delete",
            name = "AI 平台 / 供应商账号删除",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "账号删除（被配置或候选行引用即拒）——透传 aiplatform",
            description = "删除账号行；仍被模型配置或候选行引用即 409 <strong>PRJ_072</strong>"
                    + "（数字业务码 4072——先删改这些配置行，候选随档删，悬空引用不留静默坑）。"
                    + "删成落痕（new 全 null，留痕跨行存活）。账号不存在 404 "
                    + "<strong>PRJ_065</strong>（4065）；X-User-Id/X-User-Name 必留痕"
                    + "（缺头 400 <strong>PRJ_034</strong>＝4034）。回执 data＝null"
                    + "（信封即回执）。HTTP <strong>DELETE</strong> 动词。")
    public ApiResponse<Void> delete(@PathVariable String providerKey) {
        providerAccountAppService.deleteProvider(providerKey);
        return ApiResponse.ok();
    }

    @PostMapping("/{providerKey}/remote-models")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:provider-account:read",
            name = "AI 平台 / 供应商账号查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "远端模型清单手动拉取（对照库内配置）——透传 aiplatform",
            description = "按账号行真拉远端模型清单（OpenAI 兼容 GET {baseUrl}/models，"
                    + "方舟端点实测同形状）并与库内配置对照：条目 trackedConfigKeys 空＝"
                    + "<strong>远端有库里无（建议入库）</strong>；staleConfigs＝<strong>库内"
                    + "指向远端已无（提示过时）</strong>。remoteModels[] 每项带 "
                    + "inputModalities（支持输入模态：供应商给了就预填，未给为空数组——空＝"
                    + "当作不支持）；staleConfigs 结构不变。每次全量真拉无缓存（手动同步"
                    + "——自动定时同步备案未来增强）。条目 status 如实转述上游（方舟：无 "
                    + "status＝活跃、Shutdown/Retiring＝下架/退场中——建议入库时结合"
                    + "判断，接口不代拍）。<strong>只读探测不动库</strong>：勾选入库复用"
                    + "配置创建写口（POST /model-configs，modelName 填所选条目 modelId、"
                    + "语义键人工命名——权限在彼处自然拦截）。上游不可用明确报错不静默"
                    + "（502 <strong>PRJ_077</strong>＝数字业务码 4077 带理由）；账号 "
                    + "key 空 400 <strong>PRJ_076</strong>（4076——无凭证不打上游）；"
                    + "停用账号可拉（巡检语义）；账号不存在 404 <strong>PRJ_065</strong>"
                    + "（4065）。纯读动作零留痕（挂 provider-account:read）。HTTP "
                    + "<strong>POST</strong> 动词（拉取动作非资源创建，provider 路由"
                    + "原形）。")
    public ApiResponse<AiplatformRemoteModelCatalogResponse> pullRemoteModels(
            @PathVariable String providerKey) {
        return ApiResponse.ok(providerAccountAppService.pullRemoteModels(providerKey));
    }

    @GetMapping("/{providerKey}/traces")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:provider-account:read",
            name = "AI 平台 / 供应商账号查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "账号变更留痕读面（历史可查；key 快照掩码）——透传 aiplatform",
            description = "该账号全部变更留痕按时间倒序（最近先）。每痕＝一次实际变更"
                    + "（幂等重写不落痕）：前后全量值快照（apiKey 快照读面一律<strong>掩码"
                    + "</strong>——尾 4 位足以比对哪次换了哪把 key，不作密钥找回面；admin "
                    + "忠实透传不二次处理）＋操作者＋时刻。创建痕 old 全 null、删除痕 "
                    + "new 全 null；append-only 跨行存活——行删除后留痕仍可读（空清单＝"
                    + "从未有行，行读面负责 404 判别）。账号不存在 404 <strong>PRJ_065"
                    + "</strong>（数字业务码 4065）。")
    public ApiResponse<List<AiplatformProviderAccountTraceResponse>> traces(
            @PathVariable String providerKey) {
        return ApiResponse.ok(providerAccountAppService.listTraces(providerKey));
    }

    @PostMapping("/balances/refresh")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:provider-account:balance-refresh",
            name = "AI 平台 / 供应商账号余额刷新",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "立即查询全部可查余额的账号（刷新后账号清单回执）——透传 aiplatform",
            description = "对每个有余额查询接口的供应商账号真拉一次余额（DeepSeek GET "
                    + "/user/balance），更新账号行快照；低于阈值按规则发提醒邮件（同一次低余额"
                    + "每天最多一封）。单个账号查询失败只记日志、保留上一次快照。定时任务每小时走"
                    + "同一段逻辑。回执＝刷新后的账号清单（余额字段同 GET /provider-accounts——"
                    + "8 个余额字段全形覆盖，null 面不伪装 0/false）。纯运营读动作零留痕，但"
                    + "触发上游查询并更新余额快照／告警，<strong>非幂等只读探测</strong>（不与 "
                    + "remote-models 同列），挂独立写码 <strong>provider-account:balance-refresh"
                    + "</strong>。HTTP <strong>POST</strong> 动词（动作非资源创建，provider 路由"
                    + "原形），无请求体。未登录 401 UNAUTHORIZED。")
    public ApiResponse<List<AiplatformProviderAccountResponse>> refreshBalances() {
        return ApiResponse.ok(providerAccountAppService.refreshProviderBalances());
    }

    @GetMapping("/balance-alerts")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:provider-account:read",
            name = "AI 平台 / 供应商账号查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "页面顶部余额告警读面（低于阈值或已标红）——透传 aiplatform",
            description = "只列低于阈值或已标红的账号（账号键序）；收件邮箱随包返回"
                    + "（recipientEmail，null＝未配置）。告警行＝{ providerKey, balanceAmount, "
                    + "balanceCurrency, balanceThreshold, low, red, checkedAt }——low＝当前是否"
                    + "低于阈值、red＝是否已标红（余额不足失败或账户不可用，充值回升后自动"
                    + "恢复）。账号行完整清单（含未告警账号与余额明细）走 GET /provider-accounts。"
                    + "纯读，挂 provider-account:read 复用。")
    public ApiResponse<AiplatformProviderAccountBalanceAlertsResponse> balanceAlerts() {
        return ApiResponse.ok(providerAccountAppService.getBalanceAlerts());
    }

    @GetMapping("/balance-alert-settings")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:provider-account:read",
            name = "AI 平台 / 供应商账号查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "余额提醒全局设置读面（收件邮箱全平台一个）——透传 aiplatform",
            description = "收件邮箱（recipientEmail，全平台一个，null＝未配置）与最近调整操作者"
                    + "两肢／时刻（operatorId/operatorName/updatedAt，null＝种子/迁移写入）；"
                    + "阈值不在这里——每账号各一个，见账号行的 balanceThreshold。纯读，挂 "
                    + "provider-account:read 复用。")
    public ApiResponse<AiplatformProviderAccountBalanceAlertSettingsResponse> balanceAlertSettings() {
        return ApiResponse.ok(providerAccountAppService.getBalanceAlertSettings());
    }

    @PutMapping("/balance-alert-settings")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:provider-account:balance-alert-settings",
            name = "AI 平台 / 供应商账号余额提醒设置",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "改余额提醒收件邮箱（全平台一个；留痕）——透传 aiplatform",
            description = "请求体 <strong>{recipientEmail}</strong>（空／null＝清空，只提示不发"
                    + "邮件）；值无动＝幂等回执零写入；变更落 append-only 留痕（GET "
                    + "/balance-alert-traces 可查）。回执同设置读面。X-User-Id/X-User-Name 必"
                    + "留痕——缺头 400 <strong>PRJ_034</strong>（数字业务码 4034）；收件邮箱格式"
                    + "不对 400 <strong>PRJ_108</strong>（数字业务码 4108）——均归 provider 裁决，"
                    + "admin 零校验原样透传。挂独立写码 <strong>provider-account:balance-alert-"
                    + "settings</strong>。HTTP <strong>PUT</strong> 动词。")
    public ApiResponse<AiplatformProviderAccountBalanceAlertSettingsResponse> updateBalanceAlertSettings(
            @RequestBody AiplatformProviderAccountBalanceAlertSettingsCommand command) {
        return ApiResponse.ok(providerAccountAppService.updateBalanceAlertSettings(command));
    }

    @GetMapping("/balance-alert-traces")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:provider-account:read",
            name = "AI 平台 / 供应商账号查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "余额提醒配置变更留痕（阈值与收件邮箱，最近先）——透传 aiplatform",
            description = "append-only：每次实际变更一条（阈值带账号键 providerKey、收件邮箱"
                    + "带 null），含前后值 oldValue/newValue、操作者与时刻 createdAt；值无动的"
                    + "幂等写不落痕。元素＝{ id, kind, kindName, providerKey, oldValue, newValue, "
                    + "operatorId, operatorName, createdAt }——kind 为数字 code（1 收件邮箱／"
                    + "2 阈值）、kindName 中文名随行。<strong>id 按平台契约是数字型别</strong>"
                    + "（int64 JSON number，不套其他域 TSID 字符串惯例）。最近先。纯读，挂 "
                    + "provider-account:read 复用。")
    public ApiResponse<List<AiplatformProviderAccountBalanceAlertTraceResponse>> balanceAlertTraces() {
        return ApiResponse.ok(providerAccountAppService.listBalanceAlertTraces());
    }

    @PutMapping("/{providerKey}/balance-threshold")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:provider-account:balance-threshold",
            name = "AI 平台 / 供应商账号余额阈值维护",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "改单账号低余额阈值（元；留痕）——透传 aiplatform",
            description = "请求体 <strong>{threshold}</strong>（元，须大于 0；入库保留两位小数"
                    + "——舍入归 provider）；值无动＝幂等回执零写入，变更落 append-only 留痕。"
                    + "回执＝该账号行（与 GET 同形，含 8 个余额字段，balanceThreshold 为新值）。"
                    + "账号不存在 404 <strong>PRJ_065</strong>（数字业务码 4065）；阈值非正 400 "
                    + "<strong>PRJ_107</strong>（4107）；X-User-Id/X-User-Name 必留痕——缺头 400 "
                    + "<strong>PRJ_034</strong>（4034）——均归 provider 裁决并原样透传。挂独立写码 "
                    + "<strong>provider-account:balance-threshold</strong>。HTTP <strong>PUT"
                    + "</strong> 动词。")
    public ApiResponse<AiplatformProviderAccountResponse> updateBalanceThreshold(
            @PathVariable String providerKey,
            @RequestBody AiplatformProviderAccountBalanceThresholdCommand command) {
        return ApiResponse.ok(providerAccountAppService.updateBalanceThreshold(providerKey, command));
    }
}
