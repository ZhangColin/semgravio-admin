package com.semgravio.admin.aiplatform.endpoints.controller;

import com.semgravio.admin.aiplatform.application.AiplatformBillingAppService;
import com.semgravio.admin.aiplatform.application.AiplatformUserAppService;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingBalanceAdjustCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingGrantCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingManualTopupCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingActionRecordResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingActionResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingEntryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUserDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUserSummaryResponse;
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
 * AI 平台用户控制器——BFF 平台用户运营面（父 spec #160 第 6 节「平台用户」，issue #162）：
 * 列表/详情/名下项目/流水/操作记录五读口＋赠送/手动充值/余额调整三动账写口。
 *
 * <p>读口挂 {@code user:read}（平台用户域读码），出站对齐平台最终契约（#745/#750/#751）：
 * 账号清单/详情 {@code /api/backoffice/accounts**}；名下项目组合平台项目清单
 * {@code ownerAccountId} 精确筛选；流水 {@code /api/backoffice/billing/entries?accountId=}；
 * 操作记录 {@code /api/backoffice/billing/actions?accountId=}。错误经
 * {@code AiplatformUpstreamErrorAdvice} 原样透传（IDN 域码 6：IDN_004→6004 等）。</p>
 *
 * <p>三动账写口走用户路径 {@code /users/{accountId}/billing/grant|manual-topups|adjustments}，
 * 出站映射到平台原路径 {@code /api/backoffice/billing/grant|manual-topups|adjustments}（带
 * accountId 单目标、projectId 恒 null），敏感码 {@code billing:grant/manual-topup/adjust} 分别
 * 授受；操作者头经框架自动透传（缺任一 400 BILL_028 原样透传）；回执＝动作回执六件。原 BFF
 * 混合写口 {@code /billing/grant|manual-topups|adjustments} 已删除（无兼容期）。分页 1-based
 * 直传零换算、回显 provider 回报值；金额单位分。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/users")
@Validated
@Tag(name = "Admin Aiplatform User", description = "AI 平台 · 平台用户（列表/详情/名下项目/流水/操作记录与动账三写口）")
public class AiplatformUserController {

    private final AiplatformUserAppService userAppService;
    private final AiplatformBillingAppService billingAppService;

    public AiplatformUserController(AiplatformUserAppService userAppService,
                                    AiplatformBillingAppService billingAppService) {
        this.userAppService = userAppService;
        this.billingAppService = billingAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏）；错误码以 description 文档化（IDN_004、BILL_* 等）。

    @GetMapping
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:user:read",
            name = "AI 平台 / 平台用户查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "平台用户清单（关键词搜索，分页）——透传 aiplatform",
            description = "平台账号清单：仅列平台账号（idn_accounts），不含访客；新账号在前（TSID 倒序，"
                    + "服务端定死）。keyword 可选，匹配显示名或任一登录标识（包含匹配、大小写不敏感；"
                    + "缺省/空白＝全量）。行字段：accountId（TSID 十进制字符串，唯一寻址键）、"
                    + "displayName、loginIdentifiers（登录标识列表：provider 1=OIDC 2=EMAIL 3=PHONE、"
                    + "providerName 方式名、identifier 标识原文）、language、createdAt、balance（账户池"
                    + "余额，分；无池为 0）、projectCount（名下项目数，含已归档）。page 1 基（缺省 1）、"
                    + "size 缺省 20（上界 100），回显 provider 回报值。绑定裁决：非整数 page/size 在"
                    + "本服务绑定层 404（不到 provider）。")
    public ApiResponse<PageResponse<AiplatformUserSummaryResponse>> users(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(userAppService.list(keyword, page, size));
    }

    @GetMapping("/{accountId}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:user:read",
            name = "AI 平台 / 平台用户查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "平台用户详情（按 accountId）——透传 aiplatform",
            description = "按稳定寻址键 accountId 查平台用户详情：清单字段全量（accountId、displayName、"
                    + "loginIdentifiers（provider 1=OIDC 2=EMAIL 3=PHONE＋providerName＋identifier）、"
                    + "language、createdAt、balance（分；无池为 0）、projectCount（含已归档））＋"
                    + "activeProjectCount（进行中项目数）＋archivedProjectCount（已归档项目数）。"
                    + "accountId 不存在或非数值 404 <strong>IDN_004</strong>（数字业务码 6004）原样透传。"
                    + "只读不写表。")
    public ApiResponse<AiplatformUserDetailResponse> detail(@PathVariable String accountId) {
        return ApiResponse.ok(userAppService.detail(accountId));
    }

    @GetMapping("/{accountId}/projects")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:user:read",
            name = "AI 平台 / 平台用户查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "平台用户名下项目（分页）——项目清单 ownerAccountId 精确筛选组合",
            description = "BFF 用平台项目清单 ownerAccountId 精确筛选组合出该账号名下项目（含归档）；"
                    + "行与项目清单同形（id/name/归属人/type/typeName/status/statusName/archived/"
                    + "createdAt/updatedAt/keepRunning）。查无/非数值 accountId 返回空清单 200（provider "
                    + "裁决，非错误）。page 1 基（缺省 1）、size 缺省 20（上界 100），回显 provider 回报值。"
                    + "只读不写表。")
    public ApiResponse<PageResponse<AiplatformProjectSummaryResponse>> projects(
            @PathVariable String accountId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(userAppService.listProjects(accountId, page, size));
    }

    @GetMapping("/{accountId}/billing/entries")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:user:read",
            name = "AI 平台 / 平台用户查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "平台用户流水（分页，新在前）——透传 aiplatform billing/entries?accountId=",
            description = "平台流水清单按 accountId 筛选（该账户池全部流水，含为项目扣减的行），新在前"
                    + "（id 倒序，服务端定死）。行字段：entryId、poolId、kind（1=入账 2=扣减 3=调整）、"
                    + "kindName、source／sourceName（仅入账行有值：1=自助充值 2=赠送 3=手动充值；扣减与"
                    + "调整行为 null）、amount（分，带符号：入账正、扣减负、调整可正可负）、balanceAfter"
                    + "（分，可负）、currency、accountId／accountName（仅账户池流水）、projectId／"
                    + "projectName（扣减必有，项目池入账/调整也有）、note、operatorId、operatorName、"
                    + "createdAt。非数值/查无过滤值＝空页 200。page 1 基（缺省 1）、size 缺省 20"
                    + "（上界 100）。只读不写表。")
    public ApiResponse<PageResponse<AiplatformBillingEntryResponse>> billingEntries(
            @PathVariable String accountId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(userAppService.listBillingEntries(accountId, page, size));
    }

    @GetMapping("/{accountId}/billing/actions")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:user:read",
            name = "AI 平台 / 平台用户查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "平台用户运营操作记录（分页，新在前）——透传 aiplatform billing/actions?accountId=",
            description = "全平台后台运营动作留痕清单按账户锚 accountId 筛选，新在前（id 倒序，服务端"
                    + "定死）。行字段：id、actionType（1=赠送 2=手动充值 3=余额调整 4=扣减源调整）、"
                    + "actionTypeName、accountId／accountName、projectId／projectName、poolId、amount"
                    + "（分；赠送/充值恒正、调整带符号、扣减源调整为 null）、balanceBefore／balanceAfter"
                    + "（变动前后池余额快照，分）、detail（动作明细原样：手动充值=receivedAmount/"
                    + "receivedAt/evidence；余额调整=reason；扣减源调整=oldSource/oldSourceName/"
                    + "oldAccountId/newSource/newSourceName/newAccountId；赠送=null）、operatorId、"
                    + "operatorName、createdAt。非数值/查无过滤值＝空页 200。page 1 基（缺省 1）、"
                    + "size 缺省 20（上界 100）。只读不写表。")
    public ApiResponse<PageResponse<AiplatformBillingActionRecordResponse>> billingActions(
            @PathVariable String accountId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(userAppService.listBillingActions(accountId, page, size));
    }

    @PostMapping("/{accountId}/billing/grant")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:billing:grant",
            name = "AI 平台 / 账户赠送",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "用户账户赠送（单目标入该账户池）——透传 aiplatform",
            description = "给指定平台用户的账户池赠送（入账＋流水＋动作留痕三行同事务）：账户 id 由路径 "
                    + "accountId 携带，出站映射到平台原路径 /api/backoffice/billing/grant 的 accountId "
                    + "单目标（projectId 恒 null）；账户池惰性建（首笔入账才出现）。金额缺省或非正 400 "
                    + "<strong>BILL_002</strong>＝数字业务码 8002；备注超 500 字 400 <strong>BILL_006</strong>"
                    + "＝8006。X-User-Id/X-User-Name 透传头自动落痕，缺任一 400 <strong>BILL_028</strong>"
                    + "＝8028。回执＝动作回执六件（actionId/actionType/actionTypeName/entryId/poolId/"
                    + "balanceAfter）。原混合写口 /billing/grant 已删除（无兼容期）。")
    public ApiResponse<AiplatformBillingActionResponse> grant(
            @PathVariable Long accountId, @RequestBody AiplatformBillingGrantCommand command) {
        return ApiResponse.ok(billingAppService.grant(accountId, command));
    }

    @PostMapping("/{accountId}/billing/manual-topups")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:billing:manual-topup",
            name = "AI 平台 / 手动充值录入",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "用户账户手动充值录入（对公转账——仿凭证核验留痕）——透传 aiplatform",
            description = "给指定平台用户的账户池录入对公转账手动充值：账户 id 由路径 accountId 携带，"
                    + "出站映射到平台原路径 /api/backoffice/billing/manual-topups 的 accountId 单目标"
                    + "（projectId 恒 null）。实到金额/到账时间/依据三字段<strong>必填</strong>（任一缺失"
                    + "即拒 400 <strong>BILL_021</strong>＝数字业务码 8021、零副作用）；实到金额显式非正 400 "
                    + "<strong>BILL_002</strong>＝8002；备注缺省由 provider 落「对公转账手动充值」（超 500 "
                    + "字 400 <strong>BILL_006</strong>＝8006）。X-User-Id/X-User-Name 透传头自动落痕，"
                    + "缺任一 400 <strong>BILL_028</strong>＝8028。回执＝动作回执六件。原混合写口 "
                    + "/billing/manual-topups 已删除（无兼容期）。")
    public ApiResponse<AiplatformBillingActionResponse> manualTopup(
            @PathVariable Long accountId, @RequestBody AiplatformBillingManualTopupCommand command) {
        return ApiResponse.ok(billingAppService.recordManualTopup(accountId, command));
    }

    @PostMapping("/{accountId}/billing/adjustments")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:billing:adjust",
            name = "AI 平台 / 余额调整",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "用户账户余额调整（平台故障退款返还与纠错同载体）——透传 aiplatform",
            description = "调整指定平台用户账户池余额：账户 id 由路径 accountId 携带，出站映射到平台原路径 "
                    + "/api/backoffice/billing/adjustments 的 accountId 单目标（projectId 恒 null）。目标"
                    + "账户池必须已存在（从未入账 404 <strong>BILL_022</strong>＝数字业务码 8022——调整"
                    + "不是入账，先走入账）；调整额非零带符号（正＝补入/返还、负＝追回；缺省或 0 400 "
                    + "<strong>BILL_003</strong>＝8003）；原因<strong>必填</strong>（缺失或空白 400 "
                    + "<strong>BILL_005</strong>＝8005，超 500 字 400 <strong>BILL_006</strong>＝8006）。"
                    + "池变动＋流水调整行＋动作留痕三行同事务。X-User-Id/X-User-Name 透传头自动落痕，"
                    + "缺任一 400 <strong>BILL_028</strong>＝8028。回执＝动作回执六件。原混合写口 "
                    + "/billing/adjustments 已删除（无兼容期）。")
    public ApiResponse<AiplatformBillingActionResponse> adjustments(
            @PathVariable Long accountId, @RequestBody AiplatformBillingBalanceAdjustCommand command) {
        return ApiResponse.ok(billingAppService.adjustBalance(accountId, command));
    }
}
