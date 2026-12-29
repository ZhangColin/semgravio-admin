package com.semgravio.admin.aiplatform.endpoints.controller;

import java.util.Set;

import com.cartisan.core.context.RequestContext;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.web.response.ApiResponse;
import com.semgravio.admin.aiplatform.application.AiplatformWorkbenchAppService;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse;
import com.semgravio.admin.application.AdminUserPermissionAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 平台工作台控制器——待办聚合单读口（父 spec #160 第 6 节「工作台」，issue #166）。
 *
 * <p>{@code GET /api/admin/aiplatform/workbench/overview}：平台无聚合接口，BFF 用各域既有
 * 清单/计数口组合六类待办块——待核验付款凭证（{@code payment-nodes/pending} 的 total）、
 * 待审核数据标注（{@code sediment-drafts?status=1} 的 total）、供应商余额告警
 * （{@code balance-alerts}）、资源异常（{@code resources/overview} 无主/在册失联）、保持运行
 * 启动中项目（{@code projects?keepRunning=true&containerStatus=2} 的 total）、处理中合同/订单
 * （{@code contracts}/{@code orders} 状态筛选 total）；每块含数量、跳转入口（admin-web 路由＋
 * 筛选查询）与前若干条预览（至多 5 条）。</p>
 *
 * <p><strong>登录即可访问，无新权限码</strong>：本端点只挂 {@code @RequireAuth}，不挂
 * {@code @RequirePermission}（沿用原首页口径）；块过滤不靠本端点鉴权码，而由控制器读取调用者
 * 权限码（{@link AdminUserPermissionAppService#getPermissions}；超管按框架 bypass 口径
 * {@link AdminUserPermissionAppService#isSuperAdmin} 视为全读码）传入
 * {@link AiplatformWorkbenchAppService}——无对应读码的块不查询来源也不返回（字段省略）。</p>
 *
 * <p><strong>来源不可用降级并记录</strong>：单块来源（或合同/订单子来源）下游不可用时该块
 * {@code degraded=true}、{@code count}/{@code items} 为 null，{@code error} 携带下游错误信封
 * 原值（{@code httpStatus}/{@code code}/{@code message} 原样不映射，非信封异常仅消息原值），
 * 服务端 warn 日志记录；整响应仍 200、其余块照常返回。未登录 401（{@code @RequireAuth}）。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/workbench")
@Validated
@Tag(name = "Admin Aiplatform Workbench", description = "AI 平台 · 工作台（待办聚合）")
public class AiplatformWorkbenchController {

    private final AiplatformWorkbenchAppService workbenchAppService;
    private final AdminUserPermissionAppService adminUserPermissionAppService;

    public AiplatformWorkbenchController(
            AiplatformWorkbenchAppService workbenchAppService,
            AdminUserPermissionAppService adminUserPermissionAppService) {
        this.workbenchAppService = workbenchAppService;
        this.adminUserPermissionAppService = adminUserPermissionAppService;
    }

    @GetMapping("/overview")
    @RequireAuth
    @Operation(summary = "工作台待办聚合总览（登录即可见，按调用者读码过滤块）——BFF 组合六类待办块",
            description = "平台后台工作台首页数据：平台无聚合接口，BFF 用各域既有清单/计数口组合<strong>"
                    + "六类待办块</strong>：① 待核验付款凭证（平台 GET payment-nodes/pending 的 total＋前"
                    + "若干条，需 payment:read）；② 待审核数据标注（sediment-drafts?status=1 的 total＋前"
                    + "若干条，需 sediment-draft:read）；③ 供应商余额告警（balance-alerts 告警行，需 "
                    + "provider-account:read）；④ 资源异常（resources/overview 无主/在册失联，需 "
                    + "resource:read）；⑤ 保持运行启动中项目（projects?keepRunning=true&containerStatus=2 "
                    + "的 total＋前若干条，需 project:read）；⑥ 处理中合同/订单（contracts/orders 清单 "
                    + "status=1,2,3 的 total＋前若干条，需 contract:read 与/或 order:read——只含调用者有"
                    + "读码的子块）。每块含数量 count、跳转入口 entry（admin-web 路由 routePath＋筛选"
                    + "查询 query）与前若干条 items（至多 5 条，行形状与各域清单行同形）。<strong>登录"
                    + "即可访问，无新权限码</strong>（只挂 @RequireAuth；未登录 401）——按调用者读码过滤"
                    + "块，无对应读码的块字段不出现（超管按框架 bypass 视为全读码可见）。<strong>来源"
                    + "不可用降级并记录</strong>：单块来源下游不可用时该块 degraded=true、count/items 为 "
                    + "null、error 携下游错误信封原值（httpStatus/code/message 原样不映射），服务端 warn "
                    + "日志记录；整响应仍 200、其余块照常返回。资源面从未采样（orphans 为 null）不作"
                    + "降级：count 为 null（缺测≠零）。")
    public ApiResponse<AiplatformWorkbenchOverviewResponse> overview() {
        return ApiResponse.ok(workbenchAppService.overview(callerPermissionCodes()));
    }

    /**
     * 调用者权限码：超管（{@code SUPER_ADMIN} 角色）按框架 bypass 口径注入全来源读码；
     * 其他登录用户取启用角色权限并集（未登录由 {@code @RequireAuth} 在拦截器层挡 401）。
     */
    private Set<String> callerPermissionCodes() {
        Long userId = RequestContext.getUserId();
        if (userId == null) {
            return Set.of();
        }
        if (adminUserPermissionAppService.isSuperAdmin(userId)) {
            return AiplatformWorkbenchAppService.ALL_SOURCE_READ_PERMISSIONS;
        }
        return Set.copyOf(adminUserPermissionAppService.getPermissions(userId));
    }
}
