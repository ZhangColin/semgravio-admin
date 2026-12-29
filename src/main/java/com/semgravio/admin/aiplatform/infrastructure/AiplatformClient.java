package com.semgravio.admin.aiplatform.infrastructure;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingActionRecordWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingEntryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingParamWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingPoolWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectBillingWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUserDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUserSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentConfigTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentConfigUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentConfigWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentToolSlotWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentToolToggleWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentToolWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingActionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingAdjustParamWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingBalanceAdjustWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingGrantWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingManualTopupWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingReselectSourceWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformEdgeModelConfigWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformEdgeModelUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountBalanceAlertSettingsWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountBalanceAlertSettingsWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountBalanceAlertTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountBalanceAlertsWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountBalanceThresholdWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountCreateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformRemoteModelCatalogWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCandidateCreateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCandidateTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCandidateUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCandidateWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityCandidateCreateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityCandidateTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityCandidateUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityCandidateWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityConfigWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSafetyRecordWeeklyCountWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCreateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformConversationEntryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractActionWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractRecordWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractSignWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKeepRunningActionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKeepRunningToggleWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPaymentNodesWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPaymentPlanDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPaymentPlanWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPaymentRejectWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPaymentVerifyWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPendingPaymentNodeWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCostOverviewWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCostWindowWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformFlywheelStatsWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKnowledgeRetrievalListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKnowledgeRetrievalWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformRunDailySummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformRunRecordWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformDistributionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformErrorSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSignalsWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTimeBreakdownWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformMaterialDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformMaterialListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformMaterialSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderCancelWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderQuoteWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderScopeWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPriceEntryListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPriceEntryRepriceWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPrdWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillAssignWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillInstallWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillUpdateTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillUpdateWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSedimentDraftDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSedimentDraftListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSedimentDraftRejectWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSedimentDraftRelabelWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSedimentDraftSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSlotAssignmentWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTimeBandRuleListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTimeBandRuleOpenWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTimeBandRuleRewindowWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTimeBandRuleRewindowWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTimeBandRuleWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProductionActionWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProductionHandoffWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProductionSupplementWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProductionUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectCostDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectCostWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectFileContentWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectFilesWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformReclaimWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformResourceOverviewWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformResourceSweepWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUnitPriceEntryRepriceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUnitPriceEntryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUnpricedUsageWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformVectorHealthWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformVersionDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformVersionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformWorkspaceDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformWorkspaceListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformWorkspaceSummaryWireResponse;
import com.cartisan.openapi.client.BinaryResponse;
import com.cartisan.openapi.client.OpenApiClient;
import com.cartisan.openapi.client.OpenApiClientException;
import com.cartisan.web.response.ApiResponse;
import com.cartisan.web.response.PageResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * aiplatform 签名 HTTP 客户端——封装 {@link OpenApiClient}，屏蔽 wire 层细节（issue #63 T1 基座）。
 *
 * <p>所有对 aiplatform 后台管理面（{@code /api/backoffice/**}，机机签名）的调用都经此客户端发起，
 * 自动签名（admin 自身 apiKey/admin-console，复用框架 {@link OpenApiClient} 既有 HMAC-SHA256
 * 五头签名，无需新凭据——见 ADR-0007）。操作者身份经框架 {@code RequestContext}→
 * {@code X-User-Id/X-User-Name} 自动透传，aiplatform 据此落审计列。</p>
 *
 * <p>为 infrastructure 包内裸 {@code @Component}（BFF 出站客户端，不走 {@code @Port/@Adapter}，
 * 详见 ADR-0007，与 {@code PaymentClient} / {@code AccountClient} / {@code AppRegistryClient} 同款）。
 * 六域（订单/项目/沙箱/成本/单价表/知识素材）外加账号读口、技能管理域（#78 第七域）、
 * 合同域（#104 第八域——spec #102 A 批）、付款核验域（#106 第九域——spec #102 A 批 A3，
 * aiplatform 付款计划承接；与既有支付服务 BFF 的 {@code PaymentClient} 不同域勿混读）与
 * 生产承接域（#107 第十域——spec #102 A 批 A4，aiplatform 交付承接）、供应商账号域
 * （#110 第十一域——spec #101 B 批 B1，aiplatform #367/#368 供应商账号维护＋远端清单
 * 拉取）与模型配置域（issue #138——前身 #111 第十二域「模型档位」，aiplatform #554 改名
 * 后的语义键 CRUD＋留痕）与沉淀草稿「数据标注」域（issue #124——aiplatform #464 数据飞轮采集层
 * 人审口：标注队列＋激活/拒绝/改标签三键，知识域第二面）与「资源面」（issue #128——
 * aiplatform #489 #473/ADR-0045 资源回收通道的观测与手动处置面：resources/overview
 * 大盘＋resources/sweep 手动清扫，回执逐项处置报告）与「时段规则」域（issue #130——
 * aiplatform #497／ADR-0044 峰谷 1/4 后台时段规则面：time-band-rules 清单/开行/原子
 * 改窗/停用四端点，一单 N 窗口＝一个版本，回执改窗 closed/opened 双段）共用本客户端——同一
 * downstream、同一签名身份，各域只加方法。</p>
 *
 * <p>信封与错误契约（spec #62 定稿）：aiplatform 出口统一 {@code ApiResponse<T>}，本客户端解包取
 * {@code .data()}；下游 ≥400 时框架抛 {@link OpenApiClientException}，此处统一翻译为
 * {@link AiplatformUpstreamException}（provider 数字业务码 + HTTP 状态 + message 原样透传，
 * 不做 BaseCodeMessage 映射）——六域 AppService 无需逐处 try/catch。</p>
 *
 * @since 0.1.0
 */
@Component
public class AiplatformClient {

    private static final Logger log = LoggerFactory.getLogger(AiplatformClient.class);

    // 订单清单返回 ApiResponse<PageResponse<BackofficeOrderSummaryResponse>> 信封（data 内 {items,total,page,size}，
    // page 1-based）——须按信封反序列化并取 .data()（payment PAYMENT_PAGE_TYPEREF 同款隐患口径）。
    private static final TypeReference<ApiResponse<PageResponse<AiplatformOrderSummaryWireResponse>>> ORDER_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformOrderDetailWireResponse>> ORDER_DETAIL_TYPEREF =
            new TypeReference<>() {};

    // 订单写路径（#29 交易环②报价改价 + #157 运营取消 + #158 重试归档）三操作共用回执：
    // ApiResponse<OrderResponse>（provider 用户面同构 DTO——五字段价目行，区别于后台详情七字段行）
    private static final TypeReference<ApiResponse<AiplatformOrderWireResponse>> ORDER_RECEIPT_TYPEREF =
            new TypeReference<>() {};

    // 合同域（#104，spec #102 A 批 A1——provider aiplatform #336）：清单/详情/创建重建三端点
    // 同为 ApiResponse<T> 信封；创建回执＝ContractResponse（与用户面 confirmScope 共用同构 DTO）
    private static final TypeReference<ApiResponse<PageResponse<AiplatformContractSummaryWireResponse>>> CONTRACT_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformContractDetailWireResponse>> CONTRACT_DETAIL_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformContractWireResponse>> CONTRACT_RECEIPT_TYPEREF =
            new TypeReference<>() {};

    // 付款核验域（#106，spec #102 A 批 A3——provider aiplatform #337）：详情为
    // ApiResponse<BackofficePaymentPlanDetailResponse>（plan＋trails＋history 三段）；
    // 节点录入/到账核验/打回三写口回执共形＝ApiResponse<PaymentPlanResponse>（用户面付款面板
    // 同构 DTO，与详情 plan 段共形）；凭证内容为二进制流无信封（download）
    private static final TypeReference<ApiResponse<AiplatformPaymentPlanDetailWireResponse>> PAYMENT_PLAN_DETAIL_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformPaymentPlanWireResponse>> PAYMENT_PLAN_TYPEREF =
            new TypeReference<>() {};

    // 待核验付款节点清单（#749，issue #168）：分页信封（page 1-based、total JSON string）
    private static final TypeReference<ApiResponse<PageResponse<AiplatformPendingPaymentNodeWireResponse>>> PAYMENT_PENDING_NODE_PAGE_TYPEREF =
            new TypeReference<>() {};

    // 生产承接域（#107，spec #102 A 批 A4——provider aiplatform #338）：详情/信息更新/推进
    // 回执共形＝ApiResponse<BackofficeProductionHandoffResponse>（承接现值＋留痕时间线）；
    // 「需用户补充」置位回执＝ApiResponse<Void>（data null——无回读面，信封即回执；
    // 同 AccountClient VOID_TYPEREF 形制，区别是 provider 出真实信封而非 204 空 body）
    private static final TypeReference<ApiResponse<AiplatformProductionHandoffWireResponse>> PRODUCTION_HANDOFF_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<Void>> PRODUCTION_VOID_TYPEREF =
            new TypeReference<>() {};

    // 项目域（#159/#162）同为 ApiResponse<T> 信封；对话史/版本列表的 data 是裸 List（非分页载体）
    private static final TypeReference<ApiResponse<PageResponse<AiplatformProjectSummaryWireResponse>>> PROJECT_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformProjectDetailWireResponse>> PROJECT_DETAIL_TYPEREF =
            new TypeReference<>() {};

    // 项目「保持运行」开关操作记录（#748，issue #164）：分页信封
    private static final TypeReference<ApiResponse<PageResponse<AiplatformKeepRunningActionWireResponse>>> PROJECT_KEEP_RUNNING_ACTION_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<List<AiplatformConversationEntryWireResponse>>> CONVERSATION_LIST_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformPrdWireResponse>> PROJECT_PRD_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<List<AiplatformVersionWireResponse>>> VERSION_LIST_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformVersionDetailWireResponse>> VERSION_DETAIL_TYPEREF =
            new TypeReference<>() {};

    // 项目文件区（#163）：文件树/文件内容同为 ApiResponse<T> 信封；文件包为二进制流无信封（download）
    private static final TypeReference<ApiResponse<AiplatformProjectFilesWireResponse>> PROJECT_FILES_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformProjectFileContentWireResponse>> PROJECT_FILE_CONTENT_TYPEREF =
            new TypeReference<>() {};

    // 沙箱域（#173 观测 + #174 动作）同为 ApiResponse<T> 信封；四干预动作无请求体、回执＝详情 DTO
    private static final TypeReference<ApiResponse<PageResponse<AiplatformWorkspaceSummaryWireResponse>>> WORKSPACE_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformWorkspaceDetailWireResponse>> WORKSPACE_DETAIL_TYPEREF =
            new TypeReference<>() {};

    // 一键回收（#490，issue #129）：项目级/工作区级 reclaim 同形回执（ApiResponse 单对象信封）、
    // 均无请求体——一个 TypeRef 两端点复用
    private static final TypeReference<ApiResponse<AiplatformReclaimWireResponse>> RECLAIM_TYPEREF =
            new TypeReference<>() {};

    // 成本域（#161/#164 观测）同为 ApiResponse<T> 信封；四端点均为读口（时间窗 + 可选分页）
    private static final TypeReference<ApiResponse<AiplatformCostOverviewWireResponse>> COST_OVERVIEW_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformUnpricedUsageWireResponse>> UNPRICED_USAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<PageResponse<AiplatformProjectCostWireResponse>>> PROJECT_COST_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformProjectCostDetailWireResponse>> PROJECT_COST_DETAIL_TYPEREF =
            new TypeReference<>() {};

    // 单价表域（#160 成本运营＋#165 写口唯一化）同为 ApiResponse<T> 信封；清单 data 为 PageResponse
    // （page 1-based、total JSON string），改价回执为 {closed, opened} 双行——provider 的「开行」端点
    // 不建北向（种子脚本通道，spec #62），本客户端也不加对应方法
    private static final TypeReference<ApiResponse<PageResponse<AiplatformUnitPriceEntryWireResponse>>> PRICE_ENTRY_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformUnitPriceEntryWireResponse>> PRICE_ENTRY_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformUnitPriceEntryRepriceWireResponse>> PRICE_ENTRY_REPRICE_TYPEREF =
            new TypeReference<>() {};

    // 知识素材域（#166 知识库管理）同为 ApiResponse<T> 信封；清单 data 为 PageResponse（page 1-based），
    // 详情含素材全文，三治理动作（停用/启用/删除）回执共形＝summary 单行（删除回执＝删除前终态）
    private static final TypeReference<ApiResponse<PageResponse<AiplatformMaterialSummaryWireResponse>>> MATERIAL_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformMaterialDetailWireResponse>> MATERIAL_DETAIL_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformMaterialSummaryWireResponse>> MATERIAL_SUMMARY_TYPEREF =
            new TypeReference<>() {};

    // 技能管理域（#247 技能线 T1/T2）同为 ApiResponse<T> 信封；清单 data 为裸 List（有界目录不分页
    // ——对话史 List 直出同形），详情含 frontmatter 全量＋正文全文（审核承载面）。安装回执与清单
    // 裸 List 共形（#248——本次装入的条目清单），启停/卸载回执为清单行单行
    private static final TypeReference<ApiResponse<List<AiplatformSkillSummaryWireResponse>>> SKILL_LIST_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformSkillDetailWireResponse>> SKILL_DETAIL_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformSkillSummaryWireResponse>> SKILL_SUMMARY_TYPEREF =
            new TypeReference<>() {};

    // 槽位指派（#249 技能线 T3）：GET 读面与 PUT 回执同形——{slot, skills[]} 单对象（skills
    // 与清单行共形、含停用行）
    private static final TypeReference<ApiResponse<AiplatformSlotAssignmentWireResponse>> SLOT_ASSIGNMENT_TYPEREF =
            new TypeReference<>() {};

    // 显式更新＋版本留痕（#250 技能线 T4）：POST /update 回执为单对象（from/to＋removedSkillNames
    // ＋终态行集——skills 与清单行共形）；GET /update-traces data 为裸 List（append-only 时间倒序，
    // 有界——同技能清单 List 直出同形）
    private static final TypeReference<ApiResponse<AiplatformSkillUpdateWireResponse>> SKILL_UPDATE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<List<AiplatformSkillUpdateTraceWireResponse>>> SKILL_UPDATE_TRACE_LIST_TYPEREF =
            new TypeReference<>() {};

    // 沉淀草稿「数据标注」域（#464 数据飞轮采集层人审口，issue #124）：队列 data 为 PageResponse
    // （page 1-based、含终态行——终态留档可查）；详情任意状态可查（终态留档），三键（激活/拒绝/
    // 改标签）回执共形＝终态详情（与 GET 详情同形——SEDIMENT_DRAFT_DETAIL_TYPEREF 复用；激活
    // 无请求体，拒绝/改标签单字段命令体可选绑定不前置拦截）
    private static final TypeReference<ApiResponse<PageResponse<AiplatformSedimentDraftSummaryWireResponse>>> SEDIMENT_DRAFT_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformSedimentDraftDetailWireResponse>> SEDIMENT_DRAFT_DETAIL_TYPEREF =
            new TypeReference<>() {};

    // 资源面（#489 资源大盘＋手动清扫，issue #128）：overview 为 ApiResponse<BackofficeResourceOverviewResponse>
    // 单对象信封；sweep 回执同为单对象信封（逐项处置报告＋计数面——无请求体 POST）
    private static final TypeReference<ApiResponse<AiplatformResourceOverviewWireResponse>> RESOURCE_OVERVIEW_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformResourceSweepWireResponse>> RESOURCE_SWEEP_TYPEREF =
            new TypeReference<>() {};

    // 「时段规则」域（#497 时段规则表与机机写口，issue #130）：清单 data 为 PageResponse（page 1-based、
    // 含历史版本行——规则史全貌）；开行/停用回执为裸 List<TimeBandRuleResponse>（一单 N 窗口行＝一个版本）；
    // 改窗回执 {closed, opened} 双段（对称单价表原子改价回执）
    private static final TypeReference<ApiResponse<PageResponse<AiplatformTimeBandRuleWireResponse>>> TIME_BAND_RULE_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<List<AiplatformTimeBandRuleWireResponse>>> TIME_BAND_RULE_LIST_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformTimeBandRuleRewindowWireResponse>> TIME_BAND_RULE_REWINDOW_TYPEREF =
            new TypeReference<>() {};

    // 智能体配置域（#251 技能线 T5；#366 边缘调用点收编）：GET 读面与 PUT 回执同形——单对象
    // （生效值＋覆盖标记＋默认预览＋工具开关＋最近写者 13 件；边缘面值面仅配置键 8 件）；
    // GET /traces data 为裸 List（append-only 时间倒序——与技能更新留痕 List 直出同形，不造
    // 分页；边缘留痕行与两座同形同 DTO 复用）
    private static final TypeReference<ApiResponse<AiplatformAgentConfigWireResponse>> AGENT_CONFIG_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformEdgeModelConfigWireResponse>> EDGE_MODEL_CONFIG_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<List<AiplatformAgentConfigTraceWireResponse>>> AGENT_CONFIG_TRACE_LIST_TYPEREF =
            new TypeReference<>() {};

    // 工具面域（#252 技能线 T6；#721 两槽位 #156）：GET 清单 data 为裸 List（有界——main＋executor 两行）；
    // PUT 开关（旧 {toolName}／新 {slot}/{toolName}）回执为单工具行（与清单嵌套行同形——provider 回执即该工具行）
    private static final TypeReference<ApiResponse<List<AiplatformAgentToolSlotWireResponse>>> AGENT_TOOL_SLOT_LIST_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformAgentToolWireResponse>> AGENT_TOOL_TYPEREF =
            new TypeReference<>() {};

    // 供应商账号域（#367/#368 账号维护＋清单拉取，issue #110 B1——spec #101 B 批；issue #150 随
    // aiplatform #724 路径/类全链改名 provider-accounts / ProviderAccount）：清单/单行/
    // 创建/更新回执共形＝ApiResponse<BackofficeProviderAccountResponse>（apiKeyMasked 掩码形忠实
    // 透传）；留痕 data 为裸 List（append-only 时间倒序——同智能体配置留痕 List 直出同形）；
    // 远端清单拉取回执＝单对象（对照结构 remoteModels/staleConfigs 嵌套行）；删除回执＝
    // ApiResponse<Void>（data null——同生产承接置位口形制）
    private static final TypeReference<ApiResponse<List<AiplatformProviderAccountWireResponse>>> PROVIDER_ACCOUNT_LIST_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformProviderAccountWireResponse>> PROVIDER_ACCOUNT_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<List<AiplatformProviderAccountTraceWireResponse>>> PROVIDER_ACCOUNT_TRACE_LIST_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformRemoteModelCatalogWireResponse>> REMOTE_MODEL_CATALOG_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<Void>> PROVIDER_ACCOUNT_VOID_TYPEREF =
            new TypeReference<>() {};

    // 供应商账号余额提醒域（#151 镜像 aiplatform #723）：刷新回执＝账号行裸 List（同清单，
    // 复用 PROVIDER_ACCOUNT_LIST_TYPEREF）、阈值回执＝单账号行（复用 PROVIDER_ACCOUNT_TYPEREF）；
    // 告警读面/设置读面与写回执＝单对象；配置留痕＝裸 List（append-only 最近先，id 为 int64
    // JSON number 用 BigInteger 承接避免全局 Long→ToStringSerializer）
    private static final TypeReference<ApiResponse<AiplatformProviderAccountBalanceAlertsWireResponse>> PROVIDER_ACCOUNT_BALANCE_ALERTS_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformProviderAccountBalanceAlertSettingsWireResponse>> PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<List<AiplatformProviderAccountBalanceAlertTraceWireResponse>>> PROVIDER_ACCOUNT_BALANCE_ALERT_TRACE_LIST_TYPEREF =
            new TypeReference<>() {};

    // 模型配置域（#554 改名＋#370 深度思考开关，issue #138——父 spec #137 阶段 1，整体替换 #111 B2
    // 档位域 /model-tiers 旧路径）：清单/单行/创建/更新回执共形＝ApiResponse<BackofficeModelConfigResponse>
    // （语义键行六要素：configKey/providerKey/modelName/displayName/enabled/thinkingEnabled）；
    // 留痕 data 为裸 List（append-only 时间倒序——同通道留痕 List 直出同形）；删除回执＝
    // ApiResponse<Void>（data null——同通道删除口形制）
    private static final TypeReference<ApiResponse<List<AiplatformModelConfigWireResponse>>> MODEL_CONFIG_LIST_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformModelConfigWireResponse>> MODEL_CONFIG_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<List<AiplatformModelConfigTraceWireResponse>>> MODEL_CONFIG_TRACE_LIST_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<Void>> MODEL_CONFIG_VOID_TYPEREF =
            new TypeReference<>() {};

    // 候选队列域（#559，issue #139——父 spec #137 阶段 2，模型配置子资源 /model-configs/{configKey}/
    // candidates）：清单/增/改/删四端点回执同形＝ApiResponse<List<BackofficeModelConfigCandidateResponse>>
    // （整队列——编排结果一次可见，删除口亦回 List 而非 void）；留痕 data 为裸 List（append-only
    // 时间倒序——同模型配置留痕 List 直出同形，不造分页）
    private static final TypeReference<ApiResponse<List<AiplatformModelConfigCandidateWireResponse>>> MODEL_CONFIG_CANDIDATE_LIST_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<List<AiplatformModelConfigCandidateTraceWireResponse>>> MODEL_CONFIG_CANDIDATE_TRACE_LIST_TYPEREF =
            new TypeReference<>() {};

    // 能力配置域（#708，issue #152——父 spec #149 阶段 3，独立接口类能力候选队列
    // /capability-configs）：清单＝ApiResponse<List<BackofficeCapabilityConfigResponse>>；
    // 候选队列与增/改/删三写口回执同形＝ApiResponse<List<BackofficeCapabilityCandidateResponse>>
    // （整队列——允许删空）；留痕 data 为裸 List（append-only 时间倒序，最近先，不造分页）
    private static final TypeReference<ApiResponse<List<AiplatformCapabilityConfigWireResponse>>> CAPABILITY_CONFIG_LIST_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<List<AiplatformCapabilityCandidateWireResponse>>> CAPABILITY_CANDIDATE_LIST_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<List<AiplatformCapabilityCandidateTraceWireResponse>>> CAPABILITY_CANDIDATE_TRACE_LIST_TYPEREF =
            new TypeReference<>() {};

    // 审核记录计数域（#715，issue #157——父 spec #149 阶段 8，safety-records/weekly-counts 单读口）：
    // 四类审核记录按 UTC 周与类型计数，data 为裸 List（按周倒序、同周按类型升序；无数据空数组；
    // count 为 int64 JSON number 用 BigInteger 承接）
    private static final TypeReference<ApiResponse<List<AiplatformSafetyRecordWeeklyCountWireResponse>>> SAFETY_RECORD_WEEKLY_COUNT_LIST_TYPEREF =
            new TypeReference<>() {};

    // 账户运营域（#535，issue #144——父 spec #137 阶段 7）：赠送/手动充值录入/余额调整/扣减源调整
    // 四写口回执共形＝ApiResponse<BackofficeActionView>（留痕行／流水行／池三个行标识一次带回
    // 供对账——扣减源调整不动账，后三件 null）
    private static final TypeReference<ApiResponse<AiplatformBillingActionWireResponse>> BILLING_ACTION_TYPEREF =
            new TypeReference<>() {};

    // 计费运营参数调整口回执＝ApiResponse<Void>（data null——参数行 UPDATE 自带操作者留痕、非 append-only，
    // 无回读面：信封即回执，同模型配置删除口形制）
    private static final TypeReference<ApiResponse<Void>> BILLING_VOID_TYPEREF =
            new TypeReference<>() {};

    // 平台用户域（#745/#750/#751，issue #162）：账号清单＝PageResponse（page 1-based、total JSON
    // string）；账号详情＝单对象（IDN_004 404 原样透传）；用户流水/操作记录清单＝PageResponse
    // （按 accountId 筛选，新在前）
    private static final TypeReference<ApiResponse<PageResponse<AiplatformUserSummaryWireResponse>>> ACCOUNT_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformUserDetailWireResponse>> ACCOUNT_DETAIL_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<PageResponse<AiplatformBillingEntryWireResponse>>> BILLING_ENTRY_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<PageResponse<AiplatformBillingActionRecordWireResponse>>> BILLING_ACTION_RECORD_PAGE_TYPEREF =
            new TypeReference<>() {};

    // 余额与流水域读口（#750/#751，issue #163）：余额池清单＝PageResponse；计费参数清单＝裸 List
    // （不分页全量、paramKey 升序）；项目余额与扣减源只读＝单对象（项目不存在/畸形 404 PRJ_001）
    private static final TypeReference<ApiResponse<PageResponse<AiplatformBillingPoolWireResponse>>> BILLING_POOL_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<List<AiplatformBillingParamWireResponse>>> BILLING_PARAM_LIST_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformProjectBillingWireResponse>> PROJECT_BILLING_TYPEREF =
            new TypeReference<>() {};

    // 飞轮域（#643，issue #145——父 spec #137 阶段 8）：飞轮三个数统计回执＝自定义分页对象
    // BackofficeFlywheelStatsResponse{items,total,page,size,summary}（非 cartisan PageResponse——
    // 多 summary 段；total 为 primitive long——cartisan-web 对 Long/long 均注册
    // ToStringSerializer，出 JSON string，与 PageResponse total 同口径）
    private static final TypeReference<ApiResponse<AiplatformFlywheelStatsWireResponse>> FLYWHEEL_STATS_TYPEREF =
            new TypeReference<>() {};

    // 知识观测域（#639，issue #145——父 spec #137 阶段 8）：命中留痕清单＝cartisan PageResponse
    // （total Long＝JSON string——飞轮 total 虽为 primitive long，cartisan-web 对 long 同注册
    // ToStringSerializer，同出 JSON string）；向量服务健康＝裸对象三件
    private static final TypeReference<ApiResponse<PageResponse<AiplatformKnowledgeRetrievalWireResponse>>> KNOWLEDGE_RETRIEVAL_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformVectorHealthWireResponse>> VECTOR_HEALTH_TYPEREF =
            new TypeReference<>() {};

    // 生成过程统计域（run-records 面，issue #147——镜像 provider #677/#682/#683）：按项目逐场
    // 列表＝cartisan PageResponse（total Long＝JSON string）；其余五聚合口均裸对象（daily/
    // errors/time-breakdown/distributions/signals——long 字段 JSON string 同口径）
    private static final TypeReference<ApiResponse<PageResponse<AiplatformRunRecordWireResponse>>> RUN_RECORD_PAGE_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformRunDailySummaryWireResponse>> RUN_DAILY_SUMMARY_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformErrorSummaryWireResponse>> RUN_ERROR_SUMMARY_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformTimeBreakdownWireResponse>> RUN_TIME_BREAKDOWN_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformDistributionWireResponse>> RUN_DISTRIBUTION_TYPEREF =
            new TypeReference<>() {};

    private static final TypeReference<ApiResponse<AiplatformSignalsWireResponse>> RUN_SIGNALS_TYPEREF =
            new TypeReference<>() {};

    // 出站时间参数定长格式（秒恒在场）：LocalDateTime.toString() 会省略零秒（"T00:00"），
    // provider 的 @DateTimeFormat(iso=DATE_TIME) 可解析两种形式，但 wire 形状取确定性的全秒形
    private static final DateTimeFormatter ISO_SECONDS = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss");

    private final OpenApiClient openApiClient;
    private final String baseUrl;

    public AiplatformClient(OpenApiClient openApiClient,
                            @Value("${admin.aiplatform.base-url}") String baseUrl) {
        this.openApiClient = openApiClient;
        this.baseUrl = baseUrl;
    }

    /**
     * 分页查询订单清单（透传 aiplatform，五维检索——#755 平台最终契约，issue #165）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/orders}（#156 四维；#755 删 externalId、
     * 增 ownerAccountId 精确与 keyword）：返回
     * {@code ApiResponse<PageResponse<BackofficeOrderSummaryResponse>>}。五维可组合、均可缺省；
     * ownerAccountId 查无/非数值、非数值 orderId 时 provider 如实返回空清单 200（无命非错误）；
     * keyword 按项目名或所属用户显示名包含匹配（不匹配登录标识）；过滤参数绑定失败
     * 400 ORD_010（数字业务码 5010）原样透传。</p>
     *
     * <p>分页（spec #62，平台分页统一决议目标态；#73 起全平台收口同语义，见 ADR-0012）：
     * aiplatform wire 本就 <strong>1-based</strong>，page 直传 <strong>零换算</strong>（与 payment
     * #22 迁移后的同值直传同语义）；provider 侧 {@code BackofficePages} clamp（page≥1、size∈[1,100]）
     * 行为透传，本客户端不重复夹取。
     * {@code status} 多选拼为逗号分隔单值（{@code status=1,5}）——签名协议按参数名去重，
     * 禁用重复参数展开。</p>
     *
     * @param filter wire 层过滤参数（由应用层从 {@code AiplatformOrderQuery} 映射而来）
     * @param page   页码，<strong>1-based</strong>（北向原样直传）
     * @param size   每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 ORD_010 等，不做映射）
     */
    public PageResponse<AiplatformOrderSummaryWireResponse> listOrders(AiplatformOrderListWireRequest filter,
                                                                       int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/orders?page=").append(page)
                .append("&size=").append(size);
        if (filter.status() != null && !filter.status().isEmpty()) {
            // 逗号分隔单值（provider 签名按参数名去重，status=1&status=2 只有末值入签——禁用）
            appendParam(url, "status",
                    filter.status().stream().map(String::valueOf).collect(Collectors.joining(",")));
        }
        appendParam(url, "createdFrom", filter.createdFrom());
        appendParam(url, "createdTo", filter.createdTo());
        appendParam(url, "ownerAccountId", filter.ownerAccountId());
        appendParam(url, "orderId", filter.orderId());
        appendParam(url, "keyword", filter.keyword());
        log.debug("AiplatformClient.listOrders: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformOrderSummaryWireResponse>> resp =
                    openApiClient.get(url.toString(), ORDER_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 查询订单详情（透传 aiplatform）——报价依据全量：PRD 快照、价目历史（append-only 带操作者）、
     * 状态时点组。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/orders/{id}}（#155 已冻结）：返回
     * {@code ApiResponse<BackofficeOrderDetailResponse>}；订单不存在时 HTTP 404 + 数字业务码
     * 5001（ORD_001）原样透传。</p>
     *
     * @param id 订单标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 ORD_001 等，不做映射）
     */
    public AiplatformOrderDetailWireResponse getOrder(String id) {
        String url = baseUrl + "/api/backoffice/orders/" + encode(id);
        log.debug("AiplatformClient.getOrder: {}", url);
        try {
            ApiResponse<AiplatformOrderDetailWireResponse> resp = openApiClient.get(url, ORDER_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 下载订单源码包（透传 aiplatform）——tar.gz 二进制流，经项目工作区实时打包。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/orders/{id}/source-package}：<strong>无
     * ApiResponse 信封</strong>（{@code application/gzip} + Content-Disposition 文件名），经
     * cartisan-openapi {@link OpenApiClient#download}（cartisan-boot#30）取回原始字节 + 响应头——
     * ofByteArray 保全 gzip 字节（ofString 会经 UTF-8 解码不可逆损坏）。内存中转、不落盘。</p>
     *
     * <p>订单不存在 404 ORD_001（5001）、打包失败 500 WSP_002——错误信封在 body 里，
     * {@code download} 内部抛 {@link OpenApiClientException}，此处同款翻译透传。</p>
     *
     * @param id 订单标识（TSID 十进制字符串）
     * @return 二进制响应载体（HTTP 状态 + 响应头 raw 值 + 原始字节）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 ORD_001 / 500 WSP_002 等，不做映射）
     */
    public BinaryResponse downloadSourcePackage(String id) {
        String url = baseUrl + "/api/backoffice/orders/" + encode(id) + "/source-package";
        log.debug("AiplatformClient.downloadSourcePackage: {}", url);
        try {
            return openApiClient.download(url);
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 提交报价/改价（透传 aiplatform）——「已报价态重复提交＝改价」语义由 provider 承担
     * （待报价态首次提交＝报价→已报价；已报价态重复提交＝改价，状态不变、append-only 价目行
     * 留痕、订单现值取最新行），BFF 不解释不预判。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/orders/{id}/quote}（#29 交易环②）：请求体
     * {@code {amount, note}} 逐字镜像（amount Long 分 → JSON string，全局 Long→ToStringSerializer
     * 出口口径——provider 默认 string→Long 强转可回读；note 可空在场），返回
     * {@code ApiResponse<OrderResponse>}（用户面同构回执，含 append-only 改价历史）。操作者身份
     * 经框架 {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name} 头（RequestContext→
     * provider 落痕价目行；平台 #754 起两头必填，缺任一 400 <strong>ORD_048</strong>＝5048 原样透传）。
     * 订单不存在 404 ORD_001（5001）；已支付/已终结
     * 409 ORD_007（5007）；金额非正 400 ORD_008（5008）；备注超长 400 ORD_009（5009）
     * ——均原样透传。</p>
     *
     * @param id      订单标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 ORD_001）
     * @param command 报价命令体（由应用层从北向命令映射而来，字段合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_001/007/008/009/048 等，不做映射）
     */
    public AiplatformOrderWireResponse quoteOrder(String id, AiplatformOrderQuoteWireRequest command) {
        String url = baseUrl + "/api/backoffice/orders/" + encode(id) + "/quote";
        log.debug("AiplatformClient.quoteOrder: {}", url);
        try {
            ApiResponse<AiplatformOrderWireResponse> resp = openApiClient.post(url, command, ORDER_RECEIPT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 录入范围文本（透传 aiplatform，issue #108）——三段（交付清单/验收方式/工期口径）
     * <strong>整组替换</strong>（不收半组，每次全量提交）。scope 是合同冻结集的工作副本
     * （用户「确认范围并准备合同」确认面的数据源；确认后本副本仍可改，变动触发草稿合同
     * 「需更新」派生标志、后台重录重新冻结）。工作副本现值语义、provider 侧无 append-only
     * 留痕——操作者不落痕（区别于报价/取消/归档三写操作）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/orders/{id}/scope}（#336 后台机机面）：
     * 请求体 {@code {scopeDeliverables, scopeAcceptance, scopeTimeline}} 逐字镜像，返回
     * {@code ApiResponse<OrderResponse>}（用户面同构回执：scope 三段＝刚录入的工作副本
     * 现值，版本引用三肢 confirmedVersionNo／prdVersionNo／demoVersionNo 照携）。X-User-Id/
     * X-User-Name 透传头必填（平台 #754 起两头必填，缺任一 400 <strong>ORD_048</strong>＝5048）。
     * 订单不存在 404 ORD_001（5001）；三段缺失 400 ORD_029
     * （5029）；超长（每段至多 2000 字）400 ORD_030（5030）；限未支付态：已支付/已终结
     * 409 ORD_033（5033——已支付蕴含合同签署完成、约定已定，不再受理）——均原样透传。</p>
     *
     * @param id      订单标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @param command 范围录入命令体（由应用层从北向命令映射而来，字段合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_001/029/030/033/048 等，不做映射）
     */
    public AiplatformOrderWireResponse enterOrderScope(String id, AiplatformOrderScopeWireRequest command) {
        String url = baseUrl + "/api/backoffice/orders/" + encode(id) + "/scope";
        log.debug("AiplatformClient.enterOrderScope: {}", url);
        try {
            ApiResponse<AiplatformOrderWireResponse> resp = openApiClient.post(url, command, ORDER_RECEIPT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 运营取消订单（透传 aiplatform）——限未支付态，语义与用户取消完全一致：订单落已取消、
     * 项目解冻回迭代、用户可继续对话与再次下单。取消原因必填（运营内部口径留档，不呈现
     * 任何用户面读面）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/orders/{id}/cancel}（#157）：请求体
     * {@code {reason}} 逐字镜像，返回 {@code ApiResponse<OrderResponse>}（已取消终态回执，
     * cancelledAt 落定）。操作者身份经框架 {@code OpenApiClient} 自动带
     * {@code X-User-Id/X-User-Name} 头（RequestContext→provider 落痕订单行；平台 #754 起两头必填，
     * 缺任一 400 <strong>ORD_048</strong>＝5048 原样透传）。
     * 订单不存在 404 ORD_001（5001）；已支付/已归档/已取消 409 ORD_005（5005，退款/售后
     * 另议——已支付蕴含签署完成，「已支付不可取消」语义更准先到先得）；<strong>取消门收窄
     * （#338）</strong>：未支付但最近合同已签署完成 409 ORD_047（5047——需求变化走对话区
     * 变更沟通，取消联动活跃合同作废留痕）；原因缺失 400 ORD_013（5013）；原因超长
     * （至多 1000 字）400 ORD_014（5014）——均原样透传。</p>
     *
     * @param id      订单标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @param command 取消命令体（由应用层从北向命令映射而来，字段合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_001/005/047/013/014/048 等，不做映射）
     */
    public AiplatformOrderWireResponse cancelOrder(String id, AiplatformOrderCancelWireRequest command) {
        String url = baseUrl + "/api/backoffice/orders/" + encode(id) + "/cancel";
        log.debug("AiplatformClient.cancelOrder: {}", url);
        try {
            ApiResponse<AiplatformOrderWireResponse> resp = openApiClient.post(url, command, ORDER_RECEIPT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 重试归档（透传 aiplatform）——已支付未归档卡单的手动补完结：一事务内订单落已归档＋
     * 项目归档，成功后补发「已归档」通知并触发知识沉淀（成交 PRD 入知识库，best-effort
     * 不炸主流程）。幂等由既有守卫保证。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/orders/{id}/retry-archive}（#158）：
     * <strong>无请求体</strong>（框架 {@code OpenApiClient.post} 对 null body 发空 body，
     * provider 端只读路径参数——同沙箱四动作/单价表停用先例），返回
     * {@code ApiResponse<OrderResponse>}（已归档终态回执，paidAt/archivedAt 双时点）。
     * 操作者身份经框架 {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name} 头
     * （RequestContext→provider 落痕订单行；平台 #754 起两头必填，缺任一 400
     * <strong>ORD_048</strong>＝5048 原样透传；支付链自动归档操作者为空）。订单
     * 不存在 404 ORD_001（5001）；重复触发/非已支付态 409 ORD_012（5012）；项目已归档
     * 409 <strong>PRJ_013</strong>（4013，跨 BC 既有码透传——不产生重复素材）——均原样
     * 透传。</p>
     *
     * @param id 订单标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_001/012/048、PRJ_013 等，不做映射）
     */
    public AiplatformOrderWireResponse retryArchiveOrder(String id) {
        String url = baseUrl + "/api/backoffice/orders/" + encode(id) + "/retry-archive";
        log.debug("AiplatformClient.retryArchiveOrder: {}", url);
        try {
            ApiResponse<AiplatformOrderWireResponse> resp = openApiClient.post(url, null, ORDER_RECEIPT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 分页查询合同清单（透传 aiplatform，五维检索——合同域口径；#755 加 keyword，issue #165）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/contracts}（#336 已冻结）：返回
     * {@code ApiResponse<PageResponse<BackofficeContractSummaryResponse>>}。五维可组合、均可缺省：
     * ① {@code status} 状态多选（六态 Integer code，拼逗号分隔单值——签名协议按参数名去重，
     * 同订单清单先例）；② {@code createdFrom/createdTo} 创建时间区间（ISO-8601 含两端）；
     * ③ {@code orderId} 所属订单精确（TSID 十进制，非数值→空清单 200）；④ {@code contractNo}
     * 合同号精确（SG- 串）。行带编号/状态/版本/冻结金额；排序服务端定死（TSID 倒序＝新合同
     * 在前）不开放。page 1-based 直传零换算，provider clamp（page≥1、size∈[1,100]）行为透传。
     * 过滤参数绑定失败 400 原样透传（如 ORD_020 族外显为框架绑定错误）。</p>
     *
     * @param filter wire 层过滤参数（由应用层从 {@code AiplatformContractQuery} 映射而来）
     * @param page   页码，<strong>1-based</strong>（北向原样直传）
     * @param size   每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public PageResponse<AiplatformContractSummaryWireResponse> listContracts(
            AiplatformContractListWireRequest filter, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/contracts?page=").append(page)
                .append("&size=").append(size);
        if (filter.status() != null && !filter.status().isEmpty()) {
            // 逗号分隔单值（provider 签名按参数名去重，status=1&status=2 只有末值入签——禁用）
            appendParam(url, "status",
                    filter.status().stream().map(String::valueOf).collect(Collectors.joining(",")));
        }
        appendParam(url, "createdFrom", filter.createdFrom());
        appendParam(url, "createdTo", filter.createdTo());
        appendParam(url, "orderId", filter.orderId());
        appendParam(url, "contractNo", filter.contractNo());
        appendParam(url, "keyword", filter.keyword());
        log.debug("AiplatformClient.listContracts: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformContractSummaryWireResponse>> resp =
                    openApiClient.get(url.toString(), CONTRACT_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 查询合同详情（透传 aiplatform）——后台承接全量面：全字段（含「需更新」派生标志与
     * 范围快照冻结面）＋PRD 确认版全文冗余拷贝（报价/录内容的依据面）＋动作留痕时间线
     * （新→旧，append-only 全量——动作/两侧状态/依据/操作者两肢/时间）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/contracts/{id}}（#336 已冻结）：返回
     * {@code ApiResponse<BackofficeContractDetailResponse>}（三段）；合同不存在（含畸形 id）
     * 时 HTTP 404 + 数字业务码 5020（ORD_020）原样透传。</p>
     *
     * @param id 合同标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 ORD_020）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 ORD_020 等，不做映射）
     */
    public AiplatformContractDetailWireResponse getContract(String id) {
        String url = baseUrl + "/api/backoffice/contracts/" + encode(id);
        log.debug("AiplatformClient.getContract: {}", url);
        try {
            ApiResponse<AiplatformContractDetailWireResponse> resp = openApiClient.get(url, CONTRACT_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 为订单创建/重建合同（透传 aiplatform）——撤回/作废后的重建口（新号新合同、旧合同
     * 终态保留），与用户「确认范围并准备合同」共用同一创建正本：冻结集取现值（最新价目行
     * ＋范围文本工作副本＋已确认用户面版本号 confirmedVersionNo 冗余〔遗留订单的 PRD/Demo 双版本
     * 号引用照读〕），起步准备中。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/contracts/orders/{orderId}}（#336 已冻结）：
     * <strong>无请求体</strong>（provider 端只读路径参数——框架 {@code OpenApiClient.post} 对
     * null body 发空 body，同重试归档先例），返回 {@code ApiResponse<ContractResponse>}（准备中
     * 起步回执）。前置门全在 provider：订单不存在 404 ORD_001（5001）；尚无报价 409
     * ORD_025（5025）；范围文本未录入 409 ORD_026（5026）；已有活跃合同（预检或并发撞
     * 部分唯一索引同译）409 ORD_024（5024）；最近合同已签署完成/订单非已报价态 409
     * ORD_021（5021）；操作者必填（平台 #754 起 X-User-Id/X-User-Name 两头必填，缺任一 400
     * <strong>ORD_049</strong>＝5049）——均原样透传，BFF 不复算活跃判定。</p>
     *
     * @param orderId 订单标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 ORD_001）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_001/021/024/025/026/049 等，不做映射）
     */
    public AiplatformContractWireResponse createContractForOrder(String orderId) {
        String url = baseUrl + "/api/backoffice/contracts/orders/" + encode(orderId);
        log.debug("AiplatformClient.createContractForOrder: {}", url);
        try {
            ApiResponse<AiplatformContractWireResponse> resp = openApiClient.post(url, null, CONTRACT_RECEIPT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 推进合同（透传 aiplatform）——线性单步：准备中 → 待核对与签署 → 签署进行中 → 签署完成，
     * 末边（3→4）须双方签署位均已落签。每次推进 append-only 留痕；推进到「签署完成」即触发
     * provider 侧开工判定（#338 双门禁之合同腿——BFF 不感知不复算）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/contracts/{id}/advance}（#336 已冻结）：
     * 请求体 {@code {basis}} 逐字镜像，返回 {@code ApiResponse<ContractResponse>}（动作后回执）。
     * X-User-Id/X-User-Name 透传头自动落痕（provider 合同动作操作者必填，平台 #754 起两头
     * 必填，缺任一 400 ORD_035＝5035）。
     * 无推进边（终态 4/5/6）409 ORD_021（5021）；双方未均签 409 <strong>ORD_027</strong>（5027）；
     * 依据缺失 400 ORD_022（5022）；依据超长（至多 1000 字）400 ORD_023（5023）——均原样透传，
     * 状态机守卫全在 provider。</p>
     *
     * @param id      合同标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 ORD_020）
     * @param command 动作命令体（由应用层从北向命令映射而来，依据合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_020/021/022/023/027/035 等，不做映射）
     */
    public AiplatformContractWireResponse advanceContract(
            String id, AiplatformContractActionWireRequest command) {
        String url = baseUrl + "/api/backoffice/contracts/" + encode(id) + "/advance";
        log.debug("AiplatformClient.advanceContract: {}", url);
        try {
            ApiResponse<AiplatformContractWireResponse> resp =
                    openApiClient.post(url, command, CONTRACT_RECEIPT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 合同旁落「签署失败或过期」终态（透传 aiplatform）——自待核对与签署/签署进行中可达
     * （用户放弃核对或超期未签的如实终局）；其余态 409 ORD_021。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/contracts/{id}/fail}（#336 已冻结）：
     * 请求体 {@code {basis}} 逐字镜像，返回 {@code ApiResponse<ContractResponse>}（终态回执）。
     * X-User-Id/X-User-Name 透传头自动落痕（平台 #754 起两头必填，缺任一 400 ORD_035＝5035）。
     * 合同不存在 404 ORD_020（5020）；状态不允许 409
     * ORD_021（5021）；依据缺失/超长 400 ORD_022/023（5022/5023）——均原样透传。</p>
     *
     * @param id      合同标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 ORD_020）
     * @param command 动作命令体（依据合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_020/021/022/023/035 等，不做映射）
     */
    public AiplatformContractWireResponse failContract(
            String id, AiplatformContractActionWireRequest command) {
        String url = baseUrl + "/api/backoffice/contracts/" + encode(id) + "/fail";
        log.debug("AiplatformClient.failContract: {}", url);
        try {
            ApiResponse<AiplatformContractWireResponse> resp =
                    openApiClient.post(url, command, CONTRACT_RECEIPT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 撤回合同（透传 aiplatform）——自任何非终态可达的旁落终态（「已撤回或作废」）：此后换
     * 新号重建（{@link #createContractForOrder}，旧合同终态保留）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/contracts/{id}/withdraw}（#336 已冻结）：
     * 请求体 {@code {basis}} 逐字镜像，返回 {@code ApiResponse<ContractResponse>}（终态回执）。
     * X-User-Id/X-User-Name 透传头自动落痕（平台 #754 起两头必填，缺任一 400 ORD_035＝5035）。
     * 终态再动 409 ORD_021（5021）；依据缺失/超长
     * ORD_022/023——均原样透传。</p>
     *
     * @param id      合同标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 ORD_020）
     * @param command 动作命令体（依据合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_020/021/022/023/035 等，不做映射）
     */
    public AiplatformContractWireResponse withdrawContract(
            String id, AiplatformContractActionWireRequest command) {
        String url = baseUrl + "/api/backoffice/contracts/" + encode(id) + "/withdraw";
        log.debug("AiplatformClient.withdrawContract: {}", url);
        try {
            ApiResponse<AiplatformContractWireResponse> resp =
                    openApiClient.post(url, command, CONTRACT_RECEIPT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 作废合同（透传 aiplatform）——守卫与去向同撤回（同一终态「已撤回或作废」）、动作语义
     * 分立：区别只在留痕行 action（2=撤回 3=作废），终态处置可审计。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/contracts/{id}/void}（#336 已冻结）：
     * 请求体 {@code {basis}} 逐字镜像，返回 {@code ApiResponse<ContractResponse>}（终态回执）。
     * X-User-Id/X-User-Name 透传头自动落痕（平台 #754 起两头必填，缺任一 400 ORD_035＝5035）。
     * 错误族同撤回（ORD_020/021/022/023）原样透传。</p>
     *
     * @param id      合同标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 ORD_020）
     * @param command 动作命令体（依据合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_020/021/022/023/035 等，不做映射）
     */
    public AiplatformContractWireResponse voidContract(
            String id, AiplatformContractActionWireRequest command) {
        String url = baseUrl + "/api/backoffice/contracts/" + encode(id) + "/void";
        log.debug("AiplatformClient.voidContract: {}", url);
        try {
            ApiResponse<AiplatformContractWireResponse> resp =
                    openApiClient.post(url, command, CONTRACT_RECEIPT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 合同签署标记（透传 aiplatform）——落一方签署位＋时点：电子签渠道真接前的后台承接口径。
     * 仅签署进行中态可落签；已落签的签署位幂等拒；<strong>不自动迁移状态</strong>（「签署
     * 完成」由 {@link #advanceContract} 显式推进，双方均签守卫在 provider）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/contracts/{id}/sign}（#336 已冻结）：
     * 请求体 {@code {party, basis}} 逐字镜像（party Integer code——provider BaseEnum 按 code
     * 反序列化，非法值 provider 侧 400 框架信封），返回 {@code ApiResponse<ContractResponse>}
     * （签署位落定后的合同现值）。X-User-Id/X-User-Name 透传头自动落痕（平台 #754 起两头必填，
     * 缺任一 400 ORD_035＝5035）。非签署进行中态 409
     * ORD_021（5021）；该方已签 409 <strong>ORD_028</strong>（5028）；依据缺失/超长 400
     * ORD_022/023（5022/5023）——均原样透传。</p>
     *
     * @param id      合同标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 ORD_020）
     * @param command 签署命令体（party/basis 合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_020/021/022/023/028/035 等，不做映射）
     */
    public AiplatformContractWireResponse signContract(
            String id, AiplatformContractSignWireRequest command) {
        String url = baseUrl + "/api/backoffice/contracts/" + encode(id) + "/sign";
        log.debug("AiplatformClient.signContract: {}", url);
        try {
            ApiResponse<AiplatformContractWireResponse> resp =
                    openApiClient.post(url, command, CONTRACT_RECEIPT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 合同草稿重录（透传 aiplatform）——「需更新」处置正路：同号重录——预览字段集整组录入＋
     * 冻结集取订单现值重新定格（改价/改范围后）＋合同版本 +1＋「需更新」清零。仅草稿态
     * （准备中/待核对与签署）可达；范围重冻→新付款计划同事务（#337，BFF 不感知）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/contracts/{id}/record}（#336 已冻结）：
     * 请求体 {@code {partyA, partyB, projectScope, paymentPlan, basis}} 逐字镜像，返回
     * {@code ApiResponse<ContractResponse>}（重录后合同现值——version +1、needsUpdate false）。
     * X-User-Id/X-User-Name 透传头自动留痕（平台 #754 起两头必填，缺任一 400 ORD_035＝5035）。
     * 非草稿态 409 <strong>ORD_031</strong>（5031）；
     * 内容超长（主体至多 200 字、其余至多 2000 字）400 <strong>ORD_032</strong>（5032）；
     * 依据缺失/超长 ORD_022/023；重冻前置门（尚无报价 ORD_025/范围未录 ORD_026）——均原样透传。</p>
     *
     * @param id      合同标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 ORD_020）
     * @param command 重录命令体（四预览字段可空整组录入，合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_020/022/023/025/026/031/032/035 等，不做映射）
     */
    public AiplatformContractWireResponse recordContract(
            String id, AiplatformContractRecordWireRequest command) {
        String url = baseUrl + "/api/backoffice/contracts/" + encode(id) + "/record";
        log.debug("AiplatformClient.recordContract: {}", url);
        try {
            ApiResponse<AiplatformContractWireResponse> resp =
                    openApiClient.post(url, command, CONTRACT_RECEIPT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    // ---------- 付款核验域（issue #106，spec #102 A 批 A3——provider aiplatform #337）----------
    // 注意命名：本组是 aiplatform 付款核验域（合同冻结后的付款计划承接），与既有支付服务 BFF
    // 上下文（com.semgravio.admin.payment，调 semgravio-payment）无关联——两处 payment 词同形
    // 不同域，勿混读（spec #102 Further Notes）。

    /**
     * 后台付款计划详情（透传 aiplatform）——核验承接全量面：订单名下活跃计划（最新行）全量
     * （节点五态/金额/附言码/开工门标志/渠道位/累计已核到账＋凭证清单）＋核验留痕时间线
     * （新 → 旧，跨节点全量——到账核验/打回各一行 append-only）＋历史计划行摘要（撤回重建/
     * 范围重冻后旧计划随旧合同留痕）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/orders/{orderId}/payment-plan}（#337 已冻结）：
     * 返回 {@code ApiResponse<BackofficePaymentPlanDetailResponse>}。订单不存在 404 ORD_001
     * （5001）；该订单名下无付款计划（尚无合同即无计划）404 <strong>ORD_036</strong>（5036，
     * 前端缺席＝不渲染面板）——均原样透传。</p>
     *
     * @param orderId 订单标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 ORD_001）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_001/ORD_036 等，不做映射）
     */
    public AiplatformPaymentPlanDetailWireResponse getPaymentPlan(String orderId) {
        String url = baseUrl + "/api/backoffice/orders/" + encode(orderId) + "/payment-plan";
        log.debug("AiplatformClient.getPaymentPlan: {}", url);
        try {
            ApiResponse<AiplatformPaymentPlanDetailWireResponse> resp =
                    openApiClient.get(url, PAYMENT_PLAN_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 读待核验付款节点清单（透传 aiplatform，issue #168 镜像平台 #749）——跨订单活跃付款
     * 计划中「线下转账待核验」（status=4）节点，按最近一张凭证上传时间（submittedAt）升序＝
     * 等待最久在前（同刻按节点 id 升序，服务端定死）；旧计划留痕行的节点不进入本清单。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/payment-nodes/pending}：返回
     * {@code ApiResponse<PageResponse<BackofficePendingPaymentNodeResponse>>}（total 即待核验
     * 节点计数，无待核验节点＝空页 200）。page 1-based 直传零换算，page/size 缺省值由北向
     * controller 给出；分页参数非法 400 原样透传。</p>
     *
     * @param page 页码，<strong>1-based</strong>（北向原样直传）
     * @param size 每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 等，不做映射）
     */
    public PageResponse<AiplatformPendingPaymentNodeWireResponse> listPendingPaymentNodes(int page, int size) {
        String url = baseUrl + "/api/backoffice/payment-nodes/pending?page=" + page + "&size=" + size;
        log.debug("AiplatformClient.listPendingPaymentNodes: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformPendingPaymentNodeWireResponse>> resp =
                    openApiClient.get(url, PAYMENT_PENDING_NODE_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 付款节点录入（透传 aiplatform）——「付款节点录入/开工门设定」后台承接口：整组替换
     * （不收半组）——序号按列表序服务端派生（录入序即展示序）、附言码自合同号定格
     * （{@code <合同号>-K<序>}）、渠道起步线下转账。<strong>支付活动未开始</strong>（全部
     * 待支付且无凭证无留痕）是重录唯一窗口——已开始变动走合同侧撤回重建；守卫归 provider
     * 裁决（聚合腿＋凭证腿两腿同译 ORD_044），BFF 零复算。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/orders/{orderId}/payment-plan/nodes}（#337
     * 已冻结）：请求体 {@code {nodes:[{name, amount, kickoffGate}]}} 逐字镜像（amount Long 分
     * → JSON string 出口口径，provider 默认可回读），返回 {@code ApiResponse<PaymentPlanResponse>}
     * （录入后计划现值）。X-User-Id/X-User-Name 透传头必填（平台 #754 起两头必填，缺任一 400
     * <strong>ORD_050</strong>＝5050）。订单不存在 404 ORD_001（5001）；无付款计划 404 ORD_036（5036）；
     * 录入无效（至少一条、名称必填、金额为正）400 <strong>ORD_039</strong>（5039）；已开始
     * 支付 409 <strong>ORD_044</strong>（5044）——均原样透传。</p>
     *
     * @param orderId 订单标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @param command 节点规格整组（合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_001/036/039/044/050 等，不做映射）
     */
    public AiplatformPaymentPlanWireResponse enterPaymentNodes(
            String orderId, AiplatformPaymentNodesWireRequest command) {
        String url = baseUrl + "/api/backoffice/orders/" + encode(orderId) + "/payment-plan/nodes";
        log.debug("AiplatformClient.enterPaymentNodes: {}", url);
        try {
            ApiResponse<AiplatformPaymentPlanWireResponse> resp =
                    openApiClient.post(url, command, PAYMENT_PLAN_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 到账核验录入（透传 aiplatform）——凭证核验路径第二跳（后台人工录入）：实到金额/实到
     * 时间/关联凭证/渠道流水号随行 append-only 留痕。<strong>全额判定归 provider</strong>＝
     * 累计核到账 ≥ 节点金额：足额转「已到账」（receivedAt＝实到时间）；不足留痕＋回「待支付」
     * （累计不清零，前台 remainingAmount 推导差额）。核验落库后即触发 provider 开工判定
     * （付款腿触发点——BFF 不感知）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/orders/{orderId}/payment-nodes/{nodeId}/verify}
     * （#337 已冻结）：请求体 {@code {actualAmount, arrivedAt, voucherId, channelRefNo, basis}}
     * 逐字镜像，返回 {@code ApiResponse<PaymentPlanResponse>}（动作后计划现值）。X-User-Id/
     * X-User-Name 透传头自动落痕留痕行（核验动作以操作者为审计正身，缺头 400
     * <strong>ORD_043</strong> 拒）。无付款计划 404 ORD_036（5036）；节点不存在或不属活跃计划
     * 404 <strong>ORD_037</strong>（5037）；非线下转账待核验态 409 <strong>ORD_038</strong>
     * （5038）；录入无效（实到金额须为正、实到时间必填）400 <strong>ORD_041</strong>（5041）；
     * 关联凭证不存在或不属该节点 404 <strong>ORD_045</strong>（5045）——均原样透传。</p>
     *
     * @param orderId 订单标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @param nodeId  付款节点标识（TSID 十进制字符串）
     * @param command 核验录入命令体（合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_036/037/038/041/043/045 等，不做映射）
     */
    public AiplatformPaymentPlanWireResponse verifyPayment(
            String orderId, String nodeId, AiplatformPaymentVerifyWireRequest command) {
        String url = baseUrl + "/api/backoffice/orders/" + encode(orderId)
                + "/payment-nodes/" + encode(nodeId) + "/verify";
        log.debug("AiplatformClient.verifyPayment: {}", url);
        try {
            ApiResponse<AiplatformPaymentPlanWireResponse> resp =
                    openApiClient.post(url, command, PAYMENT_PLAN_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 打回（透传 aiplatform）——核验族动作（凭证主张被否：回单不清、对不上账）：回「待支付」
     * ＋依据必填留痕（ORD_042——打回依据是审计正身）。打回<strong>不动累计已核到账</strong>
     * （核到账只经核验录入累积）；打回后用户可再传凭证（回待支付＝用户可再动作态）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/orders/{orderId}/payment-nodes/{nodeId}/reject}
     * （#337 已冻结）：请求体 {@code {voucherId, basis}} 逐字镜像，返回
     * {@code ApiResponse<PaymentPlanResponse>}（回待支付后的计划现值）。X-User-Id/X-User-Name
     * 透传头自动落痕留痕行（缺头 ORD_043 拒）。无付款计划 404 ORD_036（5036）；节点不存在
     * 404 ORD_037（5037）；非待核验态 409 ORD_038（5038）；依据缺失/超长 400
     * <strong>ORD_042</strong>（5042）；关联凭证不属该节点 404 ORD_045（5045）——均原样透传。</p>
     *
     * @param orderId 订单标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @param nodeId  付款节点标识（TSID 十进制字符串）
     * @param command 打回命令体（依据必填归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（ORD_036/037/038/042/043/045 等，不做映射）
     */
    public AiplatformPaymentPlanWireResponse rejectPayment(
            String orderId, String nodeId, AiplatformPaymentRejectWireRequest command) {
        String url = baseUrl + "/api/backoffice/orders/" + encode(orderId)
                + "/payment-nodes/" + encode(nodeId) + "/reject";
        log.debug("AiplatformClient.rejectPayment: {}", url);
        try {
            ApiResponse<AiplatformPaymentPlanWireResponse> resp =
                    openApiClient.post(url, command, PAYMENT_PLAN_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 下载付款凭证内容（透传 aiplatform）——后台核验看证的唯一触字节口：凭证文件字节直出
     * （元数据行上的 fileName/contentType 随行进响应头），<strong>无 ApiResponse 信封</strong>
     * （真实媒体类型＋Content-Disposition attachment 文件名，先例＝源码包端点——设计资产包
     * 端点已随设计线退役）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/payment-vouchers/{voucherId}/content}（#337
     * 已冻结）：经 cartisan-openapi {@link OpenApiClient#download} 取回原始字节 + 响应头——
     * ofByteArray 保全二进制（ofString 会经 UTF-8 解码不可逆损坏，PDF/图片字节即回归锚点）。
     * 内存中转、不落盘。凭证不存在（含畸形 id／伴行字节缺行）404 <strong>ORD_045</strong>
     * （5045，同译不顶替）——错误信封在 body 里，{@code download} 内部抛
     * {@link OpenApiClientException}，此处同款翻译透传。</p>
     *
     * @param voucherId 凭证标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 ORD_045）
     * @return 二进制响应载体（HTTP 状态 + 响应头 raw 值 + 原始字节）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 ORD_045 等，不做映射）
     */
    public BinaryResponse downloadVoucherContent(String voucherId) {
        String url = baseUrl + "/api/backoffice/payment-vouchers/" + encode(voucherId) + "/content";
        log.debug("AiplatformClient.downloadVoucherContent: {}", url);
        try {
            return openApiClient.download(url);
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    // ---------- 生产承接域（issue #107，spec #102 A 批 A4——provider aiplatform #338）----------

    /**
     * 后台生产承接详情（透传 aiplatform）——承接全量面：承接字段（交付联系人/下一步说明/
     * 进展更新/预计开始时间——可空段如实 null）＋两态（1=待安排生产 2=生产中）＋动作留痕
     * 时间线（新 → 旧，append-only 全量——动作/两侧状态/依据/操作者/时间；创建行＝开工
     * 判定系统操作者 operatorId=system）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/projects/{projectId}/production-handoff}
     * （#338 已冻结）：返回 {@code ApiResponse<BackofficeProductionHandoffResponse>}。承接
     * <strong>挂项目唯一</strong>（只建一次——全生命周期一行，创建由开工判定系统触发、
     * 无人工创建口）；无承接记录（开工判定未触发）404 <strong>PRJ_055</strong>（4055，
     * 前端缺席＝不渲染面板）；项目不存在（含畸形 id）404 PRJ_001（4001）——均原样透传。</p>
     *
     * @param projectId 项目标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 PRJ_001）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（PRJ_001/PRJ_055 等，不做映射）
     */
    public AiplatformProductionHandoffWireResponse getProductionHandoff(String projectId) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(projectId) + "/production-handoff";
        log.debug("AiplatformClient.getProductionHandoff: {}", url);
        try {
            ApiResponse<AiplatformProductionHandoffWireResponse> resp =
                    openApiClient.get(url, PRODUCTION_HANDOFF_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 生产承接信息更新（透传 aiplatform）——「生产承接更新」之字段面：交付联系人/下一步
     * 说明/进展更新/预计开始时间<strong>整组替换</strong>——未录入段传 null 即清空（预计
     * 开始时间清空＝回待安排呈现，「仅真实值显示」）。状态不动（留痕行 from=to 在场快照）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/projects/{projectId}/production-handoff/update}
     * （#338 已冻结）：请求体 {@code {contact, nextStep, progressNote, estimatedStartAt, basis}}
     * 逐字镜像，返回 {@code ApiResponse<BackofficeProductionHandoffResponse>}（更新后承接
     * 现值）。X-User-Id/X-User-Name 透传头自动落痕留痕行（承接动作以操作者为审计正身，
     * 缺头 400 <strong>PRJ_059</strong> 拒）。依据必填 400 <strong>PRJ_057</strong>；字段
     * 超长 400 <strong>PRJ_058</strong>（联系人 200/下一步 1000/进展 2000/依据 1000 字上限
     * 归 provider）；无承接记录 404 <strong>PRJ_055</strong>；项目不存在 404 PRJ_001
     * ——均原样透传。</p>
     *
     * @param projectId 项目标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @param command   信息更新命令体（五字段整组——合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（PRJ_001/055/057/058/059 等，不做映射）
     */
    public AiplatformProductionHandoffWireResponse updateProductionHandoff(
            String projectId, AiplatformProductionUpdateWireRequest command) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(projectId)
                + "/production-handoff/update";
        log.debug("AiplatformClient.updateProductionHandoff: {}", url);
        try {
            ApiResponse<AiplatformProductionHandoffWireResponse> resp =
                    openApiClient.post(url, command, PRODUCTION_HANDOFF_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 生产承接推进（透传 aiplatform）——<strong>两态唯一迁移边</strong>（1=待安排生产 →
     * 2=生产中）：生产中是稳态，再推进 409 <strong>PRJ_056</strong>；依据必填 400
     * <strong>PRJ_057</strong>；操作者必携 400 <strong>PRJ_059</strong>——守卫归 provider
     * 裁决，BFF 零复算。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/projects/{projectId}/production-handoff/advance}
     * （#338 已冻结）：请求体 {@code {basis}} 逐字镜像，返回
     * {@code ApiResponse<BackofficeProductionHandoffResponse>}（推进后承接现值——两态第二
     * 实值 2=生产中）。X-User-Id/X-User-Name 透传头自动落痕留痕行（缺头 PRJ_059 拒）。
     * 无承接记录 404 <strong>PRJ_055</strong>；项目不存在 404 PRJ_001——均原样透传。</p>
     *
     * @param projectId 项目标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @param command   推进命令体（依据必填归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（PRJ_001/055/056/057/059 等，不做映射）
     */
    public AiplatformProductionHandoffWireResponse advanceProductionHandoff(
            String projectId, AiplatformProductionActionWireRequest command) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(projectId)
                + "/production-handoff/advance";
        log.debug("AiplatformClient.advanceProductionHandoff: {}", url);
        try {
            ApiResponse<AiplatformProductionHandoffWireResponse> resp =
                    openApiClient.post(url, command, PRODUCTION_HANDOFF_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 「需用户补充」置位/清零（透传 aiplatform）——前台交付状态六态盖帽标志：生产承接
     * 期间需用户补资料/确认事项时置位（required=true——前台盖帽「需用户补充」，处理
     * 入口在对话区沟通）；处理完清零（required=false）。<strong>盖帽语义归后台人工判定，
     * provider 只落项目级标志</strong>（本动作不落操作者留痕行——provider 命令面无操作者位；
     * 但平台 #754 起 X-User-Id/X-User-Name 两头必填，缺任一 400 <strong>PRJ_113</strong>＝4113）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/projects/{projectId}/production-handoff/
     * needs-user-supplement}（#338 已冻结）：请求体 {@code {required}} 逐字镜像，返回
     * {@code ApiResponse<Void>}（data null——无回读面，信封即回执）。项目不存在（含畸形
     * id）404 <strong>PRJ_001</strong>（4001）；操作者必填 400 <strong>PRJ_113</strong>（4113）
     * ——原样透传。</p>
     *
     * @param projectId 项目标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 PRJ_001）
     * @param command   置位命令体（只携布尔）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（PRJ_001/PRJ_113 等，不做映射）
     */
    public void setProductionNeedsUserSupplement(
            String projectId, AiplatformProductionSupplementWireRequest command) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(projectId)
                + "/production-handoff/needs-user-supplement";
        log.debug("AiplatformClient.setProductionNeedsUserSupplement: {}", url);
        try {
            openApiClient.post(url, command, PRODUCTION_VOID_TYPEREF);
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 分页查询项目清单（透传 aiplatform，多维检索——项目域口径；#164 删 externalId，增
     * keyword/ownerAccountId/containerStatus）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/projects}（#159 已冻结；#748 契约更新）：返回
     * {@code ApiResponse<PageResponse<BackofficeProjectSummaryResponse>>}。与订单清单的差异：
     * {@code status} 为<strong>三档单选</strong>（1=进行中 3=已归档；缺省＝全部、归档项目缺省含），
     * 单值直传无逗号拼接；精确维度是 {@code projectId}。ownerAccountId 查无/非数值、projectId
     * 非数值时 provider 如实返回空清单 200（无命非错误）；keyword 匹配项目名或所属用户显示名
     * （不匹配登录标识）；containerStatus 六档（1=未生成 2=启动中 3=已封存 4=休眠 5=运行中 6=异常），
     * 非法码/过滤参数绑定失败 400 PRJ_014（数字业务码 4014）原样透传。归档项目照读、已删项目
     * 不可见（provider 真删无墓碑——语义透传，本客户端不二次过滤）。</p>
     *
     * <p>page 1-based 直传零换算（同订单），provider clamp（page≥1、size∈[1,100]）行为透传。</p>
     *
     * @param filter wire 层过滤参数（由应用层从 {@code AiplatformProjectQuery} 映射而来）
     * @param page   页码，<strong>1-based</strong>（北向原样直传）
     * @param size   每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 PRJ_014 等，不做映射）
     */
    public PageResponse<AiplatformProjectSummaryWireResponse> listProjects(AiplatformProjectListWireRequest filter,
                                                                           int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/projects?page=").append(page)
                .append("&size=").append(size);
        // status 单选（1=进行中 3=已归档）：单值直传——与订单域多选拼逗号有意不同
        appendParam(url, "status", filter.status());
        appendParam(url, "createdFrom", filter.createdFrom());
        appendParam(url, "createdTo", filter.createdTo());
        appendParam(url, "ownerAccountId", filter.ownerAccountId());
        appendParam(url, "projectId", filter.projectId());
        appendParam(url, "keepRunning", filter.keepRunning());
        appendParam(url, "keyword", filter.keyword());
        appendParam(url, "containerStatus", filter.containerStatus());
        log.debug("AiplatformClient.listProjects: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformProjectSummaryWireResponse>> resp =
                    openApiClient.get(url.toString(), PROJECT_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 查询项目详情（透传 aiplatform）——清单字段全量 + 订单引用（activeOrder/latestOrder）
     * + 成本指针（costSummary：按币种 BigDecimal + unpriced 标记）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/projects/{id}}（#159 + #164 成本指针）：
     * 返回 {@code ApiResponse<BackofficeProjectDetailResponse>}；项目不存在（含已删——真删无墓碑）
     * 时 HTTP 404 + 数字业务码 4001（PRJ_001）原样透传。归档项目照读。</p>
     *
     * @param id 项目标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 PRJ_001）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_001 等，不做映射）
     */
    public AiplatformProjectDetailWireResponse getProject(String id) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(id);
        log.debug("AiplatformClient.getProject: {}", url);
        try {
            ApiResponse<AiplatformProjectDetailWireResponse> resp = openApiClient.get(url, PROJECT_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 「保持运行」开关写口（透传 aiplatform，issue #159 镜像 aiplatform #739–#743）——打开/关闭
     * 项目上的手动开关，返回更新后的项目详情（含 keepRunning / keepRunningNote /
     * keepRunningEnabledAt / keepRunningStarting）。
     *
     * <p>对接 aiplatform {@code PUT /api/backoffice/projects/{id}/keep-running}（#740/#741）：
     * 请求体 {@code {enabled, note?}} 逐字镜像（enabled Boolean 装箱必填、note 可选至多 200 字，
     * 空白归一 null 归 provider），HTTP <strong>PUT</strong> 动词经框架 {@link OpenApiClient#put}；
     * 返回 {@code ApiResponse<BackofficeProjectDetailResponse>}。{@code id} 为字符串路径参数原样
     * 出站——admin 透传不预校验：项目不存在或畸形 id 404 PRJ_001（4001）、操作者缺失 400
     * PRJ_109（4109）、备注超长 400 PRJ_110（4110）、未生成过系统的项目打开 409 PRJ_111（4111）、
     * 缺目标态 400 PRJ_112（4112）均由 provider 裁决原样透传。操作者身份经框架
     * {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name} 头。重复打开/重复关闭幂等成功。</p>
     *
     * @param id      项目标识（TSID 十进制字符串；admin 不预检）
     * @param command 开关命令体（缺 body 传 null enabled/note，合法性与业务守卫归 provider）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_001、400 PRJ_109~112、409 PRJ_111 等，不做映射）
     */
    public AiplatformProjectDetailWireResponse setProjectKeepRunning(
            String id, AiplatformKeepRunningToggleWireRequest command) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(id) + "/keep-running";
        log.debug("AiplatformClient.setProjectKeepRunning: {}", url);
        try {
            ApiResponse<AiplatformProjectDetailWireResponse> resp =
                    openApiClient.put(url, command, PROJECT_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 读项目「保持运行」开关操作记录（透传 aiplatform，issue #164 镜像平台 #748）——分页新在前
     * （actedAt 倒序，provider 定死）；操作者两肢＋动作码与名＋备注＋动作时间。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/projects/{id}/keep-running-actions}：返回
     * {@code ApiResponse<PageResponse<BackofficeKeepRunningActionResponse>>}。项目不存在或畸形 id
     * 404 PRJ_001（4001）原样透传；page 1-based 直传零换算，provider clamp 行为透传。</p>
     *
     * @param id   项目标识（TSID 十进制字符串；admin 不预检）
     * @param page 页码，<strong>1-based</strong>（北向原样直传）
     * @param size 每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_001 等，不做映射）
     */
    public PageResponse<AiplatformKeepRunningActionWireResponse> listProjectKeepRunningActions(
            String id, int page, int size) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(id)
                + "/keep-running-actions?page=" + page + "&size=" + size;
        log.debug("AiplatformClient.listProjectKeepRunningActions: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformKeepRunningActionWireResponse>> resp =
                    openApiClient.get(url, PROJECT_KEEP_RUNNING_ACTION_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 读项目对话史（透传 aiplatform）——对话面全量同序（用户发言/智能体回复/问答卡/问答作答/
     * 收尾卡/平台轻引导，id 升序＝对话序），过程明细不在其中。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/projects/{id}/conversation}（#162 深读三组）：
     * 返回 {@code ApiResponse<List<ConversationEntryResponse>>}（data 为裸 List，非分页载体）。
     * {@code kind} 为 Integer code + {@code kindName} 中文名随行（aiplatform#186 已落，provider
     * 出口提供——BFF 透传 provider 值）；{@code question}/{@code closing} 载荷 JSON 原样透传。
     * 项目不存在 404 PRJ_001（4001）原样透传。</p>
     *
     * @param id 项目标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_001 等，不做映射）
     */
    public List<AiplatformConversationEntryWireResponse> getConversation(String id) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(id) + "/conversation";
        log.debug("AiplatformClient.getConversation: {}", url);
        try {
            ApiResponse<List<AiplatformConversationEntryWireResponse>> resp =
                    openApiClient.get(url, CONVERSATION_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 读项目 PRD（透传 aiplatform）——直读项目 dev 工作区 {@code docs/PRD.md}（事实源，
     * v1 无版本链只最新版），markdown 正文 + updatedAt（文件 mtime，秒精度 Instant）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/projects/{id}/prd}（#162 深读三组，口径照
     * 用户面 #41）：返回 {@code ApiResponse<PrdResponse>}。未产出（工作区无该文件）HTTP 404 +
     * 数字业务码 4015（PRJ_015，与项目不存在 PRJ_001 区分）；环境故障 500 WSP_002（1002）——
     * 均原样透传。</p>
     *
     * @param id 项目标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_001/PRJ_015、500 WSP_002 等，不做映射）
     */
    public AiplatformPrdWireResponse getPrd(String id) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(id) + "/prd";
        log.debug("AiplatformClient.getPrd: {}", url);
        try {
            ApiResponse<AiplatformPrdWireResponse> resp = openApiClient.get(url, PROJECT_PRD_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 读项目版本列表（透传 aiplatform）——正本＝容器内 git log（无库表），每轮生成探活通过即自动
     * 记一个用户面版本；每条带三个标记字段（versionNo 版本号 vN／current 序列首条＝最新交付／
     * confirmed 项目确认指针所指、已用于签约——下单时冻结为订单的 confirmedVersionNo）；排序
     * 新→旧定死；零版本（尚无收口）＝空列表非错误。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/projects/{id}/versions}（#162 深读三组，
     * 口径照用户面 #91/#93）：返回 {@code ApiResponse<List<VersionResponse>>}（data 为裸 List）。
     * 项目不存在 404 PRJ_001（4001）；环境故障 500 WSP_002（1002）——均原样透传。</p>
     *
     * @param id 项目标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_001、500 WSP_002 等，不做映射）
     */
    public List<AiplatformVersionWireResponse> listVersions(String id) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(id) + "/versions";
        log.debug("AiplatformClient.listVersions: {}", url);
        try {
            ApiResponse<List<AiplatformVersionWireResponse>> resp = openApiClient.get(url, VERSION_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 读项目版本详情（透传 aiplatform）——版本元数据＋closing 载荷位（<strong>恒 null</strong>：
     * 版本不挂收尾卡，收尾卡内容在对话史 kind=5 条目；载荷位是开放对象，wire 上携带对象时 Map
     * 原样透传不解读）。runId＝成版 run 标识（用户面版本携带，旧回滚版本为 null）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/projects/{id}/versions/{ref}}（#162 深读三组）：
     * 返回 {@code ApiResponse<VersionDetailResponse>}。ref＝commit hash（hex 40 位）——非 hash
     * 形态 HTTP 404 + 数字业务码 4028（PRJ_028，provider 侧裁决且不触工作区，shell 注入防线）；
     * 项目不存在 404 PRJ_001（4001）；环境故障 500 WSP_002（1002）——均原样透传。</p>
     *
     * @param id  项目标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @param ref 版本 ref（commit hash，hex 40 位；形态裁决归 provider）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_001/PRJ_028、500 WSP_002 等，不做映射）
     */
    public AiplatformVersionDetailWireResponse getVersion(String id, String ref) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(id) + "/versions/" + encode(ref);
        log.debug("AiplatformClient.getVersion: {}", url);
        try {
            ApiResponse<AiplatformVersionDetailWireResponse> resp = openApiClient.get(url, VERSION_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 读项目文件树（透传 aiplatform）——交付文件视图＝项目 dev 工作区剔除非交付物（data/、
     * .platform/、node_modules/ 与 .env——与源码包同口径）后的只读文件清单 [{path, size}]，
     * 按路径稳定排序；只列文件（目录由调用方按路径段合成）。文件区挂项目不挂订单——未下单
     * 项目可浏览（排障不依赖成交）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/projects/{id}/files}（#163 文件区，口径照
     * 用户面文件树读口）：返回 {@code ApiResponse<ProjectFilesResponse>}。归档项目照读（工作区
     * 保留）；项目不存在 404 PRJ_001（4001）、环境故障 500 WSP_002（1002）——均原样透传。</p>
     *
     * @param id 项目标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_001、500 WSP_002 等，不做映射）
     */
    public AiplatformProjectFilesWireResponse getProjectFiles(String id) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(id) + "/files";
        log.debug("AiplatformClient.getProjectFiles: {}", url);
        try {
            ApiResponse<AiplatformProjectFilesWireResponse> resp = openApiClient.get(url, PROJECT_FILES_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 读项目文本文件内容（透传 aiplatform，「点看」）——path 为工作区相对路径（文件树条目原样
     * 回传），provider 只收文本且限大小。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/projects/{id}/files/content?path=}（#163）：
     * 返回 {@code ApiResponse<ProjectFileContentResponse>}。只读策略归 provider 裁决、本客户端
     * <strong>不预检不解释</strong>（issue #71）：非交付物/机密（根级 .env）/逃逸路径 400
     * PRJ_020（4020，判定层拒绝、工作区不被触达）；文件不存在 404 PRJ_021（4021）；超在线
     * 查看上限（1 MiB，容器侧拦截不读取）400 PRJ_022（4022）；非文本（正文含 NUL）400
     * PRJ_023（4023）——均原样透传。归档项目照读；未下单项目照读。</p>
     *
     * @param id   项目标识（TSID 十进制字符串，provider 侧 lenient 解析）
     * @param path 工作区相对路径（文件树条目原样回传；裁决归 provider）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（PRJ_020/021/022/023 等，不做映射）
     */
    public AiplatformProjectFileContentWireResponse getProjectFileContent(String id, String path) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/projects/").append(encode(id)).append("/files/content");
        appendParam(url, "path", path);
        log.debug("AiplatformClient.getProjectFileContent: {}", url);
        try {
            ApiResponse<AiplatformProjectFileContentWireResponse> resp =
                    openApiClient.get(url.toString(), PROJECT_FILE_CONTENT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 下载项目文件包（透传 aiplatform）——tar.gz 二进制流，两态文件名由 provider 决定：已封存
     * 项目直取封存包（整卷口径——含数据库与机密，卷已删、包是唯一事实，{id}-archive.tar.gz）；
     * 未封存项目即时导出源码包（交付口径：排 node_modules/.env 等，与订单源码包同一导出实现，
     * {id}-source.tar.gz）。沙箱休眠中会先同步唤醒重建再打包（分钟内）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/projects/{id}/files/package}（#174）：
     * <strong>无 ApiResponse 信封</strong>（{@code application/gzip} + Content-Disposition 文件名），
     * 经 cartisan-openapi {@link OpenApiClient#download} 取回原始字节 + 响应头——ofByteArray
     * 保全 gzip 字节（ofString 会经 UTF-8 解码不可逆损坏）。内存中转、不落盘。BFF 不判封存态
     * ——sealed/source 两态由 provider 的 Content-Disposition 原值表达、原样透传。</p>
     *
     * <p>项目不存在 404 PRJ_001（4001）；封存态无包记录/包不可读 404 WSP_016（1016）；环境
     * 故障 500 WSP_002（1002）——错误信封在 body 里，{@code download} 内部抛
     * {@link OpenApiClientException}，此处同款翻译透传。</p>
     *
     * @param id 项目标识（TSID 十进制字符串）
     * @return 二进制响应载体（HTTP 状态 + 响应头 raw 值 + 原始字节）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_001/WSP_016、500 WSP_002 等，不做映射）
     */
    public BinaryResponse downloadProjectFilesPackage(String id) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(id) + "/files/package";
        log.debug("AiplatformClient.downloadProjectFilesPackage: {}", url);
        try {
            return openApiClient.download(url);
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 分页查询沙箱清单（透传 aiplatform，期望态/实态两维过滤——漂移发现口径）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/workspaces}（#173 观测面；#487 实态列转采样快照，
     * issue #126）：返回 {@code ApiResponse<PageResponse<BackofficeWorkspaceSummaryResponse>>}。两维均
     * <strong>单选</strong> Integer code、可组合、可缺省（null＝该维不过滤）：{@code desired} 期望态
     * （1=运行 2=休眠 3=封存，DB 意图侧）、{@code actual} 容器实态（1=运行中 2=已停止 3=无容器
     * 4=未知——按最近采样帧内存过滤，total 如实＝筛后计数；{@code actual=3} 即捞「期望运行而实态已亡」
     * 漂移清单）。实态列（containerState/volumeSizeBytes）为扫描轮采样快照（sampledAt 新鲜度标注，
     * 未采样全 null）——响应秒级稳定零 docker 调用。另带在册失联标记 {@code lostAt}（可空，
     * aiplatform #488，issue #127）：非 null＝项目行已删而物理资源仍在，只标记待人工裁决。
     * 过滤参数绑定失败 400 WSP_014（数字业务码 1014）
     * 原样透传。</p>
     *
     * <p>page 1-based 直传零换算（同订单/项目），provider clamp（page≥1、size∈[1,100]）行为透传。</p>
     *
     * @param filter wire 层过滤参数（由应用层从 {@code AiplatformWorkspaceQuery} 映射而来）
     * @param page   页码，<strong>1-based</strong>（北向原样直传）
     * @param size   每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 WSP_014 等，不做映射）
     */
    public PageResponse<AiplatformWorkspaceSummaryWireResponse> listWorkspaces(
            AiplatformWorkspaceListWireRequest filter, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/workspaces?page=").append(page)
                .append("&size=").append(size);
        appendParam(url, "desired", filter.desired());
        appendParam(url, "actual", filter.actual());
        appendParam(url, "projectId", filter.projectId());
        log.debug("AiplatformClient.listWorkspaces: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformWorkspaceSummaryWireResponse>> resp =
                    openApiClient.get(url.toString(), WORKSPACE_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 查询沙箱详情（透传 aiplatform）——清单行超集：全量字段＋所属项目引用＋中间件资源清单
     * （连接串原文，容器内回环形态）＋置备失败原因/封存包寻址键/审计列。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/workspaces/{id}}（#173 观测面）：返回
     * {@code ApiResponse<BackofficeWorkspaceDetailResponse>}；工作区不存在（含畸形 id——provider 侧
     * lenient 解析）时 HTTP 404 + 数字业务码 1001（WSP_001）原样透传。</p>
     *
     * @param id 工作区标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 WSP_001）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 WSP_001 等，不做映射）
     */
    public AiplatformWorkspaceDetailWireResponse getWorkspace(String id) {
        String url = baseUrl + "/api/backoffice/workspaces/" + encode(id);
        log.debug("AiplatformClient.getWorkspace: {}", url);
        try {
            ApiResponse<AiplatformWorkspaceDetailWireResponse> resp = openApiClient.get(url, WORKSPACE_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 唤醒沙箱（透传 aiplatform）——收敛到 READY＋（已生成项目）应用在服，同步等结果；容器缺失/
     * 被杀走幂等重建（卷保留）；封存态走深度唤醒（解包回卷＋依赖重装，分钟级）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/workspaces/{id}/wake}（#174 动作面）：<strong>无
     * 请求体</strong>，返回 {@code ApiResponse<BackofficeWorkspaceDetailResponse>}（动作后的观测详情）。
     * 操作者身份经框架 {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name} 头（RequestContext
     * →provider 落痕动作行，缺头落空）。工作区不存在 404 WSP_001（1001）、非 DEV 400 WSP_007（1007）、
     * 封存包不可读 404 WSP_016（1016）、置备等待超时 500 WSP_011（1011）——均原样透传。</p>
     *
     * @param id 工作区标识（TSID 十进制字符串）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 WSP_001 等，不做映射）
     */
    public AiplatformWorkspaceDetailWireResponse wakeWorkspace(String id) {
        return postWorkspaceAction(id, "wake");
    }

    /**
     * 强制休眠沙箱（透传 aiplatform）——管理员的即时止损口：删容器保卷、期望态置休眠（不等闲置
     * 阈值）；已休眠＝幂等成功（补删残留容器）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/workspaces/{id}/hibernate}（#174）：无请求体，
     * 回执＝动作后的观测详情。封存态拒 400 WSP_009（1009，卷已删先唤醒）、run 在途拒 409
     * WSP_015（1015）、收敛任务在途 409 WSP_017（1017）——均原样透传。操作者透传头落痕同唤醒。</p>
     *
     * @param id 工作区标识（TSID 十进制字符串）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 WSP_009、409 WSP_015 等，不做映射）
     */
    public AiplatformWorkspaceDetailWireResponse hibernateWorkspace(String id) {
        return postWorkspaceAction(id, "hibernate");
    }

    /**
     * 强制重建沙箱（透传 aiplatform）——「预览死了」型漂移的标准化处置（替代手工 docker 拉）：
     * 在跑但坏了的容器也杀（卷保留、数据不动），走唤醒内核同一重建路径收敛回 READY。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/workspaces/{id}/rebuild}（#174）：无请求体，
     * 回执＝动作后的观测详情。封存态拒 400 WSP_009（1009，空卷重建＝掩埋数据丢失——先唤醒）、
     * run 在途拒 409 WSP_015（1015）、收敛任务在途 409 WSP_017（1017）、重建重试上限落 FAILED
     * 时 500 WSP_010（1010，可再触发）——均原样透传。操作者透传头落痕同唤醒。</p>
     *
     * @param id 工作区标识（TSID 十进制字符串）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 WSP_009、500 WSP_010 等，不做映射）
     */
    public AiplatformWorkspaceDetailWireResponse rebuildWorkspace(String id) {
        return postWorkspaceAction(id, "rebuild");
    }

    /**
     * 封存沙箱（透传 aiplatform）——动作序同闲置满期的自动封存：删容器→整卷打包（仅排可重建缓存）
     * 落平台存储→期望态置封存＋包元数据→删卷（失败由扫描下轮收敛）；RUNNING 起点可用（即时深回收）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/workspaces/{id}/seal}（#174）：无请求体，回执＝
     * 动作后的观测详情（含封存包元数据）。重复封存拒 400 WSP_009（1009，走「唤醒→休眠→封存」周期）、
     * run 在途拒 409 WSP_015（1015）、收敛任务在途 409 WSP_017（1017）——均原样透传。
     * 操作者透传头落痕同唤醒。</p>
     *
     * @param id 工作区标识（TSID 十进制字符串）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 WSP_009、409 WSP_015 等，不做映射）
     */
    public AiplatformWorkspaceDetailWireResponse sealWorkspace(String id) {
        return postWorkspaceAction(id, "seal");
    }

    /**
     * 四干预动作共用的出站形状（#174）：{@code POST /api/backoffice/workspaces/{id}/{action}}——
     * 无请求体（框架 {@code OpenApiClient.post} 对 null body 发空 body），返回
     * {@code ApiResponse<BackofficeWorkspaceDetailResponse>} 信封取 {@code .data()}；操作者身份由
     * 框架经 {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传（identity 同款）。
     */
    private AiplatformWorkspaceDetailWireResponse postWorkspaceAction(String id, String action) {
        String url = baseUrl + "/api/backoffice/workspaces/" + encode(id) + "/" + action;
        log.debug("AiplatformClient.workspaceAction[{}]: {}", action, url);
        try {
            // 无请求体：框架 OpenApiClient.post 对 null body 发空 body（POST 仍带 application/json），
            // provider 端只读路径参数（同 payment 主动查行先例）
            ApiResponse<AiplatformWorkspaceDetailWireResponse> resp =
                    openApiClient.post(url, null, WORKSPACE_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 项目级一键回收（透传 aiplatform，issue #129——镜像 aiplatform #490 #473/ADR-0045「一键
     * 回收」）：删除＋清残＋四面报告一次完成——在飞 run 先级联停止（承 #477）→ 工作区销毁
     * （#485 销毁终态一致内核）→ prj_* 真删级联（受理即删，与用户面 DELETE 同内核）。用途：
     * 账户属主无会话凭证的项目不再裸操改挂属主；生成中项目回收不留僵尸任务。运维通道不经
     * 用户会话凭证——签名面担保调用应用，归属不查。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/projects/{id}/reclaim}（#490）：无请求体，
     * 回执＝同形回收报告（四面〔容器/卷/注册表行/项目行〕逐面 CLEAN/RESIDUE/UNKNOWN＋
     * residueFree 零残留判据〔UNKNOWN 不算清〕＋runsStopped＋操作者两列＋reclaimedAt）。
     * 物理销毁尽力而为不阻断记录删除（受理即删），残留如实红不报错重试、归扫描轮/手动清扫
     * （#486/#489）收编。动刀类走 admin 手动＋留痕（ADR-0045）：操作者身份经框架自动带
     * {@code X-User-Id/X-User-Name} 头落 append-only {@code wsp_reclaim_actions}（平台 #755 起
     * 两头必填，缺任一 400 <strong>PRJ_114</strong>＝4114——被拒不落行）；成功落痕、未成不留痕。
     * 项目不存在 404 PRJ_001（数字业务码
     * 4001）；销毁自身失败 500（未成不留痕，可重试）——均原样透传。</p>
     *
     * @param id 项目标识（TSID 十进制字符串）
     * @return 同形回收报告（scope=PROJECT）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_001、400 PRJ_114、500 等，不做映射）
     */
    public AiplatformReclaimWireResponse reclaimProject(String id) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(id) + "/reclaim";
        log.debug("AiplatformClient.reclaimProject: {}", url);
        try {
            // 无请求体：框架 OpenApiClient.post 对 null body 发空 body（同沙箱动作/手动清扫先例）
            ApiResponse<AiplatformReclaimWireResponse> resp =
                    openApiClient.post(url, null, RECLAIM_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 工作区级一键回收（透传 aiplatform，issue #129——镜像 aiplatform #490）：单台工作区三清
     * （容器/卷/注册表行，#485 销毁终态一致内核），<strong>项目行与其余资产不动</strong>（回执
     * projectRow＝UNTOUCHED 如实分示）；#488 在册失联行（lostAt 标记）的人工裁决出口——确认
     * 后回收，标记随注册行级联消亡。所属项目有在飞 run 先级联停止（承 #477）；无所属（失联
     * 裁决/fork）无停止面可挂，runsStopped 如实 false。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/workspaces/{id}/reclaim}（#490）：无请求体，
     * 回执＝同形回收报告（三面〔容器/卷/注册表行〕逐面 CLEAN/RESIDUE/UNKNOWN＋项目面
     * UNTOUCHED＋residueFree〔UNKNOWN 不算清〕＋runsStopped＋操作者两列＋reclaimedAt）。
     * 操作者透传头落痕同项目级（append-only {@code wsp_reclaim_actions}；平台 #755 起两头必填，
     * 缺任一 400 <strong>WSP_020</strong>＝1020——被拒不落行）。
     * 工作区不存在（含畸形 id）404 WSP_001（数字业务码 1001）；销毁自身失败 500（未成不留痕，
     * 可重试）——均原样透传。</p>
     *
     * @param id 工作区标识（TSID 十进制字符串）
     * @return 同形回收报告（scope=WORKSPACE）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 WSP_001、400 WSP_020、500 等，不做映射）
     */
    public AiplatformReclaimWireResponse reclaimWorkspace(String id) {
        String url = baseUrl + "/api/backoffice/workspaces/" + encode(id) + "/reclaim";
        log.debug("AiplatformClient.reclaimWorkspace: {}", url);
        try {
            // 无请求体：框架 OpenApiClient.post 对 null body 发空 body（同项目级 reclaim 先例）
            ApiResponse<AiplatformReclaimWireResponse> resp =
                    openApiClient.post(url, null, RECLAIM_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 平台成本全局总览（透传 aiplatform）——全平台跨项目观测模型开销构成：五档总量 + 平台成本
     * （token × 事件时点生效单价，币种分桶直读不折算）+ 分模型 + 分智能体（agentKind 裸维度串
     * + agentKindName 随行——aiplatform#186 已落）+ 成本观测切片桶 byBucket（#536：1=获客成本
     * 2=用户费用——按付费状态翻转时点对事件时间戳分桶，未翻转项目全量获客成本桶；按用量产生、
     * 没用量的桶不出现）。cost 桶含按张/按次计费项成本（#288/#710：billingItem=6 按张存量、
     * 7 网页搜索按次——按事件时点生效单价 ÷ 每 N 单位换算，与 token 成本同桶混算不单列）；
     * 按张/按次事件 token 五档为零，不进 total/byModel/byAgentKind 五档分解（与 token 并列不混算）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/costs/overview}（#161 成本运营）：返回
     * {@code ApiResponse<BackofficeCostOverviewResponse>}。空窗/无数据返回全零 total 与空分桶
     * （不是错误）；查询参数绑定失败 400 METER_011（数字业务码 3011）原样透传。</p>
     *
     * <p>时间窗 {@code [from, to)} 半开、ISO-8601 Instant（UTC 带 Z）；provider 侧可缺省，北向
     * <strong>必填</strong>（issue #67：不设默认窗口）——出站恒带双参。Instant 出站取
     * {@code Instant.toString()}（ISO_INSTANT 确定形，秒恒在场、UTC 带 Z），provider 的
     * {@code @RequestParam Instant} 同形解析。</p>
     *
     * @param window wire 层时间窗（由应用层从 {@code AiplatformCostQuery} 映射而来）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 METER_011 等，不做映射）
     */
    public AiplatformCostOverviewWireResponse getCostOverview(AiplatformCostWindowWireRequest window) {
        StringBuilder url = new StringBuilder(baseUrl).append("/api/backoffice/costs/overview");
        appendWindow(url, window);
        log.debug("AiplatformClient.getCostOverview: {}", url);
        try {
            ApiResponse<AiplatformCostOverviewWireResponse> resp =
                    openApiClient.get(url.toString(), COST_OVERVIEW_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * unpriced 全局警示（透传 aiplatform，用量驱动）——窗口内有用量且事件时点无生效单价
     * 的 (provider, model, 计费项, 带) 逐项列出（#710 新形含 billingItem/billingItemName/
     * meteringUnit/quantity，quantity 只计无价分量）。静态配价缺口不做（无用量＝
     * 无实际损失）；据此发现漏配价并及时补价（历史成本不漂移）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/costs/unpriced}（#161）：返回
     * {@code ApiResponse<BackofficeUnpricedUsageResponse>}；空窗/无未配价用量返回空 items
     * （不是错误）；绑定失败 400 METER_011（3011）原样透传。</p>
     *
     * @param window wire 层时间窗
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 METER_011 等，不做映射）
     */
    public AiplatformUnpricedUsageWireResponse getUnpricedUsage(AiplatformCostWindowWireRequest window) {
        StringBuilder url = new StringBuilder(baseUrl).append("/api/backoffice/costs/unpriced");
        appendWindow(url, window);
        log.debug("AiplatformClient.getUnpricedUsage: {}", url);
        try {
            ApiResponse<AiplatformUnpricedUsageWireResponse> resp =
                    openApiClient.get(url.toString(), UNPRICED_USAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 分页查询项目成本清单（透传 aiplatform，成本降序）——窗口内有 token 用量的各项目成本汇总
     * （行内成本观测切片桶 byBucket：未翻转项目全量获客成本桶——该桶 cost 与行 cost 同源相等，
     * 窗口内无翻转后用量时用户费用桶缺席）；排序服务端定死成本降序（全未配价项目排后且
     * allUnpriced=true、同序按 projectId 升序稳定）；已删项目的历史花费照列（成本观测不抹历史）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/costs/projects}（#164）：返回
     * {@code ApiResponse<PageResponse<BackofficeProjectCostResponse>>}（page 1-based、total JSON
     * string——cartisan-web 全局 Long→ToStringSerializer）。page 1-based 直传零换算（同订单/
     * 项目/沙箱），provider clamp（page≥1、size∈[1,100] 默认 20）行为透传、本客户端不重复夹取。</p>
     *
     * @param window  wire 层时间窗
     * @param keyword 项目名包含匹配关键字（null 不出站——#755 平台最终契约，issue #165）
     * @param page    页码，<strong>1-based</strong>（北向原样直传）
     * @param size    每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 METER_011 等，不做映射）
     */
    public PageResponse<AiplatformProjectCostWireResponse> listProjectCosts(
            AiplatformCostWindowWireRequest window, String keyword, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/costs/projects?page=").append(page)
                .append("&size=").append(size);
        appendWindow(url, window);
        // #755 平台最终契约：项目名包含匹配关键字（null 不出站；issue #165）
        appendParam(url, "keyword", keyword);
        log.debug("AiplatformClient.listProjectCosts: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformProjectCostWireResponse>> resp =
                    openApiClient.get(url.toString(), PROJECT_COST_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 单项目成本下钻（透传 aiplatform）——byModel/byAgentKind 分解 + 未配价档位（与 cost 互补
     * 不重叠，bySubject 口径无 token 计数）。{@code projectId} 为计量 subject 原值（写侧口径
     * projectId 十进制串，provider 不解释存在性）：无用量/查无此号返回全零 total 与空结构
     * （明确空态，非错误、不 404）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/costs/projects/{projectId}}（#164）：返回
     * {@code ApiResponse<BackofficeProjectCostDetailResponse>}；绑定失败 400 METER_011（3011）
     * 原样透传。</p>
     *
     * @param projectId 项目标识（计量 subject 原值，provider 不解释存在性）
     * @param window    wire 层时间窗
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 METER_011 等，不做映射）
     */
    public AiplatformProjectCostDetailWireResponse getProjectCostDetail(
            String projectId, AiplatformCostWindowWireRequest window) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/costs/projects/").append(encode(projectId));
        appendWindow(url, window);
        log.debug("AiplatformClient.getProjectCostDetail: {}", url);
        try {
            ApiResponse<AiplatformProjectCostDetailWireResponse> resp =
                    openApiClient.get(url.toString(), PROJECT_COST_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 分页查询单价行清单（透传 aiplatform，含历史行——价史全貌）。billingItem 计费项
     * （1=输入（缓存未命中） 2=输出 3=输入（缓存命中） 4=缓存写 5=思考〔参考数〕 6=按张〔存量〕
     * 7=网页搜索——Integer code + billingItemName/meteringUnit 随行；unitPrice 语义为每 unitSize
     * 个计量单位的价格，unitSize 存量行＝1）；band 时段带两列（1=峰 2=谷＋bandName 随行，
     * #498/ADR-0044——null＝不区分时段两列同 null，按张/按次项不分时段）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/price-entries}（#160 已冻结）：返回
     * {@code ApiResponse<PageResponse<UnitPriceEntryResponse>>}。provider/model 均为匹配键成分＝
     * 精确等值过滤、均可缺省（缺省＝全量行）；排序服务端定死＝生效起点倒序（新段在前，同起点
     * id 倒序稳定）；effectiveTo 为 null 即当前行。行带操作者两列（最近管理动作留痕；存量行/
     * 种子脚本种入行落 null）。绑定裁决两段：非整数 page/size 在<strong>北向绑定层</strong>即 404
     * （框架类型不匹配口径，到不了本方法）；provider 侧绑定失败 400 METER_009（数字业务码 3009）
     * 仅在 provider 契约演进（如过滤维度加类型化标量）时可能出现——错误信封忠实透传。</p>
     *
     * <p>page 1-based 直传零换算（同订单/项目/沙箱/成本），provider clamp（page≥1、size∈[1,100]
     * 默认 20）行为透传、本客户端不重复夹取。</p>
     *
     * @param filter wire 层过滤参数（由应用层从 {@code AiplatformPriceEntryQuery} 映射而来）
     * @param page   页码，<strong>1-based</strong>（北向原样直传）
     * @param size   每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 METER_009 等，不做映射）
     */
    public PageResponse<AiplatformUnitPriceEntryWireResponse> listPriceEntries(
            AiplatformPriceEntryListWireRequest filter, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/price-entries?page=").append(page)
                .append("&size=").append(size);
        appendParam(url, "provider", filter.provider());
        appendParam(url, "model", filter.model());
        log.debug("AiplatformClient.listPriceEntries: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformUnitPriceEntryWireResponse>> resp =
                    openApiClient.get(url.toString(), PRICE_ENTRY_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 原子改价（透传 aiplatform）——单调用关当前行＋开新行（同事务，中途任一守卫失败两行都不动）。
     * 新行沿用被关行匹配键（含 billingItem 计费项；含 band 时段带——带是匹配键成分，改价命令
     * 不含 band、新行沿用被关行不可漂移，#498）；unitSize 可空＝沿用被关行。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/price-entries/{id}/reprice}（#160/#709）：请求体
     * {@code {unitPrice, unitSize, currency, effectiveFrom}} 逐字镜像（unitPrice BigDecimal→JSON
     * 明文小数——入参侧 number，响应侧读回十进制字符串，两侧类型有意不对称照实各自呈现；
     * unitSize 可空 BigInteger→JSON number，null＝沿用被关行；effectiveFrom 可空＝缺省即时、
     * 含未来时点＝预发布——预发布与同键同带重叠校验语义由 provider 承担，BFF 不代填时点不预判），
     * 返回 {@code ApiResponse<UnitPriceEntryRepriceResponse>}——
     * {@code {closed, opened}} 双行回执（被关行落 effectiveTo＝新起点且保留其原开行留痕，新行
     * 沿用匹配键、带改价操作者；两行 band 如实回显且相等——新行沿用被关行）。操作者身份经框架
     * {@code OpenApiClient} 自动带
     * {@code X-User-Id/X-User-Name} 头（RequestContext→provider 落痕新行；平台 #755 起两头必填，
     * 缺任一 400 <strong>METER_023</strong>＝3023 原样透传）。</p>
     *
     * <p>行不存在（含畸形 id——provider 侧 lenient 解析）404 METER_006（3006）；字段不完整/
     * 单价负数 400 METER_004（3004）；币种非 ISO 4217 400 METER_010（3010）；起点早于被关行起点
     * 400 METER_005（3005）；目标非当前行 409 METER_007（3007）；区间重叠
     * 409 METER_008（3008）；unitSize 非正整数 400 METER_019（3019）；参考数计费项不可配价
     * 400 METER_020（3020）；按次/按张项带时段带 400 METER_022（3022）——均原样透传。</p>
     *
     * @param id      单价行标识（TSID 十进制字符串）
     * @param command 改价命令体（由应用层从北向命令映射而来，字段合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（METER_004/005/006/007/008/010/023 等，不做映射）
     */
    public AiplatformUnitPriceEntryRepriceWireResponse repricePriceEntry(
            String id, AiplatformPriceEntryRepriceWireRequest command) {
        String url = baseUrl + "/api/backoffice/price-entries/" + encode(id) + "/reprice";
        log.debug("AiplatformClient.repricePriceEntry: {}", url);
        try {
            ApiResponse<AiplatformUnitPriceEntryRepriceWireResponse> resp =
                    openApiClient.post(url, command, PRICE_ENTRY_REPRICE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 停用单价行（透传 aiplatform）——即时生效：关当前行（effectiveTo＝现在）不接新行，此后该匹配键
     * 用量进 unpriced（缺价不伪装 0、不阻断聚合）。对未生效的预发布行停用＝钳到自身起点成空区间
     * （从未生效）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/price-entries/{id}/deactivate}（#160）：<strong>无
     * 请求体</strong>（框架 {@code OpenApiClient.post} 对 null body 发空 body，provider 端只读路径参数——
     * 同沙箱四动作先例），返回 {@code ApiResponse<UnitPriceEntryResponse>}（被关行单行回执，band
     * 时段带如实回显、停用语义不变——#498）。操作者
     * 透传头自动落痕被关行（停用不接新行，被关行是唯一落点；平台 #755 起两头必填，缺任一
     * 400 <strong>METER_023</strong>＝3023）。行不存在（含畸形 id）
     * 404 METER_006（3006）；目标非当前行 409 METER_007（3007）——均原样透传。</p>
     *
     * @param id 单价行标识（TSID 十进制字符串）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 METER_006、409 METER_007、400 METER_023 等，不做映射）
     */
    public AiplatformUnitPriceEntryWireResponse deactivatePriceEntry(String id) {
        String url = baseUrl + "/api/backoffice/price-entries/" + encode(id) + "/deactivate";
        log.debug("AiplatformClient.deactivatePriceEntry: {}", url);
        try {
            ApiResponse<AiplatformUnitPriceEntryWireResponse> resp =
                    openApiClient.post(url, null, PRICE_ENTRY_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 分页查询知识素材清单（透传 aiplatform，三维过滤——治理工作清单）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/materials}（#166 知识库管理）：返回
     * {@code ApiResponse<PageResponse<BackofficeMaterialSummaryResponse>>}。三维度可组合、均可缺省
     * （缺省＝全量）：{@code status} 状态<strong>单选</strong> Integer code（1=启用 2=停用——与订单
     * 多选有意不同）；{@code sunkFrom}/{@code sunkTo} 沉淀时间闭区间（首沉淀时间，ISO-8601
     * Instant UTC 带 Z——{@code appendParam} 默认分支取 {@code Instant.toString()} 确定形）；
     * {@code projectId} 来源项目 id 精确（查无＝空清单 200）。排序服务端定死＝沉淀时间倒序
     * （新沉淀在前，id 倒序稳定）。绑定裁决两段：非整数 status/非 Instant 时间在<strong>北向
     * 绑定层</strong>即 404（框架类型不匹配口径，到不了本方法）；provider 侧绑定失败
     * 400 KNW_007（数字业务码 2007，含数值但未知的状态 code）原样透传。</p>
     *
     * <p>page 1-based 直传零换算（同订单/项目/沙箱/成本/单价表），provider clamp
     * （page≥1、size∈[1,100] 默认 20）行为透传、本客户端不重复夹取。</p>
     *
     * @param filter wire 层过滤参数（由应用层从 {@code AiplatformMaterialQuery} 映射而来）
     * @param page   页码，<strong>1-based</strong>（北向原样直传）
     * @param size   每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 KNW_007 等，不做映射）
     */
    public PageResponse<AiplatformMaterialSummaryWireResponse> listMaterials(
            AiplatformMaterialListWireRequest filter, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/materials?page=").append(page)
                .append("&size=").append(size);
        // status 单选（1=启用 2=停用）：单值直传（项目/沙箱同款），无订单域多选拼逗号
        appendParam(url, "status", filter.status());
        appendParam(url, "sunkFrom", filter.sunkFrom());
        appendParam(url, "sunkTo", filter.sunkTo());
        appendParam(url, "projectId", filter.projectId());
        // #755 平台最终契约：标题包含匹配关键字（null 不出站；issue #165）
        appendParam(url, "keyword", filter.keyword());
        log.debug("AiplatformClient.listMaterials: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformMaterialSummaryWireResponse>> resp =
                    openApiClient.get(url.toString(), MATERIAL_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 查询知识素材详情（透传 aiplatform）——元数据（与清单行同形）＋素材全文：{@code content}
     * ＝块按 seq 以空行拼接（段落级重组，内容无损）。来源项目引用容缺直读登记面。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/materials/{id}}（#166）：返回
     * {@code ApiResponse<BackofficeMaterialDetailResponse>}；素材不存在（含畸形 id——provider
     * 侧 lenient 解析）时 HTTP 404 + 数字业务码 2005（KNW_005）原样透传。</p>
     *
     * @param id 素材标识（TSID 十进制字符串，provider 侧 lenient 解析：非数值同 404 KNW_005）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 KNW_005 等，不做映射）
     */
    public AiplatformMaterialDetailWireResponse getMaterial(String id) {
        String url = baseUrl + "/api/backoffice/materials/" + encode(id);
        log.debug("AiplatformClient.getMaterial: {}", url);
        try {
            ApiResponse<AiplatformMaterialDetailWireResponse> resp =
                    openApiClient.get(url, MATERIAL_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 停用素材（透传 aiplatform）——可逆开关：素材全部块退出生成命中（重沉淀不复活），误伤可经
     * enable 恢复；重复停用幂等（操作者留最近一次）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/materials/{id}/disable}（#166）：<strong>无
     * 请求体</strong>（框架 {@code OpenApiClient.post} 对 null body 发空 body，provider 端只读
     * 路径参数——同沙箱四动作/单价表停用先例），返回 {@code ApiResponse<BackofficeMaterialSummaryResponse>}
     * （provider 重读登记行的最新状态与操作者）。操作者身份经框架 {@code OpenApiClient} 自动带
     * {@code X-User-Id/X-User-Name} 头（RequestContext→provider 落痕素材级）——<strong>缺头
     * 400 KNW_006</strong>（数字业务码 2006，知识治理动作必留痕，与单价表/时段规则 #755 起
     * METER_023 必填同口径——知识治理无种子脚本无头通道）。素材不存在（含畸形 id）404 KNW_005（2005）——均原样透传。</p>
     *
     * @param id 素材标识（TSID 十进制字符串）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 KNW_006、404 KNW_005 等，不做映射）
     */
    public AiplatformMaterialSummaryWireResponse disableMaterial(String id) {
        return postMaterialAction(id, "disable");
    }

    /**
     * 启用素材（透传 aiplatform）——停用的可逆侧：素材全部块恢复参与生成命中；重复启用幂等。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/materials/{id}/enable}（#166）：无请求体，
     * 回执＝summary（同停用口径）。操作者透传头落痕同停用（缺头 400 KNW_006＝2006）；
     * 素材不存在（含畸形 id）404 KNW_005（2005）——均原样透传。</p>
     *
     * @param id 素材标识（TSID 十进制字符串）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 KNW_006、404 KNW_005 等，不做映射）
     */
    public AiplatformMaterialSummaryWireResponse enableMaterial(String id) {
        return postMaterialAction(id, "enable");
    }

    /**
     * 删除素材（透传 aiplatform）——治理移除、不可逆：登记行与全部块同事务移除、不动来源项目
     * （管理删除与项目删除级联正交）；无行可留、不留痕。回执＝<strong>删除前终态</strong>
     * summary（provider 契约如此，逐字镜像——确认移除了什么）。
     *
     * <p>对接 aiplatform {@code DELETE /api/backoffice/materials/{id}}（#166）：HTTP <strong>DELETE</strong>
     * 动词——经框架 {@link OpenApiClient#delete}（cartisan-boot#33：空 body digest + query 入签
     * + RequestContext 透传，与 {@code get()} 同形），返回 {@code ApiResponse<BackofficeMaterialSummaryResponse>}。
     * 素材不存在（含畸形 id、重复删除）404 KNW_005（2005）原样透传。删除不落操作者
     * （无行可留），操作者透传头在发（无操作者参数可落）。</p>
     *
     * @param id 素材标识（TSID 十进制字符串）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 KNW_005 等，不做映射）
     */
    public AiplatformMaterialSummaryWireResponse deleteMaterial(String id) {
        String url = baseUrl + "/api/backoffice/materials/" + encode(id);
        log.debug("AiplatformClient.deleteMaterial: {}", url);
        try {
            ApiResponse<AiplatformMaterialSummaryWireResponse> resp =
                    openApiClient.delete(url, MATERIAL_SUMMARY_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 停用/启用两治理动作共用的出站形状（#166）：{@code POST /api/backoffice/materials/{id}/{action}}
     * ——无请求体（框架 {@code OpenApiClient.post} 对 null body 发空 body，provider 端只读路径参数），
     * 返回 {@code ApiResponse<BackofficeMaterialSummaryResponse>} 信封取 {@code .data()}（provider
     * 重读登记行的最新状态与操作者）；操作者身份由框架经 {@code RequestContext}→
     * {@code X-User-Id/X-User-Name} 自动透传（缺头会被 provider 域面守卫 KNW_006 拦截——
     * 治理动作必留痕）。
     */
    private AiplatformMaterialSummaryWireResponse postMaterialAction(String id, String action) {
        String url = baseUrl + "/api/backoffice/materials/" + encode(id) + "/" + action;
        log.debug("AiplatformClient.materialAction[{}]: {}", action, url);
        try {
            ApiResponse<AiplatformMaterialSummaryWireResponse> resp =
                    openApiClient.post(url, null, MATERIAL_SUMMARY_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 技能清单（透传 aiplatform，技能线 T1 读面）——内置（classpath 合成）与安装技能同权呈现，
     * 空库时仍呈现内置技能；<strong>零查询参数</strong>（有界目录不分页不过滤，排序服务端定死：
     * 内置在前名称序、安装在后按来源包＋名称序）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/skills}（#247 技能库）：返回
     * {@code ApiResponse<List<BackofficeSkillSummaryResponse>>}——data 为裸 List（非分页载体，
     * 对话史 List 直出同形）。行 {@code id} 为 opaque 串两形制（内置 {@code builtin:<技能名>}／
     * 安装 TSID 十进制串），admin 按字符串透传（spec #79：不解析不预校验）。行尾携使用计数
     * 观测面（#261，#93 T2 追平）：{@code loadCount} 装箱 Long（provider 上 wire JSON string，
     * Jackson coercion 绑 Long）＋{@code lastLoadedAt}——库行恒有值（0＝从未加载）、内置恒
     * null 不适用。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public List<AiplatformSkillSummaryWireResponse> listSkills() {
        String url = baseUrl + "/api/backoffice/skills";
        log.debug("AiplatformClient.listSkills: {}", url);
        try {
            ApiResponse<List<AiplatformSkillSummaryWireResponse>> resp =
                    openApiClient.get(url, SKILL_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 查询技能详情（透传 aiplatform）——清单行同形元数据（含使用计数两肢）＋frontmatter 全量
     * （解析态键值）＋正文全文（frontmatter 剥离后）＋scripts/ 资源面（#253：相对路径→内容
     * 全文，空对象＝无 scripts／内置），安装审核承载面（所见即运行时注入面）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/skills/{id}}（#247）：返回
     * {@code ApiResponse<BackofficeSkillDetailResponse>}；技能不存在（含未寻址内置名/TSID、
     * 畸形柄——provider 侧两形制柄单点分解）时 HTTP 404 + 数字业务码 7001（SKL_001）原样透传。
     * {@code id} 取清单行原值原样出站（opaque 串，URL 编码仅传输层——{@code builtin:}
     * 冒号与技能名整体入路径）。{@code resources} 为 {@code Map<String,String>}（#93 T2 追平）。</p>
     *
     * @param id 技能柄（opaque 串两形制：builtin:&lt;技能名&gt;／TSID 十进制串，admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 SKL_001 等，不做映射）
     */
    public AiplatformSkillDetailWireResponse getSkill(String id) {
        String url = baseUrl + "/api/backoffice/skills/" + encode(id);
        log.debug("AiplatformClient.getSkill: {}", url);
        try {
            ApiResponse<AiplatformSkillDetailWireResponse> resp =
                    openApiClient.get(url, SKILL_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 安装技能包（透传 aiplatform，技能线 T2 写口）——git 仓库地址装时快照固化（clone 解析
     * 全部 SKILL.md 入库，版本＝装时 HEAD commit，ADR-0021 快照安装不订阅远端）；
     * {@code excludeDirs} 任一段命中技能仓库相对路径即整支不入库（段名精确匹配）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/skills/install}（#248）：请求体
     * {@code {repoUrl, excludeDirs}} 逐字镜像（excludeDirs 可缺省），返回
     * {@code ApiResponse<List<BackofficeSkillSummaryResponse>>}——data 为裸 List，与清单行
     * 共形（本次装入的条目清单）。操作者身份经框架 {@code OpenApiClient} 自动带
     * {@code X-User-Id/X-User-Name} 头（RequestContext→provider 落痕装者）——<strong>缺头
     * 400 SKL_009</strong>（数字业务码 7009，技能库写操作必留痕）。失败 fail-fast 整体不入库：
     * 地址空 400 SKL_002（7002）、同源重复安装 409 SKL_003（7003）、克隆失败/超时 502
     * SKL_004（7004）、未解析到技能 400 SKL_005（7005）、SKILL.md 不合格 400 SKL_006
     * （7006）、包内重名 400 SKL_007（7007）——均原样透传。</p>
     *
     * @param command 安装命令体（由应用层从北向命令映射而来，字段合法性归 provider 安装用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（SKL_002–SKL_009 等，不做映射）
     */
    public List<AiplatformSkillSummaryWireResponse> installSkills(AiplatformSkillInstallWireRequest command) {
        String url = baseUrl + "/api/backoffice/skills/install";
        log.debug("AiplatformClient.installSkills: {}", url);
        try {
            // 回执与清单裸 List 共形（SKILL_LIST_TYPEREF 复用——同 TypeReference 同形）
            ApiResponse<List<AiplatformSkillSummaryWireResponse>> resp =
                    openApiClient.post(url, command, SKILL_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 停用技能（透传 aiplatform，技能线 T2 写口）——可逆开关：退出装配候选（装配合成只收
     * 启用行）、不丢库行，误伤可经 enable 恢复；重复停用幂等（操作者留最近一次）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/skills/{id}/disable}（#248）：<strong>无
     * 请求体</strong>（框架 {@code OpenApiClient.post} 对 null body 发空 body，provider 端只读
     * 路径参数——同素材停用先例），返回 {@code ApiResponse<BackofficeSkillSummaryResponse>}
     * （翻转后清单行）。操作者透传头自动落痕（最近管理动作操作者），缺头 400 SKL_009（7009）。
     * 寻址 TSID 柄；内置技能非库行无状态迁移——builtin: 柄/畸形柄/未寻址 TSID 同语义 404
     * SKL_001（7001）——均原样透传。</p>
     *
     * @param id 技能柄（opaque 串原样出站；状态迁移仅对安装库行有意义，裁决归 provider）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 SKL_001、400 SKL_009 等，不做映射）
     */
    public AiplatformSkillSummaryWireResponse disableSkill(String id) {
        return postSkillAction(id, "disable");
    }

    /**
     * 启用技能（透传 aiplatform，技能线 T2 写口）——停用的可逆侧：恢复参与装配合成；
     * 重复启用幂等。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/skills/{id}/enable}（#248）：无请求体，
     * 回执＝翻转后清单行。操作者透传头落痕口径同 disable（缺头 400 SKL_009＝7009）；
     * 寻址与 404 语义同 disable（TSID 柄；内置柄 404 SKL_001＝7001）——均原样透传。</p>
     *
     * @param id 技能柄（opaque 串原样出站；裁决归 provider）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 SKL_001、400 SKL_009 等，不做映射）
     */
    public AiplatformSkillSummaryWireResponse enableSkill(String id) {
        return postSkillAction(id, "enable");
    }

    /**
     * 卸载技能（透传 aiplatform，技能线 T2 写口）——库行删除即彻底出库（不可逆），清单/详情/
     * 装配均不可见。卸载守卫：有指派在身（任一职能槽位）的技能拒绝卸载（409 SKL_008，先解绑
     * 再卸）。回执＝<strong>删除前终态</strong>清单行（provider 契约如此，逐字镜像——确认移除了
     * 什么）。无行可留不留痕（admin 侧自有操作日志）。
     *
     * <p>对接 aiplatform {@code DELETE /api/backoffice/skills/{id}}（#248）：HTTP <strong>DELETE</strong>
     * 动词——经框架 {@link OpenApiClient#delete}（cartisan-boot#33：空 body digest + query 入签
     * + RequestContext 透传，与 {@code get()} 同形——DELETE 动词不可被 get/post 替代，契约测试
     * 钉死），返回 {@code ApiResponse<BackofficeSkillSummaryResponse>}。寻址 TSID 柄；内置技能
     * 不可卸——builtin: 柄/畸形柄/未寻址 TSID 同语义 404 SKL_001（7001）、重复卸载 404
     * ——均原样透传。</p>
     *
     * @param id 技能柄（opaque 串原样出站；可卸性裁决归 provider）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 SKL_001、409 SKL_008 等，不做映射）
     */
    public AiplatformSkillSummaryWireResponse uninstallSkill(String id) {
        String url = baseUrl + "/api/backoffice/skills/" + encode(id);
        log.debug("AiplatformClient.uninstallSkill: {}", url);
        try {
            ApiResponse<AiplatformSkillSummaryWireResponse> resp =
                    openApiClient.delete(url, SKILL_SUMMARY_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 停用/启用两治理动作共用的出站形状（技能线 T2，#248）：
     * {@code POST /api/backoffice/skills/{id}/{action}}——无请求体（框架
     * {@code OpenApiClient.post} 对 null body 发空 body，provider 端只读路径参数），返回
     * {@code ApiResponse<BackofficeSkillSummaryResponse>} 信封取 {@code .data()}（翻转后
     * 清单行）；操作者身份由框架经 {@code RequestContext}→{@code X-User-Id/X-User-Name}
     * 自动透传（缺头会被 provider 域面守卫 SKL_009 拦截——技能库写操作必留痕）。
     */
    private AiplatformSkillSummaryWireResponse postSkillAction(String id, String action) {
        String url = baseUrl + "/api/backoffice/skills/" + encode(id) + "/" + action;
        log.debug("AiplatformClient.skillAction[{}]: {}", action, url);
        try {
            ApiResponse<AiplatformSkillSummaryWireResponse> resp =
                    openApiClient.post(url, null, SKILL_SUMMARY_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 查询槽位指派读面（透传 aiplatform，技能线 T3 读口）——该职能槽位当前指派的技能清单
     * （与清单行共形、<strong>含停用行</strong>——启停是可逆开关指派关系随行保留，运营可见
     * 「指派了但已停用」实态；停用行不参与装配合成）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/skills/assignments/{slot}}（#249）：返回
     * {@code ApiResponse<BackofficeSlotAssignmentResponse>}（{@code {slot, skills[]}}）。{@code slot}
     * 为字符串路径参数（#140：取值集收为 main/executor 两把稳定键——#638 技能清场后 subagent 槽
     * 已拆；admin 透传不预校验）原样出站，未知槽位由 provider 判 404 SKL_010（数字业务码 7010）
     * 原样透传。</p>
     *
     * @param slot 职能槽位键（main/executor，admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 SKL_010 等，不做映射）
     */
    public AiplatformSlotAssignmentWireResponse getSlotAssignments(String slot) {
        String url = baseUrl + "/api/backoffice/skills/assignments/" + encode(slot);
        log.debug("AiplatformClient.getSlotAssignments: {}", url);
        try {
            ApiResponse<AiplatformSlotAssignmentWireResponse> resp =
                    openApiClient.get(url, SLOT_ASSIGNMENT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 槽位指派整包替换（透传 aiplatform，技能线 T3 写口）——PUT 全量语义：{@code skillIds}
     * 即该槽位终态（未列入即解绑、空清单＝清空），支持整包批量勾选（admin 侧按来源包勾满后
     * 送全量）。指派目标只收安装库行 TSID 柄：内置 {@code builtin:} 柄不可指派（400 SKL_011
     * ＝7011——内置随平台发版，装配按配置挂载）；未寻址/畸形 TSID 404 SKL_001（7001，先卸载
     * 后指派的不变窗口同语义）。操作者透传头落痕（整包替换留最近动作者，缺头 400 SKL_009
     * ＝7009）。回执＝替换后读面（与 GET 同形）。
     *
     * <p>对接 aiplatform {@code PUT /api/backoffice/skills/assignments/{slot}}（#249）：请求体
     * {@code {skillIds}} 逐字镜像，HTTP <strong>PUT</strong> 动词——经框架
     * {@link OpenApiClient#put}（与 {@code post} 同走 sendWithBody 序列化＋签名路径），返回
     * {@code ApiResponse<BackofficeSlotAssignmentResponse>}。{@code slot} 寻址同 GET（两把
     * main/executor，未知 404 SKL_010＝7010）。生效语义＝动态查库：变更后智能体下一轮自然生效、
     * 进行中 run 不定格。</p>
     *
     * @param slot    职能槽位键（main/executor，admin 不预检）
     * @param command 指派命令体（由应用层从北向命令映射而来，柄合法性归 provider 指派用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（SKL_001/009/010/011 等，不做映射）
     */
    public AiplatformSlotAssignmentWireResponse assignSlot(String slot, AiplatformSkillAssignWireRequest command) {
        String url = baseUrl + "/api/backoffice/skills/assignments/" + encode(slot);
        log.debug("AiplatformClient.assignSlot: {}", url);
        try {
            ApiResponse<AiplatformSlotAssignmentWireResponse> resp =
                    openApiClient.put(url, command, SLOT_ASSIGNMENT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 显式更新技能包（透传 aiplatform，技能线 T4 写口）——按来源包整体重拉快照入库
     * （ADR-0021：更新永远显式点，平台永不自动跟新远端——清单「有新版」标记只提示、不动作）；
     * 排除名单＝装时持久化口径（更新不还魂装时排除的目录）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/skills/update}（#250）：请求体
     * {@code {sourcePackage}} 逐字镜像（取清单行原值回传，服务端再规范化，同源身份单源），
     * 返回 {@code ApiResponse<BackofficeSkillUpdateResponse>}——from/to 版本＋被移除技能名＋
     * 更新后该包终态行集（skills 与清单行共形；同名行原地翻新保留 id/状态/指派——TSID 柄
     * 稳定）。远端未前进＝幂等回执（from==to、removedSkillNames 空、不落痕不写行）。操作者
     * 透传头自动落痕（显式动作必留痕，缺头 400 SKL_009＝7009）。失败族：来源包空 400
     * SKL_014（7014）、未安装 404 SKL_012（7012）、克隆失败/超时 502 SKL_004（7004）、远端
     * 未解析到技能 400 SKL_005（7005）、包内重名 400 SKL_007（7007）、移除项有指派在身整体
     * 拒绝 409 SKL_013（7013，先解绑再更新）——均原样透传。</p>
     *
     * @param command 更新命令体（由应用层从北向命令映射而来，字段合法性归 provider 更新用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（SKL_004/005/007/009/012/013/014 等，不做映射）
     */
    public AiplatformSkillUpdateWireResponse updateSkills(AiplatformSkillUpdateWireRequest command) {
        String url = baseUrl + "/api/backoffice/skills/update";
        log.debug("AiplatformClient.updateSkills: {}", url);
        try {
            ApiResponse<AiplatformSkillUpdateWireResponse> resp =
                    openApiClient.post(url, command, SKILL_UPDATE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 更新留痕读面（透传 aiplatform，技能线 T4 读口）——该来源包全部显式更新留痕
     * （from→to 版本＋操作者＋时刻），按时间倒序（最近先）。append-only：卸载不删留痕
     * （历史事实不随库行消失），装时版本经链条首个 from 可回溯。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/skills/update-traces}（#250）：查询参数
     * {@code sourcePackage} 保持 provider 形态——<strong>可选绑定</strong>（spec #79：
     * admin 不在绑定层前置拦截），空/缺由 provider 手工校验出 400 SKL_014（7014）原样透传；
     * 返回 {@code ApiResponse<List<BackofficeSkillUpdateTraceResponse>>}——data 为裸 List
     * （append-only 时间倒序，有界——与技能清单 List 直出同形，不造分页）。</p>
     *
     * @param sourcePackage 来源包标识（清单行原值回传；可缺省——空/缺由 provider 判 SKL_014，admin 不拦）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 SKL_014 等，不做映射）
     */
    public List<AiplatformSkillUpdateTraceWireResponse> listSkillUpdateTraces(String sourcePackage) {
        StringBuilder url = new StringBuilder(baseUrl).append("/api/backoffice/skills/update-traces");
        appendParam(url, "sourcePackage", sourcePackage);
        log.debug("AiplatformClient.listSkillUpdateTraces: {}", url);
        try {
            ApiResponse<List<AiplatformSkillUpdateTraceWireResponse>> resp =
                    openApiClient.get(url.toString(), SKILL_UPDATE_TRACE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 分页查询沉淀草稿标注队列（透传 aiplatform，「数据标注」域读口，issue #124）——
     * 事后提炼产出的候选沉淀草稿人审队列分诊面。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/sediment-drafts}（#464）：返回
     * {@code ApiResponse<PageResponse<BackofficeSedimentDraftSummaryResponse>>}。三过滤
     * 维度可组合、均可缺省（缺省＝全量<strong>含终态行</strong>——终态留档可查；待办视角
     * 须显式 status=1）：{@code projectId} 来源项目 id 精确（<strong>宽松</strong>——畸形值
     * provider {@code Tsid.parseOrNull} 归 null 即缺省不过滤，与 kind 非法即 400 有意不同）；
     * {@code kind} 类别单选（CASE/MODULE/RULE 大小写不敏感——非法 400 KNW_011＝数字业务码
     * 2011 带合法取值表）；{@code status} 状态单选 Integer code（1=在途 2=已激活 3=已拒绝
     * ——未知 code 骑 provider 框架 400 带合法取值表，非 KNW 码）。排序服务端定死＝创建
     * 时间倒序（id 倒序稳定）。</p>
     *
     * <p>page 1-based 直传零换算（同订单/项目/素材），provider clamp（page≥1、size∈[1,100]
     * 默认 20——{@code Pagination} 框架契约）行为透传、本客户端不重复夹取。</p>
     *
     * @param filter wire 层过滤参数（由应用层从 {@code AiplatformSedimentDraftQuery} 映射而来）
     * @param page   页码，<strong>1-based</strong>（北向原样直传）
     * @param size   每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 KNW_011 等，不做映射）
     */
    public PageResponse<AiplatformSedimentDraftSummaryWireResponse> listSedimentDrafts(
            AiplatformSedimentDraftListWireRequest filter, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/sediment-drafts?page=").append(page)
                .append("&size=").append(size);
        appendParam(url, "projectId", filter.projectId());
        appendParam(url, "kind", filter.kind());
        appendParam(url, "status", filter.status());
        // #755 平台最终契约：标题包含匹配关键字（null 不出站；issue #165）
        appendParam(url, "keyword", filter.keyword());
        log.debug("AiplatformClient.listSedimentDrafts: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformSedimentDraftSummaryWireResponse>> resp =
                    openApiClient.get(url.toString(), SEDIMENT_DRAFT_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 查询沉淀草稿标注详情（透传 aiplatform，「数据标注」域读口，issue #124）——队列行
     * 同形字段（含来源回溯四件）＋正文全文（激活原样升格不改稿——审核面所见即入库内容）＋
     * 载荷（untyped 一期恒空面）＋扫描 findings 逐条留档（untyped map 透传）＋终态留痕四字段
     * （在途恒 null）。<strong>任意状态可查</strong>（终态留档）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/sediment-drafts/{id}}（#464）：返回
     * {@code ApiResponse<BackofficeSedimentDraftDetailResponse>}；草稿不存在（含未寻址/
     * 畸形 TSID——provider {@code Tsid.resolve} lenient 解析）时 HTTP 404 + 数字业务码
     * 2008（KNW_008）原样透传。</p>
     *
     * @param id 草稿柄（TSID 十进制字符串原样出站；畸形值由 provider 判 404 KNW_008）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 KNW_008 等，不做映射）
     */
    public AiplatformSedimentDraftDetailWireResponse getSedimentDraft(String id) {
        String url = baseUrl + "/api/backoffice/sediment-drafts/" + encode(id);
        log.debug("AiplatformClient.getSedimentDraft: {}", url);
        try {
            ApiResponse<AiplatformSedimentDraftDetailWireResponse> resp =
                    openApiClient.get(url, SEDIMENT_DRAFT_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 激活沉淀草稿（透传 aiplatform，「数据标注」三键之一，issue #124）——人审采纳：
     * 在途翻已激活＋操作者留痕（CAS——并发审结零行命中 409 KNW_009）。激活即出标注队列，
     * 升格 knw_materials 归激活链（激活只翻审结终态——「已激活」≠「已入库」，素材检索在
     * 升格落地前不命中已激活沉淀）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/sediment-drafts/{id}/activate}（#464）：
     * <strong>无请求体</strong>（框架 {@code OpenApiClient.post} 对 null body 发空 body，
     * provider 端只读路径参数——同素材停用⇄启用先例），返回
     * {@code ApiResponse<BackofficeSedimentDraftDetailResponse>}——回执＝<strong>终态
     * 详情</strong>（留痕形状直读，与 GET 详情同形——SEDIMENT_DRAFT_DETAIL_TYPEREF 复用）。
     * 操作者身份经框架 {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name} 头
     * （RequestContext→provider 落痕）——<strong>缺头 400 KNW_006</strong>（数字业务码
     * 2006，标注动作必留痕，无落空通道）。草稿须在途（已审结 409 KNW_009＝2009）；
     * 不存在 404 KNW_008（2008）——均原样透传。</p>
     *
     * @param id 草稿柄（TSID 十进制字符串；在途判定归 provider CAS 条件更新）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（KNW_006/008/009，不做映射）
     */
    public AiplatformSedimentDraftDetailWireResponse activateSedimentDraft(String id) {
        return postSedimentDraftAction(id, "activate", null);
    }

    /**
     * 拒绝沉淀草稿（透传 aiplatform，「数据标注」三键之一，issue #124）——人审不采纳：
     * 理由必填（空白 400 KNW_010＝数字业务码 2010——终态留档拒绝须有据，库级 CHECK
     * 双锁）＋在途翻已拒绝＋操作者留痕（CAS 同激活）。拒绝即终态：不再列标注队列、
     * 详情仍可查（留档）；不改稿不复活——重提只能靠未来会话产生新草稿。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/sediment-drafts/{id}/reject}（#464）：
     * 请求体 {@code {reason}} 逐字镜像（单字段——BFF 不前置拦截，空白由 provider 手工
     * 校验出 400 KNW_010 原样透传；缺 body 同语义），返回终态详情（同 GET 详情形）。
     * 操作者透传头口径同激活（缺头 400 KNW_006＝2006）；已审结 409 KNW_009（2009）、
     * 不存在 404 KNW_008（2008）——均原样透传。</p>
     *
     * @param id      草稿柄（TSID 十进制字符串原样出站）
     * @param command 拒绝命令体（由应用层从北向命令映射而来，理由合法性归 provider 用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（KNW_006/008/009/010，不做映射）
     */
    public AiplatformSedimentDraftDetailWireResponse rejectSedimentDraft(
            String id, AiplatformSedimentDraftRejectWireRequest command) {
        return postSedimentDraftAction(id, "reject", command);
    }

    /**
     * 改标签沉淀草稿（透传 aiplatform，「数据标注」三键之一，issue #124）——在途内调整
     * 类别（纯队列分诊修正：不翻终态、不动正文）。{@code kind} 一期合法取值 CASE/MODULE/
     * RULE（大小写不敏感归一大写稳定键；非法 400 KNW_011＝2011 带合法取值表；同类别
     * 幂等 no-op）；<strong>不占名额</strong>——aiplatform #642 起只调整类别，不检查也
     * 不占在途位。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/sediment-drafts/{id}/relabel}（#464）：
     * 请求体 {@code {kind}} 逐字镜像（单字段——BFF 不前置拦截，非法由 provider 用例裁决；
     * 缺 body 同语义），返回详情（新类别直读，同 GET 详情形）。操作者透传头口径同激活
     * （缺头 400 KNW_006＝2006）；已审结 409 KNW_009（2009）、不存在 404 KNW_008（2008）
     * ——均原样透传。</p>
     *
     * @param id      草稿柄（TSID 十进制字符串原样出站）
     * @param command 改标签命令体（由应用层从北向命令映射而来，类别合法性归 provider 用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（KNW_006/008/009/011，不做映射）
     */
    public AiplatformSedimentDraftDetailWireResponse relabelSedimentDraft(
            String id, AiplatformSedimentDraftRelabelWireRequest command) {
        return postSedimentDraftAction(id, "relabel", command);
    }

    /**
     * 「数据标注」三键共用的出站形状（#464）：{@code POST /api/backoffice/sediment-drafts/
     * {id}/{action}}——激活无请求体（{@code OpenApiClient.post} 对 null body 发空 body，
     * provider 端只读路径参数），拒绝/改标签单字段命令体可选绑定不前置拦截；返回
     * {@code ApiResponse<BackofficeSedimentDraftDetailResponse>} 信封取 {@code .data()}
     * （三键回执共形＝详情：激活/拒绝回<strong>终态</strong>详情、改标签回现值详情）；
     * 操作者身份由框架经 {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传
     * （缺头会被 provider 域面守卫 KNW_006 拦截——标注动作必留痕，无落空通道）。
     */
    private AiplatformSedimentDraftDetailWireResponse postSedimentDraftAction(
            String id, String action, Object command) {
        String url = baseUrl + "/api/backoffice/sediment-drafts/" + encode(id) + "/" + action;
        log.debug("AiplatformClient.postSedimentDraftAction: {}", url);
        try {
            ApiResponse<AiplatformSedimentDraftDetailWireResponse> resp =
                    openApiClient.post(url, command, SEDIMENT_DRAFT_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 资源大盘（透传 aiplatform，「资源面」读口，issue #128——镜像 aiplatform #489
     * #473/ADR-0045 资源回收通道的观测面）——主机磁盘（平台进程所在文件系统，hostPath
     * ＝df 对账锚）＋docker 四类用量（镜像/容器/本地卷/build cache 计数与体量——体量
     * 十进制单位换算与 docker 显示同基）＋无主资源计数（ADR-0045 准绳——docker 侧
     * ws-&lt;id&gt;/vol-ws-&lt;id&gt; 对注册表全量求差；docker system df「可回收」口径
     * 永不进本面）＋在册失联计数（#488 只标记待裁决，出口＝一键回收——在册≠无主）＋
     * 最近一次手动清扫（收编结果面）。<strong>纯读库零 docker 调用、秒级返回</strong>
     * （#487 治超时口径延伸）；未采样各面如实 null（null＝缺测≠0＝真零，两态必须可分）、
     * sampledAt 新鲜度标注。无查询参数、无路径参数。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/resources/overview}（#489）：返回
     * {@code ApiResponse<BackofficeResourceOverviewResponse>}；机机签名五头 HMAC 类级
     * 强制（无签名 401 由 provider 裁决）。错误信封原样透传（不做映射）。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public AiplatformResourceOverviewWireResponse getResourceOverview() {
        String url = baseUrl + "/api/backoffice/resources/overview";
        log.debug("AiplatformClient.getResourceOverview: {}", url);
        try {
            ApiResponse<AiplatformResourceOverviewWireResponse> resp =
                    openApiClient.get(url, RESOURCE_OVERVIEW_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 手动清扫（透传 aiplatform，「资源面」写口，issue #128——镜像 aiplatform #489
     * #473 故事 8：按需对账不等扫描轮）——触发一次无主收编，<strong>复用扫描轮自动收编
     * 同一实现同一准绳</strong>（保留集＝注册表全量编号——在册一律不动〔休眠保卷是用户
     * 数据 ADR-0016〕、宽限线＝触发时刻减 10 分钟〔新建「资源已建、记录未落」窗口保护〕、
     * 点名删非 prune——docker system df「可回收」不作判定、volume prune 永不进任何
     * 通道）。回执＝逐项处置报告：收编了什么（SWEPT）、跳过什么为什么（SKIPPED：
     * REGISTERED＝在册/GRACE_WINDOW＝宽限窗内/TIMESTAMP_UNREADABLE＝时刻解析不出）、
     * 删除未成什么（FAILED——下轮扫描再收）；库不可达（registryReachable=false）一刀
     * 未动如实呈报（准绳无从构成绝不按「全部无主」动手，不重试）。手动清扫不受休眠总
     * 开关静默（管理员显式动作，ADR-0045 动刀类走 admin 手动＋留痕）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/resources/sweep}（#489）：<strong>无
     * 请求体</strong>（框架 {@code OpenApiClient.post} 对 null body 发空 body，provider 端
     * 只读透传头——同沙箱四动作/重试归档先例），返回
     * {@code ApiResponse<BackofficeResourceSweepResponse>}。操作者身份经框架自动带
     * {@code X-User-Id/X-User-Name} 头（RequestContext→provider 落 append-only 留痕行
     * ＋报告 JSON 全量落档；平台 #755 起两头必填，缺任一 400 <strong>WSP_020</strong>＝1020 原样透传）。
     * docker CLI 自身失败 500 WSP_002（数字业务码 1002——未执行完的清扫不留痕不定格）
     * 原样透传。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 WSP_020、500 WSP_002 等，不做映射）
     */
    public AiplatformResourceSweepWireResponse sweepResources() {
        String url = baseUrl + "/api/backoffice/resources/sweep";
        log.debug("AiplatformClient.sweepResources: {}", url);
        try {
            ApiResponse<AiplatformResourceSweepWireResponse> resp =
                    openApiClient.post(url, null, RESOURCE_SWEEP_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 时段规则行清单（透传 aiplatform，「时段规则」域读口，issue #130——镜像 aiplatform
     * #497／ADR-0044 峰谷 1/4：现行与历史行全量＝规则史全貌）。行形：通道 × 时段带
     * （band Integer code 1=峰 2=谷＋bandName）× 星期口径（dayMask bitmask Mon=1…Sun=64
     * ＋dayMaskName 连续段压缩）× UTC 窗口（startMinute/endMinute，end 不含）× 生效区间
     * （effectiveTo null＝当前行）＋操作者两列（该行最近管理动作留痕；存量行/种子脚本种入行
     * 落 null）。排序服务端定死＝生效起点倒序（新版本在前，同起点 id 倒序稳定）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/time-band-rules}（#497）：返回
     * {@code ApiResponse<PageResponse<TimeBandRuleResponse>>}；provider 为匹配键＝精确等值
     * 过滤、可缺省（缺省＝全量行）；机机签名五头 HMAC 类级强制（无签名 401 由 provider 裁决）。
     * 错误信封原样透传（不做映射）。</p>
     *
     * <p>page 1-based 直传零换算（同订单/单价表），provider clamp（page≥1、size∈[1,100]
     * 默认 20）行为透传、本客户端不重复夹取。</p>
     *
     * @param filter wire 层过滤参数（由应用层从 {@code AiplatformTimeBandRuleQuery} 映射而来）
     * @param page   页码，<strong>1-based</strong>（北向原样直传）
     * @param size   每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（非法分页值 400 等，不做映射）
     */
    public PageResponse<AiplatformTimeBandRuleWireResponse> listTimeBandRules(
            AiplatformTimeBandRuleListWireRequest filter, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/time-band-rules?page=").append(page)
                .append("&size=").append(size);
        appendParam(url, "provider", filter.provider());
        log.debug("AiplatformClient.listTimeBandRules: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformTimeBandRuleWireResponse>> resp =
                    openApiClient.get(url.toString(), TIME_BAND_RULE_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 开行（透传 aiplatform，「时段规则」域写口，issue #130）——空通道首开：一单 N 时段窗口行
     * 原子落（每项＝规则表一行〔通道 × 生效区间 × 星期口径 × UTC 窗口〕，同单各窗口共享生效起点）
     * ＝一个规则版本。effectiveFrom 可回溯（种子敞口覆盖存量事件）、可指定未来时点（预发布），
     * 缺省即时（provider 裁决 null→now()，BFF 不代填时点）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/time-band-rules}（#497）：请求体
     * {@code {provider, windows:[{band, dayMask, startMinute, endMinute}], effectiveFrom}}
     * 逐字镜像（band Integer code 1=峰 2=谷——provider 侧 BaseEnum 从 code 反序列化；dayMask
     * 星期口径 bitmask Mon=1…Sun=64 合法域 1..127；startMinute/endMinute UTC 分钟 end 不含、
     * 须 start&lt;end——跨午夜窗口 v1 不支持、拆两行），返回 {@code ApiResponse<List<TimeBandRuleResponse>>}
     * ＝新版本全部行。操作者身份经框架 {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name}
     * 头（RequestContext→provider 落痕新行；平台 #755 起两头必填，缺任一 400
     * <strong>METER_023</strong>＝3023 原样透传——种子脚本带固定系统操作者头 X-User-Id=0／
     * X-User-Name=seed-script）。</p>
     *
     * <p>窗口项字段不完整/星期口径越界/跨午夜窗口 400 METER_013（3013）；同通道区间重叠
     * （跨区间或同起点）409 METER_008（3008）——均原样透传。</p>
     *
     * @param command 开行命令体（由应用层从北向命令映射而来，字段合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（METER_008/013/023 等，不做映射）
     */
    public List<AiplatformTimeBandRuleWireResponse> openTimeBandRule(
            AiplatformTimeBandRuleOpenWireRequest command) {
        String url = baseUrl + "/api/backoffice/time-band-rules";
        log.debug("AiplatformClient.openTimeBandRule: {}", url);
        try {
            ApiResponse<List<AiplatformTimeBandRuleWireResponse>> resp =
                    openApiClient.post(url, command, TIME_BAND_RULE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 原子改窗（透传 aiplatform，「时段规则」域写口，issue #130）——单调用关当前版本全部行＋
     * 开新版本（同事务，中途任一守卫失败两段都不动）：寻址行须当前版本成员（版本任一行皆可达——
     * 关行在版本级非单行），被关版本全部行落 effectiveTo＝新版本起点（保留其原开行操作者，不被
     * 改写）；新版本窗口清单整版本替换语义（清单即终态）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/time-band-rules/{id}/rewindow}（#497）：
     * 请求体 {@code {windows:[…], effectiveFrom}} 逐字镜像（effectiveFrom 可空＝缺省即时、含
     * 未来时点＝预发布——预发布与重叠校验语义由 provider 承担，BFF 不代填时点不预判），返回
     * {@code ApiResponse<TimeBandRuleRewindowResponse>}——{@code {closed, opened}} 双段回执
     * （被关行保留原操作者留痕，新行带本次操作者）。操作者身份经框架自动带
     * {@code X-User-Id/X-User-Name} 头（RequestContext→provider 落痕新行；平台 #755 起两头必填，
     * 缺任一 400 <strong>METER_023</strong>＝3023 原样透传）。</p>
     *
     * <p>行不存在（含畸形 id——provider 侧 lenient 解析）404 METER_015（3015）；窗口项字段
     * 不完整/星期口径越界/跨午夜窗口 400 METER_013（3013）；起点早于被关版本起点 400
     * METER_014（3014）；目标非当前行 409 METER_016（3016）；区间重叠（跨区间或同起点）409
     * METER_008（3008）——均原样透传。</p>
     *
     * @param id      规则行标识（TSID 十进制字符串）
     * @param command 改窗命令体（由应用层从北向命令映射而来，字段合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（METER_008/013/014/015/016/023 等，不做映射）
     */
    public AiplatformTimeBandRuleRewindowWireResponse rewindowTimeBandRule(
            String id, AiplatformTimeBandRuleRewindowWireRequest command) {
        String url = baseUrl + "/api/backoffice/time-band-rules/" + encode(id) + "/rewindow";
        log.debug("AiplatformClient.rewindowTimeBandRule: {}", url);
        try {
            ApiResponse<AiplatformTimeBandRuleRewindowWireResponse> resp =
                    openApiClient.post(url, command, TIME_BAND_RULE_REWINDOW_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 停用（透传 aiplatform，「时段规则」域写口，issue #130）——即时生效：关当前版本全部行
     * （effectiveTo＝现在）不开新版本——此后该通道 ts 无窗口命中＝不归带（引擎归段票接线后
     * 生效）。对未生效的预发布版本停用＝钳到自身起点成空区间（从未生效）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/time-band-rules/{id}/deactivate}（#497）：
     * <strong>无请求体</strong>（框架 {@code OpenApiClient.post} 对 null body 发空 body，
     * provider 端只读路径参数——同沙箱四动作/手动清扫先例），返回
     * {@code ApiResponse<List<TimeBandRuleResponse>>}＝被关版本全部行。操作者透传头自动落痕
     * 被关版本各行（停用不接新行，被关行是唯一落点；平台 #755 起两头必填，缺任一 400
     * <strong>METER_023</strong>＝3023 原样透传）。行不存在（含畸形 id）
     * 404 METER_015（3015）；目标非当前行 409 METER_016（3016）——均原样透传。</p>
     *
     * @param id 规则行标识（TSID 十进制字符串）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 METER_015、409 METER_016、400 METER_023 等，不做映射）
     */
    public List<AiplatformTimeBandRuleWireResponse> deactivateTimeBandRule(String id) {
        String url = baseUrl + "/api/backoffice/time-band-rules/" + encode(id) + "/deactivate";
        log.debug("AiplatformClient.deactivateTimeBandRule: {}", url);
        try {
            ApiResponse<List<AiplatformTimeBandRuleWireResponse>> resp =
                    openApiClient.post(url, null, TIME_BAND_RULE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 智能体配置读面（透传 aiplatform，技能线 T5 读口）——该智能体生效配置：systemPrompt／
     * 模型配置生效值（库覆盖值或枚举默认——装配实取值；modelConfigKey 语义＝模型配置语义键
     * ADR-0031）＋覆盖标记＋枚举默认预览＋增强工具开关存储态＋内容安全审核开关＋生成上限
     * 三件生效值／三覆盖标记／三默认预览（#714／#669，issue #155）＋最近写者。无覆盖行＝
     * 全回落（覆盖标记 false、写者 null）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/agent-configs/{agentKey}}（#251）：返回
     * {@code ApiResponse<BackofficeAgentConfigResponse>}。{@code agentKey} 为字符串路径参数
     * （main/executor 两把稳定键）原样出站——admin 透传不预校验，未知键由 provider 判 404
     * PRJ_033（数字业务码 4033——边缘调用点走 /edge/{edgeKey}）原样透传。</p>
     *
     * @param agentKey 智能体稳定键（main/executor，admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_033 等，不做映射）
     */
    public AiplatformAgentConfigWireResponse getAgentConfig(String agentKey) {
        String url = baseUrl + "/api/backoffice/agent-configs/" + encode(agentKey);
        log.debug("AiplatformClient.getAgentConfig: {}", url);
        try {
            ApiResponse<AiplatformAgentConfigWireResponse> resp = openApiClient.get(url, AGENT_CONFIG_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 智能体配置全量写（透传 aiplatform，技能线 T5 写口）——PUT 全量语义：请求体即该智能体
     * 覆盖态终态（systemPrompt/modelConfigKey 全文替换，null/缺省/纯空白＝清空覆盖回落枚举
     * 默认；工具开关与内容安全审核开关缺省 true＝开；生成上限三件可空整数：null／缺省＝清空
     * 覆盖回落代码缺省、非正＝显式不限、小数由平台拒 400 PRJ_093＝4093 原样透传）。装配生效
     * ＝动态查库（变更后下一轮命令构建自然取新值——智能体工厂缓存键含 sysPrompt、模型串与
     * 工具面规格，新值即新实例，进行中 run 不定格）。<strong>PUT 全量写高风险</strong>：缺省值
     * 会改写状态，调用方需先读后写、全量携带当前值；BFF 原样携带、不服务端回填。
     *
     * <p>对接 aiplatform {@code PUT /api/backoffice/agent-configs/{agentKey}}（#251；#714／
     * #669 字段扩至 8 件，issue #155）：请求体 {@code {systemPrompt, modelConfigKey,
     * webSearchEnabled, fetchUrlEnabled, safetyCheckEnabled, roundsLimit,
     * durationLimitMinutes, promptTokensLimit}} 逐字镜像（开关三件 Boolean 装箱——null 出站
     * 在场＝provider 缺省 true；上限三件 BigDecimal 与 provider 命令同型——null 出站，小数
     * 原样出站由平台整性校验拒 PRJ_093），HTTP <strong>PUT</strong>
     * 动词——经框架 {@link OpenApiClient#put}（与 {@code post} 同走 sendWithBody 序列化＋
     * 签名路径，槽位指派先例），返回 {@code ApiResponse<BackofficeAgentConfigResponse>}
     * （回执与 GET 同形）。变更留痕 append-only（值面有动必落痕——前后全量值快照＋操作者，
     * traces 可查）；同值重写＝幂等回执不落痕；回滚＝留痕旧值快照写回（一次新变更、留新痕）。
     * 配置键即时校验（aiplatform #367）：modelConfigKey 非空时必须在模型配置面有行且启用——
     * <strong>缺行 400 PRJ_074</strong>＝4074、<strong>停用 400 PRJ_075</strong>＝4075（错值写
     * 不进去，不再靠留痕回滚兜底；null＝清空回落缺省不校验）。操作者身份经框架
     * {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name} 头（RequestContext→provider
     * 落痕——配置变更必留痕，<strong>缺头 400 PRJ_034</strong>＝数字业务码 4034）；寻址同
     * GET（未知键 404 PRJ_033＝4033）——均原样透传。</p>
     *
     * @param agentKey 智能体稳定键（main/executor，admin 不预检）
     * @param command  配置命令体（由应用层从北向命令映射而来，配置键校验归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_033、400 PRJ_034/074/075/093 等，不做映射）
     */
    public AiplatformAgentConfigWireResponse updateAgentConfig(
            String agentKey, AiplatformAgentConfigUpdateWireRequest command) {
        String url = baseUrl + "/api/backoffice/agent-configs/" + encode(agentKey);
        log.debug("AiplatformClient.updateAgentConfig: {}", url);
        try {
            ApiResponse<AiplatformAgentConfigWireResponse> resp =
                    openApiClient.put(url, command, AGENT_CONFIG_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 配置变更留痕读面（透传 aiplatform，技能线 T5 读口）——该智能体全部配置变更留痕
     * （变更前后全量值快照 old&#42;/new&#42; 对——prompt/配置/生成上限三件可空（#714／#669
     * 起新增安全审核开关与上限新旧件），旧值快照即回滚写回依据），
     * 按时间倒序（最近先）。append-only：留痕不随任何动作删除（历史事实不随配置行消失）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/agent-configs/{agentKey}/traces}（#251）：
     * 返回 {@code ApiResponse<List<BackofficeAgentConfigTraceResponse>>}——data 为裸 List
     * （append-only 时间倒序，有界——与技能更新留痕 List 直出同形，不造分页）。寻址同 GET
     * （未知键 404 PRJ_033＝4033）原样透传。</p>
     *
     * @param agentKey 智能体稳定键（main/executor，admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_033 等，不做映射）
     */
    public List<AiplatformAgentConfigTraceWireResponse> listAgentConfigTraces(String agentKey) {
        String url = baseUrl + "/api/backoffice/agent-configs/" + encode(agentKey) + "/traces";
        log.debug("AiplatformClient.listAgentConfigTraces: {}", url);
        try {
            ApiResponse<List<AiplatformAgentConfigTraceWireResponse>> resp =
                    openApiClient.get(url, AGENT_CONFIG_TRACE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 边缘调用点配置读面（透传 aiplatform，#366 边缘调用点收编）——边缘调用点（一次性轻调用）
     * 的模型配置生效值：库覆盖值或代码缺省配置键（各点缺省 flash——一次性轻调用不默认
     * 占用较重的配置）＋覆盖标记＋缺省预览＋最近写者。无覆盖行＝全回落（覆盖标记 false、
     * 写者 null）。值面仅配置键——无 prompt/工具开关（字段名对齐两座面）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/agent-configs/edge/{edgeKey}}（#366）：
     * 返回 {@code ApiResponse<BackofficeEdgeModelConfigResponse>}。{@code edgeKey} 为字符串
     * 路径参数（四把稳定键：naming=项目取名 / compaction=上下文压缩 / classification=入口
     * 分类 / refinement=候选经验提炼）原样出站——admin 透传不预校验，未知键（含已退场的
     * 技能预检点）由 provider 判 404 PRJ_064（数字业务码 4064）原样透传。改配置下一轮命令
     * 构建即生效（装配动态查库，进行中 run 不定格）。</p>
     *
     * @param edgeKey 边缘点稳定键（naming/compaction/classification/refinement，admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_064 等，不做映射）
     */
    public AiplatformEdgeModelConfigWireResponse getEdgeModelConfig(String edgeKey) {
        String url = baseUrl + "/api/backoffice/agent-configs/edge/" + encode(edgeKey);
        log.debug("AiplatformClient.getEdgeModelConfig: {}", url);
        try {
            ApiResponse<AiplatformEdgeModelConfigWireResponse> resp =
                    openApiClient.get(url, EDGE_MODEL_CONFIG_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 边缘调用点配置写（透传 aiplatform，#366）——PUT 全量语义、值面仅模型配置键：请求体
     * {@code {modelConfigKey}} 即该边缘点覆盖态终态（null/缺省/纯空白＝清空覆盖回落代码缺省
     * flash）；换配置不发版（装配库值优先，下一轮命令构建即生效）。留痕与两座全量写同机制：
     * 值面有动必落痕（前后快照＋操作者），同值幂等重写不落痕，回滚＝旧值快照写回（一次新
     * 变更、留新痕）。
     *
     * <p>对接 aiplatform {@code PUT /api/backoffice/agent-configs/edge/{edgeKey}}（#366）：
     * 请求体 {@code {modelConfigKey}} 单字段逐字镜像 {@code EdgeModelUpdateCommand}（窄形
     * 拒绝误带——边缘点无 prompt/开关语义），HTTP <strong>PUT</strong> 动词——经框架
     * {@link OpenApiClient#put}（与两座全量写同走 sendWithBody 序列化＋签名路径），返回
     * {@code ApiResponse<BackofficeEdgeModelConfigResponse>}（回执与 GET 同形）。配置键即时
     * 校验与两座同口径（#367：非空须在模型配置面有行且启用——缺行 400 <strong>PRJ_074</strong>
     * ＝4074、停用 400 <strong>PRJ_075</strong>＝4075，错值写不进去；null＝清空回落缺省
     * 不校验）。操作者身份经框架 {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name}
     * 头（provider 落痕——配置变更必留痕，缺头 400 PRJ_034＝4034）；寻址同 GET（未知键
     * 404 PRJ_064＝4064）——均原样透传。</p>
     *
     * @param edgeKey 边缘点稳定键（naming/compaction/classification/refinement，admin 不预检）
     * @param command 边缘配置命令体（由应用层从北向命令映射而来，配置键校验归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_064、400 PRJ_034/074/075 等，不做映射）
     */
    public AiplatformEdgeModelConfigWireResponse updateEdgeModel(
            String edgeKey, AiplatformEdgeModelUpdateWireRequest command) {
        String url = baseUrl + "/api/backoffice/agent-configs/edge/" + encode(edgeKey);
        log.debug("AiplatformClient.updateEdgeModel: {}", url);
        try {
            ApiResponse<AiplatformEdgeModelConfigWireResponse> resp =
                    openApiClient.put(url, command, EDGE_MODEL_CONFIG_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 边缘调用点配置留痕读面（透传 aiplatform，#366）——该边缘点全部配置变更留痕，按时间
     * 倒序（最近先）。快照列与两座同形（provider 同 DTO 复用）——边缘行配置列之外的快照件
     * 恒缺省态：prompt null、开关 true（provider 边缘写把非配置覆盖列结构性归缺省）。回滚＝
     * 把某痕旧值快照的 modelConfigKey PUT 回写（即一次新变更、留新痕，不做版本树）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/agent-configs/edge/{edgeKey}/traces}
     * （#366）：返回 {@code ApiResponse<List<BackofficeAgentConfigTraceResponse>>}——data 为
     * 裸 List（append-only 时间倒序、有界，不造分页；与两座留痕读面同形）。寻址同 GET
     * （未知键 404 PRJ_064＝4064）原样透传。</p>
     *
     * @param edgeKey 边缘点稳定键（naming/compaction/classification/refinement，admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_064 等，不做映射）
     */
    public List<AiplatformAgentConfigTraceWireResponse> listEdgeModelTraces(String edgeKey) {
        String url = baseUrl + "/api/backoffice/agent-configs/edge/" + encode(edgeKey) + "/traces";
        log.debug("AiplatformClient.listEdgeModelTraces: {}", url);
        try {
            ApiResponse<List<AiplatformAgentConfigTraceWireResponse>> resp =
                    openApiClient.get(url, AGENT_CONFIG_TRACE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 工具面清单读面（透传 aiplatform，技能线 T6 读口）——按职能槽位（main=主智能体 /
     * executor=生成内核（run 执行体），与技能槽位同键；#721 起两槽均有实行集：main 列
     * 骨架＋增强，executor 列同名增强两件、开关与 main 行各自独立）列当前挂载工具。呈现源：
     * 平台资产（骨架/增强——增强 enabled 按运营配置生效态，false＝在册但退出装配面）。
     * 呈现序 provider 定死，admin 原样保序透传。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/agent-tools}（#252）：返回
     * {@code ApiResponse<List<BackofficeAgentToolSlotResponse>>}——data 为裸 List（有界，
     * List 直出同形不造分页）。清单读面即工具全集（PUT 开关按注册名寻址的正本）。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public List<AiplatformAgentToolSlotWireResponse> listAgentTools() {
        String url = baseUrl + "/api/backoffice/agent-tools";
        log.debug("AiplatformClient.listAgentTools: {}", url);
        try {
            ApiResponse<List<AiplatformAgentToolSlotWireResponse>> resp =
                    openApiClient.get(url, AGENT_TOOL_SLOT_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 增强工具开关·按槽位（透传 aiplatform，#721 生成内核行＋槽位写口）——按槽位＋工具
     * 注册名窄幅开关：main（主智能体）与 executor（生成内核）各有一行 web_search/fetch_url，
     * 开关互不影响、缺省开。语义与旧路径一致（enabled=false 退出该槽位装配面、true 回归、
     * 配置留痕同机制、幂等回执零写入）。
     *
     * <p>对接 aiplatform {@code PUT /api/backoffice/agent-tools/{slot}/{toolName}}（#721）：
     * 请求体与旧路径同形 {@code {enabled}} 单字段（Boolean 装箱，null 出站在场＝provider
     * 判 400 PRJ_037），HTTP <strong>PUT</strong> 动词经 {@link OpenApiClient#put}；回执
     * 为 {@code ApiResponse<BackofficeAgentToolResponse>}（开关后工具行，与清单嵌套行同形）。
     * {@code slot}／{@code toolName} 均为字符串路径参数原样出站——admin 透传不预校验：
     * 未知槽位/工具名 404 PRJ_035（4035）、骨架/harness 内建 403 PRJ_036（4036）、缺目标态
     * 400 PRJ_037（4037）、缺操作者头 400 PRJ_034（4034）均由 provider 裁决原样透传。
     * 操作者身份经框架 {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name} 头。</p>
     *
     * @param slot     职能槽位稳定键（main／executor；admin 不预检）
     * @param toolName 工具注册名（增强两件 web_search/fetch_url；admin 不预检）
     * @param command  开关命令体（缺 body 传 null enabled，目标态合法性归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_035、403 PRJ_036、400 PRJ_037/034 等，不做映射）
     */
    public AiplatformAgentToolWireResponse toggleAgentToolInSlot(
            String slot, String toolName, AiplatformAgentToolToggleWireRequest command) {
        String url = baseUrl + "/api/backoffice/agent-tools/" + encode(slot) + "/" + encode(toolName);
        log.debug("AiplatformClient.toggleAgentToolInSlot: {}", url);
        try {
            ApiResponse<AiplatformAgentToolWireResponse> resp =
                    openApiClient.put(url, command, AGENT_TOOL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 账号清单读面（透传 aiplatform，供应商账号域读口）——全部账号行按键序；apiKey 只出
     * 掩码形（尾 4 位，null＝未配置）——接口回显面零明文 key，admin 忠实透传掩码值不二次
     * 处理（spec #101）。种子单账号：deepseek 官方（provider V79 收敛后净效果——volcengine
     * 行已清）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/provider-accounts}（#367）：返回
     * {@code ApiResponse<List<BackofficeProviderAccountResponse>>}——data 为裸 List（账号
     * 行有界，List 直出同形不造分页）。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public List<AiplatformProviderAccountWireResponse> listProviderAccounts() {
        String url = baseUrl + "/api/backoffice/provider-accounts";
        log.debug("AiplatformClient.listProviderAccounts: {}", url);
        try {
            ApiResponse<List<AiplatformProviderAccountWireResponse>> resp =
                    openApiClient.get(url, PROVIDER_ACCOUNT_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 账号单行读面（透传 aiplatform，供应商账号域读口）——该账号行（掩码形同清单）。
     * {@code providerKey} 为字符串路径参数（键名即协议路由前缀——volcengine/deepseek 等）
     * 原样出站，admin 透传不预校验。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/provider-accounts/{providerKey}}（#367）：
     * 返回 {@code ApiResponse<BackofficeProviderAccountResponse>}。未知键 404 PRJ_065
     * （数字业务码 4065）原样透传。</p>
     *
     * @param providerKey 账号键名（admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_065 等，不做映射）
     */
    public AiplatformProviderAccountWireResponse getProviderAccount(String providerKey) {
        String url = baseUrl + "/api/backoffice/provider-accounts/" + encode(providerKey);
        log.debug("AiplatformClient.getProviderAccount: {}", url);
        try {
            ApiResponse<AiplatformProviderAccountWireResponse> resp =
                    openApiClient.get(url, PROVIDER_ACCOUNT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 账号创建（透传 aiplatform，供应商账号域写口）——新建接入账号：键名（＝协议路由
     * 前缀，OpenAI 兼容统一接、SDK 内置前缀走原生 provider）随体、已存在 409 PRJ_067
     * （数字业务码 4067）；baseUrl 必填（400 PRJ_069＝4069）；vendor 归一供应商缺省＝
     * providerKey 同值（显式值受控值校验 400 PRJ_087＝4087——均归 provider 裁决，admin
     * 不代填）；apiKey 收全量值（写面唯一明文入口——null/空白＝暂不配置，装配按 PRJ_063
     * 明确报错）；enabled 缺省 true。
     * 回执 apiKey 已掩码（尾 4 位忠实透传）。创建即落痕（old 全 null）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/provider-accounts}（#367）：请求体
     * {@code {providerKey, vendor, baseUrl, apiKey, enabled}} 逐字镜像
     * {@code ProviderAccountCreateCommand}（vendor/enabled 可空肢——null 出站在场＝provider
     * 缺省），返回 {@code ApiResponse<BackofficeProviderAccountResponse>}（回执与 GET 同形）。
     * 操作者身份经框架 {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name} 头（创建
     * 即留痕，<strong>缺头 400 PRJ_034</strong>＝数字业务码 4034）——均原样透传。</p>
     *
     * @param command 创建命令体（由应用层从北向命令映射而来，字段合法性归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（409 PRJ_067、400 PRJ_069/034 等，不做映射）
     */
    public AiplatformProviderAccountWireResponse createProviderAccount(
            AiplatformProviderAccountCreateWireRequest command) {
        String url = baseUrl + "/api/backoffice/provider-accounts";
        log.debug("AiplatformClient.createProviderAccount: {}", url);
        try {
            ApiResponse<AiplatformProviderAccountWireResponse> resp =
                    openApiClient.post(url, command, PROVIDER_ACCOUNT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 账号更新（透传 aiplatform，供应商账号域写口）——PUT 全量语义：baseUrl 终态替换；
     * vendor、apiKey 与 enabled <strong>缺省＝保持现值</strong>（vendor 是计量与单价匹配的
     * 维度腿；apiKey 读面只出掩码、缺省清空＝读一次即丢 key；enabled 缺省翻转会把停用
     * 通道在换 key 时意外复启——三肢皆显式写才动）。<strong>缺省肢语义在 wire 请求体上
     * 保真</strong>（spec #101）：可空肢 null 在场＝保持现值，不臆造默认值。换 key 携全量
     * 新值（写面唯一明文入口）；换归一携显式新值（受控值校验 400 PRJ_087＝4087，归
     * provider 裁决）；清除 key 无写面（下线通道走 enabled=false）。换 key/换 baseUrl
     * 下一轮命令构建即生效（模型实例缓存键含账号指纹——同模型串换 key 换地址＝新实例，
     * 进行中 run 不定格）。值面无动＝幂等回执不落痕；回滚＝留痕旧值快照写回（换 key
     * 回滚＝操作者重输旧 key 全量值——留痕只出掩码，不作密钥找回面）。
     *
     * <p>对接 aiplatform {@code PUT /api/backoffice/provider-accounts/{providerKey}}（#367）：
     * 请求体 {@code {vendor, baseUrl, apiKey, enabled}} 逐字镜像
     * {@code ProviderAccountUpdateCommand}（vendor/apiKey/enabled 可空肢——null 出站在场＝
     * 保持现值；携现值掩码形同判保持＝掩码回显的 round-trip 安全），HTTP
     * <strong>PUT</strong> 动词——经框架 {@link OpenApiClient#put}
     * （与 {@code post} 同走 sendWithBody 序列化＋签名路径，智能体配置先例），返回
     * {@code ApiResponse<BackofficeProviderAccountResponse>}（回执与 GET 同形）。操作者身份
     * 经框架自动带 {@code X-User-Id/X-User-Name} 头（更新必留痕，<strong>缺头 400
     * PRJ_034</strong>＝4034）；未知键 404 PRJ_065（4065）——均原样透传。</p>
     *
     * @param providerKey 通道键名（admin 不预检）
     * @param command     更新命令体（由应用层从北向命令映射而来——缺省肢保真直通，合法性归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_065、400 PRJ_069/034 等，不做映射）
     */
    public AiplatformProviderAccountWireResponse updateProviderAccount(
            String providerKey, AiplatformProviderAccountUpdateWireRequest command) {
        String url = baseUrl + "/api/backoffice/provider-accounts/" + encode(providerKey);
        log.debug("AiplatformClient.updateProviderAccount: {}", url);
        try {
            ApiResponse<AiplatformProviderAccountWireResponse> resp =
                    openApiClient.put(url, command, PROVIDER_ACCOUNT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 账号删除（透传 aiplatform，供应商账号域写口）——删除账号行；仍被模型配置或候选行
     * 引用即 409 PRJ_072（数字业务码 4072——先删改这些配置行，候选随档删，悬空引用不留
     * 静默坑）。删成落痕
     * （new 全 null，留痕跨行存活）。操作者经框架透传头落痕（缺头 400 PRJ_034＝4034）。
     *
     * <p>对接 aiplatform {@code DELETE /api/backoffice/provider-accounts/{providerKey}}（#367）：
     * 无请求体，返回 {@code ApiResponse<Void>}（data null——信封即回执，同生产承接置位口
     * 形制）。HTTP <strong>DELETE</strong> 动词——经框架 {@link OpenApiClient#delete}
     * （知识素材卸载/删除先例）。未知键 404 PRJ_065（4065）原样透传。</p>
     *
     * @param providerKey 通道键名（admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_065、409 PRJ_072、400 PRJ_034 等，不做映射）
     */
    public void deleteProviderAccount(String providerKey) {
        String url = baseUrl + "/api/backoffice/provider-accounts/" + encode(providerKey);
        log.debug("AiplatformClient.deleteProviderAccount: {}", url);
        try {
            openApiClient.delete(url, PROVIDER_ACCOUNT_VOID_TYPEREF);
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 远端模型清单手动拉取（透传 aiplatform，供应商账号域只读探测）——按账号行真拉远端
     * 模型清单（OpenAI 兼容 GET {baseUrl}/models，方舟端点实测同形状）并与库内配置对照：
     * 条目 trackedConfigKeys 空＝远端有库里无（建议入库）；staleConfigs＝库内指向远端已无
     * （提示过时）。每次全量真拉无缓存（手动同步——自动定时同步备案未来增强，ADR-0031）。
     * 条目 status 如实转述上游（方舟：无 status＝活跃、Shutdown/Retiring＝下架/退场中）。
     * 纯读动作零留痕——「勾选入库」不经此响应回写，复用配置创建写口（POST
     * /model-configs——权限在彼处自然拦截）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/provider-accounts/{providerKey}/remote-models}
     * （#368）：无请求体（null body 发空 body，同重试归档先例），返回
     * {@code ApiResponse<BackofficeRemoteModelCatalogResponse>}——对照结构（remoteModels
     * 嵌套行含 inputModalities〔供应商给了就预填、未给空数组〕与 trackedConfigKeys、
     * staleConfigs 嵌套行）逐字镜像。上游不可用明确报错不静默
     * （502 PRJ_077＝数字业务码 4077 带理由）；账号 key 空 400 PRJ_076（4076——无凭证
     * 不打上游）；停用账号可拉（巡检语义）；未知键 404 PRJ_065（4065）——均原样透传。</p>
     *
     * @param providerKey 通道键名（admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（502 PRJ_077、400 PRJ_076、404 PRJ_065 等，不做映射）
     */
    public AiplatformRemoteModelCatalogWireResponse pullRemoteModels(String providerKey) {
        String url = baseUrl + "/api/backoffice/provider-accounts/" + encode(providerKey) + "/remote-models";
        log.debug("AiplatformClient.pullRemoteModels: {}", url);
        try {
            ApiResponse<AiplatformRemoteModelCatalogWireResponse> resp =
                    openApiClient.post(url, null, REMOTE_MODEL_CATALOG_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 账号变更留痕读面（透传 aiplatform，供应商账号域读口）——该账号全部变更留痕按时间
     * 倒序（最近先）。每痕＝一次实际变更（幂等重写不落痕）：前后全量值快照（apiKey 快照
     * 读面一律掩码——尾 4 位足以比对哪次换了哪把 key，不作密钥找回面；admin 忠实透传）
     * ＋操作者＋时刻。创建痕 old 全 null、删除痕 new 全 null；append-only 跨行存活——
     * 行删除后留痕仍可读（空清单＝从未有行，行读面负责 404 判别）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/provider-accounts/{providerKey}/traces}
     * （#367）：返回 {@code ApiResponse<List<BackofficeProviderAccountTraceResponse>>}——
     * data 为裸 List（append-only 时间倒序，有界——同智能体配置留痕 List 直出同形，
     * 不造分页）。寻址同 GET（未知键 404 PRJ_065＝4065）原样透传。</p>
     *
     * @param providerKey 通道键名（admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_065 等，不做映射）
     */
    public List<AiplatformProviderAccountTraceWireResponse> listProviderAccountTraces(String providerKey) {
        String url = baseUrl + "/api/backoffice/provider-accounts/" + encode(providerKey) + "/traces";
        log.debug("AiplatformClient.listProviderAccountTraces: {}", url);
        try {
            ApiResponse<List<AiplatformProviderAccountTraceWireResponse>> resp =
                    openApiClient.get(url, PROVIDER_ACCOUNT_TRACE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 立即查询全部可查余额账号（透传 aiplatform，余额提醒写口）——对每个有余额查询接口的
     * 供应商账号真拉一次余额，更新账号行快照并按规则发提醒邮件（单个账号失败只记日志、
     * 保留上一次快照）；定时任务每小时走同一段逻辑。回执＝刷新后的账号清单（余额字段同
     * GET /provider-accounts）。纯运营读动作零留痕，但触发上游查询并更新余额快照／告警
     * （非幂等只读探测）——挂独立权限码 {@code provider-account:balance-refresh}。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/provider-accounts/balances/refresh}
     * （#723）：无请求体（null body 发空 body，同 remote-models 拉取先例），返回
     * {@code ApiResponse<List<BackofficeProviderAccountResponse>>}（裸 List，含 8 个余额
     * 字段）。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public List<AiplatformProviderAccountWireResponse> refreshProviderAccountBalances() {
        String url = baseUrl + "/api/backoffice/provider-accounts/balances/refresh";
        log.debug("AiplatformClient.refreshProviderAccountBalances: {}", url);
        try {
            ApiResponse<List<AiplatformProviderAccountWireResponse>> resp =
                    openApiClient.post(url, null, PROVIDER_ACCOUNT_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 页面顶部余额告警读面（透传 aiplatform）——只列低于阈值或已标红的账号（账号键序），
     * 收件邮箱随包返回（null＝未配置）。纯读。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/provider-accounts/balance-alerts}（#723）：
     * 返回 {@code ApiResponse<BackofficeProviderBalanceAlertsResponse>}（单对象，alerts 嵌套
     * 行七件）。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public AiplatformProviderAccountBalanceAlertsWireResponse getProviderAccountBalanceAlerts() {
        String url = baseUrl + "/api/backoffice/provider-accounts/balance-alerts";
        log.debug("AiplatformClient.getProviderAccountBalanceAlerts: {}", url);
        try {
            ApiResponse<AiplatformProviderAccountBalanceAlertsWireResponse> resp =
                    openApiClient.get(url, PROVIDER_ACCOUNT_BALANCE_ALERTS_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 余额提醒全局设置读面（透传 aiplatform）——收件邮箱（全平台一个，null＝未配置）与
     * 最近调整操作者／时刻；阈值不在这里（每账号各一个，见账号行 balanceThreshold）。纯读。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/provider-accounts/balance-alert-settings}
     * （#723）：返回 {@code ApiResponse<BackofficeProviderBalanceAlertSettingsResponse>}。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public AiplatformProviderAccountBalanceAlertSettingsWireResponse getProviderAccountBalanceAlertSettings() {
        String url = baseUrl + "/api/backoffice/provider-accounts/balance-alert-settings";
        log.debug("AiplatformClient.getProviderAccountBalanceAlertSettings: {}", url);
        try {
            ApiResponse<AiplatformProviderAccountBalanceAlertSettingsWireResponse> resp =
                    openApiClient.get(url, PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 改余额提醒收件邮箱（透传 aiplatform，写口）——空值＝清空（只提示不发邮件）；值无动
     * 幂等回执零写入；变更落 append-only 留痕（GET /balance-alert-traces 可查）。操作者
     * 身份经框架自动带 {@code X-User-Id/X-User-Name} 头（缺头 400 PRJ_034）；邮箱格式非法
     * 400 PRJ_108——均原样透传。
     *
     * <p>对接 aiplatform {@code PUT /api/backoffice/provider-accounts/balance-alert-settings}
     * （#723）：请求体 {@code {recipientEmail}} 逐字镜像
     * {@code ProviderBalanceAlertSettingsCommand}（null／空出站在场＝清空），返回
     * {@code ApiResponse<BackofficeProviderBalanceAlertSettingsResponse>}（回执同读面）。</p>
     *
     * @param command 收件邮箱修改命令体
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 PRJ_034/108 等，不做映射）
     */
    public AiplatformProviderAccountBalanceAlertSettingsWireResponse updateProviderAccountBalanceAlertSettings(
            AiplatformProviderAccountBalanceAlertSettingsWireRequest command) {
        String url = baseUrl + "/api/backoffice/provider-accounts/balance-alert-settings";
        log.debug("AiplatformClient.updateProviderAccountBalanceAlertSettings: {}", url);
        try {
            ApiResponse<AiplatformProviderAccountBalanceAlertSettingsWireResponse> resp =
                    openApiClient.put(url, command, PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 余额提醒配置变更留痕读面（透传 aiplatform）——append-only、最近先：每次实际变更一条
     * （阈值带账号键、收件邮箱带 null），含前后值、操作者与时刻；值无动的幂等写不落痕。
     * {@code id} 按平台契约是 int64 JSON number（不套其他域 TSID 字符串惯例）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/provider-accounts/balance-alert-traces}
     * （#723）：返回 {@code ApiResponse<List<BackofficeProviderBalanceAlertTraceResponse>>}
     * （裸 List）。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public List<AiplatformProviderAccountBalanceAlertTraceWireResponse> listProviderAccountBalanceAlertTraces() {
        String url = baseUrl + "/api/backoffice/provider-accounts/balance-alert-traces";
        log.debug("AiplatformClient.listProviderAccountBalanceAlertTraces: {}", url);
        try {
            ApiResponse<List<AiplatformProviderAccountBalanceAlertTraceWireResponse>> resp =
                    openApiClient.get(url, PROVIDER_ACCOUNT_BALANCE_ALERT_TRACE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 改单账号低余额阈值（透传 aiplatform，写口）——阈值单位元、须大于 0（400 PRJ_107）、
     * 入库保留两位小数；值无动＝幂等回执零写入；变更落 append-only 留痕。账号不存在 404
     * PRJ_065；操作者经框架透传头留痕（缺头 400 PRJ_034）。回执＝该账号行（与 GET 同形，
     * 含余额字段）。
     *
     * <p>对接 aiplatform
     * {@code PUT /api/backoffice/provider-accounts/{providerKey}/balance-threshold}（#723）：
     * 请求体 {@code {threshold}} 逐字镜像 {@code ProviderBalanceThresholdCommand}
     * （BigDecimal 明文小数），返回 {@code ApiResponse<BackofficeProviderAccountResponse>}。</p>
     *
     * @param providerKey 账号键名（字符串路径参数透传不预校验）
     * @param command     阈值修改命令体
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_065、400 PRJ_107/034 等，不做映射）
     */
    public AiplatformProviderAccountWireResponse updateProviderAccountBalanceThreshold(
            String providerKey, AiplatformProviderAccountBalanceThresholdWireRequest command) {
        String url = baseUrl + "/api/backoffice/provider-accounts/" + encode(providerKey) + "/balance-threshold";
        log.debug("AiplatformClient.updateProviderAccountBalanceThreshold: {}", url);
        try {
            ApiResponse<AiplatformProviderAccountWireResponse> resp =
                    openApiClient.put(url, command, PROVIDER_ACCOUNT_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    // ---------- 模型配置域（issue #138，父 spec #137 阶段 1——provider aiplatform #554 改名，替换 #111 B2 档位域）----------

    /**
     * 配置清单读面（透传 aiplatform，模型配置域读口）——全部配置行按语义键序：语义键/
     * 实际模型名/所属通道/显示名/启用态/深度思考开关/支持输入模态＋最近写者。清单 {@code enabled=true}
     * 键集＝绑定下拉数据源与改配置写口即时校验放行值域（agent-configs 面的
     * modelConfigKey 语义即配置键）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/model-configs}（#554）：返回
     * {@code ApiResponse<List<BackofficeModelConfigResponse>>}——data 为裸 List（配置行
     * 有界，List 直出同形不造分页）。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public List<AiplatformModelConfigWireResponse> listConfigs() {
        String url = baseUrl + "/api/backoffice/model-configs";
        log.debug("AiplatformClient.listConfigs: {}", url);
        try {
            ApiResponse<List<AiplatformModelConfigWireResponse>> resp =
                    openApiClient.get(url, MODEL_CONFIG_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 配置单行读面（透传 aiplatform，模型配置域读口）——该配置行。{@code configKey} 为
     * 字符串路径参数（寻址键即绑定引用腿——flash/pro 这类运营短名）原样出站，admin 透传
     * 不解析不预校验。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/model-configs/{configKey}}（#554）：返回
     * {@code ApiResponse<BackofficeModelConfigResponse>}。未知键 404 PRJ_066（数字业务码
     * 4066）原样透传。</p>
     *
     * @param configKey 配置语义键（admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_066 等，不做映射）
     */
    public AiplatformModelConfigWireResponse getConfig(String configKey) {
        String url = baseUrl + "/api/backoffice/model-configs/" + encode(configKey);
        log.debug("AiplatformClient.getConfig: {}", url);
        try {
            ApiResponse<AiplatformModelConfigWireResponse> resp = openApiClient.get(url, MODEL_CONFIG_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 配置创建（透传 aiplatform，模型配置域写口）——新建配置：语义键随体（已存在 409
     * PRJ_068＝数字业务码 4068，语义键唯一——改既有档走 PUT）；所属通道必须已有行
     * （400 PRJ_071＝4071——先建通道行再挂配置）；实际模型名必填（400 PRJ_070＝4070）；
     * 显示名可空（＝回落语义键）；enabled 缺省 true、thinkingEnabled 缺省 false；
     * inputModalities 可带（未填/空＝不支持看图）。创建即落痕
     * （old 全 null）；建行即可被绑定（绑定即时校验放行）。<strong>「勾选入库」复用本写口
     * </strong>（远端清单建议入库条：modelName 填所选条目 modelId、语义键人工命名——
     * remote-models 只读探测的落库正路）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/model-configs}（#554）：请求体
     * {@code {configKey, providerKey, modelName, displayName, enabled, thinkingEnabled,
     * inputModalities}} 逐字镜像 {@code ModelConfigCreateCommand}（两开关 Boolean 装箱
     * ——null 出站在场＝
     * provider 缺省），返回 {@code ApiResponse<BackofficeModelConfigResponse>}（回执与 GET
     * 同形）。操作者身份经框架 {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name}
     * 头（创建即留痕，<strong>缺头 400 PRJ_034</strong>＝数字业务码 4034）——均原样
     * 透传。</p>
     *
     * @param command 创建命令体（由应用层从北向命令映射而来，字段合法性归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（409 PRJ_068、400 PRJ_070/071/034 等，不做映射）
     */
    public AiplatformModelConfigWireResponse createConfig(AiplatformModelConfigCreateWireRequest command) {
        String url = baseUrl + "/api/backoffice/model-configs";
        log.debug("AiplatformClient.createConfig: {}", url);
        try {
            ApiResponse<AiplatformModelConfigWireResponse> resp =
                    openApiClient.post(url, command, MODEL_CONFIG_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 配置更新（透传 aiplatform，模型配置域写口）——PUT 全量语义：providerKey/modelName/
     * displayName 终态替换（displayName null/空白＝清显示名回落语义键）；enabled/
     * thinkingEnabled <strong>缺省＝保持现值</strong>（终态字段不因缺省翻转——停用档换
     * 模型名/换通道不被意外复启、开思考的档换模型名不被意外关，显式 true/false 才翻转）；
     * inputModalities null＝保持现值、显式空数组＝清空为不支持（两态原样出站不归一）。
     * <strong>缺省肢语义在 wire 请求体上保真</strong>：可空肢 null 在场＝保持现值，不臆造
     * 默认值。换通道/升模型版本/停启用/开思考皆此一处改指向——全部引用自动跟上（改指向
     * 下一轮命令构建即生效，装配动态查库）。停用＝既有绑定装配报错 PRJ_061、新绑定被
     * 即时校验拒绝 PRJ_075（临时下线用停用不删行）。值面无动＝幂等回执不落痕；回滚＝
     * 留痕旧值快照写回（行在＝PUT、行已删＝按旧值重建行，皆一次新变更留新痕）。
     *
     * <p>对接 aiplatform {@code PUT /api/backoffice/model-configs/{configKey}}（#554）：请求体
     * {@code {providerKey, modelName, displayName, enabled, thinkingEnabled, inputModalities}}
     * 逐字镜像 {@code ModelConfigUpdateCommand}，HTTP <strong>PUT</strong> 动词——经框架
     * {@link OpenApiClient#put}（与 {@code post} 同走 sendWithBody 序列化＋签名路径，通道
     * 更新先例），返回 {@code ApiResponse<BackofficeModelConfigResponse>}（回执与 GET 同形）。
     * 操作者身份经框架自动带 {@code X-User-Id/X-User-Name} 头（更新必留痕，<strong>缺头
     * 400 PRJ_034</strong>＝4034）；未知键 404 PRJ_066（4066）；所属通道不存在 400
     * PRJ_071（4071）；字段不完整 400 PRJ_070（4070）——均原样透传。</p>
     *
     * @param configKey 配置语义键（admin 不预检）
     * @param command 更新命令体（由应用层从北向命令映射而来——缺省肢保真直通，合法性归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_066、400 PRJ_070/071/034 等，不做映射）
     */
    public AiplatformModelConfigWireResponse updateConfig(
            String configKey, AiplatformModelConfigUpdateWireRequest command) {
        String url = baseUrl + "/api/backoffice/model-configs/" + encode(configKey);
        log.debug("AiplatformClient.updateConfig: {}", url);
        try {
            ApiResponse<AiplatformModelConfigWireResponse> resp =
                    openApiClient.put(url, command, MODEL_CONFIG_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 配置删除（透传 aiplatform，模型配置域写口）——删除配置行；仍被智能体运营配置绑定
     * （{@code model_config_key}＝该语义键）即 409 PRJ_073（数字业务码 4073——先改绑或
     * 清空绑定再删，悬空引用不留静默坑；临时下线用停用不删行）。删成落痕（new 全 null，
     * 留痕跨行存活）。操作者经框架透传头落痕（缺头 400 PRJ_034＝4034）。
     *
     * <p>对接 aiplatform {@code DELETE /api/backoffice/model-configs/{configKey}}（#554）：
     * 无请求体，返回 {@code ApiResponse<Void>}（data null——信封即回执，同通道删除口
     * 形制）。HTTP <strong>DELETE</strong> 动词——经框架 {@link OpenApiClient#delete}
     * （通道删除先例）。未知键 404 PRJ_066（4066）原样透传。</p>
     *
     * @param configKey 配置语义键（admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_066、409 PRJ_073、400 PRJ_034 等，不做映射）
     */
    public void deleteConfig(String configKey) {
        String url = baseUrl + "/api/backoffice/model-configs/" + encode(configKey);
        log.debug("AiplatformClient.deleteConfig: {}", url);
        try {
            openApiClient.delete(url, MODEL_CONFIG_VOID_TYPEREF);
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 配置变更留痕读面（透传 aiplatform，模型配置域读口）——该配置全部变更留痕按时间
     * 倒序（最近先）。每痕＝一次实际变更（幂等重写不落痕）：前后全量值快照＋操作者＋
     * 时刻（含支持输入模态 oldInputModalities/newInputModalities 两肢）。创建痕 old 全 null、
     * 删除痕 new 全 null；newDisplayName null＝本次清空回落
     * 语义键。append-only 跨行存活——行删除后留痕仍可读。<strong>留痕读面不要求行存在
     * </strong>——未知键空清单 200 非 404（空清单＝从未有行，行读面负责 404 判别）；
     * 回滚＝把某痕旧值快照写回（行在＝PUT、行已删＝按旧值重建行）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/model-configs/{configKey}/traces}（#554）：
     * 返回 {@code ApiResponse<List<BackofficeModelConfigTraceResponse>>}——data 为裸 List
     * （append-only 时间倒序，有界——同通道留痕 List 直出同形，不造分页）。</p>
     *
     * @param configKey 配置语义键（admin 不预检——留痕跨行存活，删行键照查）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public List<AiplatformModelConfigTraceWireResponse> listConfigTraces(String configKey) {
        String url = baseUrl + "/api/backoffice/model-configs/" + encode(configKey) + "/traces";
        log.debug("AiplatformClient.listConfigTraces: {}", url);
        try {
            ApiResponse<List<AiplatformModelConfigTraceWireResponse>> resp =
                    openApiClient.get(url, MODEL_CONFIG_TRACE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    // ---------- 候选队列域（issue #139，父 spec #137 阶段 2——provider aiplatform #559，模型配置子资源）----------

    /**
     * 候选清单读面（透传 aiplatform，候选队列域读口）——该配置全部候选行按队列序（priority
     * 升序＝队列序，含停用行——启停过滤是装配语义）：队列序/通道/实际模型名/行级启停＋最近写者。
     * 主备＝队列前两名；配置行现列恒＝队列头（priority 1 镜像不变式）。{@code configKey} 为
     * 字符串路径参数原样出站，admin 透传不解析不预校验。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/model-configs/{configKey}/candidates}（#559）：
     * 返回 {@code ApiResponse<List<BackofficeModelConfigCandidateResponse>>}——data 为裸 List
     * （候选行有界，List 直出同形不造分页）。配置不存在 404 PRJ_066（数字业务码 4066）原样透传。</p>
     *
     * @param configKey 配置语义键（admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_066 等，不做映射）
     */
    public List<AiplatformModelConfigCandidateWireResponse> listConfigCandidates(String configKey) {
        String url = baseUrl + "/api/backoffice/model-configs/" + encode(configKey) + "/candidates";
        log.debug("AiplatformClient.listConfigCandidates: {}", url);
        try {
            ApiResponse<List<AiplatformModelConfigCandidateWireResponse>> resp =
                    openApiClient.get(url, MODEL_CONFIG_CANDIDATE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 候选编排留痕读面（透传 aiplatform，候选队列域读口）——该配置候选全部编排留痕按时间倒序
     * （最近先）。身份轴 diff：新增痕 old 全 null、删除痕 new 全 null、移动/启停痕同身份
     * priority/enabled 两侧前后可见（换指向＝旧身份删除痕＋新身份新增痕两痕成对）。append-only
     * 跨行存活；<strong>留痕读面不要求配置存在</strong>——未知键空清单 200 非 404（swagger 错误码
     * 只列 401；空清单＝从未编排过，行读面负责 404 判别）。回滚＝按痕旧值写回（重排/重建候选＝
     * 一次新编排留新痕）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/model-configs/{configKey}/candidates/traces}
     * （#559）：返回 {@code ApiResponse<List<BackofficeModelConfigCandidateTraceResponse>>}——data
     * 为裸 List（append-only 时间倒序，有界——同模型配置留痕 List 直出同形，不造分页）。</p>
     *
     * @param configKey 配置语义键（admin 不预检——留痕跨行存活，删行键照查）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public List<AiplatformModelConfigCandidateTraceWireResponse> listConfigCandidateTraces(String configKey) {
        String url = baseUrl + "/api/backoffice/model-configs/" + encode(configKey) + "/candidates/traces";
        log.debug("AiplatformClient.listConfigCandidateTraces: {}", url);
        try {
            ApiResponse<List<AiplatformModelConfigCandidateTraceWireResponse>> resp =
                    openApiClient.get(url, MODEL_CONFIG_CANDIDATE_TRACE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 候选增（透传 aiplatform，候选队列域写口）——新候选入队：priority 缺省＝追加队尾、显式
     * 1..队尾+1＝插位（既有候选顺移，越界 400 PRJ_090）；候选身份＝通道×实际模型名，队列内唯一
     * （重复 409 PRJ_091——同故障物理单元无备胎价值）；通道须已有行（400 PRJ_071）；
     * providerKey/modelName 必填（400 PRJ_088）。配置无候选行时配置行现列即隐式首选候选（先进
     * 队列再插新行不被顶掉）。<strong>回执＝整队列</strong>（编排结果一次可见）。变更下一轮命令
     * 构建即生效（resolve 动态查库）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/model-configs/{configKey}/candidates}（#559）：
     * 请求体 {@code {providerKey, modelName, priority, enabled}} 逐字镜像
     * {@code ModelConfigCandidateCreateCommand}（priority Integer/enabled Boolean 装箱——null 出站
     * 在场＝provider 缺省追加队尾/启用），返回 {@code ApiResponse<List<BackofficeModelConfigCandidateResponse>>}
     * （整队列）。操作者身份经框架 {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name}
     * 头（入队即留痕，<strong>缺头 400 PRJ_034</strong>＝数字业务码 4034）——均原样透传。</p>
     *
     * @param configKey 配置语义键（admin 不预检）
     * @param command   创建命令体（由应用层从北向命令映射而来，字段合法性归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_066、400 PRJ_088/090/071/034、409 PRJ_091 等，不做映射）
     */
    public List<AiplatformModelConfigCandidateWireResponse> addConfigCandidate(
            String configKey, AiplatformModelConfigCandidateCreateWireRequest command) {
        String url = baseUrl + "/api/backoffice/model-configs/" + encode(configKey) + "/candidates";
        log.debug("AiplatformClient.addConfigCandidate: {}", url);
        try {
            ApiResponse<List<AiplatformModelConfigCandidateWireResponse>> resp =
                    openApiClient.post(url, command, MODEL_CONFIG_CANDIDATE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 候选改（透传 aiplatform，候选队列域写口）——寻址＝队列序（无行 404 PRJ_089）：
     * providerKey/modelName 各自缺省＝保持现值（换指向即换候选身份——留痕＝旧身份删除痕＋
     * 新身份新增痕，撞既有身份 409 PRJ_091、通道不存在 400 PRJ_071）；enabled 缺省＝保持、显式
     * true/false 才翻转（行级启停——false＝读面剔除不参队）；priority 缺省＝原地（与增的「缺省
     * ＝队尾」不同属——改是寻址动词缺省不动位），显式值＝移动目标队列序（区间候选顺移补位
     * ——排序即此，越界 400 PRJ_090）。动到队列头（priority 1）＝配置行现列镜像跟随。值面无动
     * ＝幂等回执不落痕。<strong>缺省肢语义在 wire 请求体上保真</strong>：四肢皆可空，null 在场
     * ＝保持现值，不臆造默认值。<strong>回执＝整队列</strong>。
     *
     * <p>对接 aiplatform {@code PUT /api/backoffice/model-configs/{configKey}/candidates/{priority}}
     * （#559）：请求体 {@code {providerKey, modelName, enabled, priority}} 逐字镜像
     * {@code ModelConfigCandidateUpdateCommand}（字段序 priority 在 enabled 之后——与创建命令体
     * 序不同，逐字镜像不归一），HTTP <strong>PUT</strong> 动词——经框架 {@link OpenApiClient#put}
     * （与 {@code post} 同走 sendWithBody 序列化＋签名路径，模型配置更新先例），返回
     * {@code ApiResponse<List<BackofficeModelConfigCandidateResponse>>}（整队列）。{@code priority}
     * 队列序 int 路径参数直接拼入 URL（寻址键不编码）。操作者身份经框架自动带
     * {@code X-User-Id/X-User-Name} 头（改必留痕，<strong>缺头 400 PRJ_034</strong>＝4034）；
     * 配置不存在 404 PRJ_066（4066）——均原样透传。</p>
     *
     * @param configKey 配置语义键（admin 不预检）
     * @param priority  队列序寻址（admin 不预检——无行由 provider 判 404 PRJ_089）
     * @param command   更新命令体（由应用层从北向命令映射而来——缺省肢保真直通，合法性归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_066/089、400 PRJ_090/071/034、409 PRJ_091 等，不做映射）
     */
    public List<AiplatformModelConfigCandidateWireResponse> updateConfigCandidate(
            String configKey, int priority, AiplatformModelConfigCandidateUpdateWireRequest command) {
        String url = baseUrl + "/api/backoffice/model-configs/" + encode(configKey)
                + "/candidates/" + priority;
        log.debug("AiplatformClient.updateConfigCandidate: {}", url);
        try {
            ApiResponse<List<AiplatformModelConfigCandidateWireResponse>> resp =
                    openApiClient.put(url, command, MODEL_CONFIG_CANDIDATE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 候选删（透传 aiplatform，候选队列域写口）——删该队列序的候选（无行 404 PRJ_089）：后续
     * 候选顺移补位（priority 密集无空洞——补位候选各留同身份移动痕）。最后一个候选不可删
     * （409 PRJ_092——配置供给定义非空，整队下线走配置停用不删空）。删成留痕 new 全 null。
     * <strong>回执＝整队列</strong>（压实结果一次可见——<strong>区别于模型配置删除口的
     * {@code ApiResponse<Void>}</strong>，删除口亦按 List 反序列化）。
     *
     * <p>对接 aiplatform {@code DELETE /api/backoffice/model-configs/{configKey}/candidates/{priority}}
     * （#559）：无请求体，返回 {@code ApiResponse<List<BackofficeModelConfigCandidateResponse>>}
     * （整队列）。HTTP <strong>DELETE</strong> 动词——经框架 {@link OpenApiClient#delete}（通道/
     * 配置删除先例）。{@code priority} 队列序 int 路径参数直接拼入 URL。操作者身份经框架自动带
     * {@code X-User-Id/X-User-Name} 头（删必留痕，<strong>缺头 400 PRJ_034</strong>＝4034）；
     * 配置不存在 404 PRJ_066（4066）——均原样透传。</p>
     *
     * @param configKey 配置语义键（admin 不预检）
     * @param priority  队列序寻址（admin 不预检——无行由 provider 判 404 PRJ_089）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_066/089、409 PRJ_092、400 PRJ_034 等，不做映射）
     */
    public List<AiplatformModelConfigCandidateWireResponse> deleteConfigCandidate(String configKey, int priority) {
        String url = baseUrl + "/api/backoffice/model-configs/" + encode(configKey)
                + "/candidates/" + priority;
        log.debug("AiplatformClient.deleteConfigCandidate: {}", url);
        try {
            ApiResponse<List<AiplatformModelConfigCandidateWireResponse>> resp =
                    openApiClient.delete(url, MODEL_CONFIG_CANDIDATE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    // ---------- 能力配置域（issue #152，父 spec #149 阶段 3——provider aiplatform #708，独立接口类能力候选队列）----------

    /**
     * 能力配置清单读面（透传 aiplatform，能力配置域读口）——每项独立接口类能力一份全平台共用
     * 的候选队列（priority 升序＝队列序，首位即首选，含停用行；固定能力键 web_search／web_fetch），
     * 账号 apiKey 一律掩码回显（null＝未配置）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/capability-configs}（#708）：返回
     * {@code ApiResponse<List<BackofficeCapabilityConfigResponse>>}——data 为裸 List（能力项有界，
     * List 直出不造分页）。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public List<AiplatformCapabilityConfigWireResponse> listCapabilityConfigs() {
        String url = baseUrl + "/api/backoffice/capability-configs";
        log.debug("AiplatformClient.listCapabilityConfigs: {}", url);
        try {
            ApiResponse<List<AiplatformCapabilityConfigWireResponse>> resp =
                    openApiClient.get(url, CAPABILITY_CONFIG_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 候选队列读面（透传 aiplatform，能力配置域读口）——该能力全部候选行按队列序（priority
     * 升序，含停用行）：队列序/账号键/归一供应商/baseUrl/掩码 apiKey/行级启停＋最近写者。
     * {@code capabilityKey} 为字符串路径参数原样出站，admin 透传不解析不预校验；能力不存在或
     * 非独立接口类能力 404 PRJ_095（数字业务码 4095）原样透传。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/capability-configs/{capabilityKey}/candidates}
     * （#708）：返回 {@code ApiResponse<List<BackofficeCapabilityCandidateResponse>>}——data 为裸
     * List（整队列）。</p>
     *
     * @param capabilityKey 能力键（admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_095 等，不做映射）
     */
    public List<AiplatformCapabilityCandidateWireResponse> listCapabilityCandidates(String capabilityKey) {
        String url = baseUrl + "/api/backoffice/capability-configs/" + encode(capabilityKey) + "/candidates";
        log.debug("AiplatformClient.listCapabilityCandidates: {}", url);
        try {
            ApiResponse<List<AiplatformCapabilityCandidateWireResponse>> resp =
                    openApiClient.get(url, CAPABILITY_CANDIDATE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 候选编排留痕读面（透传 aiplatform，能力配置域读口）——该能力候选全部编排留痕按时间倒序
     * （最近先）。身份轴前后快照：新增痕 old 全 null、删除痕 new 全 null、移动/启停/换指向两侧
     * 前后可见；append-only 跨行存活。能力不存在 404 PRJ_095 原样透传。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/capability-configs/{capabilityKey}/traces}
     * （#708）：返回 {@code ApiResponse<List<BackofficeCapabilityCandidateTraceResponse>>}——data
     * 为裸 List（append-only 时间倒序，有界——不造分页）。</p>
     *
     * @param capabilityKey 能力键（admin 不预检）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_095 等，不做映射）
     */
    public List<AiplatformCapabilityCandidateTraceWireResponse> listCapabilityCandidateTraces(String capabilityKey) {
        String url = baseUrl + "/api/backoffice/capability-configs/" + encode(capabilityKey) + "/traces";
        log.debug("AiplatformClient.listCapabilityCandidateTraces: {}", url);
        try {
            ApiResponse<List<AiplatformCapabilityCandidateTraceWireResponse>> resp =
                    openApiClient.get(url, CAPABILITY_CANDIDATE_TRACE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 候选增（透传 aiplatform，能力配置域写口）——新候选入队：providerKey 必填（400 PRJ_096）、
     * 账号须已有行（400 PRJ_071）、账号行队列内唯一（409 PRJ_099）；priority 缺省＝追加队尾、
     * 显式 1..队尾+1＝插位（既有候选顺移，越界 400 PRJ_098）；enabled 缺省 true。能力不存在
     * 404 PRJ_095。<strong>回执＝整队列</strong>（编排结果一次可见）。变更下一次调用即生效。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/capability-configs/{capabilityKey}/candidates}
     * （#708）：请求体 {@code {providerKey, priority, enabled}} 逐字镜像
     * {@code CapabilityCandidateCreateCommand}（priority Integer/enabled Boolean 装箱——null 出站
     * 在场＝provider 缺省追加队尾/启用），返回
     * {@code ApiResponse<List<BackofficeCapabilityCandidateResponse>>}（整队列）。操作者身份经框架
     * {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name} 头（入队即留痕，缺头 400
     * PRJ_034＝4034）——均原样透传。</p>
     *
     * @param capabilityKey 能力键（admin 不预检）
     * @param command       创建命令体（由应用层从北向命令映射而来，字段合法性归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_095、400 PRJ_034/071/096/098、409 PRJ_099 等，不做映射）
     */
    public List<AiplatformCapabilityCandidateWireResponse> addCapabilityCandidate(
            String capabilityKey, AiplatformCapabilityCandidateCreateWireRequest command) {
        String url = baseUrl + "/api/backoffice/capability-configs/" + encode(capabilityKey) + "/candidates";
        log.debug("AiplatformClient.addCapabilityCandidate: {}", url);
        try {
            ApiResponse<List<AiplatformCapabilityCandidateWireResponse>> resp =
                    openApiClient.post(url, command, CAPABILITY_CANDIDATE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 候选改（透传 aiplatform，能力配置域写口）——寻址＝队列序（无行 404 PRJ_097）：
     * providerKey/enabled/priority 各自缺省＝保持现值；priority＝移动目标队列序（区间顺移补位，
     * 越界 400 PRJ_098）；换指向撞既有账号 409 PRJ_099、账号不存在 400 PRJ_071；同值幂等零写入
     * 零留痕。<strong>缺省肢语义在 wire 请求体上保真</strong>（null 在场＝保持现值）。能力不存在
     * 404 PRJ_095。<strong>回执＝整队列</strong>。
     *
     * <p>对接 aiplatform {@code PUT /api/backoffice/capability-configs/{capabilityKey}/candidates/{priority}}
     * （#708）：请求体 {@code {providerKey, enabled, priority}} 逐字镜像
     * {@code CapabilityCandidateUpdateCommand}（字段序 priority 在 enabled 之后——逐字镜像不归一），
     * HTTP <strong>PUT</strong> 动词——经框架 {@link OpenApiClient#put}，返回
     * {@code ApiResponse<List<BackofficeCapabilityCandidateResponse>>}（整队列）。{@code priority}
     * 队列序 int 路径参数直接拼入 URL。操作者身份经框架自动带 {@code X-User-Id/X-User-Name} 头
     * （改必留痕，缺头 400 PRJ_034＝4034）。</p>
     *
     * @param capabilityKey 能力键（admin 不预检）
     * @param priority      队列序寻址（admin 不预检——无行由 provider 判 404 PRJ_097）
     * @param command       更新命令体（缺省肢保真直通，合法性归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_095/097、400 PRJ_034/071/098、409 PRJ_099 等，不做映射）
     */
    public List<AiplatformCapabilityCandidateWireResponse> updateCapabilityCandidate(
            String capabilityKey, int priority, AiplatformCapabilityCandidateUpdateWireRequest command) {
        String url = baseUrl + "/api/backoffice/capability-configs/" + encode(capabilityKey)
                + "/candidates/" + priority;
        log.debug("AiplatformClient.updateCapabilityCandidate: {}", url);
        try {
            ApiResponse<List<AiplatformCapabilityCandidateWireResponse>> resp =
                    openApiClient.put(url, command, CAPABILITY_CANDIDATE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 候选删（透传 aiplatform，能力配置域写口）——删该队列序的候选（无行 404 PRJ_097）：后续
     * 候选顺移补位；能力队列允许删空。删成留痕 new 全 null。能力不存在 404 PRJ_095。
     * <strong>回执＝整队列</strong>。
     *
     * <p>对接 aiplatform {@code DELETE /api/backoffice/capability-configs/{capabilityKey}/candidates/{priority}}
     * （#708）：无请求体，返回 {@code ApiResponse<List<BackofficeCapabilityCandidateResponse>>}
     * （整队列）。HTTP <strong>DELETE</strong> 动词——经框架 {@link OpenApiClient#delete}。
     * {@code priority} 队列序 int 路径参数直接拼入 URL。操作者身份经框架自动带
     * {@code X-User-Id/X-User-Name} 头（删必留痕，缺头 400 PRJ_034＝4034）。</p>
     *
     * @param capabilityKey 能力键（admin 不预检）
     * @param priority      队列序寻址（admin 不预检——无行由 provider 判 404 PRJ_097）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_095/097、400 PRJ_034 等，不做映射）
     */
    public List<AiplatformCapabilityCandidateWireResponse> deleteCapabilityCandidate(
            String capabilityKey, int priority) {
        String url = baseUrl + "/api/backoffice/capability-configs/" + encode(capabilityKey)
                + "/candidates/" + priority;
        log.debug("AiplatformClient.deleteCapabilityCandidate: {}", url);
        try {
            ApiResponse<List<AiplatformCapabilityCandidateWireResponse>> resp =
                    openApiClient.delete(url, CAPABILITY_CANDIDATE_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    // ---------- 审核记录计数域（issue #157，父 spec #149 阶段 8——provider aiplatform #715）----------

    /**
     * 审核记录按类型与周聚合计数（透传 aiplatform，审核记录计数域读口）——四类审核记录
     * （1=用户的话被挡下、2=回答或图片被拦、3=超限后不带审核重发、4=供应商不支持所以没审核）
     * 按周一起始的 UTC 周与类型计数，按周倒序、同周按类型升序；无数据返回空数组。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/safety-records/weekly-counts}（#715）：
     * 返回 {@code ApiResponse<List<BackofficeSafetyRecordWeeklyCountResponse>>}——data 为裸
     * List（按周倒序、同周按类型升序）。查询参数均可缺省、null 肢不出站（经统一
     * {@link #appendParam}：Instant 取 {@code Instant.toString()} ISO-8601 UTC 带 Z）；参数名
     * type/from/to 逐字镜像平台；绑定失败 400 BAD_REQUEST／404 NOT_FOUND 信封原样透传。只读。</p>
     *
     * @param type 审核记录类型 code（数字 1–4；null＝全部类型，admin 不预检）
     * @param from 半开时间窗起点（含，ISO-8601 Instant，UTC 带 Z；null＝不限）
     * @param to   半开时间窗终点（不含，ISO-8601 Instant，UTC 带 Z；null＝不限）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 BAD_REQUEST／404 NOT_FOUND 等，不做映射）
     */
    public List<AiplatformSafetyRecordWeeklyCountWireResponse> getSafetyRecordWeeklyCounts(
            Integer type, Instant from, Instant to) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/safety-records/weekly-counts");
        appendParam(url, "type", type);
        appendParam(url, "from", from);
        appendParam(url, "to", to);
        log.debug("AiplatformClient.getSafetyRecordWeeklyCounts: {}", url);
        try {
            ApiResponse<List<AiplatformSafetyRecordWeeklyCountWireResponse>> resp =
                    openApiClient.get(url.toString(), SAFETY_RECORD_WEEKLY_COUNT_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    // ---------- 账户运营域（issue #144，父 spec #137 阶段 7——provider aiplatform #535 计费⑤／ADR-0047）----------

    /**
     * 赠送（透传 aiplatform，用户路径动账写口，issue #162）——入账＋流水＋动作留痕三行同事务；
     * 北向 {@code POST /api/admin/aiplatform/users/{accountId}/billing/grant} 的用户路径
     * {@code accountId} 映射为平台命令体的 {@code accountId} 单目标（{@code projectId} 恒 null）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/billing/grant}（#535）：请求体
     * {@code {accountId, projectId, amountFen, note}} 逐字镜像 {@code GrantCommand}，返回
     * {@code ApiResponse<BackofficeActionView>}（动作回执六件）。操作者身份经框架
     * {@code OpenApiClient} 自动带 {@code X-User-Id/X-User-Name} 头（平台 #754 起缺任一 400
     * BILL_028，由 provider 裁决原样透传）。金额缺省/非正 400 BILL_002（数字业务码 8002）、
     * 备注超 500 字 400 BILL_006（8006）——均原样透传。</p>
     *
     * @param command 赠送命令体（由应用层从北向命令映射而来——null 肢保真直通，合法性归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 BILL_001/002/006 等，不做映射）
     */
    public AiplatformBillingActionWireResponse grant(AiplatformBillingGrantWireRequest command) {
        String url = baseUrl + "/api/backoffice/billing/grant";
        log.debug("AiplatformClient.grant: {}", url);
        try {
            ApiResponse<AiplatformBillingActionWireResponse> resp =
                    openApiClient.post(url, command, BILLING_ACTION_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 手动充值录入（透传 aiplatform，用户路径动账写口，issue #162）——对公转账的仿凭证核验留痕：
     * 实到金额/到账时间/依据三字段必填（任一缺失即拒 400 BILL_021、零副作用——必填即拒单一口径），
     * 核验字段随动作明细（detail JSONB）落痕；北向用户路径 {@code accountId} 映射为平台命令体
     * {@code accountId} 单目标（{@code projectId} 恒 null）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/billing/manual-topups}（#535）：请求体
     * {@code {accountId, projectId, receivedAmountFen, receivedAt, evidence, note}} 逐字镜像
     * {@code ManualTopupCommand}（receivedAt Instant 出站 ISO-8601 UTC 带 Z），返回
     * {@code ApiResponse<BackofficeActionView>}（动作回执六件）。操作者经框架自动带
     * {@code X-User-Id/X-User-Name} 头（平台 #754 起缺任一 400 BILL_028）。凭证字段不完整 400
     * BILL_021（数字业务码 8021）、实到金额显式非正 400 BILL_002（8002）、备注超 500 字 400
     * BILL_006（8006）——均原样透传。</p>
     *
     * @param command 手动充值命令体（由应用层从北向命令映射而来——null 肢保真直通，合法性归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 BILL_001/002/006/021 等，不做映射）
     */
    public AiplatformBillingActionWireResponse recordManualTopup(AiplatformBillingManualTopupWireRequest command) {
        String url = baseUrl + "/api/backoffice/billing/manual-topups";
        log.debug("AiplatformClient.recordManualTopup: {}", url);
        try {
            ApiResponse<AiplatformBillingActionWireResponse> resp =
                    openApiClient.post(url, command, BILLING_ACTION_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 余额调整（透传 aiplatform，用户路径动账写口，issue #162）——平台故障退款返还与运营纠错的
     * 同载体：目标池必须已存在（从未入账 404 BILL_022——调整不是入账，先走入账）；调整额非零带
     * 符号（正＝补入/返还、负＝追回），原因必填。池变动＋流水调整行＋动作留痕三行同事务。北向
     * 用户路径 {@code accountId} 映射为平台命令体 {@code accountId} 单目标（{@code projectId}
     * 恒 null）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/billing/adjustments}（#535）：请求体
     * {@code {accountId, projectId, delta, reason}} 逐字镜像 {@code BalanceAdjustCommand}，返回
     * {@code ApiResponse<BackofficeActionView>}（动作回执六件）。操作者经框架自动带
     * {@code X-User-Id/X-User-Name} 头（平台 #754 起缺任一 400 BILL_028）。池不存在 404
     * BILL_022（8022）、调整额缺省/0 400 BILL_003（8003）、原因缺失 400 BILL_005（8005）、原因
     * 超 500 字 400 BILL_006（8006）——均原样透传。</p>
     *
     * @param command 余额调整命令体（由应用层从北向命令映射而来——null 肢保真直通，合法性归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 BILL_001/003/005/006、404 BILL_022 等，不做映射）
     */
    public AiplatformBillingActionWireResponse adjustBalance(AiplatformBillingBalanceAdjustWireRequest command) {
        String url = baseUrl + "/api/backoffice/billing/adjustments";
        log.debug("AiplatformClient.adjustBalance: {}", url);
        try {
            ApiResponse<AiplatformBillingActionWireResponse> resp =
                    openApiClient.post(url, command, BILLING_ACTION_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 扣减源调整（透传 aiplatform，账户运营域写口）——用户选错池的后台救济通道：覆盖既有选定＋
     * 操作者留痕（计费态行源列＋动作行旧/新源快照）。源调整<strong>不动账</strong>：回执里流水/池/
     * 余额三件 null。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/billing/projects/{projectId}/deduction-source}
     * （#535）：请求体 {@code {source, accountId}} 逐字镜像 {@code ReselectSourceCommand}（source
     * Integer code 1=账户余额 2=项目余额），返回 {@code ApiResponse<BackofficeActionView>}。
     * {@code projectId} Long 路径参数直接拼入 URL（admin 不预检）。操作者经框架自动带
     * {@code X-User-Id/X-User-Name} 头（平台 #754 起缺任一 400 BILL_028）。源码缺失/未知 400 BILL_024
     * （数字业务码 8024）、选账户余额缺账户定格（所选账户 id）400 BILL_009（8009）——均原样透传。</p>
     *
     * @param projectId 项目寻址（admin 不预检）
     * @param command   扣减源调整命令体（由应用层从北向命令映射而来，合法性归 provider 写用例）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 BILL_009/024 等，不做映射）
     */
    public AiplatformBillingActionWireResponse reselectDeductionSource(
            Long projectId, AiplatformBillingReselectSourceWireRequest command) {
        String url = baseUrl + "/api/backoffice/billing/projects/" + projectId + "/deduction-source";
        log.debug("AiplatformClient.reselectDeductionSource: {}", url);
        try {
            ApiResponse<AiplatformBillingActionWireResponse> resp =
                    openApiClient.post(url, command, BILLING_ACTION_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 计费运营参数调整（透传 aiplatform，账户运营域写口）——全局折算率等计费运营参数的值调整：
     * 参数行 UPDATE 自带操作者留痕（bil_params 非 append-only——参数非流水）；调整只影响此后结算
     * （扣减行带快照不漂移）。
     *
     * <p>对接 aiplatform {@code POST /api/backoffice/billing/params/{paramKey}}（#535）：请求体
     * {@code {value}} 逐字镜像 {@code AdjustParamCommand}（value BigDecimal 出站 JSON 明文小数——
     * WRITE_BIGDECIMAL_AS_PLAIN），返回 {@code ApiResponse<Void>}（data null——信封即回执，无回读面；
     * 同模型配置删除口形制）。{@code paramKey} 字符串路径参数原样出站（admin 不预校验）。操作者
     * 经框架自动带 {@code X-User-Id/X-User-Name} 头（平台 #754 起缺任一 400 BILL_028）。键不存在 404
     * BILL_015（数字业务码 8015）、值非正 400 BILL_016（8016）——均原样透传。</p>
     *
     * @param paramKey 参数自然键（admin 不预检——未知键由 provider 判 404 BILL_015）
     * @param command  调参命令体（由应用层从北向命令映射而来，合法性归 provider 聚合守卫）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 BILL_015、400 BILL_016 等，不做映射）
     */
    public void adjustParam(String paramKey, AiplatformBillingAdjustParamWireRequest command) {
        String url = baseUrl + "/api/backoffice/billing/params/" + encode(paramKey);
        log.debug("AiplatformClient.adjustParam: {}", url);
        try {
            openApiClient.post(url, command, BILLING_VOID_TYPEREF);
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    // ---------- 平台用户域（#745/#750/#751，issue #162——用户读面与名下流水/操作记录）----------

    /**
     * 平台账号清单（透传 aiplatform，平台用户域读口）——仅列平台账号（idn_accounts），不含访客；
     * 新账号在前（TSID 倒序，provider 定死）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/accounts}（#745）：返回
     * {@code ApiResponse<PageResponse<BackofficeAccountSummaryResponse>>}。keyword 可选，匹配显示名
     * 或任一登录标识（包含匹配、大小写不敏感；空白/缺省＝全量——null 肢不出站）；page 1-based
     * 直传零换算，provider clamp（page≥1、size∈[1,100] 默认 20）行为透传、本客户端不重复夹取。</p>
     *
     * @param keyword 关键词（可空）
     * @param page    页码，<strong>1-based</strong>（北向原样直传）
     * @param size    每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public PageResponse<AiplatformUserSummaryWireResponse> listAccounts(String keyword, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/accounts?page=").append(page)
                .append("&size=").append(size);
        appendParam(url, "keyword", keyword);
        log.debug("AiplatformClient.listAccounts: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformUserSummaryWireResponse>> resp =
                    openApiClient.get(url.toString(), ACCOUNT_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 平台账号详情（透传 aiplatform，按稳定寻址键 accountId）——清单字段全量＋进行中/已归档项目数；
     * accountId 不存在或非数值 404 IDN_004（数字业务码 6004）原样透传。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/accounts/{accountId}}（#745）：返回
     * {@code ApiResponse<BackofficeAccountDetailResponse>}。</p>
     *
     * @param accountId 账号标识（TSID 十进制字符串，原样编码拼入路径——非数值由 provider 判 404 IDN_004）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 IDN_004 等，不做映射）
     */
    public AiplatformUserDetailWireResponse getAccount(String accountId) {
        String url = baseUrl + "/api/backoffice/accounts/" + encode(accountId);
        log.debug("AiplatformClient.getAccount: {}", url);
        try {
            ApiResponse<AiplatformUserDetailWireResponse> resp =
                    openApiClient.get(url, ACCOUNT_DETAIL_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 按归属账号查项目清单（透传 aiplatform，供平台用户详情「名下项目」组合端点）——出站
     * {@code GET /api/backoffice/projects?ownerAccountId=}，精确筛选；查无/非数值返回空清单 200。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/projects}（#159/#744 归属人四字段）：返回
     * {@code ApiResponse<PageResponse<BackofficeProjectSummaryResponse>>}；page 1-based 直传。</p>
     *
     * @param ownerAccountId 归属账号 id（精确；原样出站）
     * @param page           页码，<strong>1-based</strong>
     * @param size           每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public PageResponse<AiplatformProjectSummaryWireResponse> listProjectsByOwner(
            String ownerAccountId, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/projects?page=").append(page)
                .append("&size=").append(size);
        appendParam(url, "ownerAccountId", ownerAccountId);
        log.debug("AiplatformClient.listProjectsByOwner: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformProjectSummaryWireResponse>> resp =
                    openApiClient.get(url.toString(), PROJECT_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 按账户查流水清单（透传 aiplatform，用户路径流水读口）——该账户池全部流水（含为项目扣减的行），
     * 新在前（id 倒序，provider 定死）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/billing/entries?accountId=}（#750）：返回
     * {@code ApiResponse<PageResponse<BackofficeBillingEntryResponse>>}。非数值/查无过滤值＝空页
     * 200（provider 裁决）；page 1-based 直传。</p>
     *
     * @param accountId 账户 id（原样出站为 accountId 查询参数）
     * @param page      页码，<strong>1-based</strong>
     * @param size      每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public PageResponse<AiplatformBillingEntryWireResponse> listBillingEntriesByAccount(
            String accountId, int page, int size) {
        return listBillingEntries(null, accountId, null, null, page, size);
    }

    /**
     * 按账户查运营操作记录清单（透传 aiplatform，用户路径操作记录读口）——动作账户锚精确，新在前
     * （id 倒序，provider 定死）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/billing/actions?accountId=}（#751）：返回
     * {@code ApiResponse<PageResponse<BackofficeBillingActionResponse>>}。非数值/查无过滤值＝空页
     * 200（provider 裁决）；page 1-based 直传。</p>
     *
     * @param accountId 账户 id（原样出站为 accountId 查询参数）
     * @param page      页码，<strong>1-based</strong>
     * @param size      每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public PageResponse<AiplatformBillingActionRecordWireResponse> listBillingActionsByAccount(
            String accountId, int page, int size) {
        return listBillingActions(null, accountId, null, page, size);
    }

    // ---------- 余额与流水域读口（父 spec #160 第 6 节「余额与流水」，issue #163——镜像 aiplatform #750/#751）----------

    /**
     * 余额池清单（透传 aiplatform，余额与流水域读口）——全平台余额池总览，新在前（id 倒序，
     * provider 定死）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/billing/pools}（#750）：返回
     * {@code ApiResponse<PageResponse<BackofficeBillingPoolResponse>>}。可选筛选：kind（Integer code：
     * 1=账户池 2=项目池；非法码 400 原样透传）、keyword（账户池按所属账号显示名或任一登录标识、
     * 项目池按项目名包含匹配，大小写不敏感，空白视同不筛）。null 过滤肢不出站；page 1-based 直传。</p>
     *
     * @param kind    池种类码（1=账户池 2=项目池；可空）
     * @param keyword 关键词（可空）
     * @param page    页码，<strong>1-based</strong>
     * @param size    每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public PageResponse<AiplatformBillingPoolWireResponse> listBillingPools(
            Integer kind, String keyword, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/billing/pools?page=").append(page)
                .append("&size=").append(size);
        appendParam(url, "kind", kind);
        appendParam(url, "keyword", keyword);
        log.debug("AiplatformClient.listBillingPools: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformBillingPoolWireResponse>> resp =
                    openApiClient.get(url.toString(), BILLING_POOL_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 流水清单（透传 aiplatform，余额与流水域读口）——全平台流水对账面，新在前（id 倒序，
     * provider 定死）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/billing/entries}（#750）：返回
     * {@code ApiResponse<PageResponse<BackofficeBillingEntryResponse>>}。可选筛选可组合：poolId／
     * accountId（该账户池全部流水，含为项目扣减的行）／projectId（项目 id 等于该项目的流水）／
     * kind（Integer code：1=入账 2=扣减 3=调整；非法码 400 原样透传）。非数值/查无过滤值＝空页 200；
     * null 过滤肢不出站；page 1-based 直传。</p>
     *
     * @param poolId    池 id（可空）
     * @param accountId 账户 id（可空）
     * @param projectId 项目 id（可空）
     * @param kind      行种类码（1=入账 2=扣减 3=调整；可空）
     * @param page      页码，<strong>1-based</strong>
     * @param size      每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public PageResponse<AiplatformBillingEntryWireResponse> listBillingEntries(
            String poolId, String accountId, String projectId, Integer kind, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/billing/entries?page=").append(page)
                .append("&size=").append(size);
        appendParam(url, "poolId", poolId);
        appendParam(url, "accountId", accountId);
        appendParam(url, "projectId", projectId);
        appendParam(url, "kind", kind);
        log.debug("AiplatformClient.listBillingEntries: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformBillingEntryWireResponse>> resp =
                    openApiClient.get(url.toString(), BILLING_ENTRY_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 运营操作记录清单（透传 aiplatform，余额与流水域读口）——全平台后台运营动作留痕清单，
     * 新在前（id 倒序，provider 定死）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/billing/actions}（#751）：返回
     * {@code ApiResponse<PageResponse<BackofficeBillingActionResponse>>}。可选筛选可组合：
     * actionType（Integer code：1=赠送 2=手动充值 3=余额调整 4=扣减源调整；非法码 400 原样透传）、
     * accountId、projectId（非数值/查无＝空页 200）。null 过滤肢不出站；page 1-based 直传。</p>
     *
     * @param actionType 动作种类码（1=赠送 2=手动充值 3=余额调整 4=扣减源调整；可空）
     * @param accountId  账户 id（可空）
     * @param projectId  项目 id（可空）
     * @param page       页码，<strong>1-based</strong>
     * @param size       每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public PageResponse<AiplatformBillingActionRecordWireResponse> listBillingActions(
            Integer actionType, String accountId, String projectId, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/billing/actions?page=").append(page)
                .append("&size=").append(size);
        appendParam(url, "actionType", actionType);
        appendParam(url, "accountId", accountId);
        appendParam(url, "projectId", projectId);
        log.debug("AiplatformClient.listBillingActions: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformBillingActionRecordWireResponse>> resp =
                    openApiClient.get(url.toString(), BILLING_ACTION_RECORD_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 计费参数清单（透传 aiplatform，余额与流水域读口）——全量计费运营参数现值行，不分页
     * （data 直接是数组），按 paramKey 升序（provider 定死）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/billing/params}（#751）：返回
     * {@code ApiResponse<List<BackofficeBillingParamResponse>>}。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（不做映射）
     */
    public List<AiplatformBillingParamWireResponse> listBillingParams() {
        String url = baseUrl + "/api/backoffice/billing/params";
        log.debug("AiplatformClient.listBillingParams: {}", url);
        try {
            ApiResponse<List<AiplatformBillingParamWireResponse>> resp =
                    openApiClient.get(url, BILLING_PARAM_LIST_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 项目余额与扣减源只读（透传 aiplatform，余额与流水域读口）——项目余额池（从未入池 null）、
     * 扣减源与定格账户、选定时间、翻转时间与付费状态。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/projects/{projectId}/billing}（#750）：返回
     * {@code ApiResponse<BackofficeProjectBillingResponse>}。{@code projectId} 字符串路径参数原样
     * 编码拼入（admin 不预检——项目不存在或畸形 id 由 provider 判 404 PRJ_001）。</p>
     *
     * @param projectId 项目 id（TSID 十进制字符串；非数值/查无 404 PRJ_001 由 provider 裁决）
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（404 PRJ_001 等，不做映射）
     */
    public AiplatformProjectBillingWireResponse getProjectBilling(String projectId) {
        String url = baseUrl + "/api/backoffice/projects/" + encode(projectId) + "/billing";
        log.debug("AiplatformClient.getProjectBilling: {}", url);
        try {
            ApiResponse<AiplatformProjectBillingWireResponse> resp =
                    openApiClient.get(url, PROJECT_BILLING_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 飞轮三个数统计（透传 aiplatform，飞轮域唯一读口）——只看趋势、不打分不设目标：每个项目
     * 一行（修改轮数＝用户面版本 v2、v3……条数／没做对轮数——同一轮多条只算一轮／命中次数／
     * 最近命中时间——从未命中 null／是否有命中——检索成功但 0 条与降级都算无命中）＋ summary
     * 有命中／无命中两组项目数与两组平均（全量项目口径，不随分页变化；组内零项目平均值为 0）。
     * 没有版本或没有提炼记录的项目返回 0；空数据返回零值，不报错。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/flywheel-stats}（#643）：返回
     * {@code ApiResponse<BackofficeFlywheelStatsResponse>}——自定义分页对象（非 cartisan
     * PageResponse，多 summary 段；total 为 primitive long——cartisan-web 对 Long/long 均注册
     * ToStringSerializer，JSON string 出口）。行序服务端
     * 定死＝项目 id 倒序（sort 参数不镜像——排序不开放）；page 1-based 直传零换算，provider
     * clamp（page≥1、size∈[1,100] 默认 20）行为透传、本客户端不重复夹取。只读不写表。</p>
     *
     * @param keyword 项目名包含匹配关键字（null 不出站——#755 平台最终契约，issue #165）
     * @param page    页码，<strong>1-based</strong>（北向原样直传）
     * @param size    每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 框架信封等，不做映射）
     */
    public AiplatformFlywheelStatsWireResponse getFlywheelStats(String keyword, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/flywheel-stats?page=").append(page)
                .append("&size=").append(size);
        // #755 平台最终契约：keyword 项目名包含匹配（null 不出站；total/summary 按筛选后项目口径；issue #165）
        appendParam(url, "keyword", keyword);
        log.debug("AiplatformClient.getFlywheelStats: {}", url.toString());
        try {
            ApiResponse<AiplatformFlywheelStatsWireResponse> resp =
                    openApiClient.get(url.toString(), FLYWHEEL_STATS_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 分页查询命中留痕清单（透传 aiplatform，知识观测域读口）——主智能体开场检索留痕：每次
     * 检索一条（项目／时间／命中条目〔类别、来源项目展示名、标题、片段〕／是否降级），检索
     * 成功但 0 条也记（hits 空、degraded=false）——「真没有」与「服务挂了」（degraded=true）
     * 可区分。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/knowledge-retrievals}（#639）：返回
     * {@code ApiResponse<PageResponse<BackofficeKnowledgeRetrievalResponse>>}（page 1-based、
     * total JSON string——cartisan-web 全局 Long→ToStringSerializer）。两过滤维度可组合、均可
     * 缺省（缺省＝全量；null 肢不出站）：projectId 精确（查无＝空清单 200）＋ from/to 检索
     * 时间<strong>闭区间</strong>（含两端，Instant 出站 {@code Instant.toString()}——ISO-8601
     * UTC 带 Z，provider {@code @RequestParam Instant} 同形解析）。排序服务端定死＝检索时间
     * 倒序（id 倒序稳定——sort 参数不镜像）；page 1-based 直传零换算，provider clamp
     * （page≥1、size∈[1,100] 默认 20）行为透传、本客户端不重复夹取。只读不写表。</p>
     *
     * @param filter wire 层过滤参数（由应用层从 {@code AiplatformKnowledgeRetrievalQuery} 映射而来）
     * @param page   页码，<strong>1-based</strong>（北向原样直传）
     * @param size   每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 框架信封等，不做映射）
     */
    public PageResponse<AiplatformKnowledgeRetrievalWireResponse> listKnowledgeRetrievals(
            AiplatformKnowledgeRetrievalListWireRequest filter, int page, int size) {
        StringBuilder url = new StringBuilder(baseUrl)
                .append("/api/backoffice/knowledge-retrievals?page=").append(page)
                .append("&size=").append(size);
        appendParam(url, "projectId", filter.projectId());
        appendParam(url, "from", filter.from());
        appendParam(url, "to", filter.to());
        log.debug("AiplatformClient.listKnowledgeRetrievals: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformKnowledgeRetrievalWireResponse>> resp =
                    openApiClient.get(url.toString(), KNOWLEDGE_RETRIEVAL_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 向量服务健康探活（透传 aiplatform，知识观测域读口，当次结果）——探活本机向量小服务
     * （走服务已有健康路径、短超时），返回 available 可用／不可用、checkedAt 检查时间、
     * elapsedMs 耗时（primitive long——cartisan-web 对 Long/long 均注册 ToStringSerializer，
     * JSON string 出口）。探活失败只报不可用
     * （available=false 照常 200），不影响检索或入库。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/knowledge-health}（#639）：返回
     * {@code ApiResponse<BackofficeVectorHealthResponse>}；无查询参数。只读。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 框架信封等，不做映射）
     */
    public AiplatformVectorHealthWireResponse getVectorHealth() {
        String url = baseUrl + "/api/backoffice/knowledge-health";
        log.debug("AiplatformClient.getVectorHealth: {}", url);
        try {
            ApiResponse<AiplatformVectorHealthWireResponse> resp =
                    openApiClient.get(url, VECTOR_HEALTH_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 按项目列出每场记录（透传 aiplatform，生成过程统计域读口）——该项目每场生成/迭代的终态
     * 记录（#677）：工作总结（kind=5）与失败留账（kind=8）两类，最新在前；行内 stats 为每场
     * 统计载荷原样（#682/#683 后含错误类别三键、runType、platformVersion；#677 之前的老档
     * 无 stats 为 null 不伪装）。projectId 不解释存在性：无记录/查无此号返回空清单 200（同
     * 成本下钻口径）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/run-records/projects/{projectId}}：返回
     * {@code ApiResponse<PageResponse<BackofficeRunRecordResponse>>}（page 1-based、total JSON
     * string——cartisan-web 全局 Long→ToStringSerializer）。行序服务端定死＝id 倒序（最新在
     * 前）；page 1-based 直传零换算，provider clamp（page≥1、size∈[1,100] 缺省 20）行为透传、
     * 本客户端不重复夹取。只读不写表。</p>
     *
     * @param projectId 项目 id（不解释存在性——查无＝空清单 200）
     * @param page      页码，<strong>1-based</strong>（北向原样直传）
     * @param size      每页大小
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 框架信封等，不做映射）
     */
    public PageResponse<AiplatformRunRecordWireResponse> listRunRecords(long projectId, int page, int size) {
        String url = baseUrl + "/api/backoffice/run-records/projects/" + encode(String.valueOf(projectId))
                + "?page=" + page + "&size=" + size;
        log.debug("AiplatformClient.listRunRecords: {}", url);
        try {
            ApiResponse<PageResponse<AiplatformRunRecordWireResponse>> resp =
                    openApiClient.get(url, RUN_RECORD_PAGE_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 按日汇总（透传 aiplatform，生成过程统计域读口）——窗口内全部项目的终态记录按服务器
     * 本地日期分组（#677）：场数/各结束方式场数/总用时/总费用（币种分桶直读不折算）。
     * 无场次的日期不出现（用量驱动，不伪装 0）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/run-records/daily}：返回
     * {@code ApiResponse<BackofficeRunDailySummaryResponse>}。from/to 为 yyyy-MM-dd 闭区间、
     * 均可缺省（缺省解析归 provider：to 缺省＝今天、from 缺省＝to 往前 6 天——null 肢不出站）；
     * runType（generate 首建含「接着做」续场／fix 迭代）与 version（平台版本戳精确匹配）
     * 可选——筛选键取自 stats，不携该键的场只在未筛选时进汇总（provider 裁决）。只读不写表。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 框架信封等，不做映射）
     */
    public AiplatformRunDailySummaryWireResponse getRunDailySummary(
            LocalDate from, LocalDate to, String runType, String version) {
        StringBuilder url = new StringBuilder(baseUrl).append("/api/backoffice/run-records/daily");
        appendParam(url, "from", from);
        appendParam(url, "to", to);
        appendParam(url, "runType", runType);
        appendParam(url, "version", version);
        log.debug("AiplatformClient.getRunDailySummary: {}", url);
        try {
            ApiResponse<AiplatformRunDailySummaryWireResponse> resp =
                    openApiClient.get(url.toString(), RUN_DAILY_SUMMARY_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 错误类别聚合（透传 aiplatform，生成过程统计域读口）——窗口内跨项目按错误类别归总
     * （#682 第一期——错误在记录时已归成稳定类别码随每场 stats 落库，本面只归总不分类）：
     * 行＝类别码（总次数降序），每行总次数/涉及项目数/恢复次数/白烧时间近似/按项目分布；
     * 另携未归类排前原始文案（前 10）。老档（无 stats 或无类别键）不进本面（如实跳过）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/run-records/errors}：返回
     * {@code ApiResponse<BackofficeErrorSummaryResponse>}。from/to 为 yyyy-MM-dd 闭区间、均可
     * 缺省（缺省解析归 provider）；projectId 可选（弱引用——无记录＝空 rows 200）；runKind
     * 可选（记录种类编码：5=工作总结 8=失败留账——与逐场列表行内 kind 同值）；runType/version
     * 可选（#683——筛选键取自 stats）。null 肢不出站。只读不写表。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 框架信封等，不做映射）
     */
    public AiplatformErrorSummaryWireResponse getRunErrorSummary(
            LocalDate from, LocalDate to, Long projectId, Integer runKind,
            String runType, String version) {
        StringBuilder url = new StringBuilder(baseUrl).append("/api/backoffice/run-records/errors");
        appendParam(url, "from", from);
        appendParam(url, "to", to);
        appendParam(url, "projectId", projectId);
        appendParam(url, "runKind", runKind);
        appendParam(url, "runType", runType);
        appendParam(url, "version", version);
        log.debug("AiplatformClient.getRunErrorSummary: {}", url);
        try {
            ApiResponse<AiplatformErrorSummaryWireResponse> resp =
                    openApiClient.get(url.toString(), RUN_ERROR_SUMMARY_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 耗时结构聚合（透传 aiplatform，生成过程统计域读口）——窗口内各场 stats.time 的四桶合计
     * 与占比＋命令按动作类型分布＋完成检查交回次数合计（#682 第一期）。老档（无 stats）不进
     * 聚合（不报错不伪装）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/run-records/time-breakdown}：返回
     * {@code ApiResponse<BackofficeTimeBreakdownResponse>}。from/to 为 yyyy-MM-dd 闭区间、均可
     * 缺省（缺省解析归 provider）；runType/version 可选（#683——筛选键取自 stats）。null 肢
     * 不出站。只读不写表。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 框架信封等，不做映射）
     */
    public AiplatformTimeBreakdownWireResponse getRunTimeBreakdown(
            LocalDate from, LocalDate to, String runType, String version) {
        StringBuilder url = new StringBuilder(baseUrl).append("/api/backoffice/run-records/time-breakdown");
        appendParam(url, "from", from);
        appendParam(url, "to", to);
        appendParam(url, "runType", runType);
        appendParam(url, "version", version);
        log.debug("AiplatformClient.getRunTimeBreakdown: {}", url);
        try {
            ApiResponse<AiplatformTimeBreakdownWireResponse> resp =
                    openApiClient.get(url.toString(), RUN_TIME_BREAKDOWN_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 时长与费用分位数（透传 aiplatform，生成过程统计域读口）——窗口内各场 stats.durationMs
     * 与 stats.cost 的中位数＋90 分位（#683 第二期，最近秩法——升序取第 ceil(p×n) 个、1 基；
     * 不取平均：同类活波动大、均值会骗人）；费用按币种各算（原值直读不折算）。无 stats 老档
     * 不进窗口（不报错不伪装）。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/run-records/distributions}：返回
     * {@code ApiResponse<BackofficeDistributionResponse>}。from/to 为 yyyy-MM-dd 闭区间、均可
     * 缺省（缺省解析归 provider）；runType/version 可选（#683——筛选键取自 stats，不携该键
     * 的场只在未筛选时进窗口）。null 肢不出站。只读不写表。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 框架信封等，不做映射）
     */
    public AiplatformDistributionWireResponse getRunDistributions(
            LocalDate from, LocalDate to, String runType, String version) {
        StringBuilder url = new StringBuilder(baseUrl).append("/api/backoffice/run-records/distributions");
        appendParam(url, "from", from);
        appendParam(url, "to", to);
        appendParam(url, "runType", runType);
        appendParam(url, "version", version);
        log.debug("AiplatformClient.getRunDistributions: {}", url);
        try {
            ApiResponse<AiplatformDistributionWireResponse> resp =
                    openApiClient.get(url.toString(), RUN_DISTRIBUTION_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 失控苗头触发率（透传 aiplatform，生成过程统计域读口）——窗口内三个苗头信号各携
     * triggered/runs/rate（#683 第二期：repeatReminders 重复提醒＞0／errorStreak 最长连错
     * ＞3／todoStuck 清单单项进行中超 30 分钟；分母 0＝rate null 不伪装 0）——失控防护
     * 松紧调节的依据。
     *
     * <p>对接 aiplatform {@code GET /api/backoffice/run-records/signals}：返回
     * {@code ApiResponse<BackofficeSignalsResponse>}。from/to 为 yyyy-MM-dd 闭区间、均可缺省
     * （缺省解析归 provider）；runType/version 可选（#683——筛选键取自 stats）。null 肢
     * 不出站。只读不写表。</p>
     *
     * @throws AiplatformUpstreamException aiplatform 错误信封透传（400 框架信封等，不做映射）
     */
    public AiplatformSignalsWireResponse getRunSignals(
            LocalDate from, LocalDate to, String runType, String version) {
        StringBuilder url = new StringBuilder(baseUrl).append("/api/backoffice/run-records/signals");
        appendParam(url, "from", from);
        appendParam(url, "to", to);
        appendParam(url, "runType", runType);
        appendParam(url, "version", version);
        log.debug("AiplatformClient.getRunSignals: {}", url);
        try {
            ApiResponse<AiplatformSignalsWireResponse> resp =
                    openApiClient.get(url.toString(), RUN_SIGNALS_TYPEREF);
            return resp.data();
        } catch (OpenApiClientException e) {
            throw AiplatformUpstreamException.from(e);
        }
    }

    /**
     * 成本域四读口共用的时间窗拼接：{@code from}/{@code to} 半开 [from, to)。纯委托
     * {@link #appendParam}——Instant 取其默认分支 {@code Instant.toString()}（ISO_INSTANT：
     * 秒恒在场、UTC 带 Z），null 统一省略；总览/unpriced/单项目下钻无既有查询参数（首参前缀
     * {@code ?}）、项目成本清单在 page/size 之后（前缀 {@code &}），分隔符由 appendParam 裁决。
     */
    private static void appendWindow(StringBuilder url, AiplatformCostWindowWireRequest window) {
        appendParam(url, "from", window.from());
        appendParam(url, "to", window.to());
    }

    private static void appendParam(StringBuilder url, String name, Object value) {
        if (value != null) {
            // 首个查询参数前缀 ?、后续前缀 &（各域清单端点 page/size 恒在先，成本域时间窗可在首）
            url.append(url.indexOf("?") < 0 ? '?' : '&');
            if (value instanceof LocalDateTime time) {
                url.append(name).append('=').append(encode(time.format(ISO_SECONDS)));
            } else {
                url.append(name).append('=').append(encode(value.toString()));
            }
        }
    }

    private static String encode(String value) {
        // 与 PaymentClient / AccountClient 一致：简单 URL 编码，避免特殊字符问题（OIDC sub 可含 | 等）；
        // 编码后值与 provider 签名侧（request.getQueryString() raw 值）同形入签
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8);
    }
}
