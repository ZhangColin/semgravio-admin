package com.semgravio.admin.aiplatform.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.semgravio.admin.aiplatform.application.AiplatformWorkbenchAppService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 工作台待办聚合出站 wire 契约测试（父 spec #160 第 6 节「工作台」，issue #166）。
 *
 * <p>工作台无新平台接口——本测试不 mock {@code AiplatformClient}，经
 * {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP 传输（真实
 * {@code TypeReference} 反序列化 + 真实七域 AppService 映射 + 真实工作台聚合）：钉死六类块
 * 组合所用的七条平台出站 URL（含页大小 5、status=1、keepRunning=true&containerStatus=2、
 * status=1,2,3 等筛选逐字出站）、真实信封反序列化后的聚合计数与预览行，以及单来源返回错误
 * 信封时工作台降级保留信封原值（httpStatus/code/message）且其余来源照常。</p>
 *
 * @since 0.1.0
 */
class AiplatformWorkbenchClientContractTest {

    /** 平台 GET /api/backoffice/payment-nodes/pending 真实成功信封（两行：账号单＋访客单）。 */
    private static final String PAYMENT_PENDING_ENVELOPE = """
            {
              "code": 200,
              "message": "success",
              "data": {
                "items": [
                  {
                    "orderId": "3829492001234567",
                    "projectId": "3829409001234567",
                    "projectName": "宠物店官网",
                    "ownerAccountId": "1001",
                    "ownerDisplayName": "文野",
                    "ownerKind": 1,
                    "ownerKindName": "账号",
                    "contractNo": "SG-l5eq8m2k7c",
                    "nodeId": "3829496001000004",
                    "nodeName": "尾款结算一",
                    "amount": "585000",
                    "settledAmount": "0",
                    "remainingAmount": "585000",
                    "voucherCount": 2,
                    "submittedAt": "2026-10-16T15:10:00"
                  },
                  {
                    "orderId": "3829492001234999",
                    "projectId": "3829409001234999",
                    "projectName": null,
                    "ownerAccountId": null,
                    "ownerDisplayName": null,
                    "ownerKind": 2,
                    "ownerKindName": "访客",
                    "contractNo": "SG-l590hd3t5y",
                    "nodeId": "3829496001000009",
                    "nodeName": "首期开工款",
                    "amount": "1920000",
                    "settledAmount": "0",
                    "remainingAmount": "1920000",
                    "voucherCount": 1,
                    "submittedAt": "2026-10-17T09:00:00"
                  }
                ],
                "total": "2",
                "page": 1,
                "size": 5
              },
              "requestId": "req-wb1a2b",
              "errors": null
            }
            """;

    /** 平台 GET /api/backoffice/sediment-drafts 真实成功信封（status=1 待办视角一行在途）。 */
    private static final String SEDIMENT_DRAFTS_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [
                  {
                    "id": "3853000001111111",
                    "kind": "CASE",
                    "title": "排课冲突处理案例",
                    "summary": "两名教师同时段占用同一教室的冲突调解流程",
                    "slot": "refinement",
                    "projectId": "3829409001234567",
                    "projectName": "校园排课系统",
                    "runId": "run-7c31ab",
                    "sourceProjectName": "校园排课系统",
                    "sourceVersionNo": 3,
                    "sourceCommitHash": "a3f9c1d7e5b2",
                    "sourceSentence": "两位老师同时段排课时要能提示冲突并给出调课建议",
                    "scanVerdict": "SAFE",
                    "status": 1,
                    "statusName": "在途",
                    "createdAt": "2026-11-10T09:15:30"
                  }
                ],
                "total": "2",
                "page": 1,
                "size": 5
              },
              "requestId": "req-wb2c3d",
              "errors": null
            }
            """;

    /** 平台 GET /api/backoffice/provider-accounts/balance-alerts 真实成功信封（一账号低于阈值）。 */
    private static final String BALANCE_ALERTS_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "recipientEmail": "ops@example.com",
                "alerts": [
                  {
                    "providerKey": "deepseek",
                    "balanceAmount": 42.5,
                    "balanceCurrency": "CNY",
                    "balanceThreshold": 100.0,
                    "low": true,
                    "red": false,
                    "checkedAt": "2026-12-14T09:00:00"
                  }
                ]
              },
              "requestId": "req-wb3e4f",
              "errors": null
            }
            """;

    /** 平台 GET /api/backoffice/resources/overview 真实成功信封（无主 1＋1、失联 2 → 合计 4）。 */
    private static final String RESOURCE_OVERVIEW_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "host": {
                  "path": "/var/lib/docker",
                  "totalBytes": "494384795648",
                  "usableBytes": "301989888000",
                  "usedBytes": "192394907648"
                },
                "docker": {
                  "imageCount": "12",
                  "imageSizeBytes": "4442639553",
                  "containerCount": "8",
                  "containerSizeBytes": "2147483648",
                  "volumeCount": "9",
                  "volumeSizeBytes": "12884901888",
                  "buildCacheCount": "20",
                  "buildCacheSizeBytes": "3221225472"
                },
                "orphans": {
                  "containerCount": "1",
                  "volumeCount": "1"
                },
                "lostWorkspaceCount": "2",
                "sampledAt": "2026-11-13T10:30:00",
                "lastSweep": null
              },
              "requestId": "req-wb4g5h",
              "errors": null
            }
            """;

    /** 平台 GET /api/backoffice/projects 真实成功信封（keepRunning 启动中一行；total=7）。 */
    private static final String PROJECT_PAGE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [
                  {
                    "id": "3829409001234567",
                    "name": "宠物店官网",
                    "ownerAccountId": "1001",
                    "ownerKind": 1,
                    "ownerKindName": "账号",
                    "ownerDisplayName": "文野",
                    "type": 1,
                    "typeName": "官网",
                    "status": 1,
                    "statusName": "进行中",
                    "archived": false,
                    "createdAt": "2026-10-01T09:00:00",
                    "updatedAt": "2026-10-02T09:00:00",
                    "keepRunning": true,
                    "previewUrl": null,
                    "containerStatus": 2,
                    "containerStatusName": "启动中"
                  }
                ],
                "total": "7",
                "page": 1,
                "size": 5
              },
              "requestId": "req-wb5i6j",
              "errors": null
            }
            """;

    /** 平台 GET /api/backoffice/contracts 真实成功信封（处理中合同一行；total=6）。 */
    private static final String CONTRACT_PAGE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [
                  {
                    "id": "3829493001111111",
                    "contractNo": "SG-l590hd3t5y",
                    "orderId": "3829492001234567",
                    "projectId": "3829409001234567",
                    "projectName": "宠物店官网",
                    "status": 2,
                    "statusName": "待核对与签署",
                    "version": 1,
                    "amount": "3900000",
                    "currency": "CNY",
                    "createdAt": "2026-10-12T11:00:00"
                  }
                ],
                "total": "6",
                "page": 1,
                "size": 5
              },
              "requestId": "req-wb6k7l",
              "errors": null
            }
            """;

    /** 平台 GET /api/backoffice/orders 真实成功信封（处理中订单一行；total=42）。 */
    private static final String ORDER_PAGE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [
                  {
                    "id": "3829492001234567",
                    "projectId": "3829409001234567",
                    "projectName": "宠物店官网",
                    "ownerAccountId": "1001",
                    "ownerKind": 1,
                    "ownerKindName": "账号",
                    "ownerDisplayName": "文野",
                    "status": 2,
                    "statusName": "已报价",
                    "deliverableType": 2,
                    "deliverableTypeName": "系统",
                    "amount": "1999000",
                    "currency": "CNY",
                    "createdAt": "2026-09-10T14:20:00",
                    "quotedAt": "2026-09-11T09:00:00"
                  }
                ],
                "total": "42",
                "page": 1,
                "size": 5
              },
              "requestId": "req-wb7m8n",
              "errors": null
            }
            """;

    private static Map<String, String> successEnvelopesByPath() {
        return Map.of(
                "/payment-nodes/pending", PAYMENT_PENDING_ENVELOPE,
                "/sediment-drafts?", SEDIMENT_DRAFTS_ENVELOPE,
                "/provider-accounts/balance-alerts", BALANCE_ALERTS_ENVELOPE,
                "/resources/overview", RESOURCE_OVERVIEW_ENVELOPE,
                "/projects?", PROJECT_PAGE_ENVELOPE,
                "/contracts?", CONTRACT_PAGE_ENVELOPE,
                "/orders?", ORDER_PAGE_ENVELOPE);
    }

    @Test
    @DisplayName("全读码聚合：七条平台出站 URL 逐字对齐（含 1-based 分页与各域筛选），真实信封反序列化后计数与预览正确")
    void given_allReadPermissions_when_overview_then_sevenPlatformUrlsMirroredAndEnvelopesAggregated() {
        List<String> urls = new ArrayList<>();
        AiplatformWorkbenchAppService appService =
                AiplatformWireTestSupport.workbenchAppServiceWithStubTransport(successEnvelopesByPath(), urls);

        var overview = appService.overview(AiplatformWorkbenchAppService.ALL_SOURCE_READ_PERMISSIONS);

        // 七条出站 URL 逐字镜像平台契约（顺序＝六类块固定聚合顺序：付款→标注→告警→资源→项目→合同→订单）
        assertThat(urls).containsExactly(
                "http://stub-aiplatform/api/backoffice/payment-nodes/pending?page=1&size=5",
                "http://stub-aiplatform/api/backoffice/sediment-drafts?page=1&size=5&status=1",
                "http://stub-aiplatform/api/backoffice/provider-accounts/balance-alerts",
                "http://stub-aiplatform/api/backoffice/resources/overview",
                "http://stub-aiplatform/api/backoffice/projects?page=1&size=5&keepRunning=true&containerStatus=2",
                "http://stub-aiplatform/api/backoffice/contracts?page=1&size=5&status=1%2C2%2C3",
                "http://stub-aiplatform/api/backoffice/orders?page=1&size=5&status=1%2C2%2C3");

        // 真实信封 → 聚合计数与预览行
        assertThat(overview.pendingPaymentVouchers().count()).isEqualTo(2L);
        assertThat(overview.pendingPaymentVouchers().items()).hasSize(2);
        assertThat(overview.pendingPaymentVouchers().items().get(0).orderId()).isEqualTo("3829492001234567");
        assertThat(overview.pendingPaymentVouchers().items().get(1).ownerKindName()).isEqualTo("访客");
        assertThat(overview.pendingPaymentVouchers().degraded()).isFalse();

        assertThat(overview.pendingSedimentDrafts().count()).isEqualTo(2L);
        assertThat(overview.pendingSedimentDrafts().items().get(0).title()).isEqualTo("排课冲突处理案例");

        assertThat(overview.providerBalanceAlerts().count()).isEqualTo(1L);
        assertThat(overview.providerBalanceAlerts().items().get(0).providerKey()).isEqualTo("deepseek");
        assertThat(overview.providerBalanceAlerts().items().get(0).balanceAmount()).isEqualByComparingTo("42.5");

        assertThat(overview.resourceAnomalies().count()).isEqualTo(4L);
        assertThat(overview.resourceAnomalies().orphanContainerCount()).isEqualTo(1L);
        assertThat(overview.resourceAnomalies().orphanVolumeCount()).isEqualTo(1L);
        assertThat(overview.resourceAnomalies().lostWorkspaceCount()).isEqualTo(2L);
        assertThat(overview.resourceAnomalies().items()).hasSize(3);

        assertThat(overview.keepRunningStartingProjects().count()).isEqualTo(7L);
        assertThat(overview.keepRunningStartingProjects().items().get(0).name()).isEqualTo("宠物店官网");
        assertThat(overview.keepRunningStartingProjects().items().get(0).containerStatus()).isEqualTo(2);

        var inProgress = overview.inProgressContractsOrders();
        assertThat(inProgress.degraded()).isFalse();
        assertThat(inProgress.count()).isEqualTo(48L);
        assertThat(inProgress.contracts().count()).isEqualTo(6L);
        assertThat(inProgress.contracts().items().get(0).contractNo()).isEqualTo("SG-l590hd3t5y");
        assertThat(inProgress.orders().count()).isEqualTo(42L);
        assertThat(inProgress.orders().items().get(0).ownerDisplayName()).isEqualTo("文野");
    }

    @Test
    @DisplayName("单来源返回平台错误信封：工作台降级保留信封原值（httpStatus/code/message）且其余六条来源照常聚合")
    void given_paymentSourceReturnsErrorEnvelope_when_overview_then_degradedEnvelopeFromRealWirePassedThrough() {
        List<String> urls = new ArrayList<>();
        AiplatformWorkbenchAppService appService = AiplatformWireTestSupport.workbenchAppServiceWithStubTransport(
                successEnvelopesByPath(), "/payment-nodes/pending", 500,
                "{\"code\":1002,\"message\":\"WSP_002 平台环境异常\",\"data\":null,"
                        + "\"requestId\":\"req-wb-err\",\"errors\":null}", urls);

        var overview = appService.overview(AiplatformWorkbenchAppService.ALL_SOURCE_READ_PERMISSIONS);

        // 真实 OpenApiClientException → AiplatformUpstreamException → 工作台降级：错误信封原样
        var payment = overview.pendingPaymentVouchers();
        assertThat(payment.degraded()).isTrue();
        assertThat(payment.count()).isNull();
        assertThat(payment.items()).isNull();
        assertThat(payment.error().httpStatus()).isEqualTo(500);
        assertThat(payment.error().code()).isEqualTo(1002);
        assertThat(payment.error().message()).isEqualTo("WSP_002 平台环境异常");

        // 其余来源照常出站与聚合（七条 URL 全部尝试，未因首块降级中断）
        assertThat(urls).hasSize(7);
        assertThat(overview.pendingSedimentDrafts().degraded()).isFalse();
        assertThat(overview.pendingSedimentDrafts().count()).isEqualTo(2L);
        assertThat(overview.resourceAnomalies().count()).isEqualTo(4L);
        assertThat(overview.keepRunningStartingProjects().count()).isEqualTo(7L);
        assertThat(overview.inProgressContractsOrders().degraded()).isFalse();
        assertThat(overview.inProgressContractsOrders().count()).isEqualTo(48L);
    }
}
