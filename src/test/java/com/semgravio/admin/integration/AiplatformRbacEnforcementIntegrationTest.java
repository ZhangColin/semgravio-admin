package com.semgravio.admin.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentConfigTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentConfigUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentConfigWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentToolSlotWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentToolToggleWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformAgentToolWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingActionRecordWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingActionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingAdjustParamWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingBalanceAdjustWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingEntryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingGrantWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingManualTopupWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingParamWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingPoolWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingReselectSourceWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectBillingWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformLoginIdentifierWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCostOverviewWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCostWindowWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformFlywheelStatsWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformRunDailySummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformRunRecordWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSafetyRecordWeeklyCountWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformDistributionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformErrorSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSignalsWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTimeBreakdownWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformConversationEntryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformEdgeModelConfigWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformEdgeModelUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractTransitionWireResponse;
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
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractActionWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractRecordWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractSignWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformContractWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKeepRunningActionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKeepRunningToggleWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKnowledgeRetrievalWireResponse;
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
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformRemoteModelCatalogWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderBriefWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderCancelWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderQuoteWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderScopeWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPriceEntryRepriceWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPriceEntryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPrdWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillAssignWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillInstallWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillUpdateTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSkillUpdateWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSlotAssignmentWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSedimentDraftDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSedimentDraftListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSedimentDraftRejectWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSedimentDraftRelabelWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformSedimentDraftSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectCostDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectCostWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectFileContentWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectFilesWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUserDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUserSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformReclaimWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformResourceOverviewWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformResourceSweepWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTimeBandRuleOpenWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTimeBandRuleRewindowWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTimeBandRuleRewindowWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTimeBandRuleWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformTokenUsageWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUnitPriceEntryRepriceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUnitPriceEntryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformUnpricedUsageWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformVersionDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformVectorHealthWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformVersionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformWorkspaceDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformWorkspaceListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformWorkspaceSummaryWireResponse;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import com.semgravio.admin.application.AdminUserManagementAppService;
import com.semgravio.admin.application.RoleManagementAppService;
import com.semgravio.admin.application.dto.command.AssignPermissionsCommand;
import com.semgravio.admin.application.dto.command.AssignRolesCommand;
import com.semgravio.admin.application.dto.command.CreateAdminUserCommand;
import com.semgravio.admin.application.dto.command.CreateRoleCommand;
import com.semgravio.admin.application.dto.query.AdminRoleQuery;
import com.semgravio.admin.application.dto.response.RoleResponse;
import com.semgravio.admin.domain.aggregate.AdminRole;
import com.cartisan.core.context.RequestContext;
import com.cartisan.core.exception.DomainException;
import com.cartisan.openapi.client.BinaryResponse;
import com.cartisan.openapi.client.OpenApiClientException;
import com.cartisan.web.request.Pagination;
import com.cartisan.web.response.PageResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.config.SaTokenConfig;

/**
 * aiplatform BFF 端点 RBAC 强制执行集成测试（issue #63 T1 账号 + #64 订单读路径 + #65 项目核心读路径 +
 * #66 沙箱观测与四干预动作 + #67 成本四读口 + #68 单价表清单/原子改价/停用 + #69 知识素材
 * 清单/详情/停用⇄启用/删除 + #70 订单写路径报价/改价/取消/重试归档 + #71 项目文件区
 * 文件树/文件内容/文件包 + #80 技能线 T1 技能清单/详情 + #81 技能线 T2
 * 安装/停用⇄启用/卸载写口 + #82 技能线 T3 槽位指派读写 + #83 技能线 T4 显式更新＋更新留痕读面 +
 * #84 技能线 T5 智能体配置读写＋变更留痕读面 + #85 技能线 T6 工具面清单＋增强工具开关 +
 * #90 指派双头预检——技能域第 16 端点 + #92 草稿审核面——技能域第 17–20 端点 +
 * #96 设计能力线 T1——订单设计资产包取件（复用 order:read，交付物类型字段对随清单/详情/
 * 写回执北向断言）+ #104 合同域 A1——清单/详情/创建重建三端点（contract:read/create 两码
 * 读写分权；六态/PRD 全文冗余拷贝/动作时间线北向形状＋操作者透传断言）+ #105 合同域 A2
 * ——六态推进写口 advance/fail/withdraw/void/sign/record（六独立写码三态逐码；签署完成/
 * 旁落终态/落签/重录〔version +1·需更新清零〕回执北向形状＋操作者透传断言＋ORD_027 信封透传）
 * + #106 付款核验域 A3——计划详情/凭证直出（payment:read 两读端点共用）＋节点录入/核验/
 * 打回三写码（五节点五态/留痕行/历史行北向形状；二进制双 header 直出；操作者透传断言
 * ＋ORD_038 信封透传——与既有支付服务 BFF 上下文无关勿混读）+ #107 生产承接域 A4
 * ——承接详情读口（production:read）＋信息更新/推进/置位三写码（两态实值/留痕时间线
 * 系统建档行北向形状；操作者透传断言＋PRJ_056 信封透传）+ #108 订单域 A5——范围录入
 * 独立写码（scope 三段现值回显＋双版本引用随回执在场；工作副本无留痕故无操作者断言）
 * ＋取消门收窄 ORD_047 信封透传＋既有写回执双版本/scope 字段北向断言）+ #110 模型
 * 供应商域 B1＋#151 余额提醒——通道 CRUD/远端清单拉取/留痕七端点＋余额提醒六口（provider-account:read 共七读端点共用
 * 〔remote-models 只读探测不动库〕＋create/update/delete 三写码；apiKey 掩码照实透传＋
 * 对照结构＋留痕三形北向形状；三写口操作者透传断言＋PRJ_072 引用拦截信封透传）+ #138
 * 模型配置域（#137 阶段 1，替换 #111 B2 档位域）——配置 CRUD/留痕六端点（model-config:read
 * 三读端点共用〔traces 留痕读面〕＋create/update/delete 三写码；配置行六要素〔enabled=true
 * 键集＝绑定下拉数据源、thinkingEnabled 深度思考开关〕＋留痕三形北向形状；三写口操作者
 * 透传断言＋PRJ_073 绑定引用拦截信封透传）+ #139 候选队列（#137 阶段 2，模型配置子资源）
 * ——候选清单/增/改/删/留痕五端点（两读端点<strong>复用 model-config:read</strong> 零新读码
 * ＋candidate:create/update/delete 三写码——候选误操作面与配置本体分权、读写不串、三写码互不串；
 * 候选行七件〔队列序/通道/模型名/行级启停含停用行〕＋留痕三形北向形状＋四端点回执同形＝整队列；
 * 三写口操作者透传断言＋PRJ_092 最后候选不可删信封透传）+ #144 账户运营（#137 阶段 7，
 * 镜像 aiplatform #535 计费⑤——billing 五写口：赠送/手动充值录入/余额调整/扣减源调整/
 * 计费运营参数调整；五写码 billing:grant/manual-topup/adjust/deduction-source/param 各一码
 * 〔每写口一码互不串、零读面无菜单叶〕；回执六件北向形状〔扣减源调整三件 null／参数口
 * data null〕＋五写口操作者透传断言＋BILL_022/BILL_016 信封透传；本域另钉超管 bypass 一例
 * ——票面验收点名三态）+ 智能体配置域（#84 两座智能体
 * 读/全量写/留痕三端点——#141 对接 aiplatform #660 第 2 节②后字段面重设：读 13／写 4／
 * 留痕 12，北向字段名与声明序逐字段对齐 provider swagger、已删四族与旧名 modelId 不回潮）
 * + #112 边缘调用点读/写/留痕三端点（**复用 agent-config
 * 两码零新码**——读面/留痕读面 read、写面 update，读写分权行为与两座一致；边缘读面
 * 8 件＋留痕配置列独动——refinement 新增点经真实过滤链接通；写口
 * 操作者透传断言＋PRJ_064 未知边缘键〔含已退场的 precheck〕/PRJ_075 配置键停用信封透传））
 * ——真实 Sa-Token 过滤链，断言 {@code admin:aiplatform:order:read} /
 * {@code admin:aiplatform:project:read} / {@code admin:aiplatform:workspace:read} /
 * {@code admin:aiplatform:cost:read} / {@code admin:aiplatform:price-entry:read} /
 * {@code admin:aiplatform:material:read} / {@code admin:aiplatform:skill:read} /
 * {@code admin:aiplatform:agent-config:read} + 订单四独立写码
 * （{@code order:quote|scope|cancel|retry-archive}）+ 沙箱四独立写码
 * （{@code workspace:wake|hibernate|rebuild|seal}）+ 单价表两独立写码
 * （{@code price-entry:reprice|deactivate}）+ 知识素材三独立写码
 * （{@code material:disable|enable|delete}）+ 技能六独立写码
 * （{@code skill:install|disable|enable|uninstall|assign|update}——指派读面/更新留痕读面复用 read、
 * 写面独立 assign/update；原指派双头预检复用 assign（#90）——随预检端点退役拆除（#140），assign 码留指派 PUT 专用）
 * + 智能体配置独立写码
 * （{@code agent-config:update}——读面/留痕读面复用 read，高敏感独立授权面；#112 B3
 * 边缘调用点三端点复用两码零新码——edge 读面/留痕读面同 read、edge 写面同 update）+ 工具面两码
 * （{@code agent-tool:read|toggle}——清单读面与开关写面分权）+ 供应商账号域四码
 * （{@code provider-account:read|create|update|delete}——#110 B1：清单/单行/远端清单拉取/
 * 留痕四读端点复用 read〔remote-models 只读探测不动库、traces 留痕读面〕、三写口各一码，
 * 读写不串、三写码互不串；#151 余额提醒三读口复用 read、新增三写码
 * {@code provider-account:balance-refresh|balance-alert-settings|balance-threshold} 与账号
 * 四码互不串）+ 模型配置域四码
 * （{@code model-config:read|create|update|delete}——#138：清单/单行/留痕三读端点复用
 * read〔traces 留痕读面〕、三写口各一码，读写不串、三写码互不串、与通道四码互不串
 * 〔通道/配置分权〕）+ 候选队列三写码
 * （{@code candidate:create|update|delete}——#139：清单/留痕两读端点复用 model-config:read、
 * 三写口各一码，与配置三写码互不串〔候选误操作面与配置本体分权〕）+「数据标注」域四码
 * （{@code sediment-draft:read|activate|reject|relabel}——issue #124：标注队列/详情两读
 * 端点复用 read、三键各一码，读写不串、三写码互不串——激活权/拒绝权/分诊权独立授受，
 * 连知识域既有 material:read 也不放行）+「资源面」两码
 * （{@code resource:read|sweep}——issue #128 镜像 aiplatform #489：大盘读口一码、
 * 手动清扫动刀写码一码——观测权与动刀权分权〔ADR-0045 动刀类走 admin 手动＋留痕〕，
 * 逐项处置报告北向形状＋操作者透传断言＋WSP_002 信封透传）+「时段规则」四码
 * （{@code time-band-rule:read|open|rewindow|deactivate}——issue #130 镜像 aiplatform
 * #497／ADR-0044 峰谷 1/4：清单读口一码、开行/原子改窗/停用三写口各一码〔对称单价表域
 * 读写分权、调窗权/停用权独立授受〕——一单 N 窗口＝一个版本、改窗回执 closed/opened
 * 双段、被关行保留原操作者、十二字段行形北向断言＋METER_013/014/015/016/008 信封透传）
 * +「一键回收」两码
 * （{@code project:reclaim|workspace:reclaim}——issue #129 镜像 aiplatform #490：项目级/工作区级
 * reclaim 同形回执、动刀类各一独立写码〔ADR-0045 动刀类走 admin 手动＋留痕〕——四面/三面
 * 逐面 CLEAN/RESIDUE/UNKNOWN 北向形状＋UNKNOWN 不算清 residueFree 判据＋UNTOUCHED 如实分示
 * ＋操作者透传断言＋PRJ_001/WSP_001 信封透传）+「账户运营」五写码
 * （{@code billing:grant|manual-topup|adjust|deduction-source|param}——issue #144 镜像
 * aiplatform #535／#137 阶段 7：五写口各一码〔赠送权/录入权/动账纠错权/改扣减源权/动价权
 * 独立授受〕，零读面无菜单叶）对未登录（401）/
 * 无权者（403）/ 有权者（200）的行为，
 * 并钉死北向出口形状、二进制透传与 provider 错误信封透传。成本域另钉死时间窗 from/to 北向必填
 * （缺参 400 / 非 Instant 404 均在本服务绑定层裁决、不到 provider，issue #67：不设默认窗口）。
 *
 * <p>镜像 {@code AccountRbacEnforcementIntegrationTest}（登录/鉴权辅助沿用
 * {@code RbacEnforcementIntegrationTest}）。200 用例 mock {@link AiplatformClient}，证明权限放行后
 * 整条 controller→appservice→client 通路接通。超管 bypass 由框架级测试钉住，此处除 #144 账户运营
 * 五写口与 #145 飞轮/知识观测三读口（两票票面验收均点名「无码 403/有码放行/超管 bypass」三态——
 * 各自包含超管种子一例）外不重复。</p>
 *
 * <p><strong>操作者身份透传契约</strong>（issue #66 断言必带；#69 素材域、#70 订单域、#81 技能域同款必带）：订单三写
 * 操作（报价落痕价目行、取消/归档落痕订单行）、沙箱四干预动作、
 * 单价表改价/停用、素材停用/启用、技能四写口（#82 增指派整包替换，同款必带）、资源面手动清扫
 * （issue #128——provider 落 append-only 留痕行＋报告 JSON 落档）、时段规则
 * 三写口（issue #130——provider 落痕开新版本/改窗新行/停用被关行）从
 * {@code RequestContext} 读 operator 审计，admin 不在 body 塞
 * 身份——框架 cartisan-openapi 自动从 {@code RequestContext} 带 {@code X-User-Id/X-User-Name}
 * 出站 header。本测试在 mocked {@link AiplatformClient} 边界用 {@code doAnswer} 在调用瞬间抓取
 * {@link RequestContext#getUserId()} / {@link RequestContext#getUserName()}，断言其 == 登录治理
 * 运营的 id / 昵称（{@code AccountRbacEnforcementIntegrationTest} 同款手法）。素材域该头是
 * provider 必拦项（缺头 400 KNW_006——治理动作必留痕），透传断言即「北向永缺不了头」的证据。</p>
 *
 * <p><strong>错误信封透传（spec #62 定稿）</strong>：下游 IDN_004（HTTP 404 + 数字业务码 6004）经
 * {@link AiplatformUpstreamException} 抵达 {@code AiplatformUpstreamErrorAdvice}，北向还原 provider
 * 形状——HTTP 404 + 信封 {@code code}=6004 + {@code message} 原文，<strong>不</strong>翻译成
 * {@code BaseCodeMessage.NOT_FOUND}（404/404）。这是该 advice 在真实 MVC 层的端到端证据
 * （{@code AiplatformBffIntegrationTest} 为 MOCK 环境，不经 HTTP）。</p>
 *
 * @since 0.1.0
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AiplatformRbacEnforcementIntegrationTest {

    private static final String PASSWORD = "Test1234";
    private static final String ORDER_READ_PERMISSION = "admin:aiplatform:order:read";
    private static final String PROJECT_READ_PERMISSION = "admin:aiplatform:project:read";
    private static final String EXTERNAL_ID = "auth0|65f2c8a1b3d4e5f6a7b8c9d0";
    private static final String ORDER_ID = "3829492001234567";
    private static final String ORDERS_ENDPOINT = "/api/admin/aiplatform/orders";
    private static final String ORDER_DETAIL_ENDPOINT = ORDERS_ENDPOINT + "/" + ORDER_ID;
    private static final String SOURCE_PACKAGE_ENDPOINT = ORDER_DETAIL_ENDPOINT + "/source-package";
    private static final String ORDER_QUOTE_PERMISSION = "admin:aiplatform:order:write";
    private static final String ORDER_CANCEL_PERMISSION = "admin:aiplatform:order:write";
    private static final String ORDER_RETRY_ARCHIVE_PERMISSION = "admin:aiplatform:order:write";
    /** 范围录入独立写码（#108 A5：scope 工作副本——合同冻结集底稿，与定价/处置/归档分权）。 */
    private static final String ORDER_SCOPE_PERMISSION = "admin:aiplatform:order:write";
    private static final String QUOTE_ENDPOINT = ORDER_DETAIL_ENDPOINT + "/quote";
    private static final String SCOPE_ENDPOINT = ORDER_DETAIL_ENDPOINT + "/scope";
    private static final String CANCEL_ENDPOINT = ORDER_DETAIL_ENDPOINT + "/cancel";
    private static final String RETRY_ARCHIVE_ENDPOINT = ORDER_DETAIL_ENDPOINT + "/retry-archive";
    private static final String QUOTE_BODY = "{\"amount\":2199000,\"note\":\"含加急费用\"}";
    private static final String SCOPE_BODY =
            "{\"scopeDeliverables\":\"交付清单：管理后台＋小程序（含 5 个核心页面）\","
                    + "\"scopeAcceptance\":\"验收方式：按 PRD v3 逐项验收\","
                    + "\"scopeTimeline\":\"工期口径：4 周（含 1 周联调）\"}";
    private static final String CANCEL_BODY = "{\"reason\":\"重复下单，用户要求取消\"}";
    private static final String CONTRACT_READ_PERMISSION = "admin:aiplatform:contract:read";
    private static final String CONTRACT_CREATE_PERMISSION = "admin:aiplatform:contract:write";
    private static final String CONTRACT_ADVANCE_PERMISSION = "admin:aiplatform:contract:write";
    private static final String CONTRACT_FAIL_PERMISSION = "admin:aiplatform:contract:write";
    private static final String CONTRACT_WITHDRAW_PERMISSION = "admin:aiplatform:contract:withdraw";
    private static final String CONTRACT_VOID_PERMISSION = "admin:aiplatform:contract:void";
    private static final String CONTRACT_SIGN_PERMISSION = "admin:aiplatform:contract:write";
    private static final String CONTRACT_RECORD_PERMISSION = "admin:aiplatform:contract:write";
    /** 合同标识（TSID 十进制串柄——透传不解析不预校验，畸形/未寻址由 provider 判 404 ORD_020）。 */
    private static final String CONTRACT_ID = "3829493004444444";
    private static final String CONTRACTS_ENDPOINT = "/api/admin/aiplatform/contracts";
    private static final String CONTRACT_DETAIL_ENDPOINT = CONTRACTS_ENDPOINT + "/" + CONTRACT_ID;
    /** 创建重建口挂在 orders/{orderId} 下（区别于 /{id} 六态推进写口）。 */
    private static final String CONTRACT_CREATE_ENDPOINT = CONTRACTS_ENDPOINT + "/orders/" + ORDER_ID;
    /** 六态推进写口（#105 A2）：/{id}/advance|fail|withdraw|void|sign|record 六路径。 */
    private static final String CONTRACT_ADVANCE_ENDPOINT = CONTRACT_DETAIL_ENDPOINT + "/advance";
    private static final String CONTRACT_FAIL_ENDPOINT = CONTRACT_DETAIL_ENDPOINT + "/fail";
    private static final String CONTRACT_WITHDRAW_ENDPOINT = CONTRACT_DETAIL_ENDPOINT + "/withdraw";
    private static final String CONTRACT_VOID_ENDPOINT = CONTRACT_DETAIL_ENDPOINT + "/void";
    private static final String CONTRACT_SIGN_ENDPOINT = CONTRACT_DETAIL_ENDPOINT + "/sign";
    private static final String CONTRACT_RECORD_ENDPOINT = CONTRACT_DETAIL_ENDPOINT + "/record";
    private static final String CONTRACT_ADVANCE_BODY = "{\"basis\":\"双方落签，合同完成\"}";
    private static final String CONTRACT_FAIL_BODY = "{\"basis\":\"超期未签，如实旁落失败终态\"}";
    private static final String CONTRACT_WITHDRAW_BODY = "{\"basis\":\"范围录错，整案回炉\"}";
    private static final String CONTRACT_VOID_BODY = "{\"basis\":\"主体信息录错，作废重建\"}";
    private static final String CONTRACT_SIGN_BODY = "{\"party\":2,\"basis\":\"乙方盖章\"}";
    private static final String CONTRACT_RECORD_BODY =
            "{\"partyA\":\"张三\",\"partyB\":\"语义引力科技有限公司\","
                    + "\"projectScope\":\"管理后台＋小程序\",\"paymentPlan\":\"开工款 50%，验收 50%\","
                    + "\"basis\":\"改价后重录\"}";
    private static final String PROJECT_ID = "3829492007654321";
    private static final String PROJECTS_ENDPOINT = "/api/admin/aiplatform/projects";
    private static final String PROJECT_DETAIL_ENDPOINT = PROJECTS_ENDPOINT + "/" + PROJECT_ID;
    private static final String CONVERSATION_ENDPOINT = PROJECT_DETAIL_ENDPOINT + "/conversation";
    private static final String PRD_ENDPOINT = PROJECT_DETAIL_ENDPOINT + "/prd";
    private static final String VERSIONS_ENDPOINT = PROJECT_DETAIL_ENDPOINT + "/versions";
    private static final String VERSION_HASH = "3f9c1a2b7d84e5f6a0b1c2d3e4f5a6b7c8d9e0f1";
    private static final String VERSION_DETAIL_ENDPOINT = VERSIONS_ENDPOINT + "/" + VERSION_HASH;
    private static final String FILES_ENDPOINT = PROJECT_DETAIL_ENDPOINT + "/files";
    private static final String FILE_CONTENT_ENDPOINT = FILES_ENDPOINT + "/content";
    private static final String FILES_PACKAGE_ENDPOINT = FILES_ENDPOINT + "/package";
    private static final String FILE_TREE_PATH = "docs/PRD.md";
    private static final String WORKSPACE_READ_PERMISSION = "admin:aiplatform:workspace:read";
    private static final String WORKSPACE_WAKE_PERMISSION = "admin:aiplatform:workspace:write";
    private static final String WORKSPACE_HIBERNATE_PERMISSION = "admin:aiplatform:workspace:write";
    private static final String WORKSPACE_REBUILD_PERMISSION = "admin:aiplatform:workspace:write";
    private static final String WORKSPACE_SEAL_PERMISSION = "admin:aiplatform:workspace:write";
    private static final String WORKSPACE_ID = "3829492007777777";
    private static final String WORKSPACES_ENDPOINT = "/api/admin/aiplatform/workspaces";
    private static final String WORKSPACE_DETAIL_ENDPOINT = WORKSPACES_ENDPOINT + "/" + WORKSPACE_ID;
    private static final String WAKE_ENDPOINT = WORKSPACE_DETAIL_ENDPOINT + "/wake";
    private static final String HIBERNATE_ENDPOINT = WORKSPACE_DETAIL_ENDPOINT + "/hibernate";
    private static final String REBUILD_ENDPOINT = WORKSPACE_DETAIL_ENDPOINT + "/rebuild";
    private static final String SEAL_ENDPOINT = WORKSPACE_DETAIL_ENDPOINT + "/seal";
    private static final String WORKSPACE_RECLAIM_ENDPOINT = WORKSPACE_DETAIL_ENDPOINT + "/reclaim";
    private static final String PROJECT_RECLAIM_PERMISSION = "admin:aiplatform:project:reclaim";
    private static final String WORKSPACE_RECLAIM_PERMISSION = "admin:aiplatform:workspace:reclaim";
    private static final String PROJECT_RECLAIM_ENDPOINT = PROJECT_DETAIL_ENDPOINT + "/reclaim";
    private static final String PROJECT_KEEP_RUNNING_PERMISSION = "admin:aiplatform:project:write";
    private static final String PROJECT_KEEP_RUNNING_ENDPOINT = PROJECT_DETAIL_ENDPOINT + "/keep-running";
    private static final String PROJECT_KEEP_RUNNING_ACTIONS_ENDPOINT =
            PROJECT_DETAIL_ENDPOINT + "/keep-running-actions";
    private static final String COST_READ_PERMISSION = "admin:aiplatform:cost:read";
    private static final String COSTS_ENDPOINT = "/api/admin/aiplatform/costs";
    private static final String COST_FROM = "2026-09-01T00:00:00Z";
    private static final String COST_TO = "2026-09-16T00:00:00Z";
    private static final String COST_WINDOW_QUERY = "?from=" + COST_FROM + "&to=" + COST_TO;
    private static final String PRICE_ENTRY_READ_PERMISSION = "admin:aiplatform:price-entry:read";
    private static final String PRICE_ENTRY_REPRICE_PERMISSION = "admin:aiplatform:price-entry:write";
    private static final String PRICE_ENTRY_DEACTIVATE_PERMISSION = "admin:aiplatform:price-entry:write";
    private static final String PRICE_ENTRY_ID = "3830100002222222";
    private static final String PRICE_ENTRIES_ENDPOINT = "/api/admin/aiplatform/price-entries";
    private static final String REPRICE_ENDPOINT = PRICE_ENTRIES_ENDPOINT + "/" + PRICE_ENTRY_ID + "/reprice";
    private static final String DEACTIVATE_ENDPOINT = PRICE_ENTRIES_ENDPOINT + "/" + PRICE_ENTRY_ID + "/deactivate";
    private static final String REPRICE_BODY =
            "{\"unitPrice\":0.0000018,\"unitSize\":1000,\"currency\":\"USD\","
                    + "\"effectiveFrom\":\"2026-09-20T00:00:00Z\"}";
    private static final String MATERIAL_READ_PERMISSION = "admin:aiplatform:material:read";
    private static final String MATERIAL_DISABLE_PERMISSION = "admin:aiplatform:material:write";
    private static final String MATERIAL_ENABLE_PERMISSION = "admin:aiplatform:material:write";
    private static final String MATERIAL_DELETE_PERMISSION = "admin:aiplatform:material:write";
    private static final String MATERIAL_ID = "3840600001111111";
    private static final String MATERIALS_ENDPOINT = "/api/admin/aiplatform/materials";
    private static final String MATERIAL_DETAIL_ENDPOINT = MATERIALS_ENDPOINT + "/" + MATERIAL_ID;
    private static final String MATERIAL_DISABLE_ENDPOINT = MATERIAL_DETAIL_ENDPOINT + "/disable";
    private static final String MATERIAL_ENABLE_ENDPOINT = MATERIAL_DETAIL_ENDPOINT + "/enable";
    private static final String MATERIAL_DELETE_ENDPOINT = MATERIAL_DETAIL_ENDPOINT;
    private static final String SKILL_READ_PERMISSION = "admin:aiplatform:skill:read";
    private static final String SKILL_INSTALL_PERMISSION = "admin:aiplatform:skill:write";
    private static final String SKILL_DISABLE_PERMISSION = "admin:aiplatform:skill:write";
    private static final String SKILL_ENABLE_PERMISSION = "admin:aiplatform:skill:write";
    private static final String SKILL_UNINSTALL_PERMISSION = "admin:aiplatform:skill:write";
    private static final String SKILLS_ENDPOINT = "/api/admin/aiplatform/skills";
    /** 安装技能 TSID 十进制串柄（opaque 两形制之一）。 */
    private static final String SKILL_ID = "3852300001111111";
    /** 内置技能柄（opaque 两形制之二）——清单行原值原样回传作详情寻址。 */
    private static final String BUILTIN_SKILL_HANDLE = "builtin:prd-writing";
    private static final String SKILL_DETAIL_ENDPOINT = SKILLS_ENDPOINT + "/" + SKILL_ID;
    private static final String SKILL_INSTALL_ENDPOINT = SKILLS_ENDPOINT + "/install";
    private static final String SKILL_DISABLE_ENDPOINT = SKILL_DETAIL_ENDPOINT + "/disable";
    private static final String SKILL_ENABLE_ENDPOINT = SKILL_DETAIL_ENDPOINT + "/enable";
    private static final String SKILL_UNINSTALL_ENDPOINT = SKILL_DETAIL_ENDPOINT;
    private static final String SKILL_INSTALL_BODY =
            "{\"repoUrl\":\"https://github.com/acme/agent-skills\",\"excludeDirs\":[\"deprecated\"]}";
    private static final String SKILL_ASSIGN_PERMISSION = "admin:aiplatform:skill:write";
    /** 职能槽位键（SkillSlot 三把稳定键之一）：字符串路径参数透传，admin 不预校验。 */
    private static final String SLOT_KEY = "executor";
    private static final String SLOT_ASSIGNMENTS_ENDPOINT = SKILLS_ENDPOINT + "/assignments/" + SLOT_KEY;
    private static final String SLOT_ASSIGN_BODY =
            "{\"skillIds\":[\"3852300001111111\",\"3852300003333333\"]}";
    private static final String SKILL_UPDATE_PERMISSION = "admin:aiplatform:skill:write";
    private static final String SKILL_UPDATE_ENDPOINT = SKILLS_ENDPOINT + "/update";
    private static final String SKILL_UPDATE_TRACES_ENDPOINT = SKILLS_ENDPOINT + "/update-traces";
    private static final String SKILL_UPDATE_BODY =
            "{\"sourcePackage\":\"https://github.com/acme/agent-skills\"}";
    private static final String AGENT_CONFIG_READ_PERMISSION = "admin:aiplatform:agent-config:read";
    private static final String AGENT_CONFIG_UPDATE_PERMISSION = "admin:aiplatform:agent-config:write";
    /** 智能体稳定键（AgentProfile 两把之一：main=主智能体）：字符串路径参数透传，admin 不预校验。 */
    private static final String AGENT_KEY = "main";
    private static final String AGENT_CONFIGS_ENDPOINT = "/api/admin/aiplatform/agent-configs";
    private static final String AGENT_CONFIG_ENDPOINT = AGENT_CONFIGS_ENDPOINT + "/" + AGENT_KEY;
    private static final String AGENT_CONFIG_TRACES_ENDPOINT = AGENT_CONFIG_ENDPOINT + "/traces";
    private static final String AGENT_CONFIG_UPDATE_BODY =
            "{\"systemPrompt\":\"你是英语学习助手的主智能体：先判意图，再编排执行体。\","
                    + "\"modelConfigKey\":\"pro\",\"webSearchEnabled\":true,\"fetchUrlEnabled\":false,"
                    + "\"safetyCheckEnabled\":false,\"roundsLimit\":300,\"durationLimitMinutes\":240,"
                    + "\"promptTokensLimit\":400000000}";
    /** 全量写缺省态请求体：新字段全部缺省（null）——钉死 BFF 不代填、原样出站。 */
    private static final String AGENT_CONFIG_UPDATE_MINIMAL_BODY =
            "{\"systemPrompt\":\"新 prompt\",\"modelConfigKey\":null,\"webSearchEnabled\":null,"
                    + "\"fetchUrlEnabled\":null}";
    /** 边缘点稳定键（AgentEdgePoint 四把之一）：refinement=候选经验提炼——字符串路径参数透传不预校验。 */
    private static final String EDGE_KEY = "refinement";
    private static final String EDGE_MODEL_CONFIG_ENDPOINT = AGENT_CONFIGS_ENDPOINT + "/edge/" + EDGE_KEY;
    private static final String EDGE_MODEL_TRACES_ENDPOINT = EDGE_MODEL_CONFIG_ENDPOINT + "/traces";
    private static final String EDGE_MODEL_UPDATE_BODY = "{\"modelConfigKey\":\"pro\"}";
    private static final String AGENT_TOOL_READ_PERMISSION = "admin:aiplatform:agent-config:read";
    private static final String AGENT_TOOL_TOGGLE_PERMISSION = "admin:aiplatform:agent-config:write";
    /** 增强工具注册名之一（AgentTool 枚举实值）：web_search=联网搜索——开关代表面。 */
    private static final String TOOL_NAME = "web_search";
    /** 生成内核槽位稳定键（AgentProfile.EXECUTOR）：#721 起同名增强两件独立开关。 */
    private static final String AGENT_TOOL_SLOT = "executor";
    private static final String AGENT_TOOLS_ENDPOINT = "/api/admin/aiplatform/agent-tools";
    private static final String AGENT_TOOL_TOGGLE_ENDPOINT = AGENT_TOOLS_ENDPOINT + "/" + TOOL_NAME;
    private static final String AGENT_TOOL_SLOT_TOGGLE_ENDPOINT =
            AGENT_TOOLS_ENDPOINT + "/" + AGENT_TOOL_SLOT + "/" + TOOL_NAME;
    private static final String AGENT_TOOL_TOGGLE_BODY = "{\"enabled\":false}";
    // 付款核验域（#106 A3——aiplatform 付款计划承接，与既有支付服务 BFF 上下文无关勿混读）
    private static final String PAYMENT_READ_PERMISSION = "admin:aiplatform:payment:read";
    private static final String PAYMENT_UPDATE_PLAN_PERMISSION = "admin:aiplatform:payment:write";
    private static final String PAYMENT_VERIFY_PERMISSION = "admin:aiplatform:payment:verify";
    private static final String PAYMENT_REJECT_PERMISSION = "admin:aiplatform:payment:write";
    private static final String PAYMENT_NODE_ID = "3829496001000004";
    private static final String PAYMENT_VOUCHER_ID = "3829497000000001";
    private static final String PAYMENT_PLAN_ENDPOINT =
            "/api/admin/aiplatform/orders/" + ORDER_ID + "/payment-plan";
    private static final String PAYMENT_NODES_ENDPOINT = PAYMENT_PLAN_ENDPOINT + "/nodes";
    private static final String PAYMENT_PENDING_ENDPOINT = "/api/admin/aiplatform/payment-nodes/pending";
    private static final String PAYMENT_VERIFY_ENDPOINT =
            "/api/admin/aiplatform/orders/" + ORDER_ID + "/payment-nodes/" + PAYMENT_NODE_ID + "/verify";
    private static final String PAYMENT_REJECT_ENDPOINT =
            "/api/admin/aiplatform/orders/" + ORDER_ID + "/payment-nodes/" + PAYMENT_NODE_ID + "/reject";
    private static final String PAYMENT_VOUCHER_CONTENT_ENDPOINT =
            "/api/admin/aiplatform/payment-vouchers/" + PAYMENT_VOUCHER_ID + "/content";
    private static final String PAYMENT_NODES_BODY =
            "{\"nodes\":[{\"name\":\"首期开工款\",\"amount\":1950000,\"kickoffGate\":true},"
                    + "{\"name\":\"尾款结算\",\"amount\":960000,\"kickoffGate\":false}]}";
    private static final String PAYMENT_VERIFY_BODY =
            "{\"actualAmount\":1920000,\"arrivedAt\":\"2026-10-17T10:00:00\","
                    + "\"voucherId\":\"3829497000000001\",\"channelRefNo\":\"BANK-20261017-0001\","
                    + "\"basis\":\"银企对账一致\"}";
    private static final String PAYMENT_REJECT_BODY =
            "{\"voucherId\":null,\"basis\":\"回单模糊无法对账，请重新上传\"}";
    // 生产承接域（#107 A4——aiplatform 交付承接，挂项目唯一按项目寻址）
    private static final String PRODUCTION_READ_PERMISSION = "admin:aiplatform:production:read";
    private static final String PRODUCTION_UPDATE_PERMISSION = "admin:aiplatform:production:write";
    private static final String PRODUCTION_ADVANCE_PERMISSION = "admin:aiplatform:production:write";
    private static final String PRODUCTION_SUPPLEMENT_PERMISSION = "admin:aiplatform:production:write";
    private static final String PRODUCTION_HANDOFF_ENDPOINT =
            "/api/admin/aiplatform/projects/" + PROJECT_ID + "/production-handoff";
    private static final String PRODUCTION_UPDATE_ENDPOINT = PRODUCTION_HANDOFF_ENDPOINT + "/update";
    private static final String PRODUCTION_ADVANCE_ENDPOINT = PRODUCTION_HANDOFF_ENDPOINT + "/advance";
    private static final String PRODUCTION_SUPPLEMENT_ENDPOINT =
            PRODUCTION_HANDOFF_ENDPOINT + "/needs-user-supplement";
    private static final String PRODUCTION_UPDATE_BODY =
            "{\"contact\":\"李经理（微信 ligoods）\",\"nextStep\":\"准备服务器环境与域名备案\","
                    + "\"progressNote\":\"已完成技术方案拆解\",\"estimatedStartAt\":\"2026-10-20T09:00:00\","
                    + "\"basis\":\"首次排期录入\"}";
    private static final String PRODUCTION_ADVANCE_BODY = "{\"basis\":\"排期落定，今日开工\"}";
    private static final String PRODUCTION_SUPPLEMENT_BODY = "{\"required\":true}";
    // 供应商账号域（#110 B1——spec #101 B 批，通道 CRUD＋远端清单拉取＋留痕；remote-models/
    // traces 复用 read——只读探测不动库/留痕读面）
    private static final String PROVIDER_ACCOUNT_READ_PERMISSION = "admin:aiplatform:provider-account:read";
    private static final String PROVIDER_ACCOUNT_CREATE_PERMISSION = "admin:aiplatform:provider-account:write";
    private static final String PROVIDER_ACCOUNT_UPDATE_PERMISSION = "admin:aiplatform:provider-account:write";
    private static final String PROVIDER_ACCOUNT_DELETE_PERMISSION = "admin:aiplatform:provider-account:write";
    // 余额提醒（#151 镜像 aiplatform #723：3 读口复用 provider-account:read＋三新写码各一码）
    private static final String PROVIDER_ACCOUNT_BALANCE_REFRESH_PERMISSION =
            "admin:aiplatform:provider-account:write";
    private static final String PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_PERMISSION =
            "admin:aiplatform:provider-account:write";
    private static final String PROVIDER_ACCOUNT_BALANCE_THRESHOLD_PERMISSION =
            "admin:aiplatform:provider-account:write";
    /** 通道键（V44 种子主用通道——字符串路径参数透传不预校验，未知键 provider 判 404 PRJ_065）。 */
    private static final String PROVIDER_KEY = "volcengine";
    private static final String PROVIDER_ACCOUNTS_ENDPOINT = "/api/admin/aiplatform/provider-accounts";
    private static final String PROVIDER_ACCOUNT_DETAIL_ENDPOINT = PROVIDER_ACCOUNTS_ENDPOINT + "/" + PROVIDER_KEY;
    private static final String PROVIDER_ACCOUNT_BALANCE_REFRESH_ENDPOINT =
            PROVIDER_ACCOUNTS_ENDPOINT + "/balances/refresh";
    private static final String PROVIDER_ACCOUNT_BALANCE_ALERTS_ENDPOINT =
            PROVIDER_ACCOUNTS_ENDPOINT + "/balance-alerts";
    private static final String PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_ENDPOINT =
            PROVIDER_ACCOUNTS_ENDPOINT + "/balance-alert-settings";
    private static final String PROVIDER_ACCOUNT_BALANCE_ALERT_TRACES_ENDPOINT =
            PROVIDER_ACCOUNTS_ENDPOINT + "/balance-alert-traces";
    private static final String PROVIDER_ACCOUNT_BALANCE_THRESHOLD_ENDPOINT =
            PROVIDER_ACCOUNT_DETAIL_ENDPOINT + "/balance-threshold";
    private static final String PROVIDER_ACCOUNT_CREATE_BODY =
            "{\"providerKey\":\"moonshot\",\"vendor\":\"moonshot\",\"baseUrl\":\"https://api.moonshot.cn/v1\","
                    + "\"apiKey\":\"sk-real-secret-key-9f2c\",\"enabled\":null}";
    private static final String PROVIDER_ACCOUNT_UPDATE_BODY =
            "{\"vendor\":null,\"baseUrl\":\"https://ark.cn-beijing.volces.com/api/v4\",\"apiKey\":null,\"enabled\":null}";
    private static final String PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_BODY =
            "{\"recipientEmail\":\"ops@example.com\"}";
    private static final String PROVIDER_ACCOUNT_BALANCE_THRESHOLD_BODY =
            "{\"threshold\":80.00}";
    // 模型配置域（#138——#137 阶段 1，替换 #111 B2 档位域：语义键配置 CRUD＋留痕；traces 复用 read——留痕读面）
    private static final String MODEL_CONFIG_READ_PERMISSION = "admin:aiplatform:model-config:read";
    private static final String MODEL_CONFIG_CREATE_PERMISSION = "admin:aiplatform:model-config:write";
    private static final String MODEL_CONFIG_UPDATE_PERMISSION = "admin:aiplatform:model-config:write";
    private static final String MODEL_CONFIG_DELETE_PERMISSION = "admin:aiplatform:model-config:write";
    /** 配置语义键（开发库种子两档之一）：flash 快模型档（字符串路径参数透传不预校验，未知键 provider 判 404 PRJ_066）。 */
    private static final String CONFIG_KEY = "flash";
    private static final String MODEL_CONFIGS_ENDPOINT = "/api/admin/aiplatform/model-configs";
    private static final String MODEL_CONFIG_DETAIL_ENDPOINT = MODEL_CONFIGS_ENDPOINT + "/" + CONFIG_KEY;
    private static final String MODEL_CONFIG_CREATE_BODY =
            "{\"configKey\":\"doubao-lite\",\"providerKey\":\"deepseek\","
                    + "\"modelName\":\"doubao-seed-2-1-flash-250615\",\"displayName\":null,"
                    + "\"enabled\":null,\"thinkingEnabled\":null,"
                    + "\"inputModalities\":[\"text\",\"image\"]}";
    private static final String MODEL_CONFIG_UPDATE_BODY =
            "{\"providerKey\":\"deepseek\",\"modelName\":\"deepseek-v4-flash-ga-261031\","
                    + "\"displayName\":null,\"enabled\":null,\"thinkingEnabled\":null,"
                    + "\"inputModalities\":null}";
    // 候选队列（#139——#137 阶段 2，模型配置子资源：候选增删/改序启停/编排留痕；两读端点复用
    // model-config:read——配置读码零新读码；三写口各一码——候选误操作面与配置本体分权）
    private static final String CANDIDATE_CREATE_PERMISSION = "admin:aiplatform:model-config:write";
    private static final String CANDIDATE_UPDATE_PERMISSION = "admin:aiplatform:model-config:write";
    private static final String CANDIDATE_DELETE_PERMISSION = "admin:aiplatform:model-config:write";
    /** 队列序寻址（改/删 .../candidates/{priority} 路径参数——int 透传不预校验，无行由 provider 判 404 PRJ_089）。 */
    private static final int PRIORITY = 2;
    private static final String CANDIDATES_ENDPOINT = MODEL_CONFIG_DETAIL_ENDPOINT + "/candidates";
    private static final String CANDIDATE_DETAIL_ENDPOINT = CANDIDATES_ENDPOINT + "/" + PRIORITY;
    private static final String CANDIDATE_CREATE_BODY =
            "{\"providerKey\":\"deepseek-2\",\"modelName\":\"deepseek-flash\","
                    + "\"priority\":null,\"enabled\":null}";
    private static final String CANDIDATE_UPDATE_BODY =
            "{\"providerKey\":null,\"modelName\":null,\"enabled\":false,\"priority\":null}";
    // 能力配置新域（#152——父 spec #149 阶段 3，镜像 aiplatform #708：独立接口类能力候选队列；
    // 三读端点复用 capability-config:read——清单/候选队列/留痕；三写口各一码）
    private static final String CAPABILITY_CONFIG_READ_PERMISSION = "admin:aiplatform:capability-config:read";
    private static final String CAPABILITY_CONFIG_CREATE_PERMISSION = "admin:aiplatform:capability-config:write";
    private static final String CAPABILITY_CONFIG_UPDATE_PERMISSION = "admin:aiplatform:capability-config:write";
    private static final String CAPABILITY_CONFIG_DELETE_PERMISSION = "admin:aiplatform:capability-config:write";
    /** 能力键（固定能力键之一；路径参数透传不预校验，未知键 provider 判 404 PRJ_095）。 */
    private static final String CAPABILITY_KEY = "web_search";
    private static final int CAPABILITY_PRIORITY = 2;
    private static final String CAPABILITY_CONFIGS_ENDPOINT = "/api/admin/aiplatform/capability-configs";
    private static final String CAPABILITY_CANDIDATES_ENDPOINT =
            CAPABILITY_CONFIGS_ENDPOINT + "/" + CAPABILITY_KEY + "/candidates";
    private static final String CAPABILITY_CANDIDATE_DETAIL_ENDPOINT =
            CAPABILITY_CANDIDATES_ENDPOINT + "/" + CAPABILITY_PRIORITY;
    private static final String CAPABILITY_TRACES_ENDPOINT =
            CAPABILITY_CONFIGS_ENDPOINT + "/" + CAPABILITY_KEY + "/traces";
    private static final String CAPABILITY_CANDIDATE_CREATE_BODY =
            "{\"providerKey\":\"bocha\",\"priority\":null,\"enabled\":null}";
    private static final String CAPABILITY_CANDIDATE_UPDATE_BODY =
            "{\"providerKey\":null,\"enabled\":false,\"priority\":null}";
    // 沉淀草稿「数据标注」域（issue #124——aiplatform #464 数据飞轮采集层人审口，知识域第二面：
    // 标注队列＋激活/拒绝/改标签三键，沉淀草稿归 base.knowledge）
    private static final String SEDIMENT_DRAFT_READ_PERMISSION = "admin:aiplatform:sediment-draft:read";
    private static final String SEDIMENT_DRAFT_ACTIVATE_PERMISSION = "admin:aiplatform:sediment-draft:write";
    private static final String SEDIMENT_DRAFT_REJECT_PERMISSION = "admin:aiplatform:sediment-draft:write";
    private static final String SEDIMENT_DRAFT_RELABEL_PERMISSION = "admin:aiplatform:sediment-draft:write";
    /** 沉淀草稿 TSID 十进制串柄（透传不解析不预校验——畸形/未寻址由 provider 判 404 KNW_008）。 */
    private static final String SEDIMENT_DRAFT_ID = "3853000001111111";
    private static final String SEDIMENT_DRAFTS_ENDPOINT = "/api/admin/aiplatform/sediment-drafts";
    private static final String SEDIMENT_DRAFT_DETAIL_ENDPOINT = SEDIMENT_DRAFTS_ENDPOINT + "/" + SEDIMENT_DRAFT_ID;
    private static final String SEDIMENT_DRAFT_ACTIVATE_ENDPOINT = SEDIMENT_DRAFT_DETAIL_ENDPOINT + "/activate";
    private static final String SEDIMENT_DRAFT_REJECT_ENDPOINT = SEDIMENT_DRAFT_DETAIL_ENDPOINT + "/reject";
    private static final String SEDIMENT_DRAFT_RELABEL_ENDPOINT = SEDIMENT_DRAFT_DETAIL_ENDPOINT + "/relabel";
    private static final String SEDIMENT_DRAFT_REJECT_BODY =
            "{\"reason\":\"与已激活知识「排课冲突案例」内容重叠，无增量价值\"}";
    private static final String SEDIMENT_DRAFT_RELABEL_BODY = "{\"kind\":\"MODULE\"}";
    // 「资源面」（issue #128——aiplatform #489 资源回收通道观测与手动处置面：resources/overview
    // 大盘＋resources/sweep 手动清扫，回执逐项处置报告）
    private static final String RESOURCE_READ_PERMISSION = "admin:aiplatform:resource:read";
    private static final String RESOURCE_SWEEP_PERMISSION = "admin:aiplatform:resource:sweep";
    private static final String RESOURCES_ENDPOINT = "/api/admin/aiplatform/resources";
    private static final String RESOURCES_OVERVIEW_ENDPOINT = RESOURCES_ENDPOINT + "/overview";
    private static final String RESOURCES_SWEEP_ENDPOINT = RESOURCES_ENDPOINT + "/sweep";
    // 「时段规则」（issue #130——aiplatform #497／ADR-0044 峰谷 1/4：time-band-rules
    // 清单/开行/原子改窗/停用四端点，一单 N 窗口＝一个版本，改窗回执 closed/opened 双段）
    private static final String TIME_BAND_RULE_READ_PERMISSION = "admin:aiplatform:price-entry:read";
    private static final String TIME_BAND_RULE_OPEN_PERMISSION = "admin:aiplatform:price-entry:write";
    private static final String TIME_BAND_RULE_REWINDOW_PERMISSION = "admin:aiplatform:price-entry:write";
    private static final String TIME_BAND_RULE_DEACTIVATE_PERMISSION = "admin:aiplatform:price-entry:write";
    private static final String TIME_BAND_RULES_ENDPOINT = "/api/admin/aiplatform/time-band-rules";
    private static final String TIME_BAND_RULE_ID = "3829492007655001";
    private static final String TIME_BAND_RULE_REWINDOW_ENDPOINT =
            TIME_BAND_RULES_ENDPOINT + "/" + TIME_BAND_RULE_ID + "/rewindow";
    private static final String TIME_BAND_RULE_DEACTIVATE_ENDPOINT =
            TIME_BAND_RULES_ENDPOINT + "/" + TIME_BAND_RULE_ID + "/deactivate";
    // 账户运营（issue #144——#137 阶段 7，aiplatform #535 计费⑤／ADR-0047：赠送/手动充值录入/余额调整/
    // 扣减源调整/计费运营参数调整五写口——每写口一码，零读面无菜单叶）
    private static final String USER_READ_PERMISSION = "admin:aiplatform:user:read";
    private static final String BILLING_READ_PERMISSION = "admin:aiplatform:billing:read";
    private static final String BILLING_GRANT_PERMISSION = "admin:aiplatform:billing:grant";
    private static final String BILLING_MANUAL_TOPUP_PERMISSION = "admin:aiplatform:billing:manual-topup";
    private static final String BILLING_ADJUST_PERMISSION = "admin:aiplatform:billing:adjust";
    private static final String BILLING_DEDUCTION_SOURCE_PERMISSION = "admin:aiplatform:billing:deduction-source";
    private static final String BILLING_PARAM_PERMISSION = "admin:aiplatform:billing:param";
    /** 账户寻址（TSID 十进制串——provider 侧 Long；用户路径 {accountId} 绑定 Long）。 */
    private static final long BILLING_ACCOUNT_ID = 3869300001000101L;
    /** 项目寻址（TSID 十进制串——provider 侧 Long；项目资金/扣减源路径参数）。 */
    private static final long BILLING_PROJECT_ID = 3869300001000202L;
    private static final String BILLING_ENDPOINT = "/api/admin/aiplatform/billing";
    private static final String BILLING_POOLS_ENDPOINT = BILLING_ENDPOINT + "/pools";
    private static final String BILLING_ENTRIES_ENDPOINT = BILLING_ENDPOINT + "/entries";
    private static final String BILLING_ACTIONS_ENDPOINT = BILLING_ENDPOINT + "/actions";
    private static final String BILLING_PARAMS_ENDPOINT = BILLING_ENDPOINT + "/params";
    private static final String PROJECT_BILLING_ENDPOINT =
            "/api/admin/aiplatform/projects/" + BILLING_PROJECT_ID + "/billing";
    private static final String USERS_ENDPOINT = "/api/admin/aiplatform/users";
    private static final String USER_ACCOUNT_ENDPOINT = USERS_ENDPOINT + "/" + BILLING_ACCOUNT_ID;
    private static final String USER_PROJECTS_ENDPOINT = USER_ACCOUNT_ENDPOINT + "/projects";
    private static final String USER_BILLING_ENTRIES_ENDPOINT = USER_ACCOUNT_ENDPOINT + "/billing/entries";
    private static final String USER_BILLING_ACTIONS_ENDPOINT = USER_ACCOUNT_ENDPOINT + "/billing/actions";
    private static final String USER_BILLING_GRANT_ENDPOINT = USER_ACCOUNT_ENDPOINT + "/billing/grant";
    private static final String USER_BILLING_MANUAL_TOPUP_ENDPOINT =
            USER_ACCOUNT_ENDPOINT + "/billing/manual-topups";
    private static final String USER_BILLING_ADJUST_ENDPOINT = USER_ACCOUNT_ENDPOINT + "/billing/adjustments";
    /** 旧混合写口（#162 删除，无兼容期）：三个路径均不得在场。 */
    private static final String OLD_BILLING_GRANT_ENDPOINT = BILLING_ENDPOINT + "/grant";
    private static final String OLD_BILLING_MANUAL_TOPUP_ENDPOINT = BILLING_ENDPOINT + "/manual-topups";
    private static final String OLD_BILLING_ADJUST_ENDPOINT = BILLING_ENDPOINT + "/adjustments";
    /** 旧混合扣减源路径（#163 删除，无兼容期）：迁至 /projects/{projectId}/billing/deduction-source。 */
    private static final String OLD_BILLING_DEDUCTION_SOURCE_ENDPOINT =
            BILLING_ENDPOINT + "/projects/" + BILLING_PROJECT_ID + "/deduction-source";
    private static final String BILLING_DEDUCTION_SOURCE_ENDPOINT =
            PROJECT_BILLING_ENDPOINT + "/deduction-source";
    /** 计费运营参数自然键（开发库种子键 conversion_rate——全局折算率，初值 1）。 */
    private static final String BILLING_PARAM_KEY = "conversion_rate";
    private static final String BILLING_PARAM_ENDPOINT = BILLING_ENDPOINT + "/params/" + BILLING_PARAM_KEY;
    private static final String USER_GRANT_BODY = "{\"amountFen\":10000,\"note\":\"演示赠送\"}";
    private static final String USER_MANUAL_TOPUP_BODY =
            "{\"receivedAmountFen\":500000,\"receivedAt\":\"2026-11-15T09:30:00Z\","
                    + "\"evidence\":\"银行回单 HX20261115001\"}";
    private static final String USER_ADJUST_BODY =
            "{\"delta\":-3000,\"reason\":\"平台故障退款返还：多扣部分追回\"}";
    private static final String BILLING_DEDUCTION_SOURCE_BODY = "{\"source\":2}";
    private static final String BILLING_PARAM_BODY = "{\"value\":1.25}";
    // 飞轮/知识观测（issue #145——#137 阶段 8，aiplatform #643／#639：flywheel-stats 单读口
    // flywheel:read 一码；knowledge-retrievals＋knowledge-health 两读口同域同观测性质共用
    // knowledge:read 一码）
    private static final String FLYWHEEL_READ_PERMISSION = "admin:aiplatform:knowledge:read";
    private static final String KNOWLEDGE_READ_PERMISSION = "admin:aiplatform:knowledge:read";
    private static final String FLYWHEEL_STATS_ENDPOINT = "/api/admin/aiplatform/flywheel-stats";
    private static final String KNOWLEDGE_RETRIEVALS_ENDPOINT = "/api/admin/aiplatform/knowledge-retrievals";
    private static final String KNOWLEDGE_HEALTH_ENDPOINT = "/api/admin/aiplatform/knowledge-health";

    // 生成过程统计（issue #147——run-records 六读口同域同只读观测性质共用 run-records:read 一码：
    // 按项目逐场列表＋daily/errors/time-breakdown/distributions/signals 五聚合口，镜像 aiplatform
    // #677/#682/#683）
    private static final String RUN_RECORDS_READ_PERMISSION = "admin:aiplatform:run-records:read";
    private static final String RUN_RECORDS_BASE_ENDPOINT = "/api/admin/aiplatform/run-records";
    // 审核记录计数（issue #157——父 spec #149 阶段 8，镜像 aiplatform #715：single read
    // safety-records/weekly-counts；safety-record:read 一读码）
    private static final String SAFETY_RECORD_READ_PERMISSION = "admin:aiplatform:safety-record:read";
    private static final String SAFETY_RECORDS_ENDPOINT = "/api/admin/aiplatform/safety-records";
    private static final String SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT =
            SAFETY_RECORDS_ENDPOINT + "/weekly-counts";
    // 工作台待办聚合（issue #166——父 spec #160 第 6 节「工作台」：登录即可访问、无新权限码；
    // 按调用者读码过滤块；六类块由 BFF 组合各域既有清单/计数口）
    private static final String WORKBENCH_OVERVIEW_ENDPOINT = "/api/admin/aiplatform/workbench/overview";

    private final AdminUserManagementAppService userAppService;
    private final RoleManagementAppService roleAppService;
    private final TestRestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final int port;

    @MockBean
    private AiplatformClient aiplatformClient;

    private String usernameWithReadPermission;
    private String usernameWithoutPermission;
    private String usernameWithWorkspaceWrite;
    private String usernameWithHibernateOnly;
    private String usernameWithPriceWrite;
    private String usernameWithMaterialWrite;
    private String usernameWithDisableOnly;
    private String usernameWithOrderWrite;
    private String usernameWithQuoteOnly;
    private String usernameWithSkillWrite;
    private String usernameWithSkillAssign;
    private String usernameWithSkillUpdate;
    private String usernameWithAgentConfigUpdate;
    private String usernameWithAgentToolToggle;
    private String usernameWithContractCreate;
    private String usernameWithContractWrite;
    private String usernameWithAdvanceOnly;
    private String usernameWithPaymentWrite;
    private String usernameWithVerifyOnly;
    private String usernameWithProductionWrite;
    private String usernameWithProviderAccountWrite;
    private String usernameWithProviderBalanceWrite;
    private String usernameWithModelConfigWrite;
    private String usernameWithCandidateWrite;
    private String usernameWithCapabilityWrite;
    private String usernameWithSedimentDraftWrite;
    private String usernameWithResourceSweep;
    private String usernameWithTimeBandRuleWrite;
    private String usernameWithReclaim;
    private String usernameWithKeepRunning;
    private String usernameWithBillingWrite;
    private String usernameWithBillingGrantOnly;
    private String usernameWithFlywheelOnly;
    private String usernameWithKnowledgeOnly;
    private String usernameWithRunRecordsOnly;
    private String usernameWithSafetyRecordOnly;
    private String usernameWithUserReadOnly;
    private String usernameWithBillingReadOnly;
    private String usernameWithWorkbenchSubset;

    // 在 mocked client 调用瞬间抓取 RequestContext——证明 operator 身份抵达出站调用点
    // （供 OpenApiClient 带 X-User-Id/X-User-Name 出站头，issue #66/#69/#70 断言必带）
    private final AtomicReference<Long> capturedOperatorId = new AtomicReference<>();
    private final AtomicReference<String> capturedOperatorName = new AtomicReference<>();
    /** 保持运行开关写出站 wire 载荷快照（#159 透传断言）。 */
    private final AtomicReference<AiplatformKeepRunningToggleWireRequest> capturedKeepRunningCommand =
            new AtomicReference<>();
    /** 智能体配置全量写出站 wire 载荷快照（#155 透传断言）。 */
    private final AtomicReference<AiplatformAgentConfigUpdateWireRequest> capturedAgentConfigUpdate =
            new AtomicReference<>();
    // 账户运营五写口逐口操作者快照（#144——五口共用一份引用只能证明最后一口，逐口收集钉五口皆带）
    private final List<Long> capturedBillingOperatorIds = new ArrayList<>();
    private final List<String> capturedBillingOperatorNames = new ArrayList<>();
    private Long workspaceWriteUserId;
    private String workspaceWriteUserNickname;
    private Long priceWriteUserId;
    private String priceWriteUserNickname;
    private Long materialWriteUserId;
    private String materialWriteUserNickname;
    private Long orderWriteUserId;
    private String orderWriteUserNickname;
    private Long skillWriteUserId;
    private String skillWriteUserNickname;
    private Long skillAssignUserId;
    private String skillAssignUserNickname;
    private Long skillUpdateUserId;
    private String skillUpdateUserNickname;
    private Long agentConfigUpdateUserId;
    private String agentConfigUpdateUserNickname;
    private Long agentToolToggleUserId;
    private String agentToolToggleUserNickname;
    private Long contractCreateUserId;
    private String contractCreateUserNickname;
    private Long contractWriteUserId;
    private String contractWriteUserNickname;
    private Long paymentWriteUserId;
    private String paymentWriteUserNickname;
    private Long productionWriteUserId;
    private String productionWriteUserNickname;
    private Long providerAccountWriteUserId;
    private String providerAccountWriteUserNickname;
    private Long providerBalanceWriteUserId;
    private String providerBalanceWriteUserNickname;
    private Long modelConfigWriteUserId;
    private String modelConfigWriteUserNickname;
    private Long candidateWriteUserId;
    private String candidateWriteUserNickname;
    private Long capabilityWriteUserId;
    private String capabilityWriteUserNickname;
    private Long sedimentDraftWriteUserId;
    private String sedimentDraftWriteUserNickname;
    private Long resourceSweepUserId;
    private String resourceSweepUserNickname;
    private Long timeBandRuleWriteUserId;
    private String timeBandRuleWriteUserNickname;
    private Long reclaimUserId;
    private String reclaimUserNickname;
    private Long keepRunningUserId;
    private String keepRunningUserNickname;
    private Long billingWriteUserId;
    private String billingWriteUserNickname;

    @Autowired
    AiplatformRbacEnforcementIntegrationTest(
            AdminUserManagementAppService userAppService,
            RoleManagementAppService roleAppService,
            TestRestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${local.server.port}") int port) {
        this.userAppService = userAppService;
        this.roleAppService = roleAppService;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.port = port;
    }

    @BeforeEach
    void setUp() {
        capturedOperatorId.set(null);
        capturedOperatorName.set(null);
        capturedKeepRunningCommand.set(null);
        capturedAgentConfigUpdate.set(null);
        capturedBillingOperatorIds.clear();
        capturedBillingOperatorNames.clear();

        String suffix = uuidSuffix();
        usernameWithReadPermission = "aiplaread" + suffix;
        usernameWithoutPermission = "aiplanone" + suffix;
        usernameWithWorkspaceWrite = "aiplawspr" + suffix;
        usernameWithHibernateOnly = "aiplahibr" + suffix;
        usernameWithPriceWrite = "aiplapwpr" + suffix;
        usernameWithMaterialWrite = "aiplamwpr" + suffix;
        usernameWithDisableOnly = "aipladson" + suffix;
        usernameWithOrderWrite = "aiplaowpr" + suffix;
        usernameWithQuoteOnly = "aiplaqpon" + suffix;
        usernameWithSkillWrite = "aiplaswpr" + suffix;
        usernameWithSkillAssign = "aiplasaan" + suffix;
        usernameWithSkillUpdate = "aiplasupn" + suffix;
        usernameWithAgentConfigUpdate = "aiplaacup" + suffix;
        usernameWithAgentToolToggle = "aiplaatog" + suffix;
        usernameWithContractCreate = "aiplaccpr" + suffix;
        usernameWithContractWrite = "aiplacwpr" + suffix;
        usernameWithAdvanceOnly = "aiplaadvo" + suffix;
        usernameWithPaymentWrite = "aiplapywr" + suffix;
        usernameWithVerifyOnly = "aiplavfyo" + suffix;
        usernameWithProductionWrite = "aiplapdwr" + suffix;
        usernameWithProviderAccountWrite = "aiplampwr" + suffix;
        usernameWithProviderBalanceWrite = "aiplabalw" + suffix;
        usernameWithModelConfigWrite = "aiplatwr" + suffix;
        usernameWithCandidateWrite = "aiplacwr" + suffix;
        usernameWithCapabilityWrite = "aiplaccwr" + suffix;
        usernameWithSedimentDraftWrite = "aiplasdwrt" + suffix;
        usernameWithResourceSweep = "aiplarswp" + suffix;
        usernameWithTimeBandRuleWrite = "aiplatbrw" + suffix;
        usernameWithReclaim = "aiplarcl" + suffix;
        usernameWithKeepRunning = "aiplakrn" + suffix;
        usernameWithBillingWrite = "aiplablwr" + suffix;
        usernameWithBillingGrantOnly = "aiplabgon" + suffix;
        usernameWithFlywheelOnly = "aiplaflyo" + suffix;
        usernameWithKnowledgeOnly = "aiplakno" + suffix;
        usernameWithRunRecordsOnly = "aiplarro" + suffix;
        usernameWithSafetyRecordOnly = "aiplasro" + suffix;
        usernameWithUserReadOnly = "aiplauro" + suffix;
        usernameWithBillingReadOnly = "aiplabro" + suffix;
        usernameWithWorkbenchSubset = "aiplawbs" + suffix;

        Long readRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台读权限_" + suffix, "AIPLAREAD_" + suffix,
                        "AI 平台账号档案 + 订单 + 项目 + 沙箱 + 成本 + 单价表 + 知识素材 + 智能体配置 + 工具面读权限", 80, null));
        roleAppService.assignPermissions(readRoleId,
                new AssignPermissionsCommand(List.of(ORDER_READ_PERMISSION,
                        PROJECT_READ_PERMISSION, WORKSPACE_READ_PERMISSION, COST_READ_PERMISSION,
                        USER_READ_PERMISSION,
                        PRICE_ENTRY_READ_PERMISSION, MATERIAL_READ_PERMISSION, SKILL_READ_PERMISSION,
                        AGENT_CONFIG_READ_PERMISSION, CONTRACT_READ_PERMISSION,
                        PAYMENT_READ_PERMISSION, PRODUCTION_READ_PERMISSION,
                        PROVIDER_ACCOUNT_READ_PERMISSION, MODEL_CONFIG_READ_PERMISSION,
                        SEDIMENT_DRAFT_READ_PERMISSION, RESOURCE_READ_PERMISSION,
                        KNOWLEDGE_READ_PERMISSION, RUN_RECORDS_READ_PERMISSION,
                        CAPABILITY_CONFIG_READ_PERMISSION,
                        SAFETY_RECORD_READ_PERMISSION)));

        Long userWithReadId = userAppService.create(
                new CreateAdminUserCommand(usernameWithReadPermission, PASSWORD, "只读运营_" + suffix, null, null, null));
        userAppService.assignRoles(userWithReadId, new AssignRolesCommand(List.of(readRoleId)));

        userAppService.create(
                new CreateAdminUserCommand(usernameWithoutPermission, PASSWORD, "无权限运营_" + suffix, null, null, null));

        // 沙箱四写码专用运营（全四写码，无读码）——操作者透传断言用其 id/昵称
        Long workspaceWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台沙箱写操作_" + suffix, "AIPLAWSWR_" + suffix,
                        "AI 平台沙箱四干预动作权限", 90, null));
        roleAppService.assignPermissions(workspaceWriteRoleId, new AssignPermissionsCommand(List.of(
                WORKSPACE_WAKE_PERMISSION)));
        workspaceWriteUserNickname = "沙箱治理运营_" + suffix;
        workspaceWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithWorkspaceWrite, PASSWORD,
                        workspaceWriteUserNickname, null, null, null));
        userAppService.assignRoles(workspaceWriteUserId, new AssignRolesCommand(List.of(workspaceWriteRoleId)));

        // 仅 hibernate 单写码——钉死四写码彼此独立（spec #62 最小授权）
        Long hibernateOnlyRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台沙箱休眠_" + suffix, "AIPLAHIBR_" + suffix,
                        "AI 平台沙箱仅强制休眠权限", 95, null));
        roleAppService.assignPermissions(hibernateOnlyRoleId,
                new AssignPermissionsCommand(List.of(WORKSPACE_HIBERNATE_PERMISSION)));
        Long hibernateOnlyUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithHibernateOnly, PASSWORD,
                        "休眠专员_" + suffix, null, null, null));
        userAppService.assignRoles(hibernateOnlyUserId, new AssignRolesCommand(List.of(hibernateOnlyRoleId)));

        // 单价表双写码专用运营（reprice+deactivate，无读码）——操作者透传断言用其 id/昵称
        Long priceWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台单价表写操作_" + suffix, "AIPLAPWPR_" + suffix,
                        "AI 平台单价表改价 + 停用权限", 96, null));
        roleAppService.assignPermissions(priceWriteRoleId, new AssignPermissionsCommand(List.of(
                PRICE_ENTRY_REPRICE_PERMISSION)));
        priceWriteUserNickname = "调价运营_" + suffix;
        priceWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithPriceWrite, PASSWORD,
                        priceWriteUserNickname, null, null, null));
        userAppService.assignRoles(priceWriteUserId, new AssignRolesCommand(List.of(priceWriteRoleId)));

        // 知识素材三写码专用运营（disable+enable+delete，无读码）——操作者透传断言用其 id/昵称
        Long materialWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台知识素材写操作_" + suffix, "AIPLAMWPR_" + suffix,
                        "AI 平台知识素材停用 + 启用 + 删除权限", 98, null));
        roleAppService.assignPermissions(materialWriteRoleId, new AssignPermissionsCommand(List.of(
                MATERIAL_DISABLE_PERMISSION)));
        materialWriteUserNickname = "内容治理运营_" + suffix;
        materialWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithMaterialWrite, PASSWORD,
                        materialWriteUserNickname, null, null, null));
        userAppService.assignRoles(materialWriteUserId, new AssignRolesCommand(List.of(materialWriteRoleId)));

        // 仅 disable 单写码——钉死三写码彼此独立（spec #62 最小授权：可逆治理与不可逆删除分权）
        Long disableOnlyRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台知识素材停用_" + suffix, "AIPLADSON_" + suffix,
                        "AI 平台知识素材仅停用权限", 99, null));
        roleAppService.assignPermissions(disableOnlyRoleId,
                new AssignPermissionsCommand(List.of(MATERIAL_DISABLE_PERMISSION)));
        Long disableOnlyUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithDisableOnly, PASSWORD,
                        "素材停用专员_" + suffix, null, null, null));
        userAppService.assignRoles(disableOnlyUserId, new AssignRolesCommand(List.of(disableOnlyRoleId)));

        // 订单四写码专用运营（quote+cancel+retry-archive+scope，无读码）——操作者透传断言用其 id/昵称
        Long orderWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台订单写操作_" + suffix, "AIPLAOWPR_" + suffix,
                        "AI 平台订单报价改价 + 范围录入 + 取消 + 重试归档权限", 93, null));
        roleAppService.assignPermissions(orderWriteRoleId, new AssignPermissionsCommand(List.of(
                ORDER_QUOTE_PERMISSION)));
        orderWriteUserNickname = "交易监管运营_" + suffix;
        orderWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithOrderWrite, PASSWORD,
                        orderWriteUserNickname, null, null, null));
        userAppService.assignRoles(orderWriteUserId, new AssignRolesCommand(List.of(orderWriteRoleId)));

        // 仅 quote 单写码——钉死四写码彼此独立（spec #62 最小授权：定价与处置/归档分权）
        Long quoteOnlyRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台订单报价_" + suffix, "AIPLAQPON_" + suffix,
                        "AI 平台订单仅报价改价权限", 94, null));
        roleAppService.assignPermissions(quoteOnlyRoleId,
                new AssignPermissionsCommand(List.of(ORDER_QUOTE_PERMISSION)));
        Long quoteOnlyUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithQuoteOnly, PASSWORD,
                        "定价专员_" + suffix, null, null, null));
        userAppService.assignRoles(quoteOnlyUserId, new AssignRolesCommand(List.of(quoteOnlyRoleId)));

        // 技能四写码专用运营（install+disable+enable+uninstall，无读码）——操作者透传断言用其 id/昵称
        Long skillWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台技能写操作_" + suffix, "AIPLASWPR_" + suffix,
                        "AI 平台技能安装 + 停用 + 启用 + 卸载权限", 100, null));
        roleAppService.assignPermissions(skillWriteRoleId, new AssignPermissionsCommand(List.of(
                SKILL_INSTALL_PERMISSION)));
        skillWriteUserNickname = "技能治理运营_" + suffix;
        skillWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithSkillWrite, PASSWORD,
                        skillWriteUserNickname, null, null, null));
        userAppService.assignRoles(skillWriteUserId, new AssignRolesCommand(List.of(skillWriteRoleId)));

        // 仅 assign 单写码（无读码）——钉死指派读面复用 read、写面独立 assign（issue #82）；
        // 操作者透传断言用其 id/昵称（provider 整包替换留最近动作者）
        Long skillAssignRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台槽位指派_" + suffix, "AIPLASAAN_" + suffix,
                        "AI 平台技能槽位指派权限", 102, null));
        roleAppService.assignPermissions(skillAssignRoleId,
                new AssignPermissionsCommand(List.of(SKILL_ASSIGN_PERMISSION)));
        skillAssignUserNickname = "装配运营_" + suffix;
        skillAssignUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithSkillAssign, PASSWORD,
                        skillAssignUserNickname, null, null, null));
        userAppService.assignRoles(skillAssignUserId, new AssignRolesCommand(List.of(skillAssignRoleId)));

        // 仅 update 单写码（无读码）——钉死更新写面独立 update、留痕读面复用 read（issue #83）；
        // 操作者透传断言用其 id/昵称（provider 显式动作必留痕）
        Long skillUpdateRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台技能更新_" + suffix, "AIPLASUDN_" + suffix,
                        "AI 平台技能包显式更新权限", 103, null));
        roleAppService.assignPermissions(skillUpdateRoleId,
                new AssignPermissionsCommand(List.of(SKILL_UPDATE_PERMISSION)));
        skillUpdateUserNickname = "版本治理运营_" + suffix;
        skillUpdateUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithSkillUpdate, PASSWORD,
                        skillUpdateUserNickname, null, null, null));
        userAppService.assignRoles(skillUpdateUserId, new AssignRolesCommand(List.of(skillUpdateRoleId)));

        // 仅 agent-config:update 单写码（无读码）——钉死配置写面独立 update、读面/留痕读面复用
        // read（issue #84 高敏感独立授权面）；操作者透传断言用其 id/昵称（provider 配置变更必留痕）
        Long agentConfigUpdateRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台智能体配置_" + suffix, "AIPLAACUP_" + suffix,
                        "AI 平台智能体配置维护权限", 104, null));
        roleAppService.assignPermissions(agentConfigUpdateRoleId,
                new AssignPermissionsCommand(List.of(AGENT_CONFIG_UPDATE_PERMISSION)));
        agentConfigUpdateUserNickname = "智能体配置运营_" + suffix;
        agentConfigUpdateUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithAgentConfigUpdate, PASSWORD,
                        agentConfigUpdateUserNickname, null, null, null));
        userAppService.assignRoles(agentConfigUpdateUserId, new AssignRolesCommand(List.of(agentConfigUpdateRoleId)));

        // 仅 agent-tool:toggle 单写码（无读码）——钉死工具面清单读面与开关写面两码分权（issue #85）；
        // 操作者透传断言用其 id/昵称（provider 开关写必留痕、缺头必拦 PRJ_034）
        Long agentToolToggleRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台工具面开关_" + suffix, "AIPLAATOG_" + suffix,
                        "AI 平台增强工具开关权限", 105, null));
        roleAppService.assignPermissions(agentToolToggleRoleId,
                new AssignPermissionsCommand(List.of(AGENT_TOOL_TOGGLE_PERMISSION)));
        agentToolToggleUserNickname = "工具面运营_" + suffix;
        agentToolToggleUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithAgentToolToggle, PASSWORD,
                        agentToolToggleUserNickname, null, null, null));
        userAppService.assignRoles(agentToolToggleUserId, new AssignRolesCommand(List.of(agentToolToggleRoleId)));

        // 合同创建重建专用运营（contract:create 单写码，无读码——读写分权，spec #102 A 批）
        // ——操作者透传断言用其 id/昵称（provider 合同动作操作者必填、缺头 ORD_035 拒）
        Long contractCreateRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台合同创建_" + suffix, "AIPLACCPR_" + suffix,
                        "AI 平台合同创建重建权限", 108, null));
        roleAppService.assignPermissions(contractCreateRoleId,
                new AssignPermissionsCommand(List.of(CONTRACT_CREATE_PERMISSION)));
        contractCreateUserNickname = "合同运营_" + suffix;
        contractCreateUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithContractCreate, PASSWORD,
                        contractCreateUserNickname, null, null, null));
        userAppService.assignRoles(contractCreateUserId, new AssignRolesCommand(List.of(contractCreateRoleId)));

        // 合同六态推进专用运营（六写码全量，无读码——读写分权，#105 A2）——操作者透传断言用其
        // id/昵称（六动作均必留痕，缺头 ORD_035 拒）
        Long contractWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台合同推进_" + suffix, "AIPLACWPR_" + suffix,
                        "AI 平台合同六态推进写口权限", 109, null));
        roleAppService.assignPermissions(contractWriteRoleId, new AssignPermissionsCommand(List.of(
                CONTRACT_ADVANCE_PERMISSION, CONTRACT_WITHDRAW_PERMISSION,
                CONTRACT_VOID_PERMISSION)));
        contractWriteUserNickname = "合同推进运营_" + suffix;
        contractWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithContractWrite, PASSWORD,
                        contractWriteUserNickname, null, null, null));
        userAppService.assignRoles(contractWriteUserId, new AssignRolesCommand(List.of(contractWriteRoleId)));

        // 仅 advance 单写码——钉死六写码彼此独立（spec #102 每写操作一码最小授权）
        Long advanceOnlyRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台合同仅推进_" + suffix, "AIPLAADVO_" + suffix,
                        "AI 平台合同仅推进权限", 110, null));
        roleAppService.assignPermissions(advanceOnlyRoleId,
                new AssignPermissionsCommand(List.of(CONTRACT_ADVANCE_PERMISSION)));
        Long advanceOnlyUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithAdvanceOnly, PASSWORD,
                        "推进专员_" + suffix, null, null, null));
        userAppService.assignRoles(advanceOnlyUserId, new AssignRolesCommand(List.of(advanceOnlyRoleId)));

        // 付款核验三写码专用运营（update-plan+verify+reject，无读码——读写分权，#106 A3）
        // ——操作者透传断言用其 id/昵称（provider 核验/打回动作操作者必携、缺头 ORD_043 拒）
        Long paymentWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台付款核验写操作_" + suffix, "AIPLAPYWR_" + suffix,
                        "AI 平台付款节点录入 + 到账核验 + 打回权限", 111, null));
        roleAppService.assignPermissions(paymentWriteRoleId, new AssignPermissionsCommand(List.of(
                PAYMENT_UPDATE_PLAN_PERMISSION, PAYMENT_VERIFY_PERMISSION)));
        paymentWriteUserNickname = "财务核验运营_" + suffix;
        paymentWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithPaymentWrite, PASSWORD,
                        paymentWriteUserNickname, null, null, null));
        userAppService.assignRoles(paymentWriteUserId, new AssignRolesCommand(List.of(paymentWriteRoleId)));

        // 仅 verify 单写码——钉死三写码彼此独立（spec #102 每写操作一码最小授权）
        Long verifyOnlyRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台付款仅核验_" + suffix, "AIPLAVFYO_" + suffix,
                        "AI 平台付款仅到账核验权限", 112, null));
        roleAppService.assignPermissions(verifyOnlyRoleId,
                new AssignPermissionsCommand(List.of(PAYMENT_VERIFY_PERMISSION)));
        Long verifyOnlyUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithVerifyOnly, PASSWORD,
                        "核验专员_" + suffix, null, null, null));
        userAppService.assignRoles(verifyOnlyUserId, new AssignRolesCommand(List.of(verifyOnlyRoleId)));

        // 生产承接三写码专用运营（update+advance+supplement，无读码——读写分权，#107 A4）
        // ——操作者透传断言用其 id/昵称（provider 推进/更新动作操作者必携、缺头 PRJ_059 拒）
        Long productionWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台生产承接写操作_" + suffix, "AIPLAPDWR_" + suffix,
                        "AI 平台生产承接信息更新 + 推进 + 需用户补充置位权限", 113, null));
        roleAppService.assignPermissions(productionWriteRoleId, new AssignPermissionsCommand(List.of(
                PRODUCTION_UPDATE_PERMISSION)));
        productionWriteUserNickname = "生产承接运营_" + suffix;
        productionWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithProductionWrite, PASSWORD,
                        productionWriteUserNickname, null, null, null));
        userAppService.assignRoles(productionWriteUserId, new AssignRolesCommand(List.of(productionWriteRoleId)));

        // 供应商账号三写码专用运营（create+update+delete，无读码——读写分权，#110 B1）
        // ——操作者透传断言用其 id/昵称（provider 写操作必留痕、缺头 PRJ_034 拒无名）
        Long providerAccountWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台供应商账号写操作_" + suffix, "AIPLAMPWR_" + suffix,
                        "AI 平台供应商账号创建 + 维护 + 删除权限", 115, null));
        roleAppService.assignPermissions(providerAccountWriteRoleId, new AssignPermissionsCommand(List.of(
                PROVIDER_ACCOUNT_CREATE_PERMISSION)));
        providerAccountWriteUserNickname = "模型通道运营_" + suffix;
        providerAccountWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithProviderAccountWrite, PASSWORD,
                        providerAccountWriteUserNickname, null, null, null));
        userAppService.assignRoles(providerAccountWriteUserId,
                new AssignRolesCommand(List.of(providerAccountWriteRoleId)));

        // 余额提醒三写码专用运营（balance-refresh/settings/threshold，无读码无账号四码——#151）：
        // 操作者透传断言用其 id/昵称＋验证三新写码与账号四码互不串
        Long providerBalanceWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台供应商账号余额写操作_" + suffix, "AIPLABALW_" + suffix,
                        "AI 平台供应商账号余额刷新 + 提醒设置 + 阈值维护权限", 124, null));
        roleAppService.assignPermissions(providerBalanceWriteRoleId, new AssignPermissionsCommand(List.of(
                PROVIDER_ACCOUNT_BALANCE_REFRESH_PERMISSION)));
        providerBalanceWriteUserNickname = "余额运营_" + suffix;
        providerBalanceWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithProviderBalanceWrite, PASSWORD,
                        providerBalanceWriteUserNickname, null, null, null));
        userAppService.assignRoles(providerBalanceWriteUserId,
                new AssignRolesCommand(List.of(providerBalanceWriteRoleId)));

        // 模型配置三写码专用运营（create+update+delete，无读码——读写分权＋通道/配置分权，
        // #138）——操作者透传断言用其 id/昵称（provider 写操作必留痕、缺头 PRJ_034 拒无名）
        Long modelConfigWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台模型配置写操作_" + suffix, "AIPLATWR_" + suffix,
                        "AI 平台模型配置创建 + 维护 + 删除权限", 117, null));
        roleAppService.assignPermissions(modelConfigWriteRoleId, new AssignPermissionsCommand(List.of(
                MODEL_CONFIG_CREATE_PERMISSION)));
        modelConfigWriteUserNickname = "配置运营_" + suffix;
        modelConfigWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithModelConfigWrite, PASSWORD,
                        modelConfigWriteUserNickname, null, null, null));
        userAppService.assignRoles(modelConfigWriteUserId,
                new AssignRolesCommand(List.of(modelConfigWriteRoleId)));

        // 候选队列三写码专用运营（create+update+delete，无读码——读写分权＋候选误操作面与配置
        // 本体分权，#139）——操作者透传断言用其 id/昵称（provider 候选编排必留痕、缺头 PRJ_034 拒无名）
        Long candidateWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台候选队列写操作_" + suffix, "AIPLACWR_" + suffix,
                        "AI 平台候选队列创建 + 改序启停 + 删除权限", 122, null));
        roleAppService.assignPermissions(candidateWriteRoleId, new AssignPermissionsCommand(List.of(
                CANDIDATE_CREATE_PERMISSION)));
        candidateWriteUserNickname = "候选队列运营_" + suffix;
        candidateWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithCandidateWrite, PASSWORD,
                        candidateWriteUserNickname, null, null, null));
        userAppService.assignRoles(candidateWriteUserId,
                new AssignRolesCommand(List.of(candidateWriteRoleId)));

        // 能力配置三写码专用运营（create+update+delete，无读码——读写分权，#152 父 spec #149
        // 阶段 3）——操作者透传断言用其 id/昵称（provider 候选编排必留痕、缺头 PRJ_034 拒无名）
        Long capabilityWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台能力配置写操作_" + suffix, "AIPLACCWR_" + suffix,
                        "AI 平台能力配置创建 + 修改 + 删除权限", 129, null));
        roleAppService.assignPermissions(capabilityWriteRoleId, new AssignPermissionsCommand(List.of(
                CAPABILITY_CONFIG_CREATE_PERMISSION)));
        capabilityWriteUserNickname = "能力配置运营_" + suffix;
        capabilityWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithCapabilityWrite, PASSWORD,
                        capabilityWriteUserNickname, null, null, null));
        userAppService.assignRoles(capabilityWriteUserId,
                new AssignRolesCommand(List.of(capabilityWriteRoleId)));

        // 「数据标注」三写码专用运营（activate+reject+relabel，无读码——读写不串，#124
        // 照 skill-draft 先例每写操作一码）——操作者透传断言用其 id/昵称（provider 标注
        // 动作必留痕、缺头 400 KNW_006 拦，无落空通道）
        Long sedimentDraftWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台数据标注写操作_" + suffix, "AIPLASEDWR_" + suffix,
                        "AI 平台沉淀草稿激活 + 拒绝 + 改标签权限", 119, null));
        roleAppService.assignPermissions(sedimentDraftWriteRoleId, new AssignPermissionsCommand(List.of(
                SEDIMENT_DRAFT_ACTIVATE_PERMISSION)));
        sedimentDraftWriteUserNickname = "数据标注运营_" + suffix;
        sedimentDraftWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithSedimentDraftWrite, PASSWORD,
                        sedimentDraftWriteUserNickname, null, null, null));
        userAppService.assignRoles(sedimentDraftWriteUserId,
                new AssignRolesCommand(List.of(sedimentDraftWriteRoleId)));

        // 「资源面」清扫写码专用运营（resource:sweep，无读码——观测权与动刀权分权，issue #128
        // 动刀类最小授权照 ADR-0045）——操作者透传断言用其 id/昵称（provider 落 append-only
        // 留痕行＋报告 JSON 落档；平台 #755 起两头必填，缺任一 400 WSP_020 原样透传）
        Long resourceSweepRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台资源清扫_" + suffix, "AIPLARSWP_" + suffix,
                        "AI 平台资源面手动清扫权限", 120, null));
        roleAppService.assignPermissions(resourceSweepRoleId,
                new AssignPermissionsCommand(List.of(RESOURCE_SWEEP_PERMISSION)));
        resourceSweepUserNickname = "资源治理运营_" + suffix;
        resourceSweepUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithResourceSweep, PASSWORD,
                        resourceSweepUserNickname, null, null, null));
        userAppService.assignRoles(resourceSweepUserId,
                new AssignRolesCommand(List.of(resourceSweepRoleId)));

        // 「时段规则」三写码专用运营（time-band-rule:open/rewindow/deactivate，无读码——
        // 调窗权/停用权最小授权，issue #130 对称单价表域读写分权先例）——操作者透传断言用其
        // id/昵称（provider 落痕开新版本/改窗新行/停用被关行；平台 #755 起两头必填缺任一 400 METER_023）
        Long timeBandRuleWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台时段调窗_" + suffix, "AIPLATBRW_" + suffix,
                        "AI 平台时段规则开行/改窗/停用权限", 121, null));
        roleAppService.assignPermissions(timeBandRuleWriteRoleId,
                new AssignPermissionsCommand(List.of(
                        TIME_BAND_RULE_OPEN_PERMISSION)));
        timeBandRuleWriteUserNickname = "时段调窗运营_" + suffix;
        timeBandRuleWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithTimeBandRuleWrite, PASSWORD,
                        timeBandRuleWriteUserNickname, null, null, null));
        userAppService.assignRoles(timeBandRuleWriteUserId,
                new AssignRolesCommand(List.of(timeBandRuleWriteRoleId)));

        // 「一键回收」双写码专用运营（project:reclaim＋workspace:reclaim，无读码——动刀类最小授权
        // 照 ADR-0045，issue #129 镜像 aiplatform #490）——操作者透传断言用其 id/昵称（provider
        // 落 append-only wsp_reclaim_actions 留痕行；平台 #755 起两头必填缺任一 400 PRJ_114／WSP_020）
        Long reclaimRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台一键回收_" + suffix, "AIPLARCL_" + suffix,
                        "AI 平台项目级/工作区级一键回收权限", 120, null));
        roleAppService.assignPermissions(reclaimRoleId,
                new AssignPermissionsCommand(List.of(
                        PROJECT_RECLAIM_PERMISSION, WORKSPACE_RECLAIM_PERMISSION)));
        reclaimUserNickname = "回收专员_" + suffix;
        reclaimUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithReclaim, PASSWORD,
                        reclaimUserNickname, null, null, null));
        userAppService.assignRoles(reclaimUserId,
                new AssignRolesCommand(List.of(reclaimRoleId)));

        // 「保持运行」开关写码专用运营（project:keep-running，无读码——窄幅动刀面最小授权，issue #159
        // 镜像 aiplatform #740/#741）——操作者透传断言用其 id/昵称（provider 落 prj_keep_running_actions
        // 操作记录，X-User-Id/X-User-Name 必填，缺头 400 PRJ_109 拒）
        Long keepRunningRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台保持运行开关_" + suffix, "AIPLAKRN_" + suffix,
                        "AI 平台项目保持运行开关权限", 131, null));
        roleAppService.assignPermissions(keepRunningRoleId,
                new AssignPermissionsCommand(List.of(PROJECT_KEEP_RUNNING_PERMISSION)));
        keepRunningUserNickname = "保持运行运营_" + suffix;
        keepRunningUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithKeepRunning, PASSWORD,
                        keepRunningUserNickname, null, null, null));
        userAppService.assignRoles(keepRunningUserId,
                new AssignRolesCommand(List.of(keepRunningRoleId)));

        // 账户运营五写码专用运营（grant+manual-topup+adjust+deduction-source+param，无读码——五口全写
        // 零读面，#144）——操作者透传断言用其 id/昵称（provider 落 append-only 操作者留痕；
        // 平台 #754 起两头必填，缺任一 400 BILL_028）
        Long billingWriteRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台账户运营写操作_" + suffix, "AIPLABLWR_" + suffix,
                        "AI 平台账户运营赠送 + 手动充值录入 + 余额调整 + 扣减源调整 + 计费运营参数调整权限",
                        124, null));
        roleAppService.assignPermissions(billingWriteRoleId, new AssignPermissionsCommand(List.of(
                BILLING_GRANT_PERMISSION, BILLING_MANUAL_TOPUP_PERMISSION, BILLING_ADJUST_PERMISSION,
                BILLING_DEDUCTION_SOURCE_PERMISSION, BILLING_PARAM_PERMISSION)));
        billingWriteUserNickname = "账户运营_" + suffix;
        billingWriteUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithBillingWrite, PASSWORD,
                        billingWriteUserNickname, null, null, null));
        userAppService.assignRoles(billingWriteUserId,
                new AssignRolesCommand(List.of(billingWriteRoleId)));

        // 仅 billing:grant 单写码——钉死五写码彼此独立（每写口一码最小授权：赠送权不带入余额调整/
        // 计费参数等动账动价权）
        Long billingGrantOnlyRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台账户运营仅赠送_" + suffix, "AIPLABGON_" + suffix,
                        "AI 平台账户运营仅赠送权限", 125, null));
        roleAppService.assignPermissions(billingGrantOnlyRoleId,
                new AssignPermissionsCommand(List.of(BILLING_GRANT_PERMISSION)));
        Long billingGrantOnlyUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithBillingGrantOnly, PASSWORD,
                        "赠送专员_" + suffix, null, null, null));
        userAppService.assignRoles(billingGrantOnlyUserId,
                new AssignRolesCommand(List.of(billingGrantOnlyRoleId)));

        // 仅 flywheel:read 单读码——钉死飞轮/知识两读码互不串（#145：观测面分域授受）
        Long flywheelOnlyRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台飞轮仅读_" + suffix, "AIPLAFLYO_" + suffix,
                        "AI 平台飞轮三个数仅读权限", 126, null));
        roleAppService.assignPermissions(flywheelOnlyRoleId,
                new AssignPermissionsCommand(List.of(FLYWHEEL_READ_PERMISSION)));
        Long flywheelOnlyUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithFlywheelOnly, PASSWORD,
                        "飞轮观测员_" + suffix, null, null, null));
        userAppService.assignRoles(flywheelOnlyUserId,
                new AssignRolesCommand(List.of(flywheelOnlyRoleId)));

        // 仅 knowledge:read 单读码——钉死两读口共用一码（命中留痕＋向量健康同码放行）且不越权飞轮
        Long knowledgeOnlyRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台知识观测仅读_" + suffix, "AIPLAKNO_" + suffix,
                        "AI 平台知识观测仅读权限", 127, null));
        roleAppService.assignPermissions(knowledgeOnlyRoleId,
                new AssignPermissionsCommand(List.of(KNOWLEDGE_READ_PERMISSION)));
        Long knowledgeOnlyUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithKnowledgeOnly, PASSWORD,
                        "知识观测员_" + suffix, null, null, null));
        userAppService.assignRoles(knowledgeOnlyUserId,
                new AssignRolesCommand(List.of(knowledgeOnlyRoleId)));

        // 仅 run-records:read 单读码——钉死六读口共用一码（逐场列表＋五聚合口同码放行）且不越权
        // 飞轮/知识观测（#147：观测面分域授受）
        Long runRecordsOnlyRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台生成统计仅读_" + suffix, "AIPLARRO_" + suffix,
                        "AI 平台生成过程统计仅读权限", 128, null));
        roleAppService.assignPermissions(runRecordsOnlyRoleId,
                new AssignPermissionsCommand(List.of(RUN_RECORDS_READ_PERMISSION)));
        Long runRecordsOnlyUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithRunRecordsOnly, PASSWORD,
                        "生成统计观测员_" + suffix, null, null, null));
        userAppService.assignRoles(runRecordsOnlyUserId,
                new AssignRolesCommand(List.of(runRecordsOnlyRoleId)));

        // 仅 safety-record:read 单读码——钉死 weekly-counts 一读口一码且不与 run-records/能力配置等
        // 读码互串（#157：观测面分域授受）
        Long safetyRecordOnlyRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台审核计数仅读_" + suffix, "AIPLASRO_" + suffix,
                        "AI 平台审核记录计数仅读权限", 131, null));
        roleAppService.assignPermissions(safetyRecordOnlyRoleId,
                new AssignPermissionsCommand(List.of(SAFETY_RECORD_READ_PERMISSION)));
        Long safetyRecordOnlyUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithSafetyRecordOnly, PASSWORD,
                        "审核计数观测员_" + suffix, null, null, null));
        userAppService.assignRoles(safetyRecordOnlyUserId,
                new AssignRolesCommand(List.of(safetyRecordOnlyRoleId)));

        // 仅 user:read 单读码（#162）——钉死平台用户读码只放行用户读面、不越权其他域
        Long userReadOnlyRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台平台用户仅读_" + suffix, "AIPLAURO_" + suffix,
                        "AI 平台平台用户查看权限", 132, null));
        roleAppService.assignPermissions(userReadOnlyRoleId,
                new AssignPermissionsCommand(List.of(USER_READ_PERMISSION)));
        Long userReadOnlyUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithUserReadOnly, PASSWORD,
                        "平台用户观测员_" + suffix, null, null, null));
        userAppService.assignRoles(userReadOnlyUserId,
                new AssignRolesCommand(List.of(userReadOnlyRoleId)));

        // 仅 billing:read 单读码（#163）——钉死余额与流水五读口只读放行、不越权写口与其他域
        Long billingReadOnlyRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台余额流水仅读_" + suffix, "AIPLABLRO_" + suffix,
                        "AI 平台余额与流水查看权限", 133, null));
        roleAppService.assignPermissions(billingReadOnlyRoleId,
                new AssignPermissionsCommand(List.of(BILLING_READ_PERMISSION)));
        Long billingReadOnlyUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithBillingReadOnly, PASSWORD,
                        "余额流水观测员_" + suffix, null, null, null));
        userAppService.assignRoles(billingReadOnlyUserId,
                new AssignRolesCommand(List.of(billingReadOnlyRoleId)));

        // 工作台子集读码（#166）：仅 payment:read + contract:read——钉死工作台按调用者读码过滤块
        // （只出对应块；处理中合同/订单块只含合同子块、订单子块缺席；无码来源不被触达）
        Long workbenchSubsetRoleId = roleAppService.create(
                new CreateRoleCommand("AI平台工作台子集读_" + suffix, "AIPLAWBS_" + suffix,
                        "AI 平台工作台待办块子集读权限（付款核验＋合同）", 134, null));
        roleAppService.assignPermissions(workbenchSubsetRoleId,
                new AssignPermissionsCommand(List.of(PAYMENT_READ_PERMISSION, CONTRACT_READ_PERMISSION)));
        Long workbenchSubsetUserId = userAppService.create(
                new CreateAdminUserCommand(usernameWithWorkbenchSubset, PASSWORD,
                        "工作台子集运营_" + suffix, null, null, null));
        userAppService.assignRoles(workbenchSubsetUserId,
                new AssignRolesCommand(List.of(workbenchSubsetRoleId)));

        // 200 用例：aiplatform 下游 mock，证明通路接通（不依赖真实 aiplatform 服务）
        when(aiplatformClient.listOrders(any(), anyInt(), anyInt())).thenReturn(new PageResponse<>(
                List.of(new AiplatformOrderSummaryWireResponse(
                        ORDER_ID, "3829492007654321", "英语学习助手", "1001", 1, "账号", "文野",
                        3, "已支付", 2, "系统", 1999000L, "CNY",
                        LocalDateTime.of(2026, 9, 10, 14, 20, 0),
                        LocalDateTime.of(2026, 9, 11, 9, 0, 0))), 42, 3, 20));
        when(aiplatformClient.getOrder(eq(ORDER_ID))).thenReturn(new AiplatformOrderDetailWireResponse(
                ORDER_ID, "3829492007654321", "英语学习助手", "1001", 1, "账号", "文野",
                2, "已报价", 2, "系统", null, null, 4, 2199000L, "CNY", "含加急费用",  // 新单：只冻结 confirmedVersionNo（#629），双版本引用留作遗留单读值
                "交付清单：管理后台＋小程序（含 5 个核心页面）",
                "验收方式：按 PRD v3 逐项验收",
                "工期口径：4 周（含 1 周联调）",
                List.of(new AiplatformPriceEntryWireResponse(
                        "3829492011111111", 2199000L, "CNY", "含加急费用",
                        "1234567890123456", "报价运营", LocalDateTime.of(2026, 9, 12, 10, 0, 0))),
                "# PRD\n\n做一个英语学习助手……",
                LocalDateTime.of(2026, 9, 10, 14, 20, 0), LocalDateTime.of(2026, 9, 11, 9, 0, 0),
                null, null, null, null, null, null, null, null));
        when(aiplatformClient.downloadSourcePackage(eq(ORDER_ID))).thenReturn(new BinaryResponse(200,
                java.net.http.HttpHeaders.of(Map.of(
                        "Content-Type", List.of("application/gzip"),
                        "Content-Disposition", List.of("attachment; filename=\"" + ORDER_ID + "-source.tar.gz\"")),
                        (a, b) -> true),
                new byte[] {(byte) 0x1f, (byte) 0x8b, 0x08, 0x00, (byte) 0xff, 0x41, 0x00}));
        // 合同域 mock（#104 A1）：清单行（签署进行中——六态代表位）+ 详情三段（全字段/PRD 全文/
        // 留痕一行）——读口两 stub
        when(aiplatformClient.listContracts(any(), anyInt(), anyInt())).thenReturn(new PageResponse<>(
                List.of(new AiplatformContractSummaryWireResponse(
                        CONTRACT_ID, "SG-l5d3vt0h4b", ORDER_ID,
                        PROJECT_ID, "英语学习助手",
                        3, "签署进行中", 1, 128000L, "CNY",
                        LocalDateTime.of(2026, 10, 18, 9, 30, 0))), 6, 3, 20));
        when(aiplatformClient.getContract(eq(CONTRACT_ID))).thenReturn(new AiplatformContractDetailWireResponse(
                PROJECT_ID, "英语学习助手",
                contractWire(3, "签署进行中", true),
                "# PRD v3\n\n已确认版本全文",
                List.of(new AiplatformContractTransitionWireResponse(
                        4, "签署标记", 3, "签署进行中", 3, "签署进行中",
                        "甲方已线下用印", "700100", "运营·小刘",
                        LocalDateTime.of(2026, 10, 20, 10, 0, 0)))));
        when(aiplatformClient.listProjects(any(), anyInt(), anyInt())).thenReturn(new PageResponse<>(List.of(
                new AiplatformProjectSummaryWireResponse(
                        PROJECT_ID, "英语学习助手",
                        "1001", 1, "账号", "文野",
                        1, "官网", 3, "已归档", true,
                        LocalDateTime.of(2026, 8, 1, 9, 0, 0),
                        LocalDateTime.of(2026, 9, 1, 12, 0, 0), true,
                        "http://10001.localhost/", 5, "运行中")), 7, 2, 50));
        when(aiplatformClient.getProject(eq(PROJECT_ID))).thenReturn(
                projectDetailWire(true, "给客户A演示", LocalDateTime.of(2026, 12, 29, 10, 0, 0), true));
        when(aiplatformClient.listProjectKeepRunningActions(eq(PROJECT_ID), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(
                        new AiplatformKeepRunningActionWireResponse(
                                "700202", 2, "关闭", null,
                                "700100", "运营·小刘", LocalDateTime.of(2026, 12, 29, 11, 0, 0)),
                        new AiplatformKeepRunningActionWireResponse(
                                "700201", 1, "打开", "给客户A演示",
                                "700100", "运营·小刘", LocalDateTime.of(2026, 12, 29, 10, 0, 0))), 2, 1, 20));
        when(aiplatformClient.getConversation(eq(PROJECT_ID))).thenReturn(List.of(
                new AiplatformConversationEntryWireResponse(
                        90001L, 1, "用户发言", null, "首页加一个轮播图",
                        null, null, null, null, null, null, false, LocalDateTime.of(2026, 9, 12, 10, 0, 0)),
                new AiplatformConversationEntryWireResponse(
                        90002L, 3, "问答卡", null, null,
                        Map.of("questionId", "q-77"), 1, null, null, null, null, false,
                        LocalDateTime.of(2026, 9, 12, 10, 1, 0)),
                new AiplatformConversationEntryWireResponse(
                        90003L, 5, "收尾卡", "run-abc123", null,
                        null, null, Map.of("runId", "run-abc123", "commitHash", VERSION_HASH), null, null,
                        null, false,
                        LocalDateTime.of(2026, 9, 12, 11, 30, 0)),
                new AiplatformConversationEntryWireResponse(
                        90004L, 8, "失败留账", "run-def456", null,
                        null, null, null, null, null,
                        Map.of("error", "模型响应超时", "durationMs", 183420L,
                                "attempts", List.of(Map.of("attempt", 1, "modelId", "deepseek-v4-flash"))),
                        false,
                        LocalDateTime.of(2026, 9, 12, 12, 30, 0))));
        when(aiplatformClient.getPrd(eq(PROJECT_ID))).thenReturn(new AiplatformPrdWireResponse(
                PROJECT_ID, "# PRD\n\n做一个英语学习助手……", Instant.parse("2026-09-12T08:30:00Z")));
        when(aiplatformClient.listVersions(eq(PROJECT_ID))).thenReturn(List.of(new AiplatformVersionWireResponse(
                VERSION_HASH, "轮播图上线", 2, "run-abc123", null,
                LocalDateTime.of(2026, 9, 12, 11, 30, 0), true, true)));
        when(aiplatformClient.getVersion(eq(PROJECT_ID), eq(VERSION_HASH))).thenReturn(
                new AiplatformVersionDetailWireResponse(
                        VERSION_HASH, "轮播图上线", "run-abc123", null,
                        LocalDateTime.of(2026, 9, 12, 11, 30, 0),
                        null));  // closing 恒 null（版本不挂收尾卡——收尾卡内容在对话史 kind=5 条目）
        // 文件区 mock（issue #71）：文件树 + 文件内容 + 文件包（封存包态——两态文件名由 provider 决定）
        when(aiplatformClient.getProjectFiles(eq(PROJECT_ID))).thenReturn(
                new AiplatformProjectFilesWireResponse(PROJECT_ID, List.of(
                        new AiplatformProjectFilesWireResponse.FileEntry("README.md", 512L),
                        new AiplatformProjectFilesWireResponse.FileEntry(FILE_TREE_PATH, 4096L))));
        when(aiplatformClient.getProjectFileContent(eq(PROJECT_ID), eq(FILE_TREE_PATH)))
                .thenReturn(new AiplatformProjectFileContentWireResponse(
                        FILE_TREE_PATH, "# PRD\n\n做一个英语学习助手……"));
        when(aiplatformClient.downloadProjectFilesPackage(eq(PROJECT_ID))).thenReturn(new BinaryResponse(200,
                java.net.http.HttpHeaders.of(Map.of(
                        "Content-Type", List.of("application/gzip"),
                        "Content-Disposition", List.of("attachment; filename=\"" + PROJECT_ID + "-archive.tar.gz\"")),
                        (a, b) -> true),
                new byte[] {(byte) 0x1f, (byte) 0x8b, 0x08, 0x00, (byte) 0xff, 0x41, 0x00}));
        // 沙箱观测面 mock：漂移行（期望运行而实态无容器）+ 封存态详情（资源观测 + 项目引用）
        when(aiplatformClient.listWorkspaces(any(), anyInt(), anyInt())).thenReturn(new PageResponse<>(List.of(
                new AiplatformWorkspaceSummaryWireResponse(
                        WORKSPACE_ID, "ws-" + WORKSPACE_ID,
                        1, "开发", 2, "就绪", 1, "运行", 3, "无容器",
                        LocalDateTime.of(2026, 9, 14, 22, 10, 0),
                        2147483648L, LocalDateTime.of(2026, 9, 14, 22, 11, 0), null, null, null,
                        new AiplatformWorkspaceSummaryWireResponse.ProjectRef(
                                PROJECT_ID, "英语学习助手", false, true))), 17, 2, 20));
        when(aiplatformClient.getWorkspace(eq(WORKSPACE_ID))).thenReturn(
                workspaceActionReceiptWire(3, "封存", 3, "无容器",
                        "workspace-archives/" + WORKSPACE_ID + ".tar.gz", 89128960L));
        // 四干预动作 mock：回执详情 + 抓取 RequestContext（操作者透传契约证据——issue #66 断言必带）
        Runnable capture = () -> {
            capturedOperatorId.set(RequestContext.getUserId());
            capturedOperatorName.set(RequestContext.getUserName());
        };
        // 订单写路径 mock：四操作回执（用户面同构 OrderResponse）+ 抓取 RequestContext（操作者
        // 透传契约证据——issue #70 断言必带；provider 落痕价目行/订单行；平台 #754 起四写口两头
        // 必填缺任一 400 ORD_048。scope 无留痕仍照抓——证明出站头机制不分写口）
        doAnswer(inv -> {
            capture.run();
            return orderReceiptWire(2, "已报价", null, null, null);
        }).when(aiplatformClient).quoteOrder(eq(ORDER_ID), any(AiplatformOrderQuoteWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return orderReceiptWire(2, "已报价", null, null, null);
        }).when(aiplatformClient).enterOrderScope(eq(ORDER_ID), any(AiplatformOrderScopeWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return orderReceiptWire(5, "已取消", LocalDateTime.of(2026, 9, 16, 15, 0, 0), null, null);
        }).when(aiplatformClient).cancelOrder(eq(ORDER_ID), any(AiplatformOrderCancelWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return orderReceiptWire(4, "已归档", null,
                    LocalDateTime.of(2026, 9, 15, 20, 0, 0), LocalDateTime.of(2026, 9, 16, 9, 30, 0));
        }).when(aiplatformClient).retryArchiveOrder(eq(ORDER_ID));
        // 合同创建重建 mock（#104 A1）：准备中起步回执 + 抓取 RequestContext（provider 合同
        // 动作操作者必填 ORD_035——北向无操作者字段，透传头是唯一正身）
        doAnswer(inv -> {
            capture.run();
            return contractCreateReceiptWire();
        }).when(aiplatformClient).createContractForOrder(eq(ORDER_ID));
        // 六态推进写口 mock（#105 A2）：各动作后回执（advance 签署完成/fail 5/withdraw·void 6/
        // sign 乙方落签/record 版本+1）+ 抓取 RequestContext（六动作均必留痕）
        doAnswer(inv -> {
            capture.run();
            return contractStateReceiptWire(4, "签署完成", true, true, 1);
        }).when(aiplatformClient).advanceContract(eq(CONTRACT_ID), any(AiplatformContractActionWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return contractStateReceiptWire(5, "签署失败或过期", true, false, 1);
        }).when(aiplatformClient).failContract(eq(CONTRACT_ID), any(AiplatformContractActionWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return contractStateReceiptWire(6, "已撤回或作废", false, false, 1);
        }).when(aiplatformClient).withdrawContract(eq(CONTRACT_ID), any(AiplatformContractActionWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return contractStateReceiptWire(6, "已撤回或作废", false, false, 1);
        }).when(aiplatformClient).voidContract(eq(CONTRACT_ID), any(AiplatformContractActionWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return contractStateReceiptWire(3, "签署进行中", true, true, 1);
        }).when(aiplatformClient).signContract(eq(CONTRACT_ID), any(AiplatformContractSignWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return contractRecordReceiptWire();
        }).when(aiplatformClient).recordContract(eq(CONTRACT_ID), any(AiplatformContractRecordWireRequest.class));
        // 付款核验域 mock（#106 A3）：详情读口三段（五节点恰钉五态）+ 三写口回执（录入口待支付
        // 起步/核验口全额转已到账/打回口回待支付）+ 抓取 RequestContext（核验/打回操作者必携——
        // provider ORD_043 拒无名留痕）；凭证内容 BinaryResponse（pdf 真实媒体类型＋attachment 文件名）
        when(aiplatformClient.getPaymentPlan(eq(ORDER_ID))).thenReturn(paymentPlanDetailWire());
        // 待核验付款节点清单（#749，issue #168）：分页信封回显 provider 回报 page/size；两行恰钉
        // 账号单（项目/归属人齐备，ownerKind=1）与访客单（项目缺档/归属账号与显示名 null、ownerKind=2）
        when(aiplatformClient.listPendingPaymentNodes(anyInt(), anyInt())).thenAnswer(inv ->
                new PageResponse<>(List.of(
                        new AiplatformPendingPaymentNodeWireResponse(
                                ORDER_ID, "3829409001234567", "宠物店官网",
                                "1001", "文野", 1, "账号",
                                "SG-l5eq8m2k7c", PAYMENT_NODE_ID, "尾款结算一",
                                585000L, 0L, 585000L, 2,
                                LocalDateTime.of(2026, 10, 16, 15, 10, 0)),
                        new AiplatformPendingPaymentNodeWireResponse(
                                "3829492001234999", "3829409001234999", null,
                                null, null, 2, "访客",
                                "SG-l590hd3t5y", "3829496001000009", "首期开工款",
                                1920000L, 0L, 1920000L, 1,
                                LocalDateTime.of(2026, 10, 17, 9, 0, 0))),
                        2L, inv.getArgument(0), inv.getArgument(1)));
        doAnswer(inv -> {
            capture.run();
            return paymentNodeReceiptWire(1, "待支付", 0L, 1920000L, null, null);
        }).when(aiplatformClient).enterPaymentNodes(eq(ORDER_ID), any(AiplatformPaymentNodesWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return paymentNodeReceiptWire(5, "已到账", 1920000L, 0L,
                    "BANK-20261017-0001", LocalDateTime.of(2026, 10, 17, 10, 0, 0));
        }).when(aiplatformClient).verifyPayment(eq(ORDER_ID), eq(PAYMENT_NODE_ID),
                any(AiplatformPaymentVerifyWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return paymentNodeReceiptWire(1, "待支付", 0L, 1920000L, null, null);
        }).when(aiplatformClient).rejectPayment(eq(ORDER_ID), eq(PAYMENT_NODE_ID),
                any(AiplatformPaymentRejectWireRequest.class));
        when(aiplatformClient.downloadVoucherContent(eq(PAYMENT_VOUCHER_ID))).thenReturn(new BinaryResponse(200,
                java.net.http.HttpHeaders.of(Map.of(
                        "Content-Type", List.of("application/pdf"),
                        "Content-Disposition", List.of("attachment; filename=\"receipt-1.pdf\"")),
                        (a, b) -> true),
                new byte[] {(byte) 0x25, (byte) 0x50, (byte) 0x44, (byte) 0x46,
                        (byte) 0x2d, (byte) 0x31, (byte) 0x2e, (byte) 0x34, (byte) 0xff, 0x00}));
        // 生产承接域 mock（#107 A4）：详情读口＝承接全量面（两态第一实值＋留痕两行——
        // 信息更新/创建〔系统操作者 system〕）+ 更新/推进写口回执（推进口＝两态第二实值
        // 2=生产中）+ 抓取 RequestContext（推进/更新操作者必携——provider PRJ_059 拒无名
        // 留痕）；置位口 void 无回执（信封即回执）
        when(aiplatformClient.getProductionHandoff(eq(PROJECT_ID))).thenReturn(productionHandoffWire());
        doAnswer(inv -> {
            capture.run();
            return productionHandoffWire();
        }).when(aiplatformClient).updateProductionHandoff(eq(PROJECT_ID),
                any(AiplatformProductionUpdateWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return productionAdvanceReceiptWire();
        }).when(aiplatformClient).advanceProductionHandoff(eq(PROJECT_ID),
                any(AiplatformProductionActionWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return null;
        }).when(aiplatformClient).setProductionNeedsUserSupplement(eq(PROJECT_ID),
                any(AiplatformProductionSupplementWireRequest.class));
        // 供应商账号域 mock（#110 B1）：清单/单行读口（掩码形照实——未配置 null/已配置尾 4 位
        // 两面；vendor 归一供应商随行）+ 创建/更新写口回执（掩码＋最近写者）+ 抓取 RequestContext
        //（写操作必留痕——provider PRJ_034 拒无名）；删除口 void；远端清单拉取（对照结构）
        // + 留痕读面（换 key/创建/删除三痕三形）
        when(aiplatformClient.listProviderAccounts()).thenReturn(List.of(
                providerAccountWire("deepseek", "deepseek", "https://api.deepseek.com", null, null, null),
                providerAccountWire(PROVIDER_KEY, "volcengine", "https://ark.cn-beijing.volces.com/api/v3",
                        "****cd12", "700210", "运营·智能体管理员")));
        when(aiplatformClient.getProviderAccount(eq(PROVIDER_KEY))).thenReturn(
                providerAccountWire(PROVIDER_KEY, "volcengine", "https://ark.cn-beijing.volces.com/api/v3",
                        "****cd12", "700210", "运营·智能体管理员"));
        doAnswer(inv -> {
            capture.run();
            return providerAccountWire("moonshot", "moonshot", "https://api.moonshot.cn/v1",
                    "****9f2c", "700210", "运营·智能体管理员");
        }).when(aiplatformClient).createProviderAccount(any(AiplatformProviderAccountCreateWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return providerAccountWire(PROVIDER_KEY, "volcengine", "https://ark.cn-beijing.volces.com/api/v4",
                    "****77e1", "700210", "运营·智能体管理员");
        }).when(aiplatformClient).updateProviderAccount(eq(PROVIDER_KEY),
                any(AiplatformProviderAccountUpdateWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return null;
        }).when(aiplatformClient).deleteProviderAccount(eq(PROVIDER_KEY));
        when(aiplatformClient.pullRemoteModels(eq(PROVIDER_KEY))).thenReturn(remoteCatalogWire());
        when(aiplatformClient.listProviderAccountTraces(eq(PROVIDER_KEY))).thenReturn(List.of(
                providerAccountTraceWire("3900000003333333", "volcengine", "https://ark.cn-beijing.volces.com/api/v3",
                        "****ab12", true, "volcengine", "https://ark.cn-beijing.volces.com/api/v3", "****cd12", true),
                providerAccountTraceWire("3900000002222222", null, null, null, null,
                        "volcengine", "https://ark.cn-beijing.volces.com/api/v3", "****ab12", true),
                providerAccountTraceWire("3900000004444444", "deepseek", "https://api.deepseek.com", null, true,
                        null, null, null, null)));
        // 供应商账号余额提醒域 mock（#151）：刷新清单/告警/设置/留痕读口＋两写口回执（抓取
        // RequestContext——写口操作者必留痕）；threshold 写口含账号行回执
        doAnswer(inv -> {
            capture.run();
            return List.of(
                    providerAccountWire("deepseek", "deepseek", "https://api.deepseek.com", null, null, null),
                    providerAccountWire(PROVIDER_KEY, "volcengine", "https://ark.cn-beijing.volces.com/api/v3",
                            "****cd12", "700210", "运营·智能体管理员"));
        }).when(aiplatformClient).refreshProviderAccountBalances();
        when(aiplatformClient.getProviderAccountBalanceAlerts()).thenReturn(
                new AiplatformProviderAccountBalanceAlertsWireResponse(
                        "ops@example.com",
                        List.of(new AiplatformProviderAccountBalanceAlertsWireResponse.AlertEntryWire(
                                "deepseek", new BigDecimal("42.5"), "CNY", new BigDecimal("100.00"),
                                true, false, LocalDateTime.of(2026, 12, 14, 9, 0, 0)))));
        when(aiplatformClient.getProviderAccountBalanceAlertSettings()).thenReturn(
                new AiplatformProviderAccountBalanceAlertSettingsWireResponse(
                        "ops@example.com", "700210", "运营·余额管理员",
                        LocalDateTime.of(2026, 12, 14, 9, 30, 0)));
        doAnswer(inv -> {
            capture.run();
            return new AiplatformProviderAccountBalanceAlertSettingsWireResponse(
                    "ops@example.com", "700210", "运营·余额管理员",
                    LocalDateTime.of(2026, 12, 14, 9, 30, 0));
        }).when(aiplatformClient).updateProviderAccountBalanceAlertSettings(
                any(AiplatformProviderAccountBalanceAlertSettingsWireRequest.class));
        when(aiplatformClient.listProviderAccountBalanceAlertTraces()).thenReturn(List.of(
                new AiplatformProviderAccountBalanceAlertTraceWireResponse(
                        new BigInteger("700300000000002"), 2, "阈值", "deepseek",
                        "100.00", "80.00", "700210", "运营·余额管理员",
                        LocalDateTime.of(2026, 12, 14, 9, 30, 0)),
                new AiplatformProviderAccountBalanceAlertTraceWireResponse(
                        new BigInteger("700300000000001"), 1, "收件邮箱", null,
                        null, "ops@example.com", "700100", "运营·平台管理员",
                        LocalDateTime.of(2026, 12, 14, 9, 0, 0))));
        doAnswer(inv -> {
            capture.run();
            return providerAccountWire(PROVIDER_KEY, "volcengine", "https://ark.cn-beijing.volces.com/api/v3",
                    "****cd12", "700210", "运营·余额管理员");
        }).when(aiplatformClient).updateProviderAccountBalanceThreshold(eq(PROVIDER_KEY),
                any(AiplatformProviderAccountBalanceThresholdWireRequest.class));
        // 模型配置域 mock（#138）：清单/单行读口（配置行六要素——开发库种子实值）+
        // 创建/更新写口回执（升版后现值＋最近写者）+ 抓取 RequestContext（写操作必留痕——
        // provider PRJ_034 拒无名）；删除口 void；留痕读面（升版/创建/删除三痕三形——
        // 留痕读面不要求行存在）
        when(aiplatformClient.listConfigs()).thenReturn(List.of(
                modelConfigWire("pro", "deepseek-v4-pro", "强模型档"),
                modelConfigWire(CONFIG_KEY, "deepseek-v4-flash-ga-260731", "快模型档")));
        when(aiplatformClient.getConfig(eq(CONFIG_KEY))).thenReturn(
                modelConfigWire(CONFIG_KEY, "deepseek-v4-flash-ga-261031", "快模型档"));
        doAnswer(inv -> {
            capture.run();
            return modelConfigWire("doubao-lite", "doubao-seed-2-1-flash-250615", null);
        }).when(aiplatformClient).createConfig(any(AiplatformModelConfigCreateWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return modelConfigWire(CONFIG_KEY, "deepseek-v4-flash-ga-261031", null);
        }).when(aiplatformClient).updateConfig(eq(CONFIG_KEY), any(AiplatformModelConfigUpdateWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return null;
        }).when(aiplatformClient).deleteConfig(eq(CONFIG_KEY));
        when(aiplatformClient.listConfigTraces(eq(CONFIG_KEY))).thenReturn(List.of(
                modelConfigTraceWire("3910000005555555",
                        "deepseek", "deepseek-v4-flash-ga-260501", "快模型档", true, false,
                        List.of("text"),
                        "deepseek", "deepseek-v4-flash-ga-260731", "快模型档", true, true,
                        List.of("text", "image")),
                modelConfigTraceWire("3910000004444444",
                        null, null, null, null, null, null,
                        "deepseek", "deepseek-v4-flash-ga-260501", "快模型档", true, false,
                        List.of("text")),
                modelConfigTraceWire("3910000007777777",
                        "deepseek", "deepseek-v4-flash-ga-260731", null, true, true,
                        List.of("text", "image"),
                        null, null, null, null, null, null)));
        // 候选队列 mock（#139）：清单读口（三候选按队列序——种子镜像行最近写者 null／主备／停用行）
        // + 增/改/删三写口回执（整队列——增追加队尾 4、改队列序 2 停用、删压实补位）+ 抓取
        // RequestContext（写操作必留痕——provider PRJ_034 拒无名）；留痕读面（旧身份删除痕／
        // 新身份新增痕／启停痕三形——留痕读面不要求配置存在）
        when(aiplatformClient.listConfigCandidates(eq(CONFIG_KEY))).thenReturn(List.of(
                candidateWire(1, "deepseek", "deepseek-flash", true, null, null,
                        LocalDateTime.of(2026, 11, 20, 13, 37, 22)),
                candidateWire(2, "deepseek", "deepseek-v4-flash-ga-261201", true, "700214", "运营·候选队列管理员",
                        LocalDateTime.of(2026, 12, 1, 10, 45, 0)),
                candidateWire(3, "deepseek-2", "deepseek-v4-pro", false, "700214", "运营·候选队列管理员",
                        LocalDateTime.of(2026, 12, 1, 10, 30, 0))));
        doAnswer(inv -> {
            capture.run();
            return List.of(
                    candidateWire(1, "deepseek", "deepseek-flash", true, null, null,
                            LocalDateTime.of(2026, 11, 20, 13, 37, 22)),
                    candidateWire(2, "deepseek", "deepseek-v4-flash-ga-261201", true, "700214", "运营·候选队列管理员",
                            LocalDateTime.of(2026, 12, 1, 10, 45, 0)),
                    candidateWire(3, "deepseek-2", "deepseek-v4-pro", false, "700214", "运营·候选队列管理员",
                            LocalDateTime.of(2026, 12, 1, 10, 30, 0)),
                    candidateWire(4, "deepseek-2", "deepseek-flash", true, "700214", "运营·候选队列管理员",
                            LocalDateTime.of(2026, 12, 1, 11, 0, 0)));
        }).when(aiplatformClient).addConfigCandidate(eq(CONFIG_KEY),
                any(AiplatformModelConfigCandidateCreateWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return List.of(
                    candidateWire(1, "deepseek", "deepseek-flash", true, null, null,
                            LocalDateTime.of(2026, 11, 20, 13, 37, 22)),
                    candidateWire(2, "deepseek", "deepseek-v4-flash-ga-261201", false, "700214", "运营·候选队列管理员",
                            LocalDateTime.of(2026, 12, 1, 11, 5, 0)),
                    candidateWire(3, "deepseek-2", "deepseek-v4-pro", false, "700214", "运营·候选队列管理员",
                            LocalDateTime.of(2026, 12, 1, 10, 30, 0)));
        }).when(aiplatformClient).updateConfigCandidate(eq(CONFIG_KEY), eq(PRIORITY),
                any(AiplatformModelConfigCandidateUpdateWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return List.of(
                    candidateWire(1, "deepseek", "deepseek-flash", true, null, null,
                            LocalDateTime.of(2026, 11, 20, 13, 37, 22)),
                    candidateWire(2, "deepseek-2", "deepseek-v4-pro", false, "700214", "运营·候选队列管理员",
                            LocalDateTime.of(2026, 12, 1, 11, 10, 0)));
        }).when(aiplatformClient).deleteConfigCandidate(eq(CONFIG_KEY), eq(PRIORITY));
        when(aiplatformClient.listConfigCandidateTraces(eq(CONFIG_KEY))).thenReturn(List.of(
                candidateTraceWire("3920000007777777",
                        2, "deepseek", "deepseek-v4-flash-ga-261031", true, null, null, null, null),
                candidateTraceWire("3920000006666666",
                        null, null, null, null, 2, "deepseek", "deepseek-v4-flash-ga-261201", true),
                candidateTraceWire("3920000005555555",
                        3, "deepseek-2", "deepseek-v4-pro", true, 3, "deepseek-2", "deepseek-v4-pro", false)));
        // 能力配置新域 mock（#152，镜像 aiplatform #708）：能力清单/候选队列/留痕读口＋增/改/删
        // 三写口回执（整队列）+ 抓取 RequestContext（写操作必留痕——provider PRJ_034 拒无名）
        when(aiplatformClient.listCapabilityConfigs()).thenReturn(List.of(
                new AiplatformCapabilityConfigWireResponse("web_search", "联网搜索", List.of(
                        capabilityCandidateWire(1, "deepseek", true, null),
                        capabilityCandidateWire(2, "bocha", false, "700220"))),
                new AiplatformCapabilityConfigWireResponse("web_fetch", "网页抓取", List.of(
                        capabilityCandidateWire(1, "bocha", true, "700220")))));
        when(aiplatformClient.listCapabilityCandidates(eq(CAPABILITY_KEY))).thenReturn(List.of(
                capabilityCandidateWire(1, "deepseek", true, null),
                capabilityCandidateWire(2, "bocha", false, "700220")));
        doAnswer(inv -> {
            capture.run();
            return List.of(
                    capabilityCandidateWire(1, "deepseek", true, null),
                    capabilityCandidateWire(2, "bocha", false, "700220"),
                    capabilityCandidateWire(3, "bocha", true, "700220"));
        }).when(aiplatformClient).addCapabilityCandidate(eq(CAPABILITY_KEY),
                any(AiplatformCapabilityCandidateCreateWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return List.of(
                    capabilityCandidateWire(1, "deepseek", true, null),
                    capabilityCandidateWire(2, "bocha", false, "700220"));
        }).when(aiplatformClient).updateCapabilityCandidate(eq(CAPABILITY_KEY), eq(CAPABILITY_PRIORITY),
                any(AiplatformCapabilityCandidateUpdateWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return List.of(capabilityCandidateWire(1, "deepseek", true, null));
        }).when(aiplatformClient).deleteCapabilityCandidate(eq(CAPABILITY_KEY), eq(CAPABILITY_PRIORITY));
        when(aiplatformClient.listCapabilityCandidateTraces(eq(CAPABILITY_KEY))).thenReturn(List.of(
                capabilityTraceWire("3930000003333333",
                        2, "bocha", true, 2, "bocha", false),
                capabilityTraceWire("3930000002222222",
                        null, null, null, 2, "bocha", true),
                capabilityTraceWire("3930000001111111",
                        2, "bocha", false, null, null, null)));
        // 审核记录计数 mock（#157，镜像 aiplatform #715）：weekly-counts 三行（周倒序、同周类型升序；
        // count 为 int64 JSON number，大计数超 int32）
        when(aiplatformClient.getSafetyRecordWeeklyCounts(any(), any(), any())).thenReturn(List.of(
                new AiplatformSafetyRecordWeeklyCountWireResponse(
                        1, LocalDate.parse("2026-12-07"), BigInteger.valueOf(42)),
                new AiplatformSafetyRecordWeeklyCountWireResponse(
                        3, LocalDate.parse("2026-12-07"), BigInteger.valueOf(7)),
                new AiplatformSafetyRecordWeeklyCountWireResponse(
                        2, LocalDate.parse("2026-11-30"), BigInteger.valueOf(5000000000L))));
        // 账户运营 mock（#144）：五写口回执（赠送/手动充值/余额调整三金额类动作回执六件、扣减源调整
        // 不动账后三件 null、参数调整 void）+ 抓取 RequestContext（provider 落 append-only
        // bil_operator_actions 操作者留痕——平台 #754 起两头必填，缺任一 400 BILL_028）
        Runnable captureBilling = () -> {
            capturedBillingOperatorIds.add(RequestContext.getUserId());
            capturedBillingOperatorNames.add(RequestContext.getUserName());
        };
        doAnswer(inv -> {
            captureBilling.run();
            return billingActionWire(1, "赠送", 10000L);
        }).when(aiplatformClient).grant(any(AiplatformBillingGrantWireRequest.class));
        doAnswer(inv -> {
            captureBilling.run();
            return billingActionWire(2, "手动充值", 500000L);
        }).when(aiplatformClient).recordManualTopup(any(AiplatformBillingManualTopupWireRequest.class));
        doAnswer(inv -> {
            captureBilling.run();
            return billingActionWire(3, "余额调整", -500L);
        }).when(aiplatformClient).adjustBalance(any(AiplatformBillingBalanceAdjustWireRequest.class));
        doAnswer(inv -> {
            captureBilling.run();
            return billingActionWire(4, "扣减源调整", null);
        }).when(aiplatformClient).reselectDeductionSource(eq(BILLING_PROJECT_ID),
                any(AiplatformBillingReselectSourceWireRequest.class));
        doAnswer(inv -> {
            captureBilling.run();
            return null;
        }).when(aiplatformClient).adjustParam(eq(BILLING_PARAM_KEY),
                any(AiplatformBillingAdjustParamWireRequest.class));
        // 平台用户域五读口 mock（#162，出站对齐平台 #745/#750/#751）
        when(aiplatformClient.listAccounts(any(), anyInt(), anyInt())).thenReturn(new PageResponse<>(List.of(
                new AiplatformUserSummaryWireResponse(
                        String.valueOf(BILLING_ACCOUNT_ID), "文野",
                        List.of(new AiplatformLoginIdentifierWireResponse(2, "邮箱", "user@example.com"),
                                new AiplatformLoginIdentifierWireResponse(3, "手机号", "13800000000")),
                        "zh", LocalDateTime.of(2026, 12, 1, 10, 0, 0), 20000L, 2L)), 2, 1, 20));
        when(aiplatformClient.getAccount(eq(String.valueOf(BILLING_ACCOUNT_ID))))
                .thenReturn(new AiplatformUserDetailWireResponse(
                        String.valueOf(BILLING_ACCOUNT_ID), "文野",
                        List.of(new AiplatformLoginIdentifierWireResponse(2, "邮箱", "user@example.com")),
                        "zh", LocalDateTime.of(2026, 12, 1, 10, 0, 0), -500L, 3L, 2L, 1L));
        when(aiplatformClient.listProjectsByOwner(eq(String.valueOf(BILLING_ACCOUNT_ID)), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(
                        new AiplatformProjectSummaryWireResponse(
                                PROJECT_ID, "英语学习助手",
                                String.valueOf(BILLING_ACCOUNT_ID), 1, "账号", "文野",
                                1, "官网", 1, "进行中", false,
                                LocalDateTime.of(2026, 9, 10, 14, 20, 0),
                                LocalDateTime.of(2026, 9, 14, 18, 30, 0), true,
                                "http://10001.localhost/", 5, "运行中")), 1, 1, 20));
        when(aiplatformClient.listBillingEntriesByAccount(
                eq(String.valueOf(BILLING_ACCOUNT_ID)), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(
                        new AiplatformBillingEntryWireResponse(
                                "7201", "7101", 1, "入账", 3, "手动充值", 500000L, 500000L, "CNY",
                                String.valueOf(BILLING_ACCOUNT_ID), "文野", null, null, "对公转账手动充值",
                                "7001", "运营·账务", LocalDateTime.of(2026, 12, 5, 10, 0, 0)),
                        new AiplatformBillingEntryWireResponse(
                                "7202", "7101", 2, "扣减", null, null, -3000L, 497000L, "CNY",
                                String.valueOf(BILLING_ACCOUNT_ID), "文野", PROJECT_ID, "英语学习助手",
                                null, null, null, LocalDateTime.of(2026, 12, 6, 10, 0, 0))), 2, 1, 20));
        when(aiplatformClient.listBillingActionsByAccount(
                eq(String.valueOf(BILLING_ACCOUNT_ID)), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(
                        new AiplatformBillingActionRecordWireResponse(
                                "751101", 3, "余额调整", String.valueOf(BILLING_ACCOUNT_ID), "文野",
                                null, null, "7101", -3000L, 20000L, 17000L,
                                Map.of("reason", "平台故障返还"), "7001", "运营·账务",
                                LocalDateTime.of(2026, 12, 5, 10, 0, 0))), 1, 1, 20));
        // 余额与流水域五读口 mock（#163，出站对齐平台 #750/#751）
        when(aiplatformClient.listBillingPools(any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(
                        new AiplatformBillingPoolWireResponse(
                                "7101", 1, "账户池", String.valueOf(BILLING_ACCOUNT_ID), "文野",
                                null, null, -1200L, "CNY"),
                        new AiplatformBillingPoolWireResponse(
                                "7103", 2, "项目池", null, null,
                                String.valueOf(BILLING_PROJECT_ID), "英语学习助手", 4000L, "CNY")),
                        2, 1, 20));
        when(aiplatformClient.listBillingEntries(any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(
                        new AiplatformBillingEntryWireResponse(
                                "7201", "7101", 1, "入账", 3, "手动充值", 500000L, 500000L, "CNY",
                                String.valueOf(BILLING_ACCOUNT_ID), "文野", null, null, "对公转账手动充值",
                                "7001", "运营·账务", LocalDateTime.of(2026, 12, 5, 10, 0, 0)),
                        new AiplatformBillingEntryWireResponse(
                                "7202", "7101", 2, "扣减", null, null, -3000L, 497000L, "CNY",
                                String.valueOf(BILLING_ACCOUNT_ID), "文野",
                                String.valueOf(BILLING_PROJECT_ID), "英语学习助手",
                                null, null, null, LocalDateTime.of(2026, 12, 6, 10, 0, 0))), 2, 1, 20));
        when(aiplatformClient.listBillingActions(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(
                        new AiplatformBillingActionRecordWireResponse(
                                "751101", 3, "余额调整", String.valueOf(BILLING_ACCOUNT_ID), "文野",
                                null, null, "7101", -3000L, 20000L, 17000L,
                                Map.of("reason", "平台故障返还"), "7001", "运营·账务",
                                LocalDateTime.of(2026, 12, 5, 10, 0, 0))), 1, 1, 20));
        when(aiplatformClient.listBillingParams()).thenReturn(List.of(
                new AiplatformBillingParamWireResponse(
                        BILLING_PARAM_KEY, new BigDecimal("1.2500000000"), "7001", "运营·账务",
                        LocalDateTime.of(2026, 12, 5, 10, 0, 0)),
                new AiplatformBillingParamWireResponse(
                        "min_topup_fen", new BigDecimal("100"), null, null,
                        LocalDateTime.of(2026, 12, 1, 9, 0, 0))));
        when(aiplatformClient.getProjectBilling(eq(String.valueOf(BILLING_PROJECT_ID))))
                .thenReturn(new AiplatformProjectBillingWireResponse(
                        String.valueOf(BILLING_PROJECT_ID),
                        new AiplatformProjectBillingWireResponse.Pool("7103", 4000L, "CNY"),
                        1, "账户余额", String.valueOf(BILLING_ACCOUNT_ID), "文野",
                        Instant.parse("2026-12-02T10:00:00Z"),
                        Instant.parse("2026-12-03T09:00:00Z"), true));
        // 飞轮/知识观测三读口 mock（#145）：飞轮三个数（有命中行＋无命中行＋summary 两组）/
        // 命中留痕（命中行＋降级行）/ 向量健康（当次探活可用）
        when(aiplatformClient.getFlywheelStats(any(), anyInt(), anyInt()))
                .thenReturn(new AiplatformFlywheelStatsWireResponse(
                        List.of(
                                new AiplatformFlywheelStatsWireResponse.ProjectRow(
                                        PROJECT_ID, "智慧园区一期", 3, 1, 2,
                                        Instant.parse("2026-11-20T08:30:00Z"), true),
                                new AiplatformFlywheelStatsWireResponse.ProjectRow(
                                        "3829492005555444", "旧商城重构", 0, 0, 0,
                                        null, false)),
                        2, 1, 20,
                        new AiplatformFlywheelStatsWireResponse.Summary(
                                1, 1, 3.0, 1.0, 0.0, 0.0)));
        when(aiplatformClient.listKnowledgeRetrievals(any(), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(
                        new AiplatformKnowledgeRetrievalWireResponse(
                                "3830001111222233", PROJECT_ID, "智慧园区一期",
                                Instant.parse("2026-11-20T08:30:00Z"), false,
                                List.of(new AiplatformKnowledgeRetrievalWireResponse.HitItem(
                                        "CASE", "智慧园区一期", "门禁对接踩坑",
                                        "海康门禁 SDK 回调线程不能直写库……"))),
                        new AiplatformKnowledgeRetrievalWireResponse(
                                "3830001111222200", "3829492005555444", null,
                                Instant.parse("2026-11-19T02:10:00Z"), true,
                                List.of())), 2, 1, 20));
        when(aiplatformClient.getVectorHealth())
                .thenReturn(new AiplatformVectorHealthWireResponse(
                        true, Instant.parse("2026-12-01T03:20:10Z"), 17L));
        // 生成过程统计六读口 mock（#147）：逐场列表（kind=5 全件含 stats 新键＋#677 前老档 null stats）/
        // 按日汇总（正常日＋老档 unknown 桶空费用日）/ 错误类别（两类行＋未归类排前文案）/
        // 耗时结构（四桶＋占比＋命令分布＋交回）/ 分位数（时长对＋两币种）/ 苗头（三信号、todoStuck 分母 0）
        when(aiplatformClient.listRunRecords(any(Long.class), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(
                        new AiplatformRunRecordWireResponse(
                                "6750001", 5, "工作总结",
                                LocalDateTime.of(2026, 12, 8, 16, 40, 12),
                                "natural", true,
                                Map.of("runType", "generate", "platformVersion", "e14b9c02",
                                        "durationMs", 1146000L, "handbacks", 1L,
                                        "errorCategories", Map.of("timeout", 2L))),
                        new AiplatformRunRecordWireResponse(
                                "6740120", 5, "工作总结",
                                LocalDateTime.of(2026, 11, 2, 9, 10, 0),
                                null, null, null)), 2, 1, 20));
        when(aiplatformClient.getRunDailySummary(any(), any(), any(), any()))
                .thenReturn(new AiplatformRunDailySummaryWireResponse(
                        LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 9),
                        List.of(new AiplatformRunDailySummaryWireResponse.DaySummary(
                                        LocalDate.of(2026, 12, 8), 3L,
                                        Map.of("natural", 2L, "platform_interrupted", 1L),
                                        3600000L, Map.of("USD", new BigDecimal("0.012"))),
                                new AiplatformRunDailySummaryWireResponse.DaySummary(
                                        LocalDate.of(2026, 12, 7), 1L,
                                        Map.of("unknown", 1L),
                                        600000L, Map.of()))));
        when(aiplatformClient.getRunErrorSummary(any(), any(), any(), any(), any(), any()))
                .thenReturn(new AiplatformErrorSummaryWireResponse(
                        LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 9),
                        List.of(new AiplatformErrorSummaryWireResponse.CategoryRow(
                                        "timeout", 40L, 2, 29L, 4600000L,
                                        List.of(new AiplatformErrorSummaryWireResponse.ProjectCount(
                                                3829492007654321L, "英语学习助手", 30L))),
                                new AiplatformErrorSummaryWireResponse.CategoryRow(
                                        "file_not_found", 7L, 1, 7L, 0L,
                                        List.of(new AiplatformErrorSummaryWireResponse.ProjectCount(
                                                3829492007654321L, "英语学习助手", 7L)))),
                        List.of(new AiplatformErrorSummaryWireResponse.TopReason(
                                "bash", "command not found", 3L))));
        when(aiplatformClient.getRunTimeBreakdown(any(), any(), any(), any()))
                .thenReturn(new AiplatformTimeBreakdownWireResponse(
                        LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 9),
                        42L, 1500000L, 800000L, 50000L, 15000L, 2365000L,
                        Map.of("modelMs", 0.634, "commandMs", 0.338),
                        Map.of("install", 500000L, "build", 200000L), 17L));
        when(aiplatformClient.getRunDistributions(any(), any(), any(), any()))
                .thenReturn(new AiplatformDistributionWireResponse(
                        LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 9), 42L,
                        new AiplatformDistributionWireResponse.Quantile(1146000L, 2750400L),
                        Map.of("USD", new AiplatformDistributionWireResponse.CostQuantile(
                                12L, new BigDecimal("0.02"), new BigDecimal("0.03")))));
        when(aiplatformClient.getRunSignals(any(), any(), any(), any()))
                .thenReturn(new AiplatformSignalsWireResponse(
                        LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 9),
                        new AiplatformSignalsWireResponse.SignalRate(7L, 42L, 0.17),
                        new AiplatformSignalsWireResponse.SignalRate(2L, 42L, 0.05),
                        new AiplatformSignalsWireResponse.SignalRate(0L, 0L, null)));
        doAnswer(inv -> {
            capture.run();
            return workspaceActionReceiptWire(1, "运行", 1, "运行中", null, null);
        }).when(aiplatformClient).wakeWorkspace(eq(WORKSPACE_ID));
        doAnswer(inv -> {
            capture.run();
            return workspaceActionReceiptWire(2, "休眠", 3, "无容器", null, null);
        }).when(aiplatformClient).hibernateWorkspace(eq(WORKSPACE_ID));
        doAnswer(inv -> {
            capture.run();
            return workspaceActionReceiptWire(1, "运行", 1, "运行中", null, null);
        }).when(aiplatformClient).rebuildWorkspace(eq(WORKSPACE_ID));
        doAnswer(inv -> {
            capture.run();
            return workspaceActionReceiptWire(3, "封存", 3, "无容器",
                    "workspace-archives/" + WORKSPACE_ID + ".tar.gz", 89128960L);
        }).when(aiplatformClient).sealWorkspace(eq(WORKSPACE_ID));
        // 成本四读口 mock：总览（五档总量 + 币种分桶 + 双分解）/ unpriced 警示 / 项目成本清单 / 单项目下钻
        Instant costFrom = Instant.parse(COST_FROM);
        Instant costTo = Instant.parse(COST_TO);
        when(aiplatformClient.getCostOverview(eq(new AiplatformCostWindowWireRequest(costFrom, costTo))))
                .thenReturn(new AiplatformCostOverviewWireResponse(
                        costFrom, costTo,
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
                        List.of(new AiplatformCostOverviewWireResponse.BucketCost(
                                1, "获客成本",
                                new AiplatformTokenUsageWireResponse(5000, 1200, 300, 0, 800),
                                Map.of("CNY", new BigDecimal("12.3456"))))));
        when(aiplatformClient.getUnpricedUsage(eq(new AiplatformCostWindowWireRequest(costFrom, costTo))))
                .thenReturn(new AiplatformUnpricedUsageWireResponse(
                        costFrom, costTo,
                        List.of(new AiplatformUnpricedUsageWireResponse.UnpricedTier(
                                "openai", "gpt-5.2", 1, "输入（缓存未命中）", "token",
                                null, null, BigInteger.valueOf(700)),
                                new AiplatformUnpricedUsageWireResponse.UnpricedTier(
                                        "imgprov", "qwen-image", 6, "按张", "张",
                                        null, null, BigInteger.valueOf(3)))));
        when(aiplatformClient.listProjectCosts(any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(
                new AiplatformProjectCostWireResponse(
                        PROJECT_ID, "英语学习助手",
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
        when(aiplatformClient.getProjectCostDetail(eq(PROJECT_ID),
                eq(new AiplatformCostWindowWireRequest(costFrom, costTo))))
                .thenReturn(new AiplatformProjectCostDetailWireResponse(
                        PROJECT_ID, costFrom, costTo,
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
        // 单价表域 mock：清单（当前行 + 历史行 + 按张档行〔#98 第 6 档〕）/ 改价双行回执（抓取
        // RequestContext——操作者透传契约证据，同沙箱四动作）/ 停用单行回执
        when(aiplatformClient.listPriceEntries(any(), anyInt(), anyInt())).thenReturn(new PageResponse<>(List.of(
                new AiplatformUnitPriceEntryWireResponse(
                        PRICE_ENTRY_ID, "anthropic", "claude-fable-5",
                        1, "输入（缓存未命中）", "token", null, null,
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
                        Instant.parse("2026-01-01T00:00:00Z"), null, null, null)), 12, 2, 20));
        doAnswer(inv -> {
            capture.run();
            return new AiplatformUnitPriceEntryRepriceWireResponse(
                    new AiplatformUnitPriceEntryWireResponse(
                            PRICE_ENTRY_ID, "anthropic", "claude-fable-5",
                            1, "输入（缓存未命中）", "token", null, null,
                            "0.000002", BigInteger.ONE, "USD",
                            Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-09-20T00:00:00Z"),
                            "700160", "运营·单价管理员"),
                    new AiplatformUnitPriceEntryWireResponse(
                            "3830100003333333", "anthropic", "claude-fable-5",
                            1, "输入（缓存未命中）", "token", null, null,
                            "0.0000018", BigInteger.valueOf(1000), "USD",
                            Instant.parse("2026-09-20T00:00:00Z"), null,
                            String.valueOf(priceWriteUserId), priceWriteUserNickname));
        }).when(aiplatformClient).repricePriceEntry(eq(PRICE_ENTRY_ID), any(AiplatformPriceEntryRepriceWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return new AiplatformUnitPriceEntryWireResponse(
                    PRICE_ENTRY_ID, "anthropic", "claude-fable-5",
                    1, "输入（缓存未命中）", "token", null, null,
                    "0.000002", BigInteger.ONE, "USD",
                    Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-09-16T10:30:00Z"),
                    String.valueOf(priceWriteUserId), priceWriteUserNickname);
        }).when(aiplatformClient).deactivatePriceEntry(eq(PRICE_ENTRY_ID));
        // 知识素材域 mock：清单（已治理行 + 未治理行）/ 详情（PRD 全文）/ 三治理动作回执（抓取
        // RequestContext——操作者透传契约证据，provider 缺头必拦 KNW_006，issue #69 断言必带）
        when(aiplatformClient.listMaterials(any(), anyInt(), anyInt())).thenReturn(new PageResponse<>(List.of(
                new AiplatformMaterialSummaryWireResponse(
                        MATERIAL_ID, "PRD", PROJECT_ID, "英语学习助手", "英语学习助手 · PRD",
                        2, "停用", Instant.parse("2026-09-01T08:30:00Z"),
                        String.valueOf(materialWriteUserId), materialWriteUserNickname),
                new AiplatformMaterialSummaryWireResponse(
                        "3840600002222222", "PRD", "3829492005555444", "待办清单应用",
                        "待办清单应用 · PRD", 1, "启用", Instant.parse("2026-08-20T12:00:00Z"),
                        null, null)), 9, 2, 20));
        when(aiplatformClient.getMaterial(eq(MATERIAL_ID))).thenReturn(new AiplatformMaterialDetailWireResponse(
                MATERIAL_ID, "PRD", PROJECT_ID, "英语学习助手", "英语学习助手 · PRD",
                1, "启用", Instant.parse("2026-09-01T08:30:00Z"), null, null,
                "# PRD\n\n做一个英语学习助手……\n\n## 功能范围\n\n1. 单词卡片\n2. 复习计划"));
        doAnswer(inv -> {
            capture.run();
            return new AiplatformMaterialSummaryWireResponse(
                    MATERIAL_ID, "PRD", PROJECT_ID, "英语学习助手", "英语学习助手 · PRD",
                    2, "停用", Instant.parse("2026-09-01T08:30:00Z"),
                    String.valueOf(materialWriteUserId), materialWriteUserNickname);
        }).when(aiplatformClient).disableMaterial(eq(MATERIAL_ID));
        doAnswer(inv -> {
            capture.run();
            return new AiplatformMaterialSummaryWireResponse(
                    MATERIAL_ID, "PRD", PROJECT_ID, "英语学习助手", "英语学习助手 · PRD",
                    1, "启用", Instant.parse("2026-09-01T08:30:00Z"),
                    String.valueOf(materialWriteUserId), materialWriteUserNickname);
        }).when(aiplatformClient).enableMaterial(eq(MATERIAL_ID));
        doAnswer(inv -> {
            capture.run();
            return new AiplatformMaterialSummaryWireResponse(
                    MATERIAL_ID, "PRD", PROJECT_ID, "英语学习助手", "英语学习助手 · PRD",
                    2, "停用", Instant.parse("2026-09-01T08:30:00Z"),
                    String.valueOf(materialWriteUserId), materialWriteUserNickname);
        }).when(aiplatformClient).deleteMaterial(eq(MATERIAL_ID));
        // 技能管理域 mock（issue #80，aiplatform #247 技能线 T1）：清单两行（内置 builtin: 柄 +
        // 安装 TSID 柄——opaque 两形制代表面）/ 详情（frontmatter 自由键值 + 正文全文，审核面）；
        // 使用计数观测面（#93 T2 追平）：内置行恒 null 不适用、安装行实值（已加载过代表面）
        when(aiplatformClient.listSkills()).thenReturn(List.of(
                new AiplatformSkillSummaryWireResponse(
                        BUILTIN_SKILL_HANDLE, "prd-writing", "撰写或修订 PRD 时使用",
                        1, "内置", null, null,
                        1, "启用", null, null, null,
                        null, null),
                new AiplatformSkillSummaryWireResponse(
                        SKILL_ID, "web-research", "联网检索与网页抓取整理",
                        2, "安装", "https://github.com/acme/agent-skills",
                        "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2",
                        2, "停用", "700200", "运营·技能管理员", true,
                        5L, LocalDateTime.of(2026, 9, 20, 10, 0, 0))));
        when(aiplatformClient.getSkill(eq(SKILL_ID))).thenReturn(new AiplatformSkillDetailWireResponse(
                SKILL_ID, "web-research", "联网检索与网页抓取整理",
                2, "安装", "https://github.com/acme/agent-skills",
                "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2",
                1, "启用",
                Map.of("name", "web-research", "description", "联网检索与网页抓取整理", "license", "MIT"),
                "# Web Research\n\n先检索后作答……\n\n## 步骤\n\n1. 拆解问题\n2. 检索来源",
                Map.of("scripts/run-tests.sh", "#!/bin/bash\nset -e\n"),
                "700200", "运营·技能管理员", false,
                5L, LocalDateTime.of(2026, 9, 20, 10, 0, 0)));
        // 技能四写口 mock（issue #81，aiplatform #248 技能线 T2）：安装回执＝本次装入条目清单
        // （裸 List，装者留痕）/ 启停回执＝翻转后清单行 / 卸载回执＝删除前终态——均抓取
        // RequestContext（操作者透传契约证据，provider 缺头必拦 SKL_009，断言必带）
        doAnswer(inv -> {
            capture.run();
            return List.of(
                    skillActionReceiptWire("3852300002222222", 1, "启用"),
                    skillActionReceiptWire("3852300003333333", 1, "启用"));
        }).when(aiplatformClient).installSkills(any(AiplatformSkillInstallWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return skillActionReceiptWire(SKILL_ID, 2, "停用");
        }).when(aiplatformClient).disableSkill(eq(SKILL_ID));
        doAnswer(inv -> {
            capture.run();
            return skillActionReceiptWire(SKILL_ID, 1, "启用");
        }).when(aiplatformClient).enableSkill(eq(SKILL_ID));
        doAnswer(inv -> {
            capture.run();
            // 卸载回执＝删除前终态（启用态行——确认移除了什么）；无行可留不留痕
            return skillActionReceiptWire(SKILL_ID, 1, "启用");
        }).when(aiplatformClient).uninstallSkill(eq(SKILL_ID));
        // 槽位指派两端点 mock（issue #82，aiplatform #249 技能线 T3）：读面/回执同形——
        // {slot, skills[]}（含停用行实态）；PUT 抓取 RequestContext（操作者透传契约证据，
        // provider 整包替换留最近动作者、缺头必拦 SKL_009，断言必带）
        when(aiplatformClient.getSlotAssignments(eq(SLOT_KEY))).thenReturn(slotAssignmentWire());
        doAnswer(inv -> {
            capture.run();
            return slotAssignmentWire();
        }).when(aiplatformClient).assignSlot(eq(SLOT_KEY), any(AiplatformSkillAssignWireRequest.class));
        // 指派双头预检 mock（issue #90，aiplatform #255 技能域第 16 端点）：回执＝两态纪律载体
        // （executed=true＋hints 非空＝发现重叠代表面——首条四字段俱全、次条 null 容差）；预检
        // 显式更新＋留痕读面 mock（issue #83，aiplatform #250 技能线 T4）：更新回执＝
        // from/to 版本＋被移除技能名＋终态行集（远端已前进代表面）；POST 抓取 RequestContext
        // （操作者透传契约证据，provider 显式动作必留痕、缺头必拦 SKL_009，断言必带）
        doAnswer(inv -> {
            capture.run();
            return skillUpdateReceiptWire();
        }).when(aiplatformClient).updateSkills(any(AiplatformSkillUpdateWireRequest.class));
        // 留痕读面：裸 List、append-only 时间倒序（最近先）——版本链衔接（次条 toVersion＝
        // 首条 fromVersion）
        when(aiplatformClient.listSkillUpdateTraces(eq("https://github.com/acme/agent-skills")))
                .thenReturn(List.of(
                        new AiplatformSkillUpdateTraceWireResponse(
                                "https://github.com/acme/agent-skills",
                                "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2",
                                "f6e5d4c3b2a1f6e5d4c3b2a1f6e5d4c3b2a1f6e5",
                                String.valueOf(skillUpdateUserId), skillUpdateUserNickname,
                                LocalDateTime.of(2026, 9, 22, 14, 30, 0)),
                        new AiplatformSkillUpdateTraceWireResponse(
                                "https://github.com/acme/agent-skills",
                                "0f1e2d3c4b5a6978f1e2d3c4b5a6978f1e2d3c4b",
                                "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2",
                                "700100", "运营·平台管理员",
                                LocalDateTime.of(2026, 9, 10, 9, 5, 0))));
        // 智能体配置域 mock（issue #84，aiplatform #251 技能线 T5）：读面＝有覆盖行代表面
        // （生效值≠默认预览、覆盖标记 true×2、开关一开一关、最近写者两肢俱全）；PUT 抓取
        // RequestContext（操作者透传契约证据，provider 配置变更必留痕、缺头必拦 PRJ_034，
        // 断言必带）；留痕读面＝裸 List 时间倒序（首条清空变更 new null、次条首配 old null——
        // 四件对 null 两侧各一面）
        when(aiplatformClient.getAgentConfig(eq(AGENT_KEY))).thenReturn(agentConfigWire(
                "700200", "运营·技能管理员", LocalDateTime.of(2026, 9, 22, 14, 30, 0)));
        doAnswer(inv -> {
            capture.run();
            capturedAgentConfigUpdate.set(inv.getArgument(1));
            return agentConfigWire(
                    String.valueOf(agentConfigUpdateUserId), agentConfigUpdateUserNickname,
                    LocalDateTime.of(2026, 9, 23, 10, 0, 0));
        }).when(aiplatformClient).updateAgentConfig(eq(AGENT_KEY), any(AiplatformAgentConfigUpdateWireRequest.class));
        // 边缘调用点配置 mock（issue #112 B3，aiplatform #366 边缘调用点收编）：读面＝refinement
        // 有覆盖行代表面（生效配置键 pro＝库覆盖、代码缺省预览 flash——AgentEdgePoint 定死，
        // 一次性轻调用不默认占用较重的配置）；PUT 抓取 RequestContext（操作者透传契约证据，
        // provider 配置变更必留痕、缺头必拦 PRJ_034，断言必带）；留痕读面＝裸 List 时间倒序
        // ——快照列与两座同形（边缘行非配置快照件恒缺省态：prompt null、开关 true）
        when(aiplatformClient.getEdgeModelConfig(eq(EDGE_KEY))).thenReturn(edgeModelConfigWire(
                "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 1, 10, 15, 0)));
        doAnswer(inv -> {
            capture.run();
            return edgeModelConfigWire(
                    String.valueOf(agentConfigUpdateUserId), agentConfigUpdateUserNickname,
                    LocalDateTime.of(2026, 11, 3, 9, 40, 0));
        }).when(aiplatformClient).updateEdgeModel(eq(EDGE_KEY), any(AiplatformEdgeModelUpdateWireRequest.class));
        when(aiplatformClient.listEdgeModelTraces(eq(EDGE_KEY))).thenReturn(List.of(
                new AiplatformAgentConfigTraceWireResponse(
                        "3900000003333333",
                        null, "flash", true, true, true,
                        null, null, null,
                        null, "pro", true, true, true,
                        null, null, null,
                        "700210", "运营·智能体管理员",
                        LocalDateTime.of(2026, 11, 1, 10, 15, 0)),
                new AiplatformAgentConfigTraceWireResponse(
                        "3900000003222222",
                        null, null, true, true, true,
                        null, null, null,
                        null, "flash", true, true, true,
                        null, null, null,
                        "700100", "运营·平台管理员",
                        LocalDateTime.of(2026, 10, 22, 16, 40, 0))));
        when(aiplatformClient.listAgentConfigTraces(eq(AGENT_KEY))).thenReturn(List.of(
                new AiplatformAgentConfigTraceWireResponse(
                        "3900000002222222",
                        "首次覆盖 prompt 全文", "pro", true, false, false,
                        300, 240, new BigInteger("400000000"),
                        null, null, true, true, true,
                        null, null, null,
                        String.valueOf(agentConfigUpdateUserId), agentConfigUpdateUserNickname,
                        LocalDateTime.of(2026, 9, 22, 14, 30, 0)),
                new AiplatformAgentConfigTraceWireResponse(
                        "3900000001111111",
                        null, null, true, true, true,
                        null, null, null,
                        "首次覆盖 prompt 全文", "pro", true, false, false,
                        300, 240, new BigInteger("400000000"),
                        "700100", "运营·平台管理员",
                        LocalDateTime.of(2026, 9, 10, 9, 5, 0))));
        // 工具面域 mock（issue #85，aiplatform #252 技能线 T6；#721 两槽位，issue #156）：
        // 清单＝main＋executor 两行代表面（main 槽骨架两件＋增强两件一关一开；executor 槽
        // 生成内核同名增强两件开态——与 main 行开关各自独立，subagent 槽已拆）；
        // 旧路径 PUT 与按槽位 PUT 均抓取 RequestContext（操作者透传契约证据，provider 开关写
        // 必留痕、缺头必拦 PRJ_034，断言必带），回执＝开关后工具行（与清单嵌套行同形）
        when(aiplatformClient.listAgentTools()).thenReturn(List.of(
                new AiplatformAgentToolSlotWireResponse("main", "主智能体", List.of(
                        new AiplatformAgentToolWireResponse("ask_user", "SKELETON", true,
                                "每轮一问的澄清工具（问答挂起的唯一起源——编排链路）"),
                        new AiplatformAgentToolWireResponse("query_project_facts", "SKELETON", true,
                                "查项目事实含系统访问地址（答询查证只读件）"),
                        new AiplatformAgentToolWireResponse("fetch_url", "ENHANCEMENT", false,
                                "读用户贴的 http/https 地址内容（外部资料，取数口安全底线兜底——增强可关）"),
                        new AiplatformAgentToolWireResponse("web_search", "ENHANCEMENT", true,
                                "自主搜索调研补缺口（增强可关——成本与滥用可控）"))),
                new AiplatformAgentToolSlotWireResponse(AGENT_TOOL_SLOT, "run 执行体", List.of(
                        new AiplatformAgentToolWireResponse("fetch_url", "ENHANCEMENT", true,
                                "生成内核读网页（与主智能体同一工具；后台内核行单独开关，缺省开）"),
                        new AiplatformAgentToolWireResponse("web_search", "ENHANCEMENT", true,
                                "生成内核联网搜索（与主智能体同一工具；后台内核行单独开关，缺省开——用量归这一场生成）")))));
        doAnswer(inv -> {
            capture.run();
            return new AiplatformAgentToolWireResponse("web_search", "ENHANCEMENT", false,
                    "生成内核联网搜索（与主智能体同一工具；后台内核行单独开关，缺省开——用量归这一场生成）");
        }).when(aiplatformClient).toggleAgentToolInSlot(
                eq(AGENT_TOOL_SLOT), eq(TOOL_NAME), any(AiplatformAgentToolToggleWireRequest.class));
        // 「数据标注」域 mock（issue #124，aiplatform #464 采集层人审口）：标注队列两行（在途
        // SAFE＋已激活终态——队列缺省含终态行、创建时间倒序）/ 详情＝在途态（payload 一期恒
        // 空面＋findings untyped map 代表面＋终态留痕四 null）；三键抓取 RequestContext（操作者
        // 透传契约证据，provider 标注动作必留痕、缺头必拦 KNW_006，断言必带）——activate/reject
        // 回终态详情（留痕回填）、relabel 回现值详情（新类别直读、不翻终态）；三键回执与详情
        // 同形（来源回溯四件随行带到）
        when(aiplatformClient.listSedimentDrafts(
                any(AiplatformSedimentDraftListWireRequest.class), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(
                        new AiplatformSedimentDraftSummaryWireResponse(
                                SEDIMENT_DRAFT_ID, "CASE", "排课冲突处理案例",
                                "两名教师同时段占用同一教室的冲突调解流程",
                                "refinement", PROJECT_ID, "校园排课系统", "run-7c31ab",
                                "校园排课系统", 3, "a3f9c1d7e5b2",
                                "两位老师同时段排课时要能提示冲突并给出调课建议",
                                "SAFE", 1, "在途", LocalDateTime.of(2026, 11, 10, 9, 15, 30)),
                        new AiplatformSedimentDraftSummaryWireResponse(
                                "3853000002222222", "RULE", "退款审批业务规则",
                                "超过 7 天的退款须二级审批",
                                "main", "3829492005555444", null, "run-9f22e1",
                                null, null, null, null,
                                "CAUTION", 2, "已激活", LocalDateTime.of(2026, 11, 8, 14, 0, 0))),
                        2L, 1, 20));
        when(aiplatformClient.getSedimentDraft(eq(SEDIMENT_DRAFT_ID)))
                .thenReturn(new AiplatformSedimentDraftDetailWireResponse(
                        SEDIMENT_DRAFT_ID, "CASE", "排课冲突处理案例",
                        "两名教师同时段占用同一教室的冲突调解流程",
                        "refinement", PROJECT_ID, "校园排课系统", "run-7c31ab",
                        "校园排课系统", 3, "a3f9c1d7e5b2",
                        "两位老师同时段排课时要能提示冲突并给出调课建议",
                        "SAFE", 1, "在途", LocalDateTime.of(2026, 11, 10, 9, 15, 30),
                        "# 排课冲突处理\n\n当两名教师同时段占用同一教室时……",
                        Map.of(),
                        List.of(Map.of(
                                "patternId", "secret-like-token", "severity", "CAUTION",
                                "category", "security", "file", "CASE.md",
                                "line", 42, "matchText", "sk-***",
                                "description", "疑似密钥形态字符串")),
                        null, null, null, null));
        doAnswer(inv -> {
            capture.run();
            return new AiplatformSedimentDraftDetailWireResponse(
                    SEDIMENT_DRAFT_ID, "CASE", "排课冲突处理案例",
                    "两名教师同时段占用同一教室的冲突调解流程",
                    "refinement", PROJECT_ID, "校园排课系统", "run-7c31ab",
                    "校园排课系统", 3, "a3f9c1d7e5b2",
                    "两位老师同时段排课时要能提示冲突并给出调课建议",
                    "SAFE", 2, "已激活", LocalDateTime.of(2026, 11, 10, 9, 15, 30),
                    "# 排课冲突处理\n\n当两名教师同时段占用同一教室时……",
                    Map.of(), List.of(),
                    String.valueOf(sedimentDraftWriteUserId), sedimentDraftWriteUserNickname,
                    LocalDateTime.of(2026, 11, 12, 10, 0, 0),
                    null);
        }).when(aiplatformClient).activateSedimentDraft(eq(SEDIMENT_DRAFT_ID));
        doAnswer(inv -> {
            capture.run();
            return new AiplatformSedimentDraftDetailWireResponse(
                    SEDIMENT_DRAFT_ID, "CASE", "排课冲突处理案例",
                    "两名教师同时段占用同一教室的冲突调解流程",
                    "refinement", PROJECT_ID, "校园排课系统", "run-7c31ab",
                    "校园排课系统", 3, "a3f9c1d7e5b2",
                    "两位老师同时段排课时要能提示冲突并给出调课建议",
                    "SAFE", 3, "已拒绝", LocalDateTime.of(2026, 11, 10, 9, 15, 30),
                    "# 排课冲突处理\n\n当两名教师同时段占用同一教室时……",
                    Map.of(), List.of(),
                    String.valueOf(sedimentDraftWriteUserId), sedimentDraftWriteUserNickname,
                    LocalDateTime.of(2026, 11, 12, 10, 30, 0),
                    "与已激活知识「排课冲突案例」内容重叠，无增量价值");
        }).when(aiplatformClient).rejectSedimentDraft(
                eq(SEDIMENT_DRAFT_ID), any(AiplatformSedimentDraftRejectWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return new AiplatformSedimentDraftDetailWireResponse(
                    SEDIMENT_DRAFT_ID, "MODULE", "排课冲突处理案例",
                    "两名教师同时段占用同一教室的冲突调解流程",
                    "refinement", PROJECT_ID, "校园排课系统", "run-7c31ab",
                    "校园排课系统", 3, "a3f9c1d7e5b2",
                    "两位老师同时段排课时要能提示冲突并给出调课建议",
                    "SAFE", 1, "在途", LocalDateTime.of(2026, 11, 10, 9, 15, 30),
                    "# 排课冲突处理\n\n当两名教师同时段占用同一教室时……",
                    Map.of(), List.of(),
                    null, null, null, null);
        }).when(aiplatformClient).relabelSedimentDraft(
                eq(SEDIMENT_DRAFT_ID), any(AiplatformSedimentDraftRelabelWireRequest.class));
        // 「资源面」mock（issue #128，aiplatform #489）：大盘读口＝采样帧全量面（主机盘/docker
        // 四类/无主计数/失联计数/sampledAt/最近清扫留痕直读）＋清扫写口回执＝逐项处置报告
        //（SWEPT/SKIPPED 两类原因代表面）＋抓取 RequestContext（操作者透传契约证据——provider
        // 落 append-only 留痕行＋报告 JSON 落档；平台 #755 起两头必填缺任一 400 WSP_020）
        when(aiplatformClient.getResourceOverview()).thenReturn(new AiplatformResourceOverviewWireResponse(
                new AiplatformResourceOverviewWireResponse.HostFace(
                        "/var/lib/docker", 494384795648L, 301989888000L, 192394907648L),
                new AiplatformResourceOverviewWireResponse.DockerFace(
                        12L, 4442639553L, 8L, 2147483648L,
                        9L, 12884901888L, 20L, 3221225472L),
                new AiplatformResourceOverviewWireResponse.OrphanFace(1L, 1L),
                2L,
                LocalDateTime.of(2026, 11, 13, 10, 30, 0),
                new AiplatformResourceOverviewWireResponse.LastSweep(
                        LocalDateTime.of(2026, 11, 13, 9, 0, 0),
                        "700101", "运维·老张", true, 1, 1, 3, 0)));
        doAnswer(inv -> {
            capture.run();
            return new AiplatformResourceSweepWireResponse(
                    LocalDateTime.of(2026, 11, 13, 9, 5, 0),
                    String.valueOf(resourceSweepUserId), resourceSweepUserNickname,
                    true, LocalDateTime.of(2026, 11, 13, 8, 55, 0),
                    1, 0, 2, 0,
                    List.of(
                            new AiplatformResourceSweepWireResponse.SweepItem(
                                    "CONTAINER", "ws-3829492007654321", "SWEPT", null,
                                    LocalDateTime.of(2026, 11, 13, 8, 40, 0)),
                            new AiplatformResourceSweepWireResponse.SweepItem(
                                    "CONTAINER", "ws-730101", "SKIPPED", "REGISTERED", null),
                            new AiplatformResourceSweepWireResponse.SweepItem(
                                    "VOLUME", "vol-ws-3829492007654999", "SKIPPED", "GRACE_WINDOW",
                                    LocalDateTime.of(2026, 11, 13, 9, 1, 0))));
        }).when(aiplatformClient).sweepResources();
        // 「时段规则」mock（issue #130，aiplatform #497）：清单＝现行峰段两行＋历史谷段一行
        // （分页回显 provider 原值）＋开行/改窗/停用回执（改窗 closed/opened 双段、被关行保留
        // 原操作者）＋三写口抓取 RequestContext（操作者透传契约证据——provider 落痕新行/被关行；
        // 平台 #755 起两头必填缺任一 400 METER_023）
        when(aiplatformClient.listTimeBandRules(any(), anyInt(), anyInt())).thenReturn(new PageResponse<>(
                List.of(
                        new AiplatformTimeBandRuleWireResponse(
                                TIME_BAND_RULE_ID, "deepseek", 1, "峰", 31, "周一至周五",
                                60, 240, Instant.parse("2026-08-16T00:00:00Z"), null,
                                "700101", "运维·老张"),
                        new AiplatformTimeBandRuleWireResponse(
                                "3829492007655002", "deepseek", 1, "峰", 31, "周一至周五",
                                360, 600, Instant.parse("2026-08-16T00:00:00Z"), null,
                                "700101", "运维·老张"),
                        new AiplatformTimeBandRuleWireResponse(
                                "3829492007654990", "deepseek", 2, "谷", 31, "周一至周五",
                                1200, 1320, Instant.parse("2026-05-01T00:00:00Z"),
                                Instant.parse("2026-08-16T00:00:00Z"), null, null)),
                3, 1, 20));
        doAnswer(inv -> {
            capture.run();
            return List.of(new AiplatformTimeBandRuleWireResponse(
                    "3829492007655011", "deepseek", 1, "峰", 31, "周一至周五",
                    60, 240, Instant.parse("2026-11-14T00:00:00Z"), null,
                    String.valueOf(timeBandRuleWriteUserId), timeBandRuleWriteUserNickname),
                    new AiplatformTimeBandRuleWireResponse(
                            "3829492007655012", "deepseek", 1, "峰", 31, "周一至周五",
                            360, 600, Instant.parse("2026-11-14T00:00:00Z"), null,
                            String.valueOf(timeBandRuleWriteUserId), timeBandRuleWriteUserNickname));
        }).when(aiplatformClient).openTimeBandRule(any(AiplatformTimeBandRuleOpenWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return new AiplatformTimeBandRuleRewindowWireResponse(
                    List.of(new AiplatformTimeBandRuleWireResponse(
                            TIME_BAND_RULE_ID, "deepseek", 1, "峰", 31, "周一至周五",
                            60, 240, Instant.parse("2026-08-16T00:00:00Z"),
                            Instant.parse("2026-11-14T00:00:00Z"), "700101", "运维·老张")),
                    List.of(new AiplatformTimeBandRuleWireResponse(
                            "3829492007655021", "deepseek", 1, "峰", 31, "周一至周五",
                            90, 270, Instant.parse("2026-11-14T00:00:00Z"), null,
                            String.valueOf(timeBandRuleWriteUserId), timeBandRuleWriteUserNickname)));
        }).when(aiplatformClient).rewindowTimeBandRule(eq(TIME_BAND_RULE_ID),
                any(AiplatformTimeBandRuleRewindowWireRequest.class));
        doAnswer(inv -> {
            capture.run();
            return List.of(new AiplatformTimeBandRuleWireResponse(
                    "3829492007655011", "deepseek", 1, "峰", 31, "周一至周五",
                    60, 240, Instant.parse("2026-11-14T00:00:00Z"),
                    Instant.parse("2026-11-13T10:00:00Z"),
                    String.valueOf(timeBandRuleWriteUserId), timeBandRuleWriteUserNickname));
        }).when(aiplatformClient).deactivateTimeBandRule(eq(TIME_BAND_RULE_ID));
        // 「一键回收」mock（issue #129，aiplatform #490）：项目级回执＝四面全 CLEAN＋runsStopped
        // true＋residueFree true；工作区级回执＝三面全 CLEAN＋项目面 UNTOUCHED＋runsStopped
        // false——均抓取 RequestContext（操作者透传契约证据——provider 落 append-only
        // wsp_reclaim_actions 留痕行；平台 #755 起两头必填缺任一 400 PRJ_114／WSP_020）
        doAnswer(inv -> {
            capture.run();
            return new AiplatformReclaimWireResponse(
                    "PROJECT", PROJECT_ID, WORKSPACE_ID, true,
                    "CLEAN", "CLEAN", "CLEAN", "CLEAN", true,
                    String.valueOf(reclaimUserId), reclaimUserNickname,
                    LocalDateTime.of(2026, 11, 13, 9, 30, 0));
        }).when(aiplatformClient).reclaimProject(eq(PROJECT_ID));
        doAnswer(inv -> {
            capture.run();
            return new AiplatformReclaimWireResponse(
                    "WORKSPACE", PROJECT_ID, WORKSPACE_ID, false,
                    "CLEAN", "CLEAN", "CLEAN", "UNTOUCHED", true,
                    String.valueOf(reclaimUserId), reclaimUserNickname,
                    LocalDateTime.of(2026, 11, 13, 9, 35, 0));
        }).when(aiplatformClient).reclaimWorkspace(eq(WORKSPACE_ID));
        // 「保持运行」开关（#159 镜像 aiplatform #740/#741）：写口回执＝更新后的项目详情 + 抓取
        // RequestContext（操作者头必填，缺头 PRJ_109 拒无名）＋出站命令体快照
        doAnswer(inv -> {
            capture.run();
            capturedKeepRunningCommand.set(inv.getArgument(1));
            return projectDetailWire(true, "给客户A演示",
                    LocalDateTime.of(2026, 12, 29, 10, 0, 0), true);
        }).when(aiplatformClient).setProjectKeepRunning(eq(PROJECT_ID),
                any(AiplatformKeepRunningToggleWireRequest.class));
    }

    /** 项目详情 wire 载荷工厂（#740/#741：保持运行四件参数化；#748 归属人四字段与预览/容器状态三件固定）。 */
    private static AiplatformProjectDetailWireResponse projectDetailWire(
            boolean keepRunning, String keepRunningNote,
            LocalDateTime keepRunningEnabledAt, boolean keepRunningStarting) {
        return new AiplatformProjectDetailWireResponse(
                PROJECT_ID, "英语学习助手",
                "1001", 1, "账号", "文野", "3829492009999999",
                1, "官网", 1, "进行中", false,
                LocalDateTime.of(2026, 9, 10, 14, 20, 0), LocalDateTime.of(2026, 9, 14, 18, 30, 0),
                LocalDateTime.of(2026, 9, 10, 20, 0, 0), LocalDateTime.of(2026, 9, 11, 8, 0, 0),
                new AiplatformOrderBriefWireResponse(ORDER_ID, 2, "已报价"),
                new AiplatformOrderBriefWireResponse("3829492005555444", 4, "已归档"),
                new AiplatformProjectDetailWireResponse.CostSummary(
                        Map.of("CNY", new BigDecimal("12.3456")), true),
                true, keepRunning, keepRunningNote, keepRunningEnabledAt, keepRunningStarting,
                "http://10001.localhost/", 5, "运行中");
    }

    /**
     * 智能体配置读面/写回执共用的 wire 载荷工厂（issue #84，有覆盖行代表面）：生效值＝库覆盖
     * （覆盖标记 true×2、生效值≠默认预览——「现在跑的是覆盖」）、开关一开一关；操作者两肢＋
     * 写入时刻参数化（读面＝既有写者、写回执＝本次写者——provider 落痕口径：值面有动必落痕）。
     */
    private static AiplatformAgentConfigWireResponse agentConfigWire(
            String operatorId, String operatorName, LocalDateTime updatedAt) {
        return new AiplatformAgentConfigWireResponse(
                AGENT_KEY, "主智能体",
                "你是英语学习助手的主智能体：先判意图，再编排执行体。", "pro",
                true, true,
                "你是平台的主智能体……（枚举默认全文）", "flash",
                true, false,
                false,
                300, 240, new BigInteger("400000000"),
                true, true, true,
                0, 180, new BigInteger("500000000"),
                operatorId, operatorName, updatedAt);
    }

    /**
     * 边缘调用点配置读面/写回执共用的 wire 载荷工厂（issue #112 B3，refinement 有覆盖行代表面）：
     * 生效配置键＝库覆盖 pro（覆盖标记 true、生效值≠代码缺省 flash）；操作者两肢＋写入时刻
     * 参数化（读面＝既有写者、写回执＝本次写者——provider 落痕口径：值面有动必落痕）。
     */
    private static AiplatformEdgeModelConfigWireResponse edgeModelConfigWire(
            String operatorId, String operatorName, LocalDateTime updatedAt) {
        return new AiplatformEdgeModelConfigWireResponse(
                EDGE_KEY, "候选经验提炼",
                "pro", true, "flash",
                operatorId, operatorName, updatedAt);
    }

    /**
     * 显式更新回执 wire 载荷工厂（issue #83，远端已前进代表面）：from→to 版本不同＋
     * removedSkillNames 含被移除技能名＋更新后终态行集（两行——同名行原地翻新 id 稳定、
     * 新技能插入启用）。操作者两肢取登录版本治理运营（provider 落痕口径：显式动作必留痕）。
     */
    private AiplatformSkillUpdateWireResponse skillUpdateReceiptWire() {
        return new AiplatformSkillUpdateWireResponse(
                "https://github.com/acme/agent-skills",
                "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2",
                "f6e5d4c3b2a1f6e5d4c3b2a1f6e5d4c3b2a1f6e5",
                List.of("legacy-summary"),
                String.valueOf(skillUpdateUserId), skillUpdateUserNickname,
                List.of(
                        new AiplatformSkillSummaryWireResponse(
                                SKILL_ID, "web-research", "联网检索与网页抓取整理",
                                2, "安装", "https://github.com/acme/agent-skills",
                                "f6e5d4c3b2a1f6e5d4c3b2a1f6e5d4c3b2a1f6e5",
                                1, "启用",
                                String.valueOf(skillUpdateUserId), skillUpdateUserNickname, false,
                                5L, LocalDateTime.of(2026, 9, 20, 10, 0, 0)),
                        new AiplatformSkillSummaryWireResponse(
                                "3852300004444444", "code-review", "代码评审时使用",
                                2, "安装", "https://github.com/acme/agent-skills",
                                "f6e5d4c3b2a1f6e5d4c3b2a1f6e5d4c3b2a1f6e5",
                                1, "启用",
                                String.valueOf(skillUpdateUserId), skillUpdateUserNickname, false,
                                0L, null)));
    }

    /**
     * 四写操作回执共用的 wire 载荷工厂（用户面同构 OrderResponse）：按动作后的终态
     * （status/时点组）参数化，其余字段固定（报价事实 + 单条五字段价目行——回执形状的
     * 代表面；版本引用三肢：新单只冻结 confirmedVersionNo＝4、双版本引用 #335 为 null；
     * 范围文本三段 #336 工作副本现值）。paidAt/cancelledAt/
     * archivedAt 全参数化——各终态只落自己的时点（改价/取消单未支付 paidAt=null，归档单
     * 双时点俱全）。
     */
    private static AiplatformOrderWireResponse orderReceiptWire(
            Integer status, String statusName,
            LocalDateTime cancelledAt, LocalDateTime paidAt, LocalDateTime archivedAt) {
        return new AiplatformOrderWireResponse(
                ORDER_ID, "3829492007654321", status, statusName,
                2, "系统", null, null, 4,
                2199000L, "CNY", "含加急费用",
                "交付清单：管理后台＋小程序（含 5 个核心页面）",
                "验收方式：按 PRD v3 逐项验收",
                "工期口径：4 周（含 1 周联调）",
                LocalDateTime.of(2026, 9, 11, 9, 0, 0),
                List.of(new AiplatformOrderWireResponse.PriceEntry(
                        "3829492011111111", 2199000L, "CNY", "含加急费用",
                        LocalDateTime.of(2026, 9, 12, 10, 0, 0))),
                LocalDateTime.of(2026, 9, 10, 14, 20, 0),
                cancelledAt, paidAt, archivedAt);
    }

    /**
     * 合同域 wire 载荷工厂（详情 contract 段，issue #104）：签署进行中＋甲方已落签——
     * 冻结集取现值（范围快照三段＋金额＋版本引用三肢〔新合同只冻结 confirmedVersionNo＝4、
     * 双版本引用 null〕）＋四个后台录入预览字段已录。
     */
    private static AiplatformContractWireResponse contractWire(Integer status, String statusName,
                                                               boolean partyASigned) {
        return new AiplatformContractWireResponse(
                CONTRACT_ID, "SG-l5d3vt0h4b", ORDER_ID,
                status, statusName, 1, false,
                "语义引力（上海）科技有限公司", "文野",
                "对公官网建设：企业门户＋产品展示", "签约后 3 日内付 50%，验收后付 50%",
                "交付清单：管理后台＋小程序", "验收方式：按 PRD v3 验收", "工期口径：4 周",
                128000L, "CNY", null, null, 4,
                partyASigned, partyASigned ? LocalDateTime.of(2026, 10, 20, 10, 0, 0) : null,
                false, null,
                LocalDateTime.of(2026, 10, 18, 9, 30, 0));
    }

    /**
     * 合同创建重建回执 wire 载荷工厂（issue #104）：准备中起步——冻结集取现值、四个后台
     * 录入预览字段 null 在场（后台尚未录入）、双方签署位未落、version 1、needsUpdate false。
     */
    private static AiplatformContractWireResponse contractCreateReceiptWire() {
        return new AiplatformContractWireResponse(
                "3829493007777777", "SG-l5h6zy2g3x", ORDER_ID,
                1, "准备中", 1, false,
                null, null, null, null,
                "交付清单：管理后台＋小程序", "验收方式：按 PRD v3 验收", "工期口径：4 周",
                128000L, "CNY", null, null, 4,
                false, null, false, null,
                LocalDateTime.of(2026, 10, 23, 9, 0, 0));
    }

    /**
     * 合同六态推进回执 wire 载荷工厂（issue #105 A2）：按动作后状态/双方签署位/版本参数化
     * ——advance 签署完成（双 true）、fail 5（单方已签定格）、withdraw·void 6、sign 签署
     * 进行中（落签方翻 true）。其余字段固定（内容已录面）。
     */
    private static AiplatformContractWireResponse contractStateReceiptWire(
            Integer status, String statusName, boolean partyASigned, boolean partyBSigned, int version) {
        return new AiplatformContractWireResponse(
                CONTRACT_ID, "SG-l5d3vt0h4b", ORDER_ID,
                status, statusName, version, false,
                "语义引力（上海）科技有限公司", "文野",
                "对公官网建设：企业门户＋产品展示", "签约后 3 日内付 50%，验收后付 50%",
                "交付清单：管理后台＋小程序", "验收方式：按 PRD v3 验收", "工期口径：4 周",
                128000L, "CNY", null, null, 4,
                partyASigned, partyASigned ? LocalDateTime.of(2026, 10, 20, 10, 0, 0) : null,
                partyBSigned, partyBSigned ? LocalDateTime.of(2026, 10, 21, 9, 5, 0) : null,
                LocalDateTime.of(2026, 10, 18, 9, 30, 0));
    }

    /**
     * 合同草稿重录回执 wire 载荷工厂（issue #105 A2，provider 测试实值——改价 99000 后重录）：
     * version +1（1→2）＋needsUpdate false（重冻即清零）＋冻结集取现值（amount 翻 99000）＋
     * 预览字段整组录入＋同号重录＋状态不迁移（仍准备中）。
     */
    private static AiplatformContractWireResponse contractRecordReceiptWire() {
        return new AiplatformContractWireResponse(
                "3829493006666666", "SG-l5f2xq9wn1", ORDER_ID,
                1, "准备中", 2, false,
                "张三", "语义引力科技有限公司",
                "管理后台＋小程序", "开工款 50%，验收 50%",
                "交付清单：管理后台＋小程序", "验收方式：按 PRD v3 验收", "工期口径：4 周",
                99000L, "CNY", null, null, 4,
                false, null, false, null,
                LocalDateTime.of(2026, 10, 22, 9, 0, 0));
    }

    /**
     * 付款核验域详情 wire 工厂（#106 A3）：三段——plan（<strong>五节点恰钉五态</strong>，
     * 占比现算 50/20/10/15/5）＋trails 留痕一行（到账核验）＋history 历史一行
     * （对照 provider {@code PaymentPlanAppServiceTest} 实值口径）。
     */
    private static AiplatformPaymentPlanDetailWireResponse paymentPlanDetailWire() {
        return new AiplatformPaymentPlanDetailWireResponse(
                "3829409001234567", "宠物店官网", "1001", "文野", 1, "账号",
                new AiplatformPaymentPlanWireResponse(
                        "3829495000000001", ORDER_ID, "3829493005555555", "SG-l5eq8m2k7c",
                        3900000L, 195000L, LocalDateTime.of(2026, 10, 20, 9, 0, 0),
                        List.of(
                                new AiplatformPaymentNodeWireResponse(
                                        "3829496001000001", 1, "首期开工款", 1950000L, 50,
                                        1, "待支付", "SG-l5eq8m2k7c-K1", true,
                                        1, "线下转账", null, 0L, 1950000L, null, List.of()),
                                new AiplatformPaymentNodeWireResponse(
                                        "3829496001000002", 2, "中期验收款", 780000L, 20,
                                        2, "支付处理中", "SG-l5eq8m2k7c-K2", false,
                                        1, "线下转账", null, 0L, 780000L, null, List.of()),
                                new AiplatformPaymentNodeWireResponse(
                                        "3829496001000003", 3, "增项补差款", 390000L, 10,
                                        3, "支付失败或关闭", "SG-l5eq8m2k7c-K3", false,
                                        1, "线下转账", null, 0L, 390000L, null, List.of()),
                                new AiplatformPaymentNodeWireResponse(
                                        PAYMENT_NODE_ID, 4, "尾款结算一", 585000L, 15,
                                        4, "线下转账待核验", "SG-l5eq8m2k7c-K4", false,
                                        1, "线下转账", null, 0L, 585000L, null,
                                        List.of(new AiplatformPaymentVoucherWireResponse(
                                                PAYMENT_VOUCHER_ID, PAYMENT_NODE_ID,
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

    /**
     * 生产承接 wire 载荷工厂（#107 A4）：承接全量面——两态第一实值（1=待安排生产）＋
     * 留痕两行（新→旧：信息更新〔action=3，from=to 在场快照，操作者＝装配运营〕/
     * 创建〔action=1，系统触发建档——操作者＝system/开工判定，provider
     * {@code BackofficeProductionControllerTest} 实值口径〕）。
     */
    private static AiplatformProductionHandoffWireResponse productionHandoffWire() {
        return new AiplatformProductionHandoffWireResponse(
                "3829410000000001", PROJECT_ID, ORDER_ID, "英语学习助手",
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

    /**
     * 生产承接推进回执的 wire 载荷工厂（#107 A4）：两态第二实值（2=生产中）——唯一边
     * 走完的承接现值（信息段全 null 如实透传）。
     */
    private static AiplatformProductionHandoffWireResponse productionAdvanceReceiptWire() {
        return new AiplatformProductionHandoffWireResponse(
                "3829410000000001", PROJECT_ID, ORDER_ID, null,
                2, "生产中", null, null, null, null,
                LocalDateTime.of(2026, 10, 17, 10, 0, 0), List.of());
    }

    /**
     * 供应商账号行的 wire 载荷工厂（#110 B1）：读面/创建/更新回执共形——按参数化出
     * 归一供应商 vendor（#142）＋掩码两面（apiKeyMasked null＝未配置〔种子 deepseek 形〕/
     * 尾 4 位〔已配置〕）＋最近写者两肢（null＝种子写入）；enabled 恒 true（原生 boolean 在场）。
     */
    private static AiplatformProviderAccountWireResponse providerAccountWire(
            String providerKey, String vendor, String baseUrl, String apiKeyMasked,
            String operatorId, String operatorName) {
        return new AiplatformProviderAccountWireResponse(
                providerKey, vendor, baseUrl, apiKeyMasked, true,
                operatorId, operatorName, LocalDateTime.of(2026, 11, 2, 15, 20, 0),
                true, new BigDecimal("100.00"), new BigDecimal("42.5"), "CNY", true, true, false,
                LocalDateTime.of(2026, 11, 2, 15, 20, 0));
    }

    /**
     * 供应商账号留痕行的 wire 载荷工厂（#110 B1）：按 old/new 四件对参数化——换 key 痕
     * （两侧掩码各一面）/创建痕（old 四件 null）/删除痕（new 四件 null）三形；vendor
     * 新旧值两肢随参数出（#142）。
     */
    private static AiplatformProviderAccountTraceWireResponse providerAccountTraceWire(
            String id, String oldVendor, String oldBaseUrl, String oldApiKeyMasked, Boolean oldEnabled,
            String newVendor, String newBaseUrl, String newApiKeyMasked, Boolean newEnabled) {
        return new AiplatformProviderAccountTraceWireResponse(
                id, oldVendor, oldBaseUrl, oldApiKeyMasked, oldEnabled,
                newVendor, newBaseUrl, newApiKeyMasked, newEnabled,
                "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 2, 15, 20, 0));
    }

    /**
     * 远端模型清单拉取的 wire 载荷工厂（#110 B1）：对照结构代表面——已入库三条
     * （trackedConfigKeys 非空，真实配对 flash/pro/doubao-flagship）＋建议入库一条（空）
     * ＋下架一条（status=Shutdown 如实转述、未入库）＋过时配置一行（staleConfigs——实际
     * 模型名不在远端清单，对照语义的定义判据）。
     */
    private static AiplatformRemoteModelCatalogWireResponse remoteCatalogWire() {
        return new AiplatformRemoteModelCatalogWireResponse(
                PROVIDER_KEY, LocalDateTime.of(2026, 11, 3, 9, 0, 0),
                List.of(
                        new AiplatformRemoteModelCatalogWireResponse.RemoteModelEntryWireResponse(
                                "deepseek-v4-flash-ga-260731", "DeepSeek V4 Flash",
                                null, "LLM", List.of("text", "image"), List.of("flash")),
                        new AiplatformRemoteModelCatalogWireResponse.RemoteModelEntryWireResponse(
                                "deepseek-v4-pro-ga-260813", "DeepSeek V4 Pro",
                                null, "LLM", List.of("text"), List.of("pro")),
                        new AiplatformRemoteModelCatalogWireResponse.RemoteModelEntryWireResponse(
                                "doubao-seed-2-1-flash-250615", "Doubao Seed 2.1 Flash",
                                null, "LLM", List.of(), List.of()),
                        new AiplatformRemoteModelCatalogWireResponse.RemoteModelEntryWireResponse(
                                "doubao-seed-2-1-pro-260915", "Doubao Seed 2.1 Pro",
                                null, "LLM", List.of("text", "image"), List.of("doubao-flagship")),
                        new AiplatformRemoteModelCatalogWireResponse.RemoteModelEntryWireResponse(
                                "doubao-seed-1-6-250615", "Doubao Seed 1.6",
                                "Shutdown", "LLM", List.of(), List.of())),
                List.of(new AiplatformRemoteModelCatalogWireResponse.StaleConfigWireResponse(
                        "deepseek-v3", "deepseek-v3-0324", "DeepSeek V3（退场版）", false)));
    }

    /**
     * 模型配置行的 wire 载荷工厂（#138）：读面/创建/更新回执共形——按参数出配置行六要素
     * 中三变元（语义键/实际模型名/显示名），所属通道恒 deepseek、enabled 恒 true、
     * thinkingEnabled 恒 true（原生 boolean 在场——开思考代表面）＋最近写者两肢。
     */
    private static AiplatformModelConfigWireResponse modelConfigWire(
            String configKey, String modelName, String displayName) {
        return new AiplatformModelConfigWireResponse(
                configKey, "deepseek", modelName, displayName, true, true,
                List.of("text", "image"),
                "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 2, 15, 20, 0));
    }

    /**
     * 模型配置留痕行的 wire 载荷工厂（#138）：按 old/new 五件对参数化——升模型版本痕
     * （modelName 两侧异值，可同时开思考）/创建痕（old 五件 null）/删除痕（new 五件 null）三形。
     */
    private static AiplatformModelConfigTraceWireResponse modelConfigTraceWire(
            String id, String oldProviderKey, String oldModelName, String oldDisplayName,
            Boolean oldEnabled, Boolean oldThinkingEnabled, List<String> oldInputModalities,
            String newProviderKey, String newModelName, String newDisplayName,
            Boolean newEnabled, Boolean newThinkingEnabled, List<String> newInputModalities) {
        return new AiplatformModelConfigTraceWireResponse(
                id, oldProviderKey, oldModelName, oldDisplayName, oldEnabled, oldThinkingEnabled,
                oldInputModalities,
                newProviderKey, newModelName, newDisplayName, newEnabled, newThinkingEnabled,
                newInputModalities,
                "700210", "运营·智能体管理员", LocalDateTime.of(2026, 11, 2, 15, 20, 0));
    }

    /**
     * 候选行的 wire 载荷工厂（#139）：按队列序/通道/实际模型名/行级启停/最近写者/时刻参数化
     * ——种子镜像行（写者两肢 null）、主备、停用行三形。
     */
    private static AiplatformModelConfigCandidateWireResponse candidateWire(
            int priority, String providerKey, String modelName, boolean enabled,
            String operatorId, String operatorName, LocalDateTime updatedAt) {
        return new AiplatformModelConfigCandidateWireResponse(
                priority, providerKey, modelName, enabled, operatorId, operatorName, updatedAt);
    }

    /**
     * 候选留痕行的 wire 载荷工厂（#139）：按 old/new 四件对参数化——删除痕（new 四件 null）/
     * 新增痕（old 四件 null）/启停痕（同身份 priority 同值 enabled 翻转）三形；写者恒运维代表面。
     */
    /**
     * 能力候选行的 wire 载荷工厂（#152）：按队列序/供应商账号键/行级启停/最近写者参数化——
     * 种子写入写者两肢 null、运营写入（700220 能力配置管理员）两面。
     */
    private static AiplatformCapabilityCandidateWireResponse capabilityCandidateWire(
            int priority, String providerKey, boolean enabled, String operatorId) {
        return new AiplatformCapabilityCandidateWireResponse(
                priority, providerKey, providerKey,
                "https://api." + providerKey + ".com",
                "****ab12", enabled, operatorId,
                operatorId == null ? null : "运营·能力配置管理员",
                LocalDateTime.of(2026, 12, 14, 9, 0, 0));
    }

    /**
     * 能力候选留痕行的 wire 载荷工厂（#152）：按 old/new 三件对参数化——新增痕（old 三件 null）/
     * 删除痕（new 三件 null）/启停痕（同身份 priority 同值 enabled 翻转）。
     */
    private static AiplatformCapabilityCandidateTraceWireResponse capabilityTraceWire(
            String id, Integer oldPriority, String oldProviderKey, Boolean oldEnabled,
            Integer newPriority, String newProviderKey, Boolean newEnabled) {
        return new AiplatformCapabilityCandidateTraceWireResponse(
                id, oldPriority, oldProviderKey, oldEnabled,
                newPriority, newProviderKey, newEnabled,
                "700220", "运营·能力配置管理员", LocalDateTime.of(2026, 12, 14, 9, 0, 0));
    }

    private static AiplatformModelConfigCandidateTraceWireResponse candidateTraceWire(
            String id, Integer oldPriority, String oldProviderKey, String oldModelName, Boolean oldEnabled,
            Integer newPriority, String newProviderKey, String newModelName, Boolean newEnabled) {
        return new AiplatformModelConfigCandidateTraceWireResponse(
                id, oldPriority, oldProviderKey, oldModelName, oldEnabled,
                newPriority, newProviderKey, newModelName, newEnabled,
                "700214", "运营·候选队列管理员", LocalDateTime.of(2026, 12, 1, 10, 45, 0));
    }

    /**
     * 账户运营动作回执的 wire 载荷工厂（#144）：按动作种类参数化——金额类动作（赠送/手动充值/余额
     * 调整）带流水/池/余额三个行标识，扣减源调整不动账（balanceAfter 传 null＝后三件全 null）。
     */
    private static AiplatformBillingActionWireResponse billingActionWire(
            int actionType, String actionTypeName, Long balanceAfter) {
        return new AiplatformBillingActionWireResponse(
                3869300001111111L, actionType, actionTypeName,
                balanceAfter == null ? null : 3869300002222222L,
                balanceAfter == null ? null : 3869300003333333L,
                balanceAfter);
    }

    /**
     * 付款核验写口回执共用的 wire 载荷工厂（单节点）：按动作后状态参数化——录入口/打回口＝
     * 1 待支付起步、核验口＝5 已到账（receivedAt＝实到时间、渠道流水号落值）。
     */
    private static AiplatformPaymentPlanWireResponse paymentNodeReceiptWire(
            Integer status, String statusName, Long settled, Long remaining,
            String channelRefNo, LocalDateTime receivedAt) {
        return new AiplatformPaymentPlanWireResponse(
                "3829495000000001", ORDER_ID, "3829493005555555", "SG-l5eq8m2k7c",
                1920000L, settled, LocalDateTime.of(2026, 10, 20, 9, 0, 0),
                List.of(new AiplatformPaymentNodeWireResponse(
                        PAYMENT_NODE_ID, 1, "首期开工款", 1920000L, 100,
                        status, statusName, "SG-l5eq8m2k7c-K1", true,
                        1, "线下转账", channelRefNo, settled, remaining, receivedAt,
                        List.of(new AiplatformPaymentVoucherWireResponse(
                                PAYMENT_VOUCHER_ID, PAYMENT_NODE_ID,
                                "receipt-1.pdf", "application/pdf", 102400L,
                                LocalDateTime.of(2026, 10, 16, 15, 0, 0))))));
    }

    /**
     * 技能写口回执共用的 wire 载荷工厂（清单行单行）：按动作后的状态（启停＝翻转后、卸载＝删除
     * 前终态）参数化，操作者两肢＝登录治理运营（provider 落痕口径——安装＝装者、启停＝最近动作者）；
     * 新版标记 null＝未检查过（装时快照刚落，provider 恒 null 如实出 JSON null）。
     */
    private AiplatformSkillSummaryWireResponse skillActionReceiptWire(String id, Integer status, String statusName) {
        return new AiplatformSkillSummaryWireResponse(
                id, "web-research", "联网检索与网页抓取整理",
                2, "安装", "https://github.com/acme/agent-skills",
                "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2",
                status, statusName,
                String.valueOf(skillWriteUserId), skillWriteUserNickname, null,
                5L, LocalDateTime.of(2026, 9, 20, 10, 0, 0));
    }

    /**
     * 槽位指派读面/回执共用的 wire 载荷工厂（issue #82）：{@code {slot, skills[]}}——指派行集
     * 与清单行共形且含停用行（「指派了但已停用」实态的代表面：次行停用态）。操作者两肢取
     * 装配运营（provider 落痕口径：整包替换留最近动作者）。
     */
    private AiplatformSlotAssignmentWireResponse slotAssignmentWire() {
        return new AiplatformSlotAssignmentWireResponse(SLOT_KEY, List.of(
                new AiplatformSkillSummaryWireResponse(
                        SKILL_ID, "web-research", "联网检索与网页抓取整理",
                        2, "安装", "https://github.com/acme/agent-skills",
                        "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2",
                        1, "启用",
                        String.valueOf(skillAssignUserId), skillAssignUserNickname, false,
                        5L, LocalDateTime.of(2026, 9, 20, 10, 0, 0)),
                new AiplatformSkillSummaryWireResponse(
                        "3852300003333333", "prd-writing", "撰写或修订 PRD 时使用",
                        2, "安装", "https://github.com/acme/agent-skills",
                        "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2",
                        2, "停用",
                        String.valueOf(skillAssignUserId), skillAssignUserNickname, null,
                        0L, null)));
    }

    /**
     * 四动作回执/详情共用的 wire 载荷工厂：按动作后的新事实（期望态/实态/封存包元数据）参数化，
     * 其余字段固定（资源观测一行 + 项目引用——详情全量形状的代表面）。
     */
    private static AiplatformWorkspaceDetailWireResponse workspaceActionReceiptWire(
            Integer desiredState, String desiredStateName,
            Integer containerState, String containerStateName,
            String archivePath, Long archiveSizeBytes) {
        return new AiplatformWorkspaceDetailWireResponse(
                WORKSPACE_ID, "ws-" + WORKSPACE_ID, "net-" + WORKSPACE_ID,
                1, "开发", 2, "就绪", null,
                desiredState, desiredStateName, containerState, containerStateName,
                LocalDateTime.of(2026, 9, 16, 9, 0, 0), 1073741824L,
                LocalDateTime.of(2026, 9, 16, 9, 1, 0),
                null,
                archivePath == null ? null : LocalDateTime.of(2026, 9, 16, 9, 0, 0),
                archivePath, archiveSizeBytes,
                LocalDateTime.of(2026, 9, 8, 10, 0, 0), LocalDateTime.of(2026, 9, 16, 9, 0, 0),
                List.of(new AiplatformWorkspaceDetailWireResponse.MiddlewareResourceObservation(
                        1, "mw-" + WORKSPACE_ID + "-pg",
                        "postgresql://semgravio:secret@mw-" + WORKSPACE_ID + "-pg:5432/semgravio")),
                new AiplatformWorkspaceSummaryWireResponse.ProjectRef(PROJECT_ID, "英语学习助手", false, true));
    }

    // ========== 订单（admin:aiplatform:order:read）· 权限三态 + 北向出口形状 ==========

    @Test
    @DisplayName("非超管且拥有 admin:aiplatform:order:read → 清单 200，分页回显 provider 值、归属人四字段、金额 Long（分）")
    void given_nonSuperAdminWithOrderRead_when_listOrders_then_200AndPageShapeMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);
        // 五维过滤（#755 平台最终契约：删 externalId、增 ownerAccountId/keyword）+ 分页 1-based 直传（page=3 无 ±1）
        ResponseEntity<String> response = getWithToken(
                ORDERS_ENDPOINT + "?status=1,5&ownerAccountId=1001&keyword=learn&page=3&size=20", token);
        // 北向 query → wire 过滤逐字段映射（externalId 已删——即使传入也不进 wire）
        ArgumentCaptor<AiplatformOrderListWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformOrderListWireRequest.class);
        verify(aiplatformClient).listOrders(wireCaptor.capture(), eq(3), eq(20));
        AiplatformOrderListWireRequest filter = wireCaptor.getValue();
        assertThat(filter.status()).containsExactly(1, 5);
        assertThat(filter.ownerAccountId()).isEqualTo("1001");
        assertThat(filter.orderId()).isNull();
        assertThat(filter.keyword()).isEqualTo("learn");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // PageResponse 形状：items/total/page/size，回显 provider 回报值（page=3——1-based 原值）
        assertThat(data.path("total").asLong()).isEqualTo(42L);
        assertThat(data.path("page").asInt()).isEqualTo(3);
        assertThat(data.path("size").asInt()).isEqualTo(20);
        JsonNode row = data.path("items").get(0);
        assertThat(row.path("id").asText()).isEqualTo(ORDER_ID);
        // 归属人四字段（#755 平台最终契约，issue #165）：ownerExternalId 已删
        assertThat(row.path("ownerExternalId").isMissingNode()).isTrue();
        assertThat(row.path("ownerAccountId").asText()).isEqualTo("1001");
        assertThat(row.path("ownerKind").asInt()).isEqualTo(1);
        assertThat(row.path("ownerKindName").asText()).isEqualTo("账号");
        assertThat(row.path("ownerDisplayName").asText()).isEqualTo("文野");
        assertThat(row.path("status").asInt()).isEqualTo(3);
        assertThat(row.path("statusName").asText()).isEqualTo("已支付");
        // 交付物类型字段对（#96；#611 收窄为系统单值）：北向出 JSON number（Integer code 非 Long
        // ——ToStringSerializer 只覆盖包装 Long）+ 中文名随行（前端直读 *Name，ADR-0009）
        assertThat(row.path("deliverableType").asInt()).isEqualTo(2);
        assertThat(row.path("deliverableTypeName").asText()).isEqualTo("系统");
        // 清单行不带版本引用（#660 第 2 节④：confirmedVersionNo 只在详情与写回执上）——字段不在场
        assertThat(row.path("confirmedVersionNo").isMissingNode()).isTrue();
        assertThat(row.path("amount").asLong()).isEqualTo(1999000L);
        assertThat(row.path("currency").asText()).isEqualTo("CNY");
        assertThat(row.path("createdAt").asText()).isEqualTo("2026-09-10T14:20:00");
    }

    @Test
    @DisplayName("非超管且拥有 order:read → 详情 200，价目历史嵌套行带操作者留痕")
    void given_nonSuperAdminWithOrderRead_when_getDetail_then_200AndPriceEntriesNested() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(ORDER_DETAIL_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.path("id").asText()).isEqualTo(ORDER_ID);
        // 归属人四字段（#755 平台最终契约，issue #165）：ownerExternalId 已删
        assertThat(data.path("ownerExternalId").isMissingNode()).isTrue();
        assertThat(data.path("ownerAccountId").asText()).isEqualTo("1001");
        assertThat(data.path("ownerKind").asInt()).isEqualTo(1);
        assertThat(data.path("ownerKindName").asText()).isEqualTo("账号");
        assertThat(data.path("ownerDisplayName").asText()).isEqualTo("文野");
        assertThat(data.path("status").asInt()).isEqualTo(2);
        assertThat(data.path("statusName").asText()).isEqualTo("已报价");
        // 交付物类型字段对（#96；#611 收窄为系统单值）：详情基本信息 tag 数据面
        assertThat(data.path("deliverableType").asInt()).isEqualTo(2);
        assertThat(data.path("deliverableTypeName").asText()).isEqualTo("系统");
        // 版本引用三肢（#629）：新单只带 confirmedVersionNo，双版本引用出 JSON null 在场
        // （全局 Jackson 含 null——断言 isNull 而非缺省，存量遗留单读值同位照读）
        assertThat(data.path("confirmedVersionNo").asInt()).isEqualTo(4);
        assertThat(data.path("prdVersionNo").isNull()).isTrue();
        assertThat(data.path("demoVersionNo").isNull()).isTrue();
        assertThat(data.path("amount").asLong()).isEqualTo(2199000L);
        assertThat(data.path("note").asText()).isEqualTo("含加急费用");
        // 范围文本三段（#108：provider #336 scope 工作副本现值——scope 录入端点的读面）
        assertThat(data.path("scopeDeliverables").asText())
                .isEqualTo("交付清单：管理后台＋小程序（含 5 个核心页面）");
        assertThat(data.path("scopeAcceptance").asText()).isEqualTo("验收方式：按 PRD v3 逐项验收");
        assertThat(data.path("scopeTimeline").asText()).isEqualTo("工期口径：4 周（含 1 周联调）");
        assertThat(data.path("prdSnapshot").asText()).startsWith("# PRD");
        JsonNode entry = data.path("priceEntries").get(0);
        assertThat(entry.path("amount").asLong()).isEqualTo(2199000L);
        assertThat(entry.path("operatorId").asText()).isEqualTo("1234567890123456");
        assertThat(entry.path("operatorName").asText()).isEqualTo("报价运营");
        // 未支付/未取消的 NULL 字段如实出 JSON null（全局 Jackson 含 null）
        assertThat(data.path("paidAt").isNull()).isTrue();
        assertThat(data.path("cancelReason").isNull()).isTrue();
    }

    @Test
    @DisplayName("非超管且拥有 order:read → 源码包 200，gzip 字节 + provider 响应头透传（无信封）")
    void given_nonSuperAdminWithOrderRead_when_downloadSourcePackage_then_200BinaryWithProviderHeaders() {
        String token = login(usernameWithReadPermission);
        ResponseEntity<byte[]> response = getBinaryWithToken(SOURCE_PACKAGE_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // 无 ApiResponse 信封：body 即 tar.gz 字节流（含非法 UTF-8 字节，逐位透传）
        assertThat(response.getBody())
                .containsExactly((byte) 0x1f, (byte) 0x8b, 0x08, 0x00, (byte) 0xff, 0x41, 0x00);
        // Content-Type / Content-Disposition 取 provider 原值（attachment 文件名透传）
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_TYPE)).isEqualTo("application/gzip");
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION))
                .isEqualTo("attachment; filename=\"" + ORDER_ID + "-source.tar.gz\"");
    }

    @Test
    @DisplayName("非超管且缺少权限 → 订单三端点 403（独立权限码 order:read）")
    void given_nonSuperAdminWithoutPermission_when_orderEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(ORDERS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(ORDER_DETAIL_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(SOURCE_PACKAGE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问订单清单/源码包返回 401")
    void given_unauthenticated_when_orderEndpoints_then_401() {
        assertThat(getWithToken(ORDERS_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(SOURCE_PACKAGE_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("订单详情下游 ORD_001 → 北向 HTTP 404 + 信封 code=5001 + message 原文（不映射）")
    void given_ord001FromDownstream_when_getDetail_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.getOrder(eq("3829499999999999"))).thenThrow(
                AiplatformUpstreamException.from(
                        new OpenApiClientException(404, "{\"code\":5001,\"message\":\"订单不存在\",\"data\":null}")));

        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(
                "/api/admin/aiplatform/orders/3829499999999999", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(5001);
        assertThat(root.path("message").asText()).isEqualTo("订单不存在");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 订单写操作（quote/scope/cancel/retry-archive 四独立写码）· 权限三态 + 操作者身份透传 ==========

    @Test
    @DisplayName("非超管且拥有四写码 → 报价/范围录入/取消/重试归档 200，回执=用户面 OrderResponse 且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithFourWriteCodes_when_orderActions_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithOrderWrite);

        // 报价（本例＝改价：已报价态重复提交）：回执现值取最新价目行 + append-only 价目历史
        // （五字段，无操作者留痕——查全量留痕转后台详情读口）
        ResponseEntity<String> quote = postWithToken(QUOTE_ENDPOINT, QUOTE_BODY, token);
        assertThat(quote.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode quoted = objectMapper.readTree(quote.getBody()).path("data");
        assertThat(quoted.path("id").asText()).isEqualTo(ORDER_ID);
        assertThat(quoted.path("status").asInt()).isEqualTo(2);
        assertThat(quoted.path("statusName").asText()).isEqualTo("已报价");
        // 交付物类型字段对（#96；#611 收窄为系统单值）：写回执同步镜像（用户面 OrderResponse 已配对）
        assertThat(quoted.path("deliverableType").asInt()).isEqualTo(2);
        assertThat(quoted.path("deliverableTypeName").asText()).isEqualTo("系统");
        // 版本引用三肢（#335 双版本＋#629 confirmedVersionNo）：新单只带 confirmedVersionNo、
        // 双版本引用出 JSON null 在场；scope 三段（#336 工作副本现值）
        assertThat(quoted.path("confirmedVersionNo").asInt()).isEqualTo(4);
        assertThat(quoted.path("prdVersionNo").isNull()).isTrue();
        assertThat(quoted.path("demoVersionNo").isNull()).isTrue();
        assertThat(quoted.path("scopeDeliverables").asText())
                .isEqualTo("交付清单：管理后台＋小程序（含 5 个核心页面）");
        assertThat(quoted.path("scopeTimeline").asText()).isEqualTo("工期口径：4 周（含 1 周联调）");
        assertThat(quoted.path("amount").asLong()).isEqualTo(2199000L);
        assertThat(quoted.path("note").asText()).isEqualTo("含加急费用");
        assertThat(quoted.path("quotedAt").asText()).isEqualTo("2026-09-11T09:00:00");
        JsonNode entry = quoted.path("priceEntries").get(0);
        assertThat(entry.path("amount").asLong()).isEqualTo(2199000L);
        assertThat(entry.path("createdAt").asText()).isEqualTo("2026-09-12T10:00:00");
        // 用户面回执无操作者留痕两肢——字段不存在（isMissingNode），区别于后台详情价目行
        assertThat(entry.path("operatorId").isMissingNode()).isTrue();

        // 范围录入（#108）：scope 三段＝刚录入的工作副本现值（整组替换后全量回显）、
        // 版本引用照携、报价事实不动
        ResponseEntity<String> scope = postWithToken(SCOPE_ENDPOINT, SCOPE_BODY, token);
        assertThat(scope.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode scoped = objectMapper.readTree(scope.getBody()).path("data");
        assertThat(scoped.path("status").asInt()).isEqualTo(2);
        assertThat(scoped.path("scopeDeliverables").asText())
                .isEqualTo("交付清单：管理后台＋小程序（含 5 个核心页面）");
        assertThat(scoped.path("scopeAcceptance").asText()).isEqualTo("验收方式：按 PRD v3 逐项验收");
        assertThat(scoped.path("scopeTimeline").asText()).isEqualTo("工期口径：4 周（含 1 周联调）");
        assertThat(scoped.path("confirmedVersionNo").asInt()).isEqualTo(4);
        assertThat(scoped.path("amount").asLong()).isEqualTo(2199000L);

        // 取消：已取消终态（cancelledAt 落定，报价事实保留）
        ResponseEntity<String> cancel = postWithToken(CANCEL_ENDPOINT, CANCEL_BODY, token);
        assertThat(cancel.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode cancelled = objectMapper.readTree(cancel.getBody()).path("data");
        assertThat(cancelled.path("status").asInt()).isEqualTo(5);
        assertThat(cancelled.path("statusName").asText()).isEqualTo("已取消");
        assertThat(cancelled.path("cancelledAt").asText()).isEqualTo("2026-09-16T15:00:00");

        // 重试归档：已归档终态（paidAt/archivedAt 双时点）
        ResponseEntity<String> retryArchive = postWithToken(RETRY_ARCHIVE_ENDPOINT, token);
        assertThat(retryArchive.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode archived = objectMapper.readTree(retryArchive.getBody()).path("data");
        assertThat(archived.path("status").asInt()).isEqualTo(4);
        assertThat(archived.path("paidAt").asText()).isEqualTo("2026-09-15T20:00:00");
        assertThat(archived.path("archivedAt").asText()).isEqualTo("2026-09-16T09:30:00");
        // 四写口回执共用同一响应记录：confirmedVersionNo 在四个回执上同形在场（动作不动冻结事实）
        assertThat(cancelled.path("confirmedVersionNo").asInt()).isEqualTo(4);
        assertThat(archived.path("confirmedVersionNo").asInt()).isEqualTo(4);

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头，issue #70 断言必带；provider 落痕价目行/订单行）：
        // == 登录交易监管运营的 id/昵称
        assertThat(capturedOperatorId.get()).isEqualTo(orderWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(orderWriteUserNickname);
    }

    @Test
    @DisplayName("仅有 order:read（无写码）→ 四写操作 403（read ≠ 四写码）")
    void given_nonSuperAdminWithReadOnly_when_orderWriteActions_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(postWithToken(QUOTE_ENDPOINT, QUOTE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(SCOPE_ENDPOINT, SCOPE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(CANCEL_ENDPOINT, CANCEL_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(RETRY_ARCHIVE_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("仅有 order:write（无读码）→ 报价/范围录入/取消/重试归档 200，清单读面 403（读写分权）")
    void given_nonSuperAdminWithWriteOnly_when_orderActions_then_allFour200AndRead403() {
        String token = login(usernameWithQuoteOnly);
        assertThat(postWithToken(QUOTE_ENDPOINT, QUOTE_BODY, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(SCOPE_ENDPOINT, SCOPE_BODY, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(CANCEL_ENDPOINT, CANCEL_BODY, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(RETRY_ARCHIVE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(ORDERS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且缺少权限 → 订单四写端点 403")
    void given_nonSuperAdminWithoutPermission_when_orderWriteEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(postWithToken(QUOTE_ENDPOINT, QUOTE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(SCOPE_ENDPOINT, SCOPE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(CANCEL_ENDPOINT, CANCEL_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(RETRY_ARCHIVE_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问订单四写端点返回 401")
    void given_unauthenticated_when_orderWriteEndpoints_then_401() {
        assertThat(postWithToken(QUOTE_ENDPOINT, QUOTE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(SCOPE_ENDPOINT, SCOPE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(CANCEL_ENDPOINT, CANCEL_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(RETRY_ARCHIVE_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("取消下游 ORD_005（已支付拒取消）→ 北向 HTTP 409 + 信封 code=5005 + message 原文（不映射）")
    void given_ord005FromDownstream_when_cancel_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.cancelOrder(eq(ORDER_ID), any(AiplatformOrderCancelWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":5005,\"message\":\"订单已支付或已终结，无法取消\",\"data\":null}")));

        String token = login(usernameWithOrderWrite);
        ResponseEntity<String> response = postWithToken(CANCEL_ENDPOINT, CANCEL_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 5005（ORD_005＝域码 5×1000＋5），而非映射后的 409——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(5005);
        assertThat(root.path("message").asText()).isEqualTo("订单已支付或已终结，无法取消");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("取消下游 ORD_047（合同已签署完成，取消门收窄）→ 北向 HTTP 409 + 信封 code=5047 + message 原文（不映射）")
    void given_ord047FromDownstream_when_cancel_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.cancelOrder(eq(ORDER_ID), any(AiplatformOrderCancelWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":5047,\"message\":\"合同已签署完成，订单无法取消；需求变化请在对话区沟通\",\"data\":null}")));

        String token = login(usernameWithOrderWrite);
        ResponseEntity<String> response = postWithToken(CANCEL_ENDPOINT, CANCEL_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 取消门收窄（#338 镜像，#108 文档化）：未支付但最近合同已签署完成即拒（ORD_047＝域码
        // 5×1000＋47）——需求变化走对话区变更沟通；BFF 不复算签署完成判定，信封原样北向
        assertThat(root.path("code").asInt()).isEqualTo(5047);
        assertThat(root.path("message").asText())
                .isEqualTo("合同已签署完成，订单无法取消；需求变化请在对话区沟通");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("重试归档下游 PRJ_013（项目已归档，跨域码）→ 北向 HTTP 409 + 信封 code=4013 + message 原文（不映射）")
    void given_prj013FromDownstream_when_retryArchive_then_crossDomainCodePassedThrough() throws Exception {
        when(aiplatformClient.retryArchiveOrder(eq(ORDER_ID))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":4013,\"message\":\"项目已归档（归档是单向终点）\",\"data\":null}")));

        String token = login(usernameWithOrderWrite);
        ResponseEntity<String> response = postWithToken(RETRY_ARCHIVE_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 跨域码透传（issue #70）：PRJ_013 来自项目域（域码 4×1000＋13），经订单域端点原样抵达北向
        assertThat(root.path("code").asInt()).isEqualTo(4013);
        assertThat(root.path("message").asText()).isEqualTo("项目已归档（归档是单向终点）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 项目（admin:aiplatform:project:read）· 权限三态 + 北向出口形状 ==========

    @Test
    @DisplayName("非超管且拥有 admin:aiplatform:project:read → 清单 200，分页回显 provider 值、status 单选、归属人四字段＋预览/容器状态")
    void given_nonSuperAdminWithProjectRead_when_listProjects_then_200AndPageShapeMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);
        // 多维过滤（status 三档单选 + ownerAccountId + keyword + containerStatus）+ 分页 1-based 直传
        ResponseEntity<String> response = getWithToken(
                PROJECTS_ENDPOINT + "?status=3&ownerAccountId=1001&keyword=%E5%AD%A6%E4%B9%A0&containerStatus=5&page=2&size=50",
                token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // PageResponse 形状：items/total/page/size，回显 provider 回报值（page=2——1-based 原值）
        assertThat(data.path("total").asLong()).isEqualTo(7L);
        assertThat(data.path("page").asInt()).isEqualTo(2);
        assertThat(data.path("size").asInt()).isEqualTo(50);
        JsonNode row = data.path("items").get(0);
        // 归档行照读：type/status Integer + *Name、archived 原始事实位
        assertThat(row.path("id").asText()).isEqualTo(PROJECT_ID);
        assertThat(row.path("type").asInt()).isEqualTo(1);
        assertThat(row.path("typeName").asText()).isEqualTo("官网");
        assertThat(row.path("status").asInt()).isEqualTo(3);
        assertThat(row.path("statusName").asText()).isEqualTo("已归档");
        assertThat(row.path("archived").asBoolean()).isTrue();
        // 归属人四字段（#748，issue #164）：ownerExternalId 已删，改 ownerAccountId＋ownerKind＋ownerKindName＋ownerDisplayName
        assertThat(row.path("ownerExternalId").isMissingNode()).isTrue();
        assertThat(row.path("ownerAccountId").asText()).isEqualTo("1001");
        assertThat(row.path("ownerKind").asInt()).isEqualTo(1);
        assertThat(row.path("ownerKindName").asText()).isEqualTo("账号");
        assertThat(row.path("ownerDisplayName").asText()).isEqualTo("文野");
        // 保持运行开关（#740，issue #159）：清单行带 keepRunning
        assertThat(row.path("keepRunning").asBoolean()).isTrue();
        // 预览链接（纯计算不探测不唤醒）＋容器状态六档三件（#747）
        assertThat(row.path("previewUrl").asText()).isEqualTo("http://10001.localhost/");
        assertThat(row.path("containerStatus").asInt()).isEqualTo(5);
        assertThat(row.path("containerStatusName").asText()).isEqualTo("运行中");
    }

    @Test
    @DisplayName("非超管且拥有 project:read → 详情 200，订单引用 + 成本指针嵌套镜像 provider")
    void given_nonSuperAdminWithProjectRead_when_getDetail_then_200WithOrderRefsAndCostSummary() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(PROJECT_DETAIL_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.path("id").asText()).isEqualTo(PROJECT_ID);
        assertThat(data.path("workspaceId").asText()).isEqualTo("3829492009999999");
        assertThat(data.path("status").asInt()).isEqualTo(1);
        assertThat(data.path("statusName").asText()).isEqualTo("进行中");
        // 归属人四字段（#748，issue #164）
        assertThat(data.path("ownerAccountId").asText()).isEqualTo("1001");
        assertThat(data.path("ownerKind").asInt()).isEqualTo(1);
        assertThat(data.path("ownerKindName").asText()).isEqualTo("账号");
        assertThat(data.path("ownerDisplayName").asText()).isEqualTo("文野");
        assertThat(data.path("ownerExternalId").isMissingNode()).isTrue();
        // 订单引用：activeOrder（未终结已报价——有值即冻结迭代）+ latestOrder（最近一张已归档）
        assertThat(data.path("activeOrder").path("id").asText()).isEqualTo(ORDER_ID);
        assertThat(data.path("activeOrder").path("status").asInt()).isEqualTo(2);
        assertThat(data.path("activeOrder").path("statusName").asText()).isEqualTo("已报价");
        assertThat(data.path("latestOrder").path("statusName").asText()).isEqualTo("已归档");
        // 成本指针：cost 按币种（JSON 数字）+ unpriced 标记
        assertThat(data.path("costSummary").path("cost").path("CNY").asDouble()).isEqualTo(12.3456);
        assertThat(data.path("costSummary").path("unpriced").asBoolean()).isTrue();
        // 保持运行四件（#740/#741，issue #159）：开关态＋备注＋打开时间＋唤醒在途标记
        assertThat(data.path("keepRunning").asBoolean()).isTrue();
        assertThat(data.path("keepRunningNote").asText()).isEqualTo("给客户A演示");
        assertThat(data.path("keepRunningEnabledAt").asText()).isEqualTo("2026-12-29T10:00:00");
        assertThat(data.path("keepRunningStarting").asBoolean()).isTrue();
        // 预览链接与容器状态三件（#747，issue #164）
        assertThat(data.path("previewUrl").asText()).isEqualTo("http://10001.localhost/");
        assertThat(data.path("containerStatus").asInt()).isEqualTo(5);
        assertThat(data.path("containerStatusName").asText()).isEqualTo("运行中");
    }

    @Test
    @DisplayName("非超管且拥有 project:read → 对话史/PRD/版本 200，kind+kindName 随行、载荷原样")
    void given_nonSuperAdminWithProjectRead_when_deepRead_then_200AndPayloadsMirrored() throws Exception {
        String token = login(usernameWithReadPermission);

        // 对话史：kind Integer code + kindName 中文名随行（aiplatform#186 已落——provider 出口提供）
        ResponseEntity<String> conversation = getWithToken(CONVERSATION_ENDPOINT, token);
        assertThat(conversation.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode entries = objectMapper.readTree(conversation.getBody()).path("data");
        assertThat(entries.size()).isEqualTo(4);
        assertThat(entries.get(0).path("kind").asInt()).isEqualTo(1);
        assertThat(entries.get(0).path("kindName").asText()).isEqualTo("用户发言");
        assertThat(entries.get(2).path("closing").path("commitHash").asText()).isEqualTo(VERSION_HASH);
        // questionOrdinal 北向形状（#140 对接 aiplatform #660 第 2 节①）：问答卡实值序号随行、
        // 其余 kind 出 JSON null（全局 Jackson 含 null——断言 isNull 而非缺省，不臆造 0/默认值）；
        // sessionSource/sessionSourceName 会话来源对随设计线退役已删——字段不在场（非 null 值位）
        assertThat(entries.get(0).path("questionOrdinal").isNull()).isTrue();
        assertThat(entries.get(1).path("questionOrdinal").asInt()).isEqualTo(1);
        assertThat(entries.get(2).path("questionOrdinal").isNull()).isTrue();
        assertThat(entries.get(0).path("sessionSource").isMissingNode()).isTrue();
        assertThat(entries.get(0).path("sessionSourceName").isMissingNode()).isTrue();
        assertThat(entries.get(1).path("sessionSource").isMissingNode()).isTrue();
        assertThat(entries.get(2).path("sessionSource").isMissingNode()).isTrue();
        // failure 北向形状（#146 终检补镜，provider #418）：kind=8 失败留账携带载荷原样、
        // 其余 kind 出 JSON null（与 questionOrdinal 同口径——显式 null 照透不臆造）
        assertThat(entries.get(0).path("failure").isNull()).isTrue();
        assertThat(entries.get(3).path("kind").asInt()).isEqualTo(8);
        assertThat(entries.get(3).path("kindName").asText()).isEqualTo("失败留账");
        assertThat(entries.get(3).path("failure").path("error").asText()).isEqualTo("模型响应超时");
        assertThat(entries.get(3).path("failure").path("attempts").get(0).path("modelId").asText())
                .isEqualTo("deepseek-v4-flash");

        // PRD：markdown 正文 + updatedAt（Instant，ISO-8601 UTC 带 Z）
        ResponseEntity<String> prd = getWithToken(PRD_ENDPOINT, token);
        assertThat(prd.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode prdData = objectMapper.readTree(prd.getBody()).path("data");
        assertThat(prdData.path("content").asText()).startsWith("# PRD");
        assertThat(prdData.path("updatedAt").asText()).isEqualTo("2026-09-12T08:30:00Z");

        // 版本列表（新→旧）+ 版本详情（ref＝hex 40 位，closing 恒 null）
        ResponseEntity<String> versions = getWithToken(VERSIONS_ENDPOINT, token);
        assertThat(versions.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(objectMapper.readTree(versions.getBody()).path("data").size()).isEqualTo(1);
        JsonNode versionRow = objectMapper.readTree(versions.getBody()).path("data").get(0);
        assertThat(versionRow.path("commitHash").asText()).isEqualTo(VERSION_HASH);
        // 三个标记字段北向形状：versionNo 出 JSON number（Integer 非 Long）、current/confirmed
        // 出 JSON boolean
        assertThat(versionRow.path("versionNo").isInt()).isTrue();
        assertThat(versionRow.path("versionNo").asInt()).isEqualTo(2);
        assertThat(versionRow.path("current").isBoolean()).isTrue();
        assertThat(versionRow.path("current").asBoolean()).isTrue();
        assertThat(versionRow.path("confirmed").asBoolean()).isTrue();
        ResponseEntity<String> versionDetail = getWithToken(VERSION_DETAIL_ENDPOINT, token);
        assertThat(versionDetail.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode versionData = objectMapper.readTree(versionDetail.getBody()).path("data");
        assertThat(versionData.path("commitHash").asText()).isEqualTo(VERSION_HASH);
        // closing 恒 null（版本不挂收尾卡）——字段在场出 JSON null
        assertThat(versionData.path("closing").isNull()).isTrue();
    }

    @Test
    @DisplayName("非超管且缺少权限 → 项目十端点 403（独立权限码 project:read，深读三组、文件区与保持运行操作记录同码）")
    void given_nonSuperAdminWithoutPermission_when_projectEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(PROJECTS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PROJECT_DETAIL_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PROJECT_KEEP_RUNNING_ACTIONS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(CONVERSATION_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PRD_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(VERSIONS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(VERSION_DETAIL_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(FILES_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(FILE_CONTENT_ENDPOINT + "?path=" + FILE_TREE_PATH, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(FILES_PACKAGE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问项目十端点返回 401")
    void given_unauthenticated_when_projectEndpoints_then_401() {
        assertThat(getWithToken(PROJECTS_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(PROJECT_DETAIL_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(PROJECT_KEEP_RUNNING_ACTIONS_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(CONVERSATION_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(PRD_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(VERSIONS_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(VERSION_DETAIL_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(FILES_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(FILE_CONTENT_ENDPOINT + "?path=" + FILE_TREE_PATH, null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(FILES_PACKAGE_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("非超管且拥有 project:read → 保持运行操作记录 200（分页新在前，action/actionName 成对），畸形 id PRJ_001 透传")
    void given_nonSuperAdminWithProjectRead_when_listKeepRunningActions_then_200AndPrj001PassedThrough()
            throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(PROJECT_KEEP_RUNNING_ACTIONS_ENDPOINT + "?page=1&size=20", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.path("total").asLong()).isEqualTo(2L);
        assertThat(data.path("page").asInt()).isEqualTo(1);
        assertThat(data.path("size").asInt()).isEqualTo(20);
        assertThat(data.path("items").size()).isEqualTo(2);
        JsonNode closed = data.path("items").get(0);
        assertThat(closed.path("id").asText()).isEqualTo("700202");
        assertThat(closed.path("action").asInt()).isEqualTo(2);
        assertThat(closed.path("actionName").asText()).isEqualTo("关闭");
        assertThat(closed.path("note").isNull()).isTrue();
        assertThat(closed.path("operatorId").asText()).isEqualTo("700100");
        assertThat(closed.path("operatorName").asText()).isEqualTo("运营·小刘");
        assertThat(closed.path("actedAt").asText()).isEqualTo("2026-12-29T11:00:00");
        JsonNode opened = data.path("items").get(1);
        assertThat(opened.path("action").asInt()).isEqualTo(1);
        assertThat(opened.path("actionName").asText()).isEqualTo("打开");
        assertThat(opened.path("note").asText()).isEqualTo("给客户A演示");

        // 不存在/畸形 id 404 PRJ_001 原样透传
        when(aiplatformClient.listProjectKeepRunningActions(eq("not-a-number"), anyInt(), anyInt()))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":4001,\"message\":\"项目不存在\",\"data\":null}")));
        ResponseEntity<String> notFound = getWithToken(
                PROJECTS_ENDPOINT + "/not-a-number/keep-running-actions", token);
        assertThat(notFound.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(notFound.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(4001);
        assertThat(root.path("message").asText()).isEqualTo("项目不存在");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("项目详情下游 PRJ_001 → 北向 HTTP 404 + 信封 code=4001 + message 原文（不映射）")
    void given_prj001FromDownstream_when_getProjectDetail_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.getProject(eq("3829499999999999"))).thenThrow(
                AiplatformUpstreamException.from(
                        new OpenApiClientException(404, "{\"code\":4001,\"message\":\"项目不存在\",\"data\":null}")));

        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(PROJECTS_ENDPOINT + "/3829499999999999", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 4001（PRJ_001），而非映射后的 404——前端比对 aiplatform 业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(4001);
        assertThat(root.path("message").asText()).isEqualTo("项目不存在");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("非超管且拥有 project:read → 文件树/文件内容 200，[{path,size}] 与 {path,content} 镜像 provider")
    void given_nonSuperAdminWithProjectRead_when_fileArea_then_200AndTreeAndContentMirrored() throws Exception {
        String token = login(usernameWithReadPermission);

        // 文件树：交付文件视图 [{path, size}]（size 出 JSON string——全局 Long→ToStringSerializer）
        ResponseEntity<String> files = getWithToken(FILES_ENDPOINT, token);
        assertThat(files.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode filesData = objectMapper.readTree(files.getBody()).path("data");
        assertThat(filesData.path("projectId").asText()).isEqualTo(PROJECT_ID);
        assertThat(filesData.path("files").size()).isEqualTo(2);
        assertThat(filesData.path("files").get(0).path("path").asText()).isEqualTo("README.md");
        assertThat(filesData.path("files").get(0).path("size").asLong()).isEqualTo(512L);
        assertThat(filesData.path("files").get(1).path("path").asText()).isEqualTo(FILE_TREE_PATH);
        assertThat(filesData.path("files").get(1).path("size").asLong()).isEqualTo(4096L);

        // 文件内容（点看）：path 原样回显 + content 原样
        ResponseEntity<String> content = getWithToken(
                FILE_CONTENT_ENDPOINT + "?path=" + FILE_TREE_PATH, token);
        assertThat(content.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode contentData = objectMapper.readTree(content.getBody()).path("data");
        assertThat(contentData.path("path").asText()).isEqualTo(FILE_TREE_PATH);
        assertThat(contentData.path("content").asText()).startsWith("# PRD");
    }

    @Test
    @DisplayName("非超管且拥有 project:read → 文件包 200，gzip 字节 + provider 响应头透传（无信封）")
    void given_nonSuperAdminWithProjectRead_when_downloadFilesPackage_then_200BinaryWithProviderHeaders() {
        String token = login(usernameWithReadPermission);
        ResponseEntity<byte[]> response = getBinaryWithToken(FILES_PACKAGE_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // 无 ApiResponse 信封：body 即 tar.gz 字节流（含非法 UTF-8 字节，逐位透传）
        assertThat(response.getBody())
                .containsExactly((byte) 0x1f, (byte) 0x8b, 0x08, 0x00, (byte) 0xff, 0x41, 0x00);
        // Content-Type / Content-Disposition 取 provider 原值（sealed/source 两态文件名由 provider 决定）
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_TYPE)).isEqualTo("application/gzip");
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION))
                .isEqualTo("attachment; filename=\"" + PROJECT_ID + "-archive.tar.gz\"");
    }

    @Test
    @DisplayName("文件内容下游 PRJ_020 → 北向 HTTP 400 + 信封 code=4020 + message 原文（不映射）")
    void given_prj020FromDownstream_when_getFileContent_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.getProjectFileContent(eq(PROJECT_ID), eq(".env"))).thenThrow(
                AiplatformUpstreamException.from(
                        new OpenApiClientException(400,
                                "{\"code\":4020,\"message\":\"该文件不在可浏览范围\",\"data\":null}")));

        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(FILE_CONTENT_ENDPOINT + "?path=.env", token);

        // 只读策略（机密/逃逸拒）归 provider 裁决——BFF 不预检不解释，信封原样还原
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(4020);
        assertThat(root.path("message").asText()).isEqualTo("该文件不在可浏览范围");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 「保持运行」开关（project:keep-running，issue #159 镜像 aiplatform #739–#743）· 权限三态 + 北向形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有 project:keep-running → 开关开 200，回执＝更新后详情四件＋RequestContext 透传＋出站命令体逐字段")
    void given_nonSuperAdminWithKeepRunningCode_when_toggleKeepRunning_then_200UpdatedDetailAndOperatorForwarded()
            throws Exception {
        String token = login(usernameWithKeepRunning);
        ResponseEntity<String> response = putWithToken(PROJECT_KEEP_RUNNING_ENDPOINT,
                "{\"enabled\":true,\"note\":\"给客户A演示\"}", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.path("id").asText()).isEqualTo(PROJECT_ID);
        assertThat(data.path("keepRunning").asBoolean()).isTrue();
        assertThat(data.path("keepRunningNote").asText()).isEqualTo("给客户A演示");
        assertThat(data.path("keepRunningEnabledAt").asText()).isEqualTo("2026-12-29T10:00:00");
        assertThat(data.path("keepRunningStarting").asBoolean()).isTrue();

        // 操作者身份经 RequestContext 抵达出站调用点（OpenApiClient 据此带 X-User-Id/X-User-Name
        // 出站头落 prj_keep_running_actions；缺头由 provider 400 PRJ_109 拒）
        assertThat(capturedOperatorId.get()).isEqualTo(keepRunningUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(keepRunningUserNickname);
        // 北向命令 → 出站 wire 命令体逐字段映射
        assertThat(capturedKeepRunningCommand.get()).isEqualTo(
                new AiplatformKeepRunningToggleWireRequest(true, "给客户A演示"));
    }

    @Test
    @DisplayName("保持运行关闭写口：enabled=false 且 note 缺省 → 出站 note null 在场，回执 keepRunning=false")
    void given_closeKeepRunningWithoutNote_when_toggleKeepRunning_then_200AndNoteNullInPlace() throws Exception {
        when(aiplatformClient.setProjectKeepRunning(eq(PROJECT_ID),
                any(AiplatformKeepRunningToggleWireRequest.class))).thenAnswer(inv -> {
                    capturedOperatorId.set(RequestContext.getUserId());
                    capturedOperatorName.set(RequestContext.getUserName());
                    capturedKeepRunningCommand.set(inv.getArgument(1));
                    return projectDetailWire(false, null, null, false);
                });
        String token = login(usernameWithKeepRunning);
        ResponseEntity<String> response = putWithToken(PROJECT_KEEP_RUNNING_ENDPOINT,
                "{\"enabled\":false}", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.path("keepRunning").asBoolean()).isFalse();
        assertThat(data.path("keepRunningNote").isNull()).isTrue();
        assertThat(data.path("keepRunningEnabledAt").isNull()).isTrue();
        assertThat(data.path("keepRunningStarting").asBoolean()).isFalse();
        assertThat(capturedKeepRunningCommand.get()).isEqualTo(
                new AiplatformKeepRunningToggleWireRequest(false, null));
    }

    @Test
    @DisplayName("缺请求体（无 body）→ BFF 不前置拦截，null 原样出站透传给 provider（由 provider 判 400 PRJ_112）")
    void given_missingBody_when_toggleKeepRunning_then_nullEnabledSentOutWithoutPreValidation() throws Exception {
        String token = login(usernameWithKeepRunning);
        ResponseEntity<String> response = putWithToken(PROJECT_KEEP_RUNNING_ENDPOINT, null, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(capturedKeepRunningCommand.get()).isEqualTo(
                new AiplatformKeepRunningToggleWireRequest(null, null));
    }

    @Test
    @DisplayName("仅有 read 码（无 project:keep-running）→ 开关写口 403；仅有写码（无 project:read）→ 项目读面 403（读写分权）")
    void given_readOrWriteCodeOnly_when_keepRunningAndProjectRead_then_403BySeparation() {
        String readToken = login(usernameWithReadPermission);
        assertThat(putWithToken(PROJECT_KEEP_RUNNING_ENDPOINT, "{\"enabled\":true}", readToken)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        String keepRunningToken = login(usernameWithKeepRunning);
        assertThat(getWithToken(PROJECTS_ENDPOINT, keepRunningToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PROJECT_DETAIL_ENDPOINT, keepRunningToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        // #164：保持运行操作记录读口同挂 project:read（仅有 project:write 写码不可读）
        assertThat(getWithToken(PROJECT_KEEP_RUNNING_ACTIONS_ENDPOINT, keepRunningToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("无权限与未登录：保持运行开关写口 403 / 401")
    void given_noPermissionOrUnauthenticated_when_toggleKeepRunning_then_403Or401() {
        String noPermissionToken = login(usernameWithoutPermission);
        assertThat(putWithToken(PROJECT_KEEP_RUNNING_ENDPOINT, "{\"enabled\":true}", noPermissionToken)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(PROJECT_KEEP_RUNNING_ENDPOINT, "{\"enabled\":true}", null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("超管（SUPER_ADMIN 角色、未授予 project:keep-running）→ 开关写口 200（框架 bypass 放行）")
    void given_superAdminWithoutKeepRunningCode_when_toggleKeepRunning_then_200ByBypass() throws Exception {
        String token = loginFreshSuperAdmin("aiplaksga");
        ResponseEntity<String> response = putWithToken(PROJECT_KEEP_RUNNING_ENDPOINT,
                "{\"enabled\":true}", token);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(objectMapper.readTree(response.getBody()).path("data").path("keepRunning").asBoolean())
                .isTrue();
    }

    @Test
    @DisplayName("保持运行下游 PRJ_109~PRJ_112/PRJ_001 → 北向 HTTP 状态与数字业务码＋message 原文原样透传（不映射不二次校验）")
    void given_keepRunningDownstreamErrors_when_toggleKeepRunning_then_errorEnvelopesPassedThrough()
            throws Exception {
        String[][] cases = {
                {"400", "{\"code\":4109,\"message\":\"操作者必填（保持运行开关须携带操作者身份）\",\"data\":null}", "4109"},
                {"400", "{\"code\":4110,\"message\":\"备注超长（至多 200 字）\",\"data\":null}", "4110"},
                {"409", "{\"code\":4111,\"message\":\"项目还没有生成过系统，不能打开「保持运行」——请先完成一次生成\",\"data\":null}", "4111"},
                {"400", "{\"code\":4112,\"message\":\"开关目标态必填（enabled=true/false）\",\"data\":null}", "4112"},
                {"404", "{\"code\":4001,\"message\":\"项目不存在\",\"data\":null}", "4001"},
        };
        String token = login(usernameWithKeepRunning);
        for (String[] c : cases) {
            when(aiplatformClient.setProjectKeepRunning(eq(PROJECT_ID), any())).thenThrow(
                    AiplatformUpstreamException.from(
                            new OpenApiClientException(Integer.parseInt(c[0]), c[1])));
            ResponseEntity<String> response = putWithToken(PROJECT_KEEP_RUNNING_ENDPOINT,
                    "{\"enabled\":true,\"note\":\"备注\"}", token);
            assertThat(response.getStatusCode().value()).isEqualTo(Integer.parseInt(c[0]));
            JsonNode root = objectMapper.readTree(response.getBody());
            assertThat(root.path("code").asInt()).isEqualTo(Integer.parseInt(c[2]));
            assertThat(root.path("message").asText()).isEqualTo(
                    objectMapper.readTree(c[1]).path("message").asText());
            assertThat(root.path("data").isNull()).isTrue();
        }
    }

    @Test
    @DisplayName("非超管且拥有 project:read → 清单 keepRunning 筛选参数逐字出站（true/false/缺省 null 不携带）")
    void given_keepRunningFilter_when_listProjects_then_queryMappedToWireRequest() {
        String token = login(usernameWithReadPermission);
        assertThat(getWithToken(PROJECTS_ENDPOINT + "?keepRunning=true", token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(PROJECTS_ENDPOINT + "?keepRunning=false", token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(PROJECTS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);

        ArgumentCaptor<AiplatformProjectListWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformProjectListWireRequest.class);
        verify(aiplatformClient, times(3)).listProjects(wireCaptor.capture(), anyInt(), anyInt());
        assertThat(wireCaptor.getAllValues().get(0).keepRunning()).isTrue();
        assertThat(wireCaptor.getAllValues().get(1).keepRunning()).isFalse();
        assertThat(wireCaptor.getAllValues().get(2).keepRunning()).isNull();
    }

    @Test
    @DisplayName("非超管且拥有 project:read → 项目清单 ownerAccountId/keyword/containerStatus 筛选参数逐字出站（externalId 已移除）")
    void given_projectFilters_when_listProjects_then_ownerKeywordAndContainerStatusMappedToWireRequest() {
        String token = login(usernameWithReadPermission);
        assertThat(getWithToken(
                PROJECTS_ENDPOINT + "?ownerAccountId=1001&keyword=learn&containerStatus=5"
                        + "&externalId=auth0%7C65f2c8a1", token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(PROJECTS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);

        ArgumentCaptor<AiplatformProjectListWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformProjectListWireRequest.class);
        verify(aiplatformClient, times(2)).listProjects(wireCaptor.capture(), anyInt(), anyInt());
        AiplatformProjectListWireRequest filtered = wireCaptor.getAllValues().get(0);
        assertThat(filtered.ownerAccountId()).isEqualTo("1001");
        assertThat(filtered.keyword()).isEqualTo("learn");
        assertThat(filtered.containerStatus()).isEqualTo(5);
        // externalId 参数已随平台最终契约删除：即使北向传了也不进 wire 请求（无该字段）
        AiplatformProjectListWireRequest unfiltered = wireCaptor.getAllValues().get(1);
        assertThat(unfiltered.ownerAccountId()).isNull();
        assertThat(unfiltered.keyword()).isNull();
        assertThat(unfiltered.containerStatus()).isNull();
    }

    @Test
    @DisplayName("非超管且拥有 project:read → 项目清单/详情读面含 keepRunning 字段，沙箱所属项目引用含 keepRunning")
    void given_projectReadOnly_when_readProjectAndWorkspace_then_keepRunningFieldsOnReadFaces() throws Exception {
        String token = login(usernameWithReadPermission);
        JsonNode detail = objectMapper.readTree(getWithToken(PROJECT_DETAIL_ENDPOINT, token).getBody()).path("data");
        assertThat(detail.path("keepRunning").asBoolean()).isTrue();
        assertThat(detail.path("keepRunningNote").asText()).isEqualTo("给客户A演示");
        assertThat(detail.path("keepRunningEnabledAt").asText()).isEqualTo("2026-12-29T10:00:00");
        assertThat(detail.path("keepRunningStarting").asBoolean()).isTrue();

        JsonNode list = objectMapper.readTree(getWithToken(PROJECTS_ENDPOINT, token).getBody()).path("data");
        assertThat(list.path("items").get(0).path("keepRunning").asBoolean()).isTrue();

        JsonNode workspaces = objectMapper.readTree(
                getWithToken(WORKSPACES_ENDPOINT, token).getBody()).path("data");
        assertThat(workspaces.path("items").get(0).path("project").path("keepRunning").asBoolean()).isTrue();
    }

    // ========== 沙箱观测（admin:aiplatform:workspace:read）· 权限三态 + 北向出口形状 ==========

    @Test
    @DisplayName("非超管且拥有 admin:aiplatform:workspace:read → 清单 200，期望态/实态漂移两列镜像 provider")
    void given_nonSuperAdminWithWorkspaceRead_when_listWorkspaces_then_200AndDriftColumnsMirrorProvider()
            throws Exception {
        String token = login(usernameWithReadPermission);
        // 漂移清单口径：desired=1（期望运行）+ actual=3（实态无容器）+ 分页 1-based 直传
        ResponseEntity<String> response = getWithToken(
                WORKSPACES_ENDPOINT + "?desired=1&actual=3&page=2&size=20", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // PageResponse 形状：items/total/page/size，回显 provider 回报值（page=2——1-based 原值）
        assertThat(data.path("total").asLong()).isEqualTo(17L);
        assertThat(data.path("page").asInt()).isEqualTo(2);
        assertThat(data.path("size").asInt()).isEqualTo(20);
        JsonNode row = data.path("items").get(0);
        // 漂移行两列分示：期望运行（1/运行）而实态无容器（3/无容器）+ 四枚举 code+*Name 成对
        assertThat(row.path("workspaceId").asText()).isEqualTo(WORKSPACE_ID);
        assertThat(row.path("kind").asInt()).isEqualTo(1);
        assertThat(row.path("kindName").asText()).isEqualTo("开发");
        assertThat(row.path("statusName").asText()).isEqualTo("就绪");
        assertThat(row.path("desiredState").asInt()).isEqualTo(1);
        assertThat(row.path("desiredStateName").asText()).isEqualTo("运行");
        assertThat(row.path("containerState").asInt()).isEqualTo(3);
        assertThat(row.path("containerStateName").asText()).isEqualTo("无容器");
        // 卷用量 Long（JSON string）+ 实态列采样时刻 sampledAt（#487 新鲜度标注）+ 项目引用三字段（跳转项目详情的锚）
        assertThat(row.path("volumeSizeBytes").asLong()).isEqualTo(2147483648L);
        assertThat(row.path("sampledAt").asText()).isEqualTo("2026-09-14T22:11:00");
        assertThat(row.path("project").path("projectId").asText()).isEqualTo(PROJECT_ID);
        assertThat(row.path("project").path("name").asText()).isEqualTo("英语学习助手");
        assertThat(row.path("project").path("archived").asBoolean()).isFalse();
        // 所属项目引用带保持运行标记（#740，issue #159）
        assertThat(row.path("project").path("keepRunning").asBoolean()).isTrue();
        // 未封存字段如实出 JSON null（全局 Jackson 含 null）
        assertThat(row.path("sealedAt").isNull()).isTrue();
        assertThat(row.path("archiveSizeBytes").isNull()).isTrue();
        // 未失联字段如实出 JSON null（#488 在册失联标记增量列，issue #127——失联行此列非 null 为判定时刻）
        assertThat(row.path("lostAt").isNull()).isTrue();
    }

    @Test
    @DisplayName("非超管且拥有 workspace:read → 沙箱清单 projectId 筛选逐字出站（#164）")
    void given_workspaceProjectIdFilter_when_listWorkspaces_then_queryMappedToWireRequest() {
        String token = login(usernameWithReadPermission);
        assertThat(getWithToken(
                WORKSPACES_ENDPOINT + "?desired=1&actual=3&projectId=" + PROJECT_ID, token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);

        ArgumentCaptor<AiplatformWorkspaceListWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformWorkspaceListWireRequest.class);
        verify(aiplatformClient).listWorkspaces(wireCaptor.capture(), anyInt(), anyInt());
        assertThat(wireCaptor.getValue().desired()).isEqualTo(1);
        assertThat(wireCaptor.getValue().actual()).isEqualTo(3);
        assertThat(wireCaptor.getValue().projectId()).isEqualTo(PROJECT_ID);
    }

    @Test
    @DisplayName("非超管且拥有 workspace:read → 详情 200，资源观测清单 + 封存包元数据镜像 provider")
    void given_nonSuperAdminWithWorkspaceRead_when_getWorkspaceDetail_then_200AndResourcesMirrored()
            throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(WORKSPACE_DETAIL_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.path("workspaceId").asText()).isEqualTo(WORKSPACE_ID);
        assertThat(data.path("networkName").asText()).isEqualTo("net-" + WORKSPACE_ID);
        assertThat(data.path("desiredState").asInt()).isEqualTo(3);
        assertThat(data.path("desiredStateName").asText()).isEqualTo("封存");
        // 封存包寻址键 + 包大小（Long JSON string）
        assertThat(data.path("archivePath").asText()).isEqualTo("workspace-archives/" + WORKSPACE_ID + ".tar.gz");
        assertThat(data.path("archiveSizeBytes").asLong()).isEqualTo(89128960L);
        // 实态列采样快照（#487）：sampledAt 新鲜度标注在场（封存行 volumeSizeBytes 恒 null）
        assertThat(data.path("sampledAt").asText()).isEqualTo("2026-09-16T09:01:00");
        // 未失联字段如实出 JSON null（#488 在册失联标记增量列，issue #127）
        assertThat(data.path("lostAt").isNull()).isTrue();
        // 中间件资源清单：kind Integer code（provider 出口无 *Name——忠实镜像）+ 连接串原文
        JsonNode pg = data.path("resources").get(0);
        assertThat(pg.path("kind").asInt()).isEqualTo(1);
        assertThat(pg.path("containerName").asText()).isEqualTo("mw-" + WORKSPACE_ID + "-pg");
        assertThat(pg.path("internalUrl").asText()).startsWith("postgresql://");
        assertThat(data.path("project").path("projectId").asText()).isEqualTo(PROJECT_ID);
        assertThat(data.path("project").path("keepRunning").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("非超管且缺少权限 → 沙箱读两端点 403（独立权限码 workspace:read）")
    void given_nonSuperAdminWithoutPermission_when_workspaceReadEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(WORKSPACES_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(WORKSPACE_DETAIL_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问沙箱观测/动作端点返回 401")
    void given_unauthenticated_when_workspaceEndpoints_then_401() {
        assertThat(getWithToken(WORKSPACES_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(WORKSPACE_DETAIL_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(WAKE_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    // ========== 沙箱四干预动作（四个独立写码）· 权限三态 + 操作者身份透传 ==========

    @Test
    @DisplayName("非超管且拥有四写码 → 唤醒/休眠/重建/封存 200，回执=详情 DTO 且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithFourWriteCodes_when_fourActions_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithWorkspaceWrite);

        // 唤醒：回执＝动作后的观测详情（期望运行 + 实态运行中的新事实）
        ResponseEntity<String> wake = postWithToken(WAKE_ENDPOINT, token);
        assertThat(wake.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode wakeData = objectMapper.readTree(wake.getBody()).path("data");
        assertThat(wakeData.path("desiredState").asInt()).isEqualTo(1);
        assertThat(wakeData.path("containerState").asInt()).isEqualTo(1);
        assertThat(wakeData.path("containerStateName").asText()).isEqualTo("运行中");
        assertThat(wakeData.path("resources").size()).isEqualTo(1);

        // 休眠：期望休眠 + 实态无容器（删容器保卷）
        ResponseEntity<String> hibernate = postWithToken(HIBERNATE_ENDPOINT, token);
        assertThat(hibernate.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode hibernateData = objectMapper.readTree(hibernate.getBody()).path("data");
        assertThat(hibernateData.path("desiredStateName").asText()).isEqualTo("休眠");
        assertThat(hibernateData.path("containerStateName").asText()).isEqualTo("无容器");

        // 重建：同唤醒收敛（期望运行 + 实态运行中）
        ResponseEntity<String> rebuild = postWithToken(REBUILD_ENDPOINT, token);
        assertThat(rebuild.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(objectMapper.readTree(rebuild.getBody()).path("data")
                .path("containerStateName").asText()).isEqualTo("运行中");

        // 封存：期望封存 + 封存包元数据（寻址键/大小）
        ResponseEntity<String> seal = postWithToken(SEAL_ENDPOINT, token);
        assertThat(seal.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode sealData = objectMapper.readTree(seal.getBody()).path("data");
        assertThat(sealData.path("desiredStateName").asText()).isEqualTo("封存");
        assertThat(sealData.path("archivePath").asText()).isEqualTo("workspace-archives/" + WORKSPACE_ID + ".tar.gz");

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头，issue #66 断言必带）：== 登录沙箱治理运营的 id/昵称
        assertThat(capturedOperatorId.get()).isEqualTo(workspaceWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(workspaceWriteUserNickname);
    }

    @Test
    @DisplayName("仅有 workspace:read（无写码）→ 四动作 403（read ≠ 四写码）")
    void given_nonSuperAdminWithReadOnly_when_workspaceActions_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(postWithToken(WAKE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(HIBERNATE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(REBUILD_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(SEAL_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("仅有 workspace:write（无读码）→ 唤醒/休眠/重建/封存 200，清单读面 403（读写分权）")
    void given_nonSuperAdminWithWriteOnly_when_workspaceActions_then_allFour200AndRead403() {
        String token = login(usernameWithHibernateOnly);
        assertThat(postWithToken(WAKE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(HIBERNATE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(REBUILD_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(SEAL_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(WORKSPACES_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("沙箱动作下游 WSP_015 → 北向 HTTP 409 + 信封 code=1015 + message 原文（不映射）")
    void given_wsp015FromDownstream_when_hibernate_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.hibernateWorkspace(eq(WORKSPACE_ID))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":1015,\"message\":\"编码 run 进行中，沙箱动作被拒（先取消 run 或等收口）\",\"data\":null}")));

        String token = login(usernameWithWorkspaceWrite);
        ResponseEntity<String> response = postWithToken(HIBERNATE_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 1015（WSP_015），而非映射后的 409——前端比对 aiplatform 业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(1015);
        assertThat(root.path("message").asText()).isEqualTo("编码 run 进行中，沙箱动作被拒（先取消 run 或等收口）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 成本观测（admin:aiplatform:cost:read）· 权限三态 + 北向出口形状 + 时间窗必填 ==========

    @Test
    @DisplayName("非超管且拥有 admin:aiplatform:cost:read → 总览/unpriced 200，五档+币种分桶+分解镜像 provider")
    void given_nonSuperAdminWithCostRead_when_overviewAndUnpriced_then_200AndShapeMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);

        // 全局总览：窗口回显 + 五档总量（JSON 数字）+ 币种分桶 + 分智能体（agentKind 裸维度串 +
        // agentKindName 随行——aiplatform#186 已落，辅助标记为 null 如实出 JSON null）
        ResponseEntity<String> overview = getWithToken(COSTS_ENDPOINT + "/overview" + COST_WINDOW_QUERY, token);
        assertThat(overview.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode overviewData = objectMapper.readTree(overview.getBody()).path("data");
        assertThat(overviewData.path("from").asText()).isEqualTo(COST_FROM);
        assertThat(overviewData.path("to").asText()).isEqualTo(COST_TO);
        JsonNode total = overviewData.path("total");
        assertThat(total.path("input").asLong()).isEqualTo(5000L);
        assertThat(total.path("output").asLong()).isEqualTo(1200L);
        assertThat(total.path("cacheRead").asLong()).isEqualTo(300L);
        assertThat(total.path("cacheWrite").asLong()).isEqualTo(0L);
        assertThat(total.path("reasoning").asLong()).isEqualTo(800L);
        assertThat(overviewData.path("cost").path("CNY").asDouble()).isEqualTo(12.3456);
        JsonNode agentKind = overviewData.path("byAgentKind").get(0);
        assertThat(agentKind.path("agentKind").asText()).isEqualTo("naming");
        assertThat(agentKind.path("agentKindName").isNull()).isTrue();
        // byBillingItem（#710 计费项聚合）：billingItem Integer 出 JSON number + billingItemName +
        // meteringUnit 随行 + quantity 出 JSON number（int64 数字型别）+ cost 币种分桶（缺价项空对象）
        JsonNode billingItems = overviewData.path("byBillingItem");
        assertThat(billingItems).hasSize(2);
        JsonNode inputItem = billingItems.get(0);
        assertThat(inputItem.path("billingItem").isNumber()).isTrue();
        assertThat(inputItem.path("billingItem").asInt()).isEqualTo(1);
        assertThat(inputItem.path("billingItemName").asText()).isEqualTo("输入（缓存未命中）");
        assertThat(inputItem.path("meteringUnit").asText()).isEqualTo("token");
        assertThat(inputItem.path("quantity").isNumber()).isTrue();
        assertThat(inputItem.path("quantity").asLong()).isEqualTo(5000L);
        assertThat(inputItem.path("cost").path("CNY").asDouble()).isEqualTo(12.3456);
        JsonNode searchItem = billingItems.get(1);
        assertThat(searchItem.path("billingItem").isInt()).isTrue();
        assertThat(searchItem.path("billingItem").asInt()).isEqualTo(7);
        assertThat(searchItem.path("billingItemName").asText()).isEqualTo("网页搜索");
        assertThat(searchItem.path("meteringUnit").asText()).isEqualTo("次");
        assertThat(searchItem.path("quantity").isNumber()).isTrue();
        assertThat(searchItem.path("quantity").asLong()).isEqualTo(1200L);
        assertThat(searchItem.path("cost").isObject()).isTrue();
        assertThat(searchItem.path("cost").size()).isZero();

        // byBucket 成本观测切片桶（#536）：bucket 出 JSON number + bucketName 随行 + 该桶五档
        // （JSON 数字）+ 该桶币种分桶（JSON 数字）——未翻转平台全量落获客成本桶、用户费用桶缺席
        assertThat(overviewData.path("byBucket")).hasSize(1);
        JsonNode acquisitionBucket = overviewData.path("byBucket").get(0);
        assertThat(acquisitionBucket.path("bucket").isInt()).isTrue();
        assertThat(acquisitionBucket.path("bucket").asInt()).isEqualTo(1);
        assertThat(acquisitionBucket.path("bucketName").asText()).isEqualTo("获客成本");
        assertThat(acquisitionBucket.path("tokens").path("input").asLong()).isEqualTo(5000L);
        assertThat(acquisitionBucket.path("cost").path("CNY").asDouble()).isEqualTo(12.3456);

        // unpriced 全局警示（#710 新形八件）：billingItem Integer code + billingItemName + meteringUnit
        // + band/bandName + quantity 只计无价分量；billingItem 与 quantity 均出 JSON number
        // （Integer 非 Long 不走 ToStringSerializer；quantity 为 int64 数字型别 BigInteger）
        ResponseEntity<String> unpriced = getWithToken(COSTS_ENDPOINT + "/unpriced" + COST_WINDOW_QUERY, token);
        assertThat(unpriced.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode tier = objectMapper.readTree(unpriced.getBody()).path("data").path("items").get(0);
        assertThat(tier.path("provider").asText()).isEqualTo("openai");
        assertThat(tier.path("billingItem").isInt()).isTrue();
        assertThat(tier.path("billingItem").asInt()).isEqualTo(1);
        assertThat(tier.path("billingItemName").asText()).isEqualTo("输入（缓存未命中）");
        assertThat(tier.path("meteringUnit").asText()).isEqualTo("token");
        assertThat(tier.path("quantity").isNumber()).isTrue();
        assertThat(tier.path("quantity").asLong()).isEqualTo(700L);
        assertThat(tier.path("tokenKind").isMissingNode()).as("tokenKind 已随计费项改造移除").isTrue();
        assertThat(tier.path("tokenKindName").isMissingNode()).isTrue();
        assertThat(tier.path("tokens").isMissingNode()).isTrue();
        JsonNode perImageTier = objectMapper.readTree(unpriced.getBody()).path("data").path("items").get(1);
        assertThat(perImageTier.path("billingItem").isInt()).isTrue();
        assertThat(perImageTier.path("billingItem").asInt()).isEqualTo(6);
        assertThat(perImageTier.path("billingItemName").asText()).isEqualTo("按张");
        assertThat(perImageTier.path("meteringUnit").asText()).isEqualTo("张");
        assertThat(perImageTier.path("quantity").isNumber()).isTrue();
        assertThat(perImageTier.path("quantity").asLong()).isEqualTo(3L);
    }

    @Test
    @DisplayName("非超管且拥有 cost:read → 项目成本清单/单项目下钻 200，分页 1-based 回显 + allUnpriced 标记")
    void given_nonSuperAdminWithCostRead_when_projectCosts_then_200AndPageEchoed() throws Exception {
        String token = login(usernameWithReadPermission);

        // 项目成本清单：PageResponse 形状（total JSON string 口径在 Long 字段），回显 provider 回报值；
        // #755 keyword（项目名包含匹配）逐字出站
        ResponseEntity<String> projects = getWithToken(
                COSTS_ENDPOINT + "/projects" + COST_WINDOW_QUERY + "&keyword=pets&page=1&size=20", token);
        assertThat(projects.getStatusCode()).isEqualTo(HttpStatus.OK);
        ArgumentCaptor<String> keywordCaptor = ArgumentCaptor.forClass(String.class);
        verify(aiplatformClient).listProjectCosts(any(), keywordCaptor.capture(), eq(1), eq(20));
        assertThat(keywordCaptor.getValue()).isEqualTo("pets");
        JsonNode page = objectMapper.readTree(projects.getBody()).path("data");
        assertThat(page.path("total").asLong()).isEqualTo(2L);
        assertThat(page.path("page").asInt()).isEqualTo(1);
        JsonNode row = page.path("items").get(0);
        assertThat(row.path("projectId").asText()).isEqualTo(PROJECT_ID);
        // #755 平台最终契约：行补 projectName（项目缺档为 null 不报错）
        assertThat(row.path("projectName").asText()).isEqualTo("英语学习助手");
        assertThat(page.path("items").get(1).path("projectName").isNull()).isTrue();
        assertThat(row.path("cost").path("CNY").asDouble()).isEqualTo(12.3456);
        assertThat(row.path("allUnpriced").asBoolean()).isFalse();
        // 行内 byBucket（#536）：未翻转项目只有获客成本桶——该桶用量/成本与行 total/cost 同源相等
        assertThat(row.path("byBucket")).hasSize(1);
        JsonNode rowBucket = row.path("byBucket").get(0);
        assertThat(rowBucket.path("bucket").asInt()).isEqualTo(1);
        assertThat(rowBucket.path("bucketName").asText()).isEqualTo("获客成本");
        assertThat(rowBucket.path("tokens").path("output").asLong()).isEqualTo(1000L);
        assertThat(rowBucket.path("cost").path("CNY").asDouble()).isEqualTo(12.3456);
        // 全未配价行：获客成本桶有用量无价分量——桶 cost 空对象在场（不伪装 0）
        JsonNode unpricedRow = page.path("items").get(1);
        assertThat(unpricedRow.path("byBucket")).hasSize(1);
        assertThat(unpricedRow.path("byBucket").get(0).path("tokens").path("input").asLong()).isEqualTo(1000L);
        assertThat(unpricedRow.path("byBucket").get(0).path("cost").isObject()).isTrue();
        assertThat(unpricedRow.path("byBucket").get(0).path("cost").size()).isZero();

        // 单项目下钻：subject 原值回显 + unpriced 计费项（#710 新形含 quantity/meteringUnit）+
        // byBillingItem + 双分解
        ResponseEntity<String> detail = getWithToken(
                COSTS_ENDPOINT + "/projects/" + PROJECT_ID + COST_WINDOW_QUERY, token);
        assertThat(detail.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode detailData = objectMapper.readTree(detail.getBody()).path("data");
        assertThat(detailData.path("projectId").asText()).isEqualTo(PROJECT_ID);
        JsonNode tier = detailData.path("unpriced").get(0);
        assertThat(tier.path("billingItem").asInt()).isEqualTo(1);
        assertThat(tier.path("billingItemName").asText()).isEqualTo("输入（缓存未命中）");
        assertThat(tier.path("meteringUnit").asText()).isEqualTo("token");
        assertThat(tier.path("quantity").isNumber()).isTrue();
        assertThat(tier.path("quantity").asLong()).isEqualTo(700L);
        assertThat(tier.path("tokenKind").isMissingNode()).isTrue();
        JsonNode detailBillingItem = detailData.path("byBillingItem").get(0);
        assertThat(detailBillingItem.path("billingItem").asInt()).isEqualTo(1);
        assertThat(detailBillingItem.path("billingItemName").asText()).isEqualTo("输入（缓存未命中）");
        assertThat(detailBillingItem.path("meteringUnit").asText()).isEqualTo("token");
        assertThat(detailBillingItem.path("quantity").isNumber()).isTrue();
        assertThat(detailBillingItem.path("quantity").asLong()).isEqualTo(3000L);
        assertThat(detailBillingItem.path("cost").path("CNY").asDouble()).isEqualTo(12.3456);
        assertThat(detailData.path("byAgentKind").get(0).path("agentKindName").asText()).isEqualTo("执行智能体");
    }

    @Test
    @DisplayName("成本端点时间窗 from/to 必填 → 缺参 400 / 非 Instant 404（框架绑定层裁决，不到 provider）")
    void given_missingOrInvalidWindow_when_costEndpoints_then_bindingLayerRejects() {
        String token = login(usernameWithReadPermission);
        // 缺 to（必填）→ 400（MissingServletRequestParameterException）；非 Instant（无时区态）→ 404
        // （框架 handleTypeMismatch → NOT_FOUND 既定口径）——均在本服务绑定层，不到 provider
        assertThat(getWithToken(COSTS_ENDPOINT + "/overview?from=" + COST_FROM, token)
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(getWithToken(COSTS_ENDPOINT + "/overview?from=2026-09-01&to=" + COST_TO, token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("非超管且缺少权限 → 成本四端点 403（独立权限码 cost:read）")
    void given_nonSuperAdminWithoutPermission_when_costEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(COSTS_ENDPOINT + "/overview" + COST_WINDOW_QUERY, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(COSTS_ENDPOINT + "/unpriced" + COST_WINDOW_QUERY, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(COSTS_ENDPOINT + "/projects" + COST_WINDOW_QUERY, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(COSTS_ENDPOINT + "/projects/" + PROJECT_ID + COST_WINDOW_QUERY, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问成本四端点返回 401")
    void given_unauthenticated_when_costEndpoints_then_401() {
        assertThat(getWithToken(COSTS_ENDPOINT + "/overview" + COST_WINDOW_QUERY, null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(COSTS_ENDPOINT + "/unpriced" + COST_WINDOW_QUERY, null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(COSTS_ENDPOINT + "/projects" + COST_WINDOW_QUERY, null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(COSTS_ENDPOINT + "/projects/" + PROJECT_ID + COST_WINDOW_QUERY, null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("成本查询下游 METER_011 → 北向 HTTP 400 + 信封 code=3011 + message 原文（不映射）")
    void given_meter011FromDownstream_when_getOverview_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.getCostOverview(any())).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":3011,\"message\":\"无效的成本查询参数\",\"data\":null}")));

        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(COSTS_ENDPOINT + "/overview" + COST_WINDOW_QUERY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 3011（METER_011＝域码 3×1000＋11），而非映射后的 400——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(3011);
        assertThat(root.path("message").asText()).isEqualTo("无效的成本查询参数");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 单价表（admin:aiplatform:price-entry:read）· 权限三态 + 北向出口形状 ==========

    @Test
    @DisplayName("非超管且拥有 admin:aiplatform:price-entry:read → 清单 200，含历史行 + billingItem* + meteringUnit + unitSize + unitPrice String + 留痕镜像 provider")
    void given_nonSuperAdminWithPriceEntryRead_when_list_then_200AndShapeMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);
        // provider/model 精确过滤 + 分页 1-based 直传（page=2 无 ±1）
        ResponseEntity<String> response = getWithToken(
                PRICE_ENTRIES_ENDPOINT + "?provider=anthropic&model=claude-fable-5&page=2&size=20", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // PageResponse 形状：items/total/page/size，回显 provider 回报值（page=2——1-based 原值）
        assertThat(data.path("total").asLong()).isEqualTo(12L);
        assertThat(data.path("page").asInt()).isEqualTo(2);
        assertThat(data.path("size").asInt()).isEqualTo(20);
        // 首行：当前行（effectiveTo 出 JSON null）——billingItem Integer code + billingItemName +
        // meteringUnit、unitPrice String 明文小数、unitSize JSON number、操作者留痕两肢；
        // tokenKind/tokenKindName 已随计费项改造彻底移除
        JsonNode current = data.path("items").get(0);
        assertThat(current.path("id").asText()).isEqualTo(PRICE_ENTRY_ID);
        assertThat(current.path("billingItem").isInt()).isTrue();
        assertThat(current.path("billingItem").asInt()).isEqualTo(1);
        assertThat(current.path("billingItemName").asText()).isEqualTo("输入（缓存未命中）");
        assertThat(current.path("meteringUnit").asText()).isEqualTo("token");
        assertThat(current.path("unitPrice").asText()).isEqualTo("0.000002");
        assertThat(current.path("unitSize").isNumber()).isTrue();
        assertThat(current.path("unitSize").asLong()).isEqualTo(1L);
        assertThat(current.path("tokenKind").isMissingNode()).isTrue();
        assertThat(current.path("tokenKindName").isMissingNode()).isTrue();
        assertThat(current.path("effectiveFrom").asText()).isEqualTo("2026-08-01T00:00:00Z");
        assertThat(current.path("effectiveTo").isNull()).isTrue();
        assertThat(current.path("operatorId").asText()).isEqualTo("700160");
        // 次行：历史行（区间两端俱全）——存量形制操作者两列如实出 JSON null（全局 Jackson 含 null）
        JsonNode historical = data.path("items").get(1);
        assertThat(historical.path("effectiveTo").asText()).isEqualTo("2026-08-01T00:00:00Z");
        assertThat(historical.path("operatorId").isNull()).isTrue();
        assertThat(historical.path("operatorName").isNull()).isTrue();
        // 第三行：按张项当前行（billingItem=6 存量）——billingItem JSON number、billingItemName「按张」、
        // meteringUnit「张」、unitPrice 每张单价 String 十进制串、unitSize=1
        JsonNode perImage = data.path("items").get(2);
        assertThat(perImage.path("billingItem").isInt()).isTrue();
        assertThat(perImage.path("billingItem").asInt()).isEqualTo(6);
        assertThat(perImage.path("billingItemName").asText()).isEqualTo("按张");
        assertThat(perImage.path("meteringUnit").asText()).isEqualTo("张");
        assertThat(perImage.path("unitPrice").asText()).isEqualTo("0.18");
        assertThat(perImage.path("unitSize").isNumber()).isTrue();
        assertThat(perImage.path("unitSize").asLong()).isEqualTo(1L);
        assertThat(perImage.path("currency").asText()).isEqualTo("CNY");
        assertThat(perImage.path("effectiveTo").isNull()).isTrue();
    }

    @Test
    @DisplayName("非超管且缺少权限 → 单价表三端点 403（read 与两写码皆无）")
    void given_nonSuperAdminWithoutPermission_when_priceEntryEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(PRICE_ENTRIES_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(REPRICE_ENDPOINT, REPRICE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(DEACTIVATE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("单价表清单非法分页值 → 404（本服务绑定层类型不匹配裁决，不到 provider——METER_009 不经北向暴露）")
    void given_illegalPageParam_when_listPriceEntries_then_bindingLayerRejects() {
        String token = login(usernameWithReadPermission);
        // 非整数 page 在北向 int 绑定即类型不匹配，按框架 handleTypeMismatch 既定口径 404
        // （同成本域非 Instant 404 先例）——provider 的 METER_009 口径不经北向可达
        assertThat(getWithToken(PRICE_ENTRIES_ENDPOINT + "?page=abc", token).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("仅有 price-entry:read（无写码）→ 改价/停用 403（read ≠ 两写码）")
    void given_nonSuperAdminWithReadOnly_when_priceEntryActions_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(postWithToken(REPRICE_ENDPOINT, REPRICE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(DEACTIVATE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问单价表三端点返回 401")
    void given_unauthenticated_when_priceEntryEndpoints_then_401() {
        assertThat(getWithToken(PRICE_ENTRIES_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(REPRICE_ENDPOINT, REPRICE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(DEACTIVATE_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    // ========== 单价表写操作（reprice/deactivate 两独立写码）· 权限三态 + 回执形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有双写码 → 改价/停用 200，closed/opened 双行回执且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithBothWriteCodes_when_repriceAndDeactivate_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithPriceWrite);

        // 改价：回执＝{closed, opened} 双行——closed 落 effectiveTo＝新起点（保留原开行留痕 700160），
        // opened 沿用匹配键、新单价 String、敞口（effectiveTo null）、带改价操作者
        ResponseEntity<String> reprice = postWithToken(REPRICE_ENDPOINT, REPRICE_BODY, token);
        assertThat(reprice.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(reprice.getBody()).path("data");
        JsonNode closed = data.path("closed");
        assertThat(closed.path("id").asText()).isEqualTo(PRICE_ENTRY_ID);
        assertThat(closed.path("effectiveTo").asText()).isEqualTo("2026-09-20T00:00:00Z");
        assertThat(closed.path("operatorId").asText()).isEqualTo("700160");
        assertThat(closed.path("billingItem").asInt()).isEqualTo(1);
        assertThat(closed.path("meteringUnit").asText()).isEqualTo("token");
        assertThat(closed.path("unitSize").asLong()).isEqualTo(1L);
        JsonNode opened = data.path("opened");
        assertThat(opened.path("id").asText()).isEqualTo("3830100003333333");
        assertThat(opened.path("billingItem").asInt()).isEqualTo(1);
        assertThat(opened.path("billingItemName").asText()).isEqualTo("输入（缓存未命中）");
        assertThat(opened.path("meteringUnit").asText()).isEqualTo("token");
        assertThat(opened.path("unitPrice").asText()).isEqualTo("0.0000018");
        assertThat(opened.path("unitSize").isNumber()).isTrue();
        assertThat(opened.path("unitSize").asLong()).isEqualTo(1000L);
        assertThat(opened.path("effectiveFrom").asText()).isEqualTo("2026-09-20T00:00:00Z");
        assertThat(opened.path("effectiveTo").isNull()).isTrue();
        // 改价操作者＝登录运营（RequestContext 透传落痕，provider 口径）
        assertThat(opened.path("operatorId").asText()).isEqualTo(String.valueOf(priceWriteUserId));
        assertThat(opened.path("operatorName").asText()).isEqualTo(priceWriteUserNickname);

        // 停用：被关行单行回执（effectiveTo 已落、停用操作者落被关行）
        ResponseEntity<String> deactivate = postWithToken(DEACTIVATE_ENDPOINT, token);
        assertThat(deactivate.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode closedRow = objectMapper.readTree(deactivate.getBody()).path("data");
        assertThat(closedRow.path("id").asText()).isEqualTo(PRICE_ENTRY_ID);
        assertThat(closedRow.path("effectiveTo").asText()).isEqualTo("2026-09-16T10:30:00Z");

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头）：== 登录调价运营的 id/昵称（沙箱四动作同款手法）
        assertThat(capturedOperatorId.get()).isEqualTo(priceWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(priceWriteUserNickname);
    }

    @Test
    @DisplayName("单价表改价下游 METER_008 → 北向 HTTP 409 + 信封 code=3008 + message 原文（不映射）")
    void given_meter008FromDownstream_when_reprice_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.repricePriceEntry(eq(PRICE_ENTRY_ID), any(AiplatformPriceEntryRepriceWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":3008,\"message\":\"同匹配键生效区间重叠（跨区间或同起点）\",\"data\":null}")));

        String token = login(usernameWithPriceWrite);
        ResponseEntity<String> response = postWithToken(REPRICE_ENDPOINT, REPRICE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 3008（METER_008＝域码 3×1000＋8），而非映射后的 409——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(3008);
        assertThat(root.path("message").asText()).isEqualTo("同匹配键生效区间重叠（跨区间或同起点）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("单价表改价下游 METER_019/020/022 → 北向 HTTP 400 + 信封 code=3019/3020/3022 + message 原文（不映射）")
    void given_meter019And020And022FromDownstream_when_reprice_then_errorEnvelopesPassedThrough() throws Exception {
        when(aiplatformClient.repricePriceEntry(eq(PRICE_ENTRY_ID), any(AiplatformPriceEntryRepriceWireRequest.class)))
                .thenThrow(
                        AiplatformUpstreamException.from(new OpenApiClientException(400,
                                "{\"code\":3019,\"message\":\"单价计量单位数（每 N 个单位）必须为正整数\",\"data\":null}")),
                        AiplatformUpstreamException.from(new OpenApiClientException(400,
                                "{\"code\":3020,\"message\":\"思考与安全审核 token 只记参考数，不单独定价\",\"data\":null}")),
                        AiplatformUpstreamException.from(new OpenApiClientException(400,
                                "{\"code\":3022,\"message\":\"按次/按张计费项不分时段，单价行时段带须为空\",\"data\":null}")));

        String token = login(usernameWithPriceWrite);
        int[] expectedCodes = {3019, 3020, 3022};
        String[] expectedMessages = {
                "单价计量单位数（每 N 个单位）必须为正整数",
                "思考与安全审核 token 只记参考数，不单独定价",
                "按次/按张计费项不分时段，单价行时段带须为空"};
        for (int i = 0; i < expectedCodes.length; i++) {
            ResponseEntity<String> response = postWithToken(REPRICE_ENDPOINT, REPRICE_BODY, token);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            JsonNode root = objectMapper.readTree(response.getBody());
            // 信封 code＝数字业务码 METER_019/020/022（3019/3020/3022），message 原文透传不映射
            assertThat(root.path("code").asInt()).isEqualTo(expectedCodes[i]);
            assertThat(root.path("message").asText()).isEqualTo(expectedMessages[i]);
            assertThat(root.path("data").isNull()).isTrue();
        }
    }

    // ========== 知识素材（admin:aiplatform:material:read）· 权限三态 + 北向出口形状 ==========

    @Test
    @DisplayName("非超管且拥有 admin:aiplatform:material:read → 清单 200，三维过滤 + status/*Name + 留痕镜像 provider")
    void given_nonSuperAdminWithMaterialRead_when_listMaterials_then_200AndShapeMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);
        // 三维过滤（status 单选 + 沉淀时间闭区间 Instant + projectId 精确）+ 分页 1-based 直传
        ResponseEntity<String> response = getWithToken(
                MATERIALS_ENDPOINT + "?status=2&sunkFrom=2026-09-01T00:00:00Z&sunkTo=2026-09-15T23:59:59Z"
                        + "&projectId=" + PROJECT_ID + "&keyword=prd&page=2&size=20", token);
        // 四过滤维度 query→wire 逐字映射（#755 加 keyword——标题包含匹配）
        ArgumentCaptor<AiplatformMaterialListWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformMaterialListWireRequest.class);
        verify(aiplatformClient).listMaterials(wireCaptor.capture(), eq(2), eq(20));
        assertThat(wireCaptor.getValue().keyword()).isEqualTo("prd");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // PageResponse 形状：items/total/page/size，回显 provider 回报值（page=2——1-based 原值）
        assertThat(data.path("total").asLong()).isEqualTo(9L);
        assertThat(data.path("page").asInt()).isEqualTo(2);
        assertThat(data.path("size").asInt()).isEqualTo(20);
        // 首行：已治理行——status Integer code + statusName、来源项目引用、治理留痕两肢
        JsonNode governed = data.path("items").get(0);
        assertThat(governed.path("id").asText()).isEqualTo(MATERIAL_ID);
        assertThat(governed.path("kind").asText()).isEqualTo("PRD");
        assertThat(governed.path("projectId").asText()).isEqualTo(PROJECT_ID);
        assertThat(governed.path("projectName").asText()).isEqualTo("英语学习助手");
        assertThat(governed.path("status").asInt()).isEqualTo(2);
        assertThat(governed.path("statusName").asText()).isEqualTo("停用");
        assertThat(governed.path("sunkAt").asText()).isEqualTo("2026-09-01T08:30:00Z");
        assertThat(governed.path("operatorId").asText()).isEqualTo(String.valueOf(materialWriteUserId));
        assertThat(governed.path("operatorName").asText()).isEqualTo(materialWriteUserNickname);
        // 次行：未治理行——操作者两列如实出 JSON null（全局 Jackson 含 null）
        JsonNode untreated = data.path("items").get(1);
        assertThat(untreated.path("status").asInt()).isEqualTo(1);
        assertThat(untreated.path("statusName").asText()).isEqualTo("启用");
        assertThat(untreated.path("operatorId").isNull()).isTrue();
        assertThat(untreated.path("operatorName").isNull()).isTrue();
    }

    @Test
    @DisplayName("非超管且拥有 material:read → 详情 200，元数据 + PRD 全文 content 镜像 provider")
    void given_nonSuperAdminWithMaterialRead_when_getMaterialDetail_then_200WithFullContent() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(MATERIAL_DETAIL_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.path("id").asText()).isEqualTo(MATERIAL_ID);
        assertThat(data.path("status").asInt()).isEqualTo(1);
        assertThat(data.path("statusName").asText()).isEqualTo("启用");
        // 全文＝块按 seq 以空行拼接（多段形态原样到达）；未治理过的操作者两列 JSON null
        assertThat(data.path("content").asText()).startsWith("# PRD");
        assertThat(data.path("content").asText()).contains("\n\n## 功能范围\n\n1. 单词卡片\n2. 复习计划");
        assertThat(data.path("operatorId").isNull()).isTrue();
    }

    @Test
    @DisplayName("非超管且缺少权限 → 素材五端点 403（read 与三写码皆无）")
    void given_nonSuperAdminWithoutPermission_when_materialEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(MATERIALS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(MATERIAL_DETAIL_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(MATERIAL_DISABLE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(MATERIAL_ENABLE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(MATERIAL_DELETE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("素材清单非法参数 → 404（本服务绑定层类型不匹配裁决，不到 provider——KNW_007 不经北向暴露）")
    void given_illegalFilterParam_when_listMaterials_then_bindingLayerRejects() {
        String token = login(usernameWithReadPermission);
        // 非整数 status / 非 Instant 沉淀时间（无时区态）在北向绑定即类型不匹配，按框架
        // handleTypeMismatch 既定口径 404——provider 的 KNW_007 口径仅剩「数值但未知 code」一径可达
        assertThat(getWithToken(MATERIALS_ENDPOINT + "?status=abc", token).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(getWithToken(MATERIALS_ENDPOINT + "?sunkFrom=2026-09-01", token).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("未登录访问素材五端点返回 401（含 DELETE）")
    void given_unauthenticated_when_materialEndpoints_then_401() {
        assertThat(getWithToken(MATERIALS_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(MATERIAL_DETAIL_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(MATERIAL_DISABLE_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(MATERIAL_ENABLE_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(deleteWithToken(MATERIAL_DELETE_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    // ========== 素材三治理动作（disable/enable/delete 三独立写码）· 权限三态 + 回执形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有三写码 → 停用/启用/删除 200，回执=summary 且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithThreeWriteCodes_when_governanceActions_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithMaterialWrite);

        // 停用：回执＝provider 重读登记行——已停用 + 治理操作者落素材级
        ResponseEntity<String> disable = postWithToken(MATERIAL_DISABLE_ENDPOINT, token);
        assertThat(disable.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode disabled = objectMapper.readTree(disable.getBody()).path("data");
        assertThat(disabled.path("id").asText()).isEqualTo(MATERIAL_ID);
        assertThat(disabled.path("status").asInt()).isEqualTo(2);
        assertThat(disabled.path("statusName").asText()).isEqualTo("停用");
        assertThat(disabled.path("operatorId").asText()).isEqualTo(String.valueOf(materialWriteUserId));
        assertThat(disabled.path("operatorName").asText()).isEqualTo(materialWriteUserNickname);

        // 启用：恢复启用（可逆开关的另一侧）
        ResponseEntity<String> enable = postWithToken(MATERIAL_ENABLE_ENDPOINT, token);
        assertThat(enable.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode enabled = objectMapper.readTree(enable.getBody()).path("data");
        assertThat(enabled.path("status").asInt()).isEqualTo(1);
        assertThat(enabled.path("statusName").asText()).isEqualTo("启用");

        // 删除：回执＝删除前终态（provider 契约如此——确认移除了什么；本例是一行已停用素材）
        ResponseEntity<String> delete = deleteWithToken(MATERIAL_DELETE_ENDPOINT, token);
        assertThat(delete.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode deleted = objectMapper.readTree(delete.getBody()).path("data");
        assertThat(deleted.path("id").asText()).isEqualTo(MATERIAL_ID);
        assertThat(deleted.path("status").asInt()).isEqualTo(2);

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头，provider 缺头必拦 KNW_006——issue #69 断言必带）：
        // == 登录内容治理运营的 id/昵称
        assertThat(capturedOperatorId.get()).isEqualTo(materialWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(materialWriteUserNickname);
    }

    @Test
    @DisplayName("仅有 material:read（无写码）→ 三治理动作 403（read ≠ 三写码）")
    void given_nonSuperAdminWithReadOnly_when_materialActions_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(postWithToken(MATERIAL_DISABLE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(MATERIAL_ENABLE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(MATERIAL_DELETE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("仅有 material:write（无读码）→ 停用/启用/删除 200，清单读面 403（读写分权）")
    void given_nonSuperAdminWithWriteOnly_when_materialActions_then_allThree200AndRead403() {
        String token = login(usernameWithDisableOnly);
        assertThat(postWithToken(MATERIAL_DISABLE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(MATERIAL_ENABLE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(deleteWithToken(MATERIAL_DELETE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(MATERIALS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("素材停用下游 KNW_006（缺操作者头）→ 北向 HTTP 400 + 信封 code=2006 + message 原文（不映射）")
    void given_knw006FromDownstream_when_disable_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.disableMaterial(eq(MATERIAL_ID))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":2006,\"message\":\"操作者不能为空\",\"data\":null}")));

        String token = login(usernameWithMaterialWrite);
        ResponseEntity<String> response = postWithToken(MATERIAL_DISABLE_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 2006（KNW_006＝域码 2×1000＋6），而非映射后的 400——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(2006);
        assertThat(root.path("message").asText()).isEqualTo("操作者不能为空");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("素材删除下游 KNW_005（重复删除）→ 北向 HTTP 404 + 信封 code=2005 + message 原文（不映射）")
    void given_knw005FromDownstream_when_delete_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.deleteMaterial(eq(MATERIAL_ID))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":2005,\"message\":\"知识素材不存在\",\"data\":null}")));

        String token = login(usernameWithMaterialWrite);
        ResponseEntity<String> response = deleteWithToken(MATERIAL_DELETE_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 2005（KNW_005＝域码 2×1000＋5），而非映射后的 404——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(2005);
        assertThat(root.path("message").asText()).isEqualTo("知识素材不存在");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 技能管理（admin:aiplatform:skill:read，技能线 T1 读面）· 权限三态 + 北向出口形状 ==========

    @Test
    @DisplayName("非超管且拥有 admin:aiplatform:skill:read → 清单 200，裸 List（不分页）+ opaque 两形制柄 + 内置/安装行镜像 provider")
    void given_nonSuperAdminWithSkillRead_when_listSkills_then_200AndBareListMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(SKILLS_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // data 为裸 List（有界目录不分页——无 PageResponse 信封，排序服务端定死）
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.isArray()).isTrue();
        assertThat(data.size()).isEqualTo(2);

        // 首行：内置行——builtin: 柄原样（opaque 串两形制之一）、source/sourceName 1/内置、
        // 来源包/版本/操作者/新版标记/使用计数两肢如实出 JSON null（全局 Jackson 含 null；
        // 观测面内置恒 null 不适用）
        JsonNode builtin = data.get(0);
        assertThat(builtin.path("id").asText()).isEqualTo(BUILTIN_SKILL_HANDLE);
        assertThat(builtin.path("name").asText()).isEqualTo("prd-writing");
        assertThat(builtin.path("source").asInt()).isEqualTo(1);
        assertThat(builtin.path("sourceName").asText()).isEqualTo("内置");
        assertThat(builtin.path("status").asInt()).isEqualTo(1);
        assertThat(builtin.path("statusName").asText()).isEqualTo("启用");
        assertThat(builtin.path("sourcePackage").isNull()).isTrue();
        assertThat(builtin.path("version").isNull()).isTrue();
        assertThat(builtin.path("operatorId").isNull()).isTrue();
        assertThat(builtin.path("updateAvailable").isNull()).isTrue();
        assertThat(builtin.path("loadCount").isNull()).isTrue();
        assertThat(builtin.path("lastLoadedAt").isNull()).isTrue();

        // 次行：安装行——TSID 十进制串柄（两形制之二）、source/status Integer + *Name 随行、
        // 来源包＋装时 commit＋治理留痕两肢＋新版标记 true＋使用计数实值——loadCount 北向出
        // JSON string（cartisan-web 全局 Long→ToStringSerializer，同 id 口径）
        JsonNode installed = data.get(1);
        assertThat(installed.path("id").asText()).isEqualTo(SKILL_ID);
        assertThat(installed.path("source").asInt()).isEqualTo(2);
        assertThat(installed.path("sourceName").asText()).isEqualTo("安装");
        assertThat(installed.path("sourcePackage").asText()).isEqualTo("https://github.com/acme/agent-skills");
        assertThat(installed.path("version").asText()).isEqualTo("a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2");
        assertThat(installed.path("status").asInt()).isEqualTo(2);
        assertThat(installed.path("statusName").asText()).isEqualTo("停用");
        assertThat(installed.path("operatorId").asText()).isEqualTo("700200");
        assertThat(installed.path("operatorName").asText()).isEqualTo("运营·技能管理员");
        assertThat(installed.path("updateAvailable").asBoolean()).isTrue();
        assertThat(installed.path("loadCount").isTextual()).isTrue();
        assertThat(installed.path("loadCount").asText()).isEqualTo("5");
        assertThat(installed.path("lastLoadedAt").asText()).isEqualTo("2026-09-20T10:00:00");
    }

    @Test
    @DisplayName("非超管且拥有 skill:read → 详情 200，元数据 + frontmatter 自由键值 + 正文全文（审核面）镜像 provider")
    void given_nonSuperAdminWithSkillRead_when_getSkillDetail_then_200WithFrontmatterAndContent() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(SKILL_DETAIL_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.path("id").asText()).isEqualTo(SKILL_ID);
        assertThat(data.path("source").asInt()).isEqualTo(2);
        assertThat(data.path("sourceName").asText()).isEqualTo("安装");
        // frontmatter 自由键值对象逐字透传：name/description 之外的键（license）原样在场
        assertThat(data.path("frontmatter").path("name").asText()).isEqualTo("web-research");
        assertThat(data.path("frontmatter").path("license").asText()).isEqualTo("MIT");
        // 正文全文（frontmatter 剥离后）原样到达——安装审核承载面
        assertThat(data.path("content").asText()).startsWith("# Web Research");
        assertThat(data.path("content").asText()).contains("\n\n## 步骤\n\n1. 拆解问题\n2. 检索来源");
        assertThat(data.path("updateAvailable").asBoolean()).isFalse();
        // scripts/ 资源面（#253 漂移补齐）：相对路径→内容全文（审核须可读）＋使用计数实值
        // （loadCount 北向 JSON string——同 id 口径）
        assertThat(data.path("resources").path("scripts/run-tests.sh").asText())
                .isEqualTo("#!/bin/bash\nset -e\n");
        assertThat(data.path("resources").size()).isEqualTo(1);
        assertThat(data.path("loadCount").isTextual()).isTrue();
        assertThat(data.path("loadCount").asText()).isEqualTo("5");
        assertThat(data.path("lastLoadedAt").asText()).isEqualTo("2026-09-20T10:00:00");
    }

    @Test
    @DisplayName("非超管且缺少权限 → 技能两端点 403（独立权限码 skill:read，技能线 per-verb 11 码之首）")
    void given_nonSuperAdminWithoutPermission_when_skillEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(SKILLS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(SKILL_DETAIL_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问技能两端点返回 401")
    void given_unauthenticated_when_skillEndpoints_then_401() {
        assertThat(getWithToken(SKILLS_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(SKILL_DETAIL_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("技能详情下游 SKL_001（未寻址/畸形柄）→ 北向 HTTP 404 + 信封 code=7001 + message 原文（不映射）")
    void given_skl001FromDownstream_when_getSkillDetail_then_errorEnvelopePassedThrough() throws Exception {
        // 畸形/未寻址柄由 provider 裁决（admin 不预检）——mock 任一未寻址柄触发透传路径
        when(aiplatformClient.getSkill(eq("builtin:no-such-skill"))).thenThrow(
                AiplatformUpstreamException.from(
                        new OpenApiClientException(404, "{\"code\":7001,\"message\":\"技能不存在\",\"data\":null}")));

        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(SKILLS_ENDPOINT + "/builtin:no-such-skill", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 7001（SKL_001＝域码 7×1000＋1），而非映射后的 404——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(7001);
        assertThat(root.path("message").asText()).isEqualTo("技能不存在");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 技能四写操作（install/disable/enable/uninstall 四独立写码）· 权限三态 + 回执形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有四写码 → 安装/停用/启用/卸载 200，回执共形清单行且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithFourWriteCodes_when_skillActions_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithSkillWrite);

        // 安装（带命令体 repoUrl＋excludeDirs）：回执＝本次装入的条目清单（裸 List，与清单行共形），
        // 装者留痕两肢＝登录技能治理运营
        ResponseEntity<String> install = postWithToken(SKILL_INSTALL_ENDPOINT, SKILL_INSTALL_BODY, token);
        assertThat(install.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode installed = objectMapper.readTree(install.getBody()).path("data");
        assertThat(installed.isArray()).isTrue();
        assertThat(installed.size()).isEqualTo(2);
        JsonNode firstInstalled = installed.get(0);
        assertThat(firstInstalled.path("id").asText()).isEqualTo("3852300002222222");
        assertThat(firstInstalled.path("source").asInt()).isEqualTo(2);
        assertThat(firstInstalled.path("sourceName").asText()).isEqualTo("安装");
        assertThat(firstInstalled.path("sourcePackage").asText()).isEqualTo("https://github.com/acme/agent-skills");
        assertThat(firstInstalled.path("status").asInt()).isEqualTo(1);
        assertThat(firstInstalled.path("statusName").asText()).isEqualTo("启用");
        assertThat(firstInstalled.path("operatorId").asText()).isEqualTo(String.valueOf(skillWriteUserId));
        assertThat(firstInstalled.path("operatorName").asText()).isEqualTo(skillWriteUserNickname);
        // 装时快照刚落，新版标记未检查过＝JSON null 如实在场（全局 Jackson 含 null）
        assertThat(firstInstalled.path("updateAvailable").isNull()).isTrue();

        // 停用（无请求体）：回执＝翻转后清单行——停用态＋最近动作者
        ResponseEntity<String> disable = postWithToken(SKILL_DISABLE_ENDPOINT, token);
        assertThat(disable.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode disabled = objectMapper.readTree(disable.getBody()).path("data");
        assertThat(disabled.path("id").asText()).isEqualTo(SKILL_ID);
        assertThat(disabled.path("status").asInt()).isEqualTo(2);
        assertThat(disabled.path("statusName").asText()).isEqualTo("停用");
        assertThat(disabled.path("operatorId").asText()).isEqualTo(String.valueOf(skillWriteUserId));

        // 启用：可逆开关另一侧——恢复启用
        ResponseEntity<String> enable = postWithToken(SKILL_ENABLE_ENDPOINT, token);
        assertThat(enable.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(objectMapper.readTree(enable.getBody()).path("data").path("statusName").asText())
                .isEqualTo("启用");

        // 卸载（DELETE 动词）：回执＝删除前终态（确认移除了什么）
        ResponseEntity<String> uninstall = deleteWithToken(SKILL_UNINSTALL_ENDPOINT, token);
        assertThat(uninstall.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode removed = objectMapper.readTree(uninstall.getBody()).path("data");
        assertThat(removed.path("id").asText()).isEqualTo(SKILL_ID);
        assertThat(removed.path("status").asInt()).isEqualTo(1);

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头，provider 缺头必拦 SKL_009——issue #81 断言必带）：
        // == 登录技能治理运营的 id/昵称
        assertThat(capturedOperatorId.get()).isEqualTo(skillWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(skillWriteUserNickname);
    }

    @Test
    @DisplayName("仅有 skill:read（无写码）→ 四写操作 403（read ≠ 四写码）")
    void given_nonSuperAdminWithReadOnly_when_skillWriteActions_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(postWithToken(SKILL_INSTALL_ENDPOINT, SKILL_INSTALL_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(SKILL_DISABLE_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(SKILL_ENABLE_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(SKILL_UNINSTALL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且缺少权限 → 技能四写端点 403")
    void given_nonSuperAdminWithoutPermission_when_skillWriteEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(postWithToken(SKILL_INSTALL_ENDPOINT, SKILL_INSTALL_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(SKILL_DISABLE_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(SKILL_ENABLE_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(SKILL_UNINSTALL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问技能四写端点返回 401（含 DELETE 卸载）")
    void given_unauthenticated_when_skillWriteEndpoints_then_401() {
        assertThat(postWithToken(SKILL_INSTALL_ENDPOINT, SKILL_INSTALL_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(SKILL_DISABLE_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(SKILL_ENABLE_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(deleteWithToken(SKILL_UNINSTALL_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("安装下游 SKL_003（同源重复安装）→ 北向 HTTP 409 + 信封 code=7003 + message 原文（不映射）")
    void given_skl003FromDownstream_when_install_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.installSkills(any(AiplatformSkillInstallWireRequest.class))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":7003,\"message\":\"该技能仓库已安装过，不能重复安装（同源去重，更新走显式更新）\","
                                + "\"data\":null}")));

        String token = login(usernameWithSkillWrite);
        ResponseEntity<String> response = postWithToken(SKILL_INSTALL_ENDPOINT, SKILL_INSTALL_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 7003（SKL_003＝域码 7×1000＋3），而非映射后的 409——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(7003);
        assertThat(root.path("message").asText())
                .isEqualTo("该技能仓库已安装过，不能重复安装（同源去重，更新走显式更新）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("卸载下游 SKL_008（有指派在身拒卸）→ 北向 HTTP 409 + 信封 code=7008 + message 原文（不映射）")
    void given_skl008FromDownstream_when_uninstall_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.uninstallSkill(eq(SKILL_ID))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":7008,\"message\":\"技能有指派在身，先解绑再卸载\",\"data\":null}")));

        String token = login(usernameWithSkillWrite);
        ResponseEntity<String> response = deleteWithToken(SKILL_UNINSTALL_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 7008（SKL_008＝域码 7×1000＋8），而非映射后的 409——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(7008);
        assertThat(root.path("message").asText()).isEqualTo("技能有指派在身，先解绑再卸载");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 槽位指派（skill:read 读面 / skill:assign 写面，技能线 T3）· 权限三态 + 回执形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有 skill:read → 指派读面 200，{slot, skills[]} 含停用行实态（指派关系随行保留）")
    void given_nonSuperAdminWithSkillRead_when_getSlotAssignments_then_200AssignmentShapeMirrorsProvider()
            throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(SLOT_ASSIGNMENTS_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // data 为 {slot, skills[]} 单对象：slot 键原样回显（字符串路径参数透传）
        assertThat(data.path("slot").asText()).isEqualTo(SLOT_KEY);
        assertThat(data.path("skills").isArray()).isTrue();
        assertThat(data.path("skills").size()).isEqualTo(2);

        // 首行启用行——指派行集正常面（与清单行共形）
        JsonNode enabled = data.path("skills").get(0);
        assertThat(enabled.path("id").asText()).isEqualTo(SKILL_ID);
        assertThat(enabled.path("source").asInt()).isEqualTo(2);
        assertThat(enabled.path("status").asInt()).isEqualTo(1);
        assertThat(enabled.path("statusName").asText()).isEqualTo("启用");
        assertThat(enabled.path("operatorId").asText()).isEqualTo(String.valueOf(skillAssignUserId));

        // 次行停用行——「指派了但已停用」实态如实出 JSON（启停是可逆开关、指派关系随行保留；
        // 停用行不参与装配合成的裁决在 provider，admin 不过滤）；新版标记 null 如实在场
        JsonNode disabled = data.path("skills").get(1);
        assertThat(disabled.path("status").asInt()).isEqualTo(2);
        assertThat(disabled.path("statusName").asText()).isEqualTo("停用");
        assertThat(disabled.path("updateAvailable").isNull()).isTrue();
    }

    @Test
    @DisplayName("非超管且拥有 skill:assign → 指派整包替换 200，回执与 GET 同形且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithSkillAssign_when_assignSlot_then_200ReceiptSameShapeAsGet_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithSkillAssign);

        ResponseEntity<String> response = putWithToken(SLOT_ASSIGNMENTS_ENDPOINT, SLOT_ASSIGN_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 回执＝替换后读面（与 GET 同形）：slot 键＋指派行集（PUT 全量语义——skillIds 即终态）
        assertThat(data.path("slot").asText()).isEqualTo(SLOT_KEY);
        assertThat(data.path("skills").size()).isEqualTo(2);
        assertThat(data.path("skills").get(1).path("statusName").asText()).isEqualTo("停用");

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头，provider 整包替换留最近动作者、缺头必拦 SKL_009
        // ——issue #82 断言必带）：== 登录装配运营的 id/昵称
        assertThat(capturedOperatorId.get()).isEqualTo(skillAssignUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(skillAssignUserNickname);
    }

    @Test
    @DisplayName("仅有 skill:read（无 assign）→ 指派写 403；仅有 skill:assign（无 read）→ 指派读面 403（读写两码不串）")
    void given_readOrAssignOnly_when_slotAssignmentEndpoints_then_403OnTheOtherSide() {
        // 读面复用 skill:read（issue #82 验收）：read ≠ assign，写面拒
        String reader = login(usernameWithReadPermission);
        assertThat(putWithToken(SLOT_ASSIGNMENTS_ENDPOINT, SLOT_ASSIGN_BODY, reader).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        // assign 不带读面：GET 走 skill:read 拒
        String assigner = login(usernameWithSkillAssign);
        assertThat(getWithToken(SLOT_ASSIGNMENTS_ENDPOINT, assigner).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且缺少权限 → 指派两端点 403")
    void given_nonSuperAdminWithoutPermission_when_slotAssignmentEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(SLOT_ASSIGNMENTS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(SLOT_ASSIGNMENTS_ENDPOINT, SLOT_ASSIGN_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问指派两端点返回 401（含 PUT 整包替换）")
    void given_unauthenticated_when_slotAssignmentEndpoints_then_401() {
        assertThat(getWithToken(SLOT_ASSIGNMENTS_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(putWithToken(SLOT_ASSIGNMENTS_ENDPOINT, SLOT_ASSIGN_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("指派读面下游 SKL_010（未知槽位）→ 北向 HTTP 404 + 信封 code=7010 + message 原文（不映射）")
    void given_skl010FromDownstream_when_getSlotAssignments_then_errorEnvelopePassedThrough() throws Exception {
        // 未知槽位由 provider 裁决（admin 不预检 slot 字符串路径参数）
        when(aiplatformClient.getSlotAssignments(eq("unknown-slot"))).thenThrow(
                AiplatformUpstreamException.from(
                        new OpenApiClientException(404, "{\"code\":7010,\"message\":\"职能槽位不存在\",\"data\":null}")));

        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(
                SKILLS_ENDPOINT + "/assignments/unknown-slot", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 7010（SKL_010＝域码 7×1000＋10），而非映射后的 404——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(7010);
        assertThat(root.path("message").asText()).isEqualTo("职能槽位不存在");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("指派写下游 SKL_011（内置柄不可指派）→ 北向 HTTP 400 + 信封 code=7011 + message 原文（不映射）")
    void given_skl011FromDownstream_when_assignSlot_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.assignSlot(eq(SLOT_KEY), any(AiplatformSkillAssignWireRequest.class))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":7011,\"message\":\"内置技能不可指派（内置随平台发版，装配合成按配置挂载，无需指派）\","
                                + "\"data\":null}")));

        String token = login(usernameWithSkillAssign);
        ResponseEntity<String> response = putWithToken(SLOT_ASSIGNMENTS_ENDPOINT, SLOT_ASSIGN_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 7011（SKL_011＝域码 7×1000＋11），而非映射后的 400——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(7011);
        assertThat(root.path("message").asText())
                .isEqualTo("内置技能不可指派（内置随平台发版，装配合成按配置挂载，无需指派）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 显式更新＋留痕读面（skill:update 写面 / skill:read 读面，技能线 T4）· 权限三态 + 回执形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有 skill:update → 显式更新 200，回执含 from/to＋removedSkillNames＋终态行集，且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithSkillUpdate_when_update_then_200ReceiptShapeMirrorsProvider_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithSkillUpdate);

        ResponseEntity<String> response = postWithToken(SKILL_UPDATE_ENDPOINT, SKILL_UPDATE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 回执＝from/to 版本＋被移除技能名＋更新后终态行集（远端已前进代表面——issue #83 验收）
        assertThat(data.path("sourcePackage").asText()).isEqualTo("https://github.com/acme/agent-skills");
        assertThat(data.path("fromVersion").asText())
                .isEqualTo("a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2");
        assertThat(data.path("toVersion").asText())
                .isEqualTo("f6e5d4c3b2a1f6e5d4c3b2a1f6e5d4c3b2a1f6e5");
        assertThat(data.path("removedSkillNames").get(0).asText()).isEqualTo("legacy-summary");
        // 终态行集与清单行共形：首行同名行原地翻新（TSID 柄稳定＝SKILL_ID）、版本换新
        assertThat(data.path("skills").size()).isEqualTo(2);
        assertThat(data.path("skills").get(0).path("id").asText()).isEqualTo(SKILL_ID);
        assertThat(data.path("skills").get(0).path("version").asText())
                .isEqualTo("f6e5d4c3b2a1f6e5d4c3b2a1f6e5d4c3b2a1f6e5");
        assertThat(data.path("operatorId").asText()).isEqualTo(String.valueOf(skillUpdateUserId));
        assertThat(data.path("operatorName").asText()).isEqualTo(skillUpdateUserNickname);

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头，provider 显式动作必留痕、缺头必拦 SKL_009
        // ——issue #83 断言必带）：== 登录版本治理运营的 id/昵称
        assertThat(capturedOperatorId.get()).isEqualTo(skillUpdateUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(skillUpdateUserNickname);
    }

    @Test
    @DisplayName("非超管且拥有 skill:read → 留痕读面 200，裸 List 时间倒序（最近先）＋版本链衔接")
    void given_nonSuperAdminWithSkillRead_when_updateTraces_then_200TraceListMirrorsProvider()
            throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(
                SKILL_UPDATE_TRACES_ENDPOINT + "?sourcePackage=https://github.com/acme/agent-skills", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // data 为裸 List（append-only 时间倒序——最近先；装时版本经链条首个 from 可回溯）
        assertThat(data.isArray()).isTrue();
        assertThat(data.size()).isEqualTo(2);
        JsonNode latest = data.get(0);
        assertThat(latest.path("sourcePackage").asText()).isEqualTo("https://github.com/acme/agent-skills");
        assertThat(latest.path("fromVersion").asText())
                .isEqualTo("a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2");
        assertThat(latest.path("toVersion").asText())
                .isEqualTo("f6e5d4c3b2a1f6e5d4c3b2a1f6e5d4c3b2a1f6e5");
        assertThat(latest.path("operatorId").asText()).isEqualTo(String.valueOf(skillUpdateUserId));
        assertThat(latest.path("operatedAt").asText()).isEqualTo("2026-09-22T14:30:00");
        // 版本链衔接：次条 toVersion＝首条 fromVersion（append-only 链可回溯装时版本）
        assertThat(data.get(1).path("toVersion").asText()).isEqualTo(latest.path("fromVersion").asText());
    }

    @Test
    @DisplayName("仅有 skill:read（无 update）→ 更新写 403；仅有 skill:update（无 read）→ 留痕读面 403（读写两码不串）")
    void given_readOrUpdateOnly_when_updateEndpoints_then_403OnTheOtherSide() {
        // 更新写面独立 skill:update（issue #83 验收）：read ≠ update，写面拒
        String reader = login(usernameWithReadPermission);
        assertThat(postWithToken(SKILL_UPDATE_ENDPOINT, SKILL_UPDATE_BODY, reader).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        // update 不带读面：GET 留痕读面走 skill:read 拒
        String updater = login(usernameWithSkillUpdate);
        assertThat(getWithToken(
                SKILL_UPDATE_TRACES_ENDPOINT + "?sourcePackage=https://github.com/acme/agent-skills",
                updater).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且缺少权限 → 更新写面/留痕读面 403")
    void given_nonSuperAdminWithoutPermission_when_updateEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(postWithToken(SKILL_UPDATE_ENDPOINT, SKILL_UPDATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(
                SKILL_UPDATE_TRACES_ENDPOINT + "?sourcePackage=https://github.com/acme/agent-skills",
                token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问更新写面/留痕读面返回 401（含 POST 显式更新）")
    void given_unauthenticated_when_updateEndpoints_then_401() {
        assertThat(postWithToken(SKILL_UPDATE_ENDPOINT, SKILL_UPDATE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(
                SKILL_UPDATE_TRACES_ENDPOINT + "?sourcePackage=https://github.com/acme/agent-skills",
                null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("更新写下游 SKL_013（移除项有指派在身整体拒）→ 北向 HTTP 409 + 信封 code=7013 + message 原文（不映射）")
    void given_skl013FromDownstream_when_update_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.updateSkills(any(AiplatformSkillUpdateWireRequest.class))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":7013,\"message\":\"更新将移除有指派在身的技能，先解绑再更新\",\"data\":null}")));

        String token = login(usernameWithSkillUpdate);
        ResponseEntity<String> response = postWithToken(SKILL_UPDATE_ENDPOINT, SKILL_UPDATE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 7013（SKL_013＝域码 7×1000＋13），而非映射后的 409——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(7013);
        assertThat(root.path("message").asText()).isEqualTo("更新将移除有指派在身的技能，先解绑再更新");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("留痕读面下游 SKL_014（来源包空/缺）→ 北向 HTTP 400 + 信封 code=7014 + message 原文（可选绑定不前置拦截）")
    void given_skl014FromDownstream_when_updateTracesWithoutParam_then_errorEnvelopePassedThrough() throws Exception {
        // sourcePackage 可选绑定（spec #79：admin 不在绑定层前置拦截）——缺参直出 provider，
        // provider 手工校验出 400 SKL_014 原样透传
        when(aiplatformClient.listSkillUpdateTraces(isNull())).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":7014,\"message\":\"来源包标识不能为空（取清单行 sourcePackage 值）\",\"data\":null}")));

        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(SKILL_UPDATE_TRACES_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 7014（SKL_014＝域码 7×1000＋14），而非映射后的 400——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(7014);
        assertThat(root.path("message").asText()).isEqualTo("来源包标识不能为空（取清单行 sourcePackage 值）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 智能体配置（agent-config:read 读面+留痕读面 / agent-config:update 写面，技能线 T5）· 权限三态 + 回执形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有 agent-config:read → 配置读面 200，23 件字段名与顺序逐字段对齐 provider，生效值/覆盖标记/默认预览/工具开关/安全审核/生成上限/最近写者镜像")
    void given_nonSuperAdminWithAgentConfigRead_when_getConfig_then_200ConfigShapeMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(AGENT_CONFIG_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 北向响应字段名与顺序＝provider swagger 的 BackofficeAgentConfigResponse 23 件精确
        // 相等——多一件少一件换序都红：模型路由/验证/生成形态/决策提示四族已删不得回潮，
        // 旧名 modelId 一族不得残留
        assertThat(data.fieldNames()).toIterable().containsExactly(
                "agentKey", "agentName", "systemPrompt", "modelConfigKey",
                "systemPromptOverridden", "modelConfigKeyOverridden",
                "defaultSystemPrompt", "defaultModelConfigKey",
                "webSearchEnabled", "fetchUrlEnabled",
                "safetyCheckEnabled",
                "roundsLimit", "durationLimitMinutes", "promptTokensLimit",
                "roundsLimitOverridden", "durationLimitMinutesOverridden",
                "promptTokensLimitOverridden",
                "defaultRoundsLimit", "defaultDurationLimitMinutes", "defaultPromptTokensLimit",
                "operatorId", "operatorName", "updatedAt");
        // 键两肢（稳定键 + 展示名 provider 自带 *Name）
        assertThat(data.path("agentKey").asText()).isEqualTo(AGENT_KEY);
        assertThat(data.path("agentName").asText()).isEqualTo("主智能体");
        // 生效值＝库覆盖（装配实取值）＋覆盖标记 true×2——「现在跑的是覆盖」；modelConfigKey
        // 语义＝模型配置语义键（ADR-0031）
        assertThat(data.path("systemPrompt").asText()).startsWith("你是英语学习助手的主智能体");
        assertThat(data.path("modelConfigKey").asText()).isEqualTo("pro");
        assertThat(data.path("systemPromptOverridden").asBoolean()).isTrue();
        assertThat(data.path("modelConfigKeyOverridden").asBoolean()).isTrue();
        // 枚举默认预览（清空覆盖即落此值——恢复默认前可先看落点）
        assertThat(data.path("defaultSystemPrompt").asText()).contains("枚举默认全文");
        assertThat(data.path("defaultModelConfigKey").asText()).isEqualTo("flash");
        // 增强工具开关存储态（一开一关代表面）＋内容安全审核开关（#714 关代表面）
        assertThat(data.path("webSearchEnabled").asBoolean()).isTrue();
        assertThat(data.path("fetchUrlEnabled").asBoolean()).isFalse();
        assertThat(data.path("safetyCheckEnabled").asBoolean()).isFalse();
        // 生成上限三件（#669）：生效值＋覆盖标记 true×3＋代码缺省预览；int64 出 JSON number
        // （不套 Long→ToStringSerializer 字符串口径）
        assertThat(data.path("roundsLimit").isNumber()).isTrue();
        assertThat(data.path("roundsLimit").asInt()).isEqualTo(300);
        assertThat(data.path("durationLimitMinutes").asInt()).isEqualTo(240);
        assertThat(data.path("promptTokensLimit").isNumber()).isTrue();
        assertThat(data.path("promptTokensLimit").asLong()).isEqualTo(400000000L);
        assertThat(data.path("roundsLimitOverridden").asBoolean()).isTrue();
        assertThat(data.path("durationLimitMinutesOverridden").asBoolean()).isTrue();
        assertThat(data.path("promptTokensLimitOverridden").asBoolean()).isTrue();
        assertThat(data.path("defaultRoundsLimit").asInt()).isEqualTo(0);
        assertThat(data.path("defaultDurationLimitMinutes").asInt()).isEqualTo(180);
        assertThat(data.path("defaultPromptTokensLimit").isNumber()).isTrue();
        assertThat(data.path("defaultPromptTokensLimit").asLong()).isEqualTo(500000000L);
        // 最近写者两肢＋写入时刻
        assertThat(data.path("operatorId").asText()).isEqualTo("700200");
        assertThat(data.path("operatorName").asText()).isEqualTo("运营·技能管理员");
        assertThat(data.path("updatedAt").asText()).isEqualTo("2026-09-22T14:30:00");
    }

    @Test
    @DisplayName("非超管且拥有 agent-config:read → 留痕读面 200，裸 List 时间倒序 + 每痕 20 件字段名与顺序对齐 provider（null 两侧）")
    void given_nonSuperAdminWithAgentConfigRead_when_traces_then_200TraceListMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(AGENT_CONFIG_TRACES_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // data 为裸 List（append-only 时间倒序——最近先；留痕不随任何动作删除）
        assertThat(data.isArray()).isTrue();
        assertThat(data.size()).isEqualTo(2);

        // 每痕字段名与顺序＝provider swagger 的 BackofficeAgentConfigTraceResponse 20 件精确
        // 相等——模型路由/验证/生成形态/决策提示四族的留痕面已删不得回潮
        assertThat(data.get(0).fieldNames()).toIterable().containsExactly(
                "id", "oldSystemPrompt", "oldModelConfigKey", "oldWebSearchEnabled", "oldFetchUrlEnabled",
                "oldSafetyCheckEnabled", "oldRoundsLimit", "oldDurationLimitMinutes", "oldPromptTokensLimit",
                "newSystemPrompt", "newModelConfigKey", "newWebSearchEnabled", "newFetchUrlEnabled",
                "newSafetyCheckEnabled", "newRoundsLimit", "newDurationLimitMinutes", "newPromptTokensLimit",
                "operatorId", "operatorName", "operatedAt");

        // 首条最近（清空覆盖变更）：new prompt/配置/上限三件 null＝本次清空回落枚举默认或代码
        // 缺省（如实出 JSON null——全局 Jackson 含 null）；old 快照＝回滚写回依据
        JsonNode latest = data.get(0);
        assertThat(latest.path("id").asText()).isEqualTo("3900000002222222");
        assertThat(latest.path("oldSystemPrompt").asText()).isEqualTo("首次覆盖 prompt 全文");
        assertThat(latest.path("oldModelConfigKey").asText()).isEqualTo("pro");
        assertThat(latest.path("oldWebSearchEnabled").asBoolean()).isTrue();
        assertThat(latest.path("oldFetchUrlEnabled").asBoolean()).isFalse();
        assertThat(latest.path("oldSafetyCheckEnabled").asBoolean()).isFalse();
        assertThat(latest.path("oldRoundsLimit").asInt()).isEqualTo(300);
        assertThat(latest.path("oldDurationLimitMinutes").asInt()).isEqualTo(240);
        assertThat(latest.path("oldPromptTokensLimit").isNumber()).isTrue();
        assertThat(latest.path("oldPromptTokensLimit").asLong()).isEqualTo(400000000L);
        assertThat(latest.path("newSystemPrompt").isNull()).isTrue();
        assertThat(latest.path("newModelConfigKey").isNull()).isTrue();
        assertThat(latest.path("newWebSearchEnabled").asBoolean()).isTrue();
        assertThat(latest.path("newFetchUrlEnabled").asBoolean()).isTrue();
        assertThat(latest.path("newSafetyCheckEnabled").asBoolean()).isTrue();
        assertThat(latest.path("newRoundsLimit").isNull()).isTrue();
        assertThat(latest.path("newDurationLimitMinutes").isNull()).isTrue();
        assertThat(latest.path("newPromptTokensLimit").isNull()).isTrue();
        assertThat(latest.path("operatorId").asText()).isEqualTo(String.valueOf(agentConfigUpdateUserId));
        assertThat(latest.path("operatedAt").asText()).isEqualTo("2026-09-22T14:30:00");

        // 次条更早（首次配置）：old prompt/配置/上限三件 null＝此前即缺省回落（回滚即把 null
        // 写回）——留痕链衔接：次条 new＝首条 old（append-only 时间线诚实可查）
        JsonNode earlier = data.get(1);
        assertThat(earlier.path("oldSystemPrompt").isNull()).isTrue();
        assertThat(earlier.path("oldModelConfigKey").isNull()).isTrue();
        assertThat(earlier.path("oldSafetyCheckEnabled").asBoolean()).isTrue();
        assertThat(earlier.path("oldRoundsLimit").isNull()).isTrue();
        assertThat(earlier.path("oldDurationLimitMinutes").isNull()).isTrue();
        assertThat(earlier.path("oldPromptTokensLimit").isNull()).isTrue();
        assertThat(earlier.path("newSystemPrompt").asText()).isEqualTo("首次覆盖 prompt 全文");
        assertThat(earlier.path("newModelConfigKey").asText()).isEqualTo("pro");
        assertThat(earlier.path("newWebSearchEnabled").asBoolean()).isTrue();
        assertThat(earlier.path("newFetchUrlEnabled").asBoolean()).isFalse();
        assertThat(earlier.path("newSafetyCheckEnabled").asBoolean()).isFalse();
        assertThat(earlier.path("newRoundsLimit").asInt()).isEqualTo(300);
        assertThat(earlier.path("newDurationLimitMinutes").asInt()).isEqualTo(240);
        assertThat(earlier.path("newPromptTokensLimit").isNumber()).isTrue();
        assertThat(earlier.path("newPromptTokensLimit").asLong()).isEqualTo(400000000L);
    }

    @Test
    @DisplayName("非超管且拥有 agent-config:update → 全量写 200，回执与 GET 同形且 RequestContext 透传登录 operator，新字段原样抵达出站 wire")
    void given_nonSuperAdminWithAgentConfigUpdate_when_update_then_200ReceiptSameShapeAsGet_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithAgentConfigUpdate);

        ResponseEntity<String> response = putWithToken(AGENT_CONFIG_ENDPOINT, AGENT_CONFIG_UPDATE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 回执＝写入后读面（与 GET 同形——provider 落库后重读同一视图）：覆盖行代表面，
        // 最近写者＝登录智能体配置运营（provider 落痕口径：值面有动必落痕）
        assertThat(data.fieldNames()).toIterable().containsExactly(
                "agentKey", "agentName", "systemPrompt", "modelConfigKey",
                "systemPromptOverridden", "modelConfigKeyOverridden",
                "defaultSystemPrompt", "defaultModelConfigKey",
                "webSearchEnabled", "fetchUrlEnabled",
                "safetyCheckEnabled",
                "roundsLimit", "durationLimitMinutes", "promptTokensLimit",
                "roundsLimitOverridden", "durationLimitMinutesOverridden",
                "promptTokensLimitOverridden",
                "defaultRoundsLimit", "defaultDurationLimitMinutes", "defaultPromptTokensLimit",
                "operatorId", "operatorName", "updatedAt");
        assertThat(data.path("agentKey").asText()).isEqualTo(AGENT_KEY);
        assertThat(data.path("systemPromptOverridden").asBoolean()).isTrue();
        assertThat(data.path("modelConfigKey").asText()).isEqualTo("pro");
        assertThat(data.path("modelConfigKeyOverridden").asBoolean()).isTrue();
        assertThat(data.path("defaultModelConfigKey").asText()).isEqualTo("flash");
        assertThat(data.path("fetchUrlEnabled").asBoolean()).isFalse();
        assertThat(data.path("safetyCheckEnabled").asBoolean()).isFalse();
        assertThat(data.path("roundsLimit").asInt()).isEqualTo(300);
        assertThat(data.path("durationLimitMinutes").asInt()).isEqualTo(240);
        assertThat(data.path("promptTokensLimit").asLong()).isEqualTo(400000000L);
        assertThat(data.path("roundsLimitOverridden").asBoolean()).isTrue();
        assertThat(data.path("promptTokensLimitOverridden").asBoolean()).isTrue();
        assertThat(data.path("operatorId").asText()).isEqualTo(String.valueOf(agentConfigUpdateUserId));
        assertThat(data.path("operatorName").asText()).isEqualTo(agentConfigUpdateUserNickname);

        // 全量写透传：北向 8 字段 → 出站 wire 8 字段逐字段一致（新字段值原样抵达、不当缺省丢弃）
        assertThat(capturedAgentConfigUpdate.get()).isEqualTo(new AiplatformAgentConfigUpdateWireRequest(
                "你是英语学习助手的主智能体：先判意图，再编排执行体。", "pro", true, false, false,
                new BigDecimal("300"), new BigDecimal("240"), new BigDecimal("400000000")));

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头，provider 配置变更必留痕、缺头必拦 PRJ_034
        // ——issue #84 断言必带）：== 登录智能体配置运营的 id/昵称
        assertThat(capturedOperatorId.get()).isEqualTo(agentConfigUpdateUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(agentConfigUpdateUserNickname);
    }

    @Test
    @DisplayName("全量写缺省新字段 → 出站 wire 新字段为 null（原样透传、BFF 不用 current 值回填）")
    void given_updateBodyWithoutNewFields_when_update_then_wireCarriesNullNotCurrentBackfill() throws Exception {
        String token = login(usernameWithAgentConfigUpdate);

        ResponseEntity<String> response = putWithToken(
                AGENT_CONFIG_ENDPOINT, AGENT_CONFIG_UPDATE_MINIMAL_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // 当前读面有覆盖值（agentConfigWire：safetyCheck false、上限 300/240/4 亿）——但请求体
        // 未带新字段，出站 wire 必须是 null（provider 会回落缺省：开关 true、上限代码缺省），
        // 钉死 BFF 不做服务端回填（PUT 全量语义：缺省值会改写状态，调用方需先读后写）
        assertThat(capturedAgentConfigUpdate.get()).isEqualTo(new AiplatformAgentConfigUpdateWireRequest(
                "新 prompt", null, null, null, null, null, null, null));
    }

    @Test
    @DisplayName("仅有 agent-config:read（无 update）→ 全量写 403；仅有 agent-config:update（无 read）→ 读面/留痕读面 403（读写两码不串）")
    void given_readOrUpdateOnly_when_agentConfigEndpoints_then_403OnTheOtherSide() {
        // 写面独立 agent-config:update（issue #84 高敏感独立授权面）：read ≠ update，写面拒
        String reader = login(usernameWithReadPermission);
        assertThat(putWithToken(AGENT_CONFIG_ENDPOINT, AGENT_CONFIG_UPDATE_BODY, reader).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        // update 不带读面：GET 配置读面与留痕读面走 agent-config:read 拒
        String updater = login(usernameWithAgentConfigUpdate);
        assertThat(getWithToken(AGENT_CONFIG_ENDPOINT, updater).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(AGENT_CONFIG_TRACES_ENDPOINT, updater).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且缺少权限 → 智能体配置三端点 403")
    void given_nonSuperAdminWithoutPermission_when_agentConfigEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(AGENT_CONFIG_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(AGENT_CONFIG_ENDPOINT, AGENT_CONFIG_UPDATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(AGENT_CONFIG_TRACES_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问智能体配置三端点返回 401（含 PUT 全量写）")
    void given_unauthenticated_when_agentConfigEndpoints_then_401() {
        assertThat(getWithToken(AGENT_CONFIG_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(putWithToken(AGENT_CONFIG_ENDPOINT, AGENT_CONFIG_UPDATE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(AGENT_CONFIG_TRACES_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("读面下游 PRJ_033（两座以外智能体键——已退役的 designer / 边缘键均不属本面）→ 北向 HTTP 404 + 信封 code=4033 + message 原文（不映射）")
    void given_prj033FromDownstream_when_getConfig_then_errorEnvelopePassedThrough() throws Exception {
        // 两座以外 agentKey 由 provider 裁决（admin 不预检 agentKey 字符串路径参数——与平台
        // 行为一致：designer 随设计线退役，走两座端点即 404）
        when(aiplatformClient.getAgentConfig(eq("designer"))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":4033,\"message\":\"智能体不存在（运营配置面只有 main/executor 两座智能体）\","
                                + "\"data\":null}")));

        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(AGENT_CONFIGS_ENDPOINT + "/designer", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 4033（PRJ_033＝域码 4×1000＋33），而非映射后的 404——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(4033);
        assertThat(root.path("message").asText())
                .isEqualTo("智能体不存在（运营配置面只有 main/executor 两座智能体）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("全量写下游 PRJ_034（操作者缺头——配置变更必留痕）→ 北向 HTTP 400 + 信封 code=4034 + message 原文（不映射）")
    void given_prj034FromDownstream_when_update_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.updateAgentConfig(eq(AGENT_KEY), any(AiplatformAgentConfigUpdateWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":4034,\"message\":\"操作者不能为空\",\"data\":null}")));

        String token = login(usernameWithAgentConfigUpdate);
        ResponseEntity<String> response = putWithToken(AGENT_CONFIG_ENDPOINT, AGENT_CONFIG_UPDATE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 4034（PRJ_034＝域码 4×1000＋34），而非映射后的 400——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(4034);
        assertThat(root.path("message").asText()).isEqualTo("操作者不能为空");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("全量写下游 PRJ_093（生成上限小数——平台整性校验）→ 北向 HTTP 400 + 信封 code=4093 + message 原文（不映射）")
    void given_prj093FromDownstream_when_update_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.updateAgentConfig(eq(AGENT_KEY), any(AiplatformAgentConfigUpdateWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":4093,\"message\":\"生成上限写法不对：轮数上限收到 1.5——必须是整数（不限写 0、清空不传）\","
                                + "\"data\":null}")));

        String token = login(usernameWithAgentConfigUpdate);
        ResponseEntity<String> response = putWithToken(AGENT_CONFIG_ENDPOINT,
                "{\"systemPrompt\":null,\"modelConfigKey\":null,\"webSearchEnabled\":null,"
                        + "\"fetchUrlEnabled\":null,\"safetyCheckEnabled\":null,\"roundsLimit\":1.5,"
                        + "\"durationLimitMinutes\":null,\"promptTokensLimit\":null}", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 小数经 BigDecimal 原样出站到 provider，由平台拒并返回 400 + 数字业务码 4093
        // （PRJ_093＝域码 4×1000＋93）——admin 不预校验不映射
        ArgumentCaptor<AiplatformAgentConfigUpdateWireRequest> captor =
                ArgumentCaptor.forClass(AiplatformAgentConfigUpdateWireRequest.class);
        verify(aiplatformClient).updateAgentConfig(eq(AGENT_KEY), captor.capture());
        assertThat(captor.getValue().roundsLimit()).isEqualByComparingTo("1.5");
        assertThat(root.path("code").asInt()).isEqualTo(4093);
        assertThat(root.path("message").asText())
                .isEqualTo("生成上限写法不对：轮数上限收到 1.5——必须是整数（不限写 0、清空不传）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 边缘调用点配置（edge 三端点复用 agent-config 两码——读面/留痕读面 read、写面 update，零新码）· 权限三态 + 回执形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有 agent-config:read → 边缘配置读面 200，8 件字段名与顺序逐字段对齐 provider，配置键生效值/覆盖标记/缺省预览/最近写者镜像（refinement 新增点接通）")
    void given_nonSuperAdminWithAgentConfigRead_when_getEdgeModelConfig_then_200EdgeShapeMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(EDGE_MODEL_CONFIG_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 北向响应字段名与顺序＝provider swagger 的 BackofficeEdgeModelConfigResponse 8 件
        // 精确相等——旧名 modelId 一族不得残留
        assertThat(data.fieldNames()).toIterable().containsExactly(
                "agentKey", "agentName", "modelConfigKey", "modelConfigKeyOverridden",
                "defaultModelConfigKey", "operatorId", "operatorName", "updatedAt");
        // 值面仅配置键一件（#366 同表收编——无 prompt/工具开关）：键两肢＋生效配置键＝
        // 库覆盖 pro（覆盖标记 true）＋代码缺省预览 flash（AgentEdgePoint 定死）＋写者两肢＋时刻
        assertThat(data.path("agentKey").asText()).isEqualTo(EDGE_KEY);
        assertThat(data.path("agentName").asText()).isEqualTo("候选经验提炼");
        assertThat(data.path("modelConfigKey").asText()).isEqualTo("pro");
        assertThat(data.path("modelConfigKeyOverridden").asBoolean()).isTrue();
        assertThat(data.path("defaultModelConfigKey").asText()).isEqualTo("flash");
        assertThat(data.path("operatorId").asText()).isEqualTo("700210");
        assertThat(data.path("operatorName").asText()).isEqualTo("运营·智能体管理员");
        assertThat(data.path("updatedAt").asText()).isEqualTo("2026-11-01T10:15:00");
    }

    @Test
    @DisplayName("非超管且拥有 agent-config:read → 边缘配置留痕读面 200，快照列与两座同形（配置列之外恒缺省态）")
    void given_nonSuperAdminWithAgentConfigRead_when_edgeTraces_then_200TraceListMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(EDGE_MODEL_TRACES_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // data 为裸 List（append-only 时间倒序——最近先）；只有配置列在动（首条 flash→pro），
        // prompt null、两开关恒 true＝边缘行结构性缺省态
        assertThat(data.isArray()).isTrue();
        assertThat(data.size()).isEqualTo(2);

        JsonNode latest = data.get(0);
        assertThat(latest.path("id").asText()).isEqualTo("3900000003333333");
        assertThat(latest.path("oldModelConfigKey").asText()).isEqualTo("flash");
        assertThat(latest.path("newModelConfigKey").asText()).isEqualTo("pro");
        assertThat(latest.path("oldSystemPrompt").isNull()).isTrue();
        assertThat(latest.path("newSystemPrompt").isNull()).isTrue();
        assertThat(latest.path("oldWebSearchEnabled").asBoolean()).isTrue();
        assertThat(latest.path("newFetchUrlEnabled").asBoolean()).isTrue();
        // #714／#669 新增留痕件在边缘行恒缺省态：安全审核 true、生成上限三件 null
        assertThat(latest.path("oldSafetyCheckEnabled").asBoolean()).isTrue();
        assertThat(latest.path("newSafetyCheckEnabled").asBoolean()).isTrue();
        assertThat(latest.path("oldRoundsLimit").isNull()).isTrue();
        assertThat(latest.path("newRoundsLimit").isNull()).isTrue();
        assertThat(latest.path("oldDurationLimitMinutes").isNull()).isTrue();
        assertThat(latest.path("newDurationLimitMinutes").isNull()).isTrue();
        assertThat(latest.path("oldPromptTokensLimit").isNull()).isTrue();
        assertThat(latest.path("newPromptTokensLimit").isNull()).isTrue();
        assertThat(latest.path("operatorId").asText()).isEqualTo("700210");

        // 次条更早（首次配置）：old 配置 null＝此前即代码缺省 flash——留痕链衔接（次条
        // new flash＝首条 old）
        JsonNode earlier = data.get(1);
        assertThat(earlier.path("oldModelConfigKey").isNull()).isTrue();
        assertThat(earlier.path("newModelConfigKey").asText()).isEqualTo("flash");
    }

    @Test
    @DisplayName("非超管且拥有 agent-config:update → 边缘配置写 200，回执与 GET 同形且 RequestContext 透传登录 operator（复用写码零新码）")
    void given_nonSuperAdminWithAgentConfigUpdate_when_updateEdgeModel_then_200ReceiptSameShapeAndOperatorCarried()
            throws Exception {
        String token = login(usernameWithAgentConfigUpdate);

        ResponseEntity<String> response = putWithToken(EDGE_MODEL_CONFIG_ENDPOINT, EDGE_MODEL_UPDATE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 回执＝写入后读面（与 GET 同形）：最近写者＝登录智能体配置运营（provider 落痕口径：
        // 值面有动必落痕）——edge 写口复用 agent-config:update 码（issue #112 验收：零新码）
        assertThat(data.fieldNames()).toIterable().containsExactly(
                "agentKey", "agentName", "modelConfigKey", "modelConfigKeyOverridden",
                "defaultModelConfigKey", "operatorId", "operatorName", "updatedAt");
        assertThat(data.path("agentKey").asText()).isEqualTo(EDGE_KEY);
        assertThat(data.path("modelConfigKey").asText()).isEqualTo("pro");
        assertThat(data.path("modelConfigKeyOverridden").asBoolean()).isTrue();
        assertThat(data.path("operatorId").asText()).isEqualTo(String.valueOf(agentConfigUpdateUserId));
        assertThat(data.path("operatorName").asText()).isEqualTo(agentConfigUpdateUserNickname);

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头，provider 配置变更必留痕、缺头必拦 PRJ_034）
        assertThat(capturedOperatorId.get()).isEqualTo(agentConfigUpdateUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(agentConfigUpdateUserNickname);
    }

    @Test
    @DisplayName("仅有 agent-config:read（无 update）→ 边缘写 403；仅有 agent-config:update（无 read）→ 边缘读面/留痕读面 403（edge 复用两码读写不串）")
    void given_readOrUpdateOnly_when_edgeEndpoints_then_403OnTheOtherSide() {
        // edge 三端点复用 agent-config 两码（issue #112 验收：零新码）——读写分权行为与两座一致
        String reader = login(usernameWithReadPermission);
        assertThat(putWithToken(EDGE_MODEL_CONFIG_ENDPOINT, EDGE_MODEL_UPDATE_BODY, reader).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        String updater = login(usernameWithAgentConfigUpdate);
        assertThat(getWithToken(EDGE_MODEL_CONFIG_ENDPOINT, updater).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(EDGE_MODEL_TRACES_ENDPOINT, updater).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且缺少权限 → 边缘调用点三端点 403")
    void given_nonSuperAdminWithoutPermission_when_edgeEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(EDGE_MODEL_CONFIG_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(EDGE_MODEL_CONFIG_ENDPOINT, EDGE_MODEL_UPDATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(EDGE_MODEL_TRACES_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问边缘调用点三端点返回 401（含 PUT 配置写）")
    void given_unauthenticated_when_edgeEndpoints_then_401() {
        assertThat(getWithToken(EDGE_MODEL_CONFIG_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(putWithToken(EDGE_MODEL_CONFIG_ENDPOINT, EDGE_MODEL_UPDATE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(EDGE_MODEL_TRACES_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("边缘读面下游 PRJ_064（未知边缘键——含已退场的 precheck，配置面只有四点）→ 北向 HTTP 404 + 信封 code=4064 + message 原文（不映射）")
    void given_prj064FromDownstream_when_getEdgeModelConfig_then_errorEnvelopePassedThrough() throws Exception {
        // 已退场的 precheck 等未知键由 provider 裁决（admin 不预检 edgeKey 字符串路径参数、
        // 不内置键域清单——预检边缘点退役后自然 404，与平台行为一致）
        when(aiplatformClient.getEdgeModelConfig(eq("precheck"))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":4064,\"message\":\"边缘调用点不存在（配置面只有 naming/compaction/classification/refinement 四点）\","
                                + "\"data\":null}")));

        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(AGENT_CONFIGS_ENDPOINT + "/edge/precheck", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 4064（PRJ_064＝域码 4×1000＋64），而非映射后的 404——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(4064);
        assertThat(root.path("message").asText()).isEqualTo(
                "边缘调用点不存在（配置面只有 naming/compaction/classification/refinement 四点）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("边缘写下游 PRJ_075（配置键停用——即时校验负例）→ 北向 HTTP 400 + 信封 code=4075 + message 原文（不映射）")
    void given_prj075FromDownstream_when_updateEdgeModel_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.updateEdgeModel(eq(EDGE_KEY), any(AiplatformEdgeModelUpdateWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":4075,\"message\":\"绑定的模型配置已停用：doubao-flagship（启用该配置或改绑其他配置）\","
                                + "\"data\":null}")));

        String token = login(usernameWithAgentConfigUpdate);
        ResponseEntity<String> response = putWithToken(EDGE_MODEL_CONFIG_ENDPOINT,
                "{\"modelConfigKey\":\"doubao-flagship\"}", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 4075（PRJ_075＝域码 4×1000＋75）——错值配置键写不进去
        // （#367 即时校验：不再靠留痕回滚兜底）
        assertThat(root.path("code").asInt()).isEqualTo(4075);
        assertThat(root.path("message").asText())
                .isEqualTo("绑定的模型配置已停用：doubao-flagship（启用该配置或改绑其他配置）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 工具面（agent-tool:read 清单读面 / agent-tool:toggle 开关写面，技能线 T6；#721 两槽位，issue #156）· 权限三态 + 回执形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有 agent-tool:read → 工具面清单 200，main＋executor 两槽位 × kind × 挂载态镜像 provider（裸 List 不分页，subagent 槽不回潮）")
    void given_nonSuperAdminWithAgentToolRead_when_listToolSlots_then_200InventoryMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(AGENT_TOOLS_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // data 为裸 List（有界——无 PageResponse 信封，不造分页）；槽位行字段三件按 provider
        // swagger 声明序
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.isArray()).isTrue();
        assertThat(data.size()).isEqualTo(2);
        assertThat(data.get(0).fieldNames()).toIterable().containsExactly("slot", "slotName", "tools");

        // #721 起两槽均有实行集：main（主智能体）＋executor（生成内核 run 执行体）——
        // 已拆的 subagent 槽不回潮
        assertThat(data.get(0).path("slot").asText()).isEqualTo("main");
        assertThat(data.get(0).path("slotName").asText()).isEqualTo("主智能体");

        // main 槽：骨架恒挂载（enabled true）＋增强两件一关一开（关＝在册但退出装配面——
        // fetch_url false 代表面；kind 类别名原样透传不映射）；工具行字段四件
        JsonNode mainTools = data.get(0).path("tools");
        assertThat(mainTools.size()).isEqualTo(4);
        assertThat(mainTools.get(0).fieldNames()).toIterable()
                .containsExactly("name", "kind", "enabled", "description");
        assertThat(mainTools.get(0).path("name").asText()).isEqualTo("ask_user");
        assertThat(mainTools.get(0).path("kind").asText()).isEqualTo("SKELETON");
        assertThat(mainTools.get(0).path("enabled").asBoolean()).isTrue();
        JsonNode fetchUrl = mainTools.get(2);
        assertThat(fetchUrl.path("kind").asText()).isEqualTo("ENHANCEMENT");
        assertThat(fetchUrl.path("enabled").asBoolean()).isFalse();
        assertThat(mainTools.get(3).path("name").asText()).isEqualTo(TOOL_NAME);
        assertThat(mainTools.get(3).path("enabled").asBoolean()).isTrue();

        // executor 槽：生成内核同名增强两件（fetch_url、web_search）开态——与 main 行
        // fetch_url 关态各自独立（原样透传不合并）
        JsonNode executor = data.get(1);
        assertThat(executor.fieldNames()).toIterable().containsExactly("slot", "slotName", "tools");
        assertThat(executor.path("slot").asText()).isEqualTo(AGENT_TOOL_SLOT);
        assertThat(executor.path("slotName").asText()).isEqualTo("run 执行体");
        JsonNode executorTools = executor.path("tools");
        assertThat(executorTools.size()).isEqualTo(2);
        assertThat(executorTools.get(0).fieldNames()).toIterable()
                .containsExactly("name", "kind", "enabled", "description");
        assertThat(executorTools.get(0).path("name").asText()).isEqualTo("fetch_url");
        assertThat(executorTools.get(0).path("kind").asText()).isEqualTo("ENHANCEMENT");
        assertThat(executorTools.get(0).path("enabled").asBoolean()).isTrue();
        assertThat(executorTools.get(0).path("description").asText()).contains("生成内核读网页");
        assertThat(executorTools.get(1).path("name").asText()).isEqualTo(TOOL_NAME);
        assertThat(executorTools.get(1).path("enabled").asBoolean()).isTrue();
        assertThat(executorTools.get(1).path("description").asText()).contains("生成内核联网搜索");
    }

    @Test
    @DisplayName("非超管且拥有 agent-tool:toggle → 按槽位开关 200（共用 toggle 码零新码），回执=生成内核工具行且 requestContext 透传登录 operator")
    void given_nonSuperAdminWithAgentToolToggle_when_toggleInSlot_then_200ExecutorReceipt_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithAgentToolToggle);

        ResponseEntity<String> response = putWithToken(
                AGENT_TOOL_SLOT_TOGGLE_ENDPOINT, AGENT_TOOL_TOGGLE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 回执＝生成内核槽开关后工具行（与清单 executor 行嵌套元素同形）：四件绑定
        assertThat(data.path("name").asText()).isEqualTo(TOOL_NAME);
        assertThat(data.path("kind").asText()).isEqualTo("ENHANCEMENT");
        assertThat(data.path("enabled").asBoolean()).isFalse();
        assertThat(data.path("description").asText()).contains("生成内核联网搜索");

        // 按槽位写口出站携带 slot=executor 与 toolName 路径参数，命令体 {enabled:false} 映射到位
        verify(aiplatformClient).toggleAgentToolInSlot(eq(AGENT_TOOL_SLOT), eq(TOOL_NAME),
                argThat(wire -> wire != null && Boolean.FALSE.equals(wire.enabled())));
        assertThat(capturedOperatorId.get()).isEqualTo(agentToolToggleUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(agentToolToggleUserNickname);
    }

    @Test
    @DisplayName("仅有 agent-config:read → 槽位开关写 403；仅有 agent-config:write → 清单读面 403（读写两码不串）；旧工具面写路径 404")
    void given_readOrWriteOnly_when_agentToolEndpoints_then_403OnTheOtherSideAndLegacyPath404() {
        String reader = login(usernameWithReadPermission);
        assertThat(putWithToken(AGENT_TOOL_SLOT_TOGGLE_ENDPOINT, AGENT_TOOL_TOGGLE_BODY, reader).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(AGENT_TOOL_TOGGLE_ENDPOINT, AGENT_TOOL_TOGGLE_BODY, reader).getStatusCode())
                .as("旧 PUT /agent-tools/{toolName} 已删除（issue #161）").isEqualTo(HttpStatus.NOT_FOUND);
        String writer = login(usernameWithAgentToolToggle);
        assertThat(getWithToken(AGENT_TOOLS_ENDPOINT, writer).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且缺少权限 → 工具面两端点 403")
    void given_nonSuperAdminWithoutPermission_when_agentToolEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(AGENT_TOOLS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(AGENT_TOOL_SLOT_TOGGLE_ENDPOINT, AGENT_TOOL_TOGGLE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问工具面两端点返回 401（含槽位 PUT 开关）")
    void given_unauthenticated_when_agentToolEndpoints_then_401() {
        assertThat(getWithToken(AGENT_TOOLS_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(putWithToken(AGENT_TOOL_SLOT_TOGGLE_ENDPOINT, AGENT_TOOL_TOGGLE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("按槽位开关下游 PRJ_035（该槽位未知工具名——清单读面即全集）→ 北向 HTTP 404 + 信封 code=4035 + message 原文（不映射）")
    void given_prj035FromDownstream_when_toggleToolInSlotUnknownTool_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.toggleAgentToolInSlot(eq(AGENT_TOOL_SLOT), eq("no_such_tool"),
                any(AiplatformAgentToolToggleWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":4035,\"message\":\"工具不存在（工具面按注册名寻址，清单读面即全集）\","
                                + "\"data\":null}")));

        String token = login(usernameWithAgentToolToggle);
        ResponseEntity<String> response = putWithToken(
                AGENT_TOOLS_ENDPOINT + "/" + AGENT_TOOL_SLOT + "/no_such_tool", AGENT_TOOL_TOGGLE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(4035);
        assertThat(root.path("message").asText()).isEqualTo("工具不存在（工具面按注册名寻址，清单读面即全集）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("按槽位开关下游 PRJ_036（骨架/harness 内建锁死）→ 北向 HTTP 403 + 信封 code=4036 + message 原文（不映射）")
    void given_prj036FromDownstream_when_toggleToolInSlotSkeleton_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.toggleAgentToolInSlot(eq("main"), eq("ask_user"),
                any(AiplatformAgentToolToggleWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(403,
                        "{\"code\":4036,\"message\":\"该工具不开放开关（骨架/harness 内建结构性锁死——编排权不下放配置）\","
                                + "\"data\":null}")));

        String token = login(usernameWithAgentToolToggle);
        ResponseEntity<String> response = putWithToken(
                AGENT_TOOLS_ENDPOINT + "/main/ask_user", AGENT_TOOL_TOGGLE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(4036);
        assertThat(root.path("message").asText())
                .isEqualTo("该工具不开放开关（骨架/harness 内建结构性锁死——编排权不下放配置）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("按槽位开关下游 PRJ_037（缺目标态——enabled 必填无缺省）→ 北向 HTTP 400 + 信封 code=4037 + message 原文（可选绑定不前置拦截）")
    void given_prj037FromDownstream_when_toggleToolInSlotWithoutTarget_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.toggleAgentToolInSlot(eq(AGENT_TOOL_SLOT), eq(TOOL_NAME),
                any(AiplatformAgentToolToggleWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":4037,\"message\":\"开关目标态必填（enabled=true/false）\",\"data\":null}")));

        String token = login(usernameWithAgentToolToggle);
        ResponseEntity<String> response = putWithToken(AGENT_TOOL_SLOT_TOGGLE_ENDPOINT, "{}", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(4037);
        assertThat(root.path("message").asText()).isEqualTo("开关目标态必填（enabled=true/false）");
        assertThat(root.path("data").isNull()).isTrue();
        // 缺 enabled 出站为 null（不代填 false）——provider 判 4037 的依据
        verify(aiplatformClient).toggleAgentToolInSlot(eq(AGENT_TOOL_SLOT), eq(TOOL_NAME),
                argThat(wire -> wire != null && wire.enabled() == null));
    }

    @Test
    @DisplayName("按槽位开关下游 PRJ_034（操作者缺头——开关写必留痕）→ 北向 HTTP 400 + 信封 code=4034 + message 原文（不映射）")
    void given_prj034FromDownstream_when_toggleToolInSlot_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.toggleAgentToolInSlot(eq(AGENT_TOOL_SLOT), eq(TOOL_NAME),
                any(AiplatformAgentToolToggleWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":4034,\"message\":\"操作者不能为空\",\"data\":null}")));

        String token = login(usernameWithAgentToolToggle);
        ResponseEntity<String> response = putWithToken(
                AGENT_TOOL_SLOT_TOGGLE_ENDPOINT, AGENT_TOOL_TOGGLE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(4034);
        assertThat(root.path("message").asText()).isEqualTo("操作者不能为空");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 「数据标注」域（sediment-draft:read 读面 / :activate、:reject、:relabel 写面，issue #124）· 权限三态 + 回执形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有 sediment-draft:read → 标注队列 200，三过滤透传 wire＋分页回显 provider 值＋行形状镜像 provider（含终态行）")
    void given_nonSuperAdminWithSedimentDraftRead_when_queue_then_200AndRowsMirrorProvider() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(
                SEDIMENT_DRAFTS_ENDPOINT + "?projectId=" + PROJECT_ID + "&kind=CASE&status=1"
                        + "&keyword=conflict&page=1&size=20",
                token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // 四过滤维度 query→wire 逐字映射（projectId 宽松串/kind 串/status Integer/keyword 标题包含匹配
        // ——#755 平台最终契约加 keyword）＋分页 1-based 直传
        verify(aiplatformClient).listSedimentDrafts(
                argThat(wire -> PROJECT_ID.equals(wire.projectId()) && "CASE".equals(wire.kind())
                        && Integer.valueOf(1).equals(wire.status()) && "conflict".equals(wire.keyword())),
                eq(1), eq(20));

        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // PageResponse 形状：items/total/page/size——回显 provider 回报值（1-based 原值）
        assertThat(data.path("total").asLong()).isEqualTo(2L);
        assertThat(data.path("page").asInt()).isEqualTo(1);
        assertThat(data.path("size").asInt()).isEqualTo(20);
        assertThat(data.path("items").size()).isEqualTo(2);

        // 首行（在途待审，事后提炼新行）：kind/title/summary＋血统三件＋来源回溯四件（项目名
        // 快照/版本号数字/提交哈希/原句）＋扫描判定＋status Integer code＋statusName 中文名
        // 随行＋createdAt；在途序号 inflightSlot 不在场（aiplatform #642 拆在途名额机制）
        JsonNode pending = data.path("items").get(0);
        assertThat(pending.path("id").asText()).isEqualTo(SEDIMENT_DRAFT_ID);
        assertThat(pending.path("kind").asText()).isEqualTo("CASE");
        assertThat(pending.path("title").asText()).isEqualTo("排课冲突处理案例");
        assertThat(pending.path("summary").asText()).isEqualTo("两名教师同时段占用同一教室的冲突调解流程");
        assertThat(pending.path("slot").asText()).isEqualTo("refinement");
        assertThat(pending.path("projectId").asText()).isEqualTo(PROJECT_ID);
        // #755 平台最终契约：行补 projectName（按 projectId 回查项目档案现名；缺档为 null 不报错）
        assertThat(pending.path("projectName").asText()).isEqualTo("校园排课系统");
        assertThat(pending.path("runId").asText()).isEqualTo("run-7c31ab");
        assertThat(pending.path("sourceProjectName").asText()).isEqualTo("校园排课系统");
        assertThat(pending.path("sourceVersionNo").isNumber()).isTrue();
        assertThat(pending.path("sourceVersionNo").asInt()).isEqualTo(3);
        assertThat(pending.path("sourceCommitHash").asText()).isEqualTo("a3f9c1d7e5b2");
        assertThat(pending.path("sourceSentence").asText())
                .isEqualTo("两位老师同时段排课时要能提示冲突并给出调课建议");
        assertThat(pending.path("scanVerdict").asText()).isEqualTo("SAFE");
        assertThat(pending.path("inflightSlot").isMissingNode()).isTrue();
        assertThat(pending.path("status").asInt()).isEqualTo(1);
        assertThat(pending.path("statusName").asText()).isEqualTo("在途");
        assertThat(pending.path("createdAt").asText()).isEqualTo("2026-11-10T09:15:30");

        // 次行（终态行代表面，加列前存量行）：队列缺省含终态行——status=2 已激活照常
        // 镜像；来源回溯四件 null 如实出 JSON null（版本号不臆造 0）
        JsonNode activated = data.path("items").get(1);
        assertThat(activated.path("status").asInt()).isEqualTo(2);
        assertThat(activated.path("statusName").asText()).isEqualTo("已激活");
        assertThat(activated.path("projectName").isNull()).isTrue();
        assertThat(activated.path("sourceProjectName").isNull()).isTrue();
        assertThat(activated.path("sourceVersionNo").isNull()).isTrue();
        assertThat(activated.path("sourceCommitHash").isNull()).isTrue();
        assertThat(activated.path("sourceSentence").isNull()).isTrue();
        assertThat(activated.path("inflightSlot").isMissingNode()).isTrue();
    }

    @Test
    @DisplayName("非超管且拥有 sediment-draft:read → 标注详情 200，正文全文＋payload 恒空面＋findings untyped＋终态留痕四 null")
    void given_nonSuperAdminWithSedimentDraftRead_when_getSedimentDraftDetail_then_200DetailMirrorsProvider()
            throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(SEDIMENT_DRAFT_DETAIL_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.path("id").asText()).isEqualTo(SEDIMENT_DRAFT_ID);
        // #755 平台最终契约：详情补 projectName
        assertThat(data.path("projectName").asText()).isEqualTo("校园排课系统");
        assertThat(data.path("status").asInt()).isEqualTo(1);
        assertThat(data.path("statusName").asText()).isEqualTo("在途");
        // 详情与清单行同形：来源回溯四件随行带到
        assertThat(data.path("sourceProjectName").asText()).isEqualTo("校园排课系统");
        assertThat(data.path("sourceVersionNo").asInt()).isEqualTo(3);
        assertThat(data.path("sourceCommitHash").asText()).isEqualTo("a3f9c1d7e5b2");
        assertThat(data.path("sourceSentence").asText())
                .isEqualTo("两位老师同时段排课时要能提示冲突并给出调课建议");
        // 正文全文原样到达（激活原样升格不改稿——审核面所见即入库内容）
        assertThat(data.path("content").asText()).startsWith("# 排课冲突处理");
        // payload 一期恒空面（untyped 逐字透传）
        assertThat(data.path("payload").isObject()).isTrue();
        assertThat(data.path("payload").size()).isZero();
        // findings untyped map 逐条留档：line 为数字（Object 绑定混合类型在场）
        JsonNode finding = data.path("scanFindings").get(0);
        assertThat(finding.path("patternId").asText()).isEqualTo("secret-like-token");
        assertThat(finding.path("line").asInt()).isEqualTo(42);
        // 终态留痕四字段在途恒 null（如实出 JSON null——全局 Jackson 含 null）
        assertThat(data.path("operatorId").isNull()).isTrue();
        assertThat(data.path("operatorName").isNull()).isTrue();
        assertThat(data.path("reviewedAt").isNull()).isTrue();
        assertThat(data.path("rejectReason").isNull()).isTrue();
    }

    @Test
    @DisplayName("非超管且拥有三写码 → 激活/拒绝/改标签 200，回执＝终态/现值详情且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithSedimentDraftWriteCodes_when_threeKeys_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithSedimentDraftWrite);

        // 激活（无请求体）：回执＝终态详情——status=2 已激活、留痕回填（操作者/时刻）、来源回溯
        // 四件随行带到（三键回执与 GET 详情同形）、rejectReason null（拒绝理由不适用）
        ResponseEntity<String> activate = postWithToken(SEDIMENT_DRAFT_ACTIVATE_ENDPOINT, token);
        assertThat(activate.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode activated = objectMapper.readTree(activate.getBody()).path("data");
        assertThat(activated.path("id").asText()).isEqualTo(SEDIMENT_DRAFT_ID);
        assertThat(activated.path("status").asInt()).isEqualTo(2);
        assertThat(activated.path("statusName").asText()).isEqualTo("已激活");
        assertThat(activated.path("operatorId").asText())
                .isEqualTo(String.valueOf(sedimentDraftWriteUserId));
        assertThat(activated.path("operatorName").asText()).isEqualTo(sedimentDraftWriteUserNickname);
        assertThat(activated.path("reviewedAt").asText()).isEqualTo("2026-11-12T10:00:00");
        assertThat(activated.path("sourceProjectName").asText()).isEqualTo("校园排课系统");
        assertThat(activated.path("sourceVersionNo").asInt()).isEqualTo(3);
        assertThat(activated.path("sourceCommitHash").asText()).isEqualTo("a3f9c1d7e5b2");
        assertThat(activated.path("sourceSentence").asText())
                .isEqualTo("两位老师同时段排课时要能提示冲突并给出调课建议");
        assertThat(activated.path("rejectReason").isNull()).isTrue();

        // 拒绝（带 reason 命令体）：回执＝终态详情——status=3 已拒绝、留痕四字段回填直读
        //（操作者/时刻/理由随行留档）
        ResponseEntity<String> reject =
                postWithToken(SEDIMENT_DRAFT_REJECT_ENDPOINT, SEDIMENT_DRAFT_REJECT_BODY, token);
        assertThat(reject.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode rejected = objectMapper.readTree(reject.getBody()).path("data");
        assertThat(rejected.path("status").asInt()).isEqualTo(3);
        assertThat(rejected.path("statusName").asText()).isEqualTo("已拒绝");
        assertThat(rejected.path("operatorId").asText())
                .isEqualTo(String.valueOf(sedimentDraftWriteUserId));
        assertThat(rejected.path("reviewedAt").asText()).isEqualTo("2026-11-12T10:30:00");
        assertThat(rejected.path("rejectReason").asText())
                .isEqualTo("与已激活知识「排课冲突案例」内容重叠，无增量价值");
        // 拒绝回执同为详情形：来源回溯四件随行带到
        assertThat(rejected.path("sourceProjectName").asText()).isEqualTo("校园排课系统");
        assertThat(rejected.path("sourceVersionNo").asInt()).isEqualTo(3);
        assertThat(rejected.path("sourceCommitHash").asText()).isEqualTo("a3f9c1d7e5b2");
        assertThat(rejected.path("sourceSentence").asText())
                .isEqualTo("两位老师同时段排课时要能提示冲突并给出调课建议");

        // 改标签（带 kind 命令体）：回执＝现值详情——kind=MODULE 新类别直读、不翻终态
        //（status=1 在途、终态留痕四 null、来源回溯四件随行带到；不占名额——inflightSlot 不在场）
        ResponseEntity<String> relabel =
                postWithToken(SEDIMENT_DRAFT_RELABEL_ENDPOINT, SEDIMENT_DRAFT_RELABEL_BODY, token);
        assertThat(relabel.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode relabeled = objectMapper.readTree(relabel.getBody()).path("data");
        assertThat(relabeled.path("kind").asText()).isEqualTo("MODULE");
        assertThat(relabeled.path("status").asInt()).isEqualTo(1);
        assertThat(relabeled.path("sourceProjectName").asText()).isEqualTo("校园排课系统");
        assertThat(relabeled.path("sourceVersionNo").asInt()).isEqualTo(3);
        assertThat(relabeled.path("sourceCommitHash").asText()).isEqualTo("a3f9c1d7e5b2");
        assertThat(relabeled.path("sourceSentence").asText())
                .isEqualTo("两位老师同时段排课时要能提示冲突并给出调课建议");
        assertThat(relabeled.path("inflightSlot").isMissingNode()).isTrue();
        assertThat(relabeled.path("operatorId").isNull()).isTrue();

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头，provider 标注动作必留痕、缺头必拦 KNW_006
        // ——issue #124 断言必带）：== 登录数据标注运营的 id/昵称
        assertThat(capturedOperatorId.get()).isEqualTo(sedimentDraftWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(sedimentDraftWriteUserNickname);
    }

    @Test
    @DisplayName("读写两码不串：无 sediment-draft:read → 两读口 403；仅有 read（无写码）→ 三写口 403")
    void given_readCodesOnly_when_sedimentDraftEndpoints_then_403OnTheOtherSide() {
        // 三写码专用运营（无 sediment-draft:read）→ 两读口 403：sediment-draft 独立成码
        //（连知识域既有 material:read 也不放行——#124 四码分权）
        String writer = login(usernameWithSedimentDraftWrite);
        assertThat(getWithToken(SEDIMENT_DRAFTS_ENDPOINT, writer).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(SEDIMENT_DRAFT_DETAIL_ENDPOINT, writer).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        // sediment-draft:read（无写码）→ 三写口 403：审阅只读角色不得激活/拒绝/改标签
        String reader = login(usernameWithReadPermission);
        assertThat(postWithToken(SEDIMENT_DRAFT_ACTIVATE_ENDPOINT, reader).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(SEDIMENT_DRAFT_REJECT_ENDPOINT, SEDIMENT_DRAFT_REJECT_BODY, reader)
                        .getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(SEDIMENT_DRAFT_RELABEL_ENDPOINT, SEDIMENT_DRAFT_RELABEL_BODY, reader)
                        .getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且缺少权限 → 数据标注五端点 403；未登录 → 401（含三键 POST）")
    void given_noPermissionOrUnauthenticated_when_sedimentDraftEndpoints_then_403Or401() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(SEDIMENT_DRAFTS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(SEDIMENT_DRAFT_DETAIL_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(SEDIMENT_DRAFT_ACTIVATE_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(SEDIMENT_DRAFT_REJECT_ENDPOINT, SEDIMENT_DRAFT_REJECT_BODY, token)
                        .getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(SEDIMENT_DRAFT_RELABEL_ENDPOINT, SEDIMENT_DRAFT_RELABEL_BODY, token)
                        .getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        assertThat(getWithToken(SEDIMENT_DRAFTS_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(SEDIMENT_DRAFT_ACTIVATE_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("激活下游 KNW_008（沉淀草稿不存在，含畸形 id）→ 北向 HTTP 404 + 信封 code=2008 + message 原文（不映射）")
    void given_knw008FromDownstream_when_activateSedimentDraft_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.activateSedimentDraft(eq(SEDIMENT_DRAFT_ID))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":2008,\"message\":\"沉淀草稿不存在\",\"data\":null}")));

        String token = login(usernameWithSedimentDraftWrite);
        ResponseEntity<String> response = postWithToken(SEDIMENT_DRAFT_ACTIVATE_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 2008（KNW_008＝域码 2×1000＋8），而非映射后的 404——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(2008);
        assertThat(root.path("message").asText()).isEqualTo("沉淀草稿不存在");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 「资源面」（resource:read 读面 / :sweep 写面，issue #128 镜像 aiplatform #489）· 权限三态 + 北向形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有 resource:read → 资源大盘 200，六面齐备＋null≠零两态＋失联计数＋最近清扫留痕直读")
    void given_nonSuperAdminWithResourceRead_when_overview_then_200AndSixFacesMirrored() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(RESOURCES_OVERVIEW_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");

        // 主机盘面：锚路径＋三字节（北向出口 Long→JSON string）＋docker 四类＋无主计数
        JsonNode host = data.path("host");
        assertThat(host.path("path").asText()).isEqualTo("/var/lib/docker");
        assertThat(host.path("totalBytes").asText()).isEqualTo("494384795648");
        assertThat(host.path("usableBytes").asText()).isEqualTo("301989888000");
        assertThat(host.path("usedBytes").asText()).isEqualTo("192394907648");
        JsonNode docker = data.path("docker");
        assertThat(docker.path("imageCount").asText()).isEqualTo("12");
        assertThat(docker.path("imageSizeBytes").asText()).isEqualTo("4442639553");
        assertThat(docker.path("containerCount").asText()).isEqualTo("8");
        assertThat(docker.path("containerSizeBytes").asText()).isEqualTo("2147483648");
        assertThat(docker.path("volumeCount").asText()).isEqualTo("9");
        assertThat(docker.path("volumeSizeBytes").asText()).isEqualTo("12884901888");
        assertThat(docker.path("buildCacheCount").asText()).isEqualTo("20");
        assertThat(docker.path("buildCacheSizeBytes").asText()).isEqualTo("3221225472");
        assertThat(data.path("orphans").path("containerCount").asText()).isEqualTo("1");
        assertThat(data.path("orphans").path("volumeCount").asText()).isEqualTo("1");
        // lostWorkspaceCount primitive long 北向出 JSON string（全局 Long→ToStringSerializer
        // 覆盖包装与 primitive 同源——asLong 对齐出口口径）
        assertThat(data.path("lostWorkspaceCount").asText()).isEqualTo("2");
        assertThat(data.path("lostWorkspaceCount").asLong()).isEqualTo(2L);
        assertThat(data.path("sampledAt").asText()).isEqualTo("2026-11-13T10:30:00");
        // 最近手动清扫留痕直读（收编结果面）
        JsonNode lastSweep = data.path("lastSweep");
        assertThat(lastSweep.path("sweptAt").asText()).isEqualTo("2026-11-13T09:00:00");
        assertThat(lastSweep.path("operatorId").asText()).isEqualTo("700101");
        assertThat(lastSweep.path("operatorName").asText()).isEqualTo("运维·老张");
        assertThat(lastSweep.path("registryReachable").asBoolean()).isTrue();
        assertThat(lastSweep.path("sweptContainers").asInt()).isEqualTo(1);
        assertThat(lastSweep.path("sweptVolumes").asInt()).isEqualTo(1);
        assertThat(lastSweep.path("skippedCount").asInt()).isEqualTo(3);
        assertThat(lastSweep.path("failedCount").asInt()).isZero();
    }

    @Test
    @DisplayName("非超管且拥有 resource:sweep → 手动清扫 200，逐项处置报告＋计数面＋操作者回显且 RequestContext 透传")
    void given_nonSuperAdminWithResourceSweep_when_sweep_then_200ItemizedReportAndRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithResourceSweep);
        ResponseEntity<String> response = postWithToken(RESOURCES_SWEEP_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.path("sweptAt").asText()).isEqualTo("2026-11-13T09:05:00");
        // 操作者两列＝透传头落痕回显（本次登录的资源治理运营）
        assertThat(data.path("operatorId").asText()).isEqualTo(String.valueOf(resourceSweepUserId));
        assertThat(data.path("operatorName").asText()).isEqualTo(resourceSweepUserNickname);
        assertThat(data.path("registryReachable").asBoolean()).isTrue();
        assertThat(data.path("graceLine").asText()).isEqualTo("2026-11-13T08:55:00");
        // 计数面一源＝域报告
        assertThat(data.path("sweptContainers").asInt()).isEqualTo(1);
        assertThat(data.path("sweptVolumes").asInt()).isZero();
        assertThat(data.path("skippedCount").asInt()).isEqualTo(2);
        assertThat(data.path("failedCount").asInt()).isZero();
        // 逐项处置三行：SWEPT（skipReason null）/SKIPPED REGISTERED（在册不动）/SKIPPED GRACE_WINDOW
        assertThat(data.path("items").size()).isEqualTo(3);
        JsonNode swept = data.path("items").get(0);
        assertThat(swept.path("kind").asText()).isEqualTo("CONTAINER");
        assertThat(swept.path("identifier").asText()).isEqualTo("ws-3829492007654321");
        assertThat(swept.path("disposition").asText()).isEqualTo("SWEPT");
        assertThat(swept.path("skipReason").isNull()).isTrue();
        assertThat(swept.path("resourceCreatedAt").asText()).isEqualTo("2026-11-13T08:40:00");
        JsonNode registered = data.path("items").get(1);
        assertThat(registered.path("disposition").asText()).isEqualTo("SKIPPED");
        assertThat(registered.path("skipReason").asText()).isEqualTo("REGISTERED");
        assertThat(registered.path("resourceCreatedAt").isNull()).isTrue();
        JsonNode grace = data.path("items").get(2);
        assertThat(grace.path("kind").asText()).isEqualTo("VOLUME");
        assertThat(grace.path("skipReason").asText()).isEqualTo("GRACE_WINDOW");

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头，provider 落留痕行＋报告 JSON 落档；平台 #755 起两头必填
        // ——issue #128 断言必带）：== 登录资源治理运营的 id/昵称
        assertThat(capturedOperatorId.get()).isEqualTo(resourceSweepUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(resourceSweepUserNickname);
    }

    @Test
    @DisplayName("读写两码不串：无 resource:read → 大盘 403（仅有 sweep 写码）；仅有 read → 清扫 403")
    void given_readCodesOnly_when_resourceEndpoints_then_403OnTheOtherSide() {
        // 清扫写码专用运营（无 resource:read）→ 大盘读口 403：观测权与动刀权分权
        String sweeper = login(usernameWithResourceSweep);
        assertThat(getWithToken(RESOURCES_OVERVIEW_ENDPOINT, sweeper).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        // resource:read（无 sweep 写码）→ 清扫写口 403：只读角色不得动刀
        String reader = login(usernameWithReadPermission);
        assertThat(postWithToken(RESOURCES_SWEEP_ENDPOINT, reader).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且缺少权限 → 资源面两端点 403；未登录 → 401（含清扫 POST）")
    void given_noPermissionOrUnauthenticated_when_resourceEndpoints_then_403Or401() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(RESOURCES_OVERVIEW_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(RESOURCES_SWEEP_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        assertThat(getWithToken(RESOURCES_OVERVIEW_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(RESOURCES_SWEEP_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("清扫下游 WSP_002（docker CLI 失败）→ 北向 HTTP 500 + 信封 code=1002 + message 原文（不映射）")
    void given_wsp002FromDownstream_when_sweep_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.sweepResources()).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(500,
                        "{\"code\":1002,\"message\":\"docker CLI 调用失败（docker system df 非零退出）\","
                                + "\"data\":null}")));

        String token = login(usernameWithResourceSweep);
        ResponseEntity<String> response = postWithToken(RESOURCES_SWEEP_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 1002（WSP_002＝域码 1×1000＋2），而非映射后的 500——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(1002);
        assertThat(root.path("message").asText())
                .isEqualTo("docker CLI 调用失败（docker system df 非零退出）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 「时段规则」（time-band-rule:read / :open|rewindow|deactivate 四码，issue #130 镜像 aiplatform #497／ADR-0044 峰谷 1/4）· 权限三态 + 北向形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有 time-band-rule:read → 时段规则清单 200，十二字段行形＋分页回显 provider 原值")
    void given_nonSuperAdminWithTimeBandRuleRead_when_entries_then_200TwelveFieldsAndPageEchoed()
            throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(TIME_BAND_RULES_ENDPOINT + "?provider=deepseek", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.path("page").asInt()).isEqualTo(1);
        assertThat(data.path("size").asInt()).isEqualTo(20);
        assertThat(data.path("total").asInt()).isEqualTo(3);
        JsonNode first = data.path("items").get(0);
        assertThat(first.path("id").asText()).isEqualTo(TIME_BAND_RULE_ID);
        assertThat(first.path("provider").asText()).isEqualTo("deepseek");
        assertThat(first.path("band").asInt()).isEqualTo(1);
        assertThat(first.path("bandName").asText()).isEqualTo("峰");
        assertThat(first.path("dayMask").asInt()).isEqualTo(31);
        assertThat(first.path("dayMaskName").asText()).isEqualTo("周一至周五");
        assertThat(first.path("startMinute").asInt()).isEqualTo(60);
        assertThat(first.path("endMinute").asInt()).isEqualTo(240);
        assertThat(first.path("effectiveFrom").asText()).isEqualTo("2026-08-16T00:00:00Z");
        assertThat(first.path("effectiveTo").isNull()).isTrue();
        assertThat(first.path("operatorId").asText()).isEqualTo("700101");
        assertThat(first.path("operatorName").asText()).isEqualTo("运维·老张");
        // 历史行区间两端在场＋存量/早期种子行操作者 NULL（平台 #755 起新落行必带操作者）
        JsonNode history = data.path("items").get(2);
        assertThat(history.path("band").asInt()).isEqualTo(2);
        assertThat(history.path("effectiveTo").asText()).isEqualTo("2026-08-16T00:00:00Z");
        assertThat(history.path("operatorId").isNull()).isTrue();
        assertThat(history.path("operatorName").isNull()).isTrue();
    }

    @Test
    @DisplayName("非超管且拥有三写码 → 开行 200 一单 N 窗口＝一个版本，RequestContext 透传")
    void given_timeBandRuleWriteCodes_when_open_then_200SingleVersionRowsAndRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithTimeBandRuleWrite);
        ResponseEntity<String> response = postWithToken(TIME_BAND_RULES_ENDPOINT,
                "{\"provider\":\"deepseek\",\"windows\":["
                        + "{\"band\":1,\"dayMask\":31,\"startMinute\":60,\"endMinute\":240},"
                        + "{\"band\":1,\"dayMask\":31,\"startMinute\":360,\"endMinute\":600}],"
                        + "\"effectiveFrom\":\"2026-11-14T00:00:00Z\"}", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.size()).isEqualTo(2);
        assertThat(data.get(0).path("id").asText()).isEqualTo("3829492007655011");
        assertThat(data.get(0).path("effectiveFrom").asText()).isEqualTo("2026-11-14T00:00:00Z");
        assertThat(data.get(0).path("effectiveTo").isNull()).isTrue();
        // 操作者两列＝透传头落痕回显（本次登录的时段调窗运营）
        assertThat(data.get(0).path("operatorId").asText())
                .isEqualTo(String.valueOf(timeBandRuleWriteUserId));
        assertThat(data.get(0).path("operatorName").asText()).isEqualTo(timeBandRuleWriteUserNickname);

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头落痕新行（平台 #755 起两头必填缺任一 400 METER_023）——issue #130 断言必带）
        assertThat(capturedOperatorId.get()).isEqualTo(timeBandRuleWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(timeBandRuleWriteUserNickname);
    }

    @Test
    @DisplayName("非超管且拥有三写码 → 原子改窗 200 回执 closed/opened 双段，被关行保留原操作者＋RequestContext 透传")
    void given_timeBandRuleWriteCodes_when_rewindow_then_200ClosedOpenedSegmentsAndRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithTimeBandRuleWrite);
        ResponseEntity<String> response = postWithToken(TIME_BAND_RULE_REWINDOW_ENDPOINT,
                "{\"windows\":[{\"band\":1,\"dayMask\":31,\"startMinute\":90,\"endMinute\":270}],"
                        + "\"effectiveFrom\":\"2026-11-14T00:00:00Z\"}", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // closed 段：被关行区间两端落定＋保留原开行操作者（不被改写）
        JsonNode closed = data.path("closed");
        assertThat(closed.size()).isEqualTo(1);
        assertThat(closed.get(0).path("id").asText()).isEqualTo(TIME_BAND_RULE_ID);
        assertThat(closed.get(0).path("effectiveTo").asText()).isEqualTo("2026-11-14T00:00:00Z");
        assertThat(closed.get(0).path("operatorId").asText()).isEqualTo("700101");
        assertThat(closed.get(0).path("operatorName").asText()).isEqualTo("运维·老张");
        // opened 段：新窗口行操作者取本次请求
        JsonNode opened = data.path("opened");
        assertThat(opened.size()).isEqualTo(1);
        assertThat(opened.get(0).path("startMinute").asInt()).isEqualTo(90);
        assertThat(opened.get(0).path("endMinute").asInt()).isEqualTo(270);
        assertThat(opened.get(0).path("operatorId").asText())
                .isEqualTo(String.valueOf(timeBandRuleWriteUserId));

        assertThat(capturedOperatorId.get()).isEqualTo(timeBandRuleWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(timeBandRuleWriteUserNickname);
    }

    @Test
    @DisplayName("非超管且拥有三写码 → 停用 200 被关版本全部行，操作者落被关行＋RequestContext 透传")
    void given_timeBandRuleWriteCodes_when_deactivate_then_200ClosedRowsAndRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithTimeBandRuleWrite);
        ResponseEntity<String> response = postWithToken(TIME_BAND_RULE_DEACTIVATE_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        assertThat(data.size()).isEqualTo(1);
        assertThat(data.get(0).path("effectiveTo").asText()).isEqualTo("2026-11-13T10:00:00Z");
        assertThat(data.get(0).path("operatorId").asText())
                .isEqualTo(String.valueOf(timeBandRuleWriteUserId));

        assertThat(capturedOperatorId.get()).isEqualTo(timeBandRuleWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(timeBandRuleWriteUserNickname);
    }

    @Test
    @DisplayName("读写四码不串：无 read → 清单 403（仅有三写码）；仅有 read → 开行/改窗/停用 403")
    void given_readWriteCodesNotCrossed_when_timeBandRuleEndpoints_then_403OnTheOtherSide() {
        // 三写码专用运营（无 time-band-rule:read）→ 清单读口 403：读写分权
        String writer = login(usernameWithTimeBandRuleWrite);
        assertThat(getWithToken(TIME_BAND_RULES_ENDPOINT, writer).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        // time-band-rule:read（无三写码）→ 三写口 403：只读角色不得调窗
        String reader = login(usernameWithReadPermission);
        assertThat(postWithToken(TIME_BAND_RULES_ENDPOINT,
                "{\"provider\":\"deepseek\",\"windows\":[{\"band\":1,\"dayMask\":31,"
                        + "\"startMinute\":60,\"endMinute\":240}]}", reader).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(TIME_BAND_RULE_REWINDOW_ENDPOINT,
                "{\"windows\":[{\"band\":1,\"dayMask\":31,\"startMinute\":90,\"endMinute\":270}]}",
                reader).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(TIME_BAND_RULE_DEACTIVATE_ENDPOINT, reader).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且缺少权限 → 时段规则四端点 403；未登录 → 401（含三写口 POST）")
    void given_noPermissionOrUnauthenticated_when_timeBandRuleEndpoints_then_403Or401() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(TIME_BAND_RULES_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(TIME_BAND_RULES_ENDPOINT,
                "{\"provider\":\"deepseek\",\"windows\":[{\"band\":1,\"dayMask\":31,"
                        + "\"startMinute\":60,\"endMinute\":240}]}", token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(TIME_BAND_RULE_REWINDOW_ENDPOINT,
                "{\"windows\":[{\"band\":1,\"dayMask\":31,\"startMinute\":90,\"endMinute\":270}]}",
                token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(TIME_BAND_RULE_DEACTIVATE_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        assertThat(getWithToken(TIME_BAND_RULES_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(TIME_BAND_RULES_ENDPOINT,
                "{\"provider\":\"deepseek\",\"windows\":[{\"band\":1,\"dayMask\":31,"
                        + "\"startMinute\":60,\"endMinute\":240}]}", null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(TIME_BAND_RULE_REWINDOW_ENDPOINT,
                "{\"windows\":[{\"band\":1,\"dayMask\":31,\"startMinute\":90,\"endMinute\":270}]}",
                null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(TIME_BAND_RULE_DEACTIVATE_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("改窗下游 METER_015（行不存在）→ 北向 HTTP 404 + 信封 code=3015 + message 原文（不映射）")
    void given_meter015FromDownstream_when_rewindow_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.rewindowTimeBandRule(eq("3829492007655999"),
                any(AiplatformTimeBandRuleRewindowWireRequest.class))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":3015,\"message\":\"时段规则行不存在\",\"data\":null}")));

        String token = login(usernameWithTimeBandRuleWrite);
        ResponseEntity<String> response = postWithToken(
                TIME_BAND_RULES_ENDPOINT + "/3829492007655999/rewindow",
                "{\"windows\":[{\"band\":1,\"dayMask\":31,\"startMinute\":90,\"endMinute\":270}]}",
                token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 3015（METER_015＝METER 域码 3×1000＋15）——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(3015);
        assertThat(root.path("message").asText()).isEqualTo("时段规则行不存在");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 「一键回收」（project:reclaim / workspace:reclaim 两写码，issue #129 镜像 aiplatform #490）· 权限三态 + 北向形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有 project:reclaim → 项目级回收 200，四面全 CLEAN＋runsStopped＋residueFree＋操作者回显且 RequestContext 透传")
    void given_nonSuperAdminWithReclaimCodes_when_projectReclaim_then_200FourFacesAndRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithReclaim);
        ResponseEntity<String> response = postWithToken(PROJECT_RECLAIM_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 项目级同形回执：scope＋双 id＋在飞 run 级联停止＋四面全 CLEAN＋零残留判据
        assertThat(data.path("scope").asText()).isEqualTo("PROJECT");
        assertThat(data.path("projectId").asText()).isEqualTo(PROJECT_ID);
        assertThat(data.path("workspaceId").asText()).isEqualTo(WORKSPACE_ID);
        assertThat(data.path("runsStopped").asBoolean()).isTrue();
        assertThat(data.path("container").asText()).isEqualTo("CLEAN");
        assertThat(data.path("volume").asText()).isEqualTo("CLEAN");
        assertThat(data.path("registryRow").asText()).isEqualTo("CLEAN");
        assertThat(data.path("projectRow").asText()).isEqualTo("CLEAN");
        assertThat(data.path("residueFree").asBoolean()).isTrue();
        // 操作者两列＝透传头落痕回显（本次登录的回收专员）
        assertThat(data.path("operatorId").asText()).isEqualTo(String.valueOf(reclaimUserId));
        assertThat(data.path("operatorName").asText()).isEqualTo(reclaimUserNickname);
        assertThat(data.path("reclaimedAt").asText()).isEqualTo("2026-11-13T09:30:00");

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头落 append-only wsp_reclaim_actions（平台 #755 起两头必填
        // 缺任一 400 PRJ_114／WSP_020——issue #129 断言必带）：== 登录回收专员的 id/昵称
        assertThat(capturedOperatorId.get()).isEqualTo(reclaimUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(reclaimUserNickname);
    }

    @Test
    @DisplayName("非超管且拥有 workspace:reclaim → 工作区级回收 200，三面全 CLEAN＋项目面 UNTOUCHED 如实分示＋runsStopped false＋RequestContext 透传")
    void given_nonSuperAdminWithReclaimCodes_when_workspaceReclaim_then_200UntouchedFaceAndRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithReclaim);
        ResponseEntity<String> response = postWithToken(WORKSPACE_RECLAIM_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 工作区级同形回执：三面全 CLEAN＋项目面 UNTOUCHED（单台三清不动项目行——非清非残留）
        //＋无所属无停止面可挂 runsStopped false
        assertThat(data.path("scope").asText()).isEqualTo("WORKSPACE");
        assertThat(data.path("container").asText()).isEqualTo("CLEAN");
        assertThat(data.path("volume").asText()).isEqualTo("CLEAN");
        assertThat(data.path("registryRow").asText()).isEqualTo("CLEAN");
        assertThat(data.path("projectRow").asText()).isEqualTo("UNTOUCHED");
        assertThat(data.path("runsStopped").asBoolean()).isFalse();
        assertThat(data.path("residueFree").asBoolean()).isTrue();
        assertThat(data.path("operatorId").asText()).isEqualTo(String.valueOf(reclaimUserId));
        assertThat(data.path("operatorName").asText()).isEqualTo(reclaimUserNickname);

        assertThat(capturedOperatorId.get()).isEqualTo(reclaimUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(reclaimUserNickname);
    }

    @Test
    @DisplayName("仅有 read 码（无 reclaim 写码）→ 项目级/工作区级回收 403（动刀写码独立于读码，最小授权）")
    void given_readCodesOnly_when_reclaimEndpoints_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(postWithToken(PROJECT_RECLAIM_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(WORKSPACE_RECLAIM_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且缺少权限 → 回收两端点 403；未登录 → 401")
    void given_noPermissionOrUnauthenticated_when_reclaimEndpoints_then_403Or401() {
        String token = login(usernameWithoutPermission);
        assertThat(postWithToken(PROJECT_RECLAIM_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(WORKSPACE_RECLAIM_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        assertThat(postWithToken(PROJECT_RECLAIM_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(WORKSPACE_RECLAIM_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("回收下游 PRJ_001/WSP_001 → 北向 HTTP 404 + 信封 code=4001/1001 + message 原文（不映射）")
    void given_notFoundFromDownstream_when_reclaim_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.reclaimProject(eq(PROJECT_ID))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":4001,\"message\":\"项目不存在\",\"data\":null}")));
        when(aiplatformClient.reclaimWorkspace(eq(WORKSPACE_ID))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":1001,\"message\":\"工作区不存在\",\"data\":null}")));

        String token = login(usernameWithReclaim);
        ResponseEntity<String> projectResponse = postWithToken(PROJECT_RECLAIM_ENDPOINT, token);
        assertThat(projectResponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode projectRoot = objectMapper.readTree(projectResponse.getBody());
        // 信封 code＝数字业务码 4001（PRJ_001＝域码 4×1000＋1）——前端比对 aiplatform 业务码的分支活
        assertThat(projectRoot.path("code").asInt()).isEqualTo(4001);
        assertThat(projectRoot.path("message").asText()).isEqualTo("项目不存在");
        assertThat(projectRoot.path("data").isNull()).isTrue();

        ResponseEntity<String> workspaceResponse = postWithToken(WORKSPACE_RECLAIM_ENDPOINT, token);
        assertThat(workspaceResponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode workspaceRoot = objectMapper.readTree(workspaceResponse.getBody());
        assertThat(workspaceRoot.path("code").asInt()).isEqualTo(1001);
        assertThat(workspaceRoot.path("message").asText()).isEqualTo("工作区不存在");
        assertThat(workspaceRoot.path("data").isNull()).isTrue();
    }

    // ========== 合同域（contract:read/create 两码）· 权限三态 + 北向出口形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且拥有 contract:read → 清单 200，分页回显 provider 值、六态 code+中文名、所属项目两件、金额 Long（分）")
    void given_nonSuperAdminWithContractRead_when_listContracts_then_200AndPageShapeMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);
        // 五维过滤（#755 平台最终契约加 keyword）+ 分页 1-based 直传（page=3 无 ±1）
        ResponseEntity<String> response = getWithToken(
                CONTRACTS_ENDPOINT + "?status=3,6&contractNo=SG-l5d3vt0h4b&keyword=portal&page=3&size=20", token);
        ArgumentCaptor<AiplatformContractListWireRequest> wireCaptor =
                ArgumentCaptor.forClass(AiplatformContractListWireRequest.class);
        verify(aiplatformClient).listContracts(wireCaptor.capture(), eq(3), eq(20));
        AiplatformContractListWireRequest filter = wireCaptor.getValue();
        assertThat(filter.orderId()).isNull();
        assertThat(filter.contractNo()).isEqualTo("SG-l5d3vt0h4b");
        assertThat(filter.keyword()).isEqualTo("portal");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // PageResponse 形状：items/total/page/size，回显 provider 回报值（page=3——1-based 原值）
        assertThat(data.path("total").asLong()).isEqualTo(6L);
        assertThat(data.path("page").asInt()).isEqualTo(3);
        assertThat(data.path("size").asInt()).isEqualTo(20);
        JsonNode row = data.path("items").get(0);
        assertThat(row.path("id").asText()).isEqualTo(CONTRACT_ID);
        assertThat(row.path("contractNo").asText()).isEqualTo("SG-l5d3vt0h4b");
        assertThat(row.path("orderId").asText()).isEqualTo(ORDER_ID);
        // 所属项目两件（#755 平台最终契约，issue #165）；orderId 即订单号，不另设订单号字段
        assertThat(row.path("projectId").asText()).isEqualTo(PROJECT_ID);
        assertThat(row.path("projectName").asText()).isEqualTo("英语学习助手");
        assertThat(row.path("orderNo").isMissingNode()).isTrue();
        // 六态 code Integer 直通出 JSON number（非 Long——不走 ToStringSerializer）+ 中文名随行
        assertThat(row.path("status").isNumber()).isTrue();
        assertThat(row.path("status").asInt()).isEqualTo(3);
        assertThat(row.path("statusName").asText()).isEqualTo("签署进行中");
        // version primitive int 出 JSON number；金额 Long（分）出 JSON string（全局出口口径）
        assertThat(row.path("version").isNumber()).isTrue();
        assertThat(row.path("version").asInt()).isEqualTo(1);
        assertThat(row.path("amount").asLong()).isEqualTo(128000L);
        assertThat(row.path("currency").asText()).isEqualTo("CNY");
        assertThat(row.path("createdAt").asText()).isEqualTo("2026-10-18T09:30:00");
    }

    @Test
    @DisplayName("非超管且拥有 contract:read → 详情 200，三段齐备：全字段/PRD 全文冗余拷贝/动作时间线")
    void given_nonSuperAdminWithContractRead_when_getContractDetail_then_200AndThreeSegmentsMirrored() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(CONTRACT_DETAIL_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 顶层所属项目两件（#755 平台最终契约，issue #165）；orderId 即订单号，不另设订单号字段
        assertThat(data.path("projectId").asText()).isEqualTo(PROJECT_ID);
        assertThat(data.path("projectName").asText()).isEqualTo("英语学习助手");
        assertThat(data.path("orderNo").isMissingNode()).isTrue();
        // 第一段 contract：六态/需更新派生标志（boolean）/范围快照冻结面/双方签署位
        JsonNode contract = data.path("contract");
        assertThat(contract.path("id").asText()).isEqualTo(CONTRACT_ID);
        assertThat(contract.path("status").asInt()).isEqualTo(3);
        assertThat(contract.path("statusName").asText()).isEqualTo("签署进行中");
        assertThat(contract.path("needsUpdate").isBoolean()).isTrue();
        assertThat(contract.path("needsUpdate").asBoolean()).isFalse();
        assertThat(contract.path("scopeDeliverables").asText()).isEqualTo("交付清单：管理后台＋小程序");
        assertThat(contract.path("scopeAcceptance").asText()).isEqualTo("验收方式：按 PRD v3 验收");
        assertThat(contract.path("scopeTimeline").asText()).isEqualTo("工期口径：4 周");
        assertThat(contract.path("amount").asLong()).isEqualTo(128000L);
        // 版本引用三肢（#629）：新合同只带 confirmedVersionNo、双版本引用出 JSON null 在场
        assertThat(contract.path("confirmedVersionNo").asInt()).isEqualTo(4);
        assertThat(contract.path("prdVersionNo").isNull()).isTrue();
        assertThat(contract.path("demoVersionNo").isNull()).isTrue();
        assertThat(contract.path("partyASigned").asBoolean()).isTrue();
        assertThat(contract.path("partyASignedAt").asText()).isEqualTo("2026-10-20T10:00:00");
        assertThat(contract.path("partyBSigned").asBoolean()).isFalse();
        assertThat(contract.path("partyBSignedAt").isNull()).isTrue();
        // 第二段 PRD 确认版全文冗余拷贝（后台依据面）
        assertThat(data.path("prdSnapshot").asText()).isEqualTo("# PRD v3\n\n已确认版本全文");
        // 第三段动作时间线：留痕行带动作 code/两侧状态/依据/操作者两肢
        JsonNode transition = data.path("transitions").get(0);
        assertThat(transition.path("action").asInt()).isEqualTo(4);
        assertThat(transition.path("actionName").asText()).isEqualTo("签署标记");
        assertThat(transition.path("fromStatus").asInt()).isEqualTo(3);
        assertThat(transition.path("toStatus").asInt()).isEqualTo(3);
        assertThat(transition.path("basis").asText()).isEqualTo("甲方已线下用印");
        assertThat(transition.path("operatorId").asText()).isEqualTo("700100");
        assertThat(transition.path("operatorName").asText()).isEqualTo("运营·小刘");
    }

    @Test
    @DisplayName("非超管且缺少权限 → 合同三端点 403（独立权限码 contract:read/create——读写分权）")
    void given_nonSuperAdminWithoutPermission_when_contractEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(CONTRACTS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(CONTRACT_DETAIL_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(CONTRACT_CREATE_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问合同三端点返回 401")
    void given_unauthenticated_when_contractEndpoints_then_401() {
        assertThat(getWithToken(CONTRACTS_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(CONTRACT_DETAIL_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(CONTRACT_CREATE_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("仅有 contract:read（无写码）→ 创建重建 403（read ≠ create，读写不串）")
    void given_nonSuperAdminWithContractReadOnly_when_createForOrder_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(postWithToken(CONTRACT_CREATE_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且拥有 contract:create → 创建重建 200，准备中起步回执且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithContractCreate_when_createForOrder_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithContractCreate);
        ResponseEntity<String> response = postWithToken(CONTRACT_CREATE_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode receipt = objectMapper.readTree(response.getBody()).path("data");
        // 准备中起步回执：冻结集取现值、四预览字段 null 在场出 JSON null、双方签署位未落
        assertThat(receipt.path("status").asInt()).isEqualTo(1);
        assertThat(receipt.path("statusName").asText()).isEqualTo("准备中");
        assertThat(receipt.path("version").asInt()).isEqualTo(1);
        assertThat(receipt.path("needsUpdate").asBoolean()).isFalse();
        assertThat(receipt.path("partyA").isNull()).isTrue();
        assertThat(receipt.path("projectScope").isNull()).isTrue();
        assertThat(receipt.path("paymentPlan").isNull()).isTrue();
        assertThat(receipt.path("scopeDeliverables").asText()).isEqualTo("交付清单：管理后台＋小程序");
        assertThat(receipt.path("amount").asLong()).isEqualTo(128000L);
        // 新合同只冻结 confirmedVersionNo（#629）、双版本引用出 JSON null 在场
        assertThat(receipt.path("confirmedVersionNo").asInt()).isEqualTo(4);
        assertThat(receipt.path("prdVersionNo").isNull()).isTrue();
        assertThat(receipt.path("demoVersionNo").isNull()).isTrue();
        assertThat(receipt.path("partyASigned").asBoolean()).isFalse();
        assertThat(receipt.path("partyBSignedAt").isNull()).isTrue();

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（OpenApiClient 据此带
        // X-User-Id/X-User-Name 出站头；provider 合同动作以操作者为审计正身、缺头 ORD_035 拒）
        assertThat(capturedOperatorId.get()).isEqualTo(contractCreateUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(contractCreateUserNickname);
    }

    @Test
    @DisplayName("合同详情下游 ORD_020 → 北向 HTTP 404 + 信封 code=5020 + message 原文（不映射）")
    void given_ord020FromDownstream_when_getContractDetail_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.getContract(eq("3829493999999999"))).thenThrow(
                AiplatformUpstreamException.from(
                        new OpenApiClientException(404, "{\"code\":5020,\"message\":\"合同不存在\",\"data\":null}")));

        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(
                CONTRACTS_ENDPOINT + "/3829493999999999", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 5020（ORD_020＝域码 5×1000＋20），而非映射后的 404——前端比对业务码的分支活
        assertThat(root.path("code").asInt()).isEqualTo(5020);
        assertThat(root.path("message").asText()).isEqualTo("合同不存在");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 合同域六态推进写口（#105 A2，六独立写码）· 三态逐码 + 北向出口形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且缺少权限 → 六态推进六端点 403（每写操作一码——无码不串）")
    void given_nonSuperAdminWithoutPermission_when_contractAdvanceEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(postWithToken(CONTRACT_ADVANCE_ENDPOINT, CONTRACT_ADVANCE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(CONTRACT_FAIL_ENDPOINT, CONTRACT_FAIL_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(CONTRACT_WITHDRAW_ENDPOINT, CONTRACT_WITHDRAW_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(CONTRACT_VOID_ENDPOINT, CONTRACT_VOID_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(CONTRACT_SIGN_ENDPOINT, CONTRACT_SIGN_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(CONTRACT_RECORD_ENDPOINT, CONTRACT_RECORD_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问六态推进六端点返回 401")
    void given_unauthenticated_when_contractAdvanceEndpoints_then_401() {
        assertThat(postWithToken(CONTRACT_ADVANCE_ENDPOINT, CONTRACT_ADVANCE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(CONTRACT_FAIL_ENDPOINT, CONTRACT_FAIL_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(CONTRACT_WITHDRAW_ENDPOINT, CONTRACT_WITHDRAW_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(CONTRACT_VOID_ENDPOINT, CONTRACT_VOID_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(CONTRACT_SIGN_ENDPOINT, CONTRACT_SIGN_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(CONTRACT_RECORD_ENDPOINT, CONTRACT_RECORD_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("仅有 contract:read（无写码）→ 六态推进六端点 403（read ≠ 六写码，读写不串）")
    void given_nonSuperAdminWithContractReadOnly_when_advanceEndpoints_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(postWithToken(CONTRACT_ADVANCE_ENDPOINT, CONTRACT_ADVANCE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(CONTRACT_SIGN_ENDPOINT, CONTRACT_SIGN_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(CONTRACT_RECORD_ENDPOINT, CONTRACT_RECORD_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("仅 contract:write（无敏感动作码）→ 推进 200，撤回/作废 403（敏感动作独立码分权）")
    void given_nonSuperAdminWithContractWriteOnly_when_withdrawOrVoid_then_403() {
        String token = login(usernameWithAdvanceOnly);
        assertThat(postWithToken(CONTRACT_ADVANCE_ENDPOINT, CONTRACT_ADVANCE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(CONTRACT_WITHDRAW_ENDPOINT, CONTRACT_WITHDRAW_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(CONTRACT_VOID_ENDPOINT, CONTRACT_VOID_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且拥有 contract:advance → 推进 200，签署完成回执（双方签署位 true）且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithContractAdvance_when_advance_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithContractWrite);
        ResponseEntity<String> response = postWithToken(CONTRACT_ADVANCE_ENDPOINT, CONTRACT_ADVANCE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode receipt = objectMapper.readTree(response.getBody()).path("data");
        // 签署完成回执：六态 code 出 JSON number、双方签署位 true＋时点、版本不动（version 递增归 record）
        assertThat(receipt.path("status").isNumber()).isTrue();
        assertThat(receipt.path("status").asInt()).isEqualTo(4);
        assertThat(receipt.path("statusName").asText()).isEqualTo("签署完成");
        assertThat(receipt.path("version").asInt()).isEqualTo(1);
        assertThat(receipt.path("partyASigned").asBoolean()).isTrue();
        assertThat(receipt.path("partyASignedAt").asText()).isEqualTo("2026-10-20T10:00:00");
        assertThat(receipt.path("partyBSigned").asBoolean()).isTrue();
        assertThat(receipt.path("partyBSignedAt").asText()).isEqualTo("2026-10-21T09:05:00");
        // 金额 Long（分）出 JSON string（全局出口口径，同读面）
        assertThat(receipt.path("amount").asLong()).isEqualTo(128000L);
        // 七写口回执共用同一响应记录：confirmedVersionNo 在推进回执上同形在场（动作不动冻结集）
        assertThat(receipt.path("confirmedVersionNo").asInt()).isEqualTo(4);

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（provider 合同动作操作者必填 ORD_035）
        assertThat(capturedOperatorId.get()).isEqualTo(contractWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(contractWriteUserNickname);
    }

    @Test
    @DisplayName("非超管且拥有 contract:fail → 旁落失败终态 200（status 5、单方已签定格）且 operator 透传")
    void given_nonSuperAdminWithContractFail_when_fail_then_200_andOperatorPassthrough() throws Exception {
        String token = login(usernameWithContractWrite);
        ResponseEntity<String> response = postWithToken(CONTRACT_FAIL_ENDPOINT, CONTRACT_FAIL_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode receipt = objectMapper.readTree(response.getBody()).path("data");
        assertThat(receipt.path("status").asInt()).isEqualTo(5);
        assertThat(receipt.path("statusName").asText()).isEqualTo("签署失败或过期");
        assertThat(receipt.path("partyASigned").asBoolean()).isTrue();
        assertThat(receipt.path("partyBSigned").asBoolean()).isFalse();
        assertThat(receipt.path("confirmedVersionNo").asInt()).isEqualTo(4);
        assertThat(capturedOperatorId.get()).isEqualTo(contractWriteUserId);
    }

    @Test
    @DisplayName("非超管且拥有 contract:withdraw → 撤回 200（旁落终态 6）且 operator 透传")
    void given_nonSuperAdminWithContractWithdraw_when_withdraw_then_200_andOperatorPassthrough() throws Exception {
        String token = login(usernameWithContractWrite);
        ResponseEntity<String> response = postWithToken(CONTRACT_WITHDRAW_ENDPOINT, CONTRACT_WITHDRAW_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode receipt = objectMapper.readTree(response.getBody()).path("data");
        assertThat(receipt.path("status").asInt()).isEqualTo(6);
        assertThat(receipt.path("statusName").asText()).isEqualTo("已撤回或作废");
        assertThat(receipt.path("confirmedVersionNo").asInt()).isEqualTo(4);
        assertThat(capturedOperatorId.get()).isEqualTo(contractWriteUserId);
    }

    @Test
    @DisplayName("非超管且拥有 contract:void → 作废 200（与撤回同终态共形、留痕 action 分立）且 operator 透传")
    void given_nonSuperAdminWithContractVoid_when_void_then_200_andOperatorPassthrough() throws Exception {
        String token = login(usernameWithContractWrite);
        ResponseEntity<String> response = postWithToken(CONTRACT_VOID_ENDPOINT, CONTRACT_VOID_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode receipt = objectMapper.readTree(response.getBody()).path("data");
        assertThat(receipt.path("status").asInt()).isEqualTo(6);
        assertThat(receipt.path("statusName").asText()).isEqualTo("已撤回或作废");
        assertThat(receipt.path("confirmedVersionNo").asInt()).isEqualTo(4);
        assertThat(capturedOperatorId.get()).isEqualTo(contractWriteUserId);
    }

    @Test
    @DisplayName("非超管且拥有 contract:sign → 签署标记 200（party code 直通、签署位翻 true、状态不迁移）且 operator 透传")
    void given_nonSuperAdminWithContractSign_when_sign_then_200_andOperatorPassthrough() throws Exception {
        String token = login(usernameWithContractWrite);
        ResponseEntity<String> response = postWithToken(CONTRACT_SIGN_ENDPOINT, CONTRACT_SIGN_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode receipt = objectMapper.readTree(response.getBody()).path("data");
        // 落签回执：乙方签署位翻 true＋时点；状态仍签署进行中（签署标记不自动迁移——推进归 advance）
        assertThat(receipt.path("status").asInt()).isEqualTo(3);
        assertThat(receipt.path("statusName").asText()).isEqualTo("签署进行中");
        assertThat(receipt.path("partyBSigned").asBoolean()).isTrue();
        assertThat(receipt.path("partyBSignedAt").asText()).isEqualTo("2026-10-21T09:05:00");
        assertThat(receipt.path("confirmedVersionNo").asInt()).isEqualTo(4);
        assertThat(capturedOperatorId.get()).isEqualTo(contractWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(contractWriteUserNickname);
    }

    @Test
    @DisplayName("非超管且拥有 contract:record → 草稿重录 200（version +1 出 JSON number、需更新清零、冻结集取现值）且 operator 透传")
    void given_nonSuperAdminWithContractRecord_when_record_then_200_andOperatorPassthrough() throws Exception {
        String token = login(usernameWithContractWrite);
        ResponseEntity<String> response = postWithToken(CONTRACT_RECORD_ENDPOINT, CONTRACT_RECORD_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode receipt = objectMapper.readTree(response.getBody()).path("data");
        // 重录回执：version 2（+1 出 JSON number）、needsUpdate false（重冻即清零）、金额翻现值 99000
        assertThat(receipt.path("version").isNumber()).isTrue();
        assertThat(receipt.path("version").asInt()).isEqualTo(2);
        assertThat(receipt.path("needsUpdate").asBoolean()).isFalse();
        assertThat(receipt.path("amount").asLong()).isEqualTo(99000L);
        assertThat(receipt.path("partyA").asText()).isEqualTo("张三");
        assertThat(receipt.path("paymentPlan").asText()).isEqualTo("开工款 50%，验收 50%");
        assertThat(receipt.path("contractNo").asText()).isEqualTo("SG-l5f2xq9wn1");
        // 重录不动下单冻结的版本号：confirmedVersionNo 照携
        assertThat(receipt.path("confirmedVersionNo").asInt()).isEqualTo(4);
        assertThat(capturedOperatorId.get()).isEqualTo(contractWriteUserId);
    }

    @Test
    @DisplayName("推进下游 ORD_027（双方未均签）→ 北向 HTTP 409 + 信封 code=5027 + message 原文（不映射）")
    void given_ord027FromDownstream_when_advance_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.advanceContract(eq(CONTRACT_ID), any(AiplatformContractActionWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(
                        new OpenApiClientException(409,
                                "{\"code\":5027,\"message\":\"双方尚未全部签署，不能标记签署完成\",\"data\":null}")));

        String token = login(usernameWithContractWrite);
        ResponseEntity<String> response = postWithToken(CONTRACT_ADVANCE_ENDPOINT, CONTRACT_ADVANCE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 5027（ORD_027＝域码 5×1000＋27）——双方均签守卫归 provider，BFF 不预判
        assertThat(root.path("code").asInt()).isEqualTo(5027);
        assertThat(root.path("message").asText()).isEqualTo("双方尚未全部签署，不能标记签署完成");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 付款核验域（#106 A3，四码：read 两读端点共用＋三写码）· 三态逐码 + 北向出口形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且缺少权限 → 付款核验六端点 403（payment:read 三读口＋三写口各一码——无码不串）")
    void given_nonSuperAdminWithoutPermission_when_paymentEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(PAYMENT_PLAN_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PAYMENT_VOUCHER_CONTENT_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PAYMENT_PENDING_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PAYMENT_NODES_ENDPOINT, PAYMENT_NODES_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PAYMENT_VERIFY_ENDPOINT, PAYMENT_VERIFY_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PAYMENT_REJECT_ENDPOINT, PAYMENT_REJECT_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问付款核验六端点返回 401")
    void given_unauthenticated_when_paymentEndpoints_then_401() {
        assertThat(getWithToken(PAYMENT_PLAN_ENDPOINT, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(PAYMENT_VOUCHER_CONTENT_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(PAYMENT_PENDING_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(PAYMENT_NODES_ENDPOINT, PAYMENT_NODES_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(PAYMENT_VERIFY_ENDPOINT, PAYMENT_VERIFY_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(PAYMENT_REJECT_ENDPOINT, PAYMENT_REJECT_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("仅有 payment:read（无写码）→ 三写端点 403（read ≠ 三写码，读写不串）；待核验节点清单 200")
    void given_nonSuperAdminWithPaymentReadOnly_when_writeEndpoints_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(getWithToken(PAYMENT_PENDING_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(PAYMENT_NODES_ENDPOINT, PAYMENT_NODES_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PAYMENT_VERIFY_ENDPOINT, PAYMENT_VERIFY_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PAYMENT_REJECT_ENDPOINT, PAYMENT_REJECT_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("仅 payment:verify 单码 → 其余两写端点 403（三写码彼此独立——最小授权逐动作授受）")
    void given_nonSuperAdminWithVerifyOnly_when_otherTwoWriteEndpoints_then_403() {
        String token = login(usernameWithVerifyOnly);
        assertThat(postWithToken(PAYMENT_NODES_ENDPOINT, PAYMENT_NODES_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PAYMENT_REJECT_ENDPOINT, PAYMENT_REJECT_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且拥有 payment:read → 计划详情 200，顶层项目归属人六字段＋三段齐备（五节点五态 number、金额 string、留痕行、历史行）")
    void given_nonSuperAdminWithPaymentRead_when_getPlanDetail_then_200AndThreeSegmentsMirrored() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(PAYMENT_PLAN_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 顶层项目与归属人六字段（#749，issue #168）：ownerDisplayName 在 ownerKind 之前；
        // ownerKind Integer code 出 JSON number，中文名随行
        assertThat(data.path("projectId").asText()).isEqualTo("3829409001234567");
        assertThat(data.path("projectName").asText()).isEqualTo("宠物店官网");
        assertThat(data.path("ownerAccountId").asText()).isEqualTo("1001");
        assertThat(data.path("ownerDisplayName").asText()).isEqualTo("文野");
        assertThat(data.path("ownerKind").isNumber()).isTrue();
        assertThat(data.path("ownerKind").asInt()).isEqualTo(1);
        assertThat(data.path("ownerKindName").asText()).isEqualTo("账号");
        // 第一段 plan：五态 code Integer 出 JSON number（非 Long）＋中文名随行；金额类 Long（分）
        // 出 JSON string（全局出口口径）；附言码/开工门/渠道位在场
        JsonNode plan = data.path("plan");
        assertThat(plan.path("contractNo").asText()).isEqualTo("SG-l5eq8m2k7c");
        assertThat(plan.path("totalAmount").asLong()).isEqualTo(3900000L);
        assertThat(plan.path("nodes")).hasSize(5);
        assertThat(plan.path("nodes").get(0).path("status").isNumber()).isTrue();
        assertThat(plan.path("nodes").get(0).path("status").asInt()).isEqualTo(1);
        assertThat(plan.path("nodes").get(0).path("statusName").asText()).isEqualTo("待支付");
        assertThat(plan.path("nodes").get(3).path("status").asInt()).isEqualTo(4);
        assertThat(plan.path("nodes").get(4).path("status").asInt()).isEqualTo(5);
        assertThat(plan.path("nodes").get(0).path("amount").asLong()).isEqualTo(1950000L);
        assertThat(plan.path("nodes").get(0).path("remarkCode").asText()).isEqualTo("SG-l5eq8m2k7c-K1");
        assertThat(plan.path("nodes").get(0).path("kickoffGate").isBoolean()).isTrue();
        assertThat(plan.path("nodes").get(4).path("channelRefNo").asText()).isEqualTo("BANK-20261017-0001");
        assertThat(plan.path("nodes").get(4).path("receivedAt").asText()).isEqualTo("2026-10-17T10:00:00");
        // 待核验节点凭证清单（上传追加保留）
        assertThat(plan.path("nodes").get(3).path("vouchers")).hasSize(1);
        assertThat(plan.path("nodes").get(3).path("vouchers").get(0).path("fileName").asText())
                .isEqualTo("receipt-1.pdf");
        // 第二段 trails：留痕行 action/两侧状态/实到金额/操作者两肢
        JsonNode trail = data.path("trails").get(0);
        assertThat(trail.path("action").asInt()).isEqualTo(1);
        assertThat(trail.path("actionName").asText()).isEqualTo("到账核验");
        assertThat(trail.path("fromStatus").asInt()).isEqualTo(4);
        assertThat(trail.path("toStatus").asInt()).isEqualTo(5);
        assertThat(trail.path("actualAmount").asLong()).isEqualTo(195000L);
        assertThat(trail.path("operatorId").asText()).isEqualTo("700100");
        assertThat(trail.path("operatorName").asText()).isEqualTo("运营·小刘");
        // 第三段 history：历史计划行摘要（旧计划随旧合同留痕）
        assertThat(data.path("history").get(0).path("contractNo").asText()).isEqualTo("SG-l590hd3t5y");
        assertThat(data.path("history").get(0).path("nodeCount").asInt()).isEqualTo(3);
    }

    @Test
    @DisplayName("非超管且拥有 payment:read → 待核验付款节点清单 200（分页直传映射、行字段齐全含中文名、访客单 null 型）；超管 bypass 200")
    void given_nonSuperAdminWithPaymentRead_when_listPendingNodes_then_200AndPageMapped() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(PAYMENT_PENDING_ENDPOINT + "?page=2&size=5", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // 分页参数逐字出站（1-based 直传零换算）
        verify(aiplatformClient).listPendingPaymentNodes(2, 5);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 分页信封四件（total Long 出 JSON string；page/size 回显 provider 回报值）
        assertThat(data.path("total").asLong()).isEqualTo(2L);
        assertThat(data.path("page").asInt()).isEqualTo(2);
        assertThat(data.path("size").asInt()).isEqualTo(5);
        assertThat(data.path("items").size()).isEqualTo(2);
        // 账号单行：行字段齐全（归属类型码出 JSON number 且中文名随行、金额分、凭证数、提交时间）
        JsonNode accountRow = data.path("items").get(0);
        assertThat(accountRow.path("orderId").asText()).isEqualTo(ORDER_ID);
        assertThat(accountRow.path("projectId").asText()).isEqualTo("3829409001234567");
        assertThat(accountRow.path("projectName").asText()).isEqualTo("宠物店官网");
        assertThat(accountRow.path("ownerAccountId").asText()).isEqualTo("1001");
        assertThat(accountRow.path("ownerDisplayName").asText()).isEqualTo("文野");
        assertThat(accountRow.path("ownerKind").isNumber()).isTrue();
        assertThat(accountRow.path("ownerKind").asInt()).isEqualTo(1);
        assertThat(accountRow.path("ownerKindName").asText()).isEqualTo("账号");
        assertThat(accountRow.path("contractNo").asText()).isEqualTo("SG-l5eq8m2k7c");
        assertThat(accountRow.path("nodeId").asText()).isEqualTo(PAYMENT_NODE_ID);
        assertThat(accountRow.path("nodeName").asText()).isEqualTo("尾款结算一");
        assertThat(accountRow.path("amount").asLong()).isEqualTo(585000L);
        assertThat(accountRow.path("settledAmount").asLong()).isEqualTo(0L);
        assertThat(accountRow.path("remainingAmount").asLong()).isEqualTo(585000L);
        assertThat(accountRow.path("voucherCount").asInt()).isEqualTo(2);
        assertThat(accountRow.path("submittedAt").asText()).isEqualTo("2026-10-16T15:10:00");
        // 访客单行：项目缺档 null、归属账号/显示名 null、ownerKind=2 访客
        JsonNode visitorRow = data.path("items").get(1);
        assertThat(visitorRow.path("projectName").isNull()).isTrue();
        assertThat(visitorRow.path("ownerAccountId").isNull()).isTrue();
        assertThat(visitorRow.path("ownerDisplayName").isNull()).isTrue();
        assertThat(visitorRow.path("ownerKind").asInt()).isEqualTo(2);
        assertThat(visitorRow.path("ownerKindName").asText()).isEqualTo("访客");

        // 缺省分页：page=1、size=20 逐字出站
        assertThat(getWithToken(PAYMENT_PENDING_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(aiplatformClient).listPendingPaymentNodes(1, 20);

        // 超管（SUPER_ADMIN 角色、未授予 payment:read）→ 框架 bypass 放行 200（acceptance 点名三态）
        String superToken = loginFreshSuperAdmin("aiplapsga");
        assertThat(getWithToken(PAYMENT_PENDING_ENDPOINT, superToken).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    @DisplayName("待核验付款节点清单下游 400 BAD_REQUEST → 北向 HTTP 400 + 信封 code=400 + message 原文（不映射）")
    void given_badRequestFromDownstream_when_listPendingNodes_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.listPendingPaymentNodes(eq(0), anyInt()))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                        "{\"code\":400,\"message\":\"Invalid request\",\"data\":null}")));

        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(PAYMENT_PENDING_ENDPOINT + "?page=0", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 分页参数非法 400 原样透传（错误信封不映射、不顶替）
        assertThat(root.path("code").asInt()).isEqualTo(400);
        assertThat(root.path("message").asText()).isEqualTo("Invalid request");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("非超管且拥有 payment:read → 凭证内容 200 二进制直出（双 header 原值、无 ApiResponse 信封）")
    void given_nonSuperAdminWithPaymentRead_when_downloadVoucherContent_then_200BinaryWithProviderHeaders() {
        String token = login(usernameWithReadPermission);
        ResponseEntity<byte[]> response = getBinaryWithToken(PAYMENT_VOUCHER_CONTENT_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // 二进制直出无 JSON 信封：Content-Type/Content-Disposition 取 provider 原值透传，
        // 字节逐位保全（含 0xff/0x00 非法 UTF-8 锚点——%PDF-1.4 头）
        assertThat(response.getHeaders().getFirst("Content-Type")).isEqualTo("application/pdf");
        assertThat(response.getHeaders().getFirst("Content-Disposition"))
                .isEqualTo("attachment; filename=\"receipt-1.pdf\"");
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().length).isEqualTo(10);
        assertThat(response.getBody()[0]).isEqualTo((byte) 0x25);
        assertThat(response.getBody()[8]).isEqualTo((byte) 0xff);
    }

    @Test
    @DisplayName("非超管且拥有三写码 → 节点录入/核验/打回 200（北向 JSON 形状随动作态）且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithPaymentWriteCodes_when_threeActions_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithPaymentWrite);

        // 节点录入：待支付起步回执（金额 Long 出 string、五态 code 出 number）
        ResponseEntity<String> entered = postWithToken(PAYMENT_NODES_ENDPOINT, PAYMENT_NODES_BODY, token);
        assertThat(entered.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode enterReceipt = objectMapper.readTree(entered.getBody()).path("data");
        assertThat(enterReceipt.path("nodes").get(0).path("status").isNumber()).isTrue();
        assertThat(enterReceipt.path("nodes").get(0).path("status").asInt()).isEqualTo(1);
        assertThat(enterReceipt.path("nodes").get(0).path("statusName").asText()).isEqualTo("待支付");
        assertThat(enterReceipt.path("nodes").get(0).path("amount").asLong()).isEqualTo(1920000L);
        assertThat(enterReceipt.path("nodes").get(0).path("remarkCode").asText()).isEqualTo("SG-l5eq8m2k7c-K1");
        assertThat(enterReceipt.path("nodes").get(0).path("kickoffGate").asBoolean()).isTrue();

        // 到账核验：全额判定在 provider 过——已到账回执（receivedAt＝实到时间、渠道流水号落值、
        // settled 全额、remaining 0 出 string）
        ResponseEntity<String> verified = postWithToken(PAYMENT_VERIFY_ENDPOINT, PAYMENT_VERIFY_BODY, token);
        assertThat(verified.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode verifyReceipt = objectMapper.readTree(verified.getBody()).path("data");
        assertThat(verifyReceipt.path("nodes").get(0).path("status").asInt()).isEqualTo(5);
        assertThat(verifyReceipt.path("nodes").get(0).path("statusName").asText()).isEqualTo("已到账");
        assertThat(verifyReceipt.path("nodes").get(0).path("receivedAt").asText())
                .isEqualTo("2026-10-17T10:00:00");
        assertThat(verifyReceipt.path("nodes").get(0).path("channelRefNo").asText())
                .isEqualTo("BANK-20261017-0001");
        assertThat(verifyReceipt.path("nodes").get(0).path("settledAmount").asLong()).isEqualTo(1920000L);
        assertThat(verifyReceipt.path("nodes").get(0).path("remainingAmount").asLong()).isEqualTo(0L);

        // 打回：回待支付回执（settled 0——打回不动累计已核到账）
        ResponseEntity<String> rejected = postWithToken(PAYMENT_REJECT_ENDPOINT, PAYMENT_REJECT_BODY, token);
        assertThat(rejected.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode rejectReceipt = objectMapper.readTree(rejected.getBody()).path("data");
        assertThat(rejectReceipt.path("nodes").get(0).path("status").asInt()).isEqualTo(1);
        assertThat(rejectReceipt.path("nodes").get(0).path("statusName").asText()).isEqualTo("待支付");
        assertThat(rejectReceipt.path("nodes").get(0).path("settledAmount").asLong()).isEqualTo(0L);

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（provider 核验/打回动作以操作者为
        // 审计正身、缺头 ORD_043 拒——前端无法伪造留痕）
        assertThat(capturedOperatorId.get()).isEqualTo(paymentWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(paymentWriteUserNickname);
    }

    @Test
    @DisplayName("核验下游 ORD_038（状态守卫）→ 北向 HTTP 409 + 信封 code=5038 + message 原文（不映射）")
    void given_ord038FromDownstream_when_verify_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.verifyPayment(eq(ORDER_ID), eq(PAYMENT_NODE_ID),
                any(AiplatformPaymentVerifyWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(
                        new OpenApiClientException(409,
                                "{\"code\":5038,\"message\":\"付款节点当前状态不允许该操作\",\"data\":null}")));

        String token = login(usernameWithPaymentWrite);
        ResponseEntity<String> response = postWithToken(PAYMENT_VERIFY_ENDPOINT, PAYMENT_VERIFY_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 5038（ORD_038＝域码 5×1000＋38）——状态守卫归 provider，BFF 不复算
        assertThat(root.path("code").asInt()).isEqualTo(5038);
        assertThat(root.path("message").asText()).isEqualTo("付款节点当前状态不允许该操作");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 生产承接域（#107 A4，四码：read 读口＋三写码）· 三态逐码 + 北向出口形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且缺少权限 → 生产承接四端点 403（production:read 读口＋三写口各一码——无码不串）")
    void given_nonSuperAdminWithoutPermission_when_productionEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(PRODUCTION_HANDOFF_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PRODUCTION_UPDATE_ENDPOINT, PRODUCTION_UPDATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PRODUCTION_ADVANCE_ENDPOINT, PRODUCTION_ADVANCE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PRODUCTION_SUPPLEMENT_ENDPOINT, PRODUCTION_SUPPLEMENT_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问生产承接四端点返回 401")
    void given_unauthenticated_when_productionEndpoints_then_401() {
        assertThat(getWithToken(PRODUCTION_HANDOFF_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(PRODUCTION_UPDATE_ENDPOINT, PRODUCTION_UPDATE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(PRODUCTION_ADVANCE_ENDPOINT, PRODUCTION_ADVANCE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(PRODUCTION_SUPPLEMENT_ENDPOINT, PRODUCTION_SUPPLEMENT_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("仅有 production:read（无写码）→ 三写端点 403（read ≠ 三写码，读写不串）")
    void given_nonSuperAdminWithProductionReadOnly_when_writeEndpoints_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(postWithToken(PRODUCTION_UPDATE_ENDPOINT, PRODUCTION_UPDATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PRODUCTION_ADVANCE_ENDPOINT, PRODUCTION_ADVANCE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PRODUCTION_SUPPLEMENT_ENDPOINT, PRODUCTION_SUPPLEMENT_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且拥有 production:read → 承接详情 200（两态第一实值 number、留痕时间线系统建档行在场）")
    void given_nonSuperAdminWithProductionRead_when_getHandoff_then_200AndHandoffMirrored() throws Exception {
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(PRODUCTION_HANDOFF_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 两态第一实值 1=待安排生产：Integer code 出 JSON number（非 Long）＋中文名随行；
        // 承接可空段如实透传（预计开始时间 ISO）
        // 项目名（#755 平台最终契约补 projectName，issue #165）
        assertThat(data.path("projectName").asText()).isEqualTo("英语学习助手");
        assertThat(data.path("status").isNumber()).isTrue();
        assertThat(data.path("status").asInt()).isEqualTo(1);
        assertThat(data.path("statusName").asText()).isEqualTo("待安排生产");
        assertThat(data.path("contact").asText()).isEqualTo("李经理（微信 ligoods）");
        assertThat(data.path("estimatedStartAt").asText()).isEqualTo("2026-10-20T09:00:00");
        // 留痕时间线（新→旧）：最新行＝信息更新（action=3，非迁移类 from=to 在场快照）
        JsonNode trail = data.path("transitions").get(0);
        assertThat(trail.path("action").asInt()).isEqualTo(3);
        assertThat(trail.path("actionName").asText()).isEqualTo("信息更新");
        assertThat(trail.path("fromStatus").asInt()).isEqualTo(1);
        assertThat(trail.path("toStatus").asInt()).isEqualTo(1);
        assertThat(trail.path("operatorId").asText()).isEqualTo("700100");
        // 最旧行＝创建（action=1，系统触发建档——操作者＝system/开工判定，承接创建无人工口）
        JsonNode create = data.path("transitions").get(1);
        assertThat(create.path("action").asInt()).isEqualTo(1);
        assertThat(create.path("operatorId").asText()).isEqualTo("system");
        assertThat(create.path("operatorName").asText()).isEqualTo("开工判定");
    }

    @Test
    @DisplayName("非超管且拥有三写码 → 信息更新/推进/置位 200（推进回执＝两态第二实值 2=生产中）且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithProductionWriteCodes_when_threeActions_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithProductionWrite);

        // 信息更新：承接现值回执（状态不动 1=待安排生产——留痕行 from=to 归 provider 落）
        ResponseEntity<String> updated = postWithToken(PRODUCTION_UPDATE_ENDPOINT, PRODUCTION_UPDATE_BODY, token);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode updateReceipt = objectMapper.readTree(updated.getBody()).path("data");
        assertThat(updateReceipt.path("status").asInt()).isEqualTo(1);
        assertThat(updateReceipt.path("contact").asText()).isEqualTo("李经理（微信 ligoods）");

        // 推进：两态唯一边走完——回执＝两态第二实值 2=生产中（可空段 null 如实透传）
        ResponseEntity<String> advanced = postWithToken(PRODUCTION_ADVANCE_ENDPOINT, PRODUCTION_ADVANCE_BODY, token);
        assertThat(advanced.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode advanceReceipt = objectMapper.readTree(advanced.getBody()).path("data");
        assertThat(advanceReceipt.path("status").asInt()).isEqualTo(2);
        assertThat(advanceReceipt.path("statusName").asText()).isEqualTo("生产中");
        assertThat(advanceReceipt.path("contact").isNull()).isTrue();

        // 置位：data null（ApiResponse<Void>——无回读面，信封即回执）
        ResponseEntity<String> supplemented =
                postWithToken(PRODUCTION_SUPPLEMENT_ENDPOINT, PRODUCTION_SUPPLEMENT_BODY, token);
        assertThat(supplemented.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(objectMapper.readTree(supplemented.getBody()).path("data").isNull()).isTrue();

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（provider 推进/更新动作以操作者为
        // 审计正身、缺头 PRJ_059 拒——前端无法伪造留痕）
        assertThat(capturedOperatorId.get()).isEqualTo(productionWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(productionWriteUserNickname);
    }

    @Test
    @DisplayName("推进下游 PRJ_056（生产中稳态）→ 北向 HTTP 409 + 信封 code=4056 + message 原文（不映射）")
    void given_prj056FromDownstream_when_advance_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.advanceProductionHandoff(eq(PROJECT_ID),
                any(AiplatformProductionActionWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(
                        new OpenApiClientException(409,
                                "{\"code\":4056,\"message\":\"生产承接当前状态不允许该操作\",\"data\":null}")));

        String token = login(usernameWithProductionWrite);
        ResponseEntity<String> response = postWithToken(PRODUCTION_ADVANCE_ENDPOINT, PRODUCTION_ADVANCE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 4056（PRJ_056＝域码 4×1000＋56）——两态唯一边守卫归 provider，BFF 不复算
        assertThat(root.path("code").asInt()).isEqualTo(4056);
        assertThat(root.path("message").asText()).isEqualTo("生产承接当前状态不允许该操作");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 供应商账号域（#110 B1，四码：read 四读端点共用＋三写码）· 三态逐码 + 北向出口形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且缺少权限 → 供应商账号十三端点 403（provider-account:read 七读端点共用＋六写口各一码——无码不串）")
    void given_nonSuperAdminWithoutPermission_when_providerAccountEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(PROVIDER_ACCOUNTS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PROVIDER_ACCOUNTS_ENDPOINT, PROVIDER_ACCOUNT_CREATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, PROVIDER_ACCOUNT_UPDATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT + "/remote-models", token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT + "/traces", token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        // 余额提醒六口（#151）：三读口复用 read、三写口各一码
        assertThat(postWithToken(PROVIDER_ACCOUNT_BALANCE_REFRESH_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERTS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_ENDPOINT,
                PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_TRACES_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(PROVIDER_ACCOUNT_BALANCE_THRESHOLD_ENDPOINT,
                PROVIDER_ACCOUNT_BALANCE_THRESHOLD_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问供应商账号十三端点返回 401")
    void given_unauthenticated_when_providerAccountEndpoints_then_401() {
        assertThat(getWithToken(PROVIDER_ACCOUNTS_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(PROVIDER_ACCOUNTS_ENDPOINT, PROVIDER_ACCOUNT_CREATE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(putWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, PROVIDER_ACCOUNT_UPDATE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(deleteWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT + "/remote-models", null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT + "/traces", null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(PROVIDER_ACCOUNT_BALANCE_REFRESH_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERTS_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(putWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_ENDPOINT,
                PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_TRACES_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(putWithToken(PROVIDER_ACCOUNT_BALANCE_THRESHOLD_ENDPOINT,
                PROVIDER_ACCOUNT_BALANCE_THRESHOLD_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("仅有 provider-account:read（无写码）→ 六写端点 403（read ≠ 六写码，读写不串——remote-models/余额三读口复用 read 不越权写）")
    void given_nonSuperAdminWithProviderAccountReadOnly_when_writeEndpoints_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(postWithToken(PROVIDER_ACCOUNTS_ENDPOINT, PROVIDER_ACCOUNT_CREATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, PROVIDER_ACCOUNT_UPDATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(PROVIDER_ACCOUNT_BALANCE_REFRESH_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_ENDPOINT,
                PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(PROVIDER_ACCOUNT_BALANCE_THRESHOLD_ENDPOINT,
                PROVIDER_ACCOUNT_BALANCE_THRESHOLD_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且拥有 provider-account:read → 清单/单行/远端清单/留痕 200（vendor 随行＋apiKey 掩码照实透传＋对照结构＋留痕三形）")
    void given_nonSuperAdminWithProviderAccountRead_when_fourReadEndpoints_then_200AndMaskedMirrored()
            throws Exception {
        String token = login(usernameWithReadPermission);

        // 清单：两通道行（deepseek 在前）；vendor 归一供应商随行；掩码两面如实透传：null＝未配置、
        // 尾 4 位＝已配置（provider 单点掩码，admin 不二次处理不尝试解掩）
        ResponseEntity<String> listed = getWithToken(PROVIDER_ACCOUNTS_ENDPOINT, token);
        assertThat(listed.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode providers = objectMapper.readTree(listed.getBody()).path("data");
        assertThat(providers).hasSize(2);
        assertThat(providers.get(0).path("providerKey").asText()).isEqualTo("deepseek");
        assertThat(providers.get(0).path("vendor").asText()).isEqualTo("deepseek");
        assertThat(providers.get(0).path("apiKeyMasked").isNull()).isTrue();
        assertThat(providers.get(1).path("providerKey").asText()).isEqualTo(PROVIDER_KEY);
        assertThat(providers.get(1).path("vendor").asText()).isEqualTo("volcengine");
        assertThat(providers.get(1).path("apiKeyMasked").asText()).isEqualTo("****cd12");
        assertThat(providers.get(1).path("enabled").asBoolean()).isTrue();

        // 单行：八件全绑定（vendor 紧随 providerKey＋掩码＋最近写者）
        ResponseEntity<String> detail = getWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, token);
        assertThat(detail.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode provider = objectMapper.readTree(detail.getBody()).path("data");
        assertThat(provider.path("providerKey").asText()).isEqualTo(PROVIDER_KEY);
        assertThat(provider.path("vendor").asText()).isEqualTo("volcengine");
        assertThat(provider.path("baseUrl").asText()).isEqualTo("https://ark.cn-beijing.volces.com/api/v3");
        assertThat(provider.path("apiKeyMasked").asText()).isEqualTo("****cd12");
        assertThat(provider.path("operatorId").asText()).isEqualTo("700210");
        assertThat(provider.path("updatedAt").asText()).isEqualTo("2026-11-02T15:20:00");

        // 远端清单：对照结构（trackedConfigKeys 空＝建议入库、非空＝已入库〔真实配对〕；
        // status=Shutdown 如实转述；staleConfigs 过时一行——实际模型名不在远端清单；旧字段名
        // trackedTierKeys/staleTiers 不在场）——只读探测不动库
        ResponseEntity<String> pulled =
                postWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT + "/remote-models", token);
        assertThat(pulled.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode catalog = objectMapper.readTree(pulled.getBody()).path("data");
        assertThat(catalog.path("providerKey").asText()).isEqualTo(PROVIDER_KEY);
        assertThat(catalog.path("remoteModels")).hasSize(5);
        assertThat(catalog.path("remoteModels").get(0).path("trackedConfigKeys").get(0).asText())
                .isEqualTo("flash");
        // #711 远端条目 inputModalities 北向逐字段在场：给了原样预填、未给空数组
        assertThat(catalog.path("remoteModels").get(0).path("inputModalities").size()).isEqualTo(2);
        assertThat(catalog.path("remoteModels").get(0).path("inputModalities").get(0).asText())
                .isEqualTo("text");
        assertThat(catalog.path("remoteModels").get(0).path("inputModalities").get(1).asText())
                .isEqualTo("image");
        assertThat(catalog.path("remoteModels").get(2).path("inputModalities").isArray()).isTrue();
        assertThat(catalog.path("remoteModels").get(2).path("inputModalities").isEmpty()).isTrue();
        assertThat(catalog.path("remoteModels").get(1).path("trackedConfigKeys").get(0).asText())
                .isEqualTo("pro");
        assertThat(catalog.path("remoteModels").get(2).path("trackedConfigKeys").isEmpty()).isTrue();
        assertThat(catalog.path("remoteModels").get(3).path("trackedConfigKeys").get(0).asText())
                .isEqualTo("doubao-flagship");
        assertThat(catalog.path("remoteModels").get(4).path("status").asText()).isEqualTo("Shutdown");
        assertThat(catalog.path("staleConfigs").get(0).path("configKey").asText()).isEqualTo("deepseek-v3");
        assertThat(catalog.path("staleConfigs").get(0).path("enabled").asBoolean()).isFalse();
        // 旧字段名不得回潮（配置键字段随模型配置域改名）：trackedTierKeys/staleTiers/tierKey
        assertThat(catalog.path("remoteModels").get(0).has("trackedTierKeys")).isFalse();
        assertThat(catalog.has("staleTiers")).isFalse();
        assertThat(catalog.path("staleConfigs").get(0).has("tierKey")).isFalse();

        // 留痕：三痕三形（换 key 痕掩码两侧各一面/创建痕 old 全 null/删除痕 new 全 null）——
        // append-only 跨行存活；vendor 新旧值随形（创建痕 oldVendor null/删除痕 newVendor null）
        ResponseEntity<String> traces =
                getWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT + "/traces", token);
        assertThat(traces.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode traceList = objectMapper.readTree(traces.getBody()).path("data");
        assertThat(traceList).hasSize(3);
        assertThat(traceList.get(0).path("oldVendor").asText()).isEqualTo("volcengine");
        assertThat(traceList.get(0).path("newVendor").asText()).isEqualTo("volcengine");
        assertThat(traceList.get(0).path("oldApiKeyMasked").asText()).isEqualTo("****ab12");
        assertThat(traceList.get(0).path("newApiKeyMasked").asText()).isEqualTo("****cd12");
        assertThat(traceList.get(1).path("oldVendor").isNull()).isTrue();
        assertThat(traceList.get(1).path("newVendor").asText()).isEqualTo("volcengine");
        assertThat(traceList.get(1).path("oldApiKeyMasked").isNull()).isTrue();
        assertThat(traceList.get(1).path("oldEnabled").isNull()).isTrue();
        assertThat(traceList.get(2).path("oldVendor").asText()).isEqualTo("deepseek");
        assertThat(traceList.get(2).path("newVendor").isNull()).isTrue();
        assertThat(traceList.get(2).path("newBaseUrl").isNull()).isTrue();
        assertThat(traceList.get(2).path("newEnabled").isNull()).isTrue();
    }

    @Test
    @DisplayName("非超管且拥有三写码 → 创建/维护/删除 200（回执掩码＋删除 data null）且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithProviderAccountWriteCodes_when_threeActions_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithProviderAccountWrite);

        // 创建：请求体 vendor 归一供应商原样抵达出站 wire（BFF 不从 providerKey 推导不代填）；
        // 回执 apiKey 已掩码（尾 4 位忠实透传——admin 全链零明文 key 回显）
        ResponseEntity<String> created =
                postWithToken(PROVIDER_ACCOUNTS_ENDPOINT, PROVIDER_ACCOUNT_CREATE_BODY, token);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode createReceipt = objectMapper.readTree(created.getBody()).path("data");
        assertThat(createReceipt.path("providerKey").asText()).isEqualTo("moonshot");
        assertThat(createReceipt.path("vendor").asText()).isEqualTo("moonshot");
        assertThat(createReceipt.path("apiKeyMasked").asText()).isEqualTo("****9f2c");
        var createCaptor = ArgumentCaptor.forClass(AiplatformProviderAccountCreateWireRequest.class);
        verify(aiplatformClient).createProviderAccount(createCaptor.capture());
        assertThat(createCaptor.getValue().vendor()).isEqualTo("moonshot");

        // 维护：回执＝更新后现值（baseUrl 终态替换＋缺省肢保真——vendor/apiKey/enabled null＝
        // 保持现值，换 key 后回执出新 key 掩码）
        ResponseEntity<String> updated =
                putWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, PROVIDER_ACCOUNT_UPDATE_BODY, token);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode updateReceipt = objectMapper.readTree(updated.getBody()).path("data");
        assertThat(updateReceipt.path("vendor").asText()).isEqualTo("volcengine");
        assertThat(updateReceipt.path("baseUrl").asText()).isEqualTo("https://ark.cn-beijing.volces.com/api/v4");
        assertThat(updateReceipt.path("apiKeyMasked").asText()).isEqualTo("****77e1");

        // 删除：data null（ApiResponse<Void>——信封即回执，无回读面）
        ResponseEntity<String> deleted = deleteWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, token);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(objectMapper.readTree(deleted.getBody()).path("data").isNull()).isTrue();

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（provider 写操作必留痕、缺头
        // PRJ_034 拒——前端无法伪造留痕）
        assertThat(capturedOperatorId.get()).isEqualTo(providerAccountWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(providerAccountWriteUserNickname);
    }

    @Test
    @DisplayName("删除下游 PRJ_072（仍被模型配置或候选行引用）→ 北向 HTTP 409 + 信封 code=4072 + message 原文（不映射）")
    void given_prj072FromDownstream_when_deleteProvider_then_errorEnvelopePassedThrough() throws Exception {
        doThrow(AiplatformUpstreamException.from(
                new OpenApiClientException(409,
                        "{\"code\":4072,\"message\":\"该通道仍被模型配置或候选行引用，先删改这些配置行（候选随档删）再删通道\","
                                + "\"data\":null}")))
                .when(aiplatformClient).deleteProviderAccount(eq(PROVIDER_KEY));

        String token = login(usernameWithProviderAccountWrite);
        ResponseEntity<String> response = deleteWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 4072（PRJ_072＝域码 4×1000＋72）——悬空引用拦截归 provider，
        // BFF 不前置查询不代判
        assertThat(root.path("code").asInt()).isEqualTo(4072);
        assertThat(root.path("message").asText())
                .isEqualTo("该通道仍被模型配置或候选行引用，先删改这些配置行（候选随档删）再删通道");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("更新请求体缺字段（不携 vendor/apiKey/enabled）→ 绑定层落 null 与显式 null 同态＝保持现值出站")
    void given_updateBodyWithMissingLimbs_when_updateProvider_then_boundAsNullSameAsExplicit()
            throws Exception {
        String token = login(usernameWithProviderAccountWrite);

        // 缺字段态：请求体只携 baseUrl（vendor/apiKey/enabled 整体缺省——非显式 null）。北向 Jackson
        // 绑定缺字段＝null，与显式 null 同态：wire 请求体 null 在场＝保持现值（provider 侧
        // 判定，BFF 不臆造默认值）；显式 null 态由三写码用例的 PROVIDER_ACCOUNT_UPDATE_BODY 覆盖
        ResponseEntity<String> response = putWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT,
                "{\"baseUrl\":\"https://ark.cn-beijing.volces.com/api/v5\"}", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // 绑定等价证据：出站 wire 请求体 vendor/apiKey/enabled 三 null（缺字段 ≡ 显式 null）
        var captor = ArgumentCaptor.forClass(AiplatformProviderAccountUpdateWireRequest.class);
        verify(aiplatformClient).updateProviderAccount(eq(PROVIDER_KEY), captor.capture());
        assertThat(captor.getValue().baseUrl()).isEqualTo("https://ark.cn-beijing.volces.com/api/v5");
        assertThat(captor.getValue().vendor()).isNull();
        assertThat(captor.getValue().apiKey()).isNull();
        assertThat(captor.getValue().enabled()).isNull();
    }

    @Test
    @DisplayName("非超管且拥有 provider-account:read → 余额告警/设置/留痕三读口 200（告警行/设置四件/留痕 id 数字型别逐字段透传）")
    void given_nonSuperAdminWithProviderAccountRead_when_balanceReadEndpoints_then_200AndShapesMirrored()
            throws Exception {
        String token = login(usernameWithReadPermission);

        // 告警读面：收件邮箱随包＋告警行七件（low/red 两态；数值为 JSON number）
        ResponseEntity<String> alertsResp =
                getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERTS_ENDPOINT, token);
        assertThat(alertsResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode alertsData = objectMapper.readTree(alertsResp.getBody()).path("data");
        assertThat(alertsData.path("recipientEmail").asText()).isEqualTo("ops@example.com");
        assertThat(alertsData.path("alerts")).hasSize(1);
        JsonNode alert = alertsData.path("alerts").get(0);
        assertThat(alert.path("providerKey").asText()).isEqualTo("deepseek");
        assertThat(alert.path("balanceAmount").isNumber()).isTrue();
        assertThat(alert.path("balanceAmount").decimalValue()).isEqualByComparingTo("42.5");
        assertThat(alert.path("balanceCurrency").asText()).isEqualTo("CNY");
        assertThat(alert.path("balanceThreshold").decimalValue()).isEqualByComparingTo("100.00");
        assertThat(alert.path("low").asBoolean()).isTrue();
        assertThat(alert.path("red").asBoolean()).isFalse();
        assertThat(alert.path("checkedAt").asText()).isEqualTo("2026-12-14T09:00:00");

        // 设置读面：四件逐字段
        ResponseEntity<String> settingsResp =
                getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_ENDPOINT, token);
        assertThat(settingsResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode settings = objectMapper.readTree(settingsResp.getBody()).path("data");
        assertThat(settings.path("recipientEmail").asText()).isEqualTo("ops@example.com");
        assertThat(settings.path("operatorId").asText()).isEqualTo("700210");
        assertThat(settings.path("operatorName").asText()).isEqualTo("运营·余额管理员");
        assertThat(settings.path("updatedAt").asText()).isEqualTo("2026-12-14T09:30:00");

        // 留痕读面：最近先；id 为数字型别（int64 JSON number——不套 TSID 字符串）
        ResponseEntity<String> tracesResp =
                getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_TRACES_ENDPOINT, token);
        assertThat(tracesResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode traces = objectMapper.readTree(tracesResp.getBody()).path("data");
        assertThat(traces).hasSize(2);
        JsonNode thresholdTrace = traces.get(0);
        assertThat(thresholdTrace.path("id").isNumber()).isTrue();
        assertThat(thresholdTrace.path("id").isTextual()).isFalse();
        assertThat(thresholdTrace.path("id").asLong()).isEqualTo(700300000000002L);
        assertThat(thresholdTrace.path("kind").isNumber()).isTrue();
        assertThat(thresholdTrace.path("kind").asInt()).isEqualTo(2);
        assertThat(thresholdTrace.path("kindName").asText()).isEqualTo("阈值");
        assertThat(thresholdTrace.path("providerKey").asText()).isEqualTo("deepseek");
        assertThat(thresholdTrace.path("oldValue").asText()).isEqualTo("100.00");
        assertThat(thresholdTrace.path("newValue").asText()).isEqualTo("80.00");
        assertThat(thresholdTrace.path("operatorId").asText()).isEqualTo("700210");
        assertThat(thresholdTrace.path("operatorName").asText()).isEqualTo("运营·余额管理员");
        assertThat(thresholdTrace.path("createdAt").asText()).isEqualTo("2026-12-14T09:30:00");
        JsonNode emailTrace = traces.get(1);
        assertThat(emailTrace.path("id").isNumber()).isTrue();
        assertThat(emailTrace.path("id").asLong()).isEqualTo(700300000000001L);
        assertThat(emailTrace.path("kind").asInt()).isEqualTo(1);
        assertThat(emailTrace.path("kindName").asText()).isEqualTo("收件邮箱");
        assertThat(emailTrace.path("providerKey").isNull()).isTrue();
        assertThat(emailTrace.path("oldValue").isNull()).isTrue();
        assertThat(emailTrace.path("newValue").asText()).isEqualTo("ops@example.com");
    }

    @Test
    @DisplayName("provider-account:write 运营 → 刷新/改设置/改阈值 200（操作者透传＋回执形状）；读口 403（读写分权）")
    void given_nonSuperAdminWithProviderAccountWrite_when_balanceWrites_then_200AndReadEndpoints403() throws Exception {
        String token = login(usernameWithProviderBalanceWrite);

        // 刷新：回执＝账号清单（含 8 余额字段，数值 JSON number）；操作者经 RequestContext 抵达出站
        ResponseEntity<String> refreshed =
                postWithToken(PROVIDER_ACCOUNT_BALANCE_REFRESH_ENDPOINT, token);
        assertThat(refreshed.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode refreshRows = objectMapper.readTree(refreshed.getBody()).path("data");
        assertThat(refreshRows).hasSize(2);
        JsonNode refreshedVolcengine = refreshRows.get(1);
        assertThat(refreshedVolcengine.path("providerKey").asText()).isEqualTo(PROVIDER_KEY);
        assertThat(refreshedVolcengine.path("balanceQueryable").asBoolean()).isTrue();
        assertThat(refreshedVolcengine.path("balanceThreshold").isNumber()).isTrue();
        assertThat(refreshedVolcengine.path("balanceThreshold").decimalValue()).isEqualByComparingTo("100.00");
        assertThat(refreshedVolcengine.path("balanceAmount").decimalValue()).isEqualByComparingTo("42.5");
        assertThat(refreshedVolcengine.path("balanceCurrency").asText()).isEqualTo("CNY");
        assertThat(refreshedVolcengine.path("balanceAvailable").asBoolean()).isTrue();
        assertThat(refreshedVolcengine.path("balanceLow").asBoolean()).isTrue();
        assertThat(refreshedVolcengine.path("balanceRed").asBoolean()).isFalse();
        assertThat(refreshedVolcengine.path("balanceCheckedAt").asText()).isEqualTo("2026-11-02T15:20:00");
        assertThat(capturedOperatorId.get()).isEqualTo(providerBalanceWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(providerBalanceWriteUserNickname);

        // 改设置：回执同设置读面
        ResponseEntity<String> settingsUpdated = putWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_ENDPOINT,
                PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_BODY, token);
        assertThat(settingsUpdated.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode settingsData = objectMapper.readTree(settingsUpdated.getBody()).path("data");
        assertThat(settingsData.path("recipientEmail").asText()).isEqualTo("ops@example.com");
        assertThat(settingsData.path("operatorId").asText()).isEqualTo("700210");
        assertThat(settingsData.path("updatedAt").asText()).isEqualTo("2026-12-14T09:30:00");
        assertThat(capturedOperatorId.get()).isEqualTo(providerBalanceWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(providerBalanceWriteUserNickname);
        var settingsCaptor = ArgumentCaptor.forClass(
                AiplatformProviderAccountBalanceAlertSettingsWireRequest.class);
        verify(aiplatformClient).updateProviderAccountBalanceAlertSettings(settingsCaptor.capture());
        assertThat(settingsCaptor.getValue().recipientEmail()).isEqualTo("ops@example.com");

        // 改阈值：回执＝该账号行（含余额字段）；操作者透传；阈值 BigDecimal 明文出站
        ResponseEntity<String> thresholdUpdated = putWithToken(PROVIDER_ACCOUNT_BALANCE_THRESHOLD_ENDPOINT,
                PROVIDER_ACCOUNT_BALANCE_THRESHOLD_BODY, token);
        assertThat(thresholdUpdated.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode thresholdData = objectMapper.readTree(thresholdUpdated.getBody()).path("data");
        assertThat(thresholdData.path("providerKey").asText()).isEqualTo(PROVIDER_KEY);
        assertThat(thresholdData.path("balanceThreshold").isNumber()).isTrue();
        assertThat(thresholdData.path("balanceAmount").isNumber()).isTrue();
        assertThat(capturedOperatorId.get()).isEqualTo(providerBalanceWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(providerBalanceWriteUserNickname);
        var thresholdCaptor = ArgumentCaptor.forClass(
                AiplatformProviderAccountBalanceThresholdWireRequest.class);
        verify(aiplatformClient).updateProviderAccountBalanceThreshold(eq(PROVIDER_KEY),
                thresholdCaptor.capture());
        assertThat(thresholdCaptor.getValue().threshold()).isEqualByComparingTo("80.00");

        // 域级写码不含读码——账号读口与余额三读口均 403（读写分权）
        assertThat(getWithToken(PROVIDER_ACCOUNTS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERTS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_TRACES_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        // 域级写码合并（provider-account:write）：账号写运营（同持一码）同样可调余额刷新写口
        String accountWriteToken = login(usernameWithProviderAccountWrite);
        assertThat(postWithToken(PROVIDER_ACCOUNT_BALANCE_REFRESH_ENDPOINT, accountWriteToken).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    @DisplayName("账号行未查询余额 → 北向 JSON null 如实在场（balanceAmount/balanceAvailable/balanceCheckedAt 不伪装 0/false 也不省略字段）")
    void given_unqueriedBalanceAccount_when_listProviders_then_nullFieldsSerializedPresent() throws Exception {
        when(aiplatformClient.listProviderAccounts()).thenReturn(List.of(
                new AiplatformProviderAccountWireResponse(
                        "deepseek", "deepseek", "https://api.deepseek.com", null, true,
                        null, null, LocalDateTime.of(2026, 10, 20, 10, 0, 0),
                        true, new BigDecimal("100.00"), null, "CNY", null, false, false, null)));

        ResponseEntity<String> response = getWithToken(PROVIDER_ACCOUNTS_ENDPOINT, login(usernameWithReadPermission));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode row = objectMapper.readTree(response.getBody()).path("data").get(0);
        // 可空余额三件：字段在场且为 JSON null（不伪装 0/false，也不因 null 被省略）
        assertThat(row.has("balanceAmount")).isTrue();
        assertThat(row.path("balanceAmount").isNull()).isTrue();
        assertThat(row.has("balanceAvailable")).isTrue();
        assertThat(row.path("balanceAvailable").isNull()).isTrue();
        assertThat(row.has("balanceCheckedAt")).isTrue();
        assertThat(row.path("balanceCheckedAt").isNull()).isTrue();
        // 非可空字段照常：threshold 数值、布尔 false 如实
        assertThat(row.path("balanceThreshold").isNumber()).isTrue();
        assertThat(row.path("balanceThreshold").decimalValue()).isEqualByComparingTo("100.00");
        assertThat(row.path("balanceLow").asBoolean()).isFalse();
        assertThat(row.path("balanceRed").asBoolean()).isFalse();
        assertThat(row.path("balanceQueryable").asBoolean()).isTrue();
        assertThat(row.path("balanceCurrency").asText()).isEqualTo("CNY");
    }

    @Test
    @DisplayName("余额写口下游错误（PRJ_034／PRJ_108／PRJ_065／PRJ_107）→ 北向 HTTP 状态＋数字业务码＋message 原样透传")
    void given_downstreamErrors_when_balanceWrites_then_envelopesPassedThrough() throws Exception {
        String token = login(usernameWithProviderBalanceWrite);

        // 改设置缺操作者头：400 + 4034
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                "{\"code\":4034,\"message\":\"操作者不能为空\",\"data\":null}")))
                .when(aiplatformClient).updateProviderAccountBalanceAlertSettings(
                        any(AiplatformProviderAccountBalanceAlertSettingsWireRequest.class));
        ResponseEntity<String> operatorMissing = putWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_ENDPOINT,
                PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_BODY, token);
        assertThat(operatorMissing.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode operatorMissingRoot = objectMapper.readTree(operatorMissing.getBody());
        assertThat(operatorMissingRoot.path("code").asInt()).isEqualTo(4034);
        assertThat(operatorMissingRoot.path("message").asText()).isEqualTo("操作者不能为空");
        assertThat(operatorMissingRoot.path("data").isNull()).isTrue();

        // 收件邮箱格式不对：400 + 4108
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                "{\"code\":4108,\"message\":\"收件邮箱格式不对：not-an-email\",\"data\":null}")))
                .when(aiplatformClient).updateProviderAccountBalanceAlertSettings(
                        any(AiplatformProviderAccountBalanceAlertSettingsWireRequest.class));
        ResponseEntity<String> badEmail = putWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_ENDPOINT,
                "{\"recipientEmail\":\"not-an-email\"}", token);
        assertThat(badEmail.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode badEmailRoot = objectMapper.readTree(badEmail.getBody());
        assertThat(badEmailRoot.path("code").asInt()).isEqualTo(4108);
        assertThat(badEmailRoot.path("message").asText()).isEqualTo("收件邮箱格式不对：not-an-email");
        assertThat(badEmailRoot.path("data").isNull()).isTrue();

        // 改阈值账号不存在：404 + 4065
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(404,
                "{\"code\":4065,\"message\":\"供应商账号不存在\",\"data\":null}")))
                .when(aiplatformClient).updateProviderAccountBalanceThreshold(eq(PROVIDER_KEY),
                        any(AiplatformProviderAccountBalanceThresholdWireRequest.class));
        ResponseEntity<String> notFound = putWithToken(PROVIDER_ACCOUNT_BALANCE_THRESHOLD_ENDPOINT,
                PROVIDER_ACCOUNT_BALANCE_THRESHOLD_BODY, token);
        assertThat(notFound.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode notFoundRoot = objectMapper.readTree(notFound.getBody());
        assertThat(notFoundRoot.path("code").asInt()).isEqualTo(4065);
        assertThat(notFoundRoot.path("message").asText()).isEqualTo("供应商账号不存在");

        // 阈值必须大于 0：400 + 4107
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                "{\"code\":4107,\"message\":\"余额提醒阈值必须大于 0（元）：0\",\"data\":null}")))
                .when(aiplatformClient).updateProviderAccountBalanceThreshold(eq(PROVIDER_KEY),
                        any(AiplatformProviderAccountBalanceThresholdWireRequest.class));
        ResponseEntity<String> badThreshold = putWithToken(PROVIDER_ACCOUNT_BALANCE_THRESHOLD_ENDPOINT,
                "{\"threshold\":0}", token);
        assertThat(badThreshold.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode badThresholdRoot = objectMapper.readTree(badThreshold.getBody());
        assertThat(badThresholdRoot.path("code").asInt()).isEqualTo(4107);
        assertThat(badThresholdRoot.path("message").asText()).isEqualTo("余额提醒阈值必须大于 0（元）：0");
    }

    @Test
    @DisplayName("旧码 model-provider:* 四码均不再被 PermissionScanner 注册 → 角色授权拒绝（ADMIN_009 权限不存在，无别名兼容）")
    void given_legacyModelProviderCodes_when_assignPermissions_then_rejectedAsUnregistered() {
        String suffix = uuidSuffix();
        Long legacyRoleId = roleAppService.create(
                new CreateRoleCommand("旧模型供应商码角色_" + suffix, "AIPLAMPOLD_" + suffix,
                        "仅持已停用旧码 admin:aiplatform:model-provider:*", 117, null));
        for (String legacyCode : List.of(
                "admin:aiplatform:model-provider:read",
                "admin:aiplatform:model-provider:create",
                "admin:aiplatform:model-provider:update",
                "admin:aiplatform:model-provider:delete")) {
            assertThatThrownBy(() -> roleAppService.assignPermissions(legacyRoleId,
                    new AssignPermissionsCommand(List.of(legacyCode))))
                    .as("旧码 %s 应因未注册而被拒绝", legacyCode)
                    .isInstanceOf(DomainException.class)
                    .matches(e -> "ADMIN_009".equals(((DomainException) e).getCodeMessage().code()));
        }
    }

    @Test
    @DisplayName("超管（SUPER_ADMIN 角色、未授予 provider-account 七码）→ 供应商账号十三端点 200（框架 bypass 放行）")
    void given_superAdminWithoutProviderAccountCodes_when_thirteenEndpoints_then_200ByBypass() {
        // 超管自包含种子（#144/#145/#147 同款）：不授予任何权限，完全依赖框架
        // AuthorizationBypassResolver 放行——票面验收点名三态「无码 403/有码放行/超管 bypass」
        String token = loginFreshSuperAdmin("aiplapsa");

        assertThat(getWithToken(PROVIDER_ACCOUNTS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(PROVIDER_ACCOUNTS_ENDPOINT, PROVIDER_ACCOUNT_CREATE_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(putWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, PROVIDER_ACCOUNT_UPDATE_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(deleteWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT + "/remote-models", token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(PROVIDER_ACCOUNT_DETAIL_ENDPOINT + "/traces", token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        // 余额提醒六口（#151）：三读口复用 read、三新写码——超管 bypass 全放行
        assertThat(postWithToken(PROVIDER_ACCOUNT_BALANCE_REFRESH_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERTS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(putWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_ENDPOINT,
                PROVIDER_ACCOUNT_BALANCE_ALERT_SETTINGS_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(PROVIDER_ACCOUNT_BALANCE_ALERT_TRACES_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(putWithToken(PROVIDER_ACCOUNT_BALANCE_THRESHOLD_ENDPOINT,
                PROVIDER_ACCOUNT_BALANCE_THRESHOLD_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    // ========== 模型配置域（#138，四码：read 三读端点共用＋三写码）· 三态逐码 + 北向出口形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且缺少权限 → 模型配置六端点 403（model-config:read 三读端点共用＋三写口各一码——无码不串、通道码不越权配置）")
    void given_nonSuperAdminWithoutPermission_when_modelConfigEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(MODEL_CONFIGS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(MODEL_CONFIG_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(MODEL_CONFIGS_ENDPOINT, MODEL_CONFIG_CREATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(MODEL_CONFIG_DETAIL_ENDPOINT, MODEL_CONFIG_UPDATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(MODEL_CONFIG_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(MODEL_CONFIG_DETAIL_ENDPOINT + "/traces", token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        // 通道/配置分权（两域独立 controller 面的本意）：持有通道三写码
        // （provider-account:create/update/delete）不含配置码——配置端点照 403（权限码精确
        // 匹配，通道码不越权配置写口）
        String channelWriteToken = login(usernameWithProviderAccountWrite);
        assertThat(postWithToken(MODEL_CONFIGS_ENDPOINT, MODEL_CONFIG_CREATE_BODY, channelWriteToken)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(MODEL_CONFIG_DETAIL_ENDPOINT, channelWriteToken)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问模型配置六端点返回 401")
    void given_unauthenticated_when_modelConfigEndpoints_then_401() {
        assertThat(getWithToken(MODEL_CONFIGS_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(MODEL_CONFIG_DETAIL_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(MODEL_CONFIGS_ENDPOINT, MODEL_CONFIG_CREATE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(putWithToken(MODEL_CONFIG_DETAIL_ENDPOINT, MODEL_CONFIG_UPDATE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(deleteWithToken(MODEL_CONFIG_DETAIL_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(MODEL_CONFIG_DETAIL_ENDPOINT + "/traces", null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("仅有 model-config:read（无写码）→ 三写端点 403（read ≠ 三写码，读写不串——含通道四码亦不越权配置写口）")
    void given_nonSuperAdminWithModelConfigReadOnly_when_writeEndpoints_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(postWithToken(MODEL_CONFIGS_ENDPOINT, MODEL_CONFIG_CREATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(MODEL_CONFIG_DETAIL_ENDPOINT, MODEL_CONFIG_UPDATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(MODEL_CONFIG_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且拥有 model-config:read → 清单/单行/留痕 200（配置行六要素＋enabled=true 键集＝绑定下拉数据源＋留痕三形）")
    void given_nonSuperAdminWithModelConfigRead_when_threeReadEndpoints_then_200AndConfigShapeMirrored()
            throws Exception {
        String token = login(usernameWithReadPermission);

        // 清单：两档行（开发库种子键序）；配置行六要素如实——语义键/实际模型名/所属通道/
        // 显示名/启用态/深度思考开关（enabled=true 键集即绑定改配置下拉数据源与即时校验放行值域）
        ResponseEntity<String> listed = getWithToken(MODEL_CONFIGS_ENDPOINT, token);
        assertThat(listed.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode configs = objectMapper.readTree(listed.getBody()).path("data");
        assertThat(configs).hasSize(2);
        assertThat(configs.get(0).path("configKey").asText()).isEqualTo("pro");
        assertThat(configs.get(0).path("providerKey").asText()).isEqualTo("deepseek");
        assertThat(configs.get(0).path("modelName").asText()).isEqualTo("deepseek-v4-pro");
        assertThat(configs.get(0).path("displayName").asText()).isEqualTo("强模型档");
        assertThat(configs.get(0).path("enabled").asBoolean()).isTrue();
        assertThat(configs.get(0).path("thinkingEnabled").asBoolean()).isTrue();
        // #711 输入模态北向逐字段在场（string[] 数组）
        assertThat(configs.get(0).path("inputModalities").isArray()).isTrue();
        assertThat(configs.get(0).path("inputModalities").get(0).asText()).isEqualTo("text");
        assertThat(configs.get(0).path("inputModalities").get(1).asText()).isEqualTo("image");
        // 旧字段名 tierKey 不得在场（wire fixture 对齐 swagger——configKey 逐字）
        assertThat(configs.get(0).has("tierKey")).isFalse();
        assertThat(configs.get(1).path("configKey").asText()).isEqualTo(CONFIG_KEY);
        assertThat(configs.get(1).path("modelName").asText()).isEqualTo("deepseek-v4-flash-ga-260731");

        // 单行：九件全绑定（升版后现值＋最近写者）
        ResponseEntity<String> detail = getWithToken(MODEL_CONFIG_DETAIL_ENDPOINT, token);
        assertThat(detail.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode config = objectMapper.readTree(detail.getBody()).path("data");
        assertThat(config.path("configKey").asText()).isEqualTo(CONFIG_KEY);
        assertThat(config.path("modelName").asText()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(config.path("displayName").asText()).isEqualTo("快模型档");
        assertThat(config.path("thinkingEnabled").asBoolean()).isTrue();
        assertThat(config.path("inputModalities").size()).isEqualTo(2);
        assertThat(config.path("inputModalities").get(0).asText()).isEqualTo("text");
        assertThat(config.path("operatorId").asText()).isEqualTo("700210");
        assertThat(config.path("updatedAt").asText()).isEqualTo("2026-11-02T15:20:00");

        // 留痕：三痕三形（升模型版本痕 modelName 两侧异值且开思考/创建痕 old 五件 null/删除痕
        // new 五件 null）——append-only 跨行存活；留痕读面不要求行存在（traces 复用 read）
        ResponseEntity<String> traces = getWithToken(MODEL_CONFIG_DETAIL_ENDPOINT + "/traces", token);
        assertThat(traces.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode traceList = objectMapper.readTree(traces.getBody()).path("data");
        assertThat(traceList).hasSize(3);
        assertThat(traceList.get(0).path("oldModelName").asText()).isEqualTo("deepseek-v4-flash-ga-260501");
        assertThat(traceList.get(0).path("newModelName").asText()).isEqualTo("deepseek-v4-flash-ga-260731");
        assertThat(traceList.get(0).path("oldThinkingEnabled").asBoolean()).isFalse();
        assertThat(traceList.get(0).path("newThinkingEnabled").asBoolean()).isTrue();
        // #711 痕迹新旧输入模态：升级痕 old [text] → new [text,image]；创建痕 old null；删除痕 new null
        assertThat(traceList.get(0).path("oldInputModalities").get(0).asText()).isEqualTo("text");
        assertThat(traceList.get(0).path("newInputModalities").size()).isEqualTo(2);
        assertThat(traceList.get(0).path("newInputModalities").get(1).asText()).isEqualTo("image");
        assertThat(traceList.get(1).path("oldProviderKey").isNull()).isTrue();
        assertThat(traceList.get(1).path("oldEnabled").isNull()).isTrue();
        assertThat(traceList.get(1).path("oldThinkingEnabled").isNull()).isTrue();
        assertThat(traceList.get(1).path("oldInputModalities").isNull()).isTrue();
        assertThat(traceList.get(1).path("newInputModalities").get(0).asText()).isEqualTo("text");
        assertThat(traceList.get(2).path("newModelName").isNull()).isTrue();
        assertThat(traceList.get(2).path("newEnabled").isNull()).isTrue();
        assertThat(traceList.get(2).path("newThinkingEnabled").isNull()).isTrue();
        assertThat(traceList.get(2).path("newInputModalities").isNull()).isTrue();
        assertThat(traceList.get(2).path("oldInputModalities").get(0).asText()).isEqualTo("text");
    }

    @Test
    @DisplayName("非超管且拥有三写码 → 创建/维护/删除 200（回执与 GET 同形＋删除 data null）且 RequestContext 透传登录 operator")
    void given_nonSuperAdminWithModelConfigWriteCodes_when_threeActions_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithModelConfigWrite);

        // 创建：回执＝新配置行（勾选入库复用创建写口——modelName 填远端清单条目 modelId）
        ResponseEntity<String> created =
                postWithToken(MODEL_CONFIGS_ENDPOINT, MODEL_CONFIG_CREATE_BODY, token);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode createReceipt = objectMapper.readTree(created.getBody()).path("data");
        assertThat(createReceipt.path("configKey").asText()).isEqualTo("doubao-lite");
        assertThat(createReceipt.path("modelName").asText()).isEqualTo("doubao-seed-2-1-flash-250615");
        assertThat(createReceipt.path("displayName").isNull()).isTrue();
        // 北向 inputModalities 数组经 Jackson 绑定后原样出站到 wire（不丢不归一）
        ArgumentCaptor<AiplatformModelConfigCreateWireRequest> createWireCaptor =
                ArgumentCaptor.forClass(AiplatformModelConfigCreateWireRequest.class);
        verify(aiplatformClient).createConfig(createWireCaptor.capture());
        assertThat(createWireCaptor.getValue().inputModalities()).containsExactly("text", "image");

        // 维护：回执＝升版后现值（displayName null＝终态清空回落语义键、两开关缺省＝保持现值）
        ResponseEntity<String> updated =
                putWithToken(MODEL_CONFIG_DETAIL_ENDPOINT, MODEL_CONFIG_UPDATE_BODY, token);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode updateReceipt = objectMapper.readTree(updated.getBody()).path("data");
        assertThat(updateReceipt.path("modelName").asText()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(updateReceipt.path("displayName").isNull()).isTrue();
        ArgumentCaptor<AiplatformModelConfigUpdateWireRequest> updateWireCaptor =
                ArgumentCaptor.forClass(AiplatformModelConfigUpdateWireRequest.class);
        verify(aiplatformClient).updateConfig(eq(CONFIG_KEY), updateWireCaptor.capture());
        assertThat(updateWireCaptor.getValue().inputModalities()).isNull();

        // 删除：data null（ApiResponse<Void>——信封即回执，无回读面）
        ResponseEntity<String> deleted = deleteWithToken(MODEL_CONFIG_DETAIL_ENDPOINT, token);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(objectMapper.readTree(deleted.getBody()).path("data").isNull()).isTrue();

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（provider 写操作必留痕、缺头
        // PRJ_034 拒——前端无法伪造留痕）
        assertThat(capturedOperatorId.get()).isEqualTo(modelConfigWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(modelConfigWriteUserNickname);
    }

    @Test
    @DisplayName("删除下游 PRJ_073（仍被绑定引用）→ 北向 HTTP 409 + 信封 code=4073 + message 原文（不映射）")
    void given_prj073FromDownstream_when_deleteConfig_then_errorEnvelopePassedThrough() throws Exception {
        doThrow(AiplatformUpstreamException.from(
                new OpenApiClientException(409,
                        "{\"code\":4073,\"message\":\"该配置仍被智能体运营配置绑定，先改绑或清空绑定再删"
                                + "（临时下线用停用不删行）\",\"data\":null}")))
                .when(aiplatformClient).deleteConfig(eq(CONFIG_KEY));

        String token = login(usernameWithModelConfigWrite);
        ResponseEntity<String> response = deleteWithToken(MODEL_CONFIG_DETAIL_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 4073（PRJ_073＝域码 4×1000＋73）——悬空绑定拦截归 provider
        // （model_config_key 引用面在 provider，BFF 不前置查询不代判）
        assertThat(root.path("code").asInt()).isEqualTo(4073);
        assertThat(root.path("message").asText())
                .isEqualTo("该配置仍被智能体运营配置绑定，先改绑或清空绑定再删（临时下线用停用不删行）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("更新请求体缺字段（不携 displayName/enabled/thinkingEnabled）→ 绑定层落 null 与显式 null 同态＝终态清空/保持现值出站")
    void given_updateBodyWithMissingLimbs_when_updateConfig_then_boundAsNullSameAsExplicit()
            throws Exception {
        String token = login(usernameWithModelConfigWrite);

        // 缺字段态：请求体只携 providerKey/modelName（displayName/enabled/thinkingEnabled 整体
        // 缺省——非显式 null）。北向 Jackson 绑定缺字段＝null，与显式 null 同态：wire 请求体
        // null 在场＝displayName 终态清空回落语义键/两开关保持现值（provider 侧判定，BFF 不
        // 臆造默认值）；显式 null 态由三写码用例的 MODEL_CONFIG_UPDATE_BODY 覆盖
        ResponseEntity<String> response = putWithToken(MODEL_CONFIG_DETAIL_ENDPOINT,
                "{\"providerKey\":\"deepseek\",\"modelName\":\"doubao-seed-2-1-flash-261031\"}", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // 绑定等价证据：出站 wire 请求体 displayName/enabled/thinkingEnabled 三 null（缺字段 ≡ 显式 null）
        var captor = ArgumentCaptor.forClass(AiplatformModelConfigUpdateWireRequest.class);
        verify(aiplatformClient).updateConfig(eq(CONFIG_KEY), captor.capture());
        assertThat(captor.getValue().providerKey()).isEqualTo("deepseek");
        assertThat(captor.getValue().modelName()).isEqualTo("doubao-seed-2-1-flash-261031");
        assertThat(captor.getValue().displayName()).isNull();
        assertThat(captor.getValue().enabled()).isNull();
        assertThat(captor.getValue().thinkingEnabled()).isNull();
        assertThat(captor.getValue().inputModalities()).isNull();
    }

    @Test
    @DisplayName("更新请求体显式 inputModalities=[] → 绑定为空数组原样出站（清空为不支持），与缺省/null 保持现值可区分")
    void given_updateBodyWithEmptyInputModalities_when_updateConfig_then_emptyArrayPassedToWireDistinctFromNull()
            throws Exception {
        String token = login(usernameWithModelConfigWrite);

        // 显式空数组＝清空为不支持（#711）——北向绑定为空 List 而非 null，原样出站到 wire
        ResponseEntity<String> response = putWithToken(MODEL_CONFIG_DETAIL_ENDPOINT,
                "{\"providerKey\":\"deepseek\",\"modelName\":\"deepseek-v4-flash-ga-261031\","
                        + "\"inputModalities\":[]}", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var captor = ArgumentCaptor.forClass(AiplatformModelConfigUpdateWireRequest.class);
        verify(aiplatformClient).updateConfig(eq(CONFIG_KEY), captor.capture());
        assertThat(captor.getValue().inputModalities()).isNotNull().isEmpty();
    }

    // ========== 候选队列（#139，三写码 candidate:create/update/delete＋两读端点复用 model-config:read）· 三态逐码 + 北向出口形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且缺少权限 → 候选队列五端点 403；仅持 model-config:read 无写码 → 候选三写口 403（读写分权）")
    void given_nonSuperAdminWithoutPermission_when_candidateEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(CANDIDATES_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(CANDIDATES_ENDPOINT, CANDIDATE_CREATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(CANDIDATE_DETAIL_ENDPOINT, CANDIDATE_UPDATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(CANDIDATE_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(CANDIDATES_ENDPOINT + "/traces", token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        // 候选队列写口与配置本体同挂 model-config:write（域级写码合并）；仅持 model-config:read
        // 的读角色三写口 403（读写分权）
        String readOnlyToken = login(usernameWithReadPermission);
        assertThat(postWithToken(CANDIDATES_ENDPOINT, CANDIDATE_CREATE_BODY, readOnlyToken)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问候选队列五端点返回 401")
    void given_unauthenticated_when_candidateEndpoints_then_401() {
        assertThat(getWithToken(CANDIDATES_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(CANDIDATES_ENDPOINT, CANDIDATE_CREATE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(putWithToken(CANDIDATE_DETAIL_ENDPOINT, CANDIDATE_UPDATE_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(deleteWithToken(CANDIDATE_DETAIL_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(CANDIDATES_ENDPOINT + "/traces", null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("仅有 model-config:read（无候选写码）→ 候选三写端点 403（read ≠ 三写码，读写不串——候选读面复用配置读码不带入写权）")
    void given_nonSuperAdminWithModelConfigReadOnly_when_candidateWriteEndpoints_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(postWithToken(CANDIDATES_ENDPOINT, CANDIDATE_CREATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(CANDIDATE_DETAIL_ENDPOINT, CANDIDATE_UPDATE_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(CANDIDATE_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且拥有 model-config:read → 候选清单/留痕 200（队列序/通道/模型名/行级启停含停用行＋留痕新增/换指向/启停三形——traces 复用 read）")
    void given_nonSuperAdminWithModelConfigRead_when_twoCandidateReadEndpoints_then_200AndShapeMirrored()
            throws Exception {
        String token = login(usernameWithReadPermission);

        // 清单：三候选按队列序——priority 1 种子镜像行（最近写者 null）、2 主备、3 停用行如实在场
        //（含停用行——启停过滤是装配语义，读面不剔除）
        ResponseEntity<String> listed = getWithToken(CANDIDATES_ENDPOINT, token);
        assertThat(listed.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode candidates = objectMapper.readTree(listed.getBody()).path("data");
        assertThat(candidates).hasSize(3);
        assertThat(candidates.get(0).path("priority").asInt()).isEqualTo(1);
        assertThat(candidates.get(0).path("providerKey").asText()).isEqualTo("deepseek");
        assertThat(candidates.get(0).path("modelName").asText()).isEqualTo("deepseek-flash");
        assertThat(candidates.get(0).path("enabled").asBoolean()).isTrue();
        assertThat(candidates.get(0).path("operatorId").isNull()).isTrue();
        assertThat(candidates.get(1).path("priority").asInt()).isEqualTo(2);
        assertThat(candidates.get(1).path("modelName").asText()).isEqualTo("deepseek-v4-flash-ga-261201");
        assertThat(candidates.get(1).path("operatorName").asText()).isEqualTo("运营·候选队列管理员");
        assertThat(candidates.get(2).path("priority").asInt()).isEqualTo(3);
        assertThat(candidates.get(2).path("providerKey").asText()).isEqualTo("deepseek-2");
        assertThat(candidates.get(2).path("enabled").asBoolean()).isFalse();
        assertThat(candidates.get(2).path("updatedAt").asText()).isEqualTo("2026-12-01T10:30:00");

        // 留痕：三痕三形（旧身份删除痕 new 四件 null／新身份新增痕 old 四件 null——换指向成对；
        // 启停痕同身份 priority 两侧同值 enabled 翻转）——留痕读面不要求配置存在
        ResponseEntity<String> traces = getWithToken(CANDIDATES_ENDPOINT + "/traces", token);
        assertThat(traces.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode traceList = objectMapper.readTree(traces.getBody()).path("data");
        assertThat(traceList).hasSize(3);
        assertThat(traceList.get(0).path("oldPriority").asInt()).isEqualTo(2);
        assertThat(traceList.get(0).path("oldModelName").asText()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(traceList.get(0).path("newPriority").isNull()).isTrue();
        assertThat(traceList.get(0).path("newEnabled").isNull()).isTrue();
        assertThat(traceList.get(1).path("oldPriority").isNull()).isTrue();
        assertThat(traceList.get(1).path("oldProviderKey").isNull()).isTrue();
        assertThat(traceList.get(1).path("newPriority").asInt()).isEqualTo(2);
        assertThat(traceList.get(1).path("newModelName").asText()).isEqualTo("deepseek-v4-flash-ga-261201");
        assertThat(traceList.get(2).path("oldPriority").asInt()).isEqualTo(3);
        assertThat(traceList.get(2).path("newPriority").asInt()).isEqualTo(3);
        assertThat(traceList.get(2).path("oldEnabled").asBoolean()).isTrue();
        assertThat(traceList.get(2).path("newEnabled").asBoolean()).isFalse();
        assertThat(traceList.get(2).path("operatorId").asText()).isEqualTo("700214");
    }

    @Test
    @DisplayName("非超管且拥有候选三写码 → 增/改/删 200（回执＝整队列）且 RequestContext 透传登录 operator；无读码则读口 403")
    void given_nonSuperAdminWithCandidateWriteCodes_when_threeActions_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithCandidateWrite);

        // 增（追加队尾）：回执＝整队列四行——新候选在 priority 4
        ResponseEntity<String> added = postWithToken(CANDIDATES_ENDPOINT, CANDIDATE_CREATE_BODY, token);
        assertThat(added.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode addReceipt = objectMapper.readTree(added.getBody()).path("data");
        assertThat(addReceipt).hasSize(4);
        assertThat(addReceipt.get(3).path("priority").asInt()).isEqualTo(4);
        assertThat(addReceipt.get(3).path("providerKey").asText()).isEqualTo("deepseek-2");
        assertThat(addReceipt.get(3).path("modelName").asText()).isEqualTo("deepseek-flash");
        assertThat(addReceipt.get(0).path("priority").asInt()).isEqualTo(1);

        // 改（队列序 2 行级停用）：回执＝整队列——priority 2 enabled false
        ResponseEntity<String> updated =
                putWithToken(CANDIDATE_DETAIL_ENDPOINT, CANDIDATE_UPDATE_BODY, token);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode updateReceipt = objectMapper.readTree(updated.getBody()).path("data");
        assertThat(updateReceipt).hasSize(3);
        assertThat(updateReceipt.get(1).path("priority").asInt()).isEqualTo(2);
        assertThat(updateReceipt.get(1).path("enabled").asBoolean()).isFalse();

        // 删（队列序 2）：回执＝整队列压实——两行，原 priority 3 补位到 2（非 data null——区别于
        // 配置删除口）
        ResponseEntity<String> deleted = deleteWithToken(CANDIDATE_DETAIL_ENDPOINT, token);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode deleteReceipt = objectMapper.readTree(deleted.getBody()).path("data");
        assertThat(deleteReceipt).hasSize(2);
        assertThat(deleteReceipt.get(1).path("priority").asInt()).isEqualTo(2);
        assertThat(deleteReceipt.get(1).path("modelName").asText()).isEqualTo("deepseek-v4-pro");

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（provider 候选编排必留痕、
        // 缺头 PRJ_034 拒——前端无法伪造留痕）
        assertThat(capturedOperatorId.get()).isEqualTo(candidateWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(candidateWriteUserNickname);

        // 读写不串：候选三写码不含读码——两读端点照 403（复用的 model-config:read 不随写码带入）
        assertThat(getWithToken(CANDIDATES_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(CANDIDATES_ENDPOINT + "/traces", token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("删除下游 PRJ_092（最后一个候选不可删）→ 北向 HTTP 409 + 信封 code=4092 + message 原文（不映射）")
    void given_prj092FromDownstream_when_deleteCandidate_then_errorEnvelopePassedThrough() throws Exception {
        doThrow(AiplatformUpstreamException.from(
                new OpenApiClientException(409,
                        "{\"code\":4092,\"message\":\"配置须保留至少一个候选（整队下线走配置停用，不删空供给定义）"
                                + "\",\"data\":null}")))
                .when(aiplatformClient).deleteConfigCandidate(eq(CONFIG_KEY), eq(1));

        String token = login(usernameWithCandidateWrite);
        ResponseEntity<String> response = deleteWithToken(CANDIDATES_ENDPOINT + "/1", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 4092（PRJ_092＝域码 4×1000＋92）——供给定义非空守卫归 provider
        // （整队下线走配置停用不删空，BFF 不前置计数不代判）
        assertThat(root.path("code").asInt()).isEqualTo(4092);
        assertThat(root.path("message").asText())
                .isEqualTo("配置须保留至少一个候选（整队下线走配置停用，不删空供给定义）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("候选更新请求体缺字段（不携 providerKey/modelName/priority）→ 绑定层落 null 与显式 null 同态＝保持现值/原地出站")
    void given_candidateUpdateBodyWithMissingLimbs_when_updateCandidate_then_boundAsNullSameAsExplicit()
            throws Exception {
        String token = login(usernameWithCandidateWrite);

        // 缺字段态：请求体只携 enabled=false（providerKey/modelName/priority 整体缺省——非显式
        // null）。北向 Jackson 绑定缺字段＝null，与显式 null 同态：wire 请求体 null 在场＝保持
        // 现值/原地（provider 侧判定，BFF 不臆造默认值——原生类型会把 priority 绑成 0 越界）
        ResponseEntity<String> response = putWithToken(CANDIDATE_DETAIL_ENDPOINT,
                "{\"enabled\":false}", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // 绑定等价证据：出站 wire 请求体 providerKey/modelName/priority 三 null（缺字段 ≡ 显式 null）
        var captor = ArgumentCaptor.forClass(AiplatformModelConfigCandidateUpdateWireRequest.class);
        verify(aiplatformClient).updateConfigCandidate(eq(CONFIG_KEY), eq(PRIORITY), captor.capture());
        assertThat(captor.getValue().providerKey()).isNull();
        assertThat(captor.getValue().modelName()).isNull();
        assertThat(captor.getValue().enabled()).isFalse();
        assertThat(captor.getValue().priority()).isNull();
    }

    // ========== 能力配置新域（#152，父 spec #149 阶段 3——三读端点复用 capability-config:read＋三写码各一码）· 三态逐码 + 北向出口形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且缺少权限 → 能力配置六端点 403（三读端点复用 capability-config:read＋三写口各一码——无码不串、配置写码不越权能力配置写口）")
    void given_nonSuperAdminWithoutPermission_when_capabilityConfigEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(CAPABILITY_CONFIGS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(CAPABILITY_CANDIDATES_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(CAPABILITY_CANDIDATES_ENDPOINT, CAPABILITY_CANDIDATE_CREATE_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(CAPABILITY_CANDIDATE_DETAIL_ENDPOINT, CAPABILITY_CANDIDATE_UPDATE_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(CAPABILITY_CANDIDATE_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(CAPABILITY_TRACES_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        // 跨域分权：持有模型配置三写码（model-config:create/update/delete）不含能力配置码——照 403
        String configWriteToken = login(usernameWithModelConfigWrite);
        assertThat(postWithToken(CAPABILITY_CANDIDATES_ENDPOINT, CAPABILITY_CANDIDATE_CREATE_BODY,
                configWriteToken).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(CAPABILITY_CANDIDATE_DETAIL_ENDPOINT, CAPABILITY_CANDIDATE_UPDATE_BODY,
                configWriteToken).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(CAPABILITY_CANDIDATE_DETAIL_ENDPOINT, configWriteToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问能力配置六端点返回 401")
    void given_unauthenticated_when_capabilityConfigEndpoints_then_401() {
        assertThat(getWithToken(CAPABILITY_CONFIGS_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(CAPABILITY_CANDIDATES_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(CAPABILITY_CANDIDATES_ENDPOINT, CAPABILITY_CANDIDATE_CREATE_BODY, null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(putWithToken(CAPABILITY_CANDIDATE_DETAIL_ENDPOINT, CAPABILITY_CANDIDATE_UPDATE_BODY, null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(deleteWithToken(CAPABILITY_CANDIDATE_DETAIL_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(CAPABILITY_TRACES_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("仅有 capability-config:read（无写码）→ 三写端点 403（read ≠ 三写码，读写不串——三读端点共用 read）")
    void given_nonSuperAdminWithCapabilityConfigReadOnly_when_writeEndpoints_then_403() {
        String token = login(usernameWithReadPermission);
        assertThat(postWithToken(CAPABILITY_CANDIDATES_ENDPOINT, CAPABILITY_CANDIDATE_CREATE_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putWithToken(CAPABILITY_CANDIDATE_DETAIL_ENDPOINT, CAPABILITY_CANDIDATE_UPDATE_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteWithToken(CAPABILITY_CANDIDATE_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且拥有 capability-config:read → 清单/候选队列/留痕三读口 200（固定能力键＋候选 9 件＋掩码照实＋留痕三形——traces 复用 read）")
    void given_nonSuperAdminWithCapabilityConfigRead_when_threeReadEndpoints_then_200AndShapeMirrored()
            throws Exception {
        String token = login(usernameWithReadPermission);

        // 清单：两能力固定键（web_search 联网搜索／web_fetch 网页抓取）＋各自候选队列
        ResponseEntity<String> listed = getWithToken(CAPABILITY_CONFIGS_ENDPOINT, token);
        assertThat(listed.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode capabilities = objectMapper.readTree(listed.getBody()).path("data");
        assertThat(capabilities).hasSize(2);
        assertThat(capabilities.get(0).path("capabilityKey").asText()).isEqualTo("web_search");
        assertThat(capabilities.get(0).path("displayName").asText()).isEqualTo("联网搜索");
        JsonNode webSearchCandidates = capabilities.get(0).path("candidates");
        assertThat(webSearchCandidates).hasSize(2);
        assertThat(webSearchCandidates.get(0).path("priority").asInt()).isEqualTo(1);
        assertThat(webSearchCandidates.get(0).path("providerKey").asText()).isEqualTo("deepseek");
        assertThat(webSearchCandidates.get(0).path("vendor").asText()).isEqualTo("deepseek");
        assertThat(webSearchCandidates.get(0).path("baseUrl").asText()).isEqualTo("https://api.deepseek.com");
        assertThat(webSearchCandidates.get(0).path("apiKeyMasked").asText()).isEqualTo("****ab12");
        assertThat(webSearchCandidates.get(0).path("enabled").asBoolean()).isTrue();
        assertThat(webSearchCandidates.get(0).path("operatorId").isNull()).isTrue();
        assertThat(webSearchCandidates.get(1).path("priority").asInt()).isEqualTo(2);
        assertThat(webSearchCandidates.get(1).path("providerKey").asText()).isEqualTo("bocha");
        assertThat(webSearchCandidates.get(1).path("enabled").asBoolean()).isFalse();
        assertThat(webSearchCandidates.get(1).path("operatorName").asText()).isEqualTo("运营·能力配置管理员");
        assertThat(capabilities.get(1).path("capabilityKey").asText()).isEqualTo("web_fetch");

        // 候选队列读面：整队列两行、priority 升序、含停用行
        ResponseEntity<String> candidatesResponse = getWithToken(CAPABILITY_CANDIDATES_ENDPOINT, token);
        assertThat(candidatesResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode candidates = objectMapper.readTree(candidatesResponse.getBody()).path("data");
        assertThat(candidates).hasSize(2);
        assertThat(candidates.get(0).path("priority").asInt()).isEqualTo(1);
        assertThat(candidates.get(1).path("enabled").asBoolean()).isFalse();

        // 留痕：三痕三形（启停痕 enabled 翻转／新增痕 old 三件 null／删除痕 new 三件 null）
        ResponseEntity<String> traces = getWithToken(CAPABILITY_TRACES_ENDPOINT, token);
        assertThat(traces.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode traceList = objectMapper.readTree(traces.getBody()).path("data");
        assertThat(traceList).hasSize(3);
        assertThat(traceList.get(0).path("id").asText()).isEqualTo("3930000003333333");
        assertThat(traceList.get(0).path("oldPriority").asInt()).isEqualTo(2);
        assertThat(traceList.get(0).path("oldEnabled").asBoolean()).isTrue();
        assertThat(traceList.get(0).path("newEnabled").asBoolean()).isFalse();
        assertThat(traceList.get(1).path("oldPriority").isNull()).isTrue();
        assertThat(traceList.get(1).path("newPriority").asInt()).isEqualTo(2);
        assertThat(traceList.get(1).path("newProviderKey").asText()).isEqualTo("bocha");
        assertThat(traceList.get(2).path("oldPriority").asInt()).isEqualTo(2);
        assertThat(traceList.get(2).path("newPriority").isNull()).isTrue();
        assertThat(traceList.get(2).path("newEnabled").isNull()).isTrue();
        assertThat(traceList.get(2).path("operatorName").asText()).isEqualTo("运营·能力配置管理员");
    }

    @Test
    @DisplayName("非超管且拥有能力配置三写码 → 增/改/删 200（回执＝整队列）且 RequestContext 透传登录 operator；无读码则三读口 403")
    void given_nonSuperAdminWithCapabilityWriteCodes_when_threeActions_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithCapabilityWrite);

        // 增（追加队尾）：回执＝整队列三行——新候选在 priority 3
        ResponseEntity<String> added = postWithToken(CAPABILITY_CANDIDATES_ENDPOINT,
                CAPABILITY_CANDIDATE_CREATE_BODY, token);
        assertThat(added.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode addReceipt = objectMapper.readTree(added.getBody()).path("data");
        assertThat(addReceipt).hasSize(3);
        assertThat(addReceipt.get(2).path("priority").asInt()).isEqualTo(3);
        assertThat(addReceipt.get(2).path("providerKey").asText()).isEqualTo("bocha");
        assertThat(addReceipt.get(2).path("enabled").asBoolean()).isTrue();

        // 改（队列序 2 行级停用）：回执＝整队列——priority 2 enabled false
        ResponseEntity<String> updated = putWithToken(CAPABILITY_CANDIDATE_DETAIL_ENDPOINT,
                CAPABILITY_CANDIDATE_UPDATE_BODY, token);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode updateReceipt = objectMapper.readTree(updated.getBody()).path("data");
        assertThat(updateReceipt).hasSize(2);
        assertThat(updateReceipt.get(1).path("priority").asInt()).isEqualTo(2);
        assertThat(updateReceipt.get(1).path("enabled").asBoolean()).isFalse();

        // 删（队列序 2）：回执＝整队列压实——一行，原 priority 1 留存
        ResponseEntity<String> deleted = deleteWithToken(CAPABILITY_CANDIDATE_DETAIL_ENDPOINT, token);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode deleteReceipt = objectMapper.readTree(deleted.getBody()).path("data");
        assertThat(deleteReceipt).hasSize(1);
        assertThat(deleteReceipt.get(0).path("providerKey").asText()).isEqualTo("deepseek");

        // 操作者身份不经 body——经 RequestContext 抵达出站调用点（provider 能力候选编排必留痕、
        // 缺头 PRJ_034 拒——前端无法伪造留痕）
        assertThat(capturedOperatorId.get()).isEqualTo(capabilityWriteUserId);
        assertThat(capturedOperatorName.get()).isEqualTo(capabilityWriteUserNickname);

        // 读写不串：能力配置三写码不含读码——三读口照 403（capability-config:read 不随写码带入）
        assertThat(getWithToken(CAPABILITY_CONFIGS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(CAPABILITY_CANDIDATES_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(CAPABILITY_TRACES_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("超管（SUPER_ADMIN 角色、未授予能力配置四码）→ 六端点 200（框架 bypass 放行）")
    void given_superAdmin_when_capabilityConfigEndpoints_then_200() {
        // 超管自包含种子（#144/#145 同款）：不授予任何权限，完全依赖框架 AuthorizationBypassResolver
        // 放行——三态「无码 403/有码放行/超管 bypass」闭环
        String token = loginFreshSuperAdmin("aiplaccsa");
        assertThat(getWithToken(CAPABILITY_CONFIGS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(CAPABILITY_CANDIDATES_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(CAPABILITY_CANDIDATES_ENDPOINT, CAPABILITY_CANDIDATE_CREATE_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(putWithToken(CAPABILITY_CANDIDATE_DETAIL_ENDPOINT, CAPABILITY_CANDIDATE_UPDATE_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(deleteWithToken(CAPABILITY_CANDIDATE_DETAIL_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(CAPABILITY_TRACES_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    @DisplayName("下游 PRJ_095（能力不存在）→ 北向 HTTP 404 + 信封 code=4095 + message 原文（不映射）")
    void given_prj095FromDownstream_when_capabilityCandidates_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.listCapabilityCandidates(eq("unknown-capability"))).thenThrow(
                AiplatformUpstreamException.from(new OpenApiClientException(404,
                        "{\"code\":4095,\"message\":\"能力不存在或不是独立接口类能力（可配候选队列的能力：web_search、web_fetch）\","
                                + "\"data\":null}")));

        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(
                CAPABILITY_CONFIGS_ENDPOINT + "/unknown-capability/candidates", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        // 信封 code＝数字业务码 4095（PRJ_095＝域码 4×1000＋95）+ provider message 原样
        assertThat(root.path("code").asInt()).isEqualTo(4095);
        assertThat(root.path("message").asText())
                .isEqualTo("能力不存在或不是独立接口类能力（可配候选队列的能力：web_search、web_fetch）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("下游 PRJ_099（候选已在队列）→ 北向 HTTP 409 + 信封 code=4099 + message 原文（不映射）")
    void given_prj099FromDownstream_when_addCapabilityCandidate_then_errorEnvelopePassedThrough() throws Exception {
        when(aiplatformClient.addCapabilityCandidate(eq(CAPABILITY_KEY),
                any(AiplatformCapabilityCandidateCreateWireRequest.class)))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(409,
                        "{\"code\":4099,\"message\":\"候选已在队列：bocha（同一供应商账号的重复候选无备胎价值——换账号行）\","
                                + "\"data\":null}")));

        String token = login(usernameWithCapabilityWrite);
        ResponseEntity<String> response = postWithToken(CAPABILITY_CANDIDATES_ENDPOINT,
                CAPABILITY_CANDIDATE_CREATE_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(4099);
        assertThat(root.path("message").asText())
                .isEqualTo("候选已在队列：bocha（同一供应商账号的重复候选无备胎价值——换账号行）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 平台用户（#162，父 spec #160 第 6 节——user:read 五读口 + 三用户路径动账写口
    // billing:grant/manual-topup/adjust；旧混合写口 /billing/grant|manual-topups|adjustments 删除）
    // · 三态逐码 + 北向出口形状 + 操作者透传 ==========

    @Test
    @DisplayName("非超管且缺少权限 → 平台用户五读口与五写口全 403（无码不串）")
    void given_nonSuperAdminWithoutPermission_when_userAndBillingEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        for (String path : List.of(USERS_ENDPOINT, USER_ACCOUNT_ENDPOINT, USER_PROJECTS_ENDPOINT,
                USER_BILLING_ENTRIES_ENDPOINT, USER_BILLING_ACTIONS_ENDPOINT)) {
            assertThat(getWithToken(path, token).getStatusCode()).as("读口 %s 应 403", path)
                    .isEqualTo(HttpStatus.FORBIDDEN);
        }
        assertThat(postWithToken(USER_BILLING_GRANT_ENDPOINT, USER_GRANT_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(USER_BILLING_MANUAL_TOPUP_ENDPOINT, USER_MANUAL_TOPUP_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(USER_BILLING_ADJUST_ENDPOINT, USER_ADJUST_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(BILLING_DEDUCTION_SOURCE_ENDPOINT, BILLING_DEDUCTION_SOURCE_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(BILLING_PARAM_ENDPOINT, BILLING_PARAM_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问平台用户五读口与五写口返回 401")
    void given_unauthenticated_when_userAndBillingEndpoints_then_401() {
        for (String path : List.of(USERS_ENDPOINT, USER_ACCOUNT_ENDPOINT, USER_PROJECTS_ENDPOINT,
                USER_BILLING_ENTRIES_ENDPOINT, USER_BILLING_ACTIONS_ENDPOINT)) {
            assertThat(getWithToken(path, null).getStatusCode()).as("读口 %s 应 401", path)
                    .isEqualTo(HttpStatus.UNAUTHORIZED);
        }
        assertThat(postWithToken(USER_BILLING_GRANT_ENDPOINT, USER_GRANT_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(USER_BILLING_MANUAL_TOPUP_ENDPOINT, USER_MANUAL_TOPUP_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(USER_BILLING_ADJUST_ENDPOINT, USER_ADJUST_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(BILLING_DEDUCTION_SOURCE_ENDPOINT, BILLING_DEDUCTION_SOURCE_BODY, null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postWithToken(BILLING_PARAM_ENDPOINT, BILLING_PARAM_BODY, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("超管（SUPER_ADMIN 角色、未授予 user/billing 码）→ 平台用户五读口与五写口 200（框架 bypass 放行）")
    void given_superAdminWithoutUserOrBillingCodes_when_userAndBillingEndpoints_then_200ByBypass() {
        String token = loginFreshSuperAdmin("aiplausa");

        for (String path : List.of(USERS_ENDPOINT, USER_ACCOUNT_ENDPOINT, USER_PROJECTS_ENDPOINT,
                USER_BILLING_ENTRIES_ENDPOINT, USER_BILLING_ACTIONS_ENDPOINT)) {
            assertThat(getWithToken(path, token).getStatusCode()).as("读口 %s 应 200", path)
                    .isEqualTo(HttpStatus.OK);
        }
        assertThat(postWithToken(USER_BILLING_GRANT_ENDPOINT, USER_GRANT_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(USER_BILLING_MANUAL_TOPUP_ENDPOINT, USER_MANUAL_TOPUP_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(USER_BILLING_ADJUST_ENDPOINT, USER_ADJUST_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(BILLING_DEDUCTION_SOURCE_ENDPOINT, BILLING_DEDUCTION_SOURCE_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(BILLING_PARAM_ENDPOINT, BILLING_PARAM_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    @DisplayName("仅有 user:read → 五读口 200（形状镜像平台契约＋出站 accountId/keyword 映射），三动账写口与订单读口 403")
    void given_userReadOnly_when_userReads_then_200_andWritesForbidden() throws Exception {
        String token = login(usernameWithUserReadOnly);

        // 1) 用户列表：keyword 透传、分页 1-based、行 loginIdentifiers 三件＋balance/projectCount
        ResponseEntity<String> list = getWithToken(
                USERS_ENDPOINT + "?keyword=user@example.com&page=1&size=20", token);
        assertThat(list.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode listPage = objectMapper.readTree(list.getBody()).path("data");
        assertThat(listPage.path("total").asLong()).isEqualTo(2L);
        assertThat(listPage.path("page").asInt()).isEqualTo(1);
        assertThat(listPage.path("size").asInt()).isEqualTo(20);
        JsonNode firstRow = listPage.path("items").get(0);
        assertThat(firstRow.fieldNames()).toIterable().containsExactly(
                "accountId", "displayName", "loginIdentifiers", "language",
                "createdAt", "balance", "projectCount");
        assertThat(firstRow.path("accountId").asText()).isEqualTo(String.valueOf(BILLING_ACCOUNT_ID));
        assertThat(firstRow.path("displayName").asText()).isEqualTo("文野");
        JsonNode identifiers = firstRow.path("loginIdentifiers");
        assertThat(identifiers).hasSize(2);
        assertThat(identifiers.get(0).path("provider").asInt()).isEqualTo(2);
        assertThat(identifiers.get(0).path("providerName").asText()).isEqualTo("邮箱");
        assertThat(identifiers.get(0).path("identifier").asText()).isEqualTo("user@example.com");
        assertThat(identifiers.get(1).path("provider").asInt()).isEqualTo(3);
        assertThat(identifiers.get(1).path("providerName").asText()).isEqualTo("手机号");
        assertThat(firstRow.path("language").asText()).isEqualTo("zh");
        assertThat(firstRow.path("balance").asLong()).isEqualTo(20000L);
        assertThat(firstRow.path("projectCount").asLong()).isEqualTo(2L);
        verify(aiplatformClient).listAccounts(eq("user@example.com"), eq(1), eq(20));

        // 2) 用户详情：清单字段全量＋activeProjectCount/archivedProjectCount
        ResponseEntity<String> detail = getWithToken(USER_ACCOUNT_ENDPOINT, token);
        assertThat(detail.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode detailData = objectMapper.readTree(detail.getBody()).path("data");
        assertThat(detailData.fieldNames()).toIterable().containsExactly(
                "accountId", "displayName", "loginIdentifiers", "language",
                "createdAt", "balance", "projectCount", "activeProjectCount", "archivedProjectCount");
        assertThat(detailData.path("balance").asLong()).isEqualTo(-500L);
        assertThat(detailData.path("projectCount").asLong()).isEqualTo(3L);
        assertThat(detailData.path("activeProjectCount").asLong()).isEqualTo(2L);
        assertThat(detailData.path("archivedProjectCount").asLong()).isEqualTo(1L);
        verify(aiplatformClient).getAccount(String.valueOf(BILLING_ACCOUNT_ID));

        // 3) 名下项目：组合平台项目清单 ownerAccountId 精确筛选，行与项目清单同形
        ResponseEntity<String> projects = getWithToken(USER_PROJECTS_ENDPOINT, token);
        assertThat(projects.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode projectsData = objectMapper.readTree(projects.getBody()).path("data");
        assertThat(projectsData.path("total").asLong()).isEqualTo(1L);
        JsonNode projectRow = projectsData.path("items").get(0);
        assertThat(projectRow.path("id").asText()).isEqualTo(PROJECT_ID);
        assertThat(projectRow.path("name").asText()).isEqualTo("英语学习助手");
        assertThat(projectRow.path("ownerDisplayName").asText()).isEqualTo("文野");
        assertThat(projectRow.path("keepRunning").asBoolean()).isTrue();
        verify(aiplatformClient).listProjectsByOwner(String.valueOf(BILLING_ACCOUNT_ID), 1, 20);

        // 4) 用户流水：按 accountId 筛选（入账行带 source/sourceName；扣减行 source null、amount 带负号）
        ResponseEntity<String> entries = getWithToken(USER_BILLING_ENTRIES_ENDPOINT, token);
        assertThat(entries.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode entriesPage = objectMapper.readTree(entries.getBody()).path("data");
        assertThat(entriesPage.path("total").asLong()).isEqualTo(2L);
        JsonNode entryRow = entriesPage.path("items").get(0);
        assertThat(entryRow.fieldNames()).toIterable().containsExactly(
                "entryId", "poolId", "kind", "kindName", "source", "sourceName",
                "amount", "balanceAfter", "currency", "accountId", "accountName",
                "projectId", "projectName", "note", "operatorId", "operatorName", "createdAt");
        assertThat(entryRow.path("entryId").asText()).isEqualTo("7201");
        assertThat(entryRow.path("kind").asInt()).isEqualTo(1);
        assertThat(entryRow.path("kindName").asText()).isEqualTo("入账");
        assertThat(entryRow.path("source").asInt()).isEqualTo(3);
        assertThat(entryRow.path("sourceName").asText()).isEqualTo("手动充值");
        assertThat(entryRow.path("amount").asLong()).isEqualTo(500000L);
        assertThat(entryRow.path("balanceAfter").asLong()).isEqualTo(500000L);
        assertThat(entryRow.path("currency").asText()).isEqualTo("CNY");
        assertThat(entryRow.path("accountName").asText()).isEqualTo("文野");
        JsonNode debitRow = entriesPage.path("items").get(1);
        assertThat(debitRow.path("kind").asInt()).isEqualTo(2);
        assertThat(debitRow.path("source").isNull()).isTrue();
        assertThat(debitRow.path("sourceName").isNull()).isTrue();
        assertThat(debitRow.path("amount").asLong()).isEqualTo(-3000L);
        assertThat(debitRow.path("balanceAfter").asLong()).isEqualTo(497000L);
        assertThat(debitRow.path("projectId").asText()).isEqualTo(PROJECT_ID);
        assertThat(debitRow.path("projectName").asText()).isEqualTo("英语学习助手");
        verify(aiplatformClient).listBillingEntriesByAccount(String.valueOf(BILLING_ACCOUNT_ID), 1, 20);

        // 5) 用户操作记录：按 accountId 筛选，detail 原样、变动前后余额
        ResponseEntity<String> actions = getWithToken(USER_BILLING_ACTIONS_ENDPOINT, token);
        assertThat(actions.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode actionsPage = objectMapper.readTree(actions.getBody()).path("data");
        assertThat(actionsPage.path("total").asLong()).isEqualTo(1L);
        JsonNode actionRow = actionsPage.path("items").get(0);
        assertThat(actionRow.fieldNames()).toIterable().containsExactly(
                "id", "actionType", "actionTypeName", "accountId", "accountName",
                "projectId", "projectName", "poolId", "amount", "balanceBefore", "balanceAfter",
                "detail", "operatorId", "operatorName", "createdAt");
        assertThat(actionRow.path("id").asText()).isEqualTo("751101");
        assertThat(actionRow.path("actionType").asInt()).isEqualTo(3);
        assertThat(actionRow.path("actionTypeName").asText()).isEqualTo("余额调整");
        assertThat(actionRow.path("accountId").asText()).isEqualTo(String.valueOf(BILLING_ACCOUNT_ID));
        assertThat(actionRow.path("accountName").asText()).isEqualTo("文野");
        assertThat(actionRow.path("projectId").isNull()).isTrue();
        assertThat(actionRow.path("poolId").asText()).isEqualTo("7101");
        assertThat(actionRow.path("amount").asLong()).isEqualTo(-3000L);
        assertThat(actionRow.path("balanceBefore").asLong()).isEqualTo(20000L);
        assertThat(actionRow.path("balanceAfter").asLong()).isEqualTo(17000L);
        assertThat(actionRow.path("detail").path("reason").asText()).isEqualTo("平台故障返还");
        assertThat(actionRow.path("operatorId").asText()).isEqualTo("7001");
        assertThat(actionRow.path("operatorName").asText()).isEqualTo("运营·账务");
        verify(aiplatformClient).listBillingActionsByAccount(String.valueOf(BILLING_ACCOUNT_ID), 1, 20);

        // 读写分权：user:read 不越权三动账写口；也不越权订单读口（域级读码不串）
        assertThat(postWithToken(USER_BILLING_GRANT_ENDPOINT, USER_GRANT_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(USER_BILLING_MANUAL_TOPUP_ENDPOINT, USER_MANUAL_TOPUP_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(USER_BILLING_ADJUST_ENDPOINT, USER_ADJUST_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(ORDERS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("非超管且拥有五写码 → 五写口 200（用户路径三写口回执六件/扣减源调整三件 null/参数口 data null）且操作者透传")
    void given_nonSuperAdminWithBillingWriteCodes_when_fiveActions_then_200_andRequestContextCarriesOperator()
            throws Exception {
        String token = login(usernameWithBillingWrite);

        // 赠送（用户路径）：回执六件——留痕行/流水行/池三个行标识与余额为装箱 Long，北向出 JSON string；
        // 动作种类码出 JSON number＋中文名随行（前端直读 *Name，ADR-0009）
        ResponseEntity<String> granted = postWithToken(USER_BILLING_GRANT_ENDPOINT, USER_GRANT_BODY, token);
        assertThat(granted.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode grant = objectMapper.readTree(granted.getBody()).path("data");
        assertThat(grant.fieldNames()).toIterable().containsExactly(
                "actionId", "actionType", "actionTypeName", "entryId", "poolId", "balanceAfter");
        assertThat(grant.path("actionId").isTextual()).isTrue();
        assertThat(grant.path("actionId").asText()).isEqualTo("3869300001111111");
        assertThat(grant.path("actionType").asInt()).isEqualTo(1);
        assertThat(grant.path("actionTypeName").asText()).isEqualTo("赠送");
        assertThat(grant.path("entryId").asText()).isEqualTo("3869300002222222");
        assertThat(grant.path("poolId").asText()).isEqualTo("3869300003333333");
        assertThat(grant.path("balanceAfter").asText()).isEqualTo("10000");

        // 手动充值录入（用户路径）：动作种类 2
        ResponseEntity<String> toppedUp = postWithToken(
                USER_BILLING_MANUAL_TOPUP_ENDPOINT, USER_MANUAL_TOPUP_BODY, token);
        assertThat(toppedUp.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode topup = objectMapper.readTree(toppedUp.getBody()).path("data");
        assertThat(topup.path("actionType").asInt()).isEqualTo(2);
        assertThat(topup.path("actionTypeName").asText()).isEqualTo("手动充值");
        assertThat(topup.path("balanceAfter").asText()).isEqualTo("500000");

        // 余额调整（用户路径）：动作种类 3，追回后负余额如实（负号随 JSON string 出，不截断不取绝对值）
        ResponseEntity<String> adjusted = postWithToken(USER_BILLING_ADJUST_ENDPOINT, USER_ADJUST_BODY, token);
        assertThat(adjusted.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode adjust = objectMapper.readTree(adjusted.getBody()).path("data");
        assertThat(adjust.path("actionType").asInt()).isEqualTo(3);
        assertThat(adjust.path("actionTypeName").asText()).isEqualTo("余额调整");
        assertThat(adjust.path("balanceAfter").asText()).isEqualTo("-500");

        // 扣减源调整：动作种类 4，不动账——流水/池/余额三件 JSON null 在场（非缺省、非 0）
        ResponseEntity<String> reselected =
                postWithToken(BILLING_DEDUCTION_SOURCE_ENDPOINT, BILLING_DEDUCTION_SOURCE_BODY, token);
        assertThat(reselected.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode reselect = objectMapper.readTree(reselected.getBody()).path("data");
        assertThat(reselect.path("actionType").asInt()).isEqualTo(4);
        assertThat(reselect.path("actionTypeName").asText()).isEqualTo("扣减源调整");
        assertThat(reselect.path("entryId").isNull()).isTrue();
        assertThat(reselect.path("poolId").isNull()).isTrue();
        assertThat(reselect.path("balanceAfter").isNull()).isTrue();

        // 参数调整：回执 data null（信封即回执——参数行 UPDATE 非 append-only，无回读面）
        ResponseEntity<String> paramed = postWithToken(BILLING_PARAM_ENDPOINT, BILLING_PARAM_BODY, token);
        assertThat(paramed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(objectMapper.readTree(paramed.getBody()).path("data").isNull()).isTrue();

        // 操作者身份不经 body——经 RequestContext 抵达五处出站调用点（逐口快照：五口各抓到一次）
        assertThat(capturedBillingOperatorIds).hasSize(5).containsOnly(billingWriteUserId);
        assertThat(capturedBillingOperatorNames).hasSize(5).containsOnly(billingWriteUserNickname);

        // 北向路径 accountId + 命令体 → wire 命令体逐字段映射（用户路径单目标：projectId 恒 null）
        verify(aiplatformClient).grant(new AiplatformBillingGrantWireRequest(
                BILLING_ACCOUNT_ID, null, 10000L, "演示赠送"));
        verify(aiplatformClient).recordManualTopup(new AiplatformBillingManualTopupWireRequest(
                BILLING_ACCOUNT_ID, null, 500000L, Instant.parse("2026-11-15T09:30:00Z"),
                "银行回单 HX20261115001", null));
        verify(aiplatformClient).adjustBalance(new AiplatformBillingBalanceAdjustWireRequest(
                BILLING_ACCOUNT_ID, null, -3000L, "平台故障退款返还：多扣部分追回"));
        verify(aiplatformClient).reselectDeductionSource(BILLING_PROJECT_ID,
                new AiplatformBillingReselectSourceWireRequest(2, null));
        verify(aiplatformClient).adjustParam(BILLING_PARAM_KEY,
                new AiplatformBillingAdjustParamWireRequest(new BigDecimal("1.25")));

        // 读写分权：写码不含 user:read / billing:read → 用户五读口与余额与流水五读口 403
        for (String path : List.of(USERS_ENDPOINT, USER_ACCOUNT_ENDPOINT, USER_PROJECTS_ENDPOINT,
                USER_BILLING_ENTRIES_ENDPOINT, USER_BILLING_ACTIONS_ENDPOINT,
                BILLING_POOLS_ENDPOINT, BILLING_ENTRIES_ENDPOINT, BILLING_ACTIONS_ENDPOINT,
                BILLING_PARAMS_ENDPOINT, PROJECT_BILLING_ENDPOINT)) {
            assertThat(getWithToken(path, token).getStatusCode()).as("读口 %s 应 403", path)
                    .isEqualTo(HttpStatus.FORBIDDEN);
        }
    }

    @Test
    @DisplayName("仅 billing:grant 单写码 → 用户赠送 200，其余用户写口/扣减源/参数/五读口 403（敏感码彼此独立）")
    void given_billingGrantOnly_when_billingEndpoints_then_onlyGrantAllowed() {
        String grantOnlyToken = login(usernameWithBillingGrantOnly);
        assertThat(postWithToken(USER_BILLING_GRANT_ENDPOINT, USER_GRANT_BODY, grantOnlyToken).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(postWithToken(USER_BILLING_MANUAL_TOPUP_ENDPOINT, USER_MANUAL_TOPUP_BODY, grantOnlyToken)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(USER_BILLING_ADJUST_ENDPOINT, USER_ADJUST_BODY, grantOnlyToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(BILLING_DEDUCTION_SOURCE_ENDPOINT, BILLING_DEDUCTION_SOURCE_BODY, grantOnlyToken)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(BILLING_PARAM_ENDPOINT, BILLING_PARAM_BODY, grantOnlyToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        for (String path : List.of(BILLING_POOLS_ENDPOINT, BILLING_ENTRIES_ENDPOINT,
                BILLING_ACTIONS_ENDPOINT, BILLING_PARAMS_ENDPOINT, PROJECT_BILLING_ENDPOINT)) {
            assertThat(getWithToken(path, grantOnlyToken).getStatusCode())
                    .as("单写码不应带入读口 %s", path)
                    .isEqualTo(HttpStatus.FORBIDDEN);
        }
    }

    @Test
    @DisplayName("赠送请求体缺字段（不携 note）→ 绑定层落 null 与显式 null 同态；accountId 取路径单目标")
    void given_grantBodyWithMissingLimbs_when_grant_then_boundAsNullSameAsExplicit() throws Exception {
        String token = login(usernameWithBillingWrite);

        // 缺字段态：请求体只携 amountFen（整体缺省 note——非显式 null）；路径 accountId 单目标
        ResponseEntity<String> response = postWithToken(USER_BILLING_GRANT_ENDPOINT,
                "{\"amountFen\":10000}", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(aiplatformClient).grant(new AiplatformBillingGrantWireRequest(
                BILLING_ACCOUNT_ID, null, 10000L, null));
    }

    @Test
    @DisplayName("余额调整下游 BILL_022（目标池从未入账）→ 北向 HTTP 404 + 信封 code=8022 + message 原文（不映射）")
    void given_bill022FromDownstream_when_adjust_then_errorEnvelopePassedThrough() throws Exception {
        doThrow(AiplatformUpstreamException.from(
                new OpenApiClientException(404,
                        "{\"code\":8022,\"message\":\"余额池不存在（目标账户/项目从未入账）\",\"data\":null}")))
                .when(aiplatformClient).adjustBalance(any(AiplatformBillingBalanceAdjustWireRequest.class));

        String token = login(usernameWithBillingWrite);
        ResponseEntity<String> response = postWithToken(USER_BILLING_ADJUST_ENDPOINT, USER_ADJUST_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(8022);
        assertThat(root.path("message").asText()).isEqualTo("余额池不存在（目标账户/项目从未入账）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("用户路径动账写口下游 400 BILL_028（缺操作者头）→ 北向 HTTP 400 + 信封 code=8028 + message 原文")
    void given_bill028FromDownstream_when_userGrant_then_errorEnvelopePassedThrough() throws Exception {
        doThrow(AiplatformUpstreamException.from(
                new OpenApiClientException(400,
                        "{\"code\":8028,\"message\":\"操作者必填（计费后台写动作须携带操作者身份）\",\"data\":null}")))
                .when(aiplatformClient).grant(any(AiplatformBillingGrantWireRequest.class));

        String token = login(usernameWithBillingWrite);
        ResponseEntity<String> response = postWithToken(USER_BILLING_GRANT_ENDPOINT, USER_GRANT_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(8028);
        assertThat(root.path("message").asText()).isEqualTo("操作者必填（计费后台写动作须携带操作者身份）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("用户详情下游 404 IDN_004（不存在或非数值 accountId）→ 北向 HTTP 404 + 信封 code=6004 + message 原文")
    void given_idn004FromDownstream_when_userDetail_then_errorEnvelopePassedThrough() throws Exception {
        doThrow(AiplatformUpstreamException.from(
                new OpenApiClientException(404,
                        "{\"code\":6004,\"message\":\"账号不存在\",\"data\":null}")))
                .when(aiplatformClient).getAccount("not-a-number");

        String token = login(usernameWithUserReadOnly);
        ResponseEntity<String> response = getWithToken(USERS_ENDPOINT + "/not-a-number", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(6004);
        assertThat(root.path("message").asText()).isEqualTo("账号不存在");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("参数调整下游 BILL_016（值非正）→ 北向 HTTP 400 + 信封 code=8016 + message 原文（不映射）")
    void given_bill016FromDownstream_when_adjustParam_then_paramValidationEnvelopePassedThrough() throws Exception {
        doThrow(AiplatformUpstreamException.from(
                new OpenApiClientException(400,
                        "{\"code\":8016,\"message\":\"计费参数值无效（须为正数）\",\"data\":null}")))
                .when(aiplatformClient).adjustParam(eq(BILLING_PARAM_KEY),
                        any(AiplatformBillingAdjustParamWireRequest.class));

        String token = login(usernameWithBillingWrite);
        ResponseEntity<String> response = postWithToken(BILLING_PARAM_ENDPOINT, BILLING_PARAM_BODY, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(8016);
        assertThat(root.path("message").asText()).isEqualTo("计费参数值无效（须为正数）");
        assertThat(root.path("data").isNull()).isTrue();
    }

    @Test
    @DisplayName("旧混合写口 /billing/grant|manual-topups|adjustments 与旧扣减源混合路径已删除 → 404（无兼容期）")
    void given_oldMixedBillingPaths_when_post_then_404() {
        String token = login(usernameWithBillingWrite);
        assertThat(postWithToken(OLD_BILLING_GRANT_ENDPOINT, USER_GRANT_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(postWithToken(OLD_BILLING_MANUAL_TOPUP_ENDPOINT, USER_MANUAL_TOPUP_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(postWithToken(OLD_BILLING_ADJUST_ENDPOINT, USER_ADJUST_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        // #163：旧混合扣减源路径 /billing/projects/{projectId}/deduction-source 迁至
        // /projects/{projectId}/billing/deduction-source，旧路径不得在场
        assertThat(postWithToken(OLD_BILLING_DEDUCTION_SOURCE_ENDPOINT, BILLING_DEDUCTION_SOURCE_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    // ========== 余额与流水（#163，父 spec #160 第 6 节——billing:read 五读口 + 计费参数/项目
    // 扣减源两写口；敏感码分权 + 北向出口形状 + 查询参数映射 + PRJ_001 透传）==========

    @Test
    @DisplayName("非超管且缺少权限 → 余额与流水五读口全 403（无码不串）")
    void given_nonSuperAdminWithoutPermission_when_billingReadEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        for (String path : List.of(BILLING_POOLS_ENDPOINT, BILLING_ENTRIES_ENDPOINT,
                BILLING_ACTIONS_ENDPOINT, BILLING_PARAMS_ENDPOINT, PROJECT_BILLING_ENDPOINT)) {
            assertThat(getWithToken(path, token).getStatusCode()).as("读口 %s 应 403", path)
                    .isEqualTo(HttpStatus.FORBIDDEN);
        }
    }

    @Test
    @DisplayName("未登录访问余额与流水五读口返回 401")
    void given_unauthenticated_when_billingReadEndpoints_then_401() {
        for (String path : List.of(BILLING_POOLS_ENDPOINT, BILLING_ENTRIES_ENDPOINT,
                BILLING_ACTIONS_ENDPOINT, BILLING_PARAMS_ENDPOINT, PROJECT_BILLING_ENDPOINT)) {
            assertThat(getWithToken(path, null).getStatusCode()).as("读口 %s 应 401", path)
                    .isEqualTo(HttpStatus.UNAUTHORIZED);
        }
    }

    @Test
    @DisplayName("超管（SUPER_ADMIN 角色、未授予 billing:read 码）→ 余额与流水五读口 200（框架 bypass 放行）")
    void given_superAdminWithoutBillingReadCode_when_billingReads_then_200ByBypass() {
        String token = loginFreshSuperAdmin("aiplabsa");
        for (String path : List.of(BILLING_POOLS_ENDPOINT, BILLING_ENTRIES_ENDPOINT,
                BILLING_ACTIONS_ENDPOINT, BILLING_PARAMS_ENDPOINT, PROJECT_BILLING_ENDPOINT)) {
            assertThat(getWithToken(path, token).getStatusCode()).as("读口 %s 应 200", path)
                    .isEqualTo(HttpStatus.OK);
        }
    }

    @Test
    @DisplayName("仅有 billing:read → 五读口 200（形状镜像平台契约＋查询参数透传），五写口与其他域读口 403")
    void given_billingReadOnly_when_billingReads_then_200_andWritesAndOtherDomainsForbidden() throws Exception {
        String token = login(usernameWithBillingReadOnly);

        // 1) 余额池清单：kind/keyword 透传、分页 1-based、行带可为负余额与账户/项目名称
        ResponseEntity<String> pools = getWithToken(
                BILLING_POOLS_ENDPOINT + "?kind=1&keyword=wenye&page=2&size=10", token);
        assertThat(pools.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode poolPage = objectMapper.readTree(pools.getBody()).path("data");
        assertThat(poolPage.path("total").asLong()).isEqualTo(2L);
        assertThat(poolPage.path("page").asInt()).isEqualTo(1);
        assertThat(poolPage.path("size").asInt()).isEqualTo(20);
        JsonNode accountPool = poolPage.path("items").get(0);
        assertThat(accountPool.fieldNames()).toIterable().containsExactly(
                "poolId", "kind", "kindName", "accountId", "accountName",
                "projectId", "projectName", "balance", "currency");
        assertThat(accountPool.path("poolId").asText()).isEqualTo("7101");
        assertThat(accountPool.path("kind").asInt()).isEqualTo(1);
        assertThat(accountPool.path("kindName").asText()).isEqualTo("账户池");
        assertThat(accountPool.path("accountId").asText()).isEqualTo(String.valueOf(BILLING_ACCOUNT_ID));
        assertThat(accountPool.path("accountName").asText()).isEqualTo("文野");
        assertThat(accountPool.path("projectId").isNull()).isTrue();
        assertThat(accountPool.path("balance").asLong()).isEqualTo(-1200L);
        assertThat(accountPool.path("currency").asText()).isEqualTo("CNY");
        JsonNode projectPool = poolPage.path("items").get(1);
        assertThat(projectPool.path("kind").asInt()).isEqualTo(2);
        assertThat(projectPool.path("projectId").asText()).isEqualTo(String.valueOf(BILLING_PROJECT_ID));
        assertThat(projectPool.path("projectName").asText()).isEqualTo("英语学习助手");
        verify(aiplatformClient).listBillingPools(1, "wenye", 2, 10);

        // 2) 流水清单：四维筛选透传、入账来源仅入账行、带符号金额、账户/项目名称
        ResponseEntity<String> entries = getWithToken(BILLING_ENTRIES_ENDPOINT
                + "?poolId=7101&accountId=" + BILLING_ACCOUNT_ID
                + "&projectId=" + BILLING_PROJECT_ID + "&kind=2&page=1&size=20", token);
        assertThat(entries.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode entryPage = objectMapper.readTree(entries.getBody()).path("data");
        assertThat(entryPage.path("total").asLong()).isEqualTo(2L);
        JsonNode creditRow = entryPage.path("items").get(0);
        assertThat(creditRow.fieldNames()).toIterable().containsExactly(
                "entryId", "poolId", "kind", "kindName", "source", "sourceName",
                "amount", "balanceAfter", "currency", "accountId", "accountName",
                "projectId", "projectName", "note", "operatorId", "operatorName", "createdAt");
        assertThat(creditRow.path("kind").asInt()).isEqualTo(1);
        assertThat(creditRow.path("source").asInt()).isEqualTo(3);
        assertThat(creditRow.path("sourceName").asText()).isEqualTo("手动充值");
        assertThat(creditRow.path("amount").asLong()).isEqualTo(500000L);
        assertThat(creditRow.path("balanceAfter").asLong()).isEqualTo(500000L);
        JsonNode debitRow = entryPage.path("items").get(1);
        assertThat(debitRow.path("kind").asInt()).isEqualTo(2);
        assertThat(debitRow.path("source").isNull()).isTrue();
        assertThat(debitRow.path("amount").asLong()).isEqualTo(-3000L);
        assertThat(debitRow.path("projectName").asText()).isEqualTo("英语学习助手");
        verify(aiplatformClient).listBillingEntries("7101", String.valueOf(BILLING_ACCOUNT_ID),
                String.valueOf(BILLING_PROJECT_ID), 2, 1, 20);

        // 3) 操作记录：actionType/accountId/projectId 透传、detail 原样、前后余额快照
        ResponseEntity<String> actions = getWithToken(BILLING_ACTIONS_ENDPOINT
                + "?actionType=3&accountId=" + BILLING_ACCOUNT_ID
                + "&projectId=" + BILLING_PROJECT_ID + "&page=1&size=20", token);
        assertThat(actions.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode actionPage = objectMapper.readTree(actions.getBody()).path("data");
        assertThat(actionPage.path("total").asLong()).isEqualTo(1L);
        JsonNode actionRow = actionPage.path("items").get(0);
        assertThat(actionRow.fieldNames()).toIterable().containsExactly(
                "id", "actionType", "actionTypeName", "accountId", "accountName",
                "projectId", "projectName", "poolId", "amount", "balanceBefore", "balanceAfter",
                "detail", "operatorId", "operatorName", "createdAt");
        assertThat(actionRow.path("actionType").asInt()).isEqualTo(3);
        assertThat(actionRow.path("actionTypeName").asText()).isEqualTo("余额调整");
        assertThat(actionRow.path("detail").path("reason").asText()).isEqualTo("平台故障返还");
        assertThat(actionRow.path("balanceBefore").asLong()).isEqualTo(20000L);
        assertThat(actionRow.path("balanceAfter").asLong()).isEqualTo(17000L);
        verify(aiplatformClient).listBillingActions(3, String.valueOf(BILLING_ACCOUNT_ID),
                String.valueOf(BILLING_PROJECT_ID), 1, 20);

        // 4) 计费参数清单：不分页裸数组、paramKey 升序、paramValue 数值/operator/updatedAt
        ResponseEntity<String> params = getWithToken(BILLING_PARAMS_ENDPOINT, token);
        assertThat(params.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode paramsData = objectMapper.readTree(params.getBody()).path("data");
        assertThat(paramsData.isArray()).isTrue();
        assertThat(paramsData).hasSize(2);
        JsonNode rateRow = paramsData.get(0);
        assertThat(rateRow.fieldNames()).toIterable().containsExactly(
                "paramKey", "paramValue", "operatorId", "operatorName", "updatedAt");
        assertThat(rateRow.path("paramKey").asText()).isEqualTo(BILLING_PARAM_KEY);
        assertThat(rateRow.path("paramValue").decimalValue()).isEqualByComparingTo(new BigDecimal("1.25"));
        assertThat(rateRow.path("operatorId").asText()).isEqualTo("7001");
        assertThat(rateRow.path("operatorName").asText()).isEqualTo("运营·账务");
        assertThat(rateRow.path("updatedAt").asText()).isEqualTo("2026-12-05T10:00:00");
        assertThat(paramsData.get(1).path("paramKey").asText()).isEqualTo("min_topup_fen");
        assertThat(paramsData.get(1).path("operatorId").isNull()).isTrue();
        verify(aiplatformClient).listBillingParams();

        // 5) 项目余额与扣减源只读：pool 可 null、扣减源/定格账户/时间/paid 九件
        ResponseEntity<String> projectBilling = getWithToken(PROJECT_BILLING_ENDPOINT, token);
        assertThat(projectBilling.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode billingData = objectMapper.readTree(projectBilling.getBody()).path("data");
        assertThat(billingData.fieldNames()).toIterable().containsExactly(
                "projectId", "pool", "deductionSource", "deductionSourceName",
                "sourceAccountId", "sourceAccountName", "sourceSelectedAt", "flippedAt", "paid");
        assertThat(billingData.path("projectId").asText()).isEqualTo(String.valueOf(BILLING_PROJECT_ID));
        assertThat(billingData.path("pool").fieldNames()).toIterable().containsExactly(
                "poolId", "balance", "currency");
        assertThat(billingData.path("pool").path("poolId").asText()).isEqualTo("7103");
        assertThat(billingData.path("pool").path("balance").asLong()).isEqualTo(4000L);
        assertThat(billingData.path("deductionSource").asInt()).isEqualTo(1);
        assertThat(billingData.path("deductionSourceName").asText()).isEqualTo("账户余额");
        assertThat(billingData.path("sourceAccountId").asText())
                .isEqualTo(String.valueOf(BILLING_ACCOUNT_ID));
        assertThat(billingData.path("sourceAccountName").asText()).isEqualTo("文野");
        assertThat(billingData.path("paid").asBoolean()).isTrue();
        verify(aiplatformClient).getProjectBilling(String.valueOf(BILLING_PROJECT_ID));

        // 读写分权：billing:read 不越权五写口
        assertThat(postWithToken(USER_BILLING_GRANT_ENDPOINT, USER_GRANT_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(USER_BILLING_MANUAL_TOPUP_ENDPOINT, USER_MANUAL_TOPUP_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(USER_BILLING_ADJUST_ENDPOINT, USER_ADJUST_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(BILLING_DEDUCTION_SOURCE_ENDPOINT, BILLING_DEDUCTION_SOURCE_BODY, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postWithToken(BILLING_PARAM_ENDPOINT, BILLING_PARAM_BODY, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        // 域级读码不串：user:read 读口与订单读口 403
        assertThat(getWithToken(USERS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(ORDERS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("项目资金下游 404 PRJ_001（项目不存在或畸形 id）→ 北向 HTTP 404 + 信封 code=4001 + message 原文")
    void given_prj001FromDownstream_when_projectBilling_then_errorEnvelopePassedThrough() throws Exception {
        doThrow(AiplatformUpstreamException.from(
                new OpenApiClientException(404,
                        "{\"code\":4001,\"message\":\"项目不存在\",\"data\":null}")))
                .when(aiplatformClient).getProjectBilling("not-a-number");

        String token = login(usernameWithBillingReadOnly);
        ResponseEntity<String> response = getWithToken(
                "/api/admin/aiplatform/projects/not-a-number/billing", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(4001);
        assertThat(root.path("message").asText()).isEqualTo("项目不存在");
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 飞轮三个数＋知识观测（#145，#137 阶段 8——flywheel:read / knowledge:read 两读码，
    // 命中留痕与向量健康同域同观测性质共用 knowledge:read）· 权限三态 + 北向出口形状 + 绑定层裁决 ==========

    @Test
    @DisplayName("非超管且拥有 admin:aiplatform:knowledge:read → 飞轮三个数 200，项目行七件＋summary 六件镜像 provider")
    void given_nonSuperAdminWithFlywheelRead_when_getStats_then_200AndShapeMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);

        ResponseEntity<String> response = getWithToken(
                FLYWHEEL_STATS_ENDPOINT + "?keyword=park&page=1&size=20", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // #755 keyword（项目名包含匹配）逐字出站
        verify(aiplatformClient).getFlywheelStats(eq("park"), eq(1), eq(20));
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        // 自定义分页对象（非 PageResponse——多 summary 段）：total JSON string（cartisan-web
        // Long/long 均注册 ToStringSerializer——provider primitive long 同出 JSON string）
        // ＋分页回显 provider 回报值
        assertThat(data.path("total").isTextual()).isTrue();
        assertThat(data.path("total").asText()).isEqualTo("2");
        assertThat(data.path("page").asInt()).isEqualTo(1);
        assertThat(data.path("size").asInt()).isEqualTo(20);
        // 首行：有命中项目——三个数＋命中两件（latestHitAt 带 Z、hasHit=true）
        JsonNode hitRow = data.path("items").get(0);
        assertThat(hitRow.path("projectId").asText()).isEqualTo(PROJECT_ID);
        assertThat(hitRow.path("projectName").asText()).isEqualTo("智慧园区一期");
        assertThat(hitRow.path("modificationRounds").asInt()).isEqualTo(3);
        assertThat(hitRow.path("missedRounds").asInt()).isEqualTo(1);
        assertThat(hitRow.path("hitCount").asInt()).isEqualTo(2);
        assertThat(hitRow.path("latestHitAt").asText()).isEqualTo("2026-11-20T08:30:00Z");
        assertThat(hitRow.path("hasHit").asBoolean()).isTrue();
        // 次行：无命中项目——latestHitAt 如实出 JSON null、三个数 0（不报错）
        JsonNode noHitRow = data.path("items").get(1);
        assertThat(noHitRow.path("latestHitAt").isNull()).isTrue();
        assertThat(noHitRow.path("hasHit").asBoolean()).isFalse();
        assertThat(noHitRow.path("modificationRounds").asInt()).isZero();
        // summary 六件：两组项目数＋两组平均（全量项目口径，不随分页变化）
        JsonNode summary = data.path("summary");
        assertThat(summary.path("withHitProjectCount").asInt()).isEqualTo(1);
        assertThat(summary.path("withoutHitProjectCount").asInt()).isEqualTo(1);
        assertThat(summary.path("withHitAverageModificationRounds").asDouble()).isEqualTo(3.0);
        assertThat(summary.path("withHitAverageMissedRounds").asDouble()).isEqualTo(1.0);
        assertThat(summary.path("withoutHitAverageModificationRounds").asDouble()).isEqualTo(0.0);
        assertThat(summary.path("withoutHitAverageMissedRounds").asDouble()).isEqualTo(0.0);
    }

    @Test
    @DisplayName("非超管且拥有 admin:aiplatform:knowledge:read → 命中留痕/向量健康两读口同码 200，行五件＋HitItem 四件＋探活三件镜像 provider")
    void given_nonSuperAdminWithKnowledgeRead_when_retrievalsAndHealth_then_200AndShapeMirrorsProvider()
            throws Exception {
        String token = login(usernameWithReadPermission);

        // 命中留痕：两过滤维度可组合（projectId 精确＋from/to 闭区间）＋分页 1-based 回显
        ResponseEntity<String> retrievals = getWithToken(
                KNOWLEDGE_RETRIEVALS_ENDPOINT
                        + "?projectId=" + PROJECT_ID
                        + "&from=2026-11-01T00:00:00Z&to=2026-11-30T23:59:59Z&page=1&size=20", token);
        assertThat(retrievals.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode page = objectMapper.readTree(retrievals.getBody()).path("data");
        assertThat(page.path("total").asLong()).isEqualTo(2L);
        assertThat(page.path("page").asInt()).isEqualTo(1);
        // 首行：命中行——HitItem 四件（kind 素材类别原值直通零枚举）
        JsonNode hitRow = page.path("items").get(0);
        assertThat(hitRow.path("id").asText()).isEqualTo("3830001111222233");
        assertThat(hitRow.path("projectId").asText()).isEqualTo(PROJECT_ID);
        // #755 平台最终契约：行补 projectName（项目缺档为 null 不报错）
        assertThat(hitRow.path("projectName").asText()).isEqualTo("智慧园区一期");
        assertThat(hitRow.path("recordedAt").asText()).isEqualTo("2026-11-20T08:30:00Z");
        assertThat(hitRow.path("degraded").asBoolean()).isFalse();
        JsonNode hit = hitRow.path("hits").get(0);
        assertThat(hit.path("kind").asText()).isEqualTo("CASE");
        assertThat(hit.path("sourceProjectName").asText()).isEqualTo("智慧园区一期");
        assertThat(hit.path("title").asText()).isEqualTo("门禁对接踩坑");
        assertThat(hit.path("chunk").asText()).isEqualTo("海康门禁 SDK 回调线程不能直写库……");
        // 次行：降级行——degraded=true 与「真没有」可区分；hits 空
        JsonNode degradedRow = page.path("items").get(1);
        assertThat(degradedRow.path("projectName").isNull()).isTrue();
        assertThat(degradedRow.path("degraded").asBoolean()).isTrue();
        assertThat(degradedRow.path("hits")).isEmpty();

        // 向量健康（同码放行——两读口共用 knowledge:read）：当次探活三件，elapsedMs JSON
        // string（long 同出 ToStringSerializer）
        ResponseEntity<String> health = getWithToken(KNOWLEDGE_HEALTH_ENDPOINT, token);
        assertThat(health.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode healthData = objectMapper.readTree(health.getBody()).path("data");
        assertThat(healthData.path("available").asBoolean()).isTrue();
        assertThat(healthData.path("checkedAt").asText()).isEqualTo("2026-12-01T03:20:10Z");
        assertThat(healthData.path("elapsedMs").isTextual()).isTrue();
        assertThat(healthData.path("elapsedMs").asText()).isEqualTo("17");
    }

    @Test
    @DisplayName("命中留痕过滤维度全缺省 → 200（缺省＝全量）；非 Instant from / 非整数 page → 404（框架绑定层裁决，不到 provider）")
    void given_optionalFilters_when_retrievals_then_defaultsPassAndBindingLayerRejects() {
        String token = login(usernameWithReadPermission);

        // 两过滤维度均可缺省（缺省＝全量）——不带过滤参数照常 200
        assertThat(getWithToken(KNOWLEDGE_RETRIEVALS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        // 非 ISO-8601 Instant（无时区态）→ 404（框架 handleTypeMismatch → NOT_FOUND 既定口径）；
        // 非整数 page → 404——均在本服务绑定层，不到 provider
        assertThat(getWithToken(KNOWLEDGE_RETRIEVALS_ENDPOINT + "?from=2026-11-01", token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(getWithToken(KNOWLEDGE_RETRIEVALS_ENDPOINT + "?page=abc", token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(getWithToken(FLYWHEEL_STATS_ENDPOINT + "?size=abc", token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("非超管且缺少权限 → 飞轮/知识观测三端点 403（独立权限码 flywheel:read / knowledge:read）")
    void given_nonSuperAdminWithoutPermission_when_flywheelAndKnowledgeEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(FLYWHEEL_STATS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(KNOWLEDGE_RETRIEVALS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(KNOWLEDGE_HEALTH_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问飞轮/知识观测三端点返回 401")
    void given_unauthenticated_when_flywheelAndKnowledgeEndpoints_then_401() {
        assertThat(getWithToken(FLYWHEEL_STATS_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(KNOWLEDGE_RETRIEVALS_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(KNOWLEDGE_HEALTH_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("knowledge:read 一码覆盖飞轮三个数与知识观测三读口（合并共用）；不越权 run-records/safety-record（域级读码不串）")
    void given_knowledgeReadOnly_when_crossDomainAccess_then_sharedWithinKnowledgeButNotOthers() {
        for (String token : List.of(login(usernameWithFlywheelOnly), login(usernameWithKnowledgeOnly))) {
            assertThat(getWithToken(FLYWHEEL_STATS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(getWithToken(KNOWLEDGE_RETRIEVALS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(getWithToken(KNOWLEDGE_HEALTH_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/daily", token).getStatusCode())
                    .isEqualTo(HttpStatus.FORBIDDEN);
            assertThat(getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT, token).getStatusCode())
                    .isEqualTo(HttpStatus.FORBIDDEN);
        }
    }

    @Test
    @DisplayName("超管（SUPER_ADMIN 角色、未授予 flywheel/knowledge 两读码）→ 三读口 200（框架 bypass 放行）")
    void given_superAdminWithoutFlywheelKnowledgeCodes_when_threeReads_then_200ByBypass() {
        // 超管自包含种子（#144 账户运营同款）：不授予任何权限，完全依赖框架
        // AuthorizationBypassResolver 放行——票面验收点名三态「无码 403/有码放行/超管 bypass」，
        // 本域两读码对超管同样一码不挂
        String token = loginFreshSuperAdmin("aiplafsa");

        assertThat(getWithToken(FLYWHEEL_STATS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(KNOWLEDGE_RETRIEVALS_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(KNOWLEDGE_HEALTH_ENDPOINT, token).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // ========== 生成过程统计（#147——run-records:read 一码六口共用，镜像 aiplatform #677/#682/#683）
    // · 权限三态 + 北向出口形状 + 绑定层裁决 ==========

    @Test
    @DisplayName("非超管且拥有 admin:aiplatform:run-records:read → 逐场列表 200，行七件＋行内 stats 新键镜像 provider")
    void given_nonSuperAdminWithRunRecordsRead_when_projectRuns_then_200AndShapeMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);

        ResponseEntity<String> response = getWithToken(
                RUN_RECORDS_BASE_ENDPOINT + "/projects/" + PROJECT_ID + "?page=1&size=20", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode page = objectMapper.readTree(response.getBody()).path("data");
        // cartisan PageResponse：total Long——JSON string（cartisan-web 全局 Long→ToStringSerializer）
        // ＋分页回显 provider 回报值
        assertThat(page.path("total").isTextual()).isTrue();
        assertThat(page.path("total").asText()).isEqualTo("2");
        assertThat(page.path("page").asInt()).isEqualTo(1);
        assertThat(page.path("size").asInt()).isEqualTo(20);
        // 首行 kind=5 工作总结：行七件——stats 原样透出（含 #683 runType/platformVersion 与
        // #682 errorCategories 新键）、continued true（选了「继续做完」）
        JsonNode closingRow = page.path("items").get(0);
        assertThat(closingRow.path("runId").asText()).isEqualTo("6750001");
        assertThat(closingRow.path("kind").asInt()).isEqualTo(5);
        assertThat(closingRow.path("kindName").asText()).isEqualTo("工作总结");
        assertThat(closingRow.path("createdAt").asText()).isEqualTo("2026-12-08T16:40:12");
        assertThat(closingRow.path("ending").asText()).isEqualTo("natural");
        assertThat(closingRow.path("continued").asBoolean()).isTrue();
        assertThat(closingRow.path("stats").path("runType").asText()).isEqualTo("generate");
        assertThat(closingRow.path("stats").path("platformVersion").asText()).isEqualTo("e14b9c02");
        assertThat(closingRow.path("stats").path("errorCategories").path("timeout").asLong()).isEqualTo(2L);
        // 次行 #677 之前的老档：stats null、ending null、continued null——不伪装
        JsonNode legacyRow = page.path("items").get(1);
        assertThat(legacyRow.path("stats").isNull()).isTrue();
        assertThat(legacyRow.path("ending").isNull()).isTrue();
        assertThat(legacyRow.path("continued").isNull()).isTrue();
    }

    @Test
    @DisplayName("非超管且有码 → daily/errors 两聚合口 200，日汇总五件＋类别行五项＋未归类排前镜像 provider")
    void given_nonSuperAdminWithRunRecordsRead_when_dailyAndErrors_then_200AndShapeMirrorsProvider() throws Exception {
        String token = login(usernameWithReadPermission);

        // 按日汇总：场数/结束方式分桶/总用时/总费用（币种分桶）；老档 ending 缺席归 unknown 桶
        ResponseEntity<String> daily = getWithToken(
                RUN_RECORDS_BASE_ENDPOINT + "/daily?from=2026-12-03&to=2026-12-09", token);
        assertThat(daily.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode dailyData = objectMapper.readTree(daily.getBody()).path("data");
        assertThat(dailyData.path("from").asText()).isEqualTo("2026-12-03");
        assertThat(dailyData.path("to").asText()).isEqualTo("2026-12-09");
        JsonNode firstDay = dailyData.path("days").get(0);
        assertThat(firstDay.path("runs").asText()).isEqualTo("3");
        assertThat(firstDay.path("byEnding").path("natural").asText()).isEqualTo("2");
        assertThat(firstDay.path("durationMs").asText()).isEqualTo("3600000");
        assertThat(firstDay.path("cost").path("USD").asDouble()).isEqualTo(0.012);
        JsonNode secondDay = dailyData.path("days").get(1);
        assertThat(secondDay.path("byEnding").path("unknown").asText()).isEqualTo("1");
        assertThat(secondDay.path("cost").isEmpty()).isTrue();

        // 错误类别聚合：行＝类别码（五项指标＋按项目分布）＋未归类排前文案
        ResponseEntity<String> errors = getWithToken(
                RUN_RECORDS_BASE_ENDPOINT + "/errors?runKind=8", token);
        assertThat(errors.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode errorData = objectMapper.readTree(errors.getBody()).path("data");
        JsonNode timeoutRow = errorData.path("rows").get(0);
        assertThat(timeoutRow.path("category").asText()).isEqualTo("timeout");
        assertThat(timeoutRow.path("count").asText()).isEqualTo("40");
        assertThat(timeoutRow.path("projects").asInt()).isEqualTo(2);
        assertThat(timeoutRow.path("recovered").asText()).isEqualTo("29");
        assertThat(timeoutRow.path("wastedMsApprox").asText()).isEqualTo("4600000");
        assertThat(timeoutRow.path("byProject").get(0).path("projectId").asLong())
                .isEqualTo(3829492007654321L);
        // #755 平台最终契约：byProject[] 补 projectName（按项目 id 回查档案；缺档为 null 不报错）
        assertThat(timeoutRow.path("byProject").get(0).path("projectName").asText())
                .isEqualTo("英语学习助手");
        JsonNode topReason = errorData.path("unclassifiedTopReasons").get(0);
        assertThat(topReason.path("tool").asText()).isEqualTo("bash");
        assertThat(topReason.path("reason").asText()).isEqualTo("command not found");
    }

    @Test
    @DisplayName("非超管且有码 → time-breakdown/distributions/signals 三口 200，四桶＋分位对＋三信号镜像 provider")
    void given_nonSuperAdminWithRunRecordsRead_when_breakdownDistSignals_then_200AndShapeMirrorsProvider()
            throws Exception {
        String token = login(usernameWithReadPermission);

        // 耗时结构：四桶合计＋占比＋命令分布＋交回次数（long 均 JSON string）
        ResponseEntity<String> breakdown = getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/time-breakdown", token);
        assertThat(breakdown.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode tb = objectMapper.readTree(breakdown.getBody()).path("data");
        assertThat(tb.path("runs").asText()).isEqualTo("42");
        assertThat(tb.path("modelMs").asText()).isEqualTo("1500000");
        assertThat(tb.path("totalMs").asText()).isEqualTo("2365000");
        assertThat(tb.path("proportions").path("modelMs").asDouble()).isEqualTo(0.634);
        assertThat(tb.path("commandByAction").path("install").asText()).isEqualTo("500000");
        assertThat(tb.path("handbacks").asText()).isEqualTo("17");

        // 分位数：时长分位对（medianMs/p90Ms）＋费用按币种各算（runs/median/p90）
        ResponseEntity<String> dist = getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/distributions", token);
        assertThat(dist.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode dq = objectMapper.readTree(dist.getBody()).path("data");
        assertThat(dq.path("durationMs").path("medianMs").asText()).isEqualTo("1146000");
        assertThat(dq.path("durationMs").path("p90Ms").asText()).isEqualTo("2750400");
        assertThat(dq.path("cost").path("USD").path("runs").asText()).isEqualTo("12");
        assertThat(dq.path("cost").path("USD").path("median").asDouble()).isEqualTo(0.02);

        // 苗头：三信号 triggered/runs/rate——todoStuck 分母 0＝rate null 不伪装 0
        ResponseEntity<String> signals = getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/signals", token);
        assertThat(signals.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode sg = objectMapper.readTree(signals.getBody()).path("data");
        assertThat(sg.path("repeatReminders").path("triggered").asText()).isEqualTo("7");
        assertThat(sg.path("repeatReminders").path("rate").asDouble()).isEqualTo(0.17);
        assertThat(sg.path("todoStuck").path("rate").isNull()).isTrue();
    }

    @Test
    @DisplayName("聚合过滤全缺省 → 200（缺省＝近 7 天，窗口解析归 provider）；非 yyyy-MM-dd from / 非整数 page / 非数值 projectId → 404（绑定层裁决）")
    void given_optionalFilters_when_runRecordsAggregates_then_defaultsPassAndBindingLayerRejects() {
        String token = login(usernameWithReadPermission);

        // 六口过滤均可缺省——不带参数照常 200（缺省窗口解析归 provider）
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/daily", token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/errors", token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        // 非日期 from（banana/2026-13-99）→ 404（框架 handleTypeMismatch → NOT_FOUND 既定口径，不到
        // provider）。注：斜杠形「2026/12/03」经 Spring Boot WebConversionService 宽融解析为
        // LocalDate 照常 200——admin 与 provider 同栈同行为（忠实镜像，不额外收紧；banana/
        // 不可能日期/点形/纯数字均 404 不变）
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/daily?from=banana", token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/daily?from=2026-13-99", token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        // 非整数 page → 404（逐场列表分页绑定层）
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/projects/" + PROJECT_ID + "?page=abc", token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        // 非数值 projectId 路径段 → 404（类型不匹配）
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/projects/not-a-number", token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        // 非整数 runKind → 404（errors 过滤参数绑定层）
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/errors?runKind=abc", token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("非超管且缺少权限 → run-records 六端点 403（独立权限码 run-records:read）")
    void given_nonSuperAdminWithoutPermission_when_runRecordsEndpoints_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/projects/" + PROJECT_ID, token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/daily", token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/errors", token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/time-breakdown", token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/distributions", token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/signals", token)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问 run-records 六端点返回 401")
    void given_unauthenticated_when_runRecordsEndpoints_then_401() {
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/projects/" + PROJECT_ID, null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/daily", null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/signals", null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("仅 run-records:read → 六口同码放行、飞轮/知识观测 403；仅 knowledge:read → run-records 403（读码互不串）")
    void given_singleDomainReadCodes_when_runRecordsCrossDomainAccess_then_noCodeBleed() {
        // 仅生成统计读码：六读口同码放行（共用一码——同域同观测性质）、飞轮/知识观测 403
        String runRecordsToken = login(usernameWithRunRecordsOnly);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/projects/" + PROJECT_ID, runRecordsToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/daily", runRecordsToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/errors", runRecordsToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/time-breakdown", runRecordsToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/distributions", runRecordsToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/signals", runRecordsToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(FLYWHEEL_STATS_ENDPOINT, runRecordsToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(KNOWLEDGE_RETRIEVALS_ENDPOINT, runRecordsToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        // 仅知识读码：run-records 六口 403（观测面分域授受）
        String knowledgeToken = login(usernameWithKnowledgeOnly);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/daily", knowledgeToken)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("超管（SUPER_ADMIN 角色、未授予 run-records:read）→ 六读口 200（框架 bypass 放行）")
    void given_superAdminWithoutRunRecordsCode_when_sixReads_then_200ByBypass() {
        // 超管自包含种子（#144/#145 同款）：不授予任何权限，完全依赖框架
        // AuthorizationBypassResolver 放行——票面验收点名三态「无码 403/有码放行/超管 bypass」
        String token = loginFreshSuperAdmin("aiplarrosa");

        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/projects/" + PROJECT_ID, token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/daily", token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/errors", token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/time-breakdown", token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/distributions", token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/signals", token)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // ========== 审核记录计数（#157——父 spec #149 阶段 8，镜像 aiplatform #715：weekly-counts 单读口）
    // · 权限三态 + 查询参数映射 + 绑定层裁决 + 北向出口形状 + 错误透传 ==========

    @Test
    @DisplayName("非超管且拥有 admin:aiplatform:safety-record:read → weekly-counts 200，三行 type/weekStart/count 镜像 provider（count 为 JSON number，按周倒序同周类型升序）")
    void given_nonSuperAdminWithSafetyRecordRead_when_weeklyCounts_then_200AndShapeMirrorsProvider()
            throws Exception {
        String token = login(usernameWithReadPermission);

        ResponseEntity<String> response = getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT
                + "?type=2&from=2026-11-01T00:00:00Z&to=2026-12-01T00:00:00Z", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode rows = objectMapper.readTree(response.getBody()).path("data");
        assertThat(rows.isArray()).isTrue();
        assertThat(rows).hasSize(3);

        // 行序provider 序（周倒序、同周类型升序）原样透传
        JsonNode first = rows.get(0);
        assertThat(first.path("type").asInt()).isEqualTo(1);
        assertThat(first.path("weekStart").asText()).isEqualTo("2026-12-07");
        assertThat(first.path("count").isNumber()).as("count 应为 JSON number（非字符串）").isTrue();
        assertThat(first.path("count").asLong()).isEqualTo(42L);

        JsonNode second = rows.get(1);
        assertThat(second.path("type").asInt()).isEqualTo(3);
        assertThat(second.path("weekStart").asText()).isEqualTo("2026-12-07");
        assertThat(second.path("count").asLong()).isEqualTo(7L);

        // int64 大计数（超 int32）为 JSON number 且不失真
        JsonNode third = rows.get(2);
        assertThat(third.path("type").asInt()).isEqualTo(2);
        assertThat(third.path("weekStart").asText()).isEqualTo("2026-11-30");
        assertThat(third.path("count").isNumber()).isTrue();
        assertThat(third.path("count").asLong()).isEqualTo(5000000000L);

        // 查询参数逐字段出站映射（type/from/to）
        verify(aiplatformClient).getSafetyRecordWeeklyCounts(
                eq(2), eq(Instant.parse("2026-11-01T00:00:00Z")), eq(Instant.parse("2026-12-01T00:00:00Z")));
    }

    @Test
    @DisplayName("查询参数全缺省 → 200（null 肢不出站、进 client 三参皆 null）；空数组态原样透传为 []")
    void given_noQueryParams_when_weeklyCounts_then_nullsPassedThroughAndEmptyArrayShape() throws Exception {
        String token = login(usernameWithReadPermission);

        ResponseEntity<String> response = getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT, token);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(objectMapper.readTree(response.getBody()).path("data").isArray()).isTrue();
        verify(aiplatformClient).getSafetyRecordWeeklyCounts(null, null, null);

        // 无数据＝空数组（不是错误，不伪装 null）
        when(aiplatformClient.getSafetyRecordWeeklyCounts(eq(4), isNull(), isNull())).thenReturn(List.of());
        ResponseEntity<String> empty = getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT + "?type=4", token);
        assertThat(empty.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode emptyData = objectMapper.readTree(empty.getBody()).path("data");
        assertThat(emptyData.isArray()).isTrue();
        assertThat(emptyData).isEmpty();
        verify(aiplatformClient).getSafetyRecordWeeklyCounts(eq(4), isNull(), isNull());
    }

    @Test
    @DisplayName("type=5 整数不合法由 provider 裁决（admin 不额外收紧——照常出站）；非整数 type / 非 ISO-8601 Instant → 404 绑定层")
    void given_bindingEdgeCases_when_weeklyCounts_then_noExtraTighteningAndTypeMismatch404() {
        String token = login(usernameWithReadPermission);

        // type=5 整数值透传给 provider（是否合法归 provider 400 BAD_REQUEST；admin 不前置拦截）
        ResponseEntity<String> outOfRange = getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT + "?type=5", token);
        assertThat(outOfRange.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(aiplatformClient).getSafetyRecordWeeklyCounts(eq(5), isNull(), isNull());

        // 非整数 type → 404（框架 handleTypeMismatch → NOT_FOUND 既定口径，不到 provider）
        assertThat(getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT + "?type=abc", token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        // 非 ISO-8601 Instant（banana / 无时区态 / 不可能日期）→ 404（绑定层）
        assertThat(getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT + "?from=banana", token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT + "?from=2026-11-01", token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT + "?to=2026-13-99T00:00:00Z", token)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("非超管且缺少权限 → weekly-counts 403（独立权限码 safety-record:read）")
    void given_nonSuperAdminWithoutPermission_when_weeklyCounts_then_403() {
        String token = login(usernameWithoutPermission);
        assertThat(getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("未登录访问 weekly-counts 返回 401")
    void given_unauthenticated_when_weeklyCounts_then_401() {
        assertThat(getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("仅 safety-record:read → weekly-counts 200、run-records/flywheel 403；仅 run-records:read → weekly-counts 403（读码互不串）")
    void given_singleDomainReadCodes_when_safetyRecordCrossDomainAccess_then_noCodeBleed() {
        String safetyToken = login(usernameWithSafetyRecordOnly);
        assertThat(getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT, safetyToken).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(getWithToken(RUN_RECORDS_BASE_ENDPOINT + "/daily", safetyToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getWithToken(FLYWHEEL_STATS_ENDPOINT, safetyToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        String runRecordsToken = login(usernameWithRunRecordsOnly);
        assertThat(getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT, runRecordsToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("超管（SUPER_ADMIN 角色、未授予 safety-record:read）→ weekly-counts 200（框架 bypass 放行）")
    void given_superAdminWithoutSafetyRecordCode_when_weeklyCounts_then_200ByBypass() {
        String token = loginFreshSuperAdmin("aiplasrasa");
        assertThat(getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT, token).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    @DisplayName("下游 400 BAD_REQUEST / 404 NOT_FOUND 信封 → 北向同位 HTTP + 信封 code/message 原文（不映射）")
    void given_upstreamBindingFailureEnvelopes_when_weeklyCounts_then_passedThrough() throws Exception {
        String token = login(usernameWithReadPermission);

        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                "{\"code\":400,\"message\":\"Parameter validation failed\",\"data\":null,"
                        + "\"errors\":[{\"field\":\"type\",\"message\":\"Failed to convert value\","
                        + "\"errorCode\":\"typeMismatch\"}]}")))
                .when(aiplatformClient).getSafetyRecordWeeklyCounts(eq(9), isNull(), isNull());
        ResponseEntity<String> badRequest = getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT + "?type=9", token);
        assertThat(badRequest.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode badRoot = objectMapper.readTree(badRequest.getBody());
        assertThat(badRoot.path("code").asInt()).isEqualTo(400);
        assertThat(badRoot.path("message").asText()).isEqualTo("Parameter validation failed");

        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(404,
                "{\"code\":404,\"message\":\"Resource not found\",\"data\":null}")))
                .when(aiplatformClient).getSafetyRecordWeeklyCounts(eq(7), isNull(), isNull());
        ResponseEntity<String> notFound = getWithToken(SAFETY_RECORD_WEEKLY_COUNTS_ENDPOINT + "?type=7", token);
        assertThat(notFound.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode notFoundRoot = objectMapper.readTree(notFound.getBody());
        assertThat(notFoundRoot.path("code").asInt()).isEqualTo(404);
        assertThat(notFoundRoot.path("message").asText()).isEqualTo("Resource not found");
    }

    // ========== 工作台待办聚合（父 spec #160 第 6 节「工作台」，issue #166） ==========

    @Test
    @DisplayName("未登录访问工作台总览返回 401")
    void given_unauthenticated_when_workbenchOverview_then_401() {
        assertThat(getWithToken(WORKBENCH_OVERVIEW_ENDPOINT, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("登录即可访问（无任何权限码也 200 不 403）：全读码角色→六类块齐备（计数/入口/前若干条，出站筛选透传）；超管 bypass 全可见")
    void given_authenticatedReadUser_when_workbenchOverview_then_200AllBlocksAggregated() throws Exception {
        // 1) 全读码角色（SetUp 的只读角色含七个来源读码）→ 六类块齐备
        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(WORKBENCH_OVERVIEW_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(200);
        JsonNode data = root.path("data");
        assertThat(data.path("generatedAt").asText()).isNotBlank();

        // ① 待核验付款凭证：pending 清单 total=2、前若干条两条、入口＋未降级时 error 不出现
        JsonNode payment = data.path("pendingPaymentVouchers");
        assertThat(payment.isMissingNode()).isFalse();
        assertThat(payment.path("degraded").asBoolean()).isFalse();
        assertThat(payment.path("count").asLong()).isEqualTo(2L);
        assertThat(payment.path("entry").path("routePath").asText()).isEqualTo("/aiplatform/payment/pending");
        assertThat(payment.path("items").size()).isEqualTo(2);
        assertThat(payment.path("items").get(0).path("nodeId").asText()).isEqualTo(PAYMENT_NODE_ID);
        assertThat(payment.path("items").get(0).path("ownerKindName").asText()).isEqualTo("账号");
        assertThat(payment.path("error").isMissingNode()).isTrue();
        verify(aiplatformClient).listPendingPaymentNodes(1, 5);

        // ② 待审核数据标注：status=1 筛选出站（分页 1/5）、total=2
        JsonNode sediment = data.path("pendingSedimentDrafts");
        assertThat(sediment.path("degraded").asBoolean()).isFalse();
        assertThat(sediment.path("count").asLong()).isEqualTo(2L);
        assertThat(sediment.path("entry").path("routePath").asText()).isEqualTo("/aiplatform/sediment/draft");
        assertThat(sediment.path("entry").path("query").path("status").asText()).isEqualTo("1");
        assertThat(sediment.path("items").size()).isEqualTo(2);
        assertThat(sediment.path("items").get(0).path("title").asText()).isEqualTo("排课冲突处理案例");
        ArgumentCaptor<AiplatformSedimentDraftListWireRequest> sedimentFilter =
                ArgumentCaptor.forClass(AiplatformSedimentDraftListWireRequest.class);
        verify(aiplatformClient).listSedimentDrafts(sedimentFilter.capture(), eq(1), eq(5));
        assertThat(sedimentFilter.getValue())
                .isEqualTo(new AiplatformSedimentDraftListWireRequest(null, null, 1, null));

        // ③ 供应商余额告警：告警行数即计数（告警行 1 条）
        JsonNode alerts = data.path("providerBalanceAlerts");
        assertThat(alerts.path("degraded").asBoolean()).isFalse();
        assertThat(alerts.path("count").asLong()).isEqualTo(1L);
        assertThat(alerts.path("entry").path("routePath").asText()).isEqualTo("/aiplatform/provider/account");
        assertThat(alerts.path("items").size()).isEqualTo(1);
        assertThat(alerts.path("items").get(0).path("providerKey").asText()).isEqualTo("deepseek");
        assertThat(alerts.path("items").get(0).path("low").asBoolean()).isTrue();

        // ④ 资源异常：无主容器 1＋无主卷 1＋在册失联 2＝4，明细三类
        JsonNode resource = data.path("resourceAnomalies");
        assertThat(resource.path("degraded").asBoolean()).isFalse();
        assertThat(resource.path("count").asLong()).isEqualTo(4L);
        assertThat(resource.path("entry").path("routePath").asText()).isEqualTo("/aiplatform/resource");
        assertThat(resource.path("orphanContainerCount").asLong()).isEqualTo(1L);
        assertThat(resource.path("orphanVolumeCount").asLong()).isEqualTo(1L);
        assertThat(resource.path("lostWorkspaceCount").asLong()).isEqualTo(2L);
        assertThat(resource.path("sampledAt").asText()).isEqualTo("2026-11-13T10:30:00");
        assertThat(resource.path("items").size()).isEqualTo(3);

        // ⑤ 保持运行启动中项目：keepRunning=true&containerStatus=2 组合筛选出站、total=7
        JsonNode projects = data.path("keepRunningStartingProjects");
        assertThat(projects.path("degraded").asBoolean()).isFalse();
        assertThat(projects.path("count").asLong()).isEqualTo(7L);
        assertThat(projects.path("entry").path("routePath").asText()).isEqualTo("/aiplatform/project");
        assertThat(projects.path("entry").path("query").path("keepRunning").asText()).isEqualTo("true");
        assertThat(projects.path("entry").path("query").path("containerStatus").asText()).isEqualTo("2");
        assertThat(projects.path("items").size()).isEqualTo(1);
        ArgumentCaptor<AiplatformProjectListWireRequest> projectFilter =
                ArgumentCaptor.forClass(AiplatformProjectListWireRequest.class);
        verify(aiplatformClient).listProjects(projectFilter.capture(), eq(1), eq(5));
        assertThat(projectFilter.getValue())
                .isEqualTo(new AiplatformProjectListWireRequest(null, null, null, null, null, true, null, 2));

        // ⑥ 处理中合同/订单：两来源 status=1,2,3 筛选出站；合同 total=6、订单 total=42，合计 48
        JsonNode inProgress = data.path("inProgressContractsOrders");
        assertThat(inProgress.path("degraded").asBoolean()).isFalse();
        assertThat(inProgress.path("count").asLong()).isEqualTo(48L);
        assertThat(inProgress.path("error").isMissingNode()).isTrue();
        assertThat(inProgress.path("contracts").path("count").asLong()).isEqualTo(6L);
        assertThat(inProgress.path("contracts").path("entry").path("routePath").asText())
                .isEqualTo("/aiplatform/contract");
        assertThat(inProgress.path("contracts").path("entry").path("query").path("status").asText())
                .isEqualTo("1,2,3");
        assertThat(inProgress.path("contracts").path("items").size()).isEqualTo(1);
        assertThat(inProgress.path("orders").path("count").asLong()).isEqualTo(42L);
        assertThat(inProgress.path("orders").path("entry").path("routePath").asText())
                .isEqualTo("/aiplatform/order");
        assertThat(inProgress.path("orders").path("entry").path("query").path("status").asText())
                .isEqualTo("1,2,3");
        assertThat(inProgress.path("orders").path("items").size()).isEqualTo(1);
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

        // 2) 超管（SUPER_ADMIN 角色、未授予任何 aiplatform 读码）→ 框架 bypass 口径全读码可见
        String superToken = loginFreshSuperAdmin("aiplawbsg");
        ResponseEntity<String> superResponse = getWithToken(WORKBENCH_OVERVIEW_ENDPOINT, superToken);
        assertThat(superResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode superData = objectMapper.readTree(superResponse.getBody()).path("data");
        assertThat(superData.path("pendingPaymentVouchers").isMissingNode()).isFalse();
        assertThat(superData.path("pendingSedimentDrafts").isMissingNode()).isFalse();
        assertThat(superData.path("providerBalanceAlerts").isMissingNode()).isFalse();
        assertThat(superData.path("resourceAnomalies").isMissingNode()).isFalse();
        assertThat(superData.path("keepRunningStartingProjects").isMissingNode()).isFalse();
        assertThat(superData.path("inProgressContractsOrders").isMissingNode()).isFalse();
        assertThat(superData.path("inProgressContractsOrders").path("count").asLong()).isEqualTo(48L);
    }

    @Test
    @DisplayName("按调用者读码过滤块：仅 payment:read＋contract:read → 只出现付款块与处理中合同子块，其余块缺席且不触达来源")
    void given_subsetReadCodes_when_workbenchOverview_then_onlyAuthorizedBlocksPresent() throws Exception {
        String token = login(usernameWithWorkbenchSubset);
        ResponseEntity<String> response = getWithToken(WORKBENCH_OVERVIEW_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");

        // 有读码的两块出现；无读码的块字段不出现（NON_NULL 省略）
        assertThat(data.path("pendingPaymentVouchers").isMissingNode()).isFalse();
        assertThat(data.path("pendingPaymentVouchers").path("count").asLong()).isEqualTo(2L);
        JsonNode inProgress = data.path("inProgressContractsOrders");
        assertThat(inProgress.isMissingNode()).isFalse();
        assertThat(inProgress.path("contracts").isMissingNode()).isFalse();
        assertThat(inProgress.path("contracts").path("count").asLong()).isEqualTo(6L);
        // 订单子块缺席、合计仅合同数
        assertThat(inProgress.path("orders").isMissingNode()).isTrue();
        assertThat(inProgress.path("count").asLong()).isEqualTo(6L);
        assertThat(data.path("pendingSedimentDrafts").isMissingNode()).isTrue();
        assertThat(data.path("providerBalanceAlerts").isMissingNode()).isTrue();
        assertThat(data.path("resourceAnomalies").isMissingNode()).isTrue();
        assertThat(data.path("keepRunningStartingProjects").isMissingNode()).isTrue();

        // 无读码来源未被触达（不查询、不越权凑数）
        verify(aiplatformClient, never()).listSedimentDrafts(any(), anyInt(), anyInt());
        verify(aiplatformClient, never()).getProviderAccountBalanceAlerts();
        verify(aiplatformClient, never()).getResourceOverview();
        verify(aiplatformClient, never()).listProjects(any(), anyInt(), anyInt());
        verify(aiplatformClient, never()).listOrders(any(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("登录但无任何权限码（或仅写码）→ 200 空工作台（六块全不出、不触达来源；登录即可见不 403）")
    void given_loginUserWithoutReadCodes_when_workbenchOverview_then_200EmptyAndNoSourceTouched() {
        // 无角色用户
        String noPermToken = login(usernameWithoutPermission);
        ResponseEntity<String> noPermResponse = getWithToken(WORKBENCH_OVERVIEW_ENDPOINT, noPermToken);
        assertThat(noPermResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        try {
            JsonNode data = objectMapper.readTree(noPermResponse.getBody()).path("data");
            assertThat(data.path("generatedAt").asText()).isNotBlank();
            assertThat(data.path("pendingPaymentVouchers").isMissingNode()).isTrue();
            assertThat(data.path("pendingSedimentDrafts").isMissingNode()).isTrue();
            assertThat(data.path("providerBalanceAlerts").isMissingNode()).isTrue();
            assertThat(data.path("resourceAnomalies").isMissingNode()).isTrue();
            assertThat(data.path("keepRunningStartingProjects").isMissingNode()).isTrue();
            assertThat(data.path("inProgressContractsOrders").isMissingNode()).isTrue();
        } catch (Exception e) {
            throw new AssertionError("解析工作台响应失败：" + noPermResponse.getBody(), e);
        }
        verifyNoInteractions(aiplatformClient);

        // 仅写码用户（payment:write + payment:verify，无读码）→ 写码不放行块（读写分权）
        String writeToken = login(usernameWithPaymentWrite);
        ResponseEntity<String> writeResponse = getWithToken(WORKBENCH_OVERVIEW_ENDPOINT, writeToken);
        assertThat(writeResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        try {
            JsonNode data = objectMapper.readTree(writeResponse.getBody()).path("data");
            assertThat(data.path("pendingPaymentVouchers").isMissingNode()).isTrue();
            assertThat(data.path("inProgressContractsOrders").isMissingNode()).isTrue();
        } catch (Exception e) {
            throw new AssertionError("解析工作台响应失败：" + writeResponse.getBody(), e);
        }
        verifyNoInteractions(aiplatformClient);
    }

    @Test
    @DisplayName("某来源不可用降级：整响应仍 200、该块 degraded=true 且错误信封原值透传，其余块照常")
    void given_downstreamUnavailable_when_workbenchOverview_then_blockDegradedAndEnvelopePassedThrough()
            throws Exception {
        when(aiplatformClient.listPendingPaymentNodes(anyInt(), anyInt()))
                .thenThrow(AiplatformUpstreamException.from(new OpenApiClientException(500,
                        "{\"code\":1002,\"message\":\"WSP_002 平台环境异常\",\"data\":null}")));

        String token = login(usernameWithReadPermission);
        ResponseEntity<String> response = getWithToken(WORKBENCH_OVERVIEW_ENDPOINT, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).isEqualTo(200);
        JsonNode data = root.path("data");

        // 降级块：degraded=true、count/items 不出现（null 省略）、入口仍在、error 携下游错误信封原值
        JsonNode payment = data.path("pendingPaymentVouchers");
        assertThat(payment.isMissingNode()).isFalse();
        assertThat(payment.path("degraded").asBoolean()).isTrue();
        assertThat(payment.path("count").isMissingNode()).isTrue();
        assertThat(payment.path("items").isMissingNode()).isTrue();
        assertThat(payment.path("entry").path("routePath").asText()).isEqualTo("/aiplatform/payment/pending");
        JsonNode error = payment.path("error");
        assertThat(error.path("httpStatus").asInt()).isEqualTo(500);
        assertThat(error.path("code").asInt()).isEqualTo(1002);
        assertThat(error.path("message").asText()).isEqualTo("WSP_002 平台环境异常");

        // 其余块不受连累
        assertThat(data.path("pendingSedimentDrafts").path("degraded").asBoolean()).isFalse();
        assertThat(data.path("pendingSedimentDrafts").path("count").asLong()).isEqualTo(2L);
        assertThat(data.path("providerBalanceAlerts").path("degraded").asBoolean()).isFalse();
        assertThat(data.path("resourceAnomalies").path("degraded").asBoolean()).isFalse();
        assertThat(data.path("keepRunningStartingProjects").path("degraded").asBoolean()).isFalse();
        assertThat(data.path("inProgressContractsOrders").path("degraded").asBoolean()).isFalse();
        assertThat(data.path("inProgressContractsOrders").path("count").asLong()).isEqualTo(48L);
    }

    // ========== 写接口操作者必填错误码透传（#169：平台 #754/#755 统一 11 码） ==========
    // 平台 #754/#755 让下列写接口必须同时携带 X-User-Id 与 X-User-Name（缺任一 400 业务码）；
    // BFF 正常后台请求由框架自动透传两头（上文各域操作者透传用例已钉不回归），此处逐个错误码
    // 钉「下游 400 → 北向 HTTP 400 + 数字业务码 + message 原文（不映射、不吞）」。

    @Test
    @DisplayName("BILL_028（计费五写口缺操作者头）→ 北向 HTTP 400 + 信封 code=8028 + message 原文")
    void given_bill028FromDownstream_when_fiveBillingWrites_then_errorEnvelopePassedThrough() throws Exception {
        String envelope = "{\"code\":8028,\"message\":\"操作者必填（计费后台写动作须携带操作者身份）\",\"data\":null}";
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).grant(any(AiplatformBillingGrantWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).recordManualTopup(any(AiplatformBillingManualTopupWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).adjustBalance(any(AiplatformBillingBalanceAdjustWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).reselectDeductionSource(eq(BILLING_PROJECT_ID),
                        any(AiplatformBillingReselectSourceWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).adjustParam(eq(BILLING_PARAM_KEY),
                        any(AiplatformBillingAdjustParamWireRequest.class));

        String token = login(usernameWithBillingWrite);
        String message = "操作者必填（计费后台写动作须携带操作者身份）";
        // 用户路径三动账写口＋余额与流水路径两写口：五写口全部原样透传 BILL_028
        assertOperatorRequiredPassThrough(
                postWithToken(USER_BILLING_GRANT_ENDPOINT, USER_GRANT_BODY, token), 8028, message);
        assertOperatorRequiredPassThrough(
                postWithToken(USER_BILLING_MANUAL_TOPUP_ENDPOINT, USER_MANUAL_TOPUP_BODY, token), 8028, message);
        assertOperatorRequiredPassThrough(
                postWithToken(USER_BILLING_ADJUST_ENDPOINT, USER_ADJUST_BODY, token), 8028, message);
        assertOperatorRequiredPassThrough(
                postWithToken(BILLING_DEDUCTION_SOURCE_ENDPOINT, BILLING_DEDUCTION_SOURCE_BODY, token),
                8028, message);
        assertOperatorRequiredPassThrough(
                postWithToken(BILLING_PARAM_ENDPOINT, BILLING_PARAM_BODY, token), 8028, message);
    }

    @Test
    @DisplayName("ORD_048（订单四写口缺操作者头）→ 北向 HTTP 400 + 信封 code=5048 + message 原文")
    void given_ord048FromDownstream_when_fourOrderWrites_then_errorEnvelopePassedThrough() throws Exception {
        String envelope = "{\"code\":5048,\"message\":\"操作者必填（订单后台写动作须携带操作者身份）\",\"data\":null}";
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).quoteOrder(eq(ORDER_ID), any(AiplatformOrderQuoteWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).enterOrderScope(eq(ORDER_ID), any(AiplatformOrderScopeWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).cancelOrder(eq(ORDER_ID), any(AiplatformOrderCancelWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).retryArchiveOrder(eq(ORDER_ID));

        String token = login(usernameWithOrderWrite);
        String message = "操作者必填（订单后台写动作须携带操作者身份）";
        assertOperatorRequiredPassThrough(postWithToken(QUOTE_ENDPOINT, QUOTE_BODY, token), 5048, message);
        assertOperatorRequiredPassThrough(postWithToken(SCOPE_ENDPOINT, SCOPE_BODY, token), 5048, message);
        assertOperatorRequiredPassThrough(postWithToken(CANCEL_ENDPOINT, CANCEL_BODY, token), 5048, message);
        assertOperatorRequiredPassThrough(postWithToken(RETRY_ARCHIVE_ENDPOINT, token), 5048, message);
    }

    @Test
    @DisplayName("ORD_049（合同创建/重建缺操作者头）→ 北向 HTTP 400 + 信封 code=5049 + message 原文")
    void given_ord049FromDownstream_when_createForOrder_then_errorEnvelopePassedThrough() throws Exception {
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                "{\"code\":5049,\"message\":\"操作者必填（合同创建或重建须携带操作者身份）\",\"data\":null}")))
                .when(aiplatformClient).createContractForOrder(eq(ORDER_ID));

        String token = login(usernameWithContractCreate);
        assertOperatorRequiredPassThrough(postWithToken(CONTRACT_CREATE_ENDPOINT, token), 5049,
                "操作者必填（合同创建或重建须携带操作者身份）");
    }

    @Test
    @DisplayName("ORD_035（合同六态动作缺操作者头）→ 北向 HTTP 400 + 信封 code=5035 + message 原文")
    void given_ord035FromDownstream_when_sixContractActions_then_errorEnvelopePassedThrough() throws Exception {
        String envelope = "{\"code\":5035,\"message\":\"操作者必填（合同人工动作须携带操作者身份）\",\"data\":null}";
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).advanceContract(eq(CONTRACT_ID),
                        any(AiplatformContractActionWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).failContract(eq(CONTRACT_ID),
                        any(AiplatformContractActionWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).withdrawContract(eq(CONTRACT_ID),
                        any(AiplatformContractActionWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).voidContract(eq(CONTRACT_ID),
                        any(AiplatformContractActionWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).signContract(eq(CONTRACT_ID),
                        any(AiplatformContractSignWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).recordContract(eq(CONTRACT_ID),
                        any(AiplatformContractRecordWireRequest.class));

        String token = login(usernameWithContractWrite);
        String message = "操作者必填（合同人工动作须携带操作者身份）";
        assertOperatorRequiredPassThrough(
                postWithToken(CONTRACT_ADVANCE_ENDPOINT, CONTRACT_ADVANCE_BODY, token), 5035, message);
        assertOperatorRequiredPassThrough(
                postWithToken(CONTRACT_FAIL_ENDPOINT, CONTRACT_FAIL_BODY, token), 5035, message);
        assertOperatorRequiredPassThrough(
                postWithToken(CONTRACT_WITHDRAW_ENDPOINT, CONTRACT_WITHDRAW_BODY, token), 5035, message);
        assertOperatorRequiredPassThrough(
                postWithToken(CONTRACT_VOID_ENDPOINT, CONTRACT_VOID_BODY, token), 5035, message);
        assertOperatorRequiredPassThrough(
                postWithToken(CONTRACT_SIGN_ENDPOINT, CONTRACT_SIGN_BODY, token), 5035, message);
        assertOperatorRequiredPassThrough(
                postWithToken(CONTRACT_RECORD_ENDPOINT, CONTRACT_RECORD_BODY, token), 5035, message);
    }

    @Test
    @DisplayName("ORD_050（付款节点录入缺操作者头）→ 北向 HTTP 400 + 信封 code=5050 + message 原文")
    void given_ord050FromDownstream_when_enterNodes_then_errorEnvelopePassedThrough() throws Exception {
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                "{\"code\":5050,\"message\":\"操作者必填（付款节点录入须携带操作者身份）\",\"data\":null}")))
                .when(aiplatformClient).enterPaymentNodes(eq(ORDER_ID),
                        any(AiplatformPaymentNodesWireRequest.class));

        String token = login(usernameWithPaymentWrite);
        assertOperatorRequiredPassThrough(postWithToken(PAYMENT_NODES_ENDPOINT, PAYMENT_NODES_BODY, token),
                5050, "操作者必填（付款节点录入须携带操作者身份）");
    }

    @Test
    @DisplayName("ORD_043（付款核验/打回缺操作者头）→ 北向 HTTP 400 + 信封 code=5043 + message 原文")
    void given_ord043FromDownstream_when_verifyAndReject_then_errorEnvelopePassedThrough() throws Exception {
        String envelope = "{\"code\":5043,\"message\":\"操作者必填（付款核验动作须携带操作者身份）\",\"data\":null}";
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).verifyPayment(eq(ORDER_ID), eq(PAYMENT_NODE_ID),
                        any(AiplatformPaymentVerifyWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).rejectPayment(eq(ORDER_ID), eq(PAYMENT_NODE_ID),
                        any(AiplatformPaymentRejectWireRequest.class));

        String token = login(usernameWithPaymentWrite);
        String message = "操作者必填（付款核验动作须携带操作者身份）";
        assertOperatorRequiredPassThrough(
                postWithToken(PAYMENT_VERIFY_ENDPOINT, PAYMENT_VERIFY_BODY, token), 5043, message);
        assertOperatorRequiredPassThrough(
                postWithToken(PAYMENT_REJECT_ENDPOINT, PAYMENT_REJECT_BODY, token), 5043, message);
    }

    @Test
    @DisplayName("PRJ_059（生产承接更新/推进缺操作者头）→ 北向 HTTP 400 + 信封 code=4059 + message 原文")
    void given_prj059FromDownstream_when_updateAndAdvance_then_errorEnvelopePassedThrough() throws Exception {
        String envelope = "{\"code\":4059,\"message\":\"操作者必填（生产承接动作须携带操作者身份）\",\"data\":null}";
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).updateProductionHandoff(eq(PROJECT_ID),
                        any(AiplatformProductionUpdateWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).advanceProductionHandoff(eq(PROJECT_ID),
                        any(AiplatformProductionActionWireRequest.class));

        String token = login(usernameWithProductionWrite);
        String message = "操作者必填（生产承接动作须携带操作者身份）";
        assertOperatorRequiredPassThrough(
                postWithToken(PRODUCTION_UPDATE_ENDPOINT, PRODUCTION_UPDATE_BODY, token), 4059, message);
        assertOperatorRequiredPassThrough(
                postWithToken(PRODUCTION_ADVANCE_ENDPOINT, PRODUCTION_ADVANCE_BODY, token), 4059, message);
    }

    @Test
    @DisplayName("PRJ_113（生产承接需用户补充置位缺操作者头）→ 北向 HTTP 400 + 信封 code=4113 + message 原文")
    void given_prj113FromDownstream_when_setNeedsUserSupplement_then_errorEnvelopePassedThrough()
            throws Exception {
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                "{\"code\":4113,\"message\":\"操作者必填（「需用户补充」置位须携带操作者身份）\",\"data\":null}")))
                .when(aiplatformClient).setProductionNeedsUserSupplement(eq(PROJECT_ID),
                        any(AiplatformProductionSupplementWireRequest.class));

        String token = login(usernameWithProductionWrite);
        assertOperatorRequiredPassThrough(
                postWithToken(PRODUCTION_SUPPLEMENT_ENDPOINT, PRODUCTION_SUPPLEMENT_BODY, token), 4113,
                "操作者必填（「需用户补充」置位须携带操作者身份）");
    }

    @Test
    @DisplayName("METER_023（单价表与时段规则五写口缺操作者头）→ 北向 HTTP 400 + 信封 code=3023 + message 原文")
    void given_meter023FromDownstream_when_priceAndTimeBandWrites_then_errorEnvelopePassedThrough()
            throws Exception {
        String envelope = "{\"code\":3023,\"message\":\"操作者必填（单价表与时段规则写动作须携带操作者身份）\","
                + "\"data\":null}";
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).repricePriceEntry(eq(PRICE_ENTRY_ID),
                        any(AiplatformPriceEntryRepriceWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).deactivatePriceEntry(eq(PRICE_ENTRY_ID));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).openTimeBandRule(any(AiplatformTimeBandRuleOpenWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).rewindowTimeBandRule(eq(TIME_BAND_RULE_ID),
                        any(AiplatformTimeBandRuleRewindowWireRequest.class));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).deactivateTimeBandRule(eq(TIME_BAND_RULE_ID));

        String message = "操作者必填（单价表与时段规则写动作须携带操作者身份）";
        String priceToken = login(usernameWithPriceWrite);
        assertOperatorRequiredPassThrough(postWithToken(REPRICE_ENDPOINT, REPRICE_BODY, priceToken),
                3023, message);
        assertOperatorRequiredPassThrough(postWithToken(DEACTIVATE_ENDPOINT, priceToken), 3023, message);

        String timeBandToken = login(usernameWithTimeBandRuleWrite);
        assertOperatorRequiredPassThrough(postWithToken(TIME_BAND_RULES_ENDPOINT,
                "{\"provider\":\"deepseek\",\"windows\":["
                        + "{\"band\":1,\"dayMask\":31,\"startMinute\":60,\"endMinute\":240}]}",
                timeBandToken), 3023, message);
        assertOperatorRequiredPassThrough(postWithToken(TIME_BAND_RULE_REWINDOW_ENDPOINT,
                "{\"windows\":[{\"band\":1,\"dayMask\":31,\"startMinute\":90,\"endMinute\":270}]}",
                timeBandToken), 3023, message);
        assertOperatorRequiredPassThrough(postWithToken(TIME_BAND_RULE_DEACTIVATE_ENDPOINT, timeBandToken),
                3023, message);
    }

    @Test
    @DisplayName("PRJ_114（项目级回收缺操作者头）→ 北向 HTTP 400 + 信封 code=4114 + message 原文")
    void given_prj114FromDownstream_when_reclaimProject_then_errorEnvelopePassedThrough() throws Exception {
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400,
                "{\"code\":4114,\"message\":\"操作者必填（项目级一键回收须携带操作者身份）\",\"data\":null}")))
                .when(aiplatformClient).reclaimProject(eq(PROJECT_ID));

        String token = login(usernameWithReclaim);
        assertOperatorRequiredPassThrough(postWithToken(PROJECT_RECLAIM_ENDPOINT, token), 4114,
                "操作者必填（项目级一键回收须携带操作者身份）");
    }

    @Test
    @DisplayName("WSP_020（工作区回收/资源清扫缺操作者头）→ 北向 HTTP 400 + 信封 code=1020 + message 原文")
    void given_wsp020FromDownstream_when_reclaimWorkspaceAndSweep_then_errorEnvelopePassedThrough()
            throws Exception {
        String envelope = "{\"code\":1020,\"message\":\"操作者必填（工作区回收与资源清扫须携带操作者身份）\","
                + "\"data\":null}";
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).reclaimWorkspace(eq(WORKSPACE_ID));
        doThrow(AiplatformUpstreamException.from(new OpenApiClientException(400, envelope)))
                .when(aiplatformClient).sweepResources();

        String message = "操作者必填（工作区回收与资源清扫须携带操作者身份）";
        String reclaimToken = login(usernameWithReclaim);
        assertOperatorRequiredPassThrough(postWithToken(WORKSPACE_RECLAIM_ENDPOINT, reclaimToken),
                1020, message);
        String sweepToken = login(usernameWithResourceSweep);
        assertOperatorRequiredPassThrough(postWithToken(RESOURCES_SWEEP_ENDPOINT, sweepToken),
                1020, message);
    }

    /** 写接口缺操作者头 400 原样透传断言：HTTP 400＋信封数字业务码＋message 原文＋data null。 */
    private void assertOperatorRequiredPassThrough(
            ResponseEntity<String> response, int expectedCode, String expectedMessage) throws Exception {
        assertThat(response.getStatusCode()).as("北向 HTTP 状态：%s", response.getBody())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.path("code").asInt()).as("信封 code：%s", response.getBody()).isEqualTo(expectedCode);
        assertThat(root.path("message").asText()).isEqualTo(expectedMessage);
        assertThat(root.path("data").isNull()).isTrue();
    }

    // ========== 错误信封透传（忠实透传，不做映射） ==========

    /**
     * 超管自包含种子登录（#144/#145 两票 bypass 用例共用）：SUPER_ADMIN 角色固定 code 全类
     * 唯一——已建则复用（类内多例 bypass 用例执行序不定），用户每例新建（用户名带随机后缀）。
     */
    private String loginFreshSuperAdmin(String usernamePrefix) {
        String suffix = uuidSuffix();
        Long superAdminRoleId = roleAppService.findAll(
                        new AdminRoleQuery(null, AdminRole.SUPER_ADMIN_CODE, null, null),
                        new Pagination(1, 1, null))
                .items().stream().findFirst()
                .map(RoleResponse::id)
                .orElseGet(() -> roleAppService.create(
                        new CreateRoleCommand("超管_" + suffix, AdminRole.SUPER_ADMIN_CODE, "超级管理员", 0, null)));
        String superAdminUsername = usernamePrefix + suffix;
        Long superAdminUserId = userAppService.create(
                new CreateAdminUserCommand(superAdminUsername, PASSWORD, "超管", null, null, null));
        userAppService.assignRoles(superAdminUserId, new AssignRolesCommand(List.of(superAdminRoleId)));
        return login(superAdminUsername);
    }

    private String login(String username) {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\",\"rememberMe\":false}";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = restTemplate.exchange(
                url("/api/admin/auth/login"), HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
        try {
            JsonNode root = objectMapper.readTree(response.getBody());
            String token = root.path("data").path("token").asText();
            assertThat(token).as("登录应返回 token：%s", response.getBody()).isNotBlank();
            return token;
        } catch (Exception e) {
            throw new AssertionError("解析登录响应失败：" + response.getBody(), e);
        }
    }

    private ResponseEntity<String> getWithToken(String path, String token) {
        return restTemplate.exchange(url(path), HttpMethod.GET,
                new HttpEntity<>(jsonHeadersWithToken(token)), String.class);
    }

    /** 无请求体 POST（沙箱四干预动作、单价表停用同形——provider 端只读路径参数，body 为空）。 */
    private ResponseEntity<String> postWithToken(String path, String token) {
        return restTemplate.exchange(url(path), HttpMethod.POST,
                new HttpEntity<>(null, jsonHeadersWithToken(token)), String.class);
    }

    /** JSON 请求体 POST（单价表改价命令体同形——逐字镜像 provider 契约 {unitPrice, currency, effectiveFrom}）。 */
    private ResponseEntity<String> postWithToken(String path, String body, String token) {
        return restTemplate.exchange(url(path), HttpMethod.POST,
                new HttpEntity<>(body, jsonHeadersWithToken(token)), String.class);
    }

    /** 无请求体 DELETE（素材删除同形——provider 端只读路径参数，body 为空）。 */
    private ResponseEntity<String> deleteWithToken(String path, String token) {
        return restTemplate.exchange(url(path), HttpMethod.DELETE,
                new HttpEntity<>(null, jsonHeadersWithToken(token)), String.class);
    }

    /** JSON 请求体 PUT（槽位指派整包替换同形——PUT 全量语义，请求体 {skillIds} 即终态）。 */
    private ResponseEntity<String> putWithToken(String path, String body, String token) {
        return restTemplate.exchange(url(path), HttpMethod.PUT,
                new HttpEntity<>(body, jsonHeadersWithToken(token)), String.class);
    }

    /** JSON 请求头 + Sa-Token 头（前缀按框架配置拼装；token null 则只带内容类型）。 */
    private HttpHeaders jsonHeadersWithToken(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            SaTokenConfig cfg = SaManager.getConfig();
            String value = (cfg.getTokenPrefix() == null || cfg.getTokenPrefix().isEmpty())
                    ? token
                    : cfg.getTokenPrefix() + " " + token;
            headers.set(cfg.getTokenName(), value);
        }
        return headers;
    }

    /** 二进制端点取回（byte[] body——不把 gzip 字节流经 String 解码，透传断言的前提）。 */
    private ResponseEntity<byte[]> getBinaryWithToken(String path, String token) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            SaTokenConfig cfg = SaManager.getConfig();
            String value = (cfg.getTokenPrefix() == null || cfg.getTokenPrefix().isEmpty())
                    ? token
                    : cfg.getTokenPrefix() + " " + token;
            headers.set(cfg.getTokenName(), value);
        }
        return restTemplate.exchange(url(path), HttpMethod.GET, new HttpEntity<>(headers), byte[].class);
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private String uuidSuffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
