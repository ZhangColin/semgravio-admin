package com.semgravio.admin.aiplatform.application;

import java.util.List;

import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingActionRecordResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingEntryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformLoginIdentifierResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUserDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUserSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingActionRecordWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingEntryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformLoginIdentifierWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUserDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUserSummaryWireResponse;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import com.cartisan.web.response.PageResponse;
import org.springframework.stereotype.Service;

/**
 * aiplatform 平台用户域 BFF 应用服务（父 spec #160 第 6 节「平台用户」，issue #162）——
 * 用户列表/详情/名下项目/流水/操作记录五读口，出站对齐平台最终契约（#745/#750/#751）：
 * 账号清单与详情、项目清单按 ownerAccountId 组合、流水清单按 accountId 筛选、运营操作记录按
 * accountId 筛选。写口（赠送/手动充值/余额调整）归 {@link AiplatformBillingAppService}。
 *
 * <p>admin 作为 BFF 忠实透传：字段逐字映射、分页 1-based 直传零换算、回显取 provider 回报值；
 * 错误经 {@link AiplatformClient} 统一翻译为 {@link AiplatformUpstreamException} 原样透传
 * （IDN 域码 6：IDN_004→6004 等），本层不 try/catch 不映射。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformUserAppService {

    private final AiplatformClient aiplatformClient;
    private final AiplatformProjectAppService projectAppService;

    public AiplatformUserAppService(AiplatformClient aiplatformClient,
                                    AiplatformProjectAppService projectAppService) {
        this.aiplatformClient = aiplatformClient;
        this.projectAppService = projectAppService;
    }

    /**
     * 平台用户清单（分页，新账号在前）——keyword 匹配显示名或任一登录标识（大小写不敏感，由平台
     * 裁决；空白/缺省＝全量）；行带 loginIdentifiers、language、createdAt、balance、projectCount。
     */
    public PageResponse<AiplatformUserSummaryResponse> list(String keyword, int page, int size) {
        PageResponse<AiplatformUserSummaryWireResponse> wirePage =
                aiplatformClient.listAccounts(keyword, page, size);
        List<AiplatformUserSummaryResponse> items = wirePage.items().stream()
                .map(AiplatformUserAppService::toSummary)
                .toList();
        return new PageResponse<>(items, wirePage.total(), wirePage.page(), wirePage.size());
    }

    /**
     * 平台用户详情（按 accountId）——清单字段全量＋activeProjectCount/archivedProjectCount；
     * 不存在或非数值 accountId 的 404 IDN_004 原样透传。
     */
    public AiplatformUserDetailResponse detail(String accountId) {
        return toDetail(aiplatformClient.getAccount(accountId));
    }

    /**
     * 平台用户名下项目（分页）——组合平台项目清单 ownerAccountId 精确筛选，行与项目清单同形。
     */
    public PageResponse<AiplatformProjectSummaryResponse> listProjects(String accountId, int page, int size) {
        return projectAppService.listByOwner(accountId, page, size);
    }

    /**
     * 平台用户流水（分页，新在前）——平台 billing/entries?accountId=（该账户池全部流水，含为项目
     * 扣减的行）；行带入账来源（仅入账行）、带符号金额、变动后余额与账户/项目名称。
     */
    public PageResponse<AiplatformBillingEntryResponse> listBillingEntries(
            String accountId, int page, int size) {
        PageResponse<AiplatformBillingEntryWireResponse> wirePage =
                aiplatformClient.listBillingEntriesByAccount(accountId, page, size);
        List<AiplatformBillingEntryResponse> items = wirePage.items().stream()
                .map(AiplatformUserAppService::toBillingEntry)
                .toList();
        return new PageResponse<>(items, wirePage.total(), wirePage.page(), wirePage.size());
    }

    /**
     * 平台用户运营操作记录（分页，新在前）——平台 billing/actions?accountId=；行带动作种类码/名、
     * 账户/项目锚与名称、池锚、金额、变动前后余额、detail 原样、操作者与时间。
     */
    public PageResponse<AiplatformBillingActionRecordResponse> listBillingActions(
            String accountId, int page, int size) {
        PageResponse<AiplatformBillingActionRecordWireResponse> wirePage =
                aiplatformClient.listBillingActionsByAccount(accountId, page, size);
        List<AiplatformBillingActionRecordResponse> items = wirePage.items().stream()
                .map(AiplatformUserAppService::toBillingActionRecord)
                .toList();
        return new PageResponse<>(items, wirePage.total(), wirePage.page(), wirePage.size());
    }

    private static AiplatformUserSummaryResponse toSummary(AiplatformUserSummaryWireResponse wire) {
        return new AiplatformUserSummaryResponse(
                wire.accountId(), wire.displayName(), toLoginIdentifiers(wire.loginIdentifiers()),
                wire.language(), wire.createdAt(), wire.balance(), wire.projectCount());
    }

    private static AiplatformUserDetailResponse toDetail(AiplatformUserDetailWireResponse wire) {
        return new AiplatformUserDetailResponse(
                wire.accountId(), wire.displayName(), toLoginIdentifiers(wire.loginIdentifiers()),
                wire.language(), wire.createdAt(), wire.balance(), wire.projectCount(),
                wire.activeProjectCount(), wire.archivedProjectCount());
    }

    private static List<AiplatformLoginIdentifierResponse> toLoginIdentifiers(
            List<AiplatformLoginIdentifierWireResponse> wires) {
        if (wires == null) {
            return null;
        }
        return wires.stream()
                .map(w -> new AiplatformLoginIdentifierResponse(
                        w.provider(), w.providerName(), w.identifier()))
                .toList();
    }

    private static AiplatformBillingEntryResponse toBillingEntry(AiplatformBillingEntryWireResponse wire) {
        return new AiplatformBillingEntryResponse(
                wire.entryId(), wire.poolId(), wire.kind(), wire.kindName(),
                wire.source(), wire.sourceName(), wire.amount(), wire.balanceAfter(),
                wire.currency(), wire.accountId(), wire.accountName(),
                wire.projectId(), wire.projectName(), wire.note(),
                wire.operatorId(), wire.operatorName(), wire.createdAt());
    }

    private static AiplatformBillingActionRecordResponse toBillingActionRecord(
            AiplatformBillingActionRecordWireResponse wire) {
        return new AiplatformBillingActionRecordResponse(
                wire.id(), wire.actionType(), wire.actionTypeName(),
                wire.accountId(), wire.accountName(), wire.projectId(), wire.projectName(),
                wire.poolId(), wire.amount(), wire.balanceBefore(), wire.balanceAfter(),
                wire.detail(), wire.operatorId(), wire.operatorName(), wire.createdAt());
    }
}
