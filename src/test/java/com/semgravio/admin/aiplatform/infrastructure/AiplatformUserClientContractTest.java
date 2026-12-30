package com.semgravio.admin.aiplatform.infrastructure;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingActionRecordResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingEntryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformLoginIdentifierResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUserDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUserSummaryResponse;
import com.cartisan.web.response.PageResponse;

/**
 * aiplatform 平台用户域读口的 wire 契约测试（父 spec #160 第 6 节「平台用户」，issue #162——
 * 对接平台最终契约 #745/#750/#751）。
 *
 * <p>契约事实（对照平台运行实例 swagger 与源码 {@code BackofficeAccountController} /
 * {@code BackofficeBillingController}）：</p>
 * <ul>
 *   <li>GET /api/backoffice/accounts：PageResponse（page 1-based、total JSON string）；行
 *       accountId/displayName/loginIdentifiers[]{provider,providerName,identifier}/language/
 *       createdAt/balance/projectCount（balance、projectCount 为 primitive long——JSON string）。</li>
 *   <li>GET /api/backoffice/accounts/{accountId}：清单字段＋activeProjectCount/archivedProjectCount；
 *       不存在或非数值 404 IDN_004（数字业务码 6004）原样透传。</li>
 *   <li>GET /api/backoffice/projects?ownerAccountId=：名下项目组合筛选。</li>
 *   <li>GET /api/backoffice/billing/entries?accountId=：流水清单行（source 仅入账行；amount 带符号；
 *       balanceAfter 可负；账户/项目名称软引用缺档 null）。</li>
 *   <li>GET /api/backoffice/billing/actions?accountId=：运营操作记录行（detail 原样 Map；
 *       金额/前后余额/源码调整三件 null 照实）。</li>
 * </ul>
 *
 * @since 0.1.0
 */
class AiplatformUserClientContractTest {

    private static final String ACCOUNT_ID = "1001";

    private static final String ACCOUNT_PAGE_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": {
                "items": [
                  {
                    "accountId": "1001",
                    "displayName": "文野",
                    "loginIdentifiers": [
                      {"provider": 2, "providerName": "邮箱", "identifier": "user@example.com"},
                      {"provider": 3, "providerName": "手机号", "identifier": "13800000000"}
                    ],
                    "language": "zh",
                    "createdAt": "2026-12-01T10:00:00",
                    "balance": "20000",
                    "projectCount": "2"
                  },
                  {
                    "accountId": "1002",
                    "displayName": "无池用户",
                    "loginIdentifiers": [],
                    "language": null,
                    "createdAt": "2026-12-02T11:30:00",
                    "balance": "0",
                    "projectCount": "0"
                  }
                ],
                "total": "2",
                "page": 1,
                "size": 20
              },
              "requestId": "req-u1",
              "errors": null
            }
            """;

    @Test
    void given_keywordAndPage_when_list_then_wireUrlCarriesKeywordEncodedAndPage1Based() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.userAppServiceWithStubTransport(
                ACCOUNT_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformUserSummaryResponse> page = appService.list("user@example.com", 1, 20);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/accounts?page=1&size=20&keyword=user%40example.com");
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(20);
        assertThat(page.items()).hasSize(2);
        AiplatformUserSummaryResponse first = page.items().get(0);
        assertThat(first.accountId()).isEqualTo("1001");
        assertThat(first.displayName()).isEqualTo("文野");
        assertThat(first.loginIdentifiers()).containsExactly(
                new AiplatformLoginIdentifierResponse(2, "邮箱", "user@example.com"),
                new AiplatformLoginIdentifierResponse(3, "手机号", "13800000000"));
        assertThat(first.language()).isEqualTo("zh");
        assertThat(first.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 1, 10, 0, 0));
        assertThat(first.balance()).isEqualTo(20000L);
        assertThat(first.projectCount()).isEqualTo(2L);
        AiplatformUserSummaryResponse second = page.items().get(1);
        assertThat(second.loginIdentifiers()).isEmpty();
        assertThat(second.language()).isNull();
        assertThat(second.balance()).isZero();
    }

    @Test
    void given_absentKeyword_when_list_then_keywordOmittedAndPagePassedThrough() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.userAppServiceWithStubTransport(
                ACCOUNT_PAGE_ENVELOPE, wireUrl);

        appService.list(null, 3, 50);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/accounts?page=3&size=50");
    }

    private static final String ACCOUNT_DETAIL_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": {
                "accountId": "1001",
                "displayName": "文野",
                "loginIdentifiers": [
                  {"provider": 1, "providerName": "OIDC", "identifier": "auth0|65f2c8a1"}
                ],
                "language": "zh",
                "createdAt": "2026-12-01T10:00:00",
                "balance": "-500",
                "projectCount": "3",
                "activeProjectCount": "2",
                "archivedProjectCount": "1"
              },
              "requestId": "req-u2",
              "errors": null
            }
            """;

    @Test
    void given_accountId_when_detail_then_urlAndDetailFieldsMapped() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.userAppServiceWithStubTransport(
                ACCOUNT_DETAIL_ENVELOPE, wireUrl);

        AiplatformUserDetailResponse detail = appService.detail(ACCOUNT_ID);

        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/accounts/1001");
        assertThat(detail.accountId()).isEqualTo("1001");
        assertThat(detail.displayName()).isEqualTo("文野");
        assertThat(detail.loginIdentifiers()).containsExactly(
                new AiplatformLoginIdentifierResponse(1, "OIDC", "auth0|65f2c8a1"));
        assertThat(detail.language()).isEqualTo("zh");
        assertThat(detail.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 1, 10, 0, 0));
        assertThat(detail.balance()).isEqualTo(-500L);
        assertThat(detail.projectCount()).isEqualTo(3L);
        assertThat(detail.activeProjectCount()).isEqualTo(2L);
        assertThat(detail.archivedProjectCount()).isEqualTo(1L);
    }

    /** 账号不存在/非数值：HTTP 404 + 信封 code=6004（IDN_004）。 */
    private static final String IDN_004_ERROR_ENVELOPE = """
            {
              "code": 6004,
              "message": "账号不存在",
              "data": null,
              "requestId": "req-u3",
              "errors": null
            }
            """;

    @Test
    void given_idn004ErrorEnvelope_when_detail_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.userAppServiceWithErrorTransport(
                404, IDN_004_ERROR_ENVELOPE, new String[1]);

        assertThatThrownBy(() -> appService.detail("not-a-number"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(6004);
                    assertThat(upstream.getMessage()).isEqualTo("账号不存在");
                });
    }

    private static final String USER_PROJECT_PAGE_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": {
                "items": [
                  {
                    "id": "3829492007654321",
                    "name": "英语学习助手",
                    "ownerAccountId": "1001",
                    "ownerKind": 1,
                    "ownerKindName": "账号",
                    "ownerDisplayName": "文野",
                    "type": 1,
                    "typeName": "官网",
                    "status": 1,
                    "statusName": "进行中",
                    "archived": false,
                    "createdAt": "2026-09-10T14:20:00",
                    "updatedAt": "2026-09-14T18:30:00",
                    "keepRunning": false,
                    "previewUrl": "http://10001.localhost/",
                    "containerStatus": 5,
                    "containerStatusName": "运行中"
                  }
                ],
                "total": "1",
                "page": 1,
                "size": 20
              },
              "requestId": "req-u4",
              "errors": null
            }
            """;

    @Test
    void given_accountId_when_listProjects_then_ownerAccountIdFilterOutboundAndRowsMapped() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.userAppServiceWithStubTransport(
                USER_PROJECT_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformProjectSummaryResponse> page = appService.listProjects(ACCOUNT_ID, 1, 20);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects?page=1&size=20&ownerAccountId=1001");
        assertThat(page.total()).isEqualTo(1L);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(20);
        AiplatformProjectSummaryResponse row = page.items().get(0);
        assertThat(row.id()).isEqualTo("3829492007654321");
        assertThat(row.name()).isEqualTo("英语学习助手");
        assertThat(row.ownerAccountId()).isEqualTo("1001");
        assertThat(row.ownerKind()).isEqualTo(1);
        assertThat(row.ownerDisplayName()).isEqualTo("文野");
        assertThat(row.status()).isEqualTo(1);
        assertThat(row.statusName()).isEqualTo("进行中");
        assertThat(row.keepRunning()).isFalse();
    }

    private static final String BILLING_ENTRY_PAGE_ENVELOPE = """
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
                    "source": 2,
                    "sourceName": "赠送",
                    "amount": "20000",
                    "balanceAfter": "20000",
                    "currency": "CNY",
                    "accountId": "1001",
                    "accountName": "文野",
                    "projectId": null,
                    "projectName": null,
                    "note": "演示赠送",
                    "operatorId": "7001",
                    "operatorName": "运营·账务",
                    "createdAt": "2026-12-01T10:00:00"
                  },
                  {
                    "entryId": "7202",
                    "poolId": "7101",
                    "kind": 2,
                    "kindName": "扣减",
                    "source": null,
                    "sourceName": null,
                    "amount": "-3000",
                    "balanceAfter": "17000",
                    "currency": "CNY",
                    "accountId": "1001",
                    "accountName": "文野",
                    "projectId": "100",
                    "projectName": "宠物店官网",
                    "note": null,
                    "operatorId": null,
                    "operatorName": null,
                    "createdAt": "2026-12-02T10:00:00"
                  }
                ],
                "total": "2",
                "page": 1,
                "size": 20
              },
              "requestId": "req-u5",
              "errors": null
            }
            """;

    @Test
    void given_accountId_when_listBillingEntries_then_accountFilterOutboundAndEntryRowsMapped() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.userAppServiceWithStubTransport(
                BILLING_ENTRY_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformBillingEntryResponse> page = appService.listBillingEntries(ACCOUNT_ID, 1, 20);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/billing/entries?page=1&size=20&accountId=1001");
        assertThat(page.total()).isEqualTo(2L);
        AiplatformBillingEntryResponse credit = page.items().get(0);
        assertThat(credit.entryId()).isEqualTo("7201");
        assertThat(credit.poolId()).isEqualTo("7101");
        assertThat(credit.kind()).isEqualTo(1);
        assertThat(credit.kindName()).isEqualTo("入账");
        assertThat(credit.source()).isEqualTo(2);
        assertThat(credit.sourceName()).isEqualTo("赠送");
        assertThat(credit.amount()).isEqualTo(20000L);
        assertThat(credit.balanceAfter()).isEqualTo(20000L);
        assertThat(credit.currency()).isEqualTo("CNY");
        assertThat(credit.accountId()).isEqualTo("1001");
        assertThat(credit.accountName()).isEqualTo("文野");
        assertThat(credit.projectId()).isNull();
        assertThat(credit.projectName()).isNull();
        assertThat(credit.note()).isEqualTo("演示赠送");
        assertThat(credit.operatorId()).isEqualTo("7001");
        assertThat(credit.operatorName()).isEqualTo("运营·账务");
        assertThat(credit.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 1, 10, 0, 0));

        AiplatformBillingEntryResponse debit = page.items().get(1);
        assertThat(debit.kind()).isEqualTo(2);
        assertThat(debit.source()).isNull();
        assertThat(debit.sourceName()).isNull();
        assertThat(debit.amount()).isEqualTo(-3000L);
        assertThat(debit.balanceAfter()).isEqualTo(17000L);
        assertThat(debit.projectId()).isEqualTo("100");
        assertThat(debit.projectName()).isEqualTo("宠物店官网");
        assertThat(debit.operatorId()).isNull();
    }

    private static final String BILLING_ACTION_PAGE_ENVELOPE = """
            {
              "code": 200,
              "message": "Success",
              "data": {
                "items": [
                  {
                    "id": "751101",
                    "actionType": 2,
                    "actionTypeName": "手动充值",
                    "accountId": "1001",
                    "accountName": "文野",
                    "projectId": null,
                    "projectName": null,
                    "poolId": "7101",
                    "amount": "500000",
                    "balanceBefore": "20000",
                    "balanceAfter": "520000",
                    "detail": {
                      "receivedAmount": 500000,
                      "receivedAt": "2026-11-15T09:30:00Z",
                      "evidence": "银行回单 HX20261115001"
                    },
                    "operatorId": "7001",
                    "operatorName": "运营·账务",
                    "createdAt": "2026-12-05T10:00:00"
                  },
                  {
                    "id": "751102",
                    "actionType": 1,
                    "actionTypeName": "赠送",
                    "accountId": "1001",
                    "accountName": "文野",
                    "projectId": null,
                    "projectName": null,
                    "poolId": "7101",
                    "amount": "2000",
                    "balanceBefore": "1000",
                    "balanceAfter": "3000",
                    "detail": null,
                    "operatorId": "7001",
                    "operatorName": "运营·账务",
                    "createdAt": "2026-12-06T10:00:00"
                  }
                ],
                "total": "2",
                "page": 1,
                "size": 20
              },
              "requestId": "req-u6",
              "errors": null
            }
            """;

    @Test
    void given_accountId_when_listBillingActions_then_accountFilterOutboundAndActionRowsMapped() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.userAppServiceWithStubTransport(
                BILLING_ACTION_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformBillingActionRecordResponse> page =
                appService.listBillingActions(ACCOUNT_ID, 1, 20);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/billing/actions?page=1&size=20&accountId=1001");
        assertThat(page.total()).isEqualTo(2L);
        AiplatformBillingActionRecordResponse topup = page.items().get(0);
        assertThat(topup.id()).isEqualTo("751101");
        assertThat(topup.actionType()).isEqualTo(2);
        assertThat(topup.actionTypeName()).isEqualTo("手动充值");
        assertThat(topup.accountId()).isEqualTo("1001");
        assertThat(topup.accountName()).isEqualTo("文野");
        assertThat(topup.projectId()).isNull();
        assertThat(topup.projectName()).isNull();
        assertThat(topup.poolId()).isEqualTo("7101");
        assertThat(topup.amount()).isEqualTo(500000L);
        assertThat(topup.balanceBefore()).isEqualTo(20000L);
        assertThat(topup.balanceAfter()).isEqualTo(520000L);
        // detail 原样 Map 透传（不解读内部键）
        assertThat(topup.detail()).isEqualTo(Map.of(
                "receivedAmount", 500000,
                "receivedAt", "2026-11-15T09:30:00Z",
                "evidence", "银行回单 HX20261115001"));
        assertThat(topup.operatorId()).isEqualTo("7001");
        assertThat(topup.operatorName()).isEqualTo("运营·账务");
        assertThat(topup.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 5, 10, 0, 0));

        AiplatformBillingActionRecordResponse grant = page.items().get(1);
        assertThat(grant.actionType()).isEqualTo(1);
        assertThat(grant.actionTypeName()).isEqualTo("赠送");
        assertThat(grant.detail()).isNull();
        assertThat(grant.amount()).isEqualTo(2000L);
    }

    @Test
    void given_nonNumericAccountId_when_detail_then_pathReturnedInErrorAsEncoded() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.userAppServiceWithErrorTransport(
                404, IDN_004_ERROR_ENVELOPE, wireUrl);

        assertThatThrownBy(() -> appService.detail("abc/def"))
                .isInstanceOf(AiplatformUpstreamException.class);
        // 路径参数经 URL 编码拼入路径（abc%2Fdef），不产生额外路径段
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/accounts/abc%2Fdef");
    }
}
