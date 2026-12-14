package com.semgravio.admin.aiplatform.endpoints.controller;

import java.util.List;

import com.semgravio.admin.aiplatform.application.AiplatformCapabilityConfigAppService;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformCapabilityCandidateCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformCapabilityCandidateUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformCapabilityCandidateResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformCapabilityCandidateTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformCapabilityConfigResponse;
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
 * AI 平台能力配置控制器——BFF 能力配置新域六端点（父 spec #149 阶段 3，issue #152，镜像
 * provider aiplatform #708 的 {@code BackofficeCapabilityConfigController}）。
 *
 * <p>北向路径逐字镜像 aiplatform {@code /api/backoffice/capability-configs/**}（前缀换
 * {@code /api/admin/aiplatform}）：能力配置清单、候选队列读面、候选增/改/删与编排留痕
 * 读面六端点。每项独立接口类能力（固定能力键 {@code web_search} 联网搜索、{@code web_fetch}
 * 网页抓取）一份全平台共用的候选队列；priority 升序＝队列序、首位即首选、含停用行；候选
 * 身份＝供应商账号行（队列内唯一）。优先级规则、队列顺移与改动即时生效均由 provider 裁决，
 * BFF 零推导零缓存。<strong>候选队列读面与增/改/删三写口回执同形＝整队列</strong>（删除口
 * 亦回 List——允许删空）。错误经 {@code AiplatformUpstreamErrorAdvice} 原样透传（如 404
 * PRJ_095→4095、404 PRJ_097→4097、400 PRJ_034/071/096/098→4034/4071/4096/4098、409 PRJ_099→4099）。</p>
 *
 * <p>权限码：读 {@code capability-config:read} 一码挂三读端点（清单／候选队列／留痕）；写
 * {@code capability-config:create/update/delete} 三码——读写分权、每写操作一码惯例。写口
 * 操作者身份由框架 {@code OpenApiClient} 自动透传 {@code X-User-Id/X-User-Name} 出站头（写操作
 * 必留痕，缺头由 provider 域面守卫 PRJ_034 拦，admin 不拦）。菜单叶 350「能力配置」V32 种入。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/capability-configs")
@Validated
@Tag(name = "Admin Aiplatform Capability Config", description = "AI 平台 · 能力配置（独立接口类能力候选队列维护＋编排留痕）")
public class AiplatformCapabilityConfigController {

    private final AiplatformCapabilityConfigAppService capabilityConfigAppService;

    public AiplatformCapabilityConfigController(AiplatformCapabilityConfigAppService capabilityConfigAppService) {
        this.capabilityConfigAppService = capabilityConfigAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏）；错误码以 description 文档化（PRJ_034/071/095~099）。

    @GetMapping
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:capability-config:read",
            name = "AI 平台 / 能力配置查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "能力配置清单（全部独立接口类能力及其候选队列）——透传 aiplatform",
            description = "每项独立接口类能力一份全平台共用的候选队列（priority 升序＝队列序，首位即"
                    + "首选，<strong>含停用行</strong>）；固定能力键 web_search（联网搜索）／"
                    + "web_fetch（网页抓取）；账号 apiKey 一律掩码回显（null＝未配置——provider 单点"
                    + "掩码，admin 忠实透传不二次处理不尝试解掩）。读面复用 capability-config:read。")
    public ApiResponse<List<AiplatformCapabilityConfigResponse>> list() {
        return ApiResponse.ok(capabilityConfigAppService.listCapabilities());
    }

    @GetMapping("/{capabilityKey}/candidates")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:capability-config:read",
            name = "AI 平台 / 能力配置查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "候选队列读面（priority 升序＝队列序）——透传 aiplatform",
            description = "该能力全部候选行按队列序（<strong>含停用行</strong>——启停过滤是装配语义，"
                    + "读面不剔除）：队列序／供应商账号行键／归一供应商／baseUrl／掩码 apiKey／行级"
                    + "启停＋最近写者。寻址键 capabilityKey 透传不解析不预校验，能力不存在或不是"
                    + "独立接口类能力 404 <strong>PRJ_095</strong>（数字业务码 4095；可配候选队列的"
                    + "能力：web_search、web_fetch）。读面复用 capability-config:read。")
    public ApiResponse<List<AiplatformCapabilityCandidateResponse>> candidates(
            @PathVariable String capabilityKey) {
        return ApiResponse.ok(capabilityConfigAppService.listCandidates(capabilityKey));
    }

    @PostMapping("/{capabilityKey}/candidates")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:capability-config:create",
            name = "AI 平台 / 能力配置创建",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "候选增（追加/插位；编排留痕）——透传 aiplatform",
            description = "新候选入队：providerKey 必填（缺省 400 <strong>PRJ_096</strong>＝4096）、"
                    + "须已在供应商账号面建行（不存在 400 <strong>PRJ_071</strong>＝4071）、账号行"
                    + "队列内唯一（重复 409 <strong>PRJ_099</strong>＝4099）；priority 缺省＝追加队尾、"
                    + "显式 1..队尾+1＝插位（<strong>既有候选顺移</strong>，越界 400 "
                    + "<strong>PRJ_098</strong>＝4098）；enabled 缺省 true。能力不存在 404 "
                    + "<strong>PRJ_095</strong>（4095）。<strong>回执＝整队列</strong>（编排结果一次"
                    + "可见）。变更下一次调用即生效（不发版不重启，进行中的那一轮不受影响）。"
                    + "X-User-Id/X-User-Name 透传头必留痕（缺头 400 <strong>PRJ_034</strong>＝4034）。")
    public ApiResponse<List<AiplatformCapabilityCandidateResponse>> add(
            @PathVariable String capabilityKey,
            @RequestBody AiplatformCapabilityCandidateCreateCommand command) {
        return ApiResponse.ok(capabilityConfigAppService.addCandidate(capabilityKey, command));
    }

    @PutMapping("/{capabilityKey}/candidates/{priority}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:capability-config:update",
            name = "AI 平台 / 能力配置维护",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "候选改（换指向/启停/移动排序；寻址＝队列序；留痕）——透传 aiplatform",
            description = "寻址＝队列序（无行 404 <strong>PRJ_097</strong>＝4097）：providerKey/"
                    + "enabled/priority 各自<strong>缺省＝保持现值</strong>；priority＝移动目标队列序"
                    + "（区间顺移补位，越界 400 <strong>PRJ_098</strong>＝4098）；换指向撞既有账号 409 "
                    + "<strong>PRJ_099</strong>（4099）、账号不存在 400 <strong>PRJ_071</strong>"
                    + "（4071）。同值幂等零写入零留痕；回滚＝留痕旧值快照写回（一次新编排留新痕）。"
                    + "能力不存在 404 <strong>PRJ_095</strong>（4095）。<strong>回执＝整队列</strong>。"
                    + "缺省肢在 wire 请求体上保真（null 出站在场＝保持现值，不臆造默认值）。"
                    + "X-User-Id/X-User-Name 必留痕（缺头 400 <strong>PRJ_034</strong>＝4034）。"
                    + "HTTP <strong>PUT</strong> 动词。")
    public ApiResponse<List<AiplatformCapabilityCandidateResponse>> update(
            @PathVariable String capabilityKey, @PathVariable int priority,
            @RequestBody AiplatformCapabilityCandidateUpdateCommand command) {
        return ApiResponse.ok(capabilityConfigAppService.updateCandidate(capabilityKey, priority, command));
    }

    @DeleteMapping("/{capabilityKey}/candidates/{priority}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:capability-config:delete",
            name = "AI 平台 / 能力配置删除",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "候选删（顺移补位；编排留痕）——透传 aiplatform",
            description = "删该队列序的候选（无行 404 <strong>PRJ_097</strong>＝4097），后续候选"
                    + "<strong>顺移补位</strong>。能力队列<strong>允许删空</strong>（无可用供应商时该"
                    + "能力不可用，不设单独能力总开关）。能力不存在 404 <strong>PRJ_095</strong>"
                    + "（4095）。删成留痕 new 全 null。<strong>回执＝整队列</strong>（压实结果一次"
                    + "可见）。X-User-Id/X-User-Name 必留痕（缺头 400 <strong>PRJ_034</strong>＝4034）。"
                    + "HTTP <strong>DELETE</strong> 动词。")
    public ApiResponse<List<AiplatformCapabilityCandidateResponse>> delete(
            @PathVariable String capabilityKey, @PathVariable int priority) {
        return ApiResponse.ok(capabilityConfigAppService.deleteCandidate(capabilityKey, priority));
    }

    @GetMapping("/{capabilityKey}/traces")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:capability-config:read",
            name = "AI 平台 / 能力配置查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "候选编排留痕读面（操作者＋前后快照，倒序最近先）——透传 aiplatform",
            description = "该能力候选全部编排留痕按时间倒序（<strong>最近先</strong>）："
                    + "<strong>身份轴前后快照</strong>（新增痕 old 全 null、删除痕 new 全 null、"
                    + "移动/启停/换指向＝同身份 priority/enabled 前后可见）＋操作者＋时刻；"
                    + "append-only 跨行存活。能力不存在或不是独立接口类能力 404 <strong>PRJ_095</strong>"
                    + "（数字业务码 4095）。留痕读面复用 capability-config:read。")
    public ApiResponse<List<AiplatformCapabilityCandidateTraceResponse>> traces(
            @PathVariable String capabilityKey) {
        return ApiResponse.ok(capabilityConfigAppService.listTraces(capabilityKey));
    }
}
