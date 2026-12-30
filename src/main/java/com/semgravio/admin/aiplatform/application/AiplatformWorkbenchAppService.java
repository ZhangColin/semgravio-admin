package com.semgravio.admin.aiplatform.application;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformContractQuery;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformOrderQuery;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformProjectQuery;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformSedimentDraftQuery;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformContractSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformOrderSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformPendingPaymentNodeResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountBalanceAlertsResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformResourceOverviewResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformSedimentDraftSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse.InProgressContractsOrdersBlock;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse.InProgressContractsPart;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse.InProgressOrdersPart;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse.KeepRunningStartingProjectsBlock;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse.PendingPaymentVouchersBlock;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse.PendingSedimentDraftsBlock;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse.ProviderBalanceAlertsBlock;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse.ResourceAnomaliesBlock;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse.ResourceAnomalyItem;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse.WorkbenchEntry;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse.WorkbenchUpstreamError;
import com.cartisan.web.response.PageResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * aiplatform 工作台待办聚合 BFF 应用服务（父 spec #160 第 6 节「工作台」，issue #166）。
 *
 * <p>平台无聚合接口：本服务用各域既有 BFF 读口组合六类待办块——待核验付款凭证
 * （{@link AiplatformPaymentAppService#listPendingNodes} 的 total）、待审核数据标注
 * （{@link AiplatformSedimentDraftAppService#list} status=1 的 total）、供应商余额告警
 * （{@link AiplatformProviderAccountAppService#getBalanceAlerts}）、资源异常
 * （{@link AiplatformResourceAppService#overview} 无主/在册失联）、保持运行启动中项目
 * （{@link AiplatformProjectAppService#list} keepRunning=true&containerStatus=2 的 total）、
 * 处理中合同/订单（{@link AiplatformContractAppService#list} status=1,2,3 与
 * {@link AiplatformOrderAppService#list} status=1,2,3 的 total）。</p>
 *
 * <p><strong>按调用者权限过滤块</strong>：由控制器解析调用者读码后传入本服务（超管由控制器
 * 按框架 bypass 口径注入全读码）；无对应读码的块不查询来源也不返回。每块带数量、跳转入口
 * （admin-web 路由＋筛选查询）与前若干条预览（至多 5 条）。</p>
 *
 * <p><strong>来源不可用降级并记录</strong>：单块来源（或合同/订单子来源）抛异常时不让整响应
 * 失败——该块 {@code degraded=true}、{@code count}/{@code items} 为 null、{@code error}
 * 携带下游错误信封原值（{@link AiplatformUpstreamException} 的 httpStatus/envelopeCode/message），
 * 并以 warn 级别记录来源与错误；其余块照常聚合。资源面从未采样（{@code orphans=null}）不当
 * 降级：{@code count=null} 保留「缺测≠零」三态语义。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformWorkbenchAppService {

    private static final Logger log = LoggerFactory.getLogger(AiplatformWorkbenchAppService.class);

    /** 每个块预览条数上限（前若干条）。 */
    public static final int PREVIEW_SIZE = 5;

    /** 块过滤读码（spec #160 第 4 节 46 码体系中的各域读码）。 */
    public static final String PERMISSION_PAYMENT_READ = "admin:aiplatform:payment:read";
    public static final String PERMISSION_SEDIMENT_DRAFT_READ = "admin:aiplatform:sediment-draft:read";
    public static final String PERMISSION_PROVIDER_ACCOUNT_READ = "admin:aiplatform:provider-account:read";
    public static final String PERMISSION_RESOURCE_READ = "admin:aiplatform:resource:read";
    public static final String PERMISSION_PROJECT_READ = "admin:aiplatform:project:read";
    public static final String PERMISSION_CONTRACT_READ = "admin:aiplatform:contract:read";
    public static final String PERMISSION_ORDER_READ = "admin:aiplatform:order:read";

    /** 工作台全部来源读码——超管（框架 bypass）按全可见注入。 */
    public static final Set<String> ALL_SOURCE_READ_PERMISSIONS = Set.of(
            PERMISSION_PAYMENT_READ,
            PERMISSION_SEDIMENT_DRAFT_READ,
            PERMISSION_PROVIDER_ACCOUNT_READ,
            PERMISSION_RESOURCE_READ,
            PERMISSION_PROJECT_READ,
            PERMISSION_CONTRACT_READ,
            PERMISSION_ORDER_READ);

    /** 处理中合同状态集合（六态 1=准备中 2=待核对与签署 3=签署进行中；4 签署完成及 5/6 旁落终态不计）。 */
    private static final List<Integer> IN_PROGRESS_CONTRACT_STATUSES = List.of(1, 2, 3);

    /** 处理中订单状态集合（五态 1=待报价 2=已报价 3=已支付；4 已归档、5 已取消不计）。 */
    private static final List<Integer> IN_PROGRESS_ORDER_STATUSES = List.of(1, 2, 3);

    private static final WorkbenchEntry PAYMENT_ENTRY =
            entry("/aiplatform/payment/pending");
    private static final WorkbenchEntry SEDIMENT_DRAFT_ENTRY =
            entry("/aiplatform/sediment/draft", "status", "1");
    private static final WorkbenchEntry PROVIDER_ACCOUNT_ENTRY =
            entry("/aiplatform/provider/account");
    private static final WorkbenchEntry RESOURCE_ENTRY =
            entry("/aiplatform/resource");
    private static final WorkbenchEntry PROJECT_ENTRY =
            entry("/aiplatform/project", "keepRunning", "true", "containerStatus", "2");
    private static final WorkbenchEntry CONTRACT_ENTRY =
            entry("/aiplatform/contract", "status", "1,2,3");
    private static final WorkbenchEntry ORDER_ENTRY =
            entry("/aiplatform/order", "status", "1,2,3");

    private final AiplatformPaymentAppService paymentAppService;
    private final AiplatformSedimentDraftAppService sedimentDraftAppService;
    private final AiplatformProviderAccountAppService providerAccountAppService;
    private final AiplatformResourceAppService resourceAppService;
    private final AiplatformProjectAppService projectAppService;
    private final AiplatformContractAppService contractAppService;
    private final AiplatformOrderAppService orderAppService;

    public AiplatformWorkbenchAppService(
            AiplatformPaymentAppService paymentAppService,
            AiplatformSedimentDraftAppService sedimentDraftAppService,
            AiplatformProviderAccountAppService providerAccountAppService,
            AiplatformResourceAppService resourceAppService,
            AiplatformProjectAppService projectAppService,
            AiplatformContractAppService contractAppService,
            AiplatformOrderAppService orderAppService) {
        this.paymentAppService = paymentAppService;
        this.sedimentDraftAppService = sedimentDraftAppService;
        this.providerAccountAppService = providerAccountAppService;
        this.resourceAppService = resourceAppService;
        this.projectAppService = projectAppService;
        this.contractAppService = contractAppService;
        this.orderAppService = orderAppService;
    }

    /**
     * 工作台聚合总览（登录即可，按传入读码过滤块）——六类待办块按固定顺序组装：待核验付款
     * 凭证 → 待审核数据标注 → 供应商余额告警 → 资源异常 → 保持运行启动中项目 → 处理中合同/
     * 订单。无对应读码的块字段为 null（北向 {@code NON_NULL} 省略）；无权限的块不触达下游来源。
     * 单块来源不可用按约定降级（{@code degraded=true}＋错误信封原值＋warn 日志），其余块照常。
     *
     * @param callerPermissionCodes 调用者权限码（控制器解析；超管传全读码）
     */
    public AiplatformWorkbenchOverviewResponse overview(Set<String> callerPermissionCodes) {
        Set<String> permissions = callerPermissionCodes == null ? Set.of() : callerPermissionCodes;
        return new AiplatformWorkbenchOverviewResponse(
                LocalDateTime.now(),
                permissions.contains(PERMISSION_PAYMENT_READ) ? pendingPaymentVouchers() : null,
                permissions.contains(PERMISSION_SEDIMENT_DRAFT_READ) ? pendingSedimentDrafts() : null,
                permissions.contains(PERMISSION_PROVIDER_ACCOUNT_READ) ? providerBalanceAlerts() : null,
                permissions.contains(PERMISSION_RESOURCE_READ) ? resourceAnomalies() : null,
                permissions.contains(PERMISSION_PROJECT_READ) ? keepRunningStartingProjects() : null,
                inProgressContractsOrders(permissions.contains(PERMISSION_CONTRACT_READ),
                        permissions.contains(PERMISSION_ORDER_READ)));
    }

    /** 待核验付款凭证块：平台待核验付款节点清单 page=1&size=5 的 total ＋ 前 5 条。 */
    private PendingPaymentVouchersBlock pendingPaymentVouchers() {
        try {
            PageResponse<AiplatformPendingPaymentNodeResponse> page =
                    paymentAppService.listPendingNodes(1, PREVIEW_SIZE);
            return new PendingPaymentVouchersBlock(false, page.total(), PAYMENT_ENTRY,
                    preview(page.items()), null);
        } catch (RuntimeException e) {
            return new PendingPaymentVouchersBlock(
                    true, null, PAYMENT_ENTRY, null, degrade("pendingPaymentVouchers", e));
        }
    }

    /** 待审核数据标注块：sediment-drafts?status=1 page=1&size=5 的 total ＋ 前 5 条。 */
    private PendingSedimentDraftsBlock pendingSedimentDrafts() {
        try {
            PageResponse<AiplatformSedimentDraftSummaryResponse> page = sedimentDraftAppService.list(
                    new AiplatformSedimentDraftQuery(null, null, 1, null), 1, PREVIEW_SIZE);
            return new PendingSedimentDraftsBlock(false, page.total(), SEDIMENT_DRAFT_ENTRY,
                    preview(page.items()), null);
        } catch (RuntimeException e) {
            return new PendingSedimentDraftsBlock(
                    true, null, SEDIMENT_DRAFT_ENTRY, null, degrade("pendingSedimentDrafts", e));
        }
    }

    /** 供应商余额告警块：balance-alerts 告警行数 ＋ 前 5 行（账号键序）。 */
    private ProviderBalanceAlertsBlock providerBalanceAlerts() {
        try {
            AiplatformProviderAccountBalanceAlertsResponse alerts =
                    providerAccountAppService.getBalanceAlerts();
            List<AiplatformProviderAccountBalanceAlertsResponse.AlertEntry> rows =
                    alerts.alerts() == null ? List.of() : alerts.alerts();
            return new ProviderBalanceAlertsBlock(false, (long) rows.size(), PROVIDER_ACCOUNT_ENTRY,
                    rows.stream().limit(PREVIEW_SIZE).toList(), null);
        } catch (RuntimeException e) {
            return new ProviderBalanceAlertsBlock(
                    true, null, PROVIDER_ACCOUNT_ENTRY, null, degrade("providerBalanceAlerts", e));
        }
    }

    /**
     * 资源异常块：resources/overview 无主/在册失联组合。{@code orphans=null}（从未采样）时
     * {@code count=null}（缺测≠零）、无主两件为 null，明细仅保留在册失联（数量>0 时）。
     */
    private ResourceAnomaliesBlock resourceAnomalies() {
        try {
            AiplatformResourceOverviewResponse overview = resourceAppService.overview();
            Long orphanContainers = overview.orphans() == null ? null : overview.orphans().containerCount();
            Long orphanVolumes = overview.orphans() == null ? null : overview.orphans().volumeCount();
            long lost = overview.lostWorkspaceCount();
            List<ResourceAnomalyItem> items = CollUtil.newArrayList();
            if (orphanContainers != null && orphanContainers > 0) {
                items.add(new ResourceAnomalyItem(1, "无主容器", orphanContainers));
            }
            if (orphanVolumes != null && orphanVolumes > 0) {
                items.add(new ResourceAnomalyItem(2, "无主卷", orphanVolumes));
            }
            if (lost > 0) {
                items.add(new ResourceAnomalyItem(3, "在册失联", lost));
            }
            Long count = null;
            if (orphanContainers != null && orphanVolumes != null) {
                count = orphanContainers + orphanVolumes + lost;
            }
            return new ResourceAnomaliesBlock(false, count, RESOURCE_ENTRY, items,
                    orphanContainers, orphanVolumes, lost, overview.sampledAt(), null);
        } catch (RuntimeException e) {
            return new ResourceAnomaliesBlock(true, null, RESOURCE_ENTRY, null,
                    null, null, null, null, degrade("resourceAnomalies", e));
        }
    }

    /** 保持运行启动中项目块：projects?keepRunning=true&containerStatus=2 page=1&size=5 的 total ＋ 前 5 条。 */
    private KeepRunningStartingProjectsBlock keepRunningStartingProjects() {
        try {
            PageResponse<AiplatformProjectSummaryResponse> page = projectAppService.list(
                    new AiplatformProjectQuery(null, null, null, null, null, true, null, 2),
                    1, PREVIEW_SIZE);
            return new KeepRunningStartingProjectsBlock(false, page.total(), PROJECT_ENTRY,
                    preview(page.items()), null);
        } catch (RuntimeException e) {
            return new KeepRunningStartingProjectsBlock(
                    true, null, PROJECT_ENTRY, null, degrade("keepRunningStartingProjects", e));
        }
    }

    /**
     * 处理中合同/订单块：合同与订单两来源按读码分别聚合，两码皆无返回 null（块不出现）；
     * 只含调用者有读码的子块。任已含子块降级则块 {@code degraded=true}、{@code count=null}、
     * {@code error} 取首个降级子块错误信封原值；全部可用时 {@code count} 为已含子块之和。
     */
    private InProgressContractsOrdersBlock inProgressContractsOrders(boolean canContract, boolean canOrder) {
        if (!canContract && !canOrder) {
            return null;
        }
        InProgressContractsPart contracts = canContract ? inProgressContracts() : null;
        InProgressOrdersPart orders = canOrder ? inProgressOrders() : null;
        boolean degraded = false;
        WorkbenchUpstreamError firstError = null;
        long total = 0L;
        if (contracts != null) {
            if (contracts.degraded()) {
                degraded = true;
                firstError = contracts.error();
            } else {
                total += contracts.count();
            }
        }
        if (orders != null) {
            if (orders.degraded()) {
                degraded = true;
                if (firstError == null) {
                    firstError = orders.error();
                }
            } else {
                total += orders.count();
            }
        }
        return new InProgressContractsOrdersBlock(degraded, degraded ? null : total, firstError, contracts, orders);
    }

    /** 处理中合同子块：contracts?status=1,2,3 page=1&size=5 的 total ＋ 前 5 条。 */
    private InProgressContractsPart inProgressContracts() {
        try {
            PageResponse<AiplatformContractSummaryResponse> page = contractAppService.list(
                    new AiplatformContractQuery(IN_PROGRESS_CONTRACT_STATUSES, null, null, null, null, null),
                    1, PREVIEW_SIZE);
            return new InProgressContractsPart(false, page.total(), CONTRACT_ENTRY, preview(page.items()), null);
        } catch (RuntimeException e) {
            return new InProgressContractsPart(
                    true, null, CONTRACT_ENTRY, null, degrade("inProgressContractsOrders.contracts", e));
        }
    }

    /** 处理中订单子块：orders?status=1,2,3 page=1&size=5 的 total ＋ 前 5 条。 */
    private InProgressOrdersPart inProgressOrders() {
        try {
            PageResponse<AiplatformOrderSummaryResponse> page = orderAppService.list(
                    new AiplatformOrderQuery(IN_PROGRESS_ORDER_STATUSES, null, null, null, null, null),
                    1, PREVIEW_SIZE);
            return new InProgressOrdersPart(false, page.total(), ORDER_ENTRY, preview(page.items()), null);
        } catch (RuntimeException e) {
            return new InProgressOrdersPart(
                    true, null, ORDER_ENTRY, null, degrade("inProgressContractsOrders.orders", e));
        }
    }

    /** 前若干条预览（至多 PREVIEW_SIZE 条；行形状与各域清单行同形）。 */
    private static <T> List<T> preview(List<T> items) {
        if (items == null) {
            return List.of();
        }
        return items.stream().limit(PREVIEW_SIZE).toList();
    }

    /**
     * 来源不可用降级并记录：warn 日志记来源键与错误；下游异常保留错误信封原值（httpStatus、
     * 数字业务码、消息原文），其他意外异常仅留消息原值（码位 null）。
     */
    private static WorkbenchUpstreamError degrade(String blockKey, RuntimeException e) {
        log.warn("AI 平台工作台待办块 {} 来源不可用，已降级：{}", blockKey, e.getMessage(), e);
        if (e instanceof AiplatformUpstreamException upstream) {
            return new WorkbenchUpstreamError(
                    upstream.httpStatus(), upstream.envelopeCode(), upstream.getMessage());
        }
        return new WorkbenchUpstreamError(null, null, e.getMessage());
    }

    /** 跳转入口构造（routePath ＋ 有序筛选查询；无筛选为空对象）。 */
    private static WorkbenchEntry entry(String routePath, String... queryKeyValues) {
        Map<String, String> query = MapUtil.newHashMap(true);
        for (int i = 0; i + 1 < queryKeyValues.length; i += 2) {
            query.put(queryKeyValues[i], queryKeyValues[i + 1]);
        }
        return new WorkbenchEntry(routePath, Collections.unmodifiableMap(query));
    }
}
