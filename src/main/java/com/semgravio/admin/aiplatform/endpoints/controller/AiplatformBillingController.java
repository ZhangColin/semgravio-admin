package com.semgravio.admin.aiplatform.endpoints.controller;

import java.util.List;

import com.semgravio.admin.aiplatform.application.AiplatformBillingAppService;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingAdjustParamCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingReselectSourceCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingActionRecordResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingActionResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingEntryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingParamResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingPoolResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectBillingResponse;
import com.semgravio.admin.constants.AdminScopes;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.security.annotation.RequirePermission;
import com.cartisan.web.response.ApiResponse;
import com.cartisan.web.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 平台余额与流水控制器——BFF 余额与流水域（父 spec #160 第 6 节「余额与流水」，issue #163）：
 * 余额池/流水/操作记录/计费参数/项目资金五读口＋计费参数调整与项目扣减源调整两写口。
 *
 * <p>读口均挂 {@code billing:read}，出站对齐平台最终契约（#750/#751）：余额池清单
 * {@code /api/backoffice/billing/pools}、流水清单 {@code /api/backoffice/billing/entries}、
 * 运营操作记录 {@code /api/backoffice/billing/actions}、计费参数清单
 * {@code /api/backoffice/billing/params}、项目余额与扣减源只读
 * {@code /api/backoffice/projects/{projectId}/billing}（项目不存在/畸形 id 404 PRJ_001 原样透传）。</p>
 *
 * <p>两写口各一码：计费运营参数调整 {@code billing:param}（{@code POST /billing/params/{paramKey}}）、
 * 项目扣减源调整 {@code billing:deduction-source}
 * （{@code POST /projects/{projectId}/billing/deduction-source}，出站仍为平台原路径
 * {@code /api/backoffice/billing/projects/{projectId}/deduction-source}）。原 BFF 混合路径
 * {@code /billing/projects/{projectId}/deduction-source} 已删除（无兼容期）。操作者身份由框架
 * {@code OpenApiClient} 自动透传 {@code X-User-Id/X-User-Name} 出站头落 append-only 留痕——
 * 平台 #754 起缺任一 400 BILL_028（8028），由 provider 裁决原样透传。</p>
 *
 * <p>错误经 {@code AiplatformUpstreamErrorAdvice} 原样透传：BILL 域码 8（BILL_nnn→8nnn，如
 * 404 BILL_015→8015、400 BILL_016→8016）、PRJ 域码 4（PRJ_001→4001）。分页 1-based 直传零换算、
 * 回显 provider 回报值；金额单位分。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform")
@Validated
@Tag(name = "Admin Aiplatform Billing", description = "AI 平台 · 余额与流水（余额池/流水/操作记录/计费参数/项目资金与扣减源）")
public class AiplatformBillingController {

    private final AiplatformBillingAppService billingAppService;

    public AiplatformBillingController(AiplatformBillingAppService billingAppService) {
        this.billingAppService = billingAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏）；错误码以 description 文档化（BILL_*、PRJ_001 等）。

    @GetMapping("/billing/pools")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:billing:read",
            name = "AI 平台 / 余额与流水查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "余额池清单（分页，新在前）——透传 aiplatform billing/pools",
            description = "全平台余额池总览，新在前（id 倒序，服务端定死）。可选筛选：kind（Integer code："
                    + "1=账户池 2=项目池；非法码 400 带合法取值表原样透传）、keyword（账户池按所属"
                    + "账号显示名或任一登录标识、项目池按项目名包含匹配，大小写不敏感，空白视同不筛）。"
                    + "行字段：poolId、kind（1=账户池 2=项目池）、kindName、accountId／accountName"
                    + "（仅账户池有值）、projectId／projectName（仅项目池有值，名称软引用缺档 null）、"
                    + "balance（分，可为负）、currency（v1 恒 CNY）。page 1 基（缺省 1）、size 缺省 20"
                    + "（上界 100），无命中空页 200。只读不写表。")
    public ApiResponse<PageResponse<AiplatformBillingPoolResponse>> pools(
            @RequestParam(required = false) Integer kind,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(billingAppService.listPools(kind, keyword, page, size));
    }

    @GetMapping("/billing/entries")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:billing:read",
            name = "AI 平台 / 余额与流水查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "流水清单（分页，新在前）——透传 aiplatform billing/entries",
            description = "全平台流水对账面，新在前（id 倒序，服务端定死）。可选筛选可组合：poolId（池 id "
                    + "精确）、accountId（该账户池全部流水，含为项目扣减的行）、projectId（项目 id 等于"
                    + "该项目的流水，含账户池扣减到该项目与项目池自身流水）、kind（Integer code：1=入账 "
                    + "2=扣减 3=调整；非法码 400 带合法取值表原样透传）。非数值/查无过滤值＝空页 200。"
                    + "行字段：entryId、poolId、kind、kindName、source／sourceName（仅入账行有值："
                    + "1=自助充值 2=赠送 3=手动充值；扣减与调整行为 null）、amount（带符号：入账正、"
                    + "扣减负、调整可正可负）、balanceAfter（变动后余额，可负）、currency、accountId／"
                    + "accountName（仅账户池流水）、projectId／projectName（流水上的项目，项目缺档 "
                    + "null）、note、operatorId、operatorName、createdAt。page 1 基（缺省 1）、size "
                    + "缺省 20（上界 100）。只读不写表。")
    public ApiResponse<PageResponse<AiplatformBillingEntryResponse>> entries(
            @RequestParam(required = false) String poolId,
            @RequestParam(required = false) String accountId,
            @RequestParam(required = false) String projectId,
            @RequestParam(required = false) Integer kind,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(billingAppService.listEntries(poolId, accountId, projectId, kind, page, size));
    }

    @GetMapping("/billing/actions")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:billing:read",
            name = "AI 平台 / 余额与流水查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "运营操作记录清单（分页，新在前）——透传 aiplatform billing/actions",
            description = "全平台后台运营动作留痕清单，新在前（id 倒序，服务端定死）。可选筛选可组合："
                    + "actionType（Integer code：1=赠送 2=手动充值 3=余额调整 4=扣减源调整；非法码 400 "
                    + "带合法取值表原样透传）、accountId（动作账户锚精确；非数值/查无＝空页 200）、"
                    + "projectId（动作项目锚精确；非数值/查无＝空页 200）。行字段：id、actionType、"
                    + "actionTypeName、accountId／accountName、projectId／projectName、poolId（扣减源"
                    + "调整为 null）、amount（分；赠送/充值恒正、调整带符号、源调整 null）、"
                    + "balanceBefore／balanceAfter（变动前后池余额快照，分；源调整 null）、detail（动作"
                    + "明细原样：手动充值=receivedAmount/receivedAt/evidence；余额调整=reason；扣减源"
                    + "调整=oldSource/oldSourceName/oldAccountId/newSource/newSourceName/newAccountId；"
                    + "赠送=null）、operatorId、operatorName、createdAt。page 1 基（缺省 1）、size 缺省 "
                    + "20（上界 100）。只读不写表。")
    public ApiResponse<PageResponse<AiplatformBillingActionRecordResponse>> actions(
            @RequestParam(required = false) Integer actionType,
            @RequestParam(required = false) String accountId,
            @RequestParam(required = false) String projectId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(billingAppService.listActions(actionType, accountId, projectId, page, size));
    }

    @GetMapping("/billing/params")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:billing:read",
            name = "AI 平台 / 余额与流水查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "计费参数清单（不分页全量）——透传 aiplatform billing/params",
            description = "全量计费运营参数现值行，不分页（data 直接是数组），按 paramKey 升序服务端"
                    + "定死。行字段：paramKey（参数键，如 conversion_rate）、paramValue（参数值，无量纲"
                    + "正数）、operatorId／operatorName（最近调整操作者，存量种子行/早期无操作者写入为 null）、"
                    + "updatedAt（最近更新时间）。初始 conversion_rate 可见。只读不写表。")
    public ApiResponse<List<AiplatformBillingParamResponse>> params() {
        return ApiResponse.ok(billingAppService.listParams());
    }

    @GetMapping("/projects/{projectId}/billing")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:billing:read",
            name = "AI 平台 / 余额与流水查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "项目余额与扣减源只读——透传 aiplatform projects/{projectId}/billing",
            description = "项目账务概览：projectId、pool（项目余额池：poolId／balance／currency，从未"
                    + "入池为 null）、deductionSource（1=账户余额 2=项目余额；未选为 null）、"
                    + "deductionSourceName、sourceAccountId／sourceAccountName（选账户源时的账户定格"
                    + "与显示名，未选/项目源为 null）、sourceSelectedAt（选定/最近调整时点，未选为 "
                    + "null）、flippedAt（付费翻转时点，null＝试用）、paid（true＝已翻转付费）。从未"
                    + "入池/未选源各字段为 null 不报错；项目不存在或畸形 id 404 <strong>PRJ_001</strong>"
                    + "（数字业务码 4001）原样透传。全只读，不修改任何业务状态。")
    public ApiResponse<AiplatformProjectBillingResponse> projectBilling(@PathVariable String projectId) {
        return ApiResponse.ok(billingAppService.projectBilling(projectId));
    }

    @PostMapping("/projects/{projectId}/billing/deduction-source")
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
                    + "回执＝动作回执六件。原 BFF 混合路径 /billing/projects/{projectId}/deduction-source 已删除"
                    + "（无兼容期）。")
    public ApiResponse<AiplatformBillingActionResponse> reselectDeductionSource(
            @PathVariable Long projectId, @RequestBody AiplatformBillingReselectSourceCommand command) {
        return ApiResponse.ok(billingAppService.reselectDeductionSource(projectId, command));
    }

    @PostMapping("/billing/params/{paramKey}")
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
