package com.semgravio.admin.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.http.HttpHeaders;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import com.semgravio.admin.aiplatform.application.AiplatformAgentConfigAppService;
import com.semgravio.admin.aiplatform.application.AiplatformAgentToolAppService;
import com.semgravio.admin.aiplatform.application.AiplatformBillingAppService;
import com.semgravio.admin.aiplatform.application.AiplatformContractAppService;
import com.semgravio.admin.aiplatform.application.AiplatformCostAppService;
import com.semgravio.admin.aiplatform.application.AiplatformFlywheelAppService;
import com.semgravio.admin.aiplatform.application.AiplatformKnowledgeAppService;
import com.semgravio.admin.aiplatform.application.AiplatformRunRecordAppService;
import com.semgravio.admin.aiplatform.application.AiplatformSedimentDraftAppService;
import com.semgravio.admin.aiplatform.application.AiplatformSafetyRecordAppService;
import com.semgravio.admin.aiplatform.application.AiplatformMaterialAppService;
import com.semgravio.admin.aiplatform.application.AiplatformProviderAccountAppService;
import com.semgravio.admin.aiplatform.application.AiplatformModelConfigAppService;
import com.semgravio.admin.aiplatform.application.AiplatformModelConfigCandidateAppService;
import com.semgravio.admin.aiplatform.application.AiplatformCapabilityConfigAppService;
import com.semgravio.admin.aiplatform.application.AiplatformOrderAppService;
import com.semgravio.admin.aiplatform.application.AiplatformPaymentAppService;
import com.semgravio.admin.aiplatform.application.AiplatformProductionAppService;
import com.semgravio.admin.aiplatform.application.AiplatformPriceEntryAppService;
import com.semgravio.admin.aiplatform.application.AiplatformProjectAppService;
import com.semgravio.admin.aiplatform.application.AiplatformResourceAppService;
import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.AiplatformWorkbenchAppService;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountBalanceAlertsResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkbenchOverviewResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformResourceOverviewWireResponse;
import com.semgravio.admin.aiplatform.application.AiplatformUserAppService;
import com.semgravio.admin.aiplatform.application.AiplatformWorkspaceAppService;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformAgentConfigUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformAgentToolToggleCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingAdjustParamCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingBalanceAdjustCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingGrantCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingManualTopupCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingReselectSourceCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformContractActionCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformEdgeModelUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformKeepRunningToggleCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountBalanceAlertSettingsCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountBalanceThresholdCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigCandidateCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigCandidateUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformCapabilityCandidateCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformCapabilityCandidateUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformPaymentNodesCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformPaymentRejectCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProductionActionCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProductionSupplementCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProductionUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformPaymentVerifyCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformContractRecordCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformContractSignCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformOrderCancelCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformOrderQuoteCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformOrderScopeCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformPriceEntryRepriceCommand;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformCostQuery;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformContractQuery;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformKnowledgeRetrievalQuery;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformMaterialQuery;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformOrderQuery;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformSedimentDraftQuery;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformPriceEntryQuery;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformProjectQuery;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformWorkspaceQuery;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingActionRecordResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingActionResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingEntryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingParamResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingPoolResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectBillingResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformLoginIdentifierResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUserDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUserSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformContractDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformContractResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformContractSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformCostOverviewResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformFlywheelStatsResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformKnowledgeRetrievalResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformDistributionResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformErrorSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformRunDailySummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformRunRecordResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformSedimentDraftSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformSedimentDraftDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformSafetyRecordWeeklyCountResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformSignalsResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformTimeBreakdownResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformMaterialDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformMaterialSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformOrderResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformOrderSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectCostDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectCostResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUnitPriceEntryRepriceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUnitPriceEntryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUnpricedUsageResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformVectorHealthResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformKeepRunningActionResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkspaceDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkspaceSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentConfigTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentConfigUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentConfigWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentToolSlotWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentToolToggleWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentToolWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingActionRecordWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingActionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingEntryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingAdjustParamWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingBalanceAdjustWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingGrantWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingManualTopupWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingParamWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingPoolWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingReselectSourceWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectBillingWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformLoginIdentifierWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUserDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUserSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCostOverviewWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCostWindowWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformConversationEntryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformEdgeModelConfigWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformEdgeModelUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformFlywheelStatsWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKeepRunningActionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKeepRunningToggleWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKnowledgeRetrievalListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKnowledgeRetrievalWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformRunDailySummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformRunRecordWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSedimentDraftSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSedimentDraftListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSedimentDraftDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSafetyRecordWeeklyCountWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformDistributionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformErrorSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSignalsWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTimeBreakdownWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformMaterialDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformMaterialListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformMaterialSummaryWireResponse;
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
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCreateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCandidateCreateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCandidateTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCandidateUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCandidateWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityCandidateCreateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityCandidateTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityCandidateUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityCandidateWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityConfigWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractActionWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractRecordWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractSignWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractTransitionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPaymentNodeWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPaymentNodesWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPaymentPlanDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPaymentPlanWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPaymentRejectWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPaymentVerificationWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPaymentVerifyWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPaymentVoucherWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPendingPaymentNodeWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProductionActionWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProductionHandoffWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProductionSupplementWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProductionUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderBriefWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderCancelWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderQuoteWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderScopeWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPriceEntryListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPriceEntryRepriceWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTokenUsageWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUnitPriceEntryRepriceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUnitPriceEntryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUnpricedUsageWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformVectorHealthWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPrdWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectCostDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectCostWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectFileContentWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectFilesWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformVersionDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformVersionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformWorkspaceDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformWorkspaceListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformWorkspaceSummaryWireResponse;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import com.cartisan.core.context.RequestContext;
import com.cartisan.openapi.client.BinaryResponse;
import com.cartisan.openapi.client.OpenApiClientException;
import com.cartisan.web.response.PageResponse;

/**
 * aiplatform BFF 集成测试（issue #63 T1 账号首批 + #64 订单读路径 + #65 项目核心读路径 +
 * #66 沙箱观测与四干预动作 + #67 成本四读口 + #68 单价表清单/原子改价/停用 + #69 知识素材
 * 清单/详情/停用⇄启用/删除 + #70 订单写路径报价/改价/取消/重试归档 + #71 项目文件区
 * 文件树/文件内容/文件包 + #104 合同域清单/详情/创建重建 + #105 合同域六态推进写口
 * advance/fail/withdraw/void/sign/record + #106 付款核验域计划详情/节点录入/核验/打回/
 * 凭证二进制 + #107 生产承接域详情/整组更新/推进/需用户补充 + #144 账户运营五写口（命令/回执映射＋
 * 缺头不拦＋错误信封透传）+ #110 供应商账号域通道
 * CRUD/远端清单拉取/留痕 + 智能体配置域——读面 23 件/全量写 8 件/变更留痕 20 件
 * wire→北向逐字段映射＋边缘调用点读/写/留痕 + #145 飞轮三个数/命中留痕/向量健康三读口）——mock {@link AiplatformClient}，
 * 验证 AppService 在 Spring 上下文
 * 中的完整接线（DI、query→wire 映射、wire→response DTO 映射、分页 1-based 透传、二进制载体
 * 保全、下游错误透传不映射）。
 *
 * <p>镜像 {@code AccountBffIntegrationTest} / {@code PaymentBffIntegrationTest}。不模拟安全层
 * （权限在 {@code AiplatformRbacEnforcementIntegrationTest} 覆盖）；不直测 {@link AiplatformClient}
 * （wire 反序列化契约在 {@code AiplatformAccountClientContractTest} /
 * {@code AiplatformOrderClientContractTest} 以真实传输 stub 钉死，方法边界 mock 会绕过
 * 反序列化——已知反例）。</p>
 *
 * <p>mock 数据按 aiplatform 真实响应形状构造（{@code id} 为 String TSID 十进制串、
 * {@code status} Integer code + {@code statusName}、金额 Long 分、时间 ISO）。错误路径断言
 * <strong>透传</strong>（{@link AiplatformUpstreamException} 携带 provider 的 HTTP 状态 +
 * 数字业务码 + message），而非 payment/identity 式的 {@code BaseCodeMessage} 映射
 * （spec #62 定稿：aiplatform 不做映射翻译）。</p>
 *
 * @since 0.1.0
 */
@SpringBootTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AiplatformBffIntegrationTest {

    @Autowired
    private AiplatformOrderAppService orderAppService;

    @Autowired
    private AiplatformProjectAppService projectAppService;

    @Autowired
    private AiplatformWorkspaceAppService workspaceAppService;

    @Autowired
    private AiplatformCostAppService costAppService;

    @Autowired
    private AiplatformPriceEntryAppService priceEntryAppService;

    @Autowired
    private AiplatformMaterialAppService materialAppService;

    @Autowired
    private AiplatformContractAppService contractAppService;

    @Autowired
    private AiplatformPaymentAppService paymentAppService;

    @Autowired
    private AiplatformProductionAppService productionAppService;

    @Autowired
    private AiplatformProviderAccountAppService providerAccountAppService;

    @Autowired
    private AiplatformModelConfigAppService modelConfigAppService;

    @Autowired
    private AiplatformModelConfigCandidateAppService candidateAppService;

    @Autowired
    private AiplatformCapabilityConfigAppService capabilityConfigAppService;

    @Autowired
    private AiplatformBillingAppService billingAppService;

    @Autowired
    private AiplatformUserAppService userAppService;

    @Autowired
    private AiplatformAgentConfigAppService agentConfigAppService;

    @Autowired
    private AiplatformAgentToolAppService agentToolAppService;

    @Autowired
    private AiplatformFlywheelAppService flywheelAppService;

    @Autowired
    private AiplatformKnowledgeAppService knowledgeAppService;

    @Autowired
    private AiplatformRunRecordAppService runRecordAppService;

    @Autowired
    private AiplatformSedimentDraftAppService sedimentDraftAppService;

    @Autowired
    private AiplatformSafetyRecordAppService safetyRecordAppService;

    @Autowired
    private AiplatformWorkbenchAppService workbenchAppService;

    @MockBean
    private AiplatformClient aiplatformClient;

    // ========== 订单清单 · query→wire 映射 + 分页 1-based 透传 ==========

    @Test
    void given_orderQueryAndPage_when_list_then_wireRequestMappedAndPageEchoedFromProvider() {
        when(aiplatformClient.listOrders(any(), eq(3), eq(20))).thenReturn(
                new PageResponse<>(List.of(
                        new AiplatformOrderSummaryWireResponse(
                                "3829492001234567", "3829492007654321", "英语学习助手",
                                "1001", 1, "账号", "文野",
                                3, "已支付", 2, "系统", 1999000L, "CNY",
                                LocalDateTime.of(2026, 9, 10, 14, 20, 0),
                                LocalDateTime.of(2026, 9, 11, 9, 0, 0))), 42, 3, 20));

        PageResponse<AiplatformOrderSummaryResponse> page = orderAppService.list(
                new AiplatformOrderQuery(List.of(1, 5),
                        LocalDateTime.of(2026, 9, 1, 0, 0, 0),
                        LocalDateTime.of(2026, 9, 15, 23, 59, 59),
                        "1001", "3829492001234567", "learn"), 3, 20);

        // 出站参数：北向 query → wire 过滤记录逐字段映射；page 1-based 直传（3→3，无 ±1）
        ArgumentCaptor<AiplatformOrderListWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformOrderListWireRequest.class);
        verify(aiplatformClient).listOrders(wireCaptor.capture(), eq(3), eq(20));
        assertThat(wireCaptor.getValue()).isEqualTo(new AiplatformOrderListWireRequest(
                List.of(1, 5),
                LocalDateTime.of(2026, 9, 1, 0, 0, 0),
                LocalDateTime.of(2026, 9, 15, 23, 59, 59),
                "1001", "3829492001234567", "learn"));

        // 回显取 provider 回报值（含 clamp 后值）——不是北向入参回声；wire → response 逐字段
        assertThat(page.total()).isEqualTo(42L);
        assertThat(page.page()).isEqualTo(3);
        assertThat(page.size()).isEqualTo(20);
        var row = page.items().get(0);
        assertThat(row.id()).isEqualTo("3829492001234567");
        assertThat(row.status()).isEqualTo(3);
        assertThat(row.statusName()).isEqualTo("已支付");
        // 交付物类型字段对（#96；#611 收窄为系统单值）：wire → response 逐字段（Integer code + 中文名）
        assertThat(row.deliverableType()).isEqualTo(2);
        assertThat(row.deliverableTypeName()).isEqualTo("系统");
        assertThat(row.amount()).isEqualTo(1999000L);
        assertThat(row.currency()).isEqualTo("CNY");
        assertThat(row.createdAt()).isEqualTo(LocalDateTime.of(2026, 9, 10, 14, 20, 0));
        // 归属人四字段（#755 平台最终契约，issue #165）：wire → response 逐字段
        assertThat(row.ownerAccountId()).isEqualTo("1001");
        assertThat(row.ownerKind()).isEqualTo(1);
        assertThat(row.ownerKindName()).isEqualTo("账号");
        assertThat(row.ownerDisplayName()).isEqualTo("文野");
    }

    // ========== 订单详情错误 · 透传不映射 ==========

    @Test
    void given_ord001FromDownstream_when_getDetail_then_propagateWithoutMapping() {
        when(aiplatformClient.getOrder("3829499999999999")).thenThrow(
                AiplatformUpstreamException.from(
                        new OpenApiClientException(404, "{\"code\":5001,\"message\":\"订单不存在\",\"data\":null}")));

        assertThatThrownBy(() -> orderAppService.getDetail("3829499999999999"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(5001);
                    assertThat(upstream.getMessage()).isEqualTo("订单不存在");
                });
    }

    // ========== 源码包 · 二进制载体保全 ==========

    @Test
    void given_tarGzFromDownstream_when_getSourcePackage_then_bytesAndRawHeadersPreserved() {
        byte[] tarGz = {(byte) 0x1f, (byte) 0x8b, 0x08, 0x00, (byte) 0xff, 0x41, 0x00};
        HttpHeaders providerHeaders = HttpHeaders.of(Map.of(
                "Content-Type", List.of("application/gzip"),
                "Content-Disposition", List.of("attachment; filename=\"3829492001234567-source.tar.gz\"")),
                (a, b) -> true);
        when(aiplatformClient.downloadSourcePackage("3829492001234567"))
                .thenReturn(new BinaryResponse(200, providerHeaders, tarGz));

        var pkg = orderAppService.getSourcePackage("3829492001234567");

        // 字节逐位保全 + provider 响应头 raw 值透传（application/gzip + attachment 文件名）
        assertThat(pkg.content()).containsExactly(tarGz);
        assertThat(pkg.contentType()).isEqualTo("application/gzip");
        assertThat(pkg.contentDisposition()).isEqualTo("attachment; filename=\"3829492001234567-source.tar.gz\"");
    }

    // ========== 写路径三操作 · 命令映射 + 用户面同构回执映射 ==========

    @Test
    void given_quoteReceipt_when_quote_then_wireCommandMappedAndReceiptMapped() {
        when(aiplatformClient.quoteOrder(eq("3829492001234567"), any())).thenReturn(orderReceiptWire(
                2, "已报价", null, null, null, List.of(
                        new AiplatformOrderWireResponse.PriceEntry(
                                "3829492011111111", 2199000L, "CNY", "含加急费用",
                                LocalDateTime.of(2026, 9, 12, 10, 0, 0)),
                        new AiplatformOrderWireResponse.PriceEntry(
                                "3829492009999999", 1999000L, "CNY", "首次报价",
                                LocalDateTime.of(2026, 9, 11, 9, 0, 0)))));

        AiplatformOrderResponse receipt = orderAppService.quote("3829492001234567",
                new AiplatformOrderQuoteCommand(2199000L, "含加急费用"));

        // 出站参数：北向命令 → wire 命令体逐字段映射（Long 分/null note 原值，不代填）
        ArgumentCaptor<AiplatformOrderQuoteWireRequest> commandCaptor =
                ArgumentCaptor.forClass(AiplatformOrderQuoteWireRequest.class);
        verify(aiplatformClient).quoteOrder(eq("3829492001234567"), commandCaptor.capture());
        assertThat(commandCaptor.getValue())
                .isEqualTo(new AiplatformOrderQuoteWireRequest(2199000L, "含加急费用"));

        // wire → response 逐字段：现值取最新价目行；quotedAt 仍是首次报价时点（改价不刷新）；
        // 价目历史五字段（无操作者留痕——用户面同构回执）
        assertThat(receipt.status()).isEqualTo(2);
        assertThat(receipt.statusName()).isEqualTo("已报价");
        // 交付物类型字段对（#96；#611 收窄为系统单值）：写回执 OrderResponse 同步镜像
        assertThat(receipt.deliverableType()).isEqualTo(2);
        assertThat(receipt.deliverableTypeName()).isEqualTo("系统");
        // 版本引用三肢（#335 双版本＋#629 confirmedVersionNo）＋范围文本三段（#108：provider
        // #335/#336/#629——OrderResponse 21 字段镜像）：新单只冻结 confirmedVersionNo、双版本 null
        assertThat(receipt.confirmedVersionNo()).isEqualTo(4);
        assertThat(receipt.prdVersionNo()).isNull();
        assertThat(receipt.demoVersionNo()).isNull();
        assertThat(receipt.scopeDeliverables()).isEqualTo("交付清单：管理后台＋小程序（含 5 个核心页面）");
        assertThat(receipt.scopeAcceptance()).isEqualTo("验收方式：按 PRD v3 逐项验收");
        assertThat(receipt.scopeTimeline()).isEqualTo("工期口径：4 周（含 1 周联调）");
        assertThat(receipt.amount()).isEqualTo(2199000L);
        assertThat(receipt.note()).isEqualTo("含加急费用");
        assertThat(receipt.quotedAt()).isEqualTo(LocalDateTime.of(2026, 9, 11, 9, 0, 0));
        assertThat(receipt.priceEntries()).hasSize(2);
        assertThat(receipt.priceEntries().get(0).id()).isEqualTo("3829492011111111");
        assertThat(receipt.priceEntries().get(0).amount()).isEqualTo(2199000L);
        assertThat(receipt.priceEntries().get(1).note()).isEqualTo("首次报价");
        assertThat(receipt.cancelledAt()).isNull();
        assertThat(receipt.paidAt()).isNull();
        assertThat(receipt.archivedAt()).isNull();
    }

    @Test
    void given_cancelReceipt_when_cancel_then_wireCommandMappedAndCancelledReceiptMapped() {
        when(aiplatformClient.cancelOrder(eq("3829492001234567"), any())).thenReturn(orderReceiptWire(
                5, "已取消", LocalDateTime.of(2026, 9, 16, 15, 0, 0), null, null, List.of(
                        new AiplatformOrderWireResponse.PriceEntry(
                                "3829492011111111", 2199000L, "CNY", "含加急费用",
                                LocalDateTime.of(2026, 9, 12, 10, 0, 0)))));

        AiplatformOrderResponse receipt = orderAppService.cancel("3829492001234567",
                new AiplatformOrderCancelCommand("重复下单，用户要求取消"));

        // 出站参数：北向命令 → wire 命令体逐字段映射（reason 原值）
        ArgumentCaptor<AiplatformOrderCancelWireRequest> commandCaptor =
                ArgumentCaptor.forClass(AiplatformOrderCancelWireRequest.class);
        verify(aiplatformClient).cancelOrder(eq("3829492001234567"), commandCaptor.capture());
        assertThat(commandCaptor.getValue())
                .isEqualTo(new AiplatformOrderCancelWireRequest("重复下单，用户要求取消"));

        // 已取消终态回执：cancelledAt 落定，报价事实保留
        assertThat(receipt.status()).isEqualTo(5);
        assertThat(receipt.statusName()).isEqualTo("已取消");
        assertThat(receipt.cancelledAt()).isEqualTo(LocalDateTime.of(2026, 9, 16, 15, 0, 0));
        assertThat(receipt.amount()).isEqualTo(2199000L);
        assertThat(receipt.priceEntries()).hasSize(1);
        // 四写口回执共用同一响应记录：下单冻结的 confirmedVersionNo 在取消回执上照携
        assertThat(receipt.confirmedVersionNo()).isEqualTo(4);
    }

    @Test
    void given_archiveReceipt_when_retryArchive_then_archivedReceiptMapped() {
        when(aiplatformClient.retryArchiveOrder("3829492001234567")).thenReturn(orderReceiptWire(
                4, "已归档", null, LocalDateTime.of(2026, 9, 15, 20, 0, 0),
                LocalDateTime.of(2026, 9, 16, 9, 30, 0), List.of()));

        AiplatformOrderResponse receipt = orderAppService.retryArchive("3829492001234567");

        // 已归档终态回执：paidAt/archivedAt 双时点（支付成功在前、补归档在后）；无请求体无命令映射
        assertThat(receipt.status()).isEqualTo(4);
        assertThat(receipt.statusName()).isEqualTo("已归档");
        assertThat(receipt.paidAt()).isEqualTo(LocalDateTime.of(2026, 9, 15, 20, 0, 0));
        assertThat(receipt.archivedAt()).isEqualTo(LocalDateTime.of(2026, 9, 16, 9, 30, 0));
        assertThat(receipt.cancelledAt()).isNull();
        assertThat(receipt.priceEntries()).isEmpty();
        // 归档不动冻结事实：下单冻结的 confirmedVersionNo 在归档回执上照携
        assertThat(receipt.confirmedVersionNo()).isEqualTo(4);
    }

    @Test
    void given_scopeReceipt_when_enterScope_then_wireCommandMappedAndWorkingCopyEchoed() {
        when(aiplatformClient.enterOrderScope(eq("3829492001234567"), any())).thenReturn(orderReceiptWire(
                2, "已报价", null, null, null, List.of(
                        new AiplatformOrderWireResponse.PriceEntry(
                                "3829492011111111", 2199000L, "CNY", "含加急费用",
                                LocalDateTime.of(2026, 9, 12, 10, 0, 0)))));

        AiplatformOrderResponse receipt = orderAppService.enterScope("3829492001234567",
                new AiplatformOrderScopeCommand(
                        "交付清单：管理后台＋小程序（含 5 个核心页面）",
                        "验收方式：按 PRD v3 逐项验收",
                        "工期口径：4 周（含 1 周联调）"));

        // 出站参数：北向命令 → wire 命令体逐字段映射（三段原值——半组/超长归 provider 聚合守卫）
        ArgumentCaptor<AiplatformOrderScopeWireRequest> commandCaptor =
                ArgumentCaptor.forClass(AiplatformOrderScopeWireRequest.class);
        verify(aiplatformClient).enterOrderScope(eq("3829492001234567"), commandCaptor.capture());
        assertThat(commandCaptor.getValue()).isEqualTo(new AiplatformOrderScopeWireRequest(
                "交付清单：管理后台＋小程序（含 5 个核心页面）",
                "验收方式：按 PRD v3 逐项验收",
                "工期口径：4 周（含 1 周联调）"));

        // wire → response：scope 三段＝工作副本现值回显、版本引用照携、报价事实不动（工作副本
        // 录入不改金额/价目行/状态）
        assertThat(receipt.status()).isEqualTo(2);
        assertThat(receipt.scopeDeliverables()).isEqualTo("交付清单：管理后台＋小程序（含 5 个核心页面）");
        assertThat(receipt.scopeAcceptance()).isEqualTo("验收方式：按 PRD v3 逐项验收");
        assertThat(receipt.scopeTimeline()).isEqualTo("工期口径：4 周（含 1 周联调）");
        assertThat(receipt.confirmedVersionNo()).isEqualTo(4);
        assertThat(receipt.amount()).isEqualTo(2199000L);
        assertThat(receipt.priceEntries()).hasSize(1);
    }

    @Test
    void given_ord007FromDownstream_when_quote_then_propagateWithoutMapping() {
        when(aiplatformClient.quoteOrder(eq("3829492001234567"), any())).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":5007,\"message\":\"订单已支付或已终结，无法报价或改价\",\"data\":null}")));

        assertThatThrownBy(() -> orderAppService.quote("3829492001234567",
                new AiplatformOrderQuoteCommand(2199000L, "含加急费用")))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // ORD_007 → HTTP 409 + 数字业务码 5007（域码 5×1000＋7）
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(5007);
                    assertThat(upstream.getMessage()).isEqualTo("订单已支付或已终结，无法报价或改价");
                });
    }

    /**
     * 四写操作共用回执 wire 工厂：按动作后的终态（status/时点组）参数化，固定订单标识、
     * 报价事实（金额/备注取最新价目行、quotedAt 首次报价时点）、版本引用三肢（新单只冻结
     * confirmedVersionNo＝4、双版本引用 #335 为 null）与范围文本三段（#336 工作副本现值）。
     * paidAt/cancelledAt/archivedAt 全参数化——
     * 各终态只落自己的时点（改价/取消单未支付 paidAt=null，归档单双时点俱全）。
     */
    private static AiplatformOrderWireResponse orderReceiptWire(
            Integer status, String statusName,
            LocalDateTime cancelledAt, LocalDateTime paidAt, LocalDateTime archivedAt,
            List<AiplatformOrderWireResponse.PriceEntry> priceEntries) {
        return new AiplatformOrderWireResponse(
                "3829492001234567", "3829492007654321", status, statusName,
                2, "系统", null, null, 4,
                2199000L, "CNY", "含加急费用",
                "交付清单：管理后台＋小程序（含 5 个核心页面）",
                "验收方式：按 PRD v3 逐项验收",
                "工期口径：4 周（含 1 周联调）",
                LocalDateTime.of(2026, 9, 11, 9, 0, 0),
                priceEntries, LocalDateTime.of(2026, 9, 10, 14, 20, 0),
                cancelledAt, paidAt, archivedAt);
    }

    // ========== 合同域（#104 A1）· query→wire 映射 + 三段详情映射 + 创建回执映射 ==========

    @Test
    void given_contractQueryAndPage_when_list_then_wireRequestMappedAndPageEchoedFromProvider() {
        when(aiplatformClient.listContracts(any(), eq(3), eq(20))).thenReturn(
                new PageResponse<>(List.of(
                        new AiplatformContractSummaryWireResponse(
                                "3829493004444444", "SG-l5d3vt0h4b", "3829492007777777",
                                "3829492007654323", "对公官网",
                                3, "签署进行中", 1, 128000L, "CNY",
                                LocalDateTime.of(2026, 10, 18, 9, 30, 0))), 6, 3, 20));

        PageResponse<AiplatformContractSummaryResponse> page = contractAppService.list(
                new AiplatformContractQuery(List.of(3, 6),
                        LocalDateTime.of(2026, 10, 1, 0, 0, 0),
                        LocalDateTime.of(2026, 10, 31, 23, 59, 59),
                        "3829492007777777", "SG-l5d3vt0h4b", "portal"), 3, 20);

        // 出站参数：北向 query → wire 过滤记录逐字段映射（第四维＝contractNo，区别于订单的 externalId）；
        // page 1-based 直传（3→3，无 ±1）
        ArgumentCaptor<AiplatformContractListWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformContractListWireRequest.class);
        verify(aiplatformClient).listContracts(wireCaptor.capture(), eq(3), eq(20));
        assertThat(wireCaptor.getValue()).isEqualTo(new AiplatformContractListWireRequest(
                List.of(3, 6),
                LocalDateTime.of(2026, 10, 1, 0, 0, 0),
                LocalDateTime.of(2026, 10, 31, 23, 59, 59),
                "3829492007777777", "SG-l5d3vt0h4b", "portal"));

        // 回显取 provider 回报值；wire → response 逐字段（六态 code+中文名/version/金额直通）
        assertThat(page.total()).isEqualTo(6L);
        assertThat(page.page()).isEqualTo(3);
        assertThat(page.size()).isEqualTo(20);
        var row = page.items().get(0);
        assertThat(row.id()).isEqualTo("3829493004444444");
        assertThat(row.contractNo()).isEqualTo("SG-l5d3vt0h4b");
        assertThat(row.orderId()).isEqualTo("3829492007777777");
        // #755 平台最终契约：清单行补所属项目两件（projectId/projectName）
        assertThat(row.projectId()).isEqualTo("3829492007654323");
        assertThat(row.projectName()).isEqualTo("对公官网");
        assertThat(row.status()).isEqualTo(3);
        assertThat(row.statusName()).isEqualTo("签署进行中");
        assertThat(row.version()).isEqualTo(1);
        assertThat(row.amount()).isEqualTo(128000L);
        assertThat(row.currency()).isEqualTo("CNY");
        assertThat(row.createdAt()).isEqualTo(LocalDateTime.of(2026, 10, 18, 9, 30, 0));
    }

    @Test
    void given_contractDetailWire_when_getDetail_then_threeSegmentsMapped() {
        when(aiplatformClient.getContract("3829493004444444")).thenReturn(
                new AiplatformContractDetailWireResponse(
                        "3829492007654323", "对公官网",
                        new AiplatformContractWireResponse(
                                "3829493004444444", "SG-l5d3vt0h4b", "3829492007777777",
                                3, "签署进行中", 1, false,
                                "语义引力（上海）科技有限公司", "文野",
                                "对公官网建设：企业门户＋产品展示", "签约后 3 日内付 50%，验收后付 50%",
                                "交付清单：管理后台＋小程序", "验收方式：按 PRD v3 验收", "工期口径：4 周",
                                128000L, "CNY", null, null, 4,
                                true, LocalDateTime.of(2026, 10, 20, 10, 0, 0),
                                false, null,
                                LocalDateTime.of(2026, 10, 18, 9, 30, 0)),
                        "# PRD v3\n\n已确认版本全文",
                        List.of(new AiplatformContractTransitionWireResponse(
                                4, "签署标记", 3, "签署进行中", 3, "签署进行中",
                                "甲方已线下用印", "700100", "运营·小刘",
                                LocalDateTime.of(2026, 10, 20, 10, 0, 0)))));

        AiplatformContractDetailResponse detail = contractAppService.getDetail("3829493004444444");

        // 顶层所属项目两件映射（#755 平台最终契约，issue #165）
        assertThat(detail.projectId()).isEqualTo("3829492007654323");
        assertThat(detail.projectName()).isEqualTo("对公官网");

        // 三段逐字段映射：contract 全字段（含 needsUpdate/范围快照冻结面/版本引用三肢/双方签署位）
        var contract = detail.contract();
        assertThat(contract.contractNo()).isEqualTo("SG-l5d3vt0h4b");
        assertThat(contract.status()).isEqualTo(3);
        assertThat(contract.needsUpdate()).isFalse();
        assertThat(contract.partyA()).isEqualTo("语义引力（上海）科技有限公司");
        assertThat(contract.scopeDeliverables()).isEqualTo("交付清单：管理后台＋小程序");
        // 版本引用三肢（#335 双版本＋#629 confirmedVersionNo）：新合同只冻结 confirmedVersionNo、
        // 双版本引用 null 在场——不从两肢推导
        assertThat(contract.confirmedVersionNo()).isEqualTo(4);
        assertThat(contract.prdVersionNo()).isNull();
        assertThat(contract.demoVersionNo()).isNull();
        assertThat(contract.partyASigned()).isTrue();
        assertThat(contract.partyBSignedAt()).isNull();
        // PRD 全文冗余拷贝直通；留痕行逐字段直通（动作/两侧状态/依据/操作者两肢）
        assertThat(detail.prdSnapshot()).isEqualTo("# PRD v3\n\n已确认版本全文");
        var transition = detail.transitions().get(0);
        assertThat(transition.action()).isEqualTo(4);
        assertThat(transition.fromStatus()).isEqualTo(3);
        assertThat(transition.toStatus()).isEqualTo(3);
        assertThat(transition.basis()).isEqualTo("甲方已线下用印");
        assertThat(transition.operatorId()).isEqualTo("700100");
    }

    @Test
    void given_createReceiptWire_when_createForOrder_then_preparingReceiptMapped() {
        when(aiplatformClient.createContractForOrder("3829492007777777")).thenReturn(
                new AiplatformContractWireResponse(
                        "3829493007777777", "SG-l5h6zy2g3x", "3829492007777777",
                        1, "准备中", 1, false,
                        null, null, null, null,
                        "交付清单：管理后台＋小程序", "验收方式：按 PRD v3 验收", "工期口径：4 周",
                        128000L, "CNY", null, null, 4,
                        false, null, false, null,
                        LocalDateTime.of(2026, 10, 23, 9, 0, 0)));

        AiplatformContractResponse receipt = contractAppService.createForOrder("3829492007777777");

        // 创建回执映射：准备中起步、四预览字段 null 直通（BFF 不代填）、冻结集已取现值
        // （新合同只冻结 confirmedVersionNo）
        assertThat(receipt.status()).isEqualTo(1);
        assertThat(receipt.statusName()).isEqualTo("准备中");
        assertThat(receipt.version()).isEqualTo(1);
        assertThat(receipt.partyA()).isNull();
        assertThat(receipt.paymentPlan()).isNull();
        assertThat(receipt.scopeDeliverables()).isEqualTo("交付清单：管理后台＋小程序");
        assertThat(receipt.amount()).isEqualTo(128000L);
        assertThat(receipt.confirmedVersionNo()).isEqualTo(4);
        assertThat(receipt.partyASigned()).isFalse();
    }

    @Test
    void given_ord024FromDownstream_when_createForOrder_then_propagateWithoutMapping() {
        when(aiplatformClient.createContractForOrder("3829492007777777")).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":5024,\"message\":\"该订单已有活跃合同（至多一份非终态合同）\",\"data\":null}")));

        assertThatThrownBy(() -> contractAppService.createForOrder("3829492007777777"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // ORD_024 → HTTP 409 + 数字业务码 5024（域码 5×1000＋24——活跃唯一前置门归 provider）
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(5024);
                    assertThat(upstream.getMessage()).isEqualTo("该订单已有活跃合同（至多一份非终态合同）");
                });
    }

    // ========== 合同域六态推进写口（#105 A2）· 命令映射 + 动作后回执映射 + 守卫透传 ==========

    /** 六态推进回执 wire 载荷工厂：按动作后状态参数化（advance 4 签署完成/fail 5/withdraw·void 6）。 */
    private static AiplatformContractWireResponse contractActionReceiptWire(
            Integer status, String statusName, boolean partyASigned, boolean partyBSigned) {
        return new AiplatformContractWireResponse(
                "3829493004444444", "SG-l5d3vt0h4b", "3829492007777777",
                status, statusName, 1, false,
                "语义引力（上海）科技有限公司", "文野",
                "对公官网建设：企业门户＋产品展示", "签约后 3 日内付 50%，验收后付 50%",
                "交付清单：管理后台＋小程序", "验收方式：按 PRD v3 验收", "工期口径：4 周",
                128000L, "CNY", null, null, 4,
                partyASigned, partyASigned ? LocalDateTime.of(2026, 10, 20, 10, 0, 0) : null,
                partyBSigned, partyBSigned ? LocalDateTime.of(2026, 10, 21, 9, 5, 0) : null,
                LocalDateTime.of(2026, 10, 18, 9, 30, 0));
    }

    @Test
    void given_advanceCommand_when_advance_then_wireCommandMappedAndSignedReceiptMapped() {
        when(aiplatformClient.advanceContract(eq("3829493004444444"),
                any(AiplatformContractActionWireRequest.class)))
                .thenReturn(contractActionReceiptWire(4, "签署完成", true, true));

        AiplatformContractResponse receipt = contractAppService.advance("3829493004444444",
                new AiplatformContractActionCommand("双方落签，合同完成"));

        // 北向命令 → wire 命令逐字段映射（{basis}——操作者不在 body，经透传头落痕）
        ArgumentCaptor<AiplatformContractActionWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformContractActionWireRequest.class);
        verify(aiplatformClient).advanceContract(eq("3829493004444444"), wireCaptor.capture());
        assertThat(wireCaptor.getValue())
                .isEqualTo(new AiplatformContractActionWireRequest("双方落签，合同完成"));

        // 签署完成回执映射：双方签署位 true＋时点、版本不动（version 递增归 record）
        assertThat(receipt.status()).isEqualTo(4);
        assertThat(receipt.statusName()).isEqualTo("签署完成");
        assertThat(receipt.version()).isEqualTo(1);
        assertThat(receipt.partyASigned()).isTrue();
        assertThat(receipt.partyBSignedAt()).isEqualTo(LocalDateTime.of(2026, 10, 21, 9, 5, 0));
    }

    @Test
    void given_failWithdrawVoidCommands_when_act_then_sharedActionWireCommandMapped() {
        // fail：旁落「签署失败或过期」（5）——单方已签如实定格
        when(aiplatformClient.failContract(eq("3829493004444444"),
                any(AiplatformContractActionWireRequest.class)))
                .thenReturn(contractActionReceiptWire(5, "签署失败或过期", true, false));
        AiplatformContractResponse failed = contractAppService.fail("3829493004444444",
                new AiplatformContractActionCommand("超期未签，如实旁落失败终态"));
        assertThat(failed.status()).isEqualTo(5);
        assertThat(failed.statusName()).isEqualTo("签署失败或过期");
        assertThat(failed.partyASigned()).isTrue();

        // withdraw：旁落「已撤回或作废」（6）——此后换新号重建
        when(aiplatformClient.withdrawContract(eq("3829493004444444"),
                any(AiplatformContractActionWireRequest.class)))
                .thenReturn(contractActionReceiptWire(6, "已撤回或作废", false, false));
        AiplatformContractResponse withdrawn = contractAppService.withdraw("3829493004444444",
                new AiplatformContractActionCommand("范围录错，整案回炉"));
        assertThat(withdrawn.status()).isEqualTo(6);
        assertThat(withdrawn.statusName()).isEqualTo("已撤回或作废");

        // void：守卫与去向同撤回、留痕 action 分立——回执形态共形（区别只在 provider 留痕行）
        when(aiplatformClient.voidContract(eq("3829493004444444"),
                any(AiplatformContractActionWireRequest.class)))
                .thenReturn(contractActionReceiptWire(6, "已撤回或作废", false, false));
        AiplatformContractResponse voided = contractAppService.voidContract("3829493004444444",
                new AiplatformContractActionCommand("主体信息录错，作废重建"));
        assertThat(voided.status()).isEqualTo(6);

        // 三旁落口共用动作命令 wire 形制（{basis}），逐口各自映射
        verify(aiplatformClient).failContract(eq("3829493004444444"),
                eq(new AiplatformContractActionWireRequest("超期未签，如实旁落失败终态")));
        verify(aiplatformClient).withdrawContract(eq("3829493004444444"),
                eq(new AiplatformContractActionWireRequest("范围录错，整案回炉")));
        verify(aiplatformClient).voidContract(eq("3829493004444444"),
                eq(new AiplatformContractActionWireRequest("主体信息录错，作废重建")));
    }

    @Test
    void given_signCommand_when_sign_then_partyCodeMappedAndPartyReceiptMapped() {
        when(aiplatformClient.signContract(eq("3829493004444444"),
                any(AiplatformContractSignWireRequest.class)))
                .thenReturn(contractActionReceiptWire(3, "签署进行中", true, true));

        AiplatformContractResponse receipt = contractAppService.sign("3829493004444444",
                new AiplatformContractSignCommand(2, "乙方盖章"));

        // party Integer code 直通映射（1=甲方 2=乙方——不建 typed enum 不预校验）
        ArgumentCaptor<AiplatformContractSignWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformContractSignWireRequest.class);
        verify(aiplatformClient).signContract(eq("3829493004444444"), wireCaptor.capture());
        assertThat(wireCaptor.getValue()).isEqualTo(new AiplatformContractSignWireRequest(2, "乙方盖章"));

        // 落签回执映射：乙方签署位翻 true＋时点；状态不迁移（仍签署进行中——推进归 advance）
        assertThat(receipt.status()).isEqualTo(3);
        assertThat(receipt.partyBSigned()).isTrue();
        assertThat(receipt.partyBSignedAt()).isEqualTo(LocalDateTime.of(2026, 10, 21, 9, 5, 0));
    }

    @Test
    void given_recordCommand_when_record_then_fiveFieldsMappedAndVersionBumpedReceiptMapped() {
        when(aiplatformClient.recordContract(eq("3829493004444444"),
                any(AiplatformContractRecordWireRequest.class)))
                .thenReturn(new AiplatformContractWireResponse(
                        "3829493006666666", "SG-l5f2xq9wn1", "3829492001234567",
                        1, "准备中", 2, false,
                        "张三", "语义引力科技有限公司",
                        "管理后台＋小程序", "开工款 50%，验收 50%",
                        "交付清单：管理后台＋小程序", "验收方式：按 PRD v3 验收", "工期口径：4 周",
                        99000L, "CNY", null, null, 4,
                        false, null, false, null,
                        LocalDateTime.of(2026, 10, 22, 9, 0, 0)));

        AiplatformContractResponse receipt = contractAppService.record("3829493004444444",
                new AiplatformContractRecordCommand("张三", "语义引力科技有限公司",
                        "管理后台＋小程序", "开工款 50%，验收 50%", "改价后重录"));

        // 北向五字段 → wire 五字段逐字段映射（四预览字段可空直通＋依据必填）
        ArgumentCaptor<AiplatformContractRecordWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformContractRecordWireRequest.class);
        verify(aiplatformClient).recordContract(eq("3829493004444444"), wireCaptor.capture());
        assertThat(wireCaptor.getValue()).isEqualTo(new AiplatformContractRecordWireRequest(
                "张三", "语义引力科技有限公司", "管理后台＋小程序", "开工款 50%，验收 50%", "改价后重录"));

        // 重录回执映射：version +1（1→2）＋「需更新」清零＋冻结集取现值（改价 99000）
        assertThat(receipt.version()).isEqualTo(2);
        assertThat(receipt.needsUpdate()).isFalse();
        assertThat(receipt.amount()).isEqualTo(99000L);
        assertThat(receipt.partyA()).isEqualTo("张三");
        assertThat(receipt.paymentPlan()).isEqualTo("开工款 50%，验收 50%");
    }

    @Test
    void given_ord027FromDownstream_when_advance_then_bothSignedGuardPropagatedWithoutMapping() {
        when(aiplatformClient.advanceContract(eq("3829493004444444"),
                any(AiplatformContractActionWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":5027,\"message\":\"双方尚未全部签署，不能标记签署完成\",\"data\":null}")));

        assertThatThrownBy(() -> contractAppService.advance("3829493004444444",
                new AiplatformContractActionCommand("乙方未签就想完成")))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // ORD_027 → HTTP 409 + 数字业务码 5027（域码 5×1000＋27——双方均签守卫归 provider）
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(5027);
                    assertThat(upstream.getMessage()).isEqualTo("双方尚未全部签署，不能标记签署完成");
                });
    }

    // ========== 付款核验域（#106 A3——与既有支付服务 BFF 上下文无关勿混读）· 命令映射 + 回执映射 + 二进制载体保全 ==========

    /** 付款计划详情 wire 工厂：三节点（待支付/待核验/已到账）+ 留痕一行 + 历史一行。 */
    private static AiplatformPaymentPlanDetailWireResponse paymentPlanDetailWire() {
        return new AiplatformPaymentPlanDetailWireResponse(
                "3829409001234567", "宠物店官网", "1001", "文野", 1, "账号",
                new AiplatformPaymentPlanWireResponse(
                        "3829495000000001", "3829492001234567", "3829493005555555", "SG-l5eq8m2k7c",
                        3900000L, 195000L, LocalDateTime.of(2026, 10, 20, 9, 0, 0),
                        List.of(
                                new AiplatformPaymentNodeWireResponse(
                                        "3829496001000001", 1, "首期开工款", 1950000L, 50,
                                        1, "待支付", "SG-l5eq8m2k7c-K1", true,
                                        1, "线下转账", null, 0L, 1950000L, null, List.of()),
                                new AiplatformPaymentNodeWireResponse(
                                        "3829496001000004", 4, "尾款结算一", 585000L, 15,
                                        4, "线下转账待核验", "SG-l5eq8m2k7c-K4", false,
                                        1, "线下转账", null, 0L, 585000L, null,
                                        List.of(new AiplatformPaymentVoucherWireResponse(
                                                "3829497000000001", "3829496001000004",
                                                "receipt-1.pdf", "application/pdf", 102400L,
                                                LocalDateTime.of(2026, 10, 16, 15, 0, 0)))),
                                new AiplatformPaymentNodeWireResponse(
                                        "3829496001000005", 5, "尾款结算二", 195000L, 5,
                                        5, "已到账", "SG-l5eq8m2k7c-K5", false,
                                        1, "线下转账", "BANK-20261017-0001", 195000L, 0L,
                                        LocalDateTime.of(2026, 10, 17, 10, 0, 0), List.of()))),
                List.of(new AiplatformPaymentVerificationWireResponse(
                        "3829498000000002", "3829496001000005", 1, "到账核验", 4, 5,
                        195000L, LocalDateTime.of(2026, 10, 17, 10, 0, 0), "3829497000000003",
                        "银企对账一致", "700100", "运营·小刘",
                        LocalDateTime.of(2026, 10, 17, 10, 5, 0))),
                List.of(new AiplatformPaymentPlanDetailWireResponse.HistoryPlanWireResponse(
                        "3829495000000000", "3829493001111111", "SG-l590hd3t5y", 3,
                        4800000L, 0L, LocalDateTime.of(2026, 10, 12, 11, 0, 0))));
    }

    @Test
    void given_paymentPlanDetailWire_when_getPlanDetail_then_threeSegmentsMapped() {
        when(aiplatformClient.getPaymentPlan("3829492001234567")).thenReturn(paymentPlanDetailWire());

        var detail = paymentAppService.getPlanDetail("3829492001234567");

        // 顶层项目与归属人六字段（#749，issue #168）：wire 逐位映射，ownerDisplayName 在
        // ownerKind 之前（平台 swagger 声明序）
        assertThat(detail.projectId()).isEqualTo("3829409001234567");
        assertThat(detail.projectName()).isEqualTo("宠物店官网");
        assertThat(detail.ownerAccountId()).isEqualTo("1001");
        assertThat(detail.ownerDisplayName()).isEqualTo("文野");
        assertThat(detail.ownerKind()).isEqualTo(1);
        assertThat(detail.ownerKindName()).isEqualTo("账号");

        // wire 三段 → 北向三段逐字段：plan（五态/附言码/开工门/渠道流水号/凭证清单）＋
        // trails（留痕行）＋history（历史行）——逐字镜像无增删无换型
        assertThat(detail.plan().id()).isEqualTo("3829495000000001");
        assertThat(detail.plan().totalAmount()).isEqualTo(3900000L);
        assertThat(detail.plan().nodes()).hasSize(3);
        var awaiting = detail.plan().nodes().get(1);
        assertThat(awaiting.status()).isEqualTo(4);
        assertThat(awaiting.statusName()).isEqualTo("线下转账待核验");
        assertThat(awaiting.vouchers()).hasSize(1);
        assertThat(awaiting.vouchers().get(0).fileName()).isEqualTo("receipt-1.pdf");
        var received = detail.plan().nodes().get(2);
        assertThat(received.status()).isEqualTo(5);
        assertThat(received.channelRefNo()).isEqualTo("BANK-20261017-0001");
        assertThat(received.remainingAmount()).isEqualTo(0L);
        assertThat(detail.trails()).hasSize(1);
        assertThat(detail.trails().get(0).action()).isEqualTo(1);
        assertThat(detail.trails().get(0).operatorName()).isEqualTo("运营·小刘");
        assertThat(detail.history()).hasSize(1);
        assertThat(detail.history().get(0).contractNo()).isEqualTo("SG-l590hd3t5y");
        assertThat(detail.history().get(0).nodeCount()).isEqualTo(3);
    }

    @Test
    void given_pendingNodesWire_when_listPendingNodes_then_pageEnvelopeAndRowsMapped() {
        when(aiplatformClient.listPendingPaymentNodes(2, 5)).thenReturn(new PageResponse<>(List.of(
                new AiplatformPendingPaymentNodeWireResponse(
                        "3829492001234567", "3829409001234567", "宠物店官网",
                        "1001", "文野", 1, "账号",
                        "SG-l5eq8m2k7c", "3829496001000004", "尾款结算一",
                        585000L, 0L, 585000L, 2,
                        LocalDateTime.of(2026, 10, 16, 15, 10, 0)),
                new AiplatformPendingPaymentNodeWireResponse(
                        "3829492001234999", "3829409001234999", null,
                        null, null, 2, "访客",
                        "SG-l590hd3t5y", "3829496001000009", "首期开工款",
                        1920000L, 0L, 1920000L, 1,
                        LocalDateTime.of(2026, 10, 17, 9, 0, 0))), 2L, 2, 5));

        var page = paymentAppService.listPendingNodes(2, 5);

        // 分页信封四件逐位映射（page 1-based 直传零换算、回显 provider 回报值）
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.size()).isEqualTo(5);
        assertThat(page.items()).hasSize(2);
        // 账号单行：全字段逐位映射（金额分、凭证数、归属码与名、提交时间）
        var accountRow = page.items().get(0);
        assertThat(accountRow.orderId()).isEqualTo("3829492001234567");
        assertThat(accountRow.projectId()).isEqualTo("3829409001234567");
        assertThat(accountRow.projectName()).isEqualTo("宠物店官网");
        assertThat(accountRow.ownerAccountId()).isEqualTo("1001");
        assertThat(accountRow.ownerDisplayName()).isEqualTo("文野");
        assertThat(accountRow.ownerKind()).isEqualTo(1);
        assertThat(accountRow.ownerKindName()).isEqualTo("账号");
        assertThat(accountRow.contractNo()).isEqualTo("SG-l5eq8m2k7c");
        assertThat(accountRow.nodeId()).isEqualTo("3829496001000004");
        assertThat(accountRow.nodeName()).isEqualTo("尾款结算一");
        assertThat(accountRow.amount()).isEqualTo(585000L);
        assertThat(accountRow.settledAmount()).isEqualTo(0L);
        assertThat(accountRow.remainingAmount()).isEqualTo(585000L);
        assertThat(accountRow.voucherCount()).isEqualTo(2);
        assertThat(accountRow.submittedAt()).isEqualTo(LocalDateTime.of(2026, 10, 16, 15, 10, 0));
        // 访客单行：项目缺档 null、归属账号/显示名 null、ownerKind=2 访客（中文名随行）
        var visitorRow = page.items().get(1);
        assertThat(visitorRow.projectName()).isNull();
        assertThat(visitorRow.ownerAccountId()).isNull();
        assertThat(visitorRow.ownerDisplayName()).isNull();
        assertThat(visitorRow.ownerKind()).isEqualTo(2);
        assertThat(visitorRow.ownerKindName()).isEqualTo("访客");
        assertThat(visitorRow.voucherCount()).isEqualTo(1);
        assertThat(visitorRow.submittedAt()).isEqualTo(LocalDateTime.of(2026, 10, 17, 9, 0, 0));
    }

    @Test
    void given_badRequestFromDownstream_when_listPendingNodes_then_errorEnvelopePassedThrough() {
        when(aiplatformClient.listPendingPaymentNodes(1, 20))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(
                        400, "{\"code\":400,\"message\":\"Invalid request\",\"data\":null}")));

        assertThatThrownBy(() -> paymentAppService.listPendingNodes(1, 20))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // 分页参数非法 400 原样透传（不映射不顶替）
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(400);
                    assertThat(upstream.getMessage()).isEqualTo("Invalid request");
                });
    }

    @Test
    void given_nodesCommand_when_enterNodes_then_wireCommandMappedAndReceiptMapped() {
        when(aiplatformClient.enterPaymentNodes(eq("3829492001234567"),
                any(AiplatformPaymentNodesWireRequest.class)))
                .thenReturn(paymentPlanDetailWire().plan());

        var receipt = paymentAppService.enterNodes("3829492001234567",
                new AiplatformPaymentNodesCommand(List.of(
                        new AiplatformPaymentNodesCommand.NodeSpec("首期开工款", 1950000L, true),
                        new AiplatformPaymentNodesCommand.NodeSpec("尾款结算一", 585000L, false),
                        new AiplatformPaymentNodesCommand.NodeSpec("尾款结算二", 195000L, false))));

        // 北向节点规格 → wire 规格逐字段映射（{name, amount, kickoffGate} 整组——序号不在录入面）
        ArgumentCaptor<AiplatformPaymentNodesWireRequest> nodesCaptor =
                ArgumentCaptor.forClass(AiplatformPaymentNodesWireRequest.class);
        verify(aiplatformClient).enterPaymentNodes(eq("3829492001234567"), nodesCaptor.capture());
        assertThat(nodesCaptor.getValue()).isEqualTo(new AiplatformPaymentNodesWireRequest(List.of(
                new AiplatformPaymentNodesWireRequest.NodeSpecWire("首期开工款", 1950000L, true),
                new AiplatformPaymentNodesWireRequest.NodeSpecWire("尾款结算一", 585000L, false),
                new AiplatformPaymentNodesWireRequest.NodeSpecWire("尾款结算二", 195000L, false))));

        // 录入回执映射（录入后计划现值）
        assertThat(receipt.totalAmount()).isEqualTo(3900000L);
        assertThat(receipt.nodes().get(0).kickoffGate()).isTrue();
        assertThat(receipt.nodes().get(0).remarkCode()).isEqualTo("SG-l5eq8m2k7c-K1");
    }

    @Test
    void given_verifyCommand_when_verify_then_wireCommandMappedAndReceivedReceiptMapped() {
        when(aiplatformClient.verifyPayment(eq("3829492001234567"), eq("3829496001000004"),
                any(AiplatformPaymentVerifyWireRequest.class)))
                .thenReturn(paymentPlanDetailWire().plan());

        var receipt = paymentAppService.verify("3829492001234567", "3829496001000004",
                new AiplatformPaymentVerifyCommand(585000L, LocalDateTime.of(2026, 10, 17, 10, 0, 0),
                        "3829497000000001", "BANK-20261017-0001", "银企对账一致"));

        // 北向五字段 → wire 五字段逐字段映射（全额判定归 provider——BFF 不复算不预判）
        ArgumentCaptor<AiplatformPaymentVerifyWireRequest> verifyCaptor =
                ArgumentCaptor.forClass(AiplatformPaymentVerifyWireRequest.class);
        verify(aiplatformClient).verifyPayment(eq("3829492001234567"), eq("3829496001000004"),
                verifyCaptor.capture());
        assertThat(verifyCaptor.getValue()).isEqualTo(new AiplatformPaymentVerifyWireRequest(
                585000L, LocalDateTime.of(2026, 10, 17, 10, 0, 0),
                "3829497000000001", "BANK-20261017-0001", "银企对账一致"));

        // 核验回执映射（动作后计划现值——留痕行不在写口回执，归详情读面）
        assertThat(receipt.orderId()).isEqualTo("3829492001234567");
        assertThat(receipt.nodes()).hasSize(3);
    }

    @Test
    void given_rejectCommand_when_reject_then_wireCommandMappedAndPendingReceiptMapped() {
        when(aiplatformClient.rejectPayment(eq("3829492001234567"), eq("3829496001000004"),
                any(AiplatformPaymentRejectWireRequest.class)))
                .thenReturn(paymentPlanDetailWire().plan());

        var receipt = paymentAppService.reject("3829492001234567", "3829496001000004",
                new AiplatformPaymentRejectCommand("3829497000000001", "回单模糊无法对账，请重新上传"));

        // 北向两字段 → wire 两字段映射（依据必填归 provider ORD_042——BFF 不前置拦截）
        ArgumentCaptor<AiplatformPaymentRejectWireRequest> rejectCaptor =
                ArgumentCaptor.forClass(AiplatformPaymentRejectWireRequest.class);
        verify(aiplatformClient).rejectPayment(eq("3829492001234567"), eq("3829496001000004"),
                rejectCaptor.capture());
        assertThat(rejectCaptor.getValue()).isEqualTo(new AiplatformPaymentRejectWireRequest(
                "3829497000000001", "回单模糊无法对账，请重新上传"));

        // 打回回执映射（回待支付后的计划现值）
        assertThat(receipt.totalSettled()).isEqualTo(195000L);
        assertThat(receipt.nodes().get(1).status()).isEqualTo(4);
    }

    @Test
    void given_voucherBinaryFromDownstream_when_getVoucherContent_then_bytesAndRawHeadersPreserved() {
        byte[] pdf = {(byte) 0x25, (byte) 0x50, (byte) 0x44, (byte) 0x46, (byte) 0x2d,
                (byte) 0x31, (byte) 0x2e, (byte) 0x34, 0x20, (byte) 0xff, 0x41, 0x00};
        HttpHeaders providerHeaders = HttpHeaders.of(Map.of(
                "Content-Type", List.of("application/pdf"),
                "Content-Disposition", List.of("attachment; filename=\"receipt-1.pdf\"")),
                (a, b) -> true);
        when(aiplatformClient.downloadVoucherContent("3829497000000001"))
                .thenReturn(new BinaryResponse(200, providerHeaders, pdf));

        var content = paymentAppService.getVoucherContent("3829497000000001");

        // 字节逐位保全（含 0xff/NUL——ofString 解码损坏的回归锚点）+ provider 响应头 raw 值透传
        // （真实媒体类型＋attachment 文件名——照源码包范式）
        assertThat(content.content()).containsExactly(pdf);
        assertThat(content.contentType()).isEqualTo("application/pdf");
        assertThat(content.contentDisposition()).isEqualTo("attachment; filename=\"receipt-1.pdf\"");
    }

    @Test
    void given_ord038FromDownstream_when_verify_then_stateGuardPropagatedWithoutMapping() {
        when(aiplatformClient.verifyPayment(eq("3829492001234567"), eq("3829496001000001"),
                any(AiplatformPaymentVerifyWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":5038,\"message\":\"付款节点当前状态不允许该操作\",\"data\":null}")));

        assertThatThrownBy(() -> paymentAppService.verify("3829492001234567", "3829496001000001",
                new AiplatformPaymentVerifyCommand(100L, LocalDateTime.of(2026, 10, 17, 10, 0, 0),
                        null, null, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // ORD_038 → HTTP 409 + 数字业务码 5038（域码 5×1000＋38——状态守卫归 provider）
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(5038);
                    assertThat(upstream.getMessage()).isEqualTo("付款节点当前状态不允许该操作");
                });
    }

    // ========== 生产承接域（#107 A4）· 命令映射 + 回执映射 + 错误信封透传 ==========

    /** 生产承接 wire 工厂：两态第一实值（1=待安排生产）＋留痕两行（信息更新最新/创建系统操作者最旧）。 */
    private static AiplatformProductionHandoffWireResponse productionHandoffWire() {
        return new AiplatformProductionHandoffWireResponse(
                "3829410000000001", "3829409001234567", "3829492001234567", "英语学习助手",
                1, "待安排生产",
                "李经理（微信 ligoods）", "准备服务器环境与域名备案", "已完成技术方案拆解",
                LocalDateTime.of(2026, 10, 20, 9, 0, 0), LocalDateTime.of(2026, 10, 17, 10, 0, 0),
                List.of(
                        new AiplatformProductionHandoffWireResponse.TransitionWireResponse(
                                3, "信息更新", 1, "待安排生产", 1, "待安排生产",
                                "首次排期录入", "700100", "生产承接_老王",
                                LocalDateTime.of(2026, 10, 18, 14, 30, 0)),
                        new AiplatformProductionHandoffWireResponse.TransitionWireResponse(
                                1, "创建", 1, "待安排生产", 1, "待安排生产",
                                "开工条件满足（合同签署完成且开工门节点全部到账），创建生产承接记录",
                                "system", "开工判定",
                                LocalDateTime.of(2026, 10, 17, 10, 0, 0))));
    }

    @Test
    void given_handoffWire_when_getHandoff_then_fieldsAndTrailMapped() {
        when(aiplatformClient.getProductionHandoff("3829409001234567")).thenReturn(productionHandoffWire());

        var handoff = productionAppService.getHandoff("3829409001234567");

        // wire → 北向逐字段：项目名（#755 补 projectName）＋两态 Integer code 直通＋承接可空段＋留痕时间线（新→旧）
        assertThat(handoff.projectName()).isEqualTo("英语学习助手");
        assertThat(handoff.status()).isEqualTo(1);
        assertThat(handoff.statusName()).isEqualTo("待安排生产");
        assertThat(handoff.contact()).isEqualTo("李经理（微信 ligoods）");
        assertThat(handoff.estimatedStartAt()).isEqualTo(LocalDateTime.of(2026, 10, 20, 9, 0, 0));
        assertThat(handoff.transitions()).hasSize(2);
        // 最新行＝信息更新（action=3，非迁移类 from=to 在场快照，操作者＝后台管理员）
        assertThat(handoff.transitions().get(0).action()).isEqualTo(3);
        assertThat(handoff.transitions().get(0).fromStatus()).isEqualTo(1);
        assertThat(handoff.transitions().get(0).toStatus()).isEqualTo(1);
        assertThat(handoff.transitions().get(0).operatorId()).isEqualTo("700100");
        // 最旧行＝创建（action=1，系统触发建档——操作者＝system/开工判定，非人工创建口）
        assertThat(handoff.transitions().get(1).action()).isEqualTo(1);
        assertThat(handoff.transitions().get(1).operatorId()).isEqualTo("system");
        assertThat(handoff.transitions().get(1).operatorName()).isEqualTo("开工判定");
    }

    @Test
    void given_updateCommand_when_update_then_wireCommandMappedAndReceiptMapped() {
        when(aiplatformClient.updateProductionHandoff(eq("3829409001234567"),
                any(AiplatformProductionUpdateWireRequest.class)))
                .thenReturn(productionHandoffWire());

        var receipt = productionAppService.update("3829409001234567",
                new AiplatformProductionUpdateCommand("李经理（微信 ligoods）",
                        "准备服务器环境与域名备案", "已完成技术方案拆解",
                        LocalDateTime.of(2026, 10, 20, 9, 0, 0), "首次排期录入"));

        // 北向五字段 → wire 五字段逐字段映射（整组替换——null 即清空语义归 provider）
        ArgumentCaptor<AiplatformProductionUpdateWireRequest> updateCaptor =
                ArgumentCaptor.forClass(AiplatformProductionUpdateWireRequest.class);
        verify(aiplatformClient).updateProductionHandoff(eq("3829409001234567"), updateCaptor.capture());
        assertThat(updateCaptor.getValue()).isEqualTo(new AiplatformProductionUpdateWireRequest(
                "李经理（微信 ligoods）", "准备服务器环境与域名备案", "已完成技术方案拆解",
                LocalDateTime.of(2026, 10, 20, 9, 0, 0), "首次排期录入"));

        // 更新回执映射（更新后承接现值——状态不动留痕行 from=to）
        assertThat(receipt.status()).isEqualTo(1);
        assertThat(receipt.contact()).isEqualTo("李经理（微信 ligoods）");
    }

    @Test
    void given_advanceCommand_when_advance_then_wireCommandMappedAndInProductionReceiptMapped() {
        when(aiplatformClient.advanceProductionHandoff(eq("3829409001234567"),
                any(AiplatformProductionActionWireRequest.class)))
                .thenReturn(new AiplatformProductionHandoffWireResponse(
                        "3829410000000001", "3829409001234567", "3829492001234567", null,
                        2, "生产中", null, null, null, null,
                        LocalDateTime.of(2026, 10, 17, 10, 0, 0), List.of()));

        var receipt = productionAppService.advance("3829409001234567",
                new AiplatformProductionActionCommand("排期落定，今日开工"));

        // 北向单字段 → wire 单字段映射（依据必填归 provider PRJ_057——BFF 不前置拦截）
        ArgumentCaptor<AiplatformProductionActionWireRequest> advanceCaptor =
                ArgumentCaptor.forClass(AiplatformProductionActionWireRequest.class);
        verify(aiplatformClient).advanceProductionHandoff(eq("3829409001234567"), advanceCaptor.capture());
        assertThat(advanceCaptor.getValue()).isEqualTo(
                new AiplatformProductionActionWireRequest("排期落定，今日开工"));

        // 推进回执映射（两态第二实值 2=生产中——唯一边走完，可空段与缺档 projectName=null 如实透传）
        assertThat(receipt.projectName()).isNull();
        assertThat(receipt.status()).isEqualTo(2);
        assertThat(receipt.statusName()).isEqualTo("生产中");
        assertThat(receipt.contact()).isNull();
        assertThat(receipt.estimatedStartAt()).isNull();
    }

    @Test
    void given_supplementCommand_when_setNeedsUserSupplement_then_wireCommandMappedAndVoidReturn() {
        productionAppService.setNeedsUserSupplement("3829409001234567",
                new AiplatformProductionSupplementCommand(true));

        // 北向单布尔 → wire 单布尔映射（盖帽置位语义归后台人工判定——provider 只落标志）
        ArgumentCaptor<AiplatformProductionSupplementWireRequest> supplementCaptor =
                ArgumentCaptor.forClass(AiplatformProductionSupplementWireRequest.class);
        verify(aiplatformClient).setProductionNeedsUserSupplement(eq("3829409001234567"),
                supplementCaptor.capture());
        assertThat(supplementCaptor.getValue()).isEqualTo(new AiplatformProductionSupplementWireRequest(true));
    }

    @Test
    void given_prj059FromDownstream_when_advance_then_operatorGuardPropagatedWithoutMapping() {
        when(aiplatformClient.advanceProductionHandoff(eq("3829409001234567"),
                any(AiplatformProductionActionWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":4059,\"message\":\"操作者必填（生产承接动作须携带操作者身份）\",\"data\":null}")));

        assertThatThrownBy(() -> productionAppService.advance("3829409001234567",
                new AiplatformProductionActionCommand("排期落定")))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // PRJ_059 → HTTP 400 + 数字业务码 4059（域码 4×1000＋59——缺操作者透传头，
                    // 承接动作以操作者为审计正身归 provider 裁决）
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4059);
                    assertThat(upstream.getMessage()).isEqualTo("操作者必填（生产承接动作须携带操作者身份）");
                });
    }

    // ========== 供应商账号域（#110 B1）· 命令映射 + 掩码/对照结构/留痕映射 + 错误信封透传 ==========

    /** 供应商账号 wire 工厂：读面/回执共形——掩码两面（null＝未配置/尾 4 位＝已配置）按参数出。 */
    private static AiplatformProviderAccountWireResponse providerAccountWire(String apiKeyMasked) {
        return new AiplatformProviderAccountWireResponse(
                "volcengine", "volcengine", "https://ark.cn-beijing.volces.com/api/v3", apiKeyMasked, true,
                "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 2, 15, 20, 0),
                true, new BigDecimal("100.0"), new BigDecimal("42.5"), "CNY", true, true, false,
                LocalDateTime.of(2026, 11, 2, 15, 20, 0));
    }

    @Test
    void given_providerWires_when_listAndDetail_then_maskedKeyMirroredAsIs() {
        when(aiplatformClient.listProviderAccounts()).thenReturn(List.of(
                new AiplatformProviderAccountWireResponse(
                        "deepseek-2", "deepseek", "https://api.deepseek.com", null, true,
                        null, null, LocalDateTime.of(2026, 10, 20, 10, 0, 0),
                        false, new BigDecimal("100.0"), null, "CNY", null, false, false, null),
                providerAccountWire("****cd12")));
        when(aiplatformClient.getProviderAccount("volcengine")).thenReturn(providerAccountWire("****cd12"));

        var providers = providerAccountAppService.listProviders();
        var detail = providerAccountAppService.getProvider("volcengine");

        // wire → 北向逐字段：掩码值忠实透传（不二次处理不尝试解掩）——null＝未配置如实在场；
        // vendor 归一供应商原样透传（同供应商多账号行 deepseek-2 与 providerKey 不同值——
        // 逐位映射不串位、不从 providerKey 推导）
        assertThat(providers).hasSize(2);
        assertThat(providers.get(0).providerKey()).isEqualTo("deepseek-2");
        assertThat(providers.get(0).vendor()).isEqualTo("deepseek");
        assertThat(providers.get(0).apiKeyMasked()).isNull();
        assertThat(providers.get(1).apiKeyMasked()).isEqualTo("****cd12");
        assertThat(detail.providerKey()).isEqualTo("volcengine");
        assertThat(detail.vendor()).isEqualTo("volcengine");
        assertThat(detail.baseUrl()).isEqualTo("https://ark.cn-beijing.volces.com/api/v3");
        assertThat(detail.apiKeyMasked()).isEqualTo("****cd12");
        assertThat(detail.enabled()).isTrue();
        assertThat(detail.operatorName()).isEqualTo("运营·智能体管理员");
        assertThat(detail.updatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 2, 15, 20, 0));
    }

    @Test
    void given_createCommand_when_createProvider_then_wireCommandMappedAndMaskedReceipt() {
        when(aiplatformClient.createProviderAccount(any(AiplatformProviderAccountCreateWireRequest.class)))
                .thenReturn(providerAccountWire("****9f2c"));

        var receipt = providerAccountAppService.createProvider(new AiplatformProviderAccountCreateCommand(
                "deepseek-2", "deepseek", "https://api.deepseek.com", "sk-real-secret-key-9f2c", null));

        // 北向五字段 → wire 五字段逐字段映射（vendor 归一供应商原样透传不从 providerKey
        // 推导；enabled 装箱 null 透传＝provider 缺省 true）
        ArgumentCaptor<AiplatformProviderAccountCreateWireRequest> createCaptor =
                ArgumentCaptor.forClass(AiplatformProviderAccountCreateWireRequest.class);
        verify(aiplatformClient).createProviderAccount(createCaptor.capture());
        assertThat(createCaptor.getValue()).isEqualTo(new AiplatformProviderAccountCreateWireRequest(
                "deepseek-2", "deepseek", "https://api.deepseek.com", "sk-real-secret-key-9f2c", null));

        // 创建回执映射：apiKey 已掩码（provider 单点掩码——admin 全链零明文 key 回显）
        assertThat(receipt.apiKeyMasked()).isEqualTo("****9f2c");
    }

    @Test
    void given_updateCommandWithDefaultedLimbs_when_updateProvider_then_nullLimbsPreservedOnWire() {
        when(aiplatformClient.updateProviderAccount(eq("volcengine"),
                any(AiplatformProviderAccountUpdateWireRequest.class)))
                .thenReturn(providerAccountWire("****cd12"));

        var receipt = providerAccountAppService.updateProvider("volcengine",
                new AiplatformProviderAccountUpdateCommand(null, "https://ark.cn-beijing.volces.com/api/v4", null, null));

        // 缺省肢保真：北向 null → wire null（vendor/apiKey/enabled＝保持现值——不臆造默认值，
        // 判定全在 provider 侧）
        ArgumentCaptor<AiplatformProviderAccountUpdateWireRequest> updateCaptor =
                ArgumentCaptor.forClass(AiplatformProviderAccountUpdateWireRequest.class);
        verify(aiplatformClient).updateProviderAccount(eq("volcengine"), updateCaptor.capture());
        assertThat(updateCaptor.getValue()).isEqualTo(new AiplatformProviderAccountUpdateWireRequest(
                null, "https://ark.cn-beijing.volces.com/api/v4", null, null));

        // 更新回执映射（更新后现值——掩码照实）
        assertThat(receipt.apiKeyMasked()).isEqualTo("****cd12");
    }

    @Test
    void given_providerKey_when_deleteProvider_then_delegatedToClient() {
        providerAccountAppService.deleteProvider("volcengine");

        // 删除纯委托（无命令体无回执面——信封即回执）；引用拦截 PRJ_072 归 provider 裁决
        verify(aiplatformClient).deleteProviderAccount("volcengine");
    }

    @Test
    void given_remoteCatalogWire_when_pullRemoteModels_then_comparisonStructureMapped() {
        when(aiplatformClient.pullRemoteModels("volcengine")).thenReturn(
                new AiplatformRemoteModelCatalogWireResponse(
                        "volcengine", LocalDateTime.of(2026, 11, 3, 9, 0, 0),
                        List.of(
                                new AiplatformRemoteModelCatalogWireResponse.RemoteModelEntryWireResponse(
                                        "deepseek-v4-flash-ga-260731", "DeepSeek V4 Flash",
                                        null, "LLM", List.of("text", "image"), List.of("flash")),
                                new AiplatformRemoteModelCatalogWireResponse.RemoteModelEntryWireResponse(
                                        "doubao-seed-2-1-flash-250615", "Doubao Seed 2.1 Flash",
                                        null, "LLM", List.of(), List.of()),
                                new AiplatformRemoteModelCatalogWireResponse.RemoteModelEntryWireResponse(
                                        "doubao-seed-1-6-250615", "Doubao Seed 1.6",
                                        "Shutdown", "LLM", List.of(), List.of())),
                        List.of(new AiplatformRemoteModelCatalogWireResponse.StaleConfigWireResponse(
                                "deepseek-v3", "deepseek-v3-0324", "DeepSeek V3（退场版）", false))));

        var catalog = providerAccountAppService.pullRemoteModels("volcengine");

        // 对照结构逐字镜像：trackedConfigKeys 空/非空两态＋status 如实转述＋staleConfigs 过时行
        // （实际模型名不在远端清单——对照语义的定义判据）
        assertThat(catalog.providerKey()).isEqualTo("volcengine");
        assertThat(catalog.pulledAt()).isEqualTo(LocalDateTime.of(2026, 11, 3, 9, 0, 0));
        assertThat(catalog.remoteModels()).hasSize(3);
        assertThat(catalog.remoteModels().get(0).trackedConfigKeys()).containsExactly("flash");
        // #711 远端条目 inputModalities 逐字段映射：给了原样预填、未给空数组（空＝不支持看图）
        assertThat(catalog.remoteModels().get(0).inputModalities()).containsExactly("text", "image");
        assertThat(catalog.remoteModels().get(1).inputModalities()).isEmpty();
        assertThat(catalog.remoteModels().get(1).trackedConfigKeys()).isEmpty();
        assertThat(catalog.remoteModels().get(1).modelId()).isEqualTo("doubao-seed-2-1-flash-250615");
        assertThat(catalog.remoteModels().get(2).status()).isEqualTo("Shutdown");
        assertThat(catalog.remoteModels().get(2).inputModalities()).isEmpty();
        assertThat(catalog.staleConfigs()).hasSize(1);
        assertThat(catalog.staleConfigs().get(0).configKey()).isEqualTo("deepseek-v3");
        assertThat(catalog.staleConfigs().get(0).enabled()).isFalse();
    }

    @Test
    void given_traceWires_when_listTraces_then_maskedSnapshotsAndCreateDeleteNullShapesMapped() {
        when(aiplatformClient.listProviderAccountTraces("volcengine")).thenReturn(List.of(
                new AiplatformProviderAccountTraceWireResponse(
                        "3900000003333333",
                        "volcengine", "https://ark.cn-beijing.volces.com/api/v3", "****ab12", true,
                        "doubao", "https://ark.cn-beijing.volces.com/api/v3", "****cd12", true,
                        "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 2, 15, 20, 0)),
                new AiplatformProviderAccountTraceWireResponse(
                        "3900000002222222",
                        null, null, null, null,
                        "volcengine", "https://ark.cn-beijing.volces.com/api/v3", "****ab12", true,
                        "700100", "运营·平台管理员", LocalDateTime.of(2026, 10, 20, 10, 0, 0)),
                new AiplatformProviderAccountTraceWireResponse(
                        "3900000004444444",
                        "deepseek", "https://api.deepseek.com", null, true,
                        null, null, null, null,
                        "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 1, 9, 30, 0))));

        var traces = providerAccountAppService.listTraces("volcengine");

        // 留痕三形映射：换归一痕（vendor 两侧各一值——volcengine→doubao，掩码同值）/
        // 创建痕（old 四件 null）/删除痕（new 四件 null）
        assertThat(traces).hasSize(3);
        assertThat(traces.get(0).oldVendor()).isEqualTo("volcengine");
        assertThat(traces.get(0).newVendor()).isEqualTo("doubao");
        assertThat(traces.get(0).oldApiKeyMasked()).isEqualTo("****ab12");
        assertThat(traces.get(0).newApiKeyMasked()).isEqualTo("****cd12");
        assertThat(traces.get(1).oldVendor()).isNull();
        assertThat(traces.get(1).oldBaseUrl()).isNull();
        assertThat(traces.get(1).oldEnabled()).isNull();
        assertThat(traces.get(1).newVendor()).isEqualTo("volcengine");
        assertThat(traces.get(1).newApiKeyMasked()).isEqualTo("****ab12");
        assertThat(traces.get(2).oldVendor()).isEqualTo("deepseek");
        assertThat(traces.get(2).newVendor()).isNull();
        assertThat(traces.get(2).newBaseUrl()).isNull();
        assertThat(traces.get(2).newApiKeyMasked()).isNull();
        assertThat(traces.get(2).newEnabled()).isNull();
        assertThat(traces.get(2).operatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 1, 9, 30, 0));
    }

    @Test
    void given_providerWiresWithBalanceFields_when_listAndDetail_then_eightBalanceFieldsMirroredNullsKept() {
        when(aiplatformClient.listProviderAccounts()).thenReturn(List.of(
                new AiplatformProviderAccountWireResponse(
                        "deepseek-2", "deepseek", "https://api.deepseek.com", null, true,
                        null, null, LocalDateTime.of(2026, 10, 20, 10, 0, 0),
                        false, new BigDecimal("100.0"), null, "CNY", null, false, false, null),
                providerAccountWire("****cd12")));
        when(aiplatformClient.getProviderAccount("volcengine")).thenReturn(providerAccountWire("****cd12"));

        var providers = providerAccountAppService.listProviders();
        var detail = providerAccountAppService.getProvider("volcengine");

        // 未查询账号：可空余额字段 null 原样（不伪装 0/false）、balanceQueryable false
        var unqueried = providers.get(0);
        assertThat(unqueried.balanceQueryable()).isFalse();
        assertThat(unqueried.balanceThreshold()).isEqualByComparingTo("100.0");
        assertThat(unqueried.balanceAmount()).isNull();
        assertThat(unqueried.balanceCurrency()).isEqualTo("CNY");
        assertThat(unqueried.balanceAvailable()).isNull();
        assertThat(unqueried.balanceLow()).isFalse();
        assertThat(unqueried.balanceRed()).isFalse();
        assertThat(unqueried.balanceCheckedAt()).isNull();
        // 已查询账号：八件逐字段映射
        assertThat(detail.balanceQueryable()).isTrue();
        assertThat(detail.balanceThreshold()).isEqualByComparingTo("100.0");
        assertThat(detail.balanceAmount()).isEqualByComparingTo("42.5");
        assertThat(detail.balanceCurrency()).isEqualTo("CNY");
        assertThat(detail.balanceAvailable()).isTrue();
        assertThat(detail.balanceLow()).isTrue();
        assertThat(detail.balanceRed()).isFalse();
        assertThat(detail.balanceCheckedAt()).isEqualTo(LocalDateTime.of(2026, 11, 2, 15, 20, 0));
    }

    @Test
    void given_balRefreshWire_when_refreshBalances_then_listMappedWithBalanceFields() {
        when(aiplatformClient.refreshProviderAccountBalances()).thenReturn(List.of(
                new AiplatformProviderAccountWireResponse(
                        "deepseek", "deepseek", "https://api.deepseek.com", "****9f2c", true,
                        "700210", "运营·余额管理员", LocalDateTime.of(2026, 12, 14, 9, 30, 0),
                        true, new BigDecimal("80.00"), new BigDecimal("42.5"), "CNY", true, true, false,
                        LocalDateTime.of(2026, 12, 14, 9, 30, 0))));

        var refreshed = providerAccountAppService.refreshProviderBalances();

        assertThat(refreshed).hasSize(1);
        var row = refreshed.get(0);
        assertThat(row.providerKey()).isEqualTo("deepseek");
        assertThat(row.balanceQueryable()).isTrue();
        assertThat(row.balanceThreshold()).isEqualByComparingTo("80.00");
        assertThat(row.balanceAmount()).isEqualByComparingTo("42.5");
        assertThat(row.balanceCurrency()).isEqualTo("CNY");
        assertThat(row.balanceAvailable()).isTrue();
        assertThat(row.balanceLow()).isTrue();
        assertThat(row.balanceRed()).isFalse();
        assertThat(row.balanceCheckedAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 9, 30, 0));
    }

    @Test
    void given_balanceAlertsWire_when_getBalanceAlerts_then_alertsMappedAndNullRecipientStaysNull() {
        when(aiplatformClient.getProviderAccountBalanceAlerts()).thenReturn(
                new AiplatformProviderAccountBalanceAlertsWireResponse(
                        null,
                        List.of(new AiplatformProviderAccountBalanceAlertsWireResponse.AlertEntryWire(
                                "deepseek", new BigDecimal("42.5"), "CNY", new BigDecimal("100.00"),
                                true, false, LocalDateTime.of(2026, 12, 14, 9, 0, 0)),
                                new AiplatformProviderAccountBalanceAlertsWireResponse.AlertEntryWire(
                                        "volcengine", new BigDecimal("0.0"), "CNY", new BigDecimal("50.00"),
                                        false, true, LocalDateTime.of(2026, 12, 14, 9, 0, 0)))));

        var alerts = providerAccountAppService.getBalanceAlerts();

        // recipientEmail null＝未配置原样透传（不伪装空串）
        assertThat(alerts.recipientEmail()).isNull();
        assertThat(alerts.alerts()).hasSize(2);
        var lowOnly = alerts.alerts().get(0);
        assertThat(lowOnly.providerKey()).isEqualTo("deepseek");
        assertThat(lowOnly.balanceAmount()).isEqualByComparingTo("42.5");
        assertThat(lowOnly.balanceCurrency()).isEqualTo("CNY");
        assertThat(lowOnly.balanceThreshold()).isEqualByComparingTo("100.00");
        assertThat(lowOnly.low()).isTrue();
        assertThat(lowOnly.red()).isFalse();
        assertThat(lowOnly.checkedAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 9, 0, 0));
        assertThat(alerts.alerts().get(1).low()).isFalse();
        assertThat(alerts.alerts().get(1).red()).isTrue();
    }

    @Test
    void given_settingsWires_when_getAndUpdateSettings_then_mappedAndCommandWirePreserved() {
        var settingsWire = new AiplatformProviderAccountBalanceAlertSettingsWireResponse(
                "ops@example.com", "700210", "运营·余额管理员",
                LocalDateTime.of(2026, 12, 14, 9, 30, 0));
        when(aiplatformClient.getProviderAccountBalanceAlertSettings()).thenReturn(
                new AiplatformProviderAccountBalanceAlertSettingsWireResponse(
                        null, null, null, LocalDateTime.of(2026, 12, 14, 9, 30, 0)));
        when(aiplatformClient.updateProviderAccountBalanceAlertSettings(
                any(AiplatformProviderAccountBalanceAlertSettingsWireRequest.class))).thenReturn(settingsWire);

        var read = providerAccountAppService.getBalanceAlertSettings();
        assertThat(read.recipientEmail()).isNull();
        assertThat(read.operatorId()).isNull();
        assertThat(read.operatorName()).isNull();
        assertThat(read.updatedAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 9, 30, 0));

        var updated = providerAccountAppService.updateBalanceAlertSettings(
                new AiplatformProviderAccountBalanceAlertSettingsCommand("ops@example.com"));
        assertThat(updated.recipientEmail()).isEqualTo("ops@example.com");
        assertThat(updated.operatorId()).isEqualTo("700210");
        assertThat(updated.operatorName()).isEqualTo("运营·余额管理员");
        assertThat(updated.updatedAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 9, 30, 0));
        verify(aiplatformClient).updateProviderAccountBalanceAlertSettings(
                new AiplatformProviderAccountBalanceAlertSettingsWireRequest("ops@example.com"));

        // 空串＝清空与 null 缺省肢原样透传到 wire（不代填不归一）
        providerAccountAppService.updateBalanceAlertSettings(
                new AiplatformProviderAccountBalanceAlertSettingsCommand(""));
        verify(aiplatformClient).updateProviderAccountBalanceAlertSettings(
                new AiplatformProviderAccountBalanceAlertSettingsWireRequest(""));
        providerAccountAppService.updateBalanceAlertSettings(
                new AiplatformProviderAccountBalanceAlertSettingsCommand(null));
        verify(aiplatformClient).updateProviderAccountBalanceAlertSettings(
                new AiplatformProviderAccountBalanceAlertSettingsWireRequest(null));
    }

    @Test
    void given_balanceAlertTraceWires_when_listBalanceAlertTraces_then_numericIdAndKindsMapped() {
        when(aiplatformClient.listProviderAccountBalanceAlertTraces()).thenReturn(List.of(
                new AiplatformProviderAccountBalanceAlertTraceWireResponse(
                        new BigInteger("700300000000002"), 2, "阈值", "deepseek",
                        "100.00", "80.00", "700210", "运营·余额管理员",
                        LocalDateTime.of(2026, 12, 14, 9, 30, 0)),
                new AiplatformProviderAccountBalanceAlertTraceWireResponse(
                        new BigInteger("700300000000001"), 1, "收件邮箱", null,
                        null, "ops@example.com", "700100", "运营·平台管理员",
                        LocalDateTime.of(2026, 12, 14, 9, 0, 0))));

        var traces = providerAccountAppService.listBalanceAlertTraces();

        assertThat(traces).hasSize(2);
        var threshold = traces.get(0);
        assertThat(threshold.id()).isEqualTo(new BigInteger("700300000000002"));
        assertThat(threshold.kind()).isEqualTo(2);
        assertThat(threshold.kindName()).isEqualTo("阈值");
        assertThat(threshold.providerKey()).isEqualTo("deepseek");
        assertThat(threshold.oldValue()).isEqualTo("100.00");
        assertThat(threshold.newValue()).isEqualTo("80.00");
        assertThat(threshold.operatorId()).isEqualTo("700210");
        assertThat(threshold.operatorName()).isEqualTo("运营·余额管理员");
        assertThat(threshold.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 9, 30, 0));
        var email = traces.get(1);
        assertThat(email.kind()).isEqualTo(1);
        assertThat(email.kindName()).isEqualTo("收件邮箱");
        assertThat(email.providerKey()).isNull();
        assertThat(email.oldValue()).isNull();
        assertThat(email.newValue()).isEqualTo("ops@example.com");
    }

    @Test
    void given_thresholdCommand_when_updateBalanceThreshold_then_wireRequestMappedAndAccountReceiptReturned() {
        when(aiplatformClient.updateProviderAccountBalanceThreshold(
                eq("volcengine"), any(AiplatformProviderAccountBalanceThresholdWireRequest.class)))
                .thenReturn(providerAccountWire("****cd12"));

        var receipt = providerAccountAppService.updateBalanceThreshold("volcengine",
                new AiplatformProviderAccountBalanceThresholdCommand(new BigDecimal("80.00")));

        ArgumentCaptor<AiplatformProviderAccountBalanceThresholdWireRequest> captor =
                ArgumentCaptor.forClass(AiplatformProviderAccountBalanceThresholdWireRequest.class);
        verify(aiplatformClient).updateProviderAccountBalanceThreshold(eq("volcengine"), captor.capture());
        assertThat(captor.getValue().threshold()).isEqualByComparingTo("80.00");
        // 回执＝该账号行（含 8 个余额字段）
        assertThat(receipt.providerKey()).isEqualTo("volcengine");
        assertThat(receipt.apiKeyMasked()).isEqualTo("****cd12");
        assertThat(receipt.balanceThreshold()).isEqualByComparingTo("100.0");
        assertThat(receipt.balanceCheckedAt()).isEqualTo(LocalDateTime.of(2026, 11, 2, 15, 20, 0));
    }

    @Test
    void given_prj107AndPrj108FromDownstream_when_balanceWrites_then_errorEnvelopesPassedThrough() {
        when(aiplatformClient.updateProviderAccountBalanceThreshold(
                eq("volcengine"), any(AiplatformProviderAccountBalanceThresholdWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":4107,\"message\":\"余额提醒阈值必须大于 0（元）：0\",\"data\":null}")));
        when(aiplatformClient.updateProviderAccountBalanceAlertSettings(
                any(AiplatformProviderAccountBalanceAlertSettingsWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":4108,\"message\":\"收件邮箱格式不对：not-an-email\",\"data\":null}")));

        assertThatThrownBy(() -> providerAccountAppService.updateBalanceThreshold("volcengine",
                new AiplatformProviderAccountBalanceThresholdCommand(BigDecimal.ZERO)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4107);
                    assertThat(upstream.getMessage()).isEqualTo("余额提醒阈值必须大于 0（元）：0");
                });
        assertThatThrownBy(() -> providerAccountAppService.updateBalanceAlertSettings(
                new AiplatformProviderAccountBalanceAlertSettingsCommand("not-an-email")))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4108);
                    assertThat(upstream.getMessage()).isEqualTo("收件邮箱格式不对：not-an-email");
                });
    }

    @Test
    void given_prj034FromDownstream_when_createProvider_then_operatorGuardPropagatedWithoutMapping() {
        when(aiplatformClient.createProviderAccount(any(AiplatformProviderAccountCreateWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":4034,\"message\":\"操作者不能为空\",\"data\":null}")));

        assertThatThrownBy(() -> providerAccountAppService.createProvider(
                new AiplatformProviderAccountCreateCommand(
                        "moonshot", null, "https://api.moonshot.cn/v1", null, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // PRJ_034 → HTTP 400 + 数字业务码 4034（写操作必留痕——缺操作者透传头由
                    // provider 域面守卫拦，admin 不拦）
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4034);
                    assertThat(upstream.getMessage()).isEqualTo("操作者不能为空");
                });
    }

    // ========== 模型配置域（#138，#137 阶段 1——替换 #111 B2 档位域）· 命令映射 + 配置行/留痕映射 + 错误信封透传 ==========

    /** 模型配置 wire 工厂：读面/回执共形——按参数出 modelName（升版后现值）与 displayName；thinkingEnabled 缺省开态代表面；inputModalities 代表值 text/image。 */
    private static AiplatformModelConfigWireResponse modelConfigWire(String modelName, String displayName) {
        return new AiplatformModelConfigWireResponse(
                "flash", "deepseek", modelName, displayName, true, true, List.of("text", "image"),
                "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 2, 15, 20, 0));
    }

    @Test
    void given_configWires_when_listAndDetail_then_configRowShapeMirrored() {
        when(aiplatformClient.listConfigs()).thenReturn(List.of(
                new AiplatformModelConfigWireResponse(
                        "pro", "deepseek", "deepseek-v4-pro",
                        "强模型档", true, false, List.of(), null, null,
                        LocalDateTime.of(2026, 11, 20, 13, 37, 22)),
                modelConfigWire("deepseek-v4-flash-ga-260731", "快模型档")));
        when(aiplatformClient.getConfig("flash")).thenReturn(
                modelConfigWire("deepseek-v4-flash-ga-261031", "快模型档"));

        var configs = modelConfigAppService.listConfigs();
        var detail = modelConfigAppService.getConfig("flash");

        // wire → 北向逐字段：配置行形态六要素（语义键/实际模型名/所属通道/显示名/启用态/
        // 深度思考开关）——enabled=true 键集即绑定下拉数据源与校验放行值域；种子行最近写者
        // null 如实在场
        assertThat(configs).hasSize(2);
        assertThat(configs.get(0).configKey()).isEqualTo("pro");
        assertThat(configs.get(0).displayName()).isEqualTo("强模型档");
        assertThat(configs.get(0).thinkingEnabled()).isFalse();
        // 读面 inputModalities 逐字段映射：空数组＝未填＝当作不支持看图
        assertThat(configs.get(0).inputModalities()).isEmpty();
        assertThat(configs.get(0).operatorId()).isNull();
        assertThat(configs.get(1).configKey()).isEqualTo("flash");
        assertThat(configs.get(1).modelName()).isEqualTo("deepseek-v4-flash-ga-260731");
        assertThat(configs.get(1).thinkingEnabled()).isTrue();
        assertThat(configs.get(1).inputModalities()).containsExactly("text", "image");
        assertThat(detail.providerKey()).isEqualTo("deepseek");
        assertThat(detail.modelName()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(detail.displayName()).isEqualTo("快模型档");
        assertThat(detail.enabled()).isTrue();
        assertThat(detail.inputModalities()).containsExactly("text", "image");
        assertThat(detail.operatorName()).isEqualTo("运营·智能体管理员");
        assertThat(detail.updatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 2, 15, 20, 0));
    }

    @Test
    void given_createCommand_when_createConfig_then_wireCommandMappedAndReceiptBound() {
        when(aiplatformClient.createConfig(any(AiplatformModelConfigCreateWireRequest.class)))
                .thenReturn(modelConfigWire("doubao-seed-2-1-flash-250615", null));

        // 「勾选入库」复用创建写口：modelName 填远端清单所选条目 modelId、语义键人工命名
        var receipt = modelConfigAppService.createConfig(new AiplatformModelConfigCreateCommand(
                "doubao-lite", "deepseek", "doubao-seed-2-1-flash-250615", null, null, null, null));

        // 北向七字段 → wire 七字段逐字段映射（displayName/两开关装箱 null 透传＝
        // 回落语义键/provider 缺省 true·false；inputModalities null 原样透传——不代填空数组）
        ArgumentCaptor<AiplatformModelConfigCreateWireRequest> createCaptor =
                ArgumentCaptor.forClass(AiplatformModelConfigCreateWireRequest.class);
        verify(aiplatformClient).createConfig(createCaptor.capture());
        assertThat(createCaptor.getValue()).isEqualTo(new AiplatformModelConfigCreateWireRequest(
                "doubao-lite", "deepseek", "doubao-seed-2-1-flash-250615", null, null, null, null));

        // 创建回执映射（与 GET 同形）
        assertThat(receipt.modelName()).isEqualTo("doubao-seed-2-1-flash-250615");
        assertThat(receipt.enabled()).isTrue();
        assertThat(receipt.thinkingEnabled()).isTrue();
        assertThat(receipt.inputModalities()).containsExactly("text", "image");
    }

    @Test
    void given_createCommandWithThinkingOn_when_createConfig_then_thinkingLimbCarriedToWire() {
        when(aiplatformClient.createConfig(any(AiplatformModelConfigCreateWireRequest.class)))
                .thenReturn(modelConfigWire("deepseek-flash", "快模型档"));

        // 显式开思考（#370：开态影响首轮延迟/质量/token，按档细测后开启）——显式 true 原样出站
        modelConfigAppService.createConfig(new AiplatformModelConfigCreateCommand(
                "flash-pro", "deepseek", "deepseek-flash", "快模型档", true, true,
                List.of("text", "image")));

        ArgumentCaptor<AiplatformModelConfigCreateWireRequest> createCaptor =
                ArgumentCaptor.forClass(AiplatformModelConfigCreateWireRequest.class);
        verify(aiplatformClient).createConfig(createCaptor.capture());
        assertThat(createCaptor.getValue().thinkingEnabled()).isTrue();
        assertThat(createCaptor.getValue().enabled()).isTrue();
        assertThat(createCaptor.getValue().inputModalities()).containsExactly("text", "image");
    }

    @Test
    void given_updateCommandWithDefaultedLimbs_when_updateConfig_then_displayNameClearsAndTwoSwitchesKeepCurrent() {
        when(aiplatformClient.updateConfig(eq("flash"), any(AiplatformModelConfigUpdateWireRequest.class)))
                .thenReturn(modelConfigWire("deepseek-v4-flash-ga-261031", null));

        // 只升模型版本：displayName null＝终态清空回落语义键（区别于通道 apiKey 的
        // 「null＝保持现值」）；enabled/thinkingEnabled null＝保持现值——三可空肢在 wire 上保真
        var receipt = modelConfigAppService.updateConfig("flash",
                new AiplatformModelConfigUpdateCommand("deepseek",
                        "deepseek-v4-flash-ga-261031", null, null, null, null));

        ArgumentCaptor<AiplatformModelConfigUpdateWireRequest> updateCaptor =
                ArgumentCaptor.forClass(AiplatformModelConfigUpdateWireRequest.class);
        verify(aiplatformClient).updateConfig(eq("flash"), updateCaptor.capture());
        assertThat(updateCaptor.getValue()).isEqualTo(new AiplatformModelConfigUpdateWireRequest(
                "deepseek", "deepseek-v4-flash-ga-261031", null, null, null, null));

        // 更新回执映射（升版后现值——清显示名如实 null；thinkingEnabled 原生 boolean 直通；
        // inputModalities 逐字段直通）
        assertThat(receipt.modelName()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(receipt.displayName()).isNull();
        assertThat(receipt.thinkingEnabled()).isTrue();
        assertThat(receipt.inputModalities()).containsExactly("text", "image");
    }

    @Test
    void given_updateCommandWithExplicitThinkingOff_when_updateConfig_then_thinkingLimbCarriedToWire() {
        when(aiplatformClient.updateConfig(eq("flash"), any(AiplatformModelConfigUpdateWireRequest.class)))
                .thenReturn(modelConfigWire("deepseek-v4-flash-ga-261031", "快模型档"));

        // 显式关思考（停用＋关思考两开关显式翻转——显式 false 原样出站，不被缺省吃掉）
        modelConfigAppService.updateConfig("flash",
                new AiplatformModelConfigUpdateCommand("deepseek",
                        "deepseek-v4-flash-ga-261031", "快模型档", false, false,
                        List.of("text")));

        ArgumentCaptor<AiplatformModelConfigUpdateWireRequest> updateCaptor =
                ArgumentCaptor.forClass(AiplatformModelConfigUpdateWireRequest.class);
        verify(aiplatformClient).updateConfig(eq("flash"), updateCaptor.capture());
        assertThat(updateCaptor.getValue().enabled()).isFalse();
        assertThat(updateCaptor.getValue().thinkingEnabled()).isFalse();
        assertThat(updateCaptor.getValue().inputModalities()).containsExactly("text");
    }

    @Test
    void given_updateCommandWithNullVsEmptyInputModalities_when_updateConfig_then_wireKeepsNullAndEmptyDistinct() {
        when(aiplatformClient.updateConfig(eq("flash"), any(AiplatformModelConfigUpdateWireRequest.class)))
                .thenReturn(modelConfigWire("deepseek-v4-flash-ga-261031", "快模型档"));

        // null＝保持现值、[]＝清空为不支持——两态原样映射到 wire，不归一不代填（#711）
        modelConfigAppService.updateConfig("flash",
                new AiplatformModelConfigUpdateCommand("deepseek",
                        "deepseek-v4-flash-ga-261031", "快模型档", null, null, null));
        modelConfigAppService.updateConfig("flash",
                new AiplatformModelConfigUpdateCommand("deepseek",
                        "deepseek-v4-flash-ga-261031", "快模型档", null, null, List.of()));

        ArgumentCaptor<AiplatformModelConfigUpdateWireRequest> updateCaptor =
                ArgumentCaptor.forClass(AiplatformModelConfigUpdateWireRequest.class);
        verify(aiplatformClient, org.mockito.Mockito.times(2))
                .updateConfig(eq("flash"), updateCaptor.capture());
        var calls = updateCaptor.getAllValues();
        assertThat(calls).hasSize(2);
        assertThat(calls).anySatisfy(wire -> assertThat(wire.inputModalities()).isNull());
        assertThat(calls).anySatisfy(wire -> assertThat(wire.inputModalities()).isNotNull().isEmpty());
    }

    @Test
    void given_configKey_when_deleteConfig_then_delegatedToClient() {
        modelConfigAppService.deleteConfig("flash");

        // 删除纯委托（无命令体无回执面——信封即回执）；绑定引用拦截 PRJ_073 归 provider 裁决
        verify(aiplatformClient).deleteConfig("flash");
    }

    @Test
    void given_traceWires_when_listConfigTraces_then_fourFormsAndCreateDeleteNullShapesMapped() {
        when(aiplatformClient.listConfigTraces("flash")).thenReturn(List.of(
                new AiplatformModelConfigTraceWireResponse(
                        "3910000006666666",
                        "deepseek", "deepseek-v4-flash-ga-260731", "快模型档", true, false,
                        List.of("text", "image"),
                        "deepseek", "deepseek-v4-flash-ga-260731", null, true, false,
                        List.of("text", "image"),
                        "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 2, 15, 20, 0)),
                new AiplatformModelConfigTraceWireResponse(
                        "3910000005555555",
                        "deepseek", "deepseek-v4-flash-ga-260501", "快模型档", true, false,
                        List.of("text"),
                        "deepseek", "deepseek-v4-flash-ga-260731", "快模型档", true, true,
                        List.of("text", "image"),
                        "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 2, 15, 0, 0)),
                new AiplatformModelConfigTraceWireResponse(
                        "3910000004444444",
                        null, null, null, null, null, null,
                        "deepseek", "deepseek-v4-flash-ga-260501", "快模型档", true, false,
                        List.of("text"),
                        "700100", "运营·平台管理员", LocalDateTime.of(2026, 10, 20, 10, 0, 0)),
                new AiplatformModelConfigTraceWireResponse(
                        "3910000007777777",
                        "deepseek", "deepseek-v4-flash-ga-260731", null, true, true,
                        List.of("text", "image"),
                        null, null, null, null, null, null,
                        "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 1, 9, 30, 0))));

        var traces = modelConfigAppService.listTraces("flash");

        // 留痕四形映射：清显示名痕（newDisplayName null＝本次清空）/开思考痕（thinkingEnabled
        // false→true 两侧异值——#370 开关跟配置走）/创建痕（old 五件 null）/删除痕（new 五件 null）
        assertThat(traces).hasSize(4);
        assertThat(traces.get(0).oldDisplayName()).isEqualTo("快模型档");
        assertThat(traces.get(0).newDisplayName()).isNull();
        assertThat(traces.get(0).oldInputModalities()).containsExactly("text", "image");
        assertThat(traces.get(0).newInputModalities()).containsExactly("text", "image");
        assertThat(traces.get(1).oldThinkingEnabled()).isFalse();
        assertThat(traces.get(1).newThinkingEnabled()).isTrue();
        assertThat(traces.get(1).oldInputModalities()).containsExactly("text");
        assertThat(traces.get(1).newInputModalities()).containsExactly("text", "image");
        assertThat(traces.get(1).oldModelName()).isEqualTo("deepseek-v4-flash-ga-260501");
        assertThat(traces.get(1).newModelName()).isEqualTo("deepseek-v4-flash-ga-260731");
        assertThat(traces.get(2).oldProviderKey()).isNull();
        assertThat(traces.get(2).oldEnabled()).isNull();
        assertThat(traces.get(2).oldThinkingEnabled()).isNull();
        assertThat(traces.get(2).oldInputModalities()).isNull();
        assertThat(traces.get(2).newModelName()).isEqualTo("deepseek-v4-flash-ga-260501");
        assertThat(traces.get(2).newThinkingEnabled()).isFalse();
        assertThat(traces.get(2).newInputModalities()).containsExactly("text");
        assertThat(traces.get(3).newProviderKey()).isNull();
        assertThat(traces.get(3).newModelName()).isNull();
        assertThat(traces.get(3).newEnabled()).isNull();
        assertThat(traces.get(3).newThinkingEnabled()).isNull();
        assertThat(traces.get(3).newInputModalities()).isNull();
        assertThat(traces.get(3).oldThinkingEnabled()).isTrue();
        assertThat(traces.get(3).oldInputModalities()).containsExactly("text", "image");
        assertThat(traces.get(3).operatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 1, 9, 30, 0));
    }

    @Test
    void given_prj034FromDownstream_when_createConfig_then_operatorGuardPropagatedWithoutMapping() {
        when(aiplatformClient.createConfig(any(AiplatformModelConfigCreateWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":4034,\"message\":\"操作者不能为空\",\"data\":null}")));

        assertThatThrownBy(() -> modelConfigAppService.createConfig(new AiplatformModelConfigCreateCommand(
                "doubao-lite", "deepseek", "doubao-seed-2-1-flash-250615", null, null, null, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // PRJ_034 → HTTP 400 + 数字业务码 4034（写操作必留痕——缺操作者透传头由
                    // provider 域面守卫拦，admin 不拦；同通道创建口形制）
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4034);
                    assertThat(upstream.getMessage()).isEqualTo("操作者不能为空");
                });
    }

    // ========== 候选队列（#139，#137 阶段 2——模型配置子资源）· 命令映射 + 候选行/留痕映射 + 错误信封透传 ==========

    /** 候选行 wire 工厂：按队列序/通道/模型名/启停参数化——种子镜像行写者两肢 null、其余写者运维代表面。 */
    private static AiplatformModelConfigCandidateWireResponse candidateWire(
            int priority, String providerKey, String modelName, boolean enabled, String operatorId) {
        return new AiplatformModelConfigCandidateWireResponse(
                priority, providerKey, modelName, enabled, operatorId,
                operatorId == null ? null : "运营·候选队列管理员",
                LocalDateTime.of(2026, 12, 1, 10, 45, 0));
    }

    @Test
    void given_candidateWires_when_listCandidates_then_queueShapeMirroredInProviderOrder() {
        when(aiplatformClient.listConfigCandidates("flash")).thenReturn(List.of(
                candidateWire(1, "deepseek", "deepseek-flash", true, null),
                candidateWire(2, "deepseek", "deepseek-v4-flash-ga-261201", true, "700214"),
                candidateWire(3, "deepseek-2", "deepseek-v4-pro", false, "700214")));

        var candidates = candidateAppService.listCandidates("flash");

        // wire → 北向逐字段：队列序/通道/实际模型名/行级启停＋最近写者——provider 序即队列序
        // （priority 升序），admin 不重排；停用行如实在场（含停用行——启停过滤是装配语义）
        assertThat(candidates).hasSize(3);
        assertThat(candidates.get(0).priority()).isEqualTo(1);
        assertThat(candidates.get(0).providerKey()).isEqualTo("deepseek");
        assertThat(candidates.get(0).modelName()).isEqualTo("deepseek-flash");
        assertThat(candidates.get(0).enabled()).isTrue();
        assertThat(candidates.get(0).operatorId()).isNull();
        assertThat(candidates.get(1).priority()).isEqualTo(2);
        assertThat(candidates.get(1).modelName()).isEqualTo("deepseek-v4-flash-ga-261201");
        assertThat(candidates.get(1).operatorName()).isEqualTo("运营·候选队列管理员");
        assertThat(candidates.get(2).priority()).isEqualTo(3);
        assertThat(candidates.get(2).providerKey()).isEqualTo("deepseek-2");
        assertThat(candidates.get(2).enabled()).isFalse();
        assertThat(candidates.get(2).updatedAt()).isEqualTo(LocalDateTime.of(2026, 12, 1, 10, 45, 0));
    }

    @Test
    void given_createCommand_when_addCandidate_then_wireCommandMappedAndQueueReceiptBound() {
        when(aiplatformClient.addConfigCandidate(eq("flash"), any(AiplatformModelConfigCandidateCreateWireRequest.class)))
                .thenReturn(List.of(
                        candidateWire(1, "deepseek", "deepseek-flash", true, null),
                        candidateWire(2, "deepseek-2", "deepseek-flash", true, "700214")));

        // 插位到 2：显式 priority、enabled 缺省（provider 缺省 true）
        var receipt = candidateAppService.addCandidate("flash", new AiplatformModelConfigCandidateCreateCommand(
                "deepseek-2", "deepseek-flash", 2, null));

        // 北向四字段 → wire 四字段逐字段映射（priority Integer/enabled Boolean 装箱 null 透传＝
        // provider 缺省——字段不完整/通道不存在/身份重复守卫归 provider）
        ArgumentCaptor<AiplatformModelConfigCandidateCreateWireRequest> createCaptor =
                ArgumentCaptor.forClass(AiplatformModelConfigCandidateCreateWireRequest.class);
        verify(aiplatformClient).addConfigCandidate(eq("flash"), createCaptor.capture());
        assertThat(createCaptor.getValue()).isEqualTo(new AiplatformModelConfigCandidateCreateWireRequest(
                "deepseek-2", "deepseek-flash", 2, null));

        // 回执＝整队列（与 GET 清单同形——编排结果一次可见）
        assertThat(receipt).hasSize(2);
        assertThat(receipt.get(1).priority()).isEqualTo(2);
        assertThat(receipt.get(1).providerKey()).isEqualTo("deepseek-2");
        assertThat(receipt.get(1).enabled()).isTrue();
    }

    @Test
    void given_createCommandWithDefaults_when_addCandidate_then_nullLimbsCarriedToWire() {
        when(aiplatformClient.addConfigCandidate(eq("flash"), any(AiplatformModelConfigCandidateCreateWireRequest.class)))
                .thenReturn(List.of(candidateWire(1, "deepseek", "deepseek-flash", true, null)));

        // 追加队尾（priority 缺省）＋缺省启用（enabled 缺省）：两肢装箱 null 原样出站——原生类型
        // 会把 priority 绑成 0（越界 400 PRJ_090）、enabled 绑成 false（入队即不参队）
        candidateAppService.addCandidate("flash", new AiplatformModelConfigCandidateCreateCommand(
                "deepseek-2", "deepseek-flash", null, null));

        ArgumentCaptor<AiplatformModelConfigCandidateCreateWireRequest> createCaptor =
                ArgumentCaptor.forClass(AiplatformModelConfigCandidateCreateWireRequest.class);
        verify(aiplatformClient).addConfigCandidate(eq("flash"), createCaptor.capture());
        assertThat(createCaptor.getValue().priority()).isNull();
        assertThat(createCaptor.getValue().enabled()).isNull();
        assertThat(createCaptor.getValue().providerKey()).isEqualTo("deepseek-2");
    }

    @Test
    void given_updateCommandWithDefaultedLimbs_when_updateCandidate_then_fourLimbsKeepCurrentOnWire() {
        when(aiplatformClient.updateConfigCandidate(eq("flash"), eq(2),
                any(AiplatformModelConfigCandidateUpdateWireRequest.class)))
                .thenReturn(List.of(
                        candidateWire(1, "deepseek", "deepseek-flash", true, null),
                        candidateWire(2, "deepseek", "deepseek-v4-flash-ga-261201", false, "700214")));

        // 只启停：providerKey/modelName/priority 缺省——null＝保持现值/原地（改是寻址动词缺省不动位，
        // 与创建的「缺省＝队尾」不同属）；可空肢在 wire 上保真，不臆造默认值
        var receipt = candidateAppService.updateCandidate("flash", 2,
                new AiplatformModelConfigCandidateUpdateCommand(null, null, false, null));

        ArgumentCaptor<AiplatformModelConfigCandidateUpdateWireRequest> updateCaptor =
                ArgumentCaptor.forClass(AiplatformModelConfigCandidateUpdateWireRequest.class);
        verify(aiplatformClient).updateConfigCandidate(eq("flash"), eq(2), updateCaptor.capture());
        assertThat(updateCaptor.getValue()).isEqualTo(new AiplatformModelConfigCandidateUpdateWireRequest(
                null, null, false, null));

        // 更新回执＝整队列（队列序 2 行级停用如实）
        assertThat(receipt).hasSize(2);
        assertThat(receipt.get(1).enabled()).isFalse();
    }

    @Test
    void given_updateCommandWithMoveToHead_when_updateCandidate_then_priorityLimbCarriedAndAddressPassedThrough() {
        when(aiplatformClient.updateConfigCandidate(eq("flash"), eq(3),
                any(AiplatformModelConfigCandidateUpdateWireRequest.class)))
                .thenReturn(List.of(
                        candidateWire(1, "deepseek-2", "deepseek-v4-pro", true, "700214"),
                        candidateWire(2, "deepseek", "deepseek-flash", true, null)));

        // 移动到队头（priority 1＝配置行现列镜像跟随）：寻址 3 透传到客户端、移动目标 priority 出站
        candidateAppService.updateCandidate("flash", 3,
                new AiplatformModelConfigCandidateUpdateCommand(null, null, null, 1));

        ArgumentCaptor<AiplatformModelConfigCandidateUpdateWireRequest> updateCaptor =
                ArgumentCaptor.forClass(AiplatformModelConfigCandidateUpdateWireRequest.class);
        verify(aiplatformClient).updateConfigCandidate(eq("flash"), eq(3), updateCaptor.capture());
        assertThat(updateCaptor.getValue().priority()).isEqualTo(1);
        assertThat(updateCaptor.getValue().enabled()).isNull();
    }

    @Test
    void given_priority_when_deleteCandidate_then_delegatedAndQueueReceiptMapped() {
        when(aiplatformClient.deleteConfigCandidate("flash", 3)).thenReturn(List.of(
                candidateWire(1, "deepseek", "deepseek-flash", true, null),
                candidateWire(2, "deepseek", "deepseek-v4-flash-ga-261201", true, "700214")));

        var receipt = candidateAppService.deleteCandidate("flash", 3);

        // 删除委托（无命令体）＋回执＝整队列压实结果（非 void——区别于配置删除口）；最后候选
        // 不可删 PRJ_092 归 provider 裁决
        verify(aiplatformClient).deleteConfigCandidate("flash", 3);
        assertThat(receipt).hasSize(2);
        assertThat(receipt.get(1).priority()).isEqualTo(2);
        assertThat(receipt.get(1).modelName()).isEqualTo("deepseek-v4-flash-ga-261201");
    }

    @Test
    void given_traceWires_when_listTraces_then_fourFormsAndCreateDeleteNullShapesMapped() {
        when(aiplatformClient.listConfigCandidateTraces("flash")).thenReturn(List.of(
                new AiplatformModelConfigCandidateTraceWireResponse(
                        "3920000007777777", 2, "deepseek", "deepseek-v4-flash-ga-261031", true,
                        null, null, null, null,
                        "700214", "运营·候选队列管理员", LocalDateTime.of(2026, 12, 1, 10, 45, 0)),
                new AiplatformModelConfigCandidateTraceWireResponse(
                        "3920000006666666", null, null, null, null,
                        2, "deepseek", "deepseek-v4-flash-ga-261201", true,
                        "700214", "运营·候选队列管理员", LocalDateTime.of(2026, 12, 1, 10, 45, 0)),
                new AiplatformModelConfigCandidateTraceWireResponse(
                        "3920000005555555", 3, "deepseek-2", "deepseek-v4-pro", true,
                        3, "deepseek-2", "deepseek-v4-pro", false,
                        "700214", "运营·候选队列管理员", LocalDateTime.of(2026, 12, 1, 10, 30, 0)),
                new AiplatformModelConfigCandidateTraceWireResponse(
                        "3920000004444444", 2, "deepseek-2", "deepseek-v4-pro", true,
                        3, "deepseek-2", "deepseek-v4-pro", true,
                        "700214", "运营·候选队列管理员", LocalDateTime.of(2026, 12, 1, 9, 45, 0))));

        var traces = candidateAppService.listTraces("flash");

        // 留痕四形映射：删除痕（new 四件 null）/新增痕（old 四件 null）/启停痕（priority 同值
        // enabled 翻转）/移动痕（priority 2→3、enabled 同值）——Integer/Boolean 装箱直通
        assertThat(traces).hasSize(4);
        assertThat(traces.get(0).oldPriority()).isEqualTo(2);
        assertThat(traces.get(0).newPriority()).isNull();
        assertThat(traces.get(0).newEnabled()).isNull();
        assertThat(traces.get(1).oldPriority()).isNull();
        assertThat(traces.get(1).oldEnabled()).isNull();
        assertThat(traces.get(1).newPriority()).isEqualTo(2);
        assertThat(traces.get(1).newModelName()).isEqualTo("deepseek-v4-flash-ga-261201");
        assertThat(traces.get(2).oldPriority()).isEqualTo(3);
        assertThat(traces.get(2).newPriority()).isEqualTo(3);
        assertThat(traces.get(2).oldEnabled()).isTrue();
        assertThat(traces.get(2).newEnabled()).isFalse();
        assertThat(traces.get(2).operatedAt()).isEqualTo(LocalDateTime.of(2026, 12, 1, 10, 30, 0));
        assertThat(traces.get(3).oldPriority()).isEqualTo(2);
        assertThat(traces.get(3).newPriority()).isEqualTo(3);
        assertThat(traces.get(3).oldModelName()).isEqualTo(traces.get(3).newModelName());
        assertThat(traces.get(3).operatorName()).isEqualTo("运营·候选队列管理员");
    }

    @Test
    void given_prj091FromDownstream_when_addCandidate_then_duplicateGuardPropagatedWithoutMapping() {
        when(aiplatformClient.addConfigCandidate(eq("flash"), any(AiplatformModelConfigCandidateCreateWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":4091,\"message\":\"候选已在队列：deepseek:deepseek-flash（同通道×同模型的重复候选无备胎价值——换实际模型名或通道）\","
                                + "\"data\":null}")));

        assertThatThrownBy(() -> candidateAppService.addCandidate("flash",
                new AiplatformModelConfigCandidateCreateCommand("deepseek", "deepseek-flash", null, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // PRJ_091 → HTTP 409 + 数字业务码 4091（候选身份队列内唯一——同故障物理单元
                    // 无备胎价值；身份比对面在 provider，BFF 不前置查询不代判）
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(4091);
                    assertThat(upstream.getMessage())
                            .isEqualTo("候选已在队列：deepseek:deepseek-flash（同通道×同模型的重复候选无备胎价值——换实际模型名或通道）");
                });
    }

    // ========== 能力配置（#152，父 spec #149 阶段 3——镜像 aiplatform #708）· 六端点映射 + 命令缺省保真 + 回执映射 + 错误透传 ==========

    private static AiplatformCapabilityCandidateWireResponse capabilityCandidateWire(
            int priority, String providerKey, boolean enabled, String operatorId) {
        return new AiplatformCapabilityCandidateWireResponse(
                priority, providerKey, providerKey, "https://api." + providerKey + ".com",
                "****ab12", enabled, operatorId,
                operatorId == null ? null : "运营·能力配置管理员",
                LocalDateTime.of(2026, 12, 14, 9, 0, 0));
    }

    @Test
    void given_capabilityConfigWires_when_listCapabilities_then_twoCapabilitiesAndCandidateQueuesMirrored() {
        when(aiplatformClient.listCapabilityConfigs()).thenReturn(List.of(
                new AiplatformCapabilityConfigWireResponse("web_search", "联网搜索", List.of(
                        capabilityCandidateWire(1, "deepseek", true, null),
                        capabilityCandidateWire(2, "bocha", false, "700220"))),
                new AiplatformCapabilityConfigWireResponse("web_fetch", "网页抓取", List.of(
                        capabilityCandidateWire(1, "bocha", true, "700220")))));

        var capabilities = capabilityConfigAppService.listCapabilities();

        // wire → 北向逐字段：capacityKey/displayName/candidates 队列逐行直通（provider 序即队列序）
        assertThat(capabilities).hasSize(2);
        var webSearch = capabilities.get(0);
        assertThat(webSearch.capabilityKey()).isEqualTo("web_search");
        assertThat(webSearch.displayName()).isEqualTo("联网搜索");
        assertThat(webSearch.candidates()).hasSize(2);
        var head = webSearch.candidates().get(0);
        assertThat(head.priority()).isEqualTo(1);
        assertThat(head.providerKey()).isEqualTo("deepseek");
        assertThat(head.vendor()).isEqualTo("deepseek");
        assertThat(head.baseUrl()).isEqualTo("https://api.deepseek.com");
        assertThat(head.apiKeyMasked()).isEqualTo("****ab12");
        assertThat(head.enabled()).isTrue();
        assertThat(head.operatorId()).isNull();
        assertThat(head.operatorName()).isNull();
        assertThat(head.updatedAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 9, 0, 0));
        var disabled = webSearch.candidates().get(1);
        assertThat(disabled.priority()).isEqualTo(2);
        assertThat(disabled.providerKey()).isEqualTo("bocha");
        assertThat(disabled.enabled()).isFalse();
        assertThat(disabled.operatorName()).isEqualTo("运营·能力配置管理员");
        var webFetch = capabilities.get(1);
        assertThat(webFetch.capabilityKey()).isEqualTo("web_fetch");
        assertThat(webFetch.candidates()).hasSize(1);
    }

    @Test
    void given_capabilityCandidatesWires_when_listCapabilityCandidates_then_queueShapeMirrored() {
        when(aiplatformClient.listCapabilityCandidates("web_search")).thenReturn(List.of(
                capabilityCandidateWire(1, "deepseek", true, null),
                capabilityCandidateWire(2, "bocha", false, "700220")));

        var candidates = capabilityConfigAppService.listCandidates("web_search");

        assertThat(candidates).hasSize(2);
        assertThat(candidates.get(0).priority()).isEqualTo(1);
        assertThat(candidates.get(0).providerKey()).isEqualTo("deepseek");
        assertThat(candidates.get(0).apiKeyMasked()).isEqualTo("****ab12");
        assertThat(candidates.get(1).priority()).isEqualTo(2);
        assertThat(candidates.get(1).enabled()).isFalse();
        assertThat(candidates.get(1).vendor()).isEqualTo("bocha");
        assertThat(candidates.get(1).baseUrl()).isEqualTo("https://api.bocha.com");
    }

    @Test
    void given_capabilityCreateCommand_when_addCapabilityCandidate_then_wireCommandMappedAndQueueReceiptBound() {
        when(aiplatformClient.addCapabilityCandidate(eq("web_search"),
                any(AiplatformCapabilityCandidateCreateWireRequest.class)))
                .thenReturn(List.of(
                        capabilityCandidateWire(1, "deepseek", true, null),
                        capabilityCandidateWire(2, "bocha", false, "700220")));

        var receipt = capabilityConfigAppService.addCandidate("web_search",
                new AiplatformCapabilityCandidateCreateCommand("bocha", 2, false));

        ArgumentCaptor<AiplatformCapabilityCandidateCreateWireRequest> createCaptor =
                ArgumentCaptor.forClass(AiplatformCapabilityCandidateCreateWireRequest.class);
        verify(aiplatformClient).addCapabilityCandidate(eq("web_search"), createCaptor.capture());
        assertThat(createCaptor.getValue()).isEqualTo(
                new AiplatformCapabilityCandidateCreateWireRequest("bocha", 2, false));
        assertThat(receipt).hasSize(2);
        assertThat(receipt.get(1).priority()).isEqualTo(2);
        assertThat(receipt.get(1).providerKey()).isEqualTo("bocha");
        assertThat(receipt.get(1).enabled()).isFalse();
    }

    @Test
    void given_capabilityCreateCommandWithDefaults_when_addCapabilityCandidate_then_nullLimbsCarriedToWire() {
        when(aiplatformClient.addCapabilityCandidate(eq("web_search"),
                any(AiplatformCapabilityCandidateCreateWireRequest.class)))
                .thenReturn(List.of(capabilityCandidateWire(1, "deepseek", true, null)));

        capabilityConfigAppService.addCandidate("web_search",
                new AiplatformCapabilityCandidateCreateCommand("bocha", null, null));

        ArgumentCaptor<AiplatformCapabilityCandidateCreateWireRequest> createCaptor =
                ArgumentCaptor.forClass(AiplatformCapabilityCandidateCreateWireRequest.class);
        verify(aiplatformClient).addCapabilityCandidate(eq("web_search"), createCaptor.capture());
        assertThat(createCaptor.getValue().providerKey()).isEqualTo("bocha");
        assertThat(createCaptor.getValue().priority()).isNull();
        assertThat(createCaptor.getValue().enabled()).isNull();
    }

    @Test
    void given_capabilityUpdateCommandWithDefaultedLimbs_when_updateCapabilityCandidate_then_threeLimbsKeepCurrentOnWire() {
        when(aiplatformClient.updateCapabilityCandidate(eq("web_search"), eq(2),
                any(AiplatformCapabilityCandidateUpdateWireRequest.class)))
                .thenReturn(List.of(
                        capabilityCandidateWire(1, "deepseek", true, null),
                        capabilityCandidateWire(2, "bocha", false, "700220")));

        var receipt = capabilityConfigAppService.updateCandidate("web_search", 2,
                new AiplatformCapabilityCandidateUpdateCommand(null, false, null));

        ArgumentCaptor<AiplatformCapabilityCandidateUpdateWireRequest> updateCaptor =
                ArgumentCaptor.forClass(AiplatformCapabilityCandidateUpdateWireRequest.class);
        verify(aiplatformClient).updateCapabilityCandidate(eq("web_search"), eq(2), updateCaptor.capture());
        assertThat(updateCaptor.getValue()).isEqualTo(
                new AiplatformCapabilityCandidateUpdateWireRequest(null, false, null));
        assertThat(receipt).hasSize(2);
        assertThat(receipt.get(1).enabled()).isFalse();
    }

    @Test
    void given_capabilityUpdateCommandWithMoveToHead_when_updateCapabilityCandidate_then_priorityLimbCarriedAndAddressPassedThrough() {
        when(aiplatformClient.updateCapabilityCandidate(eq("web_search"), eq(2),
                any(AiplatformCapabilityCandidateUpdateWireRequest.class)))
                .thenReturn(List.of(
                        capabilityCandidateWire(1, "bocha", true, "700220"),
                        capabilityCandidateWire(2, "deepseek", true, null)));

        capabilityConfigAppService.updateCandidate("web_search", 2,
                new AiplatformCapabilityCandidateUpdateCommand(null, null, 1));

        ArgumentCaptor<AiplatformCapabilityCandidateUpdateWireRequest> updateCaptor =
                ArgumentCaptor.forClass(AiplatformCapabilityCandidateUpdateWireRequest.class);
        verify(aiplatformClient).updateCapabilityCandidate(eq("web_search"), eq(2), updateCaptor.capture());
        assertThat(updateCaptor.getValue().providerKey()).isNull();
        assertThat(updateCaptor.getValue().enabled()).isNull();
        assertThat(updateCaptor.getValue().priority()).isEqualTo(1);
    }

    @Test
    void given_capabilityPriority_when_deleteCapabilityCandidate_then_delegatedAndQueueReceiptMapped() {
        when(aiplatformClient.deleteCapabilityCandidate("web_search", 2)).thenReturn(List.of(
                capabilityCandidateWire(1, "deepseek", true, null)));

        var receipt = capabilityConfigAppService.deleteCandidate("web_search", 2);

        verify(aiplatformClient).deleteCapabilityCandidate("web_search", 2);
        assertThat(receipt).hasSize(1);
        assertThat(receipt.get(0).providerKey()).isEqualTo("deepseek");
    }

    @Test
    void given_capabilityTraceWires_when_listCapabilityTraces_then_threeFormsMapped() {
        when(aiplatformClient.listCapabilityCandidateTraces("web_search")).thenReturn(List.of(
                new AiplatformCapabilityCandidateTraceWireResponse(
                        "3930000003333333", 2, "bocha", true, 2, "bocha", false,
                        "700220", "运营·能力配置管理员", LocalDateTime.of(2026, 12, 14, 9, 0, 0)),
                new AiplatformCapabilityCandidateTraceWireResponse(
                        "3930000002222222", null, null, null, 2, "bocha", true,
                        "700220", "运营·能力配置管理员", LocalDateTime.of(2026, 12, 14, 8, 30, 0)),
                new AiplatformCapabilityCandidateTraceWireResponse(
                        "3930000001111111", 2, "bocha", false, null, null, null,
                        "700220", "运营·能力配置管理员", LocalDateTime.of(2026, 12, 14, 8, 0, 0))));

        var traces = capabilityConfigAppService.listTraces("web_search");

        // 留痕三形映射：启停痕（enabled 翻转）/新增痕（old 全 null）/删除痕（new 全 null）
        assertThat(traces).hasSize(3);
        assertThat(traces.get(0).id()).isEqualTo("3930000003333333");
        assertThat(traces.get(0).oldEnabled()).isTrue();
        assertThat(traces.get(0).newEnabled()).isFalse();
        assertThat(traces.get(0).operatedAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 9, 0, 0));
        assertThat(traces.get(1).oldPriority()).isNull();
        assertThat(traces.get(1).newPriority()).isEqualTo(2);
        assertThat(traces.get(1).newProviderKey()).isEqualTo("bocha");
        assertThat(traces.get(2).oldPriority()).isEqualTo(2);
        assertThat(traces.get(2).newPriority()).isNull();
        assertThat(traces.get(2).newEnabled()).isNull();
        assertThat(traces.get(2).operatorName()).isEqualTo("运营·能力配置管理员");
    }

    @Test
    void given_prj099FromDownstream_when_addCapabilityCandidate_then_duplicateGuardPropagatedWithoutMapping() {
        when(aiplatformClient.addCapabilityCandidate(eq("web_search"),
                any(AiplatformCapabilityCandidateCreateWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":4099,\"message\":\"候选已在队列：bocha（同一供应商账号的重复候选无备胎价值——换账号行）\","
                                + "\"data\":null}")));

        assertThatThrownBy(() -> capabilityConfigAppService.addCandidate("web_search",
                new AiplatformCapabilityCandidateCreateCommand("bocha", null, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(4099);
                    assertThat(upstream.getMessage())
                            .isEqualTo("候选已在队列：bocha（同一供应商账号的重复候选无备胎价值——换账号行）");
                });
    }

    // ========== 账户运营（#144，#137 阶段 7——billing 五写口）· 命令映射 + 回执映射 + 缺头不拦 + 错误信封透传 ==========

    @Test
    void given_grantCommand_when_grant_then_wireCommandMappedAndSixFieldReceiptBound() {
        when(aiplatformClient.grant(any(AiplatformBillingGrantWireRequest.class)))
                .thenReturn(new AiplatformBillingActionWireResponse(
                        3869300001111111L, 1, "赠送", 3869300002222222L, 3869300003333333L, 10000L));

        // 用户路径单目标：入账账户由路径 accountId 携带，出站 accountId 单目标、projectId 恒 null
        AiplatformBillingActionResponse receipt = billingAppService.grant(
                3869300001000101L, new AiplatformBillingGrantCommand(10000L, "演示赠送"));

        // 北向路径 accountId + 命令体两字段 → wire 四字段逐字段映射（projectId 恒 null，null 肢保真直通）
        verify(aiplatformClient).grant(new AiplatformBillingGrantWireRequest(
                3869300001000101L, null, 10000L, "演示赠送"));
        // wire → 北向回执六件逐字段（留痕/流水/池三个行标识＋动作种类码/名＋动作后余额）
        assertThat(receipt.actionId()).isEqualTo(3869300001111111L);
        assertThat(receipt.actionType()).isEqualTo(1);
        assertThat(receipt.actionTypeName()).isEqualTo("赠送");
        assertThat(receipt.entryId()).isEqualTo(3869300002222222L);
        assertThat(receipt.poolId()).isEqualTo(3869300003333333L);
        assertThat(receipt.balanceAfter()).isEqualTo(10000L);
    }

    @Test
    void given_manualTopupCommand_when_recordManualTopup_then_voucherFieldsCarriedToWire() {
        when(aiplatformClient.recordManualTopup(any(AiplatformBillingManualTopupWireRequest.class)))
                .thenReturn(new AiplatformBillingActionWireResponse(
                        3869300004444444L, 2, "手动充值", 3869300005555555L, 3869300003333333L, 500000L));

        AiplatformBillingActionResponse receipt = billingAppService.recordManualTopup(
                3869300001000101L, new AiplatformBillingManualTopupCommand(500000L,
                        Instant.parse("2026-11-15T09:30:00Z"), "银行回单 HX20261115001", null));

        // 凭证三字段（实到金额/到账时间/依据）逐字段出站、备注缺省 null 在场（provider 落缺省备注
        // 「对公转账手动充值」——BFF 不代填）
        verify(aiplatformClient).recordManualTopup(new AiplatformBillingManualTopupWireRequest(
                3869300001000101L, null, 500000L, Instant.parse("2026-11-15T09:30:00Z"),
                "银行回单 HX20261115001", null));
        assertThat(receipt.actionType()).isEqualTo(2);
        assertThat(receipt.actionTypeName()).isEqualTo("手动充值");
        assertThat(receipt.balanceAfter()).isEqualTo(500000L);
    }

    @Test
    void given_balanceAdjustCommand_when_adjustBalance_then_signedDeltaCarriedAndNegativeBalanceBound() {
        when(aiplatformClient.adjustBalance(any(AiplatformBillingBalanceAdjustWireRequest.class)))
                .thenReturn(new AiplatformBillingActionWireResponse(
                        3869300006666666L, 3, "余额调整", 3869300007777777L, 3869300003333333L, -500L));

        // 追回（负号带符号——正＝补入/返还、负＝追回，符号语义归 provider，BFF 原样出站）；用户路径单目标
        AiplatformBillingActionResponse receipt = billingAppService.adjustBalance(
                3869300001000101L, new AiplatformBillingBalanceAdjustCommand(-3000L, "平台故障退款返还：多扣部分追回"));

        verify(aiplatformClient).adjustBalance(new AiplatformBillingBalanceAdjustWireRequest(
                3869300001000101L, null, -3000L, "平台故障退款返还：多扣部分追回"));
        // 追回后负余额如实回读（余额可为负，不截断不取绝对值）
        assertThat(receipt.actionType()).isEqualTo(3);
        assertThat(receipt.actionTypeName()).isEqualTo("余额调整");
        assertThat(receipt.balanceAfter()).isEqualTo(-500L);
    }

    @Test
    void given_sourceReselectCommand_when_reselectDeductionSource_then_projectIdPassedThroughAndAnchorsNull() {
        when(aiplatformClient.reselectDeductionSource(eq(3869300001000202L),
                any(AiplatformBillingReselectSourceWireRequest.class)))
                .thenReturn(new AiplatformBillingActionWireResponse(
                        3869300008888888L, 4, "扣减源调整", null, null, null));

        AiplatformBillingActionResponse receipt = billingAppService.reselectDeductionSource(
                3869300001000202L, new AiplatformBillingReselectSourceCommand(1, 3869300001000101L));

        // 项目寻址原样透传、源码与账户定格逐字段出站（选账户余额须带账户定格——归 provider 判 BILL_009）
        verify(aiplatformClient).reselectDeductionSource(3869300001000202L,
                new AiplatformBillingReselectSourceWireRequest(1, 3869300001000101L));
        // 源调整不动账：回执后三件 null 原样（不伪造成 0）
        assertThat(receipt.actionType()).isEqualTo(4);
        assertThat(receipt.actionTypeName()).isEqualTo("扣减源调整");
        assertThat(receipt.entryId()).isNull();
        assertThat(receipt.poolId()).isNull();
        assertThat(receipt.balanceAfter()).isNull();
    }

    @Test
    void given_paramAdjustCommand_when_adjustParam_then_paramKeyAndPlainDecimalDelegated() {
        // 参数调整口 void：委托＝paramKey 字符串寻址＋命令体单字段 value（BigDecimal 明文小数原值，
        // BFF 不换算不取整）
        billingAppService.adjustParam("conversion_rate",
                new AiplatformBillingAdjustParamCommand(new BigDecimal("0.000001")));

        verify(aiplatformClient).adjustParam("conversion_rate",
                new AiplatformBillingAdjustParamWireRequest(new BigDecimal("0.000001")));
    }

    @Test
    void given_requestContextWithoutOperator_when_fiveWriteActions_then_forwardedWithoutAdminGuard() {
        // admin 侧口径：入站上下文不带操作者（无 X-User-Id/X-User-Name）时五写口照常出站——admin
        // 不设操作者守卫，操作者留痕由框架 RequestContext 透传（null → 出站不带 X-User-* 头）；
        // 平台 #754 起缺任一 400 BILL_028 由 provider 裁决并原样透传（区别于 admin 前置拦截）
        List<Long> operatorIdsAtCallSite = new ArrayList<>();
        List<String> operatorNamesAtCallSite = new ArrayList<>();
        Runnable captureOperator = () -> {
            operatorIdsAtCallSite.add(RequestContext.getUserId());
            operatorNamesAtCallSite.add(RequestContext.getUserName());
        };
        doAnswer(inv -> {
            captureOperator.run();
            return new AiplatformBillingActionWireResponse(
                    3869300001111111L, 1, "赠送", 3869300002222222L, 3869300003333333L, 10000L);
        }).when(aiplatformClient).grant(any(AiplatformBillingGrantWireRequest.class));
        doAnswer(inv -> {
            captureOperator.run();
            return new AiplatformBillingActionWireResponse(
                    3869300004444444L, 2, "手动充值", 3869300005555555L, 3869300003333333L, 500000L);
        }).when(aiplatformClient).recordManualTopup(any(AiplatformBillingManualTopupWireRequest.class));
        doAnswer(inv -> {
            captureOperator.run();
            return new AiplatformBillingActionWireResponse(
                    3869300006666666L, 3, "余额调整", 3869300007777777L, 3869300003333333L, -500L);
        }).when(aiplatformClient).adjustBalance(any(AiplatformBillingBalanceAdjustWireRequest.class));
        doAnswer(inv -> {
            captureOperator.run();
            return new AiplatformBillingActionWireResponse(
                    3869300008888888L, 4, "扣减源调整", null, null, null);
        }).when(aiplatformClient).reselectDeductionSource(eq(3869300001000202L),
                any(AiplatformBillingReselectSourceWireRequest.class));
        doAnswer(inv -> {
            captureOperator.run();
            return null;
        }).when(aiplatformClient).adjustParam(eq("conversion_rate"),
                any(AiplatformBillingAdjustParamWireRequest.class));

        // 入站上下文在场但操作者两肢为空（＝缺透传头的请求态）
        RequestContext.run(new RequestContext("req-bl-nobody", "127.0.0.1", null, null, null, null, null, null),
                () -> {
                    billingAppService.grant(3869300001000100L,
                            new AiplatformBillingGrantCommand(10000L, null));
                    billingAppService.recordManualTopup(3869300001000100L, new AiplatformBillingManualTopupCommand(
                            500000L, Instant.parse("2026-11-15T09:30:00Z"), "回单", null));
                    billingAppService.adjustBalance(3869300001000100L,
                            new AiplatformBillingBalanceAdjustCommand(-3000L, "纠错"));
                    billingAppService.reselectDeductionSource(3869300001000202L,
                            new AiplatformBillingReselectSourceCommand(2, null));
                    billingAppService.adjustParam("conversion_rate",
                            new AiplatformBillingAdjustParamCommand(new BigDecimal("1.25")));
                });

        // 前提成立：五处出站调用点读到的操作者两肢皆 null（框架 OpenApiClient 据此不带 X-User-* 出站头）
        assertThat(operatorIdsAtCallSite).hasSize(5).containsOnlyNulls();
        assertThat(operatorNamesAtCallSite).hasSize(5).containsOnlyNulls();
        // 行为：五口全部抵达出站调用点、无一被 admin 拦截（留痕落空归 provider）
        verify(aiplatformClient).grant(new AiplatformBillingGrantWireRequest(
                3869300001000100L, null, 10000L, null));
        verify(aiplatformClient).adjustParam("conversion_rate",
                new AiplatformBillingAdjustParamWireRequest(new BigDecimal("1.25")));
    }

    @Test
    void given_bill021FromDownstream_when_recordManualTopup_then_voucherGuardPropagatedWithoutMapping() {
        when(aiplatformClient.recordManualTopup(any(AiplatformBillingManualTopupWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":8021,\"message\":\"手动充值凭证字段不完整（实到金额/到账时间/依据必填）\","
                                + "\"data\":null}")));

        // 凭证三字段全缺——BFF 不前置拦截，缺失即拒归 provider
        assertThatThrownBy(() -> billingAppService.recordManualTopup(
                3869300001000101L, new AiplatformBillingManualTopupCommand(null, null, null, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // BILL_021 → HTTP 400 + 数字业务码 8021（域码 8×1000＋21）——AppService 不二次翻译
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(8021);
                    assertThat(upstream.getMessage())
                            .isEqualTo("手动充值凭证字段不完整（实到金额/到账时间/依据必填）");
                });
    }

    @Test
    void given_bill015FromDownstream_when_adjustParam_then_unknownKeyPropagatedWithoutMapping() {
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(404,
                "{\"code\":8015,\"message\":\"计费参数不存在\",\"data\":null}")))
                .when(aiplatformClient).adjustParam(eq("unknown_param"),
                        any(AiplatformBillingAdjustParamWireRequest.class));

        // paramKey 字符串透传不预校验——未知键由 provider 判 404 BILL_015（数字业务码 8015）
        assertThatThrownBy(() -> billingAppService.adjustParam("unknown_param",
                new AiplatformBillingAdjustParamCommand(new BigDecimal("1.25"))))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(8015);
                    assertThat(upstream.getMessage()).isEqualTo("计费参数不存在");
                });
    }

    // ========== 平台用户域（#162，父 spec #160 第 6 节）· 五读口 wire→北向逐字段映射 + 错误信封透传 ==========

    @Test
    void given_userListWire_when_list_then_keywordAndPageForwardedAndRowsMapped() {
        when(aiplatformClient.listAccounts("文野", 2, 20)).thenReturn(new PageResponse<>(List.of(
                new AiplatformUserSummaryWireResponse(
                        "1001", "文野",
                        List.of(new AiplatformLoginIdentifierWireResponse(2, "邮箱", "user@example.com"),
                                new AiplatformLoginIdentifierWireResponse(3, "手机号", "13800000000")),
                        "zh", LocalDateTime.of(2026, 12, 1, 10, 0, 0), 20000L, 2L)), 7, 2, 20));

        PageResponse<AiplatformUserSummaryResponse> page = userAppService.list("文野", 2, 20);

        // 分页 1-based 直传、回显取 provider 回报值；行逐字段映射（loginIdentifiers 三件、balance/projectCount）
        assertThat(page.total()).isEqualTo(7L);
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.size()).isEqualTo(20);
        AiplatformUserSummaryResponse row = page.items().get(0);
        assertThat(row.accountId()).isEqualTo("1001");
        assertThat(row.displayName()).isEqualTo("文野");
        assertThat(row.loginIdentifiers()).containsExactly(
                new AiplatformLoginIdentifierResponse(2, "邮箱", "user@example.com"),
                new AiplatformLoginIdentifierResponse(3, "手机号", "13800000000"));
        assertThat(row.language()).isEqualTo("zh");
        assertThat(row.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 1, 10, 0, 0));
        assertThat(row.balance()).isEqualTo(20000L);
        assertThat(row.projectCount()).isEqualTo(2L);
    }

    @Test
    void given_userDetailWire_when_detail_then_allFieldsMapped() {
        when(aiplatformClient.getAccount("1001")).thenReturn(new AiplatformUserDetailWireResponse(
                "1001", "文野",
                List.of(new AiplatformLoginIdentifierWireResponse(1, "OIDC", "auth0|65f2c8a1")),
                "en", LocalDateTime.of(2026, 12, 1, 10, 0, 0), -500L, 3L, 2L, 1L));

        AiplatformUserDetailResponse detail = userAppService.detail("1001");

        assertThat(detail.accountId()).isEqualTo("1001");
        assertThat(detail.displayName()).isEqualTo("文野");
        assertThat(detail.loginIdentifiers()).containsExactly(
                new AiplatformLoginIdentifierResponse(1, "OIDC", "auth0|65f2c8a1"));
        assertThat(detail.language()).isEqualTo("en");
        assertThat(detail.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 1, 10, 0, 0));
        assertThat(detail.balance()).isEqualTo(-500L);
        assertThat(detail.projectCount()).isEqualTo(3L);
        assertThat(detail.activeProjectCount()).isEqualTo(2L);
        assertThat(detail.archivedProjectCount()).isEqualTo(1L);
    }

    @Test
    void given_idn004FromDownstream_when_detail_then_errorEnvelopePropagatedWithoutMapping() {
        when(aiplatformClient.getAccount("not-a-number")).thenThrow(AiplatformUpstreamException.from(
                new OpenApiClientException(404,
                        "{\"code\":6004,\"message\":\"账号不存在\",\"data\":null}")));

        assertThatThrownBy(() -> userAppService.detail("not-a-number"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // IDN_004 → HTTP 404 + 数字业务码 6004（域码 6×1000＋4）原样透传
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(6004);
                    assertThat(upstream.getMessage()).isEqualTo("账号不存在");
                });
    }

    @Test
    void given_userProjects_when_listProjects_then_delegatesToOwnerFilteredProjectList() {
        when(aiplatformClient.listProjectsByOwner("1001", 3, 10)).thenReturn(new PageResponse<>(List.of(
                new AiplatformProjectSummaryWireResponse(
                        "3829492007654321", "英语学习助手",
                        "1001", 1, "账号", "文野",
                        1, "官网", 1, "进行中", false,
                        LocalDateTime.of(2026, 9, 10, 14, 20, 0),
                        LocalDateTime.of(2026, 9, 14, 18, 30, 0), true,
                        "http://10001.localhost/", 5, "运行中")), 5, 3, 10));

        PageResponse<AiplatformProjectSummaryResponse> page = userAppService.listProjects("1001", 3, 10);

        verify(aiplatformClient).listProjectsByOwner("1001", 3, 10);
        assertThat(page.total()).isEqualTo(5L);
        assertThat(page.page()).isEqualTo(3);
        assertThat(page.size()).isEqualTo(10);
        AiplatformProjectSummaryResponse row = page.items().get(0);
        assertThat(row.id()).isEqualTo("3829492007654321");
        assertThat(row.name()).isEqualTo("英语学习助手");
        assertThat(row.ownerAccountId()).isEqualTo("1001");
        assertThat(row.ownerKind()).isEqualTo(1);
        assertThat(row.ownerKindName()).isEqualTo("账号");
        assertThat(row.ownerDisplayName()).isEqualTo("文野");
        assertThat(row.keepRunning()).isTrue();
        assertThat(row.previewUrl()).isEqualTo("http://10001.localhost/");
        assertThat(row.containerStatus()).isEqualTo(5);
        assertThat(row.containerStatusName()).isEqualTo("运行中");
    }

    @Test
    void given_userBillingEntries_when_listBillingEntries_then_rowsMappedIncludingSourceAndSignedAmount() {
        when(aiplatformClient.listBillingEntriesByAccount("1001", 1, 20)).thenReturn(new PageResponse<>(List.of(
                new AiplatformBillingEntryWireResponse(
                        "7201", "7101", 1, "入账", 3, "手动充值", 500000L, 500000L, "CNY",
                        "1001", "文野", null, null, "对公转账手动充值", "7001", "运营·账务",
                        LocalDateTime.of(2026, 12, 5, 10, 0, 0)),
                new AiplatformBillingEntryWireResponse(
                        "7202", "7101", 2, "扣减", null, null, -3000L, 497000L, "CNY",
                        "1001", "文野", "100", "宠物店官网", null, null, null,
                        LocalDateTime.of(2026, 12, 6, 10, 0, 0))), 2, 1, 20));

        PageResponse<AiplatformBillingEntryResponse> page =
                userAppService.listBillingEntries("1001", 1, 20);

        verify(aiplatformClient).listBillingEntriesByAccount("1001", 1, 20);
        assertThat(page.total()).isEqualTo(2L);
        AiplatformBillingEntryResponse credit = page.items().get(0);
        assertThat(credit.entryId()).isEqualTo("7201");
        assertThat(credit.poolId()).isEqualTo("7101");
        assertThat(credit.kind()).isEqualTo(1);
        assertThat(credit.kindName()).isEqualTo("入账");
        assertThat(credit.source()).isEqualTo(3);
        assertThat(credit.sourceName()).isEqualTo("手动充值");
        assertThat(credit.amount()).isEqualTo(500000L);
        assertThat(credit.balanceAfter()).isEqualTo(500000L);
        assertThat(credit.currency()).isEqualTo("CNY");
        assertThat(credit.accountId()).isEqualTo("1001");
        assertThat(credit.accountName()).isEqualTo("文野");
        assertThat(credit.projectId()).isNull();
        assertThat(credit.note()).isEqualTo("对公转账手动充值");
        assertThat(credit.operatorId()).isEqualTo("7001");
        assertThat(credit.operatorName()).isEqualTo("运营·账务");
        assertThat(credit.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 5, 10, 0, 0));
        AiplatformBillingEntryResponse debit = page.items().get(1);
        assertThat(debit.kind()).isEqualTo(2);
        assertThat(debit.source()).isNull();
        assertThat(debit.sourceName()).isNull();
        assertThat(debit.amount()).isEqualTo(-3000L);
        assertThat(debit.projectId()).isEqualTo("100");
        assertThat(debit.projectName()).isEqualTo("宠物店官网");
        assertThat(debit.operatorId()).isNull();
    }

    @Test
    void given_userBillingActions_when_listBillingActions_then_rowsMappedAndDetailPassedThrough() {
        when(aiplatformClient.listBillingActionsByAccount("1001", 1, 20)).thenReturn(new PageResponse<>(List.of(
                new AiplatformBillingActionRecordWireResponse(
                        "751101", 3, "余额调整", "1001", "文野", null, null, "7101",
                        -3000L, 20000L, 17000L, Map.of("reason", "平台故障退款返还"), "7001", "运营·账务",
                        LocalDateTime.of(2026, 12, 5, 10, 0, 0)),
                new AiplatformBillingActionRecordWireResponse(
                        "751102", 1, "赠送", "1001", "文野", null, null, "7101",
                        2000L, 1000L, 3000L, null, "7001", "运营·账务",
                        LocalDateTime.of(2026, 12, 6, 10, 0, 0))), 2, 1, 20));

        PageResponse<AiplatformBillingActionRecordResponse> page =
                userAppService.listBillingActions("1001", 1, 20);

        verify(aiplatformClient).listBillingActionsByAccount("1001", 1, 20);
        assertThat(page.total()).isEqualTo(2L);
        AiplatformBillingActionRecordResponse first = page.items().get(0);
        assertThat(first.id()).isEqualTo("751101");
        assertThat(first.actionType()).isEqualTo(3);
        assertThat(first.actionTypeName()).isEqualTo("余额调整");
        assertThat(first.accountId()).isEqualTo("1001");
        assertThat(first.accountName()).isEqualTo("文野");
        assertThat(first.projectId()).isNull();
        assertThat(first.projectName()).isNull();
        assertThat(first.poolId()).isEqualTo("7101");
        assertThat(first.amount()).isEqualTo(-3000L);
        assertThat(first.balanceBefore()).isEqualTo(20000L);
        assertThat(first.balanceAfter()).isEqualTo(17000L);
        assertThat(first.detail()).isEqualTo(Map.of("reason", "平台故障退款返还"));
        assertThat(first.operatorId()).isEqualTo("7001");
        assertThat(first.operatorName()).isEqualTo("运营·账务");
        assertThat(first.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 5, 10, 0, 0));
        AiplatformBillingActionRecordResponse second = page.items().get(1);
        assertThat(second.actionType()).isEqualTo(1);
        assertThat(second.detail()).isNull();
        assertThat(second.amount()).isEqualTo(2000L);
    }

    @Test
    void given_bill028FromDownstream_when_grant_then_operatorRequiredEnvelopePropagatedWithoutMapping() {
        when(aiplatformClient.grant(any(AiplatformBillingGrantWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":8028,\"message\":\"操作者必填（计费后台写动作须携带操作者身份）\","
                                + "\"data\":null}")));

        assertThatThrownBy(() -> billingAppService.grant(1001L,
                new AiplatformBillingGrantCommand(10000L, "演示赠送")))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(8028);
                    assertThat(upstream.getMessage())
                            .isEqualTo("操作者必填（计费后台写动作须携带操作者身份）");
                });
    }

    // ========== 余额与流水域（#163，父 spec #160 第 6 节）· 五读口 wire→北向逐字段映射 + PRJ_001 透传 ==========

    @Test
    void given_poolsWire_when_listPools_then_filtersForwardedAndRowsMappedIncludingNegativeBalance() {
        when(aiplatformClient.listBillingPools(1, "文野", 2, 10)).thenReturn(new PageResponse<>(List.of(
                new AiplatformBillingPoolWireResponse(
                        "7101", 1, "账户池", "1001", "文野", null, null, -1200L, "CNY"),
                new AiplatformBillingPoolWireResponse(
                        "7103", 2, "项目池", null, null, "100", "宠物店官网", 4000L, "CNY")), 2, 2, 10));

        PageResponse<AiplatformBillingPoolResponse> page =
                billingAppService.listPools(1, "文野", 2, 10);

        verify(aiplatformClient).listBillingPools(1, "文野", 2, 10);
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.size()).isEqualTo(10);
        AiplatformBillingPoolResponse accountPool = page.items().get(0);
        assertThat(accountPool.poolId()).isEqualTo("7101");
        assertThat(accountPool.kind()).isEqualTo(1);
        assertThat(accountPool.kindName()).isEqualTo("账户池");
        assertThat(accountPool.accountId()).isEqualTo("1001");
        assertThat(accountPool.accountName()).isEqualTo("文野");
        assertThat(accountPool.projectId()).isNull();
        assertThat(accountPool.balance()).isEqualTo(-1200L);
        assertThat(accountPool.currency()).isEqualTo("CNY");
        AiplatformBillingPoolResponse projectPool = page.items().get(1);
        assertThat(projectPool.kind()).isEqualTo(2);
        assertThat(projectPool.projectId()).isEqualTo("100");
        assertThat(projectPool.projectName()).isEqualTo("宠物店官网");
        assertThat(projectPool.balance()).isEqualTo(4000L);
    }

    @Test
    void given_entriesWire_when_listEntries_then_filtersForwardedAndRowsMapped() {
        when(aiplatformClient.listBillingEntries("7101", "1001", "100", 2, 1, 20))
                .thenReturn(new PageResponse<>(List.of(
                        new AiplatformBillingEntryWireResponse(
                                "7201", "7101", 1, "入账", 3, "手动充值", 500000L, 500000L, "CNY",
                                "1001", "文野", null, null, "对公转账手动充值",
                                "7001", "运营·账务", LocalDateTime.of(2026, 12, 5, 10, 0, 0)),
                        new AiplatformBillingEntryWireResponse(
                                "7202", "7101", 2, "扣减", null, null, -3000L, 497000L, "CNY",
                                "1001", "文野", "100", "宠物店官网", null, null, null,
                                LocalDateTime.of(2026, 12, 6, 10, 0, 0))), 2, 1, 20));

        PageResponse<AiplatformBillingEntryResponse> page =
                billingAppService.listEntries("7101", "1001", "100", 2, 1, 20);

        verify(aiplatformClient).listBillingEntries("7101", "1001", "100", 2, 1, 20);
        assertThat(page.total()).isEqualTo(2L);
        AiplatformBillingEntryResponse credit = page.items().get(0);
        assertThat(credit.entryId()).isEqualTo("7201");
        assertThat(credit.kind()).isEqualTo(1);
        assertThat(credit.kindName()).isEqualTo("入账");
        assertThat(credit.source()).isEqualTo(3);
        assertThat(credit.sourceName()).isEqualTo("手动充值");
        assertThat(credit.amount()).isEqualTo(500000L);
        assertThat(credit.balanceAfter()).isEqualTo(500000L);
        assertThat(credit.accountName()).isEqualTo("文野");
        assertThat(credit.note()).isEqualTo("对公转账手动充值");
        assertThat(credit.operatorId()).isEqualTo("7001");
        AiplatformBillingEntryResponse debit = page.items().get(1);
        assertThat(debit.kind()).isEqualTo(2);
        assertThat(debit.source()).isNull();
        assertThat(debit.sourceName()).isNull();
        assertThat(debit.amount()).isEqualTo(-3000L);
        assertThat(debit.projectId()).isEqualTo("100");
        assertThat(debit.projectName()).isEqualTo("宠物店官网");
    }

    @Test
    void given_actionsWire_when_listActions_then_filtersForwardedAndDetailPassedThrough() {
        when(aiplatformClient.listBillingActions(3, "1001", "100", 1, 20))
                .thenReturn(new PageResponse<>(List.of(
                        new AiplatformBillingActionRecordWireResponse(
                                "751101", 3, "余额调整", "1001", "文野", null, null, "7101",
                                -3000L, 20000L, 17000L, Map.of("reason", "平台故障退款返还"),
                                "7001", "运营·账务", LocalDateTime.of(2026, 12, 5, 10, 0, 0))), 1, 1, 20));

        PageResponse<AiplatformBillingActionRecordResponse> page =
                billingAppService.listActions(3, "1001", "100", 1, 20);

        verify(aiplatformClient).listBillingActions(3, "1001", "100", 1, 20);
        assertThat(page.total()).isEqualTo(1L);
        AiplatformBillingActionRecordResponse row = page.items().get(0);
        assertThat(row.id()).isEqualTo("751101");
        assertThat(row.actionType()).isEqualTo(3);
        assertThat(row.actionTypeName()).isEqualTo("余额调整");
        assertThat(row.accountName()).isEqualTo("文野");
        assertThat(row.poolId()).isEqualTo("7101");
        assertThat(row.amount()).isEqualTo(-3000L);
        assertThat(row.balanceBefore()).isEqualTo(20000L);
        assertThat(row.balanceAfter()).isEqualTo(17000L);
        assertThat(row.detail()).isEqualTo(Map.of("reason", "平台故障退款返还"));
        assertThat(row.operatorId()).isEqualTo("7001");
        assertThat(row.operatorName()).isEqualTo("运营·账务");
        assertThat(row.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 5, 10, 0, 0));
    }

    @Test
    void given_paramsWire_when_listParams_then_allRowsMappedInOrder() {
        when(aiplatformClient.listBillingParams()).thenReturn(List.of(
                new AiplatformBillingParamWireResponse(
                        "conversion_rate", new BigDecimal("1.2500000000"), "7001", "运营·账务",
                        LocalDateTime.of(2026, 12, 5, 10, 0, 0)),
                new AiplatformBillingParamWireResponse(
                        "min_topup_fen", new BigDecimal("100"), null, null,
                        LocalDateTime.of(2026, 12, 1, 9, 0, 0))));

        List<AiplatformBillingParamResponse> params = billingAppService.listParams();

        verify(aiplatformClient).listBillingParams();
        assertThat(params).hasSize(2);
        assertThat(params.get(0).paramKey()).isEqualTo("conversion_rate");
        assertThat(params.get(0).paramValue()).isEqualByComparingTo(new BigDecimal("1.25"));
        assertThat(params.get(0).operatorId()).isEqualTo("7001");
        assertThat(params.get(0).operatorName()).isEqualTo("运营·账务");
        assertThat(params.get(0).updatedAt()).isEqualTo(LocalDateTime.of(2026, 12, 5, 10, 0, 0));
        assertThat(params.get(1).paramKey()).isEqualTo("min_topup_fen");
        assertThat(params.get(1).paramValue()).isEqualByComparingTo(new BigDecimal("100"));
        assertThat(params.get(1).operatorId()).isNull();
    }

    @Test
    void given_projectBillingWire_when_projectBilling_then_poolAndSourceFieldsMapped() {
        when(aiplatformClient.getProjectBilling("100")).thenReturn(new AiplatformProjectBillingWireResponse(
                "100", new AiplatformProjectBillingWireResponse.Pool("7103", 4000L, "CNY"),
                1, "账户余额", "1001", "文野",
                Instant.parse("2026-12-02T10:00:00Z"), Instant.parse("2026-12-03T09:00:00Z"), true));

        AiplatformProjectBillingResponse billing = billingAppService.projectBilling("100");

        verify(aiplatformClient).getProjectBilling("100");
        assertThat(billing.projectId()).isEqualTo("100");
        assertThat(billing.pool()).isEqualTo(
                new AiplatformProjectBillingResponse.Pool("7103", 4000L, "CNY"));
        assertThat(billing.deductionSource()).isEqualTo(1);
        assertThat(billing.deductionSourceName()).isEqualTo("账户余额");
        assertThat(billing.sourceAccountId()).isEqualTo("1001");
        assertThat(billing.sourceAccountName()).isEqualTo("文野");
        assertThat(billing.sourceSelectedAt()).isEqualTo(Instant.parse("2026-12-02T10:00:00Z"));
        assertThat(billing.flippedAt()).isEqualTo(Instant.parse("2026-12-03T09:00:00Z"));
        assertThat(billing.paid()).isTrue();
    }

    @Test
    void given_projectNeverPooledWire_when_projectBilling_then_nullPoolAndSourceKeepNull() {
        when(aiplatformClient.getProjectBilling("101")).thenReturn(new AiplatformProjectBillingWireResponse(
                "101", null, null, null, null, null, null, null, false));

        AiplatformProjectBillingResponse billing = billingAppService.projectBilling("101");

        assertThat(billing.pool()).isNull();
        assertThat(billing.deductionSource()).isNull();
        assertThat(billing.deductionSourceName()).isNull();
        assertThat(billing.sourceAccountId()).isNull();
        assertThat(billing.sourceAccountName()).isNull();
        assertThat(billing.sourceSelectedAt()).isNull();
        assertThat(billing.flippedAt()).isNull();
        assertThat(billing.paid()).isFalse();
    }

    @Test
    void given_prj001FromDownstream_when_projectBilling_then_errorEnvelopePropagatedWithoutMapping() {
        when(aiplatformClient.getProjectBilling("not-a-number")).thenThrow(AiplatformUpstreamException.from(
                new OpenApiClientException(404,
                        "{\"code\":4001,\"message\":\"项目不存在\",\"data\":null}")));

        assertThatThrownBy(() -> billingAppService.projectBilling("not-a-number"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // PRJ_001 → HTTP 404 + 数字业务码 4001（域码 4×1000＋1）原样透传
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4001);
                    assertThat(upstream.getMessage()).isEqualTo("项目不存在");
                });
    }

    // ========== 智能体配置域＋边缘调用点 · 读/写/留痕 wire→北向逐字段映射 + 错误信封透传 ==========

    /**
     * 智能体配置 wire 工厂：读面/回执共形——配置键有覆盖行、prompt 走枚举默认的代表面（未覆盖
     * 即回落：生效 prompt＝默认预览，二者同值是 provider 语义使然）；布尔四件 false/true/false/
     * true 交替（两枚覆盖标记、两枚工具开关任意两件互换即红）。
     */
    /**
     * 智能体配置 wire 工厂：读面/回执共形——配置键有覆盖行、prompt 走枚举默认的代表面（未覆盖
     * 即回落：生效 prompt＝默认预览，二者同值是 provider 语义使然）；布尔四件 false/true/false/
     * true 交替（两枚覆盖标记、两枚工具开关任意两件互换即红）；#714／#669 起安全审核 false、
     * 生成上限覆盖 300／240／4 亿（三覆盖标记 true）、默认预览 0／180／5 亿。
     */
    private static AiplatformAgentConfigWireResponse agentConfigWire() {
        return new AiplatformAgentConfigWireResponse(
                "main", "主智能体",
                "你是平台的主智能体……（枚举默认全文）", "pro",
                false, true,
                "你是平台的主智能体……（枚举默认全文）", "flash",
                false, true,
                false,
                300, 240, new BigInteger("400000000"),
                true, true, true,
                0, 180, new BigInteger("500000000"),
                "700200", "运营·技能管理员", LocalDateTime.of(2026, 11, 3, 9, 0, 0));
    }

    /** 边缘调用点配置 wire 工厂（refinement 有覆盖行代表面）：生效配置键＝库覆盖 pro、代码缺省 flash。 */
    private static AiplatformEdgeModelConfigWireResponse edgeModelConfigWire(
            String operatorId, String operatorName, LocalDateTime updatedAt) {
        return new AiplatformEdgeModelConfigWireResponse(
                "refinement", "候选经验提炼",
                "pro", true, "flash",
                operatorId, operatorName, updatedAt);
    }

    @Test
    void given_agentConfigWire_when_getConfig_then_twentyThreeFacetsMirrored() {
        when(aiplatformClient.getAgentConfig("main")).thenReturn(agentConfigWire());

        var config = agentConfigAppService.getConfig("main");

        // wire → 北向逐字段（23 件）：字符串件两两互异——唯生效 prompt＝默认预览（未覆盖即
        // 回落，provider 语义使然）；布尔件与上限件逐字段核对（安全审核关闭、上限覆盖 300／
        // 240／4 亿、三覆盖标记 true、代码缺省预览 0／180／5 亿）
        assertThat(config.agentKey()).isEqualTo("main");
        assertThat(config.agentName()).isEqualTo("主智能体");
        assertThat(config.systemPrompt()).isEqualTo("你是平台的主智能体……（枚举默认全文）");
        assertThat(config.modelConfigKey()).isEqualTo("pro");
        assertThat(config.systemPromptOverridden()).isFalse();
        assertThat(config.modelConfigKeyOverridden()).isTrue();
        assertThat(config.defaultSystemPrompt()).isEqualTo("你是平台的主智能体……（枚举默认全文）");
        assertThat(config.defaultModelConfigKey()).isEqualTo("flash");
        assertThat(config.webSearchEnabled()).isFalse();
        assertThat(config.fetchUrlEnabled()).isTrue();
        assertThat(config.safetyCheckEnabled()).isFalse();
        assertThat(config.roundsLimit()).isEqualTo(300);
        assertThat(config.durationLimitMinutes()).isEqualTo(240);
        assertThat(config.promptTokensLimit()).isEqualTo(new BigInteger("400000000"));
        assertThat(config.roundsLimitOverridden()).isTrue();
        assertThat(config.durationLimitMinutesOverridden()).isTrue();
        assertThat(config.promptTokensLimitOverridden()).isTrue();
        assertThat(config.defaultRoundsLimit()).isEqualTo(0);
        assertThat(config.defaultDurationLimitMinutes()).isEqualTo(180);
        assertThat(config.defaultPromptTokensLimit()).isEqualTo(new BigInteger("500000000"));
        assertThat(config.operatorId()).isEqualTo("700200");
        assertThat(config.operatorName()).isEqualTo("运营·技能管理员");
        assertThat(config.updatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 3, 9, 0, 0));
    }

    @Test
    void given_updateCommand_when_updateConfig_then_wireCommandMirroredEightFields() {
        when(aiplatformClient.updateAgentConfig(eq("main"), any(AiplatformAgentConfigUpdateWireRequest.class)))
                .thenReturn(agentConfigWire());

        // 北向 8 字段 → wire 8 字段逐字段映射；缺省肢 null 透传（开关缺省＝开、覆盖缺省＝
        // 清空回落、上限缺省＝回落代码缺省），配置键合法性（PRJ_074/075）与上限小数
        // （PRJ_093）归 provider 即时校验；可空整数以 BigDecimal 原样透传
        var receipt = agentConfigAppService.updateConfig("main",
                new AiplatformAgentConfigUpdateCommand("新 prompt", "pro", true, null, false,
                        new BigDecimal("300"), new BigDecimal("240"), new BigDecimal("400000000")));

        ArgumentCaptor<AiplatformAgentConfigUpdateWireRequest> captor =
                ArgumentCaptor.forClass(AiplatformAgentConfigUpdateWireRequest.class);
        verify(aiplatformClient).updateAgentConfig(eq("main"), captor.capture());
        assertThat(captor.getValue()).isEqualTo(new AiplatformAgentConfigUpdateWireRequest(
                "新 prompt", "pro", true, null, false,
                new BigDecimal("300"), new BigDecimal("240"), new BigDecimal("400000000")));

        // 回执映射（与 GET 同形）
        assertThat(receipt.modelConfigKey()).isEqualTo("pro");
        assertThat(receipt.modelConfigKeyOverridden()).isTrue();
        assertThat(receipt.defaultModelConfigKey()).isEqualTo("flash");
        assertThat(receipt.fetchUrlEnabled()).isTrue();
        assertThat(receipt.safetyCheckEnabled()).isFalse();
        assertThat(receipt.roundsLimit()).isEqualTo(300);
        assertThat(receipt.durationLimitMinutes()).isEqualTo(240);
        assertThat(receipt.promptTokensLimit()).isEqualTo(new BigInteger("400000000"));
        assertThat(receipt.defaultPromptTokensLimit()).isEqualTo(new BigInteger("500000000"));
    }

    @Test
    void given_fullWriteCommandWithNullNewFields_when_updateConfig_then_wireCarriesNullVerbatimWithoutCurrentBackfill() {
        when(aiplatformClient.updateAgentConfig(eq("main"), any(AiplatformAgentConfigUpdateWireRequest.class)))
                .thenReturn(agentConfigWire());

        // PUT 全量语义：BFF 不读 current 回填——缺省新字段原样 null 出站（provider 回落缺省：
        // 安全审核开、上限清空覆盖），不得把 agentConfigWire 的当前覆盖值代填进去
        agentConfigAppService.updateConfig("main",
                new AiplatformAgentConfigUpdateCommand("新 prompt", null, null, null, null, null, null, null));

        ArgumentCaptor<AiplatformAgentConfigUpdateWireRequest> captor =
                ArgumentCaptor.forClass(AiplatformAgentConfigUpdateWireRequest.class);
        verify(aiplatformClient).updateAgentConfig(eq("main"), captor.capture());
        verify(aiplatformClient, never()).getAgentConfig("main");
        assertThat(captor.getValue()).isEqualTo(new AiplatformAgentConfigUpdateWireRequest(
                "新 prompt", null, null, null, null, null, null, null));
    }

    @Test
    void given_traceWires_when_listTraces_then_twentyFacetsMirrored() {
        when(aiplatformClient.listAgentConfigTraces("main")).thenReturn(List.of(
                new AiplatformAgentConfigTraceWireResponse(
                        "3900000002222222",
                        "首次覆盖 prompt 全文", "pro", true, false, false,
                        300, 240, new BigInteger("400000000"),
                        null, null, true, true, true,
                        null, null, null,
                        "700200", "运营·技能管理员", LocalDateTime.of(2026, 11, 3, 9, 0, 0))));

        var traces = agentConfigAppService.listTraces("main");

        // 留痕行 wire → 北向逐字段（20 件）：old 快照＝回滚写回依据，new prompt/配置/上限
        // null＝本次清空回落（如实在场），开关件恒在场
        assertThat(traces).hasSize(1);
        var trace = traces.get(0);
        assertThat(trace.id()).isEqualTo("3900000002222222");
        assertThat(trace.oldSystemPrompt()).isEqualTo("首次覆盖 prompt 全文");
        assertThat(trace.oldModelConfigKey()).isEqualTo("pro");
        assertThat(trace.oldWebSearchEnabled()).isTrue();
        assertThat(trace.oldFetchUrlEnabled()).isFalse();
        assertThat(trace.oldSafetyCheckEnabled()).isFalse();
        assertThat(trace.oldRoundsLimit()).isEqualTo(300);
        assertThat(trace.oldDurationLimitMinutes()).isEqualTo(240);
        assertThat(trace.oldPromptTokensLimit()).isEqualTo(new BigInteger("400000000"));
        assertThat(trace.newSystemPrompt()).isNull();
        assertThat(trace.newModelConfigKey()).isNull();
        assertThat(trace.newWebSearchEnabled()).isTrue();
        assertThat(trace.newFetchUrlEnabled()).isTrue();
        assertThat(trace.newSafetyCheckEnabled()).isTrue();
        assertThat(trace.newRoundsLimit()).isNull();
        assertThat(trace.newDurationLimitMinutes()).isNull();
        assertThat(trace.newPromptTokensLimit()).isNull();
        assertThat(trace.operatorId()).isEqualTo("700200");
        assertThat(trace.operatorName()).isEqualTo("运营·技能管理员");
        assertThat(trace.operatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 3, 9, 0, 0));
    }

    @Test
    void given_edgeWires_when_getEdgeModelConfig_then_eightFacetsMirrored() {
        when(aiplatformClient.getEdgeModelConfig("refinement")).thenReturn(edgeModelConfigWire(
                "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 1, 10, 15, 0)));

        var config = agentConfigAppService.getEdgeModelConfig("refinement");

        // wire → 北向逐字段（8 件，值面仅配置键——字段名对齐两座面）；缺省配置 flash＝
        // AgentEdgePoint 定死
        assertThat(config.agentKey()).isEqualTo("refinement");
        assertThat(config.agentName()).isEqualTo("候选经验提炼");
        assertThat(config.modelConfigKey()).isEqualTo("pro");
        assertThat(config.modelConfigKeyOverridden()).isTrue();
        assertThat(config.defaultModelConfigKey()).isEqualTo("flash");
        assertThat(config.operatorId()).isEqualTo("700210");
        assertThat(config.operatorName()).isEqualTo("运营·智能体管理员");
        assertThat(config.updatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 1, 10, 15, 0));
    }

    @Test
    void given_edgeUpdateCommand_when_updateEdgeModel_then_singleFieldWireCommandMirrored() {
        when(aiplatformClient.updateEdgeModel(eq("refinement"), any(AiplatformEdgeModelUpdateWireRequest.class)))
                .thenReturn(edgeModelConfigWire(
                        "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 3, 9, 40, 0)));

        // 北向单字段命令 → wire {modelConfigKey} 单字段（窄形拒绝误带——边缘点无 prompt/开关
        // 语义）；配置键即时校验（PRJ_074/075）归 provider 写用例
        var receipt = agentConfigAppService.updateEdgeModel("refinement",
                new AiplatformEdgeModelUpdateCommand("pro"));

        ArgumentCaptor<AiplatformEdgeModelUpdateWireRequest> captor =
                ArgumentCaptor.forClass(AiplatformEdgeModelUpdateWireRequest.class);
        verify(aiplatformClient).updateEdgeModel(eq("refinement"), captor.capture());
        assertThat(captor.getValue()).isEqualTo(new AiplatformEdgeModelUpdateWireRequest("pro"));

        // 回执映射（与 GET 同形）
        assertThat(receipt.modelConfigKey()).isEqualTo("pro");
        assertThat(receipt.modelConfigKeyOverridden()).isTrue();
        assertThat(receipt.defaultModelConfigKey()).isEqualTo("flash");
    }

    @Test
    void given_edgeTraceWires_when_listEdgeModelTraces_then_configColumnChangesMirrored() {
        when(aiplatformClient.listEdgeModelTraces("refinement")).thenReturn(List.of(
                new AiplatformAgentConfigTraceWireResponse(
                        "3900000003333333",
                        null, "flash", true, true, true,
                        null, null, null,
                        null, "pro", true, true, true,
                        null, null, null,
                        "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 1, 10, 15, 0))));

        var traces = agentConfigAppService.listEdgeModelTraces("refinement");

        // 边缘留痕与两座同形映射：只有配置列在动（flash→pro），prompt null、开关（工具两件
        // ＋内容安全审核）恒 true、生成上限三件 null＝边缘行结构性缺省态（provider 边缘写把
        // 非配置覆盖列归缺省）
        assertThat(traces).hasSize(1);
        assertThat(traces.get(0).oldModelConfigKey()).isEqualTo("flash");
        assertThat(traces.get(0).newModelConfigKey()).isEqualTo("pro");
        assertThat(traces.get(0).oldSystemPrompt()).isNull();
        assertThat(traces.get(0).newSystemPrompt()).isNull();
        assertThat(traces.get(0).oldWebSearchEnabled()).isTrue();
        assertThat(traces.get(0).newWebSearchEnabled()).isTrue();
        assertThat(traces.get(0).oldFetchUrlEnabled()).isTrue();
        assertThat(traces.get(0).newFetchUrlEnabled()).isTrue();
        assertThat(traces.get(0).oldSafetyCheckEnabled()).isTrue();
        assertThat(traces.get(0).newSafetyCheckEnabled()).isTrue();
        assertThat(traces.get(0).oldRoundsLimit()).isNull();
        assertThat(traces.get(0).newRoundsLimit()).isNull();
        assertThat(traces.get(0).oldDurationLimitMinutes()).isNull();
        assertThat(traces.get(0).newDurationLimitMinutes()).isNull();
        assertThat(traces.get(0).oldPromptTokensLimit()).isNull();
        assertThat(traces.get(0).newPromptTokensLimit()).isNull();
        assertThat(traces.get(0).operatorName()).isEqualTo("运营·智能体管理员");
    }

    @Test
    void given_prj064FromDownstream_when_getEdgeModelConfig_then_errorEnvelopePropagatedWithoutMapping() {
        when(aiplatformClient.getEdgeModelConfig("precheck")).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":4064,\"message\":\"边缘调用点不存在（配置面只有 naming/compaction/classification/refinement 四点）\","
                                + "\"data\":null}")));

        assertThatThrownBy(() -> agentConfigAppService.getEdgeModelConfig("precheck"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // PRJ_064 → HTTP 404 + 数字业务码 4064（边缘面只有四点——已退场的 precheck
                    // 等未知键透传不预校验，归 provider 裁决）
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4064);
                    assertThat(upstream.getMessage()).isEqualTo(
                            "边缘调用点不存在（配置面只有 naming/compaction/classification/refinement 四点）");
                });
    }

    // ========== 项目清单 · query→wire 映射（status 单选）+ 分页 1-based 透传 ==========

    @Test
    void given_projectQueryAndPage_when_list_then_wireRequestMappedAndPageEchoedFromProvider() {
        when(aiplatformClient.listProjects(any(), eq(3), eq(20))).thenReturn(new PageResponse<>(List.of(
                new AiplatformProjectSummaryWireResponse(
                        "3829492007654321", "英语学习助手",
                        "1001", 1, "账号", "文野",
                        1, "官网", 3, "已归档", true,
                        LocalDateTime.of(2026, 8, 1, 9, 0, 0),
                        LocalDateTime.of(2026, 9, 1, 12, 0, 0), true,
                        "http://10001.localhost/", 5, "运行中")), 7, 3, 20));

        PageResponse<AiplatformProjectSummaryResponse> page = projectAppService.list(
                new AiplatformProjectQuery(3,
                        LocalDateTime.of(2026, 9, 1, 0, 0, 0),
                        LocalDateTime.of(2026, 9, 15, 23, 59, 59),
                        "1001", "3829492007654321", true, "学习", 5), 3, 20);

        // 出站参数：北向 query → wire 过滤记录逐字段映射（status 三档单选单值；#164 删 externalId，增
        // ownerAccountId/keyword/containerStatus）；page 1-based 直传（3→3，无 ±1）
        ArgumentCaptor<AiplatformProjectListWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformProjectListWireRequest.class);
        verify(aiplatformClient).listProjects(wireCaptor.capture(), eq(3), eq(20));
        assertThat(wireCaptor.getValue()).isEqualTo(new AiplatformProjectListWireRequest(
                3,
                LocalDateTime.of(2026, 9, 1, 0, 0, 0),
                LocalDateTime.of(2026, 9, 15, 23, 59, 59),
                "1001", "3829492007654321", true, "学习", 5));

        // 回显取 provider 回报值；wire → response 逐字段（归属人四字段＋type/status Integer + *Name＋
        // previewUrl/containerStatus 三件＋archived Boolean）
        assertThat(page.total()).isEqualTo(7L);
        assertThat(page.page()).isEqualTo(3);
        var row = page.items().get(0);
        assertThat(row.id()).isEqualTo("3829492007654321");
        assertThat(row.ownerAccountId()).isEqualTo("1001");
        assertThat(row.ownerKind()).isEqualTo(1);
        assertThat(row.ownerKindName()).isEqualTo("账号");
        assertThat(row.ownerDisplayName()).isEqualTo("文野");
        assertThat(row.type()).isEqualTo(1);
        assertThat(row.typeName()).isEqualTo("官网");
        assertThat(row.status()).isEqualTo(3);
        assertThat(row.statusName()).isEqualTo("已归档");
        assertThat(row.archived()).isTrue();
        // 保持运行开关（#740，issue #159）：清单行带 keepRunning
        assertThat(row.keepRunning()).isTrue();
        assertThat(row.previewUrl()).isEqualTo("http://10001.localhost/");
        assertThat(row.containerStatus()).isEqualTo(5);
        assertThat(row.containerStatusName()).isEqualTo("运行中");
    }

    // ========== 项目详情 · 订单引用 + 成本指针映射 ==========

    @Test
    void given_projectDetailWire_when_getDetail_then_orderRefsAndCostSummaryMapped() {
        when(aiplatformClient.getProject("3829492007654321")).thenReturn(
                new AiplatformProjectDetailWireResponse(
                        "3829492007654321", "英语学习助手",
                        "1001", 1, "账号", "文野", "3829492009999999",
                        1, "官网", 1, "进行中", false,
                        LocalDateTime.of(2026, 9, 10, 14, 20, 0),
                        LocalDateTime.of(2026, 9, 14, 18, 30, 0),
                        LocalDateTime.of(2026, 9, 10, 20, 0, 0),
                        LocalDateTime.of(2026, 9, 11, 8, 0, 0),
                        new AiplatformOrderBriefWireResponse("3829492001234567", 2, "已报价"),
                        new AiplatformOrderBriefWireResponse("3829492005555444", 4, "已归档"),
                        new AiplatformProjectDetailWireResponse.CostSummary(
                                Map.of("CNY", new BigDecimal("12.3456")), true),
                        true,  // needsUserSupplement（#119）
                        true, "给客户A演示", LocalDateTime.of(2026, 12, 29, 10, 0, 0), true,
                        "http://10001.localhost/", 5, "运行中"));

        AiplatformProjectDetailResponse detail = projectAppService.getDetail("3829492007654321");

        // wire → response 逐字段：订单引用（activeOrder 未终结/latestOrder 最近）+ 成本指针（Map 原样 + unpriced）
        assertThat(detail.ownerAccountId()).isEqualTo("1001");
        assertThat(detail.ownerKind()).isEqualTo(1);
        assertThat(detail.ownerKindName()).isEqualTo("账号");
        assertThat(detail.ownerDisplayName()).isEqualTo("文野");
        assertThat(detail.workspaceId()).isEqualTo("3829492009999999");
        assertThat(detail.activeOrder().id()).isEqualTo("3829492001234567");
        assertThat(detail.activeOrder().status()).isEqualTo(2);
        assertThat(detail.latestOrder().statusName()).isEqualTo("已归档");
        assertThat(detail.costSummary().cost()).containsEntry("CNY", new BigDecimal("12.3456"));
        assertThat(detail.costSummary().unpriced()).isTrue();
        assertThat(detail.prdProducedAt()).isEqualTo(LocalDateTime.of(2026, 9, 10, 20, 0, 0));
        // 盖帽标志（#119，对接 aiplatform #390）：Boolean 直读透传，置位态如实 true
        assertThat(detail.needsUserSupplement()).isTrue();
        // 保持运行四件（#740/#741，issue #159）：wire → response 逐字段
        assertThat(detail.keepRunning()).isTrue();
        assertThat(detail.keepRunningNote()).isEqualTo("给客户A演示");
        assertThat(detail.keepRunningEnabledAt()).isEqualTo(LocalDateTime.of(2026, 12, 29, 10, 0, 0));
        assertThat(detail.keepRunningStarting()).isTrue();
        // 预览链接与容器状态三件（#747，issue #164）
        assertThat(detail.previewUrl()).isEqualTo("http://10001.localhost/");
        assertThat(detail.containerStatus()).isEqualTo(5);
        assertThat(detail.containerStatusName()).isEqualTo("运行中");
    }

    // ========== 「保持运行」开关操作记录 · 委托 + 映射 + 错误透传 ==========

    @Test
    void given_keepRunningActionPage_when_listKeepRunningActions_then_rowsMappedAndPageEchoed() {
        when(aiplatformClient.listProjectKeepRunningActions("3829492007654321", 2, 10)).thenReturn(
                new PageResponse<>(List.of(
                        new AiplatformKeepRunningActionWireResponse(
                                "700202", 2, "关闭", null,
                                "700100", "运营·小刘", LocalDateTime.of(2026, 12, 29, 11, 0, 0)),
                        new AiplatformKeepRunningActionWireResponse(
                                "700201", 1, "打开", "给客户A演示",
                                "700100", "运营·小刘", LocalDateTime.of(2026, 12, 29, 10, 0, 0))),
                        2, 2, 10));

        PageResponse<AiplatformKeepRunningActionResponse> page =
                projectAppService.listKeepRunningActions("3829492007654321", 2, 10);

        verify(aiplatformClient).listProjectKeepRunningActions("3829492007654321", 2, 10);
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.size()).isEqualTo(10);
        var closed = page.items().get(0);
        assertThat(closed.id()).isEqualTo("700202");
        assertThat(closed.action()).isEqualTo(2);
        assertThat(closed.actionName()).isEqualTo("关闭");
        assertThat(closed.note()).isNull();
        assertThat(closed.operatorId()).isEqualTo("700100");
        assertThat(closed.operatorName()).isEqualTo("运营·小刘");
        assertThat(closed.actedAt()).isEqualTo(LocalDateTime.of(2026, 12, 29, 11, 0, 0));
        var opened = page.items().get(1);
        assertThat(opened.action()).isEqualTo(1);
        assertThat(opened.actionName()).isEqualTo("打开");
        assertThat(opened.note()).isEqualTo("给客户A演示");
    }

    @Test
    void given_prj001FromDownstream_when_listKeepRunningActions_then_errorPassedThrough() {
        when(aiplatformClient.listProjectKeepRunningActions("not-a-number", 1, 20)).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":4001,\"message\":\"项目不存在\",\"data\":null}")));

        assertThatThrownBy(() -> projectAppService.listKeepRunningActions("not-a-number", 1, 20))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4001);
                    assertThat(upstream.getMessage()).isEqualTo("项目不存在");
                });
    }

    // ========== 保持运行开关写口 · 委托 + 回执映射 + 错误透传 ==========

    @Test
    void given_toggleCommand_when_setKeepRunning_then_delegatedAndDetailMapped() {
        when(aiplatformClient.setProjectKeepRunning(eq("3829492007654321"), any())).thenReturn(
                new AiplatformProjectDetailWireResponse(
                        "3829492007654321", "英语学习助手",
                        "1001", 1, "账号", "文野", "3829492009999999",
                        1, "官网", 1, "进行中", false,
                        LocalDateTime.of(2026, 9, 10, 14, 20, 0),
                        LocalDateTime.of(2026, 9, 14, 18, 30, 0),
                        LocalDateTime.of(2026, 9, 10, 20, 0, 0),
                        LocalDateTime.of(2026, 9, 11, 8, 0, 0),
                        null, null, null, null,
                        true, "给客户A演示", LocalDateTime.of(2026, 12, 29, 10, 0, 0), true,
                        "http://10001.localhost/", 5, "运行中"));

        AiplatformProjectDetailResponse detail = projectAppService.setKeepRunning("3829492007654321",
                new AiplatformKeepRunningToggleCommand(true, "给客户A演示"));

        ArgumentCaptor<AiplatformKeepRunningToggleWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformKeepRunningToggleWireRequest.class);
        verify(aiplatformClient).setProjectKeepRunning(eq("3829492007654321"), wireCaptor.capture());
        // 北向命令 → 出站 wire 命令体逐字段（enabled/note）
        assertThat(wireCaptor.getValue().enabled()).isTrue();
        assertThat(wireCaptor.getValue().note()).isEqualTo("给客户A演示");
        assertThat(detail.keepRunning()).isTrue();
        assertThat(detail.keepRunningNote()).isEqualTo("给客户A演示");
        assertThat(detail.keepRunningEnabledAt()).isEqualTo(LocalDateTime.of(2026, 12, 29, 10, 0, 0));
        assertThat(detail.keepRunningStarting()).isTrue();
        // 写口回执＝更新后的项目详情（新契约字段同步映射）
        assertThat(detail.previewUrl()).isEqualTo("http://10001.localhost/");
        assertThat(detail.containerStatus()).isEqualTo(5);
        assertThat(detail.containerStatusName()).isEqualTo("运行中");
    }

    @Test
    void given_nullToggleCommand_when_setKeepRunning_then_wireCarriesNullInPlace() {
        when(aiplatformClient.setProjectKeepRunning(eq("3829492007654321"), any())).thenReturn(
                new AiplatformProjectDetailWireResponse(
                        "3829492007654321", "英语学习助手",
                        "1001", 1, "账号", "文野", "3829492009999999",
                        1, "官网", 1, "进行中", false,
                        LocalDateTime.of(2026, 9, 10, 14, 20, 0),
                        LocalDateTime.of(2026, 9, 14, 18, 30, 0),
                        LocalDateTime.of(2026, 9, 10, 20, 0, 0),
                        LocalDateTime.of(2026, 9, 11, 8, 0, 0),
                        null, null, null, null,
                        false, null, null, false, null, null, null));

        AiplatformProjectDetailResponse detail = projectAppService.setKeepRunning("3829492007654321", null);

        ArgumentCaptor<AiplatformKeepRunningToggleWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformKeepRunningToggleWireRequest.class);
        verify(aiplatformClient).setProjectKeepRunning(eq("3829492007654321"), wireCaptor.capture());
        // 缺 body 不代填不预校验：null 原样出站在场，由 provider 判 400 PRJ_112
        assertThat(wireCaptor.getValue().enabled()).isNull();
        assertThat(wireCaptor.getValue().note()).isNull();
        assertThat(detail.keepRunning()).isFalse();
        assertThat(detail.keepRunningNote()).isNull();
        assertThat(detail.keepRunningEnabledAt()).isNull();
        assertThat(detail.keepRunningStarting()).isFalse();
    }

    @Test
    void given_prj111FromDownstream_when_setKeepRunning_then_errorPassedThrough() {
        when(aiplatformClient.setProjectKeepRunning(eq("3829492007654321"), any())).thenThrow(
                AiplatformUpstreamException.from(
                        new OpenApiClientException(409,
                                "{\"code\":4111,\"message\":\"项目还没有生成过系统，不能打开「保持运行」——请先完成一次生成\",\"data\":null}")));

        assertThatThrownBy(() -> projectAppService.setKeepRunning("3829492007654321",
                new AiplatformKeepRunningToggleCommand(true, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(4111);
                    assertThat(upstream.getMessage()).contains("还没有生成过系统");
                });
    }

    // ========== 深读三组 · 对话史 / PRD / 版本 ==========

    @Test
    void given_conversationWire_when_getConversation_then_kindsAndPayloadsMapped() {
        when(aiplatformClient.getConversation("3829492007654321")).thenReturn(List.of(
                new AiplatformConversationEntryWireResponse(
                        90001L, 1, "用户发言", null, "首页加一个轮播图",
                        null, null, null, List.of(Map.of("type", "circle")), null, null, false,
                        LocalDateTime.of(2026, 9, 12, 10, 0, 0)),
                new AiplatformConversationEntryWireResponse(
                        90002L, 3, "问答卡", null, null,
                        Map.of("questionId", "q-77"), 2, null, null, null, null, false,
                        LocalDateTime.of(2026, 9, 12, 10, 1, 0)),
                new AiplatformConversationEntryWireResponse(
                        90003L, 5, "收尾卡", "run-abc123", null,
                        null, null, Map.of("runId", "run-abc123", "commitHash", "abc"), null, null, null, false,
                        LocalDateTime.of(2026, 9, 12, 11, 30, 0)),
                new AiplatformConversationEntryWireResponse(
                        90004L, 7, "报价卡", null, null,
                        null, null, null, null, Map.of("orderId", "3897654321098765432", "event", "quoted"),
                        null, false,
                        LocalDateTime.of(2026, 9, 12, 12, 0, 0)),
                new AiplatformConversationEntryWireResponse(
                        90005L, 8, "失败留账", "run-def456", null,
                        null, null, null, null, null,
                        Map.of("error", "模型响应超时", "durationMs", 183420L,
                                "attempts", List.of(Map.of("attempt", 1, "modelId", "deepseek-v4-flash"))),
                        false,
                        LocalDateTime.of(2026, 9, 12, 12, 30, 0))));

        var entries = projectAppService.getConversation("3829492007654321");

        // kind Integer code + kindName 随行（aiplatform#186 provider 出口提供）；载荷 Map/List 原样透传
        assertThat(entries).hasSize(5);
        var user = entries.get(0);
        assertThat(user.kind()).isEqualTo(1);
        assertThat(user.kindName()).isEqualTo("用户发言");
        assertThat(user.attachments()).hasSize(1);
        assertThat(user.questionOrdinal()).isNull();
        var question = entries.get(1);
        assertThat(question.kind()).isEqualTo(3);
        // questionOrdinal「第 N 问」序号纯透传（#140：服务端单源，AppService 零复算——实值与 null 两态都如实）
        assertThat(question.questionOrdinal()).isEqualTo(2);
        var closing = entries.get(2);
        assertThat(closing.kind()).isEqualTo(5);
        assertThat(closing.closing()).containsEntry("commitHash", "abc");
        assertThat(closing.questionOrdinal()).isNull();
        // 报价卡（kind=7，provider #203）：quote 载荷原样透传（仅事件＋订单引用，不含金额——视镜 ADR-0017）
        var quote = entries.get(3);
        assertThat(quote.kind()).isEqualTo(7);
        assertThat(quote.kindName()).isEqualTo("报价卡");
        assertThat(quote.quote())
                .containsEntry("orderId", "3897654321098765432")
                .containsEntry("event", "quoted");
        assertThat(quote.questionOrdinal()).isNull();
        assertThat(quote.failure()).isNull();
        // 失败留账（kind=8，provider #418——#146 终检补镜）：failure 载荷原样透传（BFF 不解读内部结构）
        var failure = entries.get(4);
        assertThat(failure.kind()).isEqualTo(8);
        assertThat(failure.kindName()).isEqualTo("失败留账");
        assertThat(failure.failure())
                .containsEntry("error", "模型响应超时")
                .containsEntry("durationMs", 183420L);
    }

    @Test
    void given_prdAndVersionsWire_when_deepRead_then_mappedVerbatim() {
        when(aiplatformClient.getPrd("3829492007654321")).thenReturn(new AiplatformPrdWireResponse(
                "3829492007654321", "# PRD\n\n做一个英语学习助手……", Instant.parse("2026-09-12T08:30:00Z")));
        when(aiplatformClient.listVersions("3829492007654321")).thenReturn(List.of(
                new AiplatformVersionWireResponse(
                        "abc", "轮播图上线", 2, "run-abc123", null,
                        LocalDateTime.of(2026, 9, 12, 11, 30, 0), true, true)));
        when(aiplatformClient.getVersion("3829492007654321", "abc")).thenReturn(
                new AiplatformVersionDetailWireResponse(
                        "abc", "轮播图上线", "run-abc123", null,
                        LocalDateTime.of(2026, 9, 12, 11, 30, 0), null));

        // PRD：markdown 正文 + updatedAt Instant 原样
        var prd = projectAppService.getPrd("3829492007654321");
        assertThat(prd.content()).startsWith("# PRD");
        assertThat(prd.updatedAt()).isEqualTo(Instant.parse("2026-09-12T08:30:00Z"));

        // 版本列表：run 版本 runId 非空 / rollbackFrom null；三个标记字段逐位直通
        // （versionNo vN／current 序列首条＝最新交付／confirmed 项目确认指针所指、已用于签约）
        var versions = projectAppService.listVersions("3829492007654321");
        assertThat(versions).hasSize(1);
        assertThat(versions.get(0).runId()).isEqualTo("run-abc123");
        assertThat(versions.get(0).rollbackFrom()).isNull();
        assertThat(versions.get(0).versionNo()).isEqualTo(2);
        assertThat(versions.get(0).current()).isTrue();
        assertThat(versions.get(0).confirmed()).isTrue();

        // 版本详情：closing 恒 null（版本不挂收尾卡——字段在场出 null，不臆造空对象）
        var version = projectAppService.getVersion("3829492007654321", "abc");
        assertThat(version.closing()).isNull();
    }

    // ========== 项目详情错误 · 透传不映射 ==========

    @Test
    void given_prj001FromDownstream_when_getProject_then_propagateWithoutMapping() {
        when(aiplatformClient.getProject("3829499999999999")).thenThrow(
                AiplatformUpstreamException.from(
                        new OpenApiClientException(404, "{\"code\":4001,\"message\":\"项目不存在\",\"data\":null}")));

        assertThatThrownBy(() -> projectAppService.getDetail("3829499999999999"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4001);
                    assertThat(upstream.getMessage()).isEqualTo("项目不存在");
                });
    }

    // ========== 项目文件区（#71）· 文件树/文件内容映射 + 文件包二进制载体保全 ==========

    @Test
    void given_filesWire_when_getFiles_then_fileTreeMapped() {
        when(aiplatformClient.getProjectFiles("3829492007654321")).thenReturn(
                new AiplatformProjectFilesWireResponse("3829492007654321", List.of(
                        new AiplatformProjectFilesWireResponse.FileEntry("README.md", 512L),
                        new AiplatformProjectFilesWireResponse.FileEntry("docs/PRD.md", 4096L))));

        var files = projectAppService.getFiles("3829492007654321");

        // wire → response 逐字段：{projectId, files:[{path, size}]}——size long（字节）
        assertThat(files.projectId()).isEqualTo("3829492007654321");
        assertThat(files.files()).hasSize(2);
        assertThat(files.files().get(0).path()).isEqualTo("README.md");
        assertThat(files.files().get(0).size()).isEqualTo(512L);
        assertThat(files.files().get(1).path()).isEqualTo("docs/PRD.md");
        assertThat(files.files().get(1).size()).isEqualTo(4096L);
    }

    @Test
    void given_fileContentWire_when_getFileContent_then_pathAndContentMapped() {
        when(aiplatformClient.getProjectFileContent("3829492007654321", "docs/PRD.md"))
                .thenReturn(new AiplatformProjectFileContentWireResponse(
                        "docs/PRD.md", "# PRD\n\n做一个英语学习助手……"));

        var content = projectAppService.getFileContent("3829492007654321", "docs/PRD.md");

        // {path, content} 逐字段（path 原样回显）；只读策略归 provider，BFF 不预检不解释
        assertThat(content.path()).isEqualTo("docs/PRD.md");
        assertThat(content.content()).startsWith("# PRD");
    }

    @Test
    void given_tarGzFromDownstream_when_getFilesPackage_then_bytesAndRawHeadersPreserved() {
        byte[] tarGz = {(byte) 0x1f, (byte) 0x8b, 0x08, 0x00, (byte) 0xff, 0x41, 0x00};
        HttpHeaders providerHeaders = HttpHeaders.of(Map.of(
                "Content-Type", List.of("application/gzip"),
                "Content-Disposition", List.of("attachment; filename=\"3829492007654321-archive.tar.gz\"")),
                (a, b) -> true);
        when(aiplatformClient.downloadProjectFilesPackage("3829492007654321"))
                .thenReturn(new BinaryResponse(200, providerHeaders, tarGz));

        var pkg = projectAppService.getFilesPackage("3829492007654321");

        // 字节逐位保全 + provider 响应头 raw 值透传（sealed/source 两态文件名由 provider 决定）
        assertThat(pkg.content()).containsExactly(tarGz);
        assertThat(pkg.contentType()).isEqualTo("application/gzip");
        assertThat(pkg.contentDisposition()).isEqualTo("attachment; filename=\"3829492007654321-archive.tar.gz\"");
    }

    @Test
    void given_prj020FromDownstream_when_getFileContent_then_propagateWithoutMapping() {
        when(aiplatformClient.getProjectFileContent(eq("3829492007654321"), eq(".env"))).thenThrow(
                AiplatformUpstreamException.from(
                        new OpenApiClientException(400,
                                "{\"code\":4020,\"message\":\"该文件不在可浏览范围\",\"data\":null}")));

        assertThatThrownBy(() -> projectAppService.getFileContent("3829492007654321", ".env"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4020);
                    assertThat(upstream.getMessage()).isEqualTo("该文件不在可浏览范围");
                });
    }

    // ========== 沙箱清单 · query→wire 映射（期望态/实态两维）+ 分页 1-based 透传 ==========

    @Test
    void given_workspaceQueryAndPage_when_list_then_wireRequestMappedAndPageEchoedFromProvider() {
        when(aiplatformClient.listWorkspaces(any(), eq(2), eq(20))).thenReturn(new PageResponse<>(List.of(
                new AiplatformWorkspaceSummaryWireResponse(
                        "3829492009999999", "ws-3829492009999999",
                        1, "开发", 2, "就绪", 1, "运行", 3, "无容器",
                        LocalDateTime.of(2026, 9, 14, 22, 10, 0),
                        2147483648L, LocalDateTime.of(2026, 9, 14, 22, 11, 0),
                        null, null, null,
                        new AiplatformWorkspaceSummaryWireResponse.ProjectRef(
                                "3829492007654321", "英语学习助手", false, true)),
                // 在册失联行（#488，issue #127）：项目行已删而物理资源仍在——lostAt 判定时刻在场、
                // 无所属项目（软引用容缺）；只标记待人工裁决，处置出口＝一键回收
                new AiplatformWorkspaceSummaryWireResponse(
                        "3829492006666666", "ws-3829492006666666",
                        1, "开发", 2, "就绪", 2, "休眠", 3, "无容器",
                        LocalDateTime.of(2026, 9, 1, 8, 0, 0),
                        null, LocalDateTime.of(2026, 9, 1, 8, 5, 0),
                        LocalDateTime.of(2026, 9, 2, 10, 5, 0), null, null, null)), 17, 2, 20));

        PageResponse<AiplatformWorkspaceSummaryResponse> page = workspaceAppService.list(
                new AiplatformWorkspaceQuery(1, 3, "3829492007654321"), 2, 20);

        // 出站参数：北向 query → wire 过滤记录逐字段映射（漂移清单口径：desired=1 期望运行 + actual=3 实态无容器
        // + projectId 所属项目精确——#164）；page 1-based 直传（2→2，无 ±1）
        ArgumentCaptor<AiplatformWorkspaceListWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformWorkspaceListWireRequest.class);
        verify(aiplatformClient).listWorkspaces(wireCaptor.capture(), eq(2), eq(20));
        assertThat(wireCaptor.getValue()).isEqualTo(
                new AiplatformWorkspaceListWireRequest(1, 3, "3829492007654321"));

        // 回显取 provider 回报值；wire → response 逐字段（四枚举 code+*Name、卷大小 Long、项目引用嵌套）
        assertThat(page.total()).isEqualTo(17L);
        assertThat(page.page()).isEqualTo(2);
        var drift = page.items().get(0);
        assertThat(drift.workspaceId()).isEqualTo("3829492009999999");
        assertThat(drift.desiredState()).isEqualTo(1);
        assertThat(drift.desiredStateName()).isEqualTo("运行");
        assertThat(drift.containerState()).isEqualTo(3);
        assertThat(drift.containerStateName()).isEqualTo("无容器");
        assertThat(drift.volumeSizeBytes()).isEqualTo(2147483648L);
        assertThat(drift.sampledAt()).isEqualTo(LocalDateTime.of(2026, 9, 14, 22, 11, 0));
        assertThat(drift.lostAt()).isNull();
        assertThat(drift.project().projectId()).isEqualTo("3829492007654321");
        assertThat(drift.project().archived()).isFalse();
        // 所属项目引用带保持运行标记（#740，issue #159）
        assertThat(drift.project().keepRunning()).isTrue();

        // 在册失联行（#488，issue #127）：lostAt 判定时刻透传不丢、项目引用如实为 null
        var lost = page.items().get(1);
        assertThat(lost.lostAt()).isEqualTo(LocalDateTime.of(2026, 9, 2, 10, 5, 0));
        assertThat(lost.project()).isNull();
    }

    // ========== 沙箱详情 · 资源观测 + 项目引用映射 ==========

    @Test
    void given_workspaceDetailWire_when_getDetail_then_resourcesAndProjectRefMapped() {
        when(aiplatformClient.getWorkspace("3829492007777777")).thenReturn(
                new AiplatformWorkspaceDetailWireResponse(
                        "3829492007777777", "ws-3829492007777777", "net-3829492007777777",
                        1, "开发", 2, "就绪", null, 3, "封存", 3, "无容器",
                        LocalDateTime.of(2026, 9, 13, 18, 0, 0), null,
                        LocalDateTime.of(2026, 9, 13, 18, 1, 0),
                        // 在册失联判定时刻（#488，issue #127）：项目行已删而物理资源仍在的静止现场标记
                        LocalDateTime.of(2026, 9, 10, 8, 30, 0),
                        LocalDateTime.of(2026, 9, 13, 18, 0, 0),
                        "workspace-archives/3829492007777777.tar.gz", 89128960L,
                        LocalDateTime.of(2026, 9, 8, 10, 0, 0),
                        LocalDateTime.of(2026, 9, 13, 18, 0, 0),
                        List.of(new AiplatformWorkspaceDetailWireResponse.MiddlewareResourceObservation(
                                1, "mw-3829492007777777-pg",
                                "postgresql://semgravio:secret@mw-3829492007777777-pg:5432/semgravio")),
                        new AiplatformWorkspaceSummaryWireResponse.ProjectRef(
                                "3829492007654321", "英语学习助手", false, true)));

        AiplatformWorkspaceDetailResponse detail = workspaceAppService.getDetail("3829492007777777");

        // wire → response 逐字段：封存态全量（封存包寻址键/审计列）+ 资源观测 + 项目引用
        assertThat(detail.networkName()).isEqualTo("net-3829492007777777");
        assertThat(detail.provisionError()).isNull();
        assertThat(detail.desiredStateName()).isEqualTo("封存");
        assertThat(detail.archivePath()).isEqualTo("workspace-archives/3829492007777777.tar.gz");
        assertThat(detail.archiveSizeBytes()).isEqualTo(89128960L);
        assertThat(detail.sampledAt()).isEqualTo(LocalDateTime.of(2026, 9, 13, 18, 1, 0));
        assertThat(detail.lostAt()).isEqualTo(LocalDateTime.of(2026, 9, 10, 8, 30, 0));
        assertThat(detail.resources()).hasSize(1);
        assertThat(detail.resources().get(0).kind()).isEqualTo(1);
        assertThat(detail.resources().get(0).internalUrl()).startsWith("postgresql://");
        assertThat(detail.project().name()).isEqualTo("英语学习助手");
        assertThat(detail.project().keepRunning()).isTrue();
    }

    // ========== 四干预动作 · 委托 + 回执映射 + 错误透传 ==========

    @Test
    void given_wakeReceipt_when_wake_then_delegatedAndDetailMapped() {
        when(aiplatformClient.wakeWorkspace("3829492009999999")).thenReturn(
                new AiplatformWorkspaceDetailWireResponse(
                        "3829492009999999", "ws-3829492009999999", "net-3829492009999999",
                        1, "开发", 2, "就绪", null, 1, "运行", 1, "运行中",
                        LocalDateTime.of(2026, 9, 16, 9, 0, 0), 1073741824L,
                        LocalDateTime.of(2026, 9, 16, 9, 1, 0),
                        null, null, null, null,
                        LocalDateTime.of(2026, 9, 8, 10, 0, 0),
                        LocalDateTime.of(2026, 9, 16, 9, 0, 0),
                        List.of(), null));

        AiplatformWorkspaceDetailResponse receipt = workspaceAppService.wake("3829492009999999");

        // 回执＝动作后的观测详情：期望运行 + 实态运行中（收敛完成的新事实）
        assertThat(receipt.desiredState()).isEqualTo(1);
        assertThat(receipt.containerState()).isEqualTo(1);
        assertThat(receipt.containerStateName()).isEqualTo("运行中");
        assertThat(receipt.project()).isNull();
    }

    @Test
    void given_wsp015FromDownstream_when_hibernate_then_propagateWithoutMapping() {
        when(aiplatformClient.hibernateWorkspace("3829492009999999")).thenThrow(
                AiplatformUpstreamException.from(
                        new OpenApiClientException(409,
                                "{\"code\":1015,\"message\":\"编码 run 进行中，沙箱动作被拒（先取消 run 或等收口）\",\"data\":null}")));

        assertThatThrownBy(() -> workspaceAppService.hibernate("3829492009999999"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(1015);
                    assertThat(upstream.getMessage()).isEqualTo("编码 run 进行中，沙箱动作被拒（先取消 run 或等收口）");
                });
    }

    // ========== 成本总览 · query→wire 映射 + 分解嵌套映射 ==========

    @Test
    void given_costWindow_when_getOverview_then_windowMappedAndBreakdownsMapped() {
        Instant from = Instant.parse("2026-09-01T00:00:00Z");
        Instant to = Instant.parse("2026-09-16T00:00:00Z");
        when(aiplatformClient.getCostOverview(new AiplatformCostWindowWireRequest(from, to)))
                .thenReturn(new AiplatformCostOverviewWireResponse(
                        from, to,
                        new AiplatformTokenUsageWireResponse(5000, 1200, 300, 0, 800),
                        Map.of("CNY", new BigDecimal("12.3456")),
                        List.of(new AiplatformCostOverviewWireResponse.ModelUsage(
                                "anthropic", "claude-fable-5",
                                new AiplatformTokenUsageWireResponse(3000, 1000, 300, 0, 800))),
                        List.of(new AiplatformCostOverviewWireResponse.AgentKindUsage(
                                "naming", null,
                                new AiplatformTokenUsageWireResponse(1000, 200, 0, 0, 0))),
                        List.of(
                                new AiplatformCostOverviewWireResponse.BillingItemUsage(
                                        1, "输入（缓存未命中）", "token", BigInteger.valueOf(5000),
                                        Map.of("CNY", new BigDecimal("12.3456"))),
                                new AiplatformCostOverviewWireResponse.BillingItemUsage(
                                        7, "网页搜索", "次", BigInteger.valueOf(1200), Map.of())),
                        List.of(new AiplatformCostOverviewWireResponse.ModelBandCost(
                                "anthropic", "claude-fable-5", 1, "峰",
                                Map.of("CNY", new BigDecimal("3.0")))),
                        List.of(
                                new AiplatformCostOverviewWireResponse.BucketCost(
                                        1, "获客成本",
                                        new AiplatformTokenUsageWireResponse(3500, 1000, 300, 0, 800),
                                        Map.of("CNY", new BigDecimal("9.0"), "USD", new BigDecimal("1.75"))),
                                new AiplatformCostOverviewWireResponse.BucketCost(
                                        2, "用户费用",
                                        new AiplatformTokenUsageWireResponse(1500, 200, 0, 0, 0),
                                        Map.of("CNY", new BigDecimal("3.3456"))))));

        AiplatformCostOverviewResponse overview = costAppService.overview(new AiplatformCostQuery(from, to, null));

        // 出站参数：北向 query → wire 时间窗逐字段映射（from/to Instant 原值）
        verify(aiplatformClient).getCostOverview(new AiplatformCostWindowWireRequest(from, to));

        // wire → response 逐字段：窗口回显 + 五档总量 + 币种分桶 + 双分解
        // （agentKind 裸维度串原值透传、辅助标记 agentKindName=null 不臆造）
        assertThat(overview.from()).isEqualTo(from);
        assertThat(overview.to()).isEqualTo(to);
        assertThat(overview.total().input()).isEqualTo(5000L);
        assertThat(overview.total().reasoning()).isEqualTo(800L);
        assertThat(overview.cost()).containsEntry("CNY", new BigDecimal("12.3456"));
        assertThat(overview.byModel().get(0).model()).isEqualTo("claude-fable-5");
        assertThat(overview.byModel().get(0).tokens().cacheRead()).isEqualTo(300L);
        assertThat(overview.byAgentKind().get(0).agentKind()).isEqualTo("naming");
        assertThat(overview.byAgentKind().get(0).agentKindName()).isNull();

        // byBillingItem（#710 计费项聚合）逐字段映射：billingItem/billingItemName/meteringUnit/
        // quantity/cost——缺价项 cost 空 Map 不伪装 0（BigInteger quantity 直通）
        assertThat(overview.byBillingItem()).hasSize(2);
        var inputItem = overview.byBillingItem().get(0);
        assertThat(inputItem.billingItem()).isEqualTo(1);
        assertThat(inputItem.billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(inputItem.meteringUnit()).isEqualTo("token");
        assertThat(inputItem.quantity()).isEqualTo(BigInteger.valueOf(5000));
        assertThat(inputItem.cost()).containsEntry("CNY", new BigDecimal("12.3456"));
        var webSearchItem = overview.byBillingItem().get(1);
        assertThat(webSearchItem.billingItem()).isEqualTo(7);
        assertThat(webSearchItem.billingItemName()).isEqualTo("网页搜索");
        assertThat(webSearchItem.meteringUnit()).isEqualTo("次");
        assertThat(webSearchItem.quantity()).isEqualTo(BigInteger.valueOf(1200));
        assertThat(webSearchItem.cost()).isEmpty();

        // byModelCost（#499 峰谷维度）：分模型金额按带拆逐字段映射——band Integer code + bandName
        // 随行 + 币种分桶透传；null＝不区分时段分量（按张行恒落此桶）
        assertThat(overview.byModelCost()).hasSize(1);
        assertThat(overview.byModelCost().get(0).band()).isEqualTo(1);
        assertThat(overview.byModelCost().get(0).bandName()).isEqualTo("峰");
        assertThat(overview.byModelCost().get(0).cost())
                .containsEntry("CNY", new BigDecimal("3.0"));

        // byBucket（#536 成本观测切片桶）逐字段映射：bucket Integer code + bucketName 随行 +
        // 该桶五档 + 该桶币种分桶——行序照 provider（桶码升序），BFF 不排序不重算
        assertThat(overview.byBucket()).hasSize(2);
        var acquisition = overview.byBucket().get(0);
        assertThat(acquisition.bucket()).isEqualTo(1);
        assertThat(acquisition.bucketName()).isEqualTo("获客成本");
        assertThat(acquisition.tokens().input()).isEqualTo(3500L);
        assertThat(acquisition.tokens().reasoning()).isEqualTo(800L);
        assertThat(acquisition.cost())
                .containsEntry("CNY", new BigDecimal("9.0"))
                .containsEntry("USD", new BigDecimal("1.75"));
        var userFee = overview.byBucket().get(1);
        assertThat(userFee.bucket()).isEqualTo(2);
        assertThat(userFee.bucketName()).isEqualTo("用户费用");
        assertThat(userFee.tokens().input()).isEqualTo(1500L);
        assertThat(userFee.cost()).containsEntry("CNY", new BigDecimal("3.3456"));
    }

    // ========== unpriced 警示 · 档位映射 ==========

    @Test
    void given_unpricedWire_when_getUnpriced_then_tiersMapped() {
        Instant from = Instant.parse("2026-09-01T00:00:00Z");
        Instant to = Instant.parse("2026-09-16T00:00:00Z");
        when(aiplatformClient.getUnpricedUsage(new AiplatformCostWindowWireRequest(from, to)))
                .thenReturn(new AiplatformUnpricedUsageWireResponse(
                        from, to,
                        List.of(new AiplatformUnpricedUsageWireResponse.UnpricedTier(
                                "openai", "gpt-5.2", 1, "输入（缓存未命中）", "token",
                                null, null, BigInteger.valueOf(700)),
                                new AiplatformUnpricedUsageWireResponse.UnpricedTier(
                                        "imgprov", "qwen-image", 6, "按张", "张",
                                        null, null, BigInteger.valueOf(3)),
                                new AiplatformUnpricedUsageWireResponse.UnpricedTier(
                                        "searchprov", "web-search", 7, "网页搜索", "次",
                                        null, null, BigInteger.valueOf(1000)))));

        AiplatformUnpricedUsageResponse unpriced = costAppService.unpriced(new AiplatformCostQuery(from, to, null));

        // #710 新形八件逐字段映射：billingItem/billingItemName/meteringUnit + quantity 只计无价分量；
        // 按张（存量 6）、网页搜索（7）单位各随 meteringUnit（张/次），BFF 零推导零换算
        assertThat(unpriced.items()).hasSize(3);
        assertThat(unpriced.items().get(0).billingItem()).isEqualTo(1);
        assertThat(unpriced.items().get(0).billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(unpriced.items().get(0).meteringUnit()).isEqualTo("token");
        assertThat(unpriced.items().get(0).quantity()).isEqualTo(BigInteger.valueOf(700));
        assertThat(unpriced.items().get(1).billingItem()).isEqualTo(6);
        assertThat(unpriced.items().get(1).billingItemName()).isEqualTo("按张");
        assertThat(unpriced.items().get(1).meteringUnit()).isEqualTo("张");
        assertThat(unpriced.items().get(1).quantity()).isEqualTo(BigInteger.valueOf(3));
        assertThat(unpriced.items().get(2).billingItem()).isEqualTo(7);
        assertThat(unpriced.items().get(2).billingItemName()).isEqualTo("网页搜索");
        assertThat(unpriced.items().get(2).meteringUnit()).isEqualTo("次");
        assertThat(unpriced.items().get(2).quantity()).isEqualTo(BigInteger.valueOf(1000));
        // band/bandName 两列随行如实映射（#499：null＝不区分时段——通道无生效规则行/按张、按次项不受带影响）
        assertThat(unpriced.items().get(0).band()).isNull();
        assertThat(unpriced.items().get(0).bandName()).isNull();
        assertThat(unpriced.items().get(1).band()).isNull();
        assertThat(unpriced.items().get(1).bandName()).isNull();
    }

    // ========== 项目成本清单 · query→wire + 分页 1-based 透传 ==========

    @Test
    void given_costWindowAndPage_when_listProjectCosts_then_pageEchoedFromProvider() {
        Instant from = Instant.parse("2026-09-01T00:00:00Z");
        Instant to = Instant.parse("2026-09-16T00:00:00Z");
        when(aiplatformClient.listProjectCosts(any(), eq("pets"), eq(1), eq(20)))
                .thenReturn(new PageResponse<>(List.of(
                new AiplatformProjectCostWireResponse(
                        "3829492007654321", "宠物诊所系统",
                        new AiplatformTokenUsageWireResponse(3000, 1000, 300, 0, 800),
                        Map.of("CNY", new BigDecimal("12.3456")), false,
                        List.of(new AiplatformCostOverviewWireResponse.BucketCost(
                                1, "获客成本",
                                new AiplatformTokenUsageWireResponse(3000, 1000, 300, 0, 800),
                                Map.of("CNY", new BigDecimal("12.3456"))))),
                new AiplatformProjectCostWireResponse(
                        "3829492005555444", null,
                        new AiplatformTokenUsageWireResponse(1000, 200, 0, 0, 0),
                        Map.of(), true,
                        List.of(new AiplatformCostOverviewWireResponse.BucketCost(
                                1, "获客成本",
                                new AiplatformTokenUsageWireResponse(1000, 200, 0, 0, 0),
                                Map.of())))), 2, 1, 20));

        PageResponse<AiplatformProjectCostResponse> page =
                costAppService.listProjectCosts(new AiplatformCostQuery(from, to, "pets"), 1, 20);

        // 出站参数：北向 query → wire 时间窗＋keyword 映射；page 1-based 直传（1→1，无 ±1）
        verify(aiplatformClient).listProjectCosts(
                eq(new AiplatformCostWindowWireRequest(from, to)), eq("pets"), eq(1), eq(20));

        // 回显取 provider 回报值；wire → response 逐字段（全未配价行 cost 空 + allUnpriced=true）
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(1);
        var costly = page.items().get(0);
        assertThat(costly.projectId()).isEqualTo("3829492007654321");
        // #755 平台最终契约：行补 projectName（项目缺档为 null 如实映射）
        assertThat(costly.projectName()).isEqualTo("宠物诊所系统");
        assertThat(costly.total().input()).isEqualTo(3000L);
        assertThat(costly.allUnpriced()).isFalse();
        // 行内 byBucket（#536）逐字段映射：未翻转项目只有获客成本桶——该桶用量/成本与行同源相等；
        // 用户费用桶缺席（不伪装 0）
        assertThat(costly.byBucket()).hasSize(1);
        var costlyBucket = costly.byBucket().get(0);
        assertThat(costlyBucket.bucket()).isEqualTo(1);
        assertThat(costlyBucket.bucketName()).isEqualTo("获客成本");
        assertThat(costlyBucket.tokens().input()).isEqualTo(3000L);
        assertThat(costlyBucket.cost()).containsEntry("CNY", new BigDecimal("12.3456"));
        var allUnpriced = page.items().get(1);
        assertThat(allUnpriced.projectName()).isNull();
        assertThat(allUnpriced.cost()).isEmpty();
        assertThat(allUnpriced.allUnpriced()).isTrue();
        // 全未配价行：获客成本桶有用量无价分量——桶 cost 空对象在场
        assertThat(allUnpriced.byBucket()).hasSize(1);
        assertThat(allUnpriced.byBucket().get(0).bucket()).isEqualTo(1);
        assertThat(allUnpriced.byBucket().get(0).tokens().output()).isEqualTo(200L);
        assertThat(allUnpriced.byBucket().get(0).cost()).isEmpty();
    }

    // ========== 单项目下钻 · 分解 + unpriced 档位（无计数）映射 ==========

    @Test
    void given_projectCostDetailWire_when_getProjectCostDetail_then_breakdownsMapped() {
        Instant from = Instant.parse("2026-09-01T00:00:00Z");
        Instant to = Instant.parse("2026-09-16T00:00:00Z");
        when(aiplatformClient.getProjectCostDetail(eq("3829492007654321"),
                eq(new AiplatformCostWindowWireRequest(from, to))))
                .thenReturn(new AiplatformProjectCostDetailWireResponse(
                        "3829492007654321", from, to,
                        new AiplatformTokenUsageWireResponse(3000, 1000, 300, 0, 800),
                        Map.of("CNY", new BigDecimal("12.3456")),
                        List.of(new AiplatformProjectCostDetailWireResponse.UnpricedTier(
                                "openai", "gpt-5.2", 1, "输入（缓存未命中）", "token",
                                null, null, BigInteger.valueOf(700))),
                        List.of(new AiplatformProjectCostDetailWireResponse.ModelUsage(
                                "anthropic", "claude-fable-5",
                                new AiplatformTokenUsageWireResponse(3000, 1000, 300, 0, 800))),
                        List.of(new AiplatformProjectCostDetailWireResponse.AgentKindUsage(
                                "executor", "执行智能体",
                                new AiplatformTokenUsageWireResponse(3000, 1000, 300, 0, 800))),
                        List.of(new AiplatformCostOverviewWireResponse.BillingItemUsage(
                                1, "输入（缓存未命中）", "token", BigInteger.valueOf(3000),
                                Map.of("CNY", new BigDecimal("12.3456"))))));

        AiplatformProjectCostDetailResponse detail =
                costAppService.getProjectCostDetail("3829492007654321", new AiplatformCostQuery(from, to, null));

        // wire → response 逐字段：subject/窗口回显 + unpriced 计费项（#710 新形八件含 quantity）+
        // 双分解 + byBillingItem
        assertThat(detail.projectId()).isEqualTo("3829492007654321");
        assertThat(detail.from()).isEqualTo(from);
        assertThat(detail.cost()).containsEntry("CNY", new BigDecimal("12.3456"));
        assertThat(detail.unpriced().get(0).billingItem()).isEqualTo(1);
        assertThat(detail.unpriced().get(0).billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(detail.unpriced().get(0).meteringUnit()).isEqualTo("token");
        assertThat(detail.unpriced().get(0).quantity()).isEqualTo(BigInteger.valueOf(700));
        // band/bandName 两列随行如实映射（#499：null＝不区分时段）
        assertThat(detail.unpriced().get(0).band()).isNull();
        assertThat(detail.unpriced().get(0).bandName()).isNull();
        assertThat(detail.byModel().get(0).provider()).isEqualTo("anthropic");
        assertThat(detail.byAgentKind().get(0).agentKind()).isEqualTo("executor");
        assertThat(detail.byAgentKind().get(0).agentKindName()).isEqualTo("执行智能体");
        assertThat(detail.byBillingItem()).hasSize(1);
        assertThat(detail.byBillingItem().get(0).billingItem()).isEqualTo(1);
        assertThat(detail.byBillingItem().get(0).meteringUnit()).isEqualTo("token");
        assertThat(detail.byBillingItem().get(0).quantity()).isEqualTo(BigInteger.valueOf(3000));
        assertThat(detail.byBillingItem().get(0).cost()).containsEntry("CNY", new BigDecimal("12.3456"));
    }

    // ========== 成本域错误 · 透传不映射 ==========

    @Test
    void given_meter011FromDownstream_when_getOverview_then_propagateWithoutMapping() {
        when(aiplatformClient.getCostOverview(any())).thenThrow(
                AiplatformUpstreamException.from(
                        new OpenApiClientException(400, "{\"code\":3011,\"message\":\"无效的成本查询参数\",\"data\":null}")));

        assertThatThrownBy(() -> costAppService.overview(
                new AiplatformCostQuery(Instant.parse("2026-09-01T00:00:00Z"),
                        Instant.parse("2026-09-16T00:00:00Z"), null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // METER_011 → HTTP 400 + 数字业务码 3011（域码 3×1000＋11）
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(3011);
                    assertThat(upstream.getMessage()).isEqualTo("无效的成本查询参数");
                });
    }

    // ========== 单价行清单 · query→wire 映射（provider/model 精确过滤）+ 分页 1-based 透传 ==========

    @Test
    void given_priceEntryQueryAndPage_when_list_then_wireRequestMappedAndPageEchoedFromProvider() {
        when(aiplatformClient.listPriceEntries(any(), eq(2), eq(50))).thenReturn(new PageResponse<>(List.of(
                new AiplatformUnitPriceEntryWireResponse(
                        "3830100002222222", "anthropic", "claude-fable-5",
                        1, "输入（缓存未命中）", "token", 1, "峰",
                        "0.000002", BigInteger.ONE, "USD",
                        Instant.parse("2026-08-01T00:00:00Z"), null, "700160", "运营·单价管理员"),
                new AiplatformUnitPriceEntryWireResponse(
                        "3830100001111111", "anthropic", "claude-fable-5",
                        1, "输入（缓存未命中）", "token", null, null,
                        "0.00000132", BigInteger.ONE, "USD",
                        Instant.parse("2026-07-01T00:00:00Z"), Instant.parse("2026-08-01T00:00:00Z"),
                        null, null),
                new AiplatformUnitPriceEntryWireResponse(
                        "3830100004444444", "imgprov", "qwen-image",
                        6, "按张", "张", null, null,
                        "0.18", BigInteger.ONE, "CNY",
                        Instant.parse("2026-01-01T00:00:00Z"), null, null, null),
                new AiplatformUnitPriceEntryWireResponse(
                        "3830100005555555", "searchprov", "web-search",
                        7, "网页搜索", "次", null, null,
                        "5", BigInteger.valueOf(1000), "CNY",
                        Instant.parse("2026-01-01T00:00:00Z"), null, null, null)), 13, 2, 50));

        PageResponse<AiplatformUnitPriceEntryResponse> page = priceEntryAppService.list(
                new AiplatformPriceEntryQuery("anthropic", "claude-fable-5"), 2, 50);

        // 出站参数：北向 query → wire 过滤记录逐字段映射；page 1-based 直传（2→2，无 ±1）
        ArgumentCaptor<AiplatformPriceEntryListWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformPriceEntryListWireRequest.class);
        verify(aiplatformClient).listPriceEntries(wireCaptor.capture(), eq(2), eq(50));
        assertThat(wireCaptor.getValue())
                .isEqualTo(new AiplatformPriceEntryListWireRequest("anthropic", "claude-fable-5"));

        // 回显取 provider 回报值；wire → response 逐字段——首行当前行（effectiveTo=null、留痕两肢），
        // 次行历史行（区间两端俱全、存量形制操作者 null），第三行按张项（billingItem=6 按张存量、
        // meteringUnit=张），第四行网页搜索按次项（billingItem=7 网页搜索、meteringUnit=次、unitSize=1000）
        assertThat(page.total()).isEqualTo(13L);
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.size()).isEqualTo(50);
        var current = page.items().get(0);
        assertThat(current.id()).isEqualTo("3830100002222222");
        assertThat(current.billingItem()).isEqualTo(1);
        assertThat(current.billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(current.meteringUnit()).isEqualTo("token");
        assertThat(current.unitSize()).isEqualTo(BigInteger.ONE);
        assertThat(current.band()).isEqualTo(1);
        assertThat(current.bandName()).isEqualTo("峰");
        assertThat(current.unitPrice()).isEqualTo("0.000002");
        assertThat(current.effectiveTo()).isNull();
        assertThat(current.operatorName()).isEqualTo("运营·单价管理员");
        var historical = page.items().get(1);
        assertThat(historical.effectiveTo()).isEqualTo(Instant.parse("2026-08-01T00:00:00Z"));
        assertThat(historical.unitSize()).isEqualTo(BigInteger.ONE);
        assertThat(historical.band()).isNull();
        assertThat(historical.bandName()).isNull();
        assertThat(historical.operatorId()).isNull();
        var perImage = page.items().get(2);
        assertThat(perImage.provider()).isEqualTo("imgprov");
        assertThat(perImage.billingItem()).isEqualTo(6);
        assertThat(perImage.billingItemName()).isEqualTo("按张");
        assertThat(perImage.meteringUnit()).isEqualTo("张");
        assertThat(perImage.band()).isNull();
        assertThat(perImage.bandName()).isNull();
        assertThat(perImage.unitPrice()).isEqualTo("0.18");
        assertThat(perImage.currency()).isEqualTo("CNY");
        var webSearch = page.items().get(3);
        assertThat(webSearch.provider()).isEqualTo("searchprov");
        assertThat(webSearch.billingItem()).isEqualTo(7);
        assertThat(webSearch.billingItemName()).isEqualTo("网页搜索");
        assertThat(webSearch.meteringUnit()).isEqualTo("次");
        assertThat(webSearch.unitPrice()).isEqualTo("5");
        assertThat(webSearch.unitSize()).isEqualTo(BigInteger.valueOf(1000));
    }

    // ========== 原子改价 · 命令映射 + closed/opened 双行回执映射 ==========

    @Test
    void given_repriceCommand_when_reprice_then_wireCommandMappedAndReceiptMapped() {
        when(aiplatformClient.repricePriceEntry(eq("3830100002222222"), any())).thenReturn(
                new AiplatformUnitPriceEntryRepriceWireResponse(
                        new AiplatformUnitPriceEntryWireResponse(
                                "3830100002222222", "anthropic", "claude-fable-5",
                                1, "输入（缓存未命中）", "token", 2, "谷",
                                "0.000002", BigInteger.ONE, "USD",
                                Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-09-20T00:00:00Z"),
                                "700160", "运营·单价管理员"),
                        new AiplatformUnitPriceEntryWireResponse(
                                "3830100003333333", "anthropic", "claude-fable-5",
                                1, "输入（缓存未命中）", "token", 2, "谷",
                                "0.0000018", BigInteger.valueOf(1000), "USD",
                                Instant.parse("2026-09-20T00:00:00Z"), null,
                                "3829492001234567", "调价运营")));

        AiplatformUnitPriceEntryRepriceResponse receipt = priceEntryAppService.reprice(
                "3830100002222222", new AiplatformPriceEntryRepriceCommand(
                        new BigDecimal("0.0000018"), BigInteger.valueOf(1000), "USD",
                        Instant.parse("2026-09-20T00:00:00Z")));

        // 出站参数：北向命令 → wire 命令体逐字段映射（unitPrice/unitSize/currency/effectiveFrom 原值）
        ArgumentCaptor<AiplatformPriceEntryRepriceWireRequest> commandCaptor =
                ArgumentCaptor.forClass(AiplatformPriceEntryRepriceWireRequest.class);
        verify(aiplatformClient).repricePriceEntry(eq("3830100002222222"), commandCaptor.capture());
        assertThat(commandCaptor.getValue()).isEqualTo(new AiplatformPriceEntryRepriceWireRequest(
                new BigDecimal("0.0000018"), BigInteger.valueOf(1000), "USD",
                Instant.parse("2026-09-20T00:00:00Z")));

        // wire → response 逐字段：closed 落 effectiveTo、保留原开行留痕；opened 新 id、敞口、带改价操作者；
        // 两行 band=2 谷如实透传（改价新行沿用被关行 band——带是匹配键成分、不在改价命令内不漂移，#498）；
        // billingItem/meteringUnit/unitSize 两行逐字段映射（closed unitSize=1、opened=1000）
        assertThat(receipt.closed().effectiveTo()).isEqualTo(Instant.parse("2026-09-20T00:00:00Z"));
        assertThat(receipt.closed().operatorId()).isEqualTo("700160");
        assertThat(receipt.closed().billingItem()).isEqualTo(1);
        assertThat(receipt.closed().meteringUnit()).isEqualTo("token");
        assertThat(receipt.closed().unitSize()).isEqualTo(BigInteger.ONE);
        assertThat(receipt.closed().band()).isEqualTo(2);
        assertThat(receipt.closed().bandName()).isEqualTo("谷");
        assertThat(receipt.opened().id()).isEqualTo("3830100003333333");
        assertThat(receipt.opened().billingItem()).isEqualTo(1);
        assertThat(receipt.opened().billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(receipt.opened().unitPrice()).isEqualTo("0.0000018");
        assertThat(receipt.opened().unitSize()).isEqualTo(BigInteger.valueOf(1000));
        assertThat(receipt.opened().effectiveTo()).isNull();
        assertThat(receipt.opened().band()).isEqualTo(2);
        assertThat(receipt.opened().bandName()).isEqualTo("谷");
        assertThat(receipt.opened().operatorName()).isEqualTo("调价运营");
    }

    // ========== 停用 · 单行回执映射 ==========

    @Test
    void given_deactivateReceipt_when_deactivate_then_singleRowMapped() {
        when(aiplatformClient.deactivatePriceEntry("3830100002222222")).thenReturn(
                new AiplatformUnitPriceEntryWireResponse(
                        "3830100002222222", "anthropic", "claude-fable-5",
                        1, "输入（缓存未命中）", "token", null, null,
                        "0.000002", BigInteger.ONE, "USD",
                        Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-09-16T10:30:00Z"),
                        "3829492001234567", "调价运营"));

        AiplatformUnitPriceEntryResponse closed = priceEntryAppService.deactivate("3830100002222222");

        // 被关行单行回执：effectiveTo 已落、停用操作者落被关行（唯一落点）；band null＝不区分时段如实透传；
        // billingItem/meteringUnit/unitSize 照实回显
        assertThat(closed.effectiveTo()).isEqualTo(Instant.parse("2026-09-16T10:30:00Z"));
        assertThat(closed.billingItem()).isEqualTo(1);
        assertThat(closed.billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(closed.meteringUnit()).isEqualTo("token");
        assertThat(closed.unitSize()).isEqualTo(BigInteger.ONE);
        assertThat(closed.band()).isNull();
        assertThat(closed.bandName()).isNull();
        assertThat(closed.operatorId()).isEqualTo("3829492001234567");
        assertThat(closed.operatorName()).isEqualTo("调价运营");
    }

    // ========== 单价表域错误 · 透传不映射 ==========

    @Test
    void given_meter008FromDownstream_when_reprice_then_propagateWithoutMapping() {
        when(aiplatformClient.repricePriceEntry(eq("3830100002222222"), any())).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":3008,\"message\":\"同匹配键生效区间重叠（跨区间或同起点）\",\"data\":null}")));

        assertThatThrownBy(() -> priceEntryAppService.reprice("3830100002222222",
                new AiplatformPriceEntryRepriceCommand(
                        new BigDecimal("0.0000018"), BigInteger.valueOf(1000), "USD",
                        Instant.parse("2026-09-20T00:00:00Z"))))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // METER_008 → HTTP 409 + 数字业务码 3008（域码 3×1000＋8）
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(3008);
                    assertThat(upstream.getMessage()).isEqualTo("同匹配键生效区间重叠（跨区间或同起点）");
                });
    }

    // ========== 知识素材清单 · query→wire 映射（三维过滤）+ 分页 1-based 透传 ==========

    @Test
    void given_materialQueryAndPage_when_list_then_wireRequestMappedAndPageEchoedFromProvider() {
        Instant sunkFrom = Instant.parse("2026-09-01T00:00:00Z");
        Instant sunkTo = Instant.parse("2026-09-15T23:59:59Z");
        when(aiplatformClient.listMaterials(any(), eq(2), eq(20))).thenReturn(new PageResponse<>(List.of(
                new AiplatformMaterialSummaryWireResponse(
                        "3840600001111111", "PRD", "3829492007654321", "英语学习助手",
                        "英语学习助手 · PRD", 2, "停用",
                        Instant.parse("2026-09-01T08:30:00Z"),
                        "3829492001234567", "内容治理运营"),
                new AiplatformMaterialSummaryWireResponse(
                        "3840600002222222", "PRD", "3829492005555444", "待办清单应用",
                        "待办清单应用 · PRD", 1, "启用",
                        Instant.parse("2026-08-20T12:00:00Z"),
                        null, null)), 9, 2, 20));

        PageResponse<AiplatformMaterialSummaryResponse> page = materialAppService.list(
                new AiplatformMaterialQuery(2, sunkFrom, sunkTo, "3829492007654321", "prd"), 2, 20);

        // 出站参数：北向 query → wire 过滤记录逐字段映射（status 单选 + 沉淀时间闭区间 + projectId 精确）；
        // page 1-based 直传（2→2，无 ±1）
        ArgumentCaptor<AiplatformMaterialListWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformMaterialListWireRequest.class);
        verify(aiplatformClient).listMaterials(wireCaptor.capture(), eq(2), eq(20));
        assertThat(wireCaptor.getValue()).isEqualTo(new AiplatformMaterialListWireRequest(
                2, sunkFrom, sunkTo, "3829492007654321", "prd"));

        // 回显取 provider 回报值；wire → response 逐字段——首行已治理（status Integer + *Name、
        // 操作者留痕两肢），次行未治理（操作者两列 null 如实映射）
        assertThat(page.total()).isEqualTo(9L);
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.size()).isEqualTo(20);
        var governed = page.items().get(0);
        assertThat(governed.id()).isEqualTo("3840600001111111");
        assertThat(governed.kind()).isEqualTo("PRD");
        assertThat(governed.projectId()).isEqualTo("3829492007654321");
        assertThat(governed.projectName()).isEqualTo("英语学习助手");
        assertThat(governed.status()).isEqualTo(2);
        assertThat(governed.statusName()).isEqualTo("停用");
        assertThat(governed.sunkAt()).isEqualTo(Instant.parse("2026-09-01T08:30:00Z"));
        assertThat(governed.operatorId()).isEqualTo("3829492001234567");
        var untreated = page.items().get(1);
        assertThat(untreated.status()).isEqualTo(1);
        assertThat(untreated.statusName()).isEqualTo("启用");
        assertThat(untreated.operatorId()).isNull();
        assertThat(untreated.operatorName()).isNull();
    }

    // ========== 素材详情 · 元数据 + PRD 全文映射 ==========

    @Test
    void given_materialDetailWire_when_getDetail_then_metadataAndContentMapped() {
        when(aiplatformClient.getMaterial("3840600001111111")).thenReturn(
                new AiplatformMaterialDetailWireResponse(
                        "3840600001111111", "PRD", "3829492007654321", "英语学习助手",
                        "英语学习助手 · PRD", 1, "启用",
                        Instant.parse("2026-09-01T08:30:00Z"),
                        null, null,
                        "# PRD\n\n做一个英语学习助手……\n\n## 功能范围\n\n1. 单词卡片\n2. 复习计划"));

        AiplatformMaterialDetailResponse detail = materialAppService.getDetail("3840600001111111");

        // wire → response 逐字段：元数据（与清单行同形）＋全文 content 原样到达（块拼接形态不改写）
        assertThat(detail.id()).isEqualTo("3840600001111111");
        assertThat(detail.kind()).isEqualTo("PRD");
        assertThat(detail.status()).isEqualTo(1);
        assertThat(detail.statusName()).isEqualTo("启用");
        assertThat(detail.sunkAt()).isEqualTo(Instant.parse("2026-09-01T08:30:00Z"));
        assertThat(detail.operatorId()).isNull();
        assertThat(detail.content()).startsWith("# PRD");
        assertThat(detail.content()).contains("\n\n## 功能范围\n\n1. 单词卡片\n2. 复习计划");
    }

    // ========== 三治理动作 · 委托 + 回执映射（删除＝删除前终态） ==========

    @Test
    void given_governanceReceipts_when_disableEnableDelete_then_summaryReceiptsMapped() {
        when(aiplatformClient.disableMaterial("3840600001111111")).thenReturn(
                new AiplatformMaterialSummaryWireResponse(
                        "3840600001111111", "PRD", "3829492007654321", "英语学习助手",
                        "英语学习助手 · PRD", 2, "停用",
                        Instant.parse("2026-09-01T08:30:00Z"),
                        "3829492001234567", "内容治理运营"));
        when(aiplatformClient.enableMaterial("3840600001111111")).thenReturn(
                new AiplatformMaterialSummaryWireResponse(
                        "3840600001111111", "PRD", "3829492007654321", "英语学习助手",
                        "英语学习助手 · PRD", 1, "启用",
                        Instant.parse("2026-09-01T08:30:00Z"),
                        "3829492001234567", "内容治理运营"));
        when(aiplatformClient.deleteMaterial("3840600001111111")).thenReturn(
                new AiplatformMaterialSummaryWireResponse(
                        "3840600001111111", "PRD", "3829492007654321", "英语学习助手",
                        "英语学习助手 · PRD", 2, "停用",
                        Instant.parse("2026-09-01T08:30:00Z"),
                        "3829492001234567", "内容治理运营"));

        // 停用回执：provider 重读登记行——已停用 + 操作者落素材级
        AiplatformMaterialSummaryResponse disabled = materialAppService.disable("3840600001111111");
        assertThat(disabled.status()).isEqualTo(2);
        assertThat(disabled.statusName()).isEqualTo("停用");
        assertThat(disabled.operatorId()).isEqualTo("3829492001234567");
        assertThat(disabled.operatorName()).isEqualTo("内容治理运营");

        // 启用回执：恢复启用（可逆开关的另一侧）
        AiplatformMaterialSummaryResponse enabled = materialAppService.enable("3840600001111111");
        assertThat(enabled.status()).isEqualTo(1);
        assertThat(enabled.statusName()).isEqualTo("启用");

        // 删除回执：删除前终态（本例是一行已停用素材——留痕原样在场，确认移除了什么）
        AiplatformMaterialSummaryResponse deleted = materialAppService.delete("3840600001111111");
        assertThat(deleted.id()).isEqualTo("3840600001111111");
        assertThat(deleted.status()).isEqualTo(2);
        assertThat(deleted.operatorName()).isEqualTo("内容治理运营");
    }

    // ========== 知识素材域错误 · 透传不映射 ==========

    @Test
    void given_knw006FromDownstream_when_disable_then_propagateWithoutMapping() {
        when(aiplatformClient.disableMaterial("3840600001111111")).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":2006,\"message\":\"操作者不能为空\",\"data\":null}")));

        assertThatThrownBy(() -> materialAppService.disable("3840600001111111"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    // KNW_006 → HTTP 400 + 数字业务码 2006（域码 2×1000＋6，操作者必留痕守卫）
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(2006);
                    assertThat(upstream.getMessage()).isEqualTo("操作者不能为空");
                });
    }

    // ========== 数据标注 · query→wire＋projectName 映射（#165）==========

    @Test
    void given_sedimentQueryAndPage_when_list_then_wireRequestMappedAndProjectNameMapped() {
        when(aiplatformClient.listSedimentDrafts(any(), eq(2), eq(20))).thenReturn(new PageResponse<>(List.of(
                new AiplatformSedimentDraftSummaryWireResponse(
                        "3853000001111111", "CASE", "排课冲突处理案例",
                        "两名教师同时段占用同一教室的冲突调解流程",
                        "refinement", "3829492007654321", "校园排课系统", "run-7c31ab",
                        "校园排课系统", 3, "a3f9c1d7e5b2",
                        "两位老师同时段排课时要能提示冲突并给出调课建议",
                        "SAFE", 1, "在途", LocalDateTime.of(2026, 11, 10, 9, 15, 30)),
                new AiplatformSedimentDraftSummaryWireResponse(
                        "3853000002222222", "RULE", "退款审批业务规则",
                        "超过 7 天的退款须二级审批",
                        "main", "3829492005555444", null, "run-9f22e1",
                        null, null, null, null,
                        "SAFE", 2, "已激活", LocalDateTime.of(2026, 11, 8, 14, 0, 0))),
                2L, 2, 20));

        PageResponse<AiplatformSedimentDraftSummaryResponse> page = sedimentDraftAppService.list(
                new AiplatformSedimentDraftQuery("3829492007654321", "CASE", 1, "conflict"), 2, 20);

        // 出站：四过滤维度（含 #755 keyword——标题包含匹配）逐字段映射 + 分页 1-based 直传
        ArgumentCaptor<AiplatformSedimentDraftListWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformSedimentDraftListWireRequest.class);
        verify(aiplatformClient).listSedimentDrafts(wireCaptor.capture(), eq(2), eq(20));
        assertThat(wireCaptor.getValue()).isEqualTo(new AiplatformSedimentDraftListWireRequest(
                "3829492007654321", "CASE", 1, "conflict"));

        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(2);
        // wire → response 逐字段：#755 平台最终契约补 projectName（与来源快照 sourceProjectName 并存）
        var pending = page.items().get(0);
        assertThat(pending.projectName()).isEqualTo("校园排课系统");
        assertThat(pending.sourceProjectName()).isEqualTo("校园排课系统");
        var activated = page.items().get(1);
        assertThat(activated.projectName()).isNull();
        assertThat(activated.status()).isEqualTo(2);
    }

    @Test
    void given_sedimentDetailWire_when_getDetail_then_projectNameAndContentMapped() {
        when(aiplatformClient.getSedimentDraft("3853000001111111")).thenReturn(
                new AiplatformSedimentDraftDetailWireResponse(
                        "3853000001111111", "CASE", "排课冲突处理案例",
                        "两名教师同时段占用同一教室的冲突调解流程",
                        "refinement", "3829492007654321", "校园排课系统", "run-7c31ab",
                        "校园排课系统快照", 3, "a3f9c1d7e5b2",
                        "两位老师同时段排课时要能提示冲突并给出调课建议",
                        "SAFE", 1, "在途", LocalDateTime.of(2026, 11, 10, 9, 15, 30),
                        "# 排课冲突处理\n\n……",
                        Map.of(), List.of(),
                        null, null, null, null));

        AiplatformSedimentDraftDetailResponse detail =
                sedimentDraftAppService.getDetail("3853000001111111");

        // #755 平台最终契约：详情补 projectName（现名回查与来源快照并读）
        assertThat(detail.projectName()).isEqualTo("校园排课系统");
        assertThat(detail.sourceProjectName()).isEqualTo("校园排课系统快照");
        assertThat(detail.content()).startsWith("# 排课冲突处理");
    }

    // ========== 飞轮三个数 · 分页透传 + 行/汇总映射（#145）==========

    @Test
    void given_pageAndSize_when_getStats_then_rowsAndSummaryMapped() {
        when(aiplatformClient.getFlywheelStats("park", 1, 20)).thenReturn(
                new AiplatformFlywheelStatsWireResponse(
                        List.of(
                                new AiplatformFlywheelStatsWireResponse.ProjectRow(
                                        "3829492007654321", "智慧园区一期", 3, 1, 2,
                                        Instant.parse("2026-11-20T08:30:00Z"), true),
                                new AiplatformFlywheelStatsWireResponse.ProjectRow(
                                        "3829492005555444", "旧商城重构", 0, 0, 0, null, false)),
                        2L, 1, 20,
                        new AiplatformFlywheelStatsWireResponse.Summary(1, 1, 3.0, 1.0, 0.0, 0.0)));

        AiplatformFlywheelStatsResponse stats = flywheelAppService.getStats("park", 1, 20);

        // 出站：keyword（项目名包含匹配）＋page/size 直传零换算（1-based）；回显 provider 回报值（非北向入参回声）
        verify(aiplatformClient).getFlywheelStats("park", 1, 20);
        assertThat(stats.total()).isEqualTo(2L);
        assertThat(stats.page()).isEqualTo(1);
        assertThat(stats.size()).isEqualTo(20);

        // 首行七件逐字段（有命中：latestHitAt 原值、hasHit=true）
        var hitRow = stats.items().get(0);
        assertThat(hitRow.projectId()).isEqualTo("3829492007654321");
        assertThat(hitRow.projectName()).isEqualTo("智慧园区一期");
        assertThat(hitRow.modificationRounds()).isEqualTo(3);
        assertThat(hitRow.missedRounds()).isEqualTo(1);
        assertThat(hitRow.hitCount()).isEqualTo(2);
        assertThat(hitRow.latestHitAt()).isEqualTo(Instant.parse("2026-11-20T08:30:00Z"));
        assertThat(hitRow.hasHit()).isTrue();

        // 次行：从未命中 latestHitAt 如实 null（不臆造）、三个数 0
        var noHitRow = stats.items().get(1);
        assertThat(noHitRow.latestHitAt()).isNull();
        assertThat(noHitRow.hasHit()).isFalse();
        assertThat(noHitRow.modificationRounds()).isZero();

        // summary 六件逐字段（全量项目口径——BFF 不随分页重算）
        var summary = stats.summary();
        assertThat(summary.withHitProjectCount()).isEqualTo(1);
        assertThat(summary.withoutHitProjectCount()).isEqualTo(1);
        assertThat(summary.withHitAverageModificationRounds()).isEqualTo(3.0);
        assertThat(summary.withHitAverageMissedRounds()).isEqualTo(1.0);
        assertThat(summary.withoutHitAverageModificationRounds()).isEqualTo(0.0);
        assertThat(summary.withoutHitAverageMissedRounds()).isEqualTo(0.0);
    }

    // ========== 飞轮域错误 · 透传不映射 ==========

    @Test
    void given_badRequestFromDownstream_when_getStats_then_propagateWithoutMapping() {
        when(aiplatformClient.getFlywheelStats(null, 1, 20)).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":400,\"message\":\"Parameter validation failed\",\"data\":null}")));

        assertThatThrownBy(() -> flywheelAppService.getStats(null, 1, 20))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(400);
                    assertThat(upstream.getMessage()).isEqualTo("Parameter validation failed");
                });
    }

    // ========== 命中留痕清单 · query→wire 映射 + 分页 1-based 透传（#145）==========

    @Test
    void given_filterAndPage_when_listRetrievals_then_wireFilterMappedAndPageEchoedFromProvider() {
        Instant from = Instant.parse("2026-11-01T00:00:00Z");
        Instant to = Instant.parse("2026-11-30T23:59:59Z");
        when(aiplatformClient.listKnowledgeRetrievals(any(), eq(2), eq(20))).thenReturn(
                new PageResponse<>(List.of(
                        new AiplatformKnowledgeRetrievalWireResponse(
                                "3830001111222233", "3829492007654321", "英语学习助手",
                                Instant.parse("2026-11-20T08:30:00Z"), false,
                                List.of(new AiplatformKnowledgeRetrievalWireResponse.HitItem(
                                        "PRD", "英语学习助手", "英语学习助手 · PRD", "……单元音发音规则……"))),
                        // 降级行：degraded=true、hits 空——与「检索成功但 0 条」（false＋空）可区分
                        new AiplatformKnowledgeRetrievalWireResponse(
                                "3830001111444555", "3829492007654321", null,
                                Instant.parse("2026-11-19T10:00:00Z"), true, List.of())),
                        21L, 2, 20));

        PageResponse<AiplatformKnowledgeRetrievalResponse> page = knowledgeAppService.listRetrievals(
                new AiplatformKnowledgeRetrievalQuery("3829492007654321", from, to), 2, 20);

        // 出站：北向 query → wire 过滤逐字段（projectId 精确＋from/to 检索时间闭区间 Instant 原值）
        verify(aiplatformClient).listKnowledgeRetrievals(
                new AiplatformKnowledgeRetrievalListWireRequest("3829492007654321", from, to), 2, 20);

        // 分页回显 provider 回报值
        assertThat(page.total()).isEqualTo(21L);
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.size()).isEqualTo(20);

        // 首行：命中行——行五件＋HitItem 四件逐字段（kind 素材类别原值直通）
        var hit = page.items().get(0);
        assertThat(hit.id()).isEqualTo("3830001111222233");
        assertThat(hit.projectId()).isEqualTo("3829492007654321");
        // #755 平台最终契约：行补 projectName（缺档为 null 如实映射）
        assertThat(hit.projectName()).isEqualTo("英语学习助手");
        assertThat(hit.recordedAt()).isEqualTo(Instant.parse("2026-11-20T08:30:00Z"));
        assertThat(hit.degraded()).isFalse();
        assertThat(hit.hits()).hasSize(1);
        assertThat(hit.hits().get(0).kind()).isEqualTo("PRD");
        assertThat(hit.hits().get(0).sourceProjectName()).isEqualTo("英语学习助手");
        assertThat(hit.hits().get(0).title()).isEqualTo("英语学习助手 · PRD");
        assertThat(hit.hits().get(0).chunk()).isEqualTo("……单元音发音规则……");

        // 次行：降级行 degraded=true、hits 空清单照传
        var degraded = page.items().get(1);
        assertThat(degraded.degraded()).isTrue();
        assertThat(degraded.hits()).isEmpty();
    }

    // ========== 向量服务健康 · 映射（#145）==========

    @Test
    void given_healthWire_when_getVectorHealth_then_mapped() {
        when(aiplatformClient.getVectorHealth()).thenReturn(
                new AiplatformVectorHealthWireResponse(
                        true, Instant.parse("2026-12-01T03:20:10Z"), 17L));

        AiplatformVectorHealthResponse health = knowledgeAppService.getVectorHealth();

        // 当次探活三件逐字段（available 布尔直通、checkedAt Instant 原值、elapsedMs 毫秒）
        assertThat(health.available()).isTrue();
        assertThat(health.checkedAt()).isEqualTo(Instant.parse("2026-12-01T03:20:10Z"));
        assertThat(health.elapsedMs()).isEqualTo(17L);
    }

    // ========== 知识观测域错误 · 透传不映射 ==========

    @Test
    void given_badRequestFromDownstream_when_listRetrievals_then_propagateWithoutMapping() {
        when(aiplatformClient.listKnowledgeRetrievals(any(), eq(1), eq(20))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":400,\"message\":\"Parameter validation failed\",\"data\":null}")));

        assertThatThrownBy(() -> knowledgeAppService.listRetrievals(
                new AiplatformKnowledgeRetrievalQuery(null, null, null), 1, 20))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(400);
                    assertThat(upstream.getMessage()).isEqualTo("Parameter validation failed");
                });
    }

    // ========== 生成过程统计 · 逐场列表分页透传 + 行映射（#147）==========

    @Test
    void given_pageAndSize_when_projectRuns_then_rowsMappedAndPageEchoed() {
        when(aiplatformClient.listRunRecords(3829492007654321L, 1, 20)).thenReturn(
                new PageResponse<>(List.of(
                        new AiplatformRunRecordWireResponse(
                                "6750001", 5, "工作总结",
                                LocalDateTime.of(2026, 12, 8, 16, 40, 12),
                                "natural", true,
                                Map.of("runType", "generate", "platformVersion", "e14b9c02")),
                        // #677 之前的老档：stats/ending/continued null 如实照传（不伪装）
                        new AiplatformRunRecordWireResponse(
                                "6740120", 5, "工作总结",
                                LocalDateTime.of(2026, 11, 2, 9, 10, 0),
                                null, null, null)),
                        2L, 1, 20));

        PageResponse<AiplatformRunRecordResponse> page =
                runRecordAppService.projectRuns(3829492007654321L, 1, 20);

        // 出站：projectId/page/size 直传零换算（1-based）；回显 provider 回报值
        verify(aiplatformClient).listRunRecords(3829492007654321L, 1, 20);
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(20);

        // 首行七件逐字段——stats Map 原样透出（含 #683 runType/platformVersion 新键）
        var closingRow = page.items().get(0);
        assertThat(closingRow.runId()).isEqualTo("6750001");
        assertThat(closingRow.kind()).isEqualTo(5);
        assertThat(closingRow.kindName()).isEqualTo("工作总结");
        assertThat(closingRow.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 8, 16, 40, 12));
        assertThat(closingRow.ending()).isEqualTo("natural");
        assertThat(closingRow.continued()).isTrue();
        assertThat(closingRow.stats())
                .containsEntry("runType", "generate")
                .containsEntry("platformVersion", "e14b9c02");

        // 次行老档：null 三肢如实照传
        var legacyRow = page.items().get(1);
        assertThat(legacyRow.stats()).isNull();
        assertThat(legacyRow.ending()).isNull();
        assertThat(legacyRow.continued()).isNull();
    }

    // ========== 生成过程统计 · daily/errors 过滤映射 + 行映射（#147）==========

    @Test
    void given_filters_when_dailyAndErrors_then_wireFiltersMappedAndRowsMapped() {
        LocalDate from = LocalDate.of(2026, 12, 3);
        LocalDate to = LocalDate.of(2026, 12, 9);
        when(aiplatformClient.getRunDailySummary(from, to, "fix", null)).thenReturn(
                new AiplatformRunDailySummaryWireResponse(
                        from, to,
                        List.of(new AiplatformRunDailySummaryWireResponse.DaySummary(
                                LocalDate.of(2026, 12, 8), 3L,
                                Map.of("natural", 2L, "platform_interrupted", 1L),
                                3600000L, Map.of("USD", new BigDecimal("0.012"))))));
        when(aiplatformClient.getRunErrorSummary(from, to, 3829492007654321L, 8, "generate", null))
                .thenReturn(new AiplatformErrorSummaryWireResponse(
                        from, to,
                        List.of(new AiplatformErrorSummaryWireResponse.CategoryRow(
                                "timeout", 40L, 2, 29L, 4600000L,
                                List.of(new AiplatformErrorSummaryWireResponse.ProjectCount(
                                        3829492007654321L, "智慧园区一期", 30L)))),
                        List.of(new AiplatformErrorSummaryWireResponse.TopReason(
                                "bash", "command not found", 3L))));

        AiplatformRunDailySummaryResponse daily =
                runRecordAppService.dailySummary(from, to, "fix", null);
        AiplatformErrorSummaryResponse errors = runRecordAppService.errorSummary(
                from, to, 3829492007654321L, 8, "generate", null);

        // 出站：过滤肢逐字段（LocalDate 原值＋runType/version/projectId/runKind）；回执窗口回显
        verify(aiplatformClient).getRunDailySummary(from, to, "fix", null);
        verify(aiplatformClient).getRunErrorSummary(from, to, 3829492007654321L, 8, "generate", null);
        assertThat(daily.from()).isEqualTo(from);
        assertThat(daily.to()).isEqualTo(to);

        // 日汇总行五件：runs/byEnding/durationMs/cost（BigDecimal 原值）
        var day = daily.days().get(0);
        assertThat(day.runs()).isEqualTo(3L);
        assertThat(day.byEnding()).containsEntry("natural", 2L);
        assertThat(day.durationMs()).isEqualTo(3600000L);
        assertThat(day.cost().get("USD")).isEqualByComparingTo("0.012");

        // 类别行五项＋byProject＋未归类排前
        var row = errors.rows().get(0);
        assertThat(row.category()).isEqualTo("timeout");
        assertThat(row.count()).isEqualTo(40L);
        assertThat(row.projects()).isEqualTo(2);
        assertThat(row.recovered()).isEqualTo(29L);
        assertThat(row.wastedMsApprox()).isEqualTo(4600000L);
        assertThat(row.byProject().get(0).projectName()).isEqualTo("智慧园区一期");
        assertThat(row.byProject().get(0).count()).isEqualTo(30L);
        assertThat(errors.unclassifiedTopReasons().get(0).reason()).isEqualTo("command not found");
    }

    // ========== 生成过程统计 · time-breakdown/distributions/signals 映射（#147）==========

    @Test
    void given_aggregateWire_when_breakdownDistSignals_then_mappedIncludingNullFaces() {
        when(aiplatformClient.getRunTimeBreakdown(any(), any(), any(), any())).thenReturn(
                new AiplatformTimeBreakdownWireResponse(
                        LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 9),
                        42L, 1500000L, 800000L, 50000L, 15000L, 2365000L,
                        Map.of("modelMs", 0.634), Map.of("install", 500000L), 17L));
        when(aiplatformClient.getRunDistributions(any(), any(), any(), any())).thenReturn(
                new AiplatformDistributionWireResponse(
                        LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 9), 0L,
                        null, Map.of()));
        when(aiplatformClient.getRunSignals(any(), any(), any(), any())).thenReturn(
                new AiplatformSignalsWireResponse(
                        LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 9),
                        new AiplatformSignalsWireResponse.SignalRate(7L, 42L, 0.17),
                        null,
                        new AiplatformSignalsWireResponse.SignalRate(0L, 0L, null)));

        AiplatformTimeBreakdownResponse breakdown =
                runRecordAppService.timeBreakdown(null, null, null, null);
        AiplatformDistributionResponse distribution =
                runRecordAppService.distributions(null, null, null, null);
        AiplatformSignalsResponse signals = runRecordAppService.signals(null, null, null, null);

        // 耗时结构：四桶＋合计＋占比＋命令分布＋交回
        assertThat(breakdown.modelMs()).isEqualTo(1500000L);
        assertThat(breakdown.totalMs()).isEqualTo(2365000L);
        assertThat(breakdown.proportions()).containsEntry("modelMs", 0.634);
        assertThat(breakdown.commandByAction()).containsEntry("install", 500000L);
        assertThat(breakdown.handbacks()).isEqualTo(17L);

        // 分位空窗：runs 0＋时长分位 null＋费用空对象——null 面如实透传（不伪装）
        assertThat(distribution.runs()).isZero();
        assertThat(distribution.durationMs()).isNull();
        assertThat(distribution.cost()).isEmpty();

        // 苗头：errorStreak 信号整肢 null 照传；todoStuck 分母 0＝rate null
        assertThat(signals.repeatReminders().rate()).isEqualTo(0.17);
        assertThat(signals.errorStreak()).isNull();
        assertThat(signals.todoStuck().rate()).isNull();
    }

    // ========== 生成过程统计域错误 · 透传不映射 ==========

    @Test
    void given_badRequestFromDownstream_when_dailySummary_then_propagateWithoutMapping() {
        when(aiplatformClient.getRunDailySummary(any(), any(), any(), any())).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":400,\"message\":\"Parameter validation failed\",\"data\":null}")));

        assertThatThrownBy(() -> runRecordAppService.dailySummary(null, null, null, null))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(400);
                    assertThat(upstream.getMessage()).isEqualTo("Parameter validation failed");
                });
    }

    // ========== 工具面（#85；#721 生成内核行＋槽位写口，#156）· 两槽映射 + 旧/新写口映射 + 错误透传 ==========

    @Test
    void given_twoSlotWires_when_listToolSlots_then_mainAndExecutorRowsMirrored() {
        when(aiplatformClient.listAgentTools()).thenReturn(List.of(
                new AiplatformAgentToolSlotWireResponse("main", "主智能体", List.of(
                        new AiplatformAgentToolWireResponse("ask_user", "SKELETON", true,
                                "每轮一问的澄清工具（问答挂起的唯一起源——编排链路）"),
                        new AiplatformAgentToolWireResponse("fetch_url", "ENHANCEMENT", false,
                                "读用户贴的 http/https 地址内容（外部资料，取数口安全底线兜底——增强可关）"),
                        new AiplatformAgentToolWireResponse("web_search", "ENHANCEMENT", true,
                                "自主搜索调研补缺口（增强可关——成本与滥用可控）"))),
                new AiplatformAgentToolSlotWireResponse("executor", "run 执行体", List.of(
                        new AiplatformAgentToolWireResponse("fetch_url", "ENHANCEMENT", true,
                                "生成内核读网页（与主智能体同一工具；后台内核行单独开关，缺省开）"),
                        new AiplatformAgentToolWireResponse("web_search", "ENHANCEMENT", false,
                                "生成内核联网搜索（与主智能体同一工具；后台内核行单独开关，缺省开——用量归这一场生成）")))));

        var slots = agentToolAppService.listToolSlots();

        // 两槽保序透传：main 行与 executor 行同名增强各自独立开关状态
        assertThat(slots).hasSize(2);
        var main = slots.get(0);
        assertThat(main.slot()).isEqualTo("main");
        assertThat(main.slotName()).isEqualTo("主智能体");
        assertThat(main.tools()).hasSize(3);
        var mainTool = main.tools().get(1);
        assertThat(mainTool.name()).isEqualTo("fetch_url");
        assertThat(mainTool.kind()).isEqualTo("ENHANCEMENT");
        assertThat(mainTool.enabled()).isFalse();
        assertThat(mainTool.description()).contains("增强可关");

        var executor = slots.get(1);
        assertThat(executor.slot()).isEqualTo("executor");
        assertThat(executor.slotName()).isEqualTo("run 执行体");
        assertThat(executor.tools()).hasSize(2);
        assertThat(executor.tools().get(0).name()).isEqualTo("fetch_url");
        assertThat(executor.tools().get(0).enabled()).isTrue();
        var kernelSearch = executor.tools().get(1);
        assertThat(kernelSearch.name()).isEqualTo("web_search");
        assertThat(kernelSearch.kind()).isEqualTo("ENHANCEMENT");
        assertThat(kernelSearch.enabled()).isFalse();
        assertThat(kernelSearch.description()).contains("生成内核联网搜索");
    }

    @Test
    void given_slotToggleCommand_when_toggleToolInSlot_then_slotAndCommandMappedAndReceiptMirrored() {
        when(aiplatformClient.toggleAgentToolInSlot(eq("executor"), eq("web_search"),
                any(AiplatformAgentToolToggleWireRequest.class)))
                .thenReturn(new AiplatformAgentToolWireResponse("web_search", "ENHANCEMENT", false,
                        "生成内核联网搜索（与主智能体同一工具；后台内核行单独开关，缺省开——用量归这一场生成）"));

        var receipt = agentToolAppService.toggleToolInSlot("executor", "web_search",
                new AiplatformAgentToolToggleCommand(false));

        // 槽位写口映射到 toggleAgentToolInSlot(slot, toolName, wire)：slot/toolName 原样透传
        ArgumentCaptor<AiplatformAgentToolToggleWireRequest> captor =
                ArgumentCaptor.forClass(AiplatformAgentToolToggleWireRequest.class);
        verify(aiplatformClient).toggleAgentToolInSlot(eq("executor"), eq("web_search"), captor.capture());
        assertThat(captor.getValue()).isEqualTo(new AiplatformAgentToolToggleWireRequest(false));
        assertThat(receipt.name()).isEqualTo("web_search");
        assertThat(receipt.kind()).isEqualTo("ENHANCEMENT");
        assertThat(receipt.enabled()).isFalse();
        assertThat(receipt.description()).contains("生成内核联网搜索");
    }

    @Test
    void given_missingEnabled_when_toggleToolInSlot_then_nullEnabledCarriedToWire() {
        when(aiplatformClient.toggleAgentToolInSlot(eq("executor"), eq("fetch_url"),
                any(AiplatformAgentToolToggleWireRequest.class)))
                .thenReturn(new AiplatformAgentToolWireResponse("fetch_url", "ENHANCEMENT", false,
                        "生成内核读网页（与主智能体同一工具；后台内核行单独开关，缺省开）"));

        // 缺 body 与显式 null 两形均以 enabled=null 出站（不代填 false），provider 判 PRJ_037
        agentToolAppService.toggleToolInSlot("executor", "fetch_url", null);

        ArgumentCaptor<AiplatformAgentToolToggleWireRequest> captor =
                ArgumentCaptor.forClass(AiplatformAgentToolToggleWireRequest.class);
        verify(aiplatformClient).toggleAgentToolInSlot(eq("executor"), eq("fetch_url"), captor.capture());
        assertThat(captor.getValue().enabled()).isNull();
    }

    @Test
    void given_prj035FromDownstream_when_toggleToolInSlot_then_propagateWithoutMapping() {
        when(aiplatformClient.toggleAgentToolInSlot(eq("executor"), eq("no_such_tool"),
                any(AiplatformAgentToolToggleWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":4035,\"message\":\"工具不存在（工具面按注册名寻址，清单读面即全集）\","
                                + "\"data\":null}")));

        assertThatThrownBy(() -> agentToolAppService.toggleToolInSlot("executor", "no_such_tool",
                new AiplatformAgentToolToggleCommand(true)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4035);
                    assertThat(upstream.getMessage())
                            .isEqualTo("工具不存在（工具面按注册名寻址，清单读面即全集）");
                });
    }

    // ========== 审核记录计数（#157，父 spec #149 阶段 8——镜像 aiplatform #715）· 映射 + 查询参数透传 + 空数组 + 错误透传 ==========

    private static AiplatformSafetyRecordWeeklyCountWireResponse safetyWeeklyCountWire(
            int type, String weekStart, long count) {
        return new AiplatformSafetyRecordWeeklyCountWireResponse(
                type, LocalDate.parse(weekStart), BigInteger.valueOf(count));
    }

    @Test
    void given_safetyWeeklyCountWires_when_weeklyCounts_then_rowsMappedInProviderOrder() {
        when(aiplatformClient.getSafetyRecordWeeklyCounts(null, null, null)).thenReturn(List.of(
                safetyWeeklyCountWire(1, "2026-12-07", 42L),
                safetyWeeklyCountWire(3, "2026-12-07", 7L),
                safetyWeeklyCountWire(2, "2026-11-30", 5000000000L)));

        List<AiplatformSafetyRecordWeeklyCountResponse> rows = safetyRecordAppService.weeklyCounts(null, null, null);

        // wire → 北向逐字段：type/weekStart/count 三件直通，行序保持 provider 序（周倒序、同周类型升序），BFF 零重排
        assertThat(rows).hasSize(3);
        assertThat(rows.get(0).type()).isEqualTo(1);
        assertThat(rows.get(0).weekStart()).isEqualTo(LocalDate.parse("2026-12-07"));
        assertThat(rows.get(0).count()).isEqualTo(BigInteger.valueOf(42));
        assertThat(rows.get(1).type()).isEqualTo(3);
        assertThat(rows.get(1).weekStart()).isEqualTo(LocalDate.parse("2026-12-07"));
        assertThat(rows.get(1).count()).isEqualTo(BigInteger.valueOf(7));
        assertThat(rows.get(2).type()).isEqualTo(2);
        assertThat(rows.get(2).weekStart()).isEqualTo(LocalDate.parse("2026-11-30"));
        assertThat(rows.get(2).count()).isEqualTo(BigInteger.valueOf(5000000000L));
    }

    @Test
    void given_emptySafetyWeeklyCountWires_when_weeklyCounts_then_emptyListBound() {
        when(aiplatformClient.getSafetyRecordWeeklyCounts(1, null, null)).thenReturn(List.of());

        var rows = safetyRecordAppService.weeklyCounts(1, null, null);

        assertThat(rows).isEmpty();
    }

    @Test
    void given_allFilters_when_weeklyCounts_thenTypeAndWindowPassedThroughInOrder() {
        Instant from = Instant.parse("2026-11-01T00:00:00Z");
        Instant to = Instant.parse("2026-12-01T00:00:00Z");
        when(aiplatformClient.getSafetyRecordWeeklyCounts(2, from, to))
                .thenReturn(List.of(safetyWeeklyCountWire(2, "2026-11-30", 3L)));

        var rows = safetyRecordAppService.weeklyCounts(2, from, to);

        verify(aiplatformClient).getSafetyRecordWeeklyCounts(2, from, to);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).count()).isEqualTo(BigInteger.valueOf(3));
    }

    @Test
    void given_noFilters_when_weeklyCounts_thenNullsPassedThroughWithoutTightening() {
        when(aiplatformClient.getSafetyRecordWeeklyCounts(null, null, null)).thenReturn(List.of());

        safetyRecordAppService.weeklyCounts(null, null, null);

        verify(aiplatformClient).getSafetyRecordWeeklyCounts(null, null, null);
    }

    @Test
    void given_badRequestFromDownstream_when_weeklyCounts_then_errorEnvelopePropagatedWithoutMapping() {
        when(aiplatformClient.getSafetyRecordWeeklyCounts(any(), any(), any()))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":400,\"message\":\"Parameter validation failed\",\"data\":null}")));

        assertThatThrownBy(() -> safetyRecordAppService.weeklyCounts(9, null, null))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(400);
                    assertThat(upstream.getMessage()).isEqualTo("Parameter validation failed");
                });
    }

    @Test
    void given_notFoundFromDownstream_when_weeklyCounts_then_errorEnvelopePropagatedWithoutMapping() {
        when(aiplatformClient.getSafetyRecordWeeklyCounts(any(), any(), any()))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":404,\"message\":\"Resource not found\",\"data\":null}")));

        assertThatThrownBy(() -> safetyRecordAppService.weeklyCounts(null, null, null))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(404);
                    assertThat(upstream.getMessage()).isEqualTo("Resource not found");
                });
    }

    // ========== 工作台待办聚合（父 spec #160 第 6 节「工作台」，issue #166） ==========

    private static AiplatformPendingPaymentNodeWireResponse workbenchPendingNodeWire(String orderId, String nodeId) {
        return new AiplatformPendingPaymentNodeWireResponse(
                orderId, "3829409001234567", "宠物店官网",
                "1001", "文野", 1, "账号",
                "SG-l5eq8m2k7c", nodeId, "尾款结算一",
                585000L, 0L, 585000L, 2,
                LocalDateTime.of(2026, 10, 16, 15, 10, 0));
    }

    private static AiplatformSedimentDraftSummaryWireResponse workbenchSedimentWire() {
        return new AiplatformSedimentDraftSummaryWireResponse(
                "3853000001111111", "CASE", "排课冲突处理案例", "一名老师同时段占用两间教室",
                "refinement", "3829409001234567", "校园排课系统", "run-7c31ab",
                "校园排课系统", 3, "a3f9c1d7e5b2", "排课冲突时如何处理", "SAFE",
                1, "在途", LocalDateTime.of(2026, 11, 10, 9, 15, 30));
    }

    private static AiplatformProjectSummaryWireResponse workbenchProjectWire() {
        return new AiplatformProjectSummaryWireResponse(
                "3829409001234567", "宠物店官网", "1001", 1, "账号", "文野",
                1, "官网", 1, "进行中", false,
                LocalDateTime.of(2026, 10, 1, 9, 0, 0), LocalDateTime.of(2026, 10, 2, 9, 0, 0),
                true, null, 2, "启动中");
    }

    private static AiplatformContractSummaryWireResponse workbenchContractWire() {
        return new AiplatformContractSummaryWireResponse(
                "3829493001111111", "SG-l590hd3t5y", "3829492001234567", "3829409001234567",
                "宠物店官网", 2, "待核对与签署", 1, 3900000L, "CNY",
                LocalDateTime.of(2026, 10, 12, 11, 0, 0));
    }

    private static AiplatformOrderSummaryWireResponse workbenchOrderWire() {
        return new AiplatformOrderSummaryWireResponse(
                "3829492001234567", "3829409001234567", "宠物店官网",
                "1001", 1, "账号", "文野",
                2, "已报价", 2, "系统", 1999000L, "CNY",
                LocalDateTime.of(2026, 9, 10, 14, 20, 0), LocalDateTime.of(2026, 9, 11, 9, 0, 0));
    }

    private void stubWorkbenchAlertsAndResource() {
        List<AiplatformProviderAccountBalanceAlertsWireResponse.AlertEntryWire> alerts = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            alerts.add(new AiplatformProviderAccountBalanceAlertsWireResponse.AlertEntryWire(
                    "provider-" + i, new BigDecimal("42.5"), "CNY", new BigDecimal("100.0"),
                    true, i == 0, LocalDateTime.of(2026, 12, 30, 9, 0, 0)));
        }
        when(aiplatformClient.getProviderAccountBalanceAlerts())
                .thenReturn(new AiplatformProviderAccountBalanceAlertsWireResponse("ops@example.com", alerts));
        when(aiplatformClient.getResourceOverview()).thenReturn(new AiplatformResourceOverviewWireResponse(
                null, null, new AiplatformResourceOverviewWireResponse.OrphanFace(1L, 2L),
                3L, LocalDateTime.of(2026, 12, 30, 9, 55, 0), null));
    }

    @Test
    void given_allReadPermissions_when_overview_thenSixBlocksAggregatedFromPlatformSources() {
        when(aiplatformClient.listPendingPaymentNodes(1, 5)).thenReturn(new PageResponse<>(
                List.of(workbenchPendingNodeWire("3829492001234567", "3829496001000004"),
                        workbenchPendingNodeWire("3829492001234999", "3829496001000009")), 3L, 1, 5));
        when(aiplatformClient.listSedimentDrafts(any(), eq(1), eq(5))).thenReturn(new PageResponse<>(
                List.of(workbenchSedimentWire()), 4L, 1, 5));
        stubWorkbenchAlertsAndResource();
        when(aiplatformClient.listProjects(any(), eq(1), eq(5))).thenReturn(new PageResponse<>(
                List.of(workbenchProjectWire()), 6L, 1, 5));
        when(aiplatformClient.listContracts(any(), eq(1), eq(5))).thenReturn(new PageResponse<>(
                List.of(workbenchContractWire()), 6L, 1, 5));
        when(aiplatformClient.listOrders(any(), eq(1), eq(5))).thenReturn(new PageResponse<>(
                List.of(workbenchOrderWire()), 7L, 1, 5));

        AiplatformWorkbenchOverviewResponse overview =
                workbenchAppService.overview(AiplatformWorkbenchAppService.ALL_SOURCE_READ_PERMISSIONS);

        assertThat(overview.generatedAt()).isNotNull();

        // ① 待核验付款凭证：平台 pending total 即计数，前若干条行形状同待核验清单行
        var payment = overview.pendingPaymentVouchers();
        assertThat(payment.degraded()).isFalse();
        assertThat(payment.error()).isNull();
        assertThat(payment.count()).isEqualTo(3L);
        assertThat(payment.entry().routePath()).isEqualTo("/aiplatform/payment/pending");
        assertThat(payment.entry().query()).isEmpty();
        assertThat(payment.items()).hasSize(2);
        assertThat(payment.items().get(0).orderId()).isEqualTo("3829492001234567");
        assertThat(payment.items().get(0).nodeName()).isEqualTo("尾款结算一");
        assertThat(payment.items().get(0).amount()).isEqualTo(585000L);
        verify(aiplatformClient).listPendingPaymentNodes(1, 5);

        // ② 待审核数据标注：status=1 过滤出站＋total 即计数
        var sediment = overview.pendingSedimentDrafts();
        assertThat(sediment.degraded()).isFalse();
        assertThat(sediment.count()).isEqualTo(4L);
        assertThat(sediment.entry().routePath()).isEqualTo("/aiplatform/sediment/draft");
        assertThat(sediment.entry().query()).containsEntry("status", "1");
        assertThat(sediment.items()).hasSize(1);
        assertThat(sediment.items().get(0).title()).isEqualTo("排课冲突处理案例");
        ArgumentCaptor<AiplatformSedimentDraftListWireRequest> sedimentFilter =
                ArgumentCaptor.forClass(AiplatformSedimentDraftListWireRequest.class);
        verify(aiplatformClient).listSedimentDrafts(sedimentFilter.capture(), eq(1), eq(5));
        assertThat(sedimentFilter.getValue())
                .isEqualTo(new AiplatformSedimentDraftListWireRequest(null, null, 1, null));

        // ③ 供应商余额告警：告警行数即计数，前若干条截断至至多 5 条
        var alerts = overview.providerBalanceAlerts();
        assertThat(alerts.degraded()).isFalse();
        assertThat(alerts.count()).isEqualTo(6L);
        assertThat(alerts.entry().routePath()).isEqualTo("/aiplatform/provider/account");
        assertThat(alerts.items()).hasSize(5);
        assertThat(alerts.items().get(0).providerKey()).isEqualTo("provider-0");
        assertThat(alerts.items().get(0).red()).isTrue();
        assertThat(alerts.items().get(0).balanceAmount()).isEqualByComparingTo("42.5");

        // ④ 资源异常：无主容器＋无主卷＋在册失联；明细仅数量>0 的类型
        var resource = overview.resourceAnomalies();
        assertThat(resource.degraded()).isFalse();
        assertThat(resource.count()).isEqualTo(6L);
        assertThat(resource.entry().routePath()).isEqualTo("/aiplatform/resource");
        assertThat(resource.orphanContainerCount()).isEqualTo(1L);
        assertThat(resource.orphanVolumeCount()).isEqualTo(2L);
        assertThat(resource.lostWorkspaceCount()).isEqualTo(3L);
        assertThat(resource.sampledAt()).isEqualTo(LocalDateTime.of(2026, 12, 30, 9, 55, 0));
        assertThat(resource.items()).extracting("kind").containsExactly(1, 2, 3);
        assertThat(resource.items()).extracting("kindName").containsExactly("无主容器", "无主卷", "在册失联");
        assertThat(resource.items()).extracting("count").containsExactly(1L, 2L, 3L);

        // ⑤ 保持运行启动中项目：keepRunning=true&containerStatus=2 组合筛选出站
        var projects = overview.keepRunningStartingProjects();
        assertThat(projects.degraded()).isFalse();
        assertThat(projects.count()).isEqualTo(6L);
        assertThat(projects.entry().routePath()).isEqualTo("/aiplatform/project");
        assertThat(projects.entry().query())
                .containsEntry("keepRunning", "true")
                .containsEntry("containerStatus", "2");
        assertThat(projects.items()).hasSize(1);
        assertThat(projects.items().get(0).name()).isEqualTo("宠物店官网");
        assertThat(projects.items().get(0).containerStatus()).isEqualTo(2);
        ArgumentCaptor<AiplatformProjectListWireRequest> projectFilter =
                ArgumentCaptor.forClass(AiplatformProjectListWireRequest.class);
        verify(aiplatformClient).listProjects(projectFilter.capture(), eq(1), eq(5));
        assertThat(projectFilter.getValue())
                .isEqualTo(new AiplatformProjectListWireRequest(null, null, null, null, null, true, null, 2));

        // ⑥ 处理中合同/订单：两来源 status=1,2,3 组合筛选；合计为两子块之和
        var inProgress = overview.inProgressContractsOrders();
        assertThat(inProgress.degraded()).isFalse();
        assertThat(inProgress.error()).isNull();
        assertThat(inProgress.count()).isEqualTo(13L);
        assertThat(inProgress.contracts().degraded()).isFalse();
        assertThat(inProgress.contracts().count()).isEqualTo(6L);
        assertThat(inProgress.contracts().entry().routePath()).isEqualTo("/aiplatform/contract");
        assertThat(inProgress.contracts().entry().query()).containsEntry("status", "1,2,3");
        assertThat(inProgress.contracts().items()).hasSize(1);
        assertThat(inProgress.contracts().items().get(0).contractNo()).isEqualTo("SG-l590hd3t5y");
        assertThat(inProgress.orders().degraded()).isFalse();
        assertThat(inProgress.orders().count()).isEqualTo(7L);
        assertThat(inProgress.orders().entry().routePath()).isEqualTo("/aiplatform/order");
        assertThat(inProgress.orders().entry().query()).containsEntry("status", "1,2,3");
        assertThat(inProgress.orders().items()).hasSize(1);
        assertThat(inProgress.orders().items().get(0).status()).isEqualTo(2);
        ArgumentCaptor<AiplatformContractListWireRequest> contractFilter =
                ArgumentCaptor.forClass(AiplatformContractListWireRequest.class);
        verify(aiplatformClient).listContracts(contractFilter.capture(), eq(1), eq(5));
        assertThat(contractFilter.getValue()).isEqualTo(
                new AiplatformContractListWireRequest(List.of(1, 2, 3), null, null, null, null, null));
        ArgumentCaptor<AiplatformOrderListWireRequest> orderFilter =
                ArgumentCaptor.forClass(AiplatformOrderListWireRequest.class);
        verify(aiplatformClient).listOrders(orderFilter.capture(), eq(1), eq(5));
        assertThat(orderFilter.getValue()).isEqualTo(
                new AiplatformOrderListWireRequest(List.of(1, 2, 3), null, null, null, null, null));
    }

    @Test
    void given_partialReadPermissions_when_overview_thenUnauthorizedBlocksAbsentAndSourcesUntouched() {
        when(aiplatformClient.listPendingPaymentNodes(1, 5)).thenReturn(new PageResponse<>(
                List.of(workbenchPendingNodeWire("3829492001234567", "3829496001000004")), 1L, 1, 5));
        when(aiplatformClient.listOrders(any(), eq(1), eq(5))).thenReturn(new PageResponse<>(
                List.of(workbenchOrderWire()), 7L, 1, 5));

        var overview = workbenchAppService.overview(Set.of(
                AiplatformWorkbenchAppService.PERMISSION_PAYMENT_READ,
                AiplatformWorkbenchAppService.PERMISSION_ORDER_READ));

        assertThat(overview.pendingPaymentVouchers()).isNotNull();
        assertThat(overview.pendingPaymentVouchers().count()).isEqualTo(1L);
        assertThat(overview.pendingSedimentDrafts()).isNull();
        assertThat(overview.providerBalanceAlerts()).isNull();
        assertThat(overview.resourceAnomalies()).isNull();
        assertThat(overview.keepRunningStartingProjects()).isNull();
        // 处理中合同/订单块只含已有读码的订单子块；合同子块缺席，合计仅订单数
        var inProgress = overview.inProgressContractsOrders();
        assertThat(inProgress).isNotNull();
        assertThat(inProgress.contracts()).isNull();
        assertThat(inProgress.orders()).isNotNull();
        assertThat(inProgress.orders().count()).isEqualTo(7L);
        assertThat(inProgress.count()).isEqualTo(7L);
        assertThat(inProgress.degraded()).isFalse();

        // 无读码来源不被触达
        verify(aiplatformClient, never()).listSedimentDrafts(any(), anyInt(), anyInt());
        verify(aiplatformClient, never()).getProviderAccountBalanceAlerts();
        verify(aiplatformClient, never()).getResourceOverview();
        verify(aiplatformClient, never()).listProjects(any(), anyInt(), anyInt());
        verify(aiplatformClient, never()).listContracts(any(), anyInt(), anyInt());
    }

    @Test
    void given_noReadPermissions_when_overview_thenAllBlocksAbsentAndNoSourceCalled() {
        var overview = workbenchAppService.overview(Set.of());
        assertThat(overview.generatedAt()).isNotNull();
        assertThat(overview.pendingPaymentVouchers()).isNull();
        assertThat(overview.pendingSedimentDrafts()).isNull();
        assertThat(overview.providerBalanceAlerts()).isNull();
        assertThat(overview.resourceAnomalies()).isNull();
        assertThat(overview.keepRunningStartingProjects()).isNull();
        assertThat(overview.inProgressContractsOrders()).isNull();
        verifyNoInteractions(aiplatformClient);

        // null 权限集合同样安全降级为空块（不 NPE、不触达来源）
        var nullOverview = workbenchAppService.overview(null);
        assertThat(nullOverview.inProgressContractsOrders()).isNull();
        verifyNoInteractions(aiplatformClient);
    }

    @Test
    void given_sourceUnavailable_when_overview_thenBlockDegradedWithEnvelopeAndOthersReturned() {
        when(aiplatformClient.listPendingPaymentNodes(1, 5))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(500,
                        "{\"code\":1002,\"message\":\"WSP_002 平台环境异常\",\"data\":null}")));
        when(aiplatformClient.listSedimentDrafts(any(), eq(1), eq(5))).thenReturn(new PageResponse<>(
                List.of(workbenchSedimentWire()), 4L, 1, 5));
        stubWorkbenchAlertsAndResource();
        when(aiplatformClient.listProjects(any(), eq(1), eq(5))).thenReturn(new PageResponse<>(
                List.of(workbenchProjectWire()), 6L, 1, 5));
        when(aiplatformClient.listContracts(any(), eq(1), eq(5)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(503,
                        "{\"code\":503,\"message\":\"Upstream unavailable\",\"data\":null}")));
        when(aiplatformClient.listOrders(any(), eq(1), eq(5))).thenReturn(new PageResponse<>(
                List.of(workbenchOrderWire()), 7L, 1, 5));

        var overview = workbenchAppService.overview(AiplatformWorkbenchAppService.ALL_SOURCE_READ_PERMISSIONS);

        // 单块来源不可用：该块降级（count/items=null、错误信封原值、入口仍在），其余块照常
        var payment = overview.pendingPaymentVouchers();
        assertThat(payment.degraded()).isTrue();
        assertThat(payment.count()).isNull();
        assertThat(payment.items()).isNull();
        assertThat(payment.entry().routePath()).isEqualTo("/aiplatform/payment/pending");
        assertThat(payment.error().httpStatus()).isEqualTo(500);
        assertThat(payment.error().code()).isEqualTo(1002);
        assertThat(payment.error().message()).isEqualTo("WSP_002 平台环境异常");

        // 其余块未被连累
        assertThat(overview.pendingSedimentDrafts().degraded()).isFalse();
        assertThat(overview.pendingSedimentDrafts().count()).isEqualTo(4L);
        assertThat(overview.providerBalanceAlerts().degraded()).isFalse();
        assertThat(overview.resourceAnomalies().degraded()).isFalse();
        assertThat(overview.keepRunningStartingProjects().degraded()).isFalse();
        assertThat(overview.keepRunningStartingProjects().count()).isEqualTo(6L);

        // 处理中合同/订单：合同子块降级 → 块 degraded=true、count=null、error 取合同错误信封；
        // 订单子块照常返回
        var inProgress = overview.inProgressContractsOrders();
        assertThat(inProgress.degraded()).isTrue();
        assertThat(inProgress.count()).isNull();
        assertThat(inProgress.error().httpStatus()).isEqualTo(503);
        assertThat(inProgress.error().code()).isEqualTo(503);
        assertThat(inProgress.error().message()).isEqualTo("Upstream unavailable");
        assertThat(inProgress.contracts().degraded()).isTrue();
        assertThat(inProgress.contracts().count()).isNull();
        assertThat(inProgress.contracts().items()).isNull();
        assertThat(inProgress.contracts().error().code()).isEqualTo(503);
        assertThat(inProgress.orders().degraded()).isFalse();
        assertThat(inProgress.orders().count()).isEqualTo(7L);
        assertThat(inProgress.orders().items()).hasSize(1);
    }

    @Test
    void given_unexpectedFailure_when_overview_thenBlockDegradedWithRawMessageAndNullCodes() {
        when(aiplatformClient.getProviderAccountBalanceAlerts())
                .thenThrow(new IllegalStateException("连接池耗尽"));

        var overview = workbenchAppService.overview(
                Set.of(AiplatformWorkbenchAppService.PERMISSION_PROVIDER_ACCOUNT_READ));

        var alerts = overview.providerBalanceAlerts();
        assertThat(alerts.degraded()).isTrue();
        assertThat(alerts.count()).isNull();
        assertThat(alerts.items()).isNull();
        assertThat(alerts.error().httpStatus()).isNull();
        assertThat(alerts.error().code()).isNull();
        assertThat(alerts.error().message()).isEqualTo("连接池耗尽");
    }

    @Test
    void given_resourceNeverSampled_when_overview_thenCountNullButLostBreakdownPreserved() {
        when(aiplatformClient.getResourceOverview()).thenReturn(new AiplatformResourceOverviewWireResponse(
                null, null, null, 2L, null, null));

        var overview = workbenchAppService.overview(
                Set.of(AiplatformWorkbenchAppService.PERMISSION_RESOURCE_READ));

        var resource = overview.resourceAnomalies();
        assertThat(resource.degraded()).isFalse();
        // orphans=null 从未采样（缺测≠零）：合计不可知为 null，无主两件 null，明细保留在册失联
        assertThat(resource.count()).isNull();
        assertThat(resource.orphanContainerCount()).isNull();
        assertThat(resource.orphanVolumeCount()).isNull();
        assertThat(resource.lostWorkspaceCount()).isEqualTo(2L);
        assertThat(resource.sampledAt()).isNull();
        assertThat(resource.items()).hasSize(1);
        assertThat(resource.items().get(0).kind()).isEqualTo(3);
        assertThat(resource.items().get(0).kindName()).isEqualTo("在册失联");
        assertThat(resource.items().get(0).count()).isEqualTo(2L);
    }
}
