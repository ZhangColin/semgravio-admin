package com.semgravio.admin.aiplatform.endpoints.controller;

import com.semgravio.admin.aiplatform.application.AiplatformBillingAppService;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingAdjustParamCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingReselectSourceCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingActionResponse;
import com.semgravio.admin.constants.AdminScopes;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.security.annotation.RequirePermission;
import com.cartisan.web.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 平台账户运营控制器——BFF 账户运营域写端点（父 spec #137 阶段 7，issue #144，镜像 provider
 * aiplatform #535 计费⑤／ADR-0047「后台账户运营」的 {@code BackofficeBillingController}）：
 * 扣减源调整、计费运营参数调整。赠送/手动充值录入/余额调整三写口已迁至平台用户路径
 * {@code /api/admin/aiplatform/users/{accountId}/billing/**}（父 spec #160，issue #162），
 * 原 BFF 混合写口 {@code /billing/grant}、{@code /billing/manual-topups}、
 * {@code /billing/adjustments} 已删除。
 *
 * <p>北向路径逐字镜像 aiplatform {@code /api/backoffice/billing/**}（前缀换
 * {@code /api/admin/aiplatform}）。账户与余额归 provider business.billing——admin 不持余额不做账，
 * 账务守卫（扣减源码取值、参数键存在性）全由 provider 裁决，BFF 零推导零校验。错误经
 * {@code AiplatformUpstreamErrorAdvice} 原样透传（BILL 域码 8：BILL_nnn→8nnn，如 400 BILL_001→8001、
 * 404 BILL_022→8022）。</p>
 *
 * <p>权限码：两写口各一码 {@code billing:deduction-source/param}（改扣减源权、动价权独立授受）。
 * 写口操作者身份由框架 {@code OpenApiClient} 自动透传 {@code X-User-Id/X-User-Name} 出站头落
 * append-only 留痕——平台 #754 起缺任一 400 BILL_028（8028），由 provider 裁决原样透传。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/billing")
@Validated
@Tag(name = "Admin Aiplatform Billing", description = "AI 平台 · 账户运营（扣减源调整/计费运营参数——写口留痕）")
public class AiplatformBillingController {

    private final AiplatformBillingAppService billingAppService;

    public AiplatformBillingController(AiplatformBillingAppService billingAppService) {
        this.billingAppService = billingAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏）；错误码以 description 文档化（BILL_001~028 等）。

    @PostMapping("/projects/{projectId}/deduction-source")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:billing:deduction-source",
            name = "AI 平台 / 扣减源调整",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "扣减源调整（用户选错池的后台救济通道）——透传 aiplatform",
            description = "覆盖既有选定＋操作者留痕（计费态源列＋动作行旧/新源快照）；选「账户余额」"
                    + "（source=1）须带账户定格 accountId（所选账户 id；400 <strong>BILL_009</strong>＝数字业务码 "
                    + "8009）；源码缺失/未知 400 <strong>BILL_024</strong>＝8024（取值 1=账户余额 "
                    + "2=项目余额，Integer code 直通不建枚举）。源调整<strong>不动账</strong>"
                    + "（回执的流水/池/余额三件为 null）。projectId 路径参数透传不预校验。"
                    + "X-User-Id/X-User-Name 透传头自动落痕，缺任一 400 <strong>BILL_028</strong>＝8028。"
                    + "回执＝动作回执六件。")
    public ApiResponse<AiplatformBillingActionResponse> reselectDeductionSource(
            @PathVariable Long projectId, @RequestBody AiplatformBillingReselectSourceCommand command) {
        return ApiResponse.ok(billingAppService.reselectDeductionSource(projectId, command));
    }

    @PostMapping("/params/{paramKey}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:billing:param",
            name = "AI 平台 / 计费运营参数调整",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "计费运营参数调整（全局折算率）——透传 aiplatform",
            description = "键不存在 404 <strong>BILL_015</strong>＝数字业务码 8015；值缺省/非正 400 "
                    + "<strong>BILL_016</strong>＝8016（平台侧参数校验错误族原样透传）。参数行 UPDATE "
                    + "自带操作者留痕（bil_params 非 append-only——参数非流水）；调整只影响此后结算"
                    + "（扣减行带快照不漂移）。paramKey 字符串路径参数透传不预校验。X-User-Id/X-User-Name "
                    + "透传头自动落痕，缺任一 400 <strong>BILL_028</strong>＝8028。回执 data null"
                    + "（信封即回执）。")
    public ApiResponse<Void> adjustParam(
            @PathVariable String paramKey, @RequestBody AiplatformBillingAdjustParamCommand command) {
        billingAppService.adjustParam(paramKey, command);
        return ApiResponse.ok();
    }
}
