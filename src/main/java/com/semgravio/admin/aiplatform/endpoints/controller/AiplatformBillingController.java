package com.semgravio.admin.aiplatform.endpoints.controller;

import com.semgravio.admin.aiplatform.application.AiplatformBillingAppService;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingAdjustParamCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingBalanceAdjustCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingGrantCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingManualTopupCommand;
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
 * AI 平台账户运营控制器——BFF 账户运营域五写端点（父 spec #137 阶段 7，issue #144，镜像 provider
 * aiplatform #535 计费⑤／ADR-0047「后台账户运营」的 {@code BackofficeBillingController}）：赠送、
 * 手动充值录入、余额调整、扣减源调整、计费运营参数调整。
 *
 * <p>北向路径逐字镜像 aiplatform {@code /api/backoffice/billing/**}（前缀换
 * {@code /api/admin/aiplatform}）。账户与余额归 provider business.billing——admin 不持余额不做账，
 * 账务守卫（目标恰选其一、金额正负、凭证三字段必填、池是否已存在、扣减源码取值、参数键存在性）全由
 * provider 裁决，BFF 零推导零校验。错误经 {@code AiplatformUpstreamErrorAdvice} 原样透传（BILL 域码 8：
 * BILL_nnn→8nnn，如 400 BILL_001→8001、404 BILL_022→8022）。</p>
 *
 * <p>权限码：五写口各一码 {@code billing:grant/manual-topup/adjust/deduction-source/param}——赠送权、
 * 录入权、动账纠错权、改扣减源权、动价权独立授受（每写口一码最小授权，互不串）。<strong>零读面、
 * 不立菜单叶</strong>（平台无账户运营读面，操作入口位置由 admin-web 定夺）。写口操作者身份由框架
 * {@code OpenApiClient} 自动透传 {@code X-User-Id/X-User-Name} 出站头落 append-only 留痕——
 * <strong>缺头落空 NULL</strong>（provider 账户运营面无操作者守卫、照常受理，admin 同样不拦；区别于
 * PRJ 域写口「缺头 400 PRJ_034」）。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/billing")
@Validated
@Tag(name = "Admin Aiplatform Billing", description = "AI 平台 · 账户运营（赠送/手动充值录入/余额调整/扣减源调整/计费运营参数——写口留痕）")
public class AiplatformBillingController {

    private final AiplatformBillingAppService billingAppService;

    public AiplatformBillingController(AiplatformBillingAppService billingAppService) {
        this.billingAppService = billingAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏）；错误码以 description 文档化（BILL_001~024 等）。

    @PostMapping("/grant")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:billing:grant",
            name = "AI 平台 / 账户赠送",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "赠送（默认入账户池、可指定项目池）——透传 aiplatform",
            description = "入账＋流水＋动作留痕三行同事务；向项目池入账即选定该项目扣减源（动作即选择）。"
                    + "目标账户与项目恰选其一（双缺省/双给 400 <strong>BILL_001</strong>＝数字业务码 "
                    + "8001）；金额缺省或非正 400 <strong>BILL_002</strong>＝8002；备注超 500 字 400 "
                    + "<strong>BILL_006</strong>＝8006。X-User-Id/X-User-Name 透传头自动落痕"
                    + "（<strong>缺头落空 NULL</strong>——账户运营面无操作者守卫，区别于 PRJ 域写口）。"
                    + "回执＝动作回执六件（留痕行/流水行/池三个行标识＋动作后余额）。账户运营零读面不立菜单叶，"
                    + "操作入口位置由 admin-web 定夺。")
    public ApiResponse<AiplatformBillingActionResponse> grant(
            @RequestBody AiplatformBillingGrantCommand command) {
        return ApiResponse.ok(billingAppService.grant(command));
    }

    @PostMapping("/manual-topups")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:billing:manual-topup",
            name = "AI 平台 / 手动充值录入",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "手动充值录入（对公转账——仿凭证核验留痕）——透传 aiplatform",
            description = "实到金额/到账时间/依据三字段<strong>必填</strong>（任一缺失即拒 400 "
                    + "<strong>BILL_021</strong>＝数字业务码 8021、零副作用——必填即拒单一口径）；"
                    + "核验字段随动作明细落痕。入账口径与赠送同（项目池入账即选源；目标不恰一 400 "
                    + "<strong>BILL_001</strong>＝8001）；备注缺省由 provider 落「对公转账手动充值」"
                    + "（超 500 字 400 <strong>BILL_006</strong>＝8006）。实到金额显式非正 400 "
                    + "<strong>BILL_002</strong>＝8002。X-User-Id/X-User-Name 透传头自动落痕"
                    + "（<strong>缺头落空 NULL</strong>）。回执＝动作回执六件。")
    public ApiResponse<AiplatformBillingActionResponse> manualTopup(
            @RequestBody AiplatformBillingManualTopupCommand command) {
        return ApiResponse.ok(billingAppService.recordManualTopup(command));
    }

    @PostMapping("/adjustments")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:billing:adjust",
            name = "AI 平台 / 余额调整",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "余额调整（平台故障退款返还与纠错同载体）——透传 aiplatform",
            description = "目标池必须已存在（从未入账 404 <strong>BILL_022</strong>＝数字业务码 8022"
                    + "——调整不是入账，先走入账）；调整额非零带符号（正＝补入/返还、负＝追回；"
                    + "缺省或 0 400 <strong>BILL_003</strong>＝8003）；原因<strong>必填</strong>"
                    + "（缺失或空白 400 <strong>BILL_005</strong>＝8005，超 500 字 400 "
                    + "<strong>BILL_006</strong>＝8006）；目标不恰一 400 <strong>BILL_001</strong>"
                    + "＝8001。池变动＋流水调整行＋动作留痕三行同事务。X-User-Id/X-User-Name 透传头"
                    + "自动落痕（<strong>缺头落空 NULL</strong>）。回执＝动作回执六件。")
    public ApiResponse<AiplatformBillingActionResponse> adjust(
            @RequestBody AiplatformBillingBalanceAdjustCommand command) {
        return ApiResponse.ok(billingAppService.adjustBalance(command));
    }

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
                    + "X-User-Id/X-User-Name 透传头自动落痕（<strong>缺头落空 NULL</strong>）。"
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
                    + "透传头自动落痕（<strong>缺头落空 NULL</strong>）。回执 data null（信封即回执，"
                    + "无回读面）。")
    public ApiResponse<Void> adjustParam(
            @PathVariable String paramKey, @RequestBody AiplatformBillingAdjustParamCommand command) {
        billingAppService.adjustParam(paramKey, command);
        return ApiResponse.ok();
    }
}
