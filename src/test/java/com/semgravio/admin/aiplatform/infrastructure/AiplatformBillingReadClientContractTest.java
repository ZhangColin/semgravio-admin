package com.semgravio.admin.aiplatform.infrastructure;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingActionRecordResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingEntryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingParamResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingPoolResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectBillingResponse;
import com.cartisan.web.response.PageResponse;

/**
 * aiplatform 余额与流水域读口的 wire 契约测试（父 spec #160 第 6 节「余额与流水」，issue #163；
 * 出站对齐平台最终契约 #750/#751——余额池/流水/操作记录/计费参数/项目余额与扣减源只读）。
 *
 * <p>五读口全 {@code GET}，路径逐字镜像 provider {@code /api/backoffice/**}：</p>
 * <ul>
 *   <li>{@code GET /api/backoffice/billing/pools}：kind（Integer code 1=账户池 2=项目池）、keyword
 *       可选，分页 PageResponse；行带账户/项目名称、可为负余额、币种。</li>
 *   <li>{@code GET /api/backoffice/billing/entries}：poolId/accountId/projectId/kind（1=入账 2=扣减
 *       3=调整）可组合筛选，分页 PageResponse；入账来源仅入账行、金额带符号、balanceAfter 可负。</li>
 *   <li>{@code GET /api/backoffice/billing/actions}：actionType（1=赠送 2=手动充值 3=余额调整
 *       4=扣减源调整）/accountId/projectId 可组合筛选，分页 PageResponse；detail 原样 Map。</li>
 *   <li>{@code GET /api/backoffice/billing/params}：不分页全量裸数组（paramKey 升序），paramValue
 *       BigDecimal、updatedAt LocalDateTime。</li>
 *   <li>{@code GET /api/backoffice/projects/{projectId}/billing}：项目余额池可 null、扣减源与
 *       定格账户、选定/翻转时间（Instant）、paid；项目不存在或畸形 id 404 PRJ_001 原样透传。</li>
 * </ul>
 *
 * <p>本测试不 mock {@code AiplatformClient}，经 {@link AiplatformWireTestSupport} 仅替换 HTTP 传输，
 * 真实 Jackson 反序列化与 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformBillingReadClientContractTest {

    private static final String POOL_PAGE_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": {
                "items": [
                  {
                    "poolId": "7101",
                    "kind": 1,
                    "kindName": "账户池",
                    "accountId": "1001",
                    "accountName": "文野",
                    "projectId": null,
                    "projectName": null,
                    "balance": "-1200",
                    "currency": "CNY"
                  },
                  {
                    "poolId": "7103",
                    "kind": 2,
                    "kindName": "项目池",
                    "accountId": null,
                    "accountName": null,
                    "projectId": "100",
                    "projectName": "宠物店官网",
                    "balance": "4000",
                    "currency": "CNY"
                  }
                ],
                "total": "2",
                "page": 1,
                "size": 20
              },
              "requestId": "req-bp1",
              "errors": null
            }
            """;

    @Test
    void given_kindAndKeyword_when_listPools_then_queryParamsOutboundAndRowsMapped() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.billingReadAppServiceWithStubTransport(
                POOL_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformBillingPoolResponse> page =
                appService.listPools(1, "wenye", 1, 20);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/billing/pools?page=1&size=20&kind=1&keyword=wenye");
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(20);
        AiplatformBillingPoolResponse accountPool = page.items().get(0);
        assertThat(accountPool.poolId()).isEqualTo("7101");
        assertThat(accountPool.kind()).isEqualTo(1);
        assertThat(accountPool.kindName()).isEqualTo("账户池");
        assertThat(accountPool.accountId()).isEqualTo("1001");
        assertThat(accountPool.accountName()).isEqualTo("文野");
        assertThat(accountPool.projectId()).isNull();
        assertThat(accountPool.projectName()).isNull();
        assertThat(accountPool.balance()).isEqualTo(-1200L);
        assertThat(accountPool.currency()).isEqualTo("CNY");
        AiplatformBillingPoolResponse projectPool = page.items().get(1);
        assertThat(projectPool.kind()).isEqualTo(2);
        assertThat(projectPool.kindName()).isEqualTo("项目池");
        assertThat(projectPool.accountId()).isNull();
        assertThat(projectPool.projectId()).isEqualTo("100");
        assertThat(projectPool.projectName()).isEqualTo("宠物店官网");
        assertThat(projectPool.balance()).isEqualTo(4000L);
    }

    @Test
    void given_noFilters_when_listPools_then_nullLimbsOmittedFromQuery() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.billingReadAppServiceWithStubTransport(
                POOL_PAGE_ENVELOPE, wireUrl);

        appService.listPools(null, null, 2, 10);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/billing/pools?page=2&size=10");
    }

    private static final String ENTRY_PAGE_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": {
                "items": [
                  {
                    "entryId": "7201",
                    "poolId": "7101",
                    "kind": 1,
                    "kindName": "入账",
                    "source": 3,
                    "sourceName": "手动充值",
                    "amount": "500000",
                    "balanceAfter": "500000",
                    "currency": "CNY",
                    "accountId": "1001",
                    "accountName": "文野",
                    "projectId": null,
                    "projectName": null,
                    "note": "对公转账手动充值",
                    "operatorId": "7001",
                    "operatorName": "运营·账务",
                    "createdAt": "2026-12-05T10:00:00"
                  },
                  {
                    "entryId": "7202",
                    "poolId": "7101",
                    "kind": 2,
                    "kindName": "扣减",
                    "source": null,
                    "sourceName": null,
                    "amount": "-3000",
                    "balanceAfter": "497000",
                    "currency": "CNY",
                    "accountId": "1001",
                    "accountName": "文野",
                    "projectId": "100",
                    "projectName": "宠物店官网",
                    "note": null,
                    "operatorId": null,
                    "operatorName": null,
                    "createdAt": "2026-12-06T10:00:00"
                  }
                ],
                "total": "2",
                "page": 2,
                "size": 10
              },
              "requestId": "req-bp2",
              "errors": null
            }
            """;

    @Test
    void given_allFilters_when_listBillingEntries_then_queryParamsOutboundAndRowsMapped() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.billingReadAppServiceWithStubTransport(
                ENTRY_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformBillingEntryResponse> page =
                appService.listEntries("7101", "1001", "100", 2, 2, 10);

        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/billing/entries"
                + "?page=2&size=10&poolId=7101&accountId=1001&projectId=100&kind=2");
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.size()).isEqualTo(10);
        AiplatformBillingEntryResponse credit = page.items().get(0);
        assertThat(credit.entryId()).isEqualTo("7201");
        assertThat(credit.kind()).isEqualTo(1);
        assertThat(credit.kindName()).isEqualTo("入账");
        assertThat(credit.source()).isEqualTo(3);
        assertThat(credit.sourceName()).isEqualTo("手动充值");
        assertThat(credit.amount()).isEqualTo(500000L);
        assertThat(credit.balanceAfter()).isEqualTo(500000L);
        assertThat(credit.accountName()).isEqualTo("文野");
        assertThat(credit.projectId()).isNull();
        assertThat(credit.note()).isEqualTo("对公转账手动充值");
        assertThat(credit.operatorId()).isEqualTo("7001");
        assertThat(credit.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 5, 10, 0, 0));
        AiplatformBillingEntryResponse debit = page.items().get(1);
        assertThat(debit.kind()).isEqualTo(2);
        assertThat(debit.source()).isNull();
        assertThat(debit.sourceName()).isNull();
        assertThat(debit.amount()).isEqualTo(-3000L);
        assertThat(debit.balanceAfter()).isEqualTo(497000L);
        assertThat(debit.projectId()).isEqualTo("100");
        assertThat(debit.projectName()).isEqualTo("宠物店官网");
        assertThat(debit.operatorId()).isNull();
    }

    @Test
    void given_noFilters_when_listBillingEntries_then_nullLimbsOmittedFromQuery() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.billingReadAppServiceWithStubTransport(
                ENTRY_PAGE_ENVELOPE, wireUrl);

        appService.listEntries(null, null, null, null, 1, 20);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/billing/entries?page=1&size=20");
    }

    private static final String ACTION_PAGE_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": {
                "items": [
                  {
                    "id": "751101",
                    "actionType": 4,
                    "actionTypeName": "扣减源调整",
                    "accountId": null,
                    "accountName": null,
                    "projectId": "100",
                    "projectName": "宠物店官网",
                    "poolId": null,
                    "amount": null,
                    "balanceBefore": null,
                    "balanceAfter": null,
                    "detail": {
                      "oldSource": 1,
                      "oldSourceName": "账户余额",
                      "oldAccountId": "1001",
                      "newSource": 2,
                      "newSourceName": "项目余额",
                      "newAccountId": null
                    },
                    "operatorId": "7001",
                    "operatorName": "运营·账务",
                    "createdAt": "2026-12-05T10:00:00"
                  }
                ],
                "total": "1",
                "page": 1,
                "size": 20
              },
              "requestId": "req-bp3",
              "errors": null
            }
            """;

    @Test
    void given_filters_when_listBillingActions_then_queryParamsOutboundAndDetailRaw() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.billingReadAppServiceWithStubTransport(
                ACTION_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformBillingActionRecordResponse> page =
                appService.listActions(4, "1001", "100", 1, 20);

        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/billing/actions"
                + "?page=1&size=20&actionType=4&accountId=1001&projectId=100");
        assertThat(page.total()).isEqualTo(1L);
        AiplatformBillingActionRecordResponse row = page.items().get(0);
        assertThat(row.id()).isEqualTo("751101");
        assertThat(row.actionType()).isEqualTo(4);
        assertThat(row.actionTypeName()).isEqualTo("扣减源调整");
        assertThat(row.accountId()).isNull();
        assertThat(row.projectId()).isEqualTo("100");
        assertThat(row.projectName()).isEqualTo("宠物店官网");
        assertThat(row.poolId()).isNull();
        assertThat(row.amount()).isNull();
        assertThat(row.balanceBefore()).isNull();
        assertThat(row.balanceAfter()).isNull();
        assertThat(row.detail()).containsEntry("oldSource", 1)
                .containsEntry("newSource", 2)
                .containsEntry("newSourceName", "项目余额");
        assertThat(row.operatorId()).isEqualTo("7001");
        assertThat(row.operatorName()).isEqualTo("运营·账务");
        assertThat(row.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 5, 10, 0, 0));
    }

    @Test
    void given_noFilters_when_listBillingActions_then_nullLimbsOmittedFromQuery() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.billingReadAppServiceWithStubTransport(
                ACTION_PAGE_ENVELOPE, wireUrl);

        appService.listActions(null, null, null, 1, 20);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/billing/actions?page=1&size=20");
    }

    private static final String PARAM_LIST_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": [
                {
                  "paramKey": "conversion_rate",
                  "paramValue": 1.2500000000,
                  "operatorId": "7001",
                  "operatorName": "运营·账务",
                  "updatedAt": "2026-12-05T10:00:00"
                },
                {
                  "paramKey": "min_topup_fen",
                  "paramValue": 100,
                  "operatorId": null,
                  "operatorName": null,
                  "updatedAt": "2026-12-01T09:00:00"
                }
              ],
              "requestId": "req-bp4",
              "errors": null
            }
            """;

    @Test
    void given_paramListEnvelope_when_listParams_then_rawArrayBoundInOrder() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.billingReadAppServiceWithStubTransport(
                PARAM_LIST_ENVELOPE, wireUrl);

        var params = appService.listParams();

        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/billing/params");
        assertThat(params).hasSize(2);
        AiplatformBillingParamResponse rate = params.get(0);
        assertThat(rate.paramKey()).isEqualTo("conversion_rate");
        assertThat(rate.paramValue()).isEqualByComparingTo(new BigDecimal("1.25"));
        assertThat(rate.operatorId()).isEqualTo("7001");
        assertThat(rate.operatorName()).isEqualTo("运营·账务");
        assertThat(rate.updatedAt()).isEqualTo(LocalDateTime.of(2026, 12, 5, 10, 0, 0));
        AiplatformBillingParamResponse min = params.get(1);
        assertThat(min.paramKey()).isEqualTo("min_topup_fen");
        assertThat(min.paramValue()).isEqualByComparingTo(new BigDecimal("100"));
        assertThat(min.operatorId()).isNull();
        assertThat(min.operatorName()).isNull();
    }

    private static final String PROJECT_BILLING_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": {
                "projectId": "100",
                "pool": {
                  "poolId": "7103",
                  "balance": "4000",
                  "currency": "CNY"
                },
                "deductionSource": 1,
                "deductionSourceName": "账户余额",
                "sourceAccountId": "1001",
                "sourceAccountName": "文野",
                "sourceSelectedAt": "2026-12-02T10:00:00Z",
                "flippedAt": "2026-12-03T09:00:00Z",
                "paid": true
              },
              "requestId": "req-bp5",
              "errors": null
            }
            """;

    @Test
    void given_projectBillingEnvelope_when_getProjectBilling_then_urlAndFieldsMapped() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.billingReadAppServiceWithStubTransport(
                PROJECT_BILLING_ENVELOPE, wireUrl);

        AiplatformProjectBillingResponse billing = appService.projectBilling("100");

        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/projects/100/billing");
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
    void given_projectNeverPooledEnvelope_when_getProjectBilling_then_nullLimbsPreserved() {
        String[] wireUrl = new String[1];
        String envelope = """
                {
                  "code": 200,
                  "message": "Success",
                  "data": {
                    "projectId": "101",
                    "pool": null,
                    "deductionSource": null,
                    "deductionSourceName": null,
                    "sourceAccountId": null,
                    "sourceAccountName": null,
                    "sourceSelectedAt": null,
                    "flippedAt": null,
                    "paid": false
                  },
                  "requestId": "req-bp6",
                  "errors": null
                }
                """;
        var appService = AiplatformWireTestSupport.billingReadAppServiceWithStubTransport(envelope, wireUrl);

        AiplatformProjectBillingResponse billing = appService.projectBilling("101");

        assertThat(billing.pool()).isNull();
        assertThat(billing.deductionSource()).isNull();
        assertThat(billing.sourceAccountId()).isNull();
        assertThat(billing.sourceSelectedAt()).isNull();
        assertThat(billing.flippedAt()).isNull();
        assertThat(billing.paid()).isFalse();
    }

    @Test
    void given_prj001ErrorEnvelope_when_getProjectBilling_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        String errorEnvelope = """
                {
                  "code": 4001,
                  "message": "项目不存在",
                  "data": null,
                  "requestId": "req-bp7",
                  "errors": null
                }
                """;
        var appService = AiplatformWireTestSupport.billingReadAppServiceWithErrorTransport(
                404, errorEnvelope, wireUrl);

        assertThatThrownBy(() -> appService.projectBilling("not-a-number"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4001);
                    assertThat(upstream.getMessage()).isEqualTo("项目不存在");
                });
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/not-a-number/billing");
    }
}
