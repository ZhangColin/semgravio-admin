package com.semgravio.admin.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestMapping;

import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformAgentConfigController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformAgentToolController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformBillingController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformContractController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformCostController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformFlywheelController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformKnowledgeController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformRunRecordController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformCapabilityConfigController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformSafetyRecordController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformMaterialController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformProviderAccountController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformModelConfigCandidateController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformModelConfigController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformOrderController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformPaymentController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformProductionController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformPriceEntryController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformProjectController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformSedimentDraftController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformResourceController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformTimeBandRuleController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformSkillController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformUserController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformWorkbenchController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformWorkspaceController;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.security.annotation.RequirePermission;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * aiplatform BFF 北向全量冒烟复核（issue #161 权限底座重建后基线）：两条腿。
 * <ul>
 *   <li><b>swagger 全量可见</b>：拉 {@code /v3/api-docs}（springdoc 真实输出），与反射扫描
 *       二十六个 controller 的映射注解派生的期望集<b>精确相等</b>（前缀
 *       {@code /api/admin/aiplatform} 下既不缺端点也不多端点，方法逐一路径一致）。</li>
 *   <li><b>权限注解与权限码清单一致</b>：每个北向映射方法恰一个 {@code @RequirePermission}
 *       （唯一例外：工作台总览登录即可访问、无管理权限码——只挂 {@code @RequireAuth}）；
 *       distinct 权限码集合 == 46 个已挂端点的新码（spec #160 第 4 节全量）。</li>
 * </ul>
 *
 * <p>issue #161 收口：旧 {@code PUT /agent-tools/{toolName}} 与
 * {@code GET /accounts/{externalId}}（含整个账号档案 controller）随平台删除，端点
 * 131→129、controller 25→24；全部北向端点改挂 46 码新体系（域级 read/write 两档 +
 * 敏感动作独立码）。issue #162 平台用户落地：新增 AiplatformUserController（5 读口 +
 * 3 用户路径动账写口）、删除旧混合写口 {@code /billing/grant|manual-topups|adjustments}
 * （3 端点），端点 129→134、controller 24→25，user:read 注册（已挂端点码 44→45）。
 * issue #163 余额与流水落地：BillingController 增余额池/流水/操作记录/计费参数/项目资金
 * 五读口与项目扣减源新路径写口、删除旧扣减源混合路径（净 +5 端点），端点 134→139，
 * billing:read 注册（已挂端点码 45→46）。issue #164 项目与沙箱读面增强：新增项目「保持
 * 运行」操作记录读口（+1 端点），端点 139→140；issue #165 读面字段与筛选增强不增端点。
 * issue #168 付款面读口：新增待核验付款节点清单（+1 端点）与付款计划详情顶层项目/归属人
 * 六字段，端点 140→141。issue #166 工作台待办聚合：新增 AiplatformWorkbenchController
 * （{@code GET /api/admin/aiplatform/workbench/overview}，登录即可访问、无管理权限码），
 * 端点 141→142、controller 25→26、46 码不变（权限门控端点仍 141、登录即可 1）。</p>
 *
 * <p>纯反射部分不依赖种子/登录；swagger 部分走 {@code RANDOM_PORT} 真实 MVC（api-docs 不在
 * 认证拦截范围）。运行期 RBAC 三态（无码 403、未登录 401、超管 bypass）由
 * {@code AiplatformRbacEnforcementIntegrationTest} 钉住。</p>
 *
 * @since 0.1.0
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AiplatformNorthboundSmokeIntegrationTest {

    /**
     * 26 controller × 路径×方法去重后 = 142 端点（141 ＋ 工作台总览读口，issue #166）；
     * 其中 141 个挂 @RequirePermission（46 码体系全量）、1 个登录即可（工作台总览只挂 @RequireAuth）。
     */
    private static final int EXPECTED_ENDPOINT_COUNT = 142;
    private static final int EXPECTED_PERMISSION_ANNOTATED_ENDPOINT_COUNT = 141;
    private static final int EXPECTED_LOGIN_ONLY_ENDPOINT_COUNT = 1;

    private static final String ROUTE_PREFIX = "/api/admin/aiplatform";

    private static final List<Class<?>> CONTROLLERS = List.of(
            AiplatformOrderController.class,
            AiplatformProjectController.class,
            AiplatformWorkspaceController.class,
            AiplatformCostController.class,
            AiplatformPriceEntryController.class,
            AiplatformMaterialController.class,
            AiplatformSkillController.class,
            AiplatformAgentConfigController.class,
            AiplatformAgentToolController.class,
            AiplatformContractController.class,
            AiplatformPaymentController.class,
            AiplatformProductionController.class,
            AiplatformProviderAccountController.class,
            AiplatformModelConfigController.class,
            AiplatformModelConfigCandidateController.class,
            AiplatformSedimentDraftController.class,
            AiplatformResourceController.class,
            AiplatformTimeBandRuleController.class,
            AiplatformBillingController.class,
            AiplatformFlywheelController.class,
            AiplatformKnowledgeController.class,
            AiplatformRunRecordController.class,
            AiplatformCapabilityConfigController.class,
            AiplatformSafetyRecordController.class,
            AiplatformUserController.class,
            AiplatformWorkbenchController.class);

    /**
     * 已挂北向端点的 46 个新码（spec #160 第 4 节全量，issue #163 billing:read 挂端点后
     * 注册齐）。域级 read/write 两档 + 敏感动作独立码（project:reclaim / workspace:reclaim /
     * contract:withdraw / contract:void / payment:verify / billing:grant|manual-topup|adjust|
     * deduction-source|param / resource:sweep）。
     */
    private static final Set<String> EXPECTED_PERMISSION_CODES = Set.of(
            "admin:aiplatform:user:read",
            "admin:aiplatform:project:read",
            "admin:aiplatform:project:write",
            "admin:aiplatform:project:reclaim",
            "admin:aiplatform:workspace:read",
            "admin:aiplatform:workspace:write",
            "admin:aiplatform:workspace:reclaim",
            "admin:aiplatform:order:read",
            "admin:aiplatform:order:write",
            "admin:aiplatform:contract:read",
            "admin:aiplatform:contract:write",
            "admin:aiplatform:contract:withdraw",
            "admin:aiplatform:contract:void",
            "admin:aiplatform:payment:read",
            "admin:aiplatform:payment:write",
            "admin:aiplatform:payment:verify",
            "admin:aiplatform:production:read",
            "admin:aiplatform:production:write",
            "admin:aiplatform:billing:read",
            "admin:aiplatform:billing:grant",
            "admin:aiplatform:billing:manual-topup",
            "admin:aiplatform:billing:adjust",
            "admin:aiplatform:billing:deduction-source",
            "admin:aiplatform:billing:param",
            "admin:aiplatform:cost:read",
            "admin:aiplatform:price-entry:read",
            "admin:aiplatform:price-entry:write",
            "admin:aiplatform:material:read",
            "admin:aiplatform:material:write",
            "admin:aiplatform:sediment-draft:read",
            "admin:aiplatform:sediment-draft:write",
            "admin:aiplatform:knowledge:read",
            "admin:aiplatform:provider-account:read",
            "admin:aiplatform:provider-account:write",
            "admin:aiplatform:model-config:read",
            "admin:aiplatform:model-config:write",
            "admin:aiplatform:capability-config:read",
            "admin:aiplatform:capability-config:write",
            "admin:aiplatform:skill:read",
            "admin:aiplatform:skill:write",
            "admin:aiplatform:agent-config:read",
            "admin:aiplatform:agent-config:write",
            "admin:aiplatform:run-records:read",
            "admin:aiplatform:safety-record:read",
            "admin:aiplatform:resource:read",
            "admin:aiplatform:resource:sweep");

    private final TestRestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final int port;

    @Autowired
    AiplatformNorthboundSmokeIntegrationTest(
            TestRestTemplate restTemplate, ObjectMapper objectMapper, @Value("${local.server.port}") int port) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.port = port;
    }

    @Test
    @DisplayName("swagger 冒烟：/v3/api-docs 中 aiplatform 142 端点全量可见（与 controller 映射精确相等），旧路径不在场")
    void given_openApiDocs_when_fetch_then_all142AiplatformEndpointsVisible() throws Exception {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "http://localhost:" + port + "/v3/api-docs", String.class);
        assertThat(response.getStatusCode()).as("api-docs 应可匿名拉取：%s", response.getBody())
                .isEqualTo(HttpStatus.OK);

        Map<String, Set<String>> expected = deriveFromControllers();
        int endpointPairCount = expected.values().stream().mapToInt(Set::size).sum();
        assertThat(endpointPairCount)
                .as("二十六 controller 映射（路径×方法）对应为 142 端点（141 ＋ 工作台总览读口）")
                .isEqualTo(EXPECTED_ENDPOINT_COUNT);

        JsonNode paths = objectMapper.readTree(response.getBody()).path("paths");
        assertThat(paths.isObject()).as("api-docs 应含 paths 对象：%s", response.getBody()).isTrue();

        // 前缀下精确相等：既不缺端点（全量可见）、也不多端点（无意外暴露）
        Set<String> actualAiplatformPaths = new TreeSet<>();
        paths.fieldNames().forEachRemaining(path -> {
            if (path.startsWith(ROUTE_PREFIX)) {
                actualAiplatformPaths.add(path);
            }
        });
        assertThat(actualAiplatformPaths)
                .as("api-docs 的 aiplatform 路径集应与 controller 映射精确相等")
                .isEqualTo(expected.keySet());

        // 已删除旧路径不得残留（无兼容期、无别名）
        assertThat(actualAiplatformPaths).doesNotContain(
                ROUTE_PREFIX + "/agent-tools/{toolName}",
                ROUTE_PREFIX + "/accounts/{externalId}",
                ROUTE_PREFIX + "/billing/grant",
                ROUTE_PREFIX + "/billing/manual-topups",
                ROUTE_PREFIX + "/billing/adjustments",
                ROUTE_PREFIX + "/billing/projects/{projectId}/deduction-source",
                ROUTE_PREFIX + "/model-providers",
                ROUTE_PREFIX + "/model-providers/{providerKey}",
                ROUTE_PREFIX + "/model-providers/{providerKey}/remote-models",
                ROUTE_PREFIX + "/model-providers/{providerKey}/traces");
        // 带槽位的工具面写口仍在场
        assertThat(actualAiplatformPaths).contains(ROUTE_PREFIX + "/agent-tools/{slot}/{toolName}");
        // 平台用户八端点在场（#162）
        assertThat(actualAiplatformPaths).contains(
                ROUTE_PREFIX + "/users",
                ROUTE_PREFIX + "/users/{accountId}",
                ROUTE_PREFIX + "/users/{accountId}/projects",
                ROUTE_PREFIX + "/users/{accountId}/billing/entries",
                ROUTE_PREFIX + "/users/{accountId}/billing/actions",
                ROUTE_PREFIX + "/users/{accountId}/billing/grant",
                ROUTE_PREFIX + "/users/{accountId}/billing/manual-topups",
                ROUTE_PREFIX + "/users/{accountId}/billing/adjustments");
        // 余额与流水读口与项目扣减源新路径写口在场（#163）
        assertThat(actualAiplatformPaths).contains(
                ROUTE_PREFIX + "/billing/pools",
                ROUTE_PREFIX + "/billing/entries",
                ROUTE_PREFIX + "/billing/actions",
                ROUTE_PREFIX + "/billing/params",
                ROUTE_PREFIX + "/billing/params/{paramKey}",
                ROUTE_PREFIX + "/projects/{projectId}/billing",
                ROUTE_PREFIX + "/projects/{projectId}/billing/deduction-source");
        // 项目保持运行操作记录读口在场（#164）
        assertThat(actualAiplatformPaths).contains(
                ROUTE_PREFIX + "/projects/{id}/keep-running-actions");
        // 待核验付款节点清单读口在场（#168）
        assertThat(actualAiplatformPaths).contains(ROUTE_PREFIX + "/payment-nodes/pending");
        // 工作台待办聚合总览读口在场（#166）
        assertThat(actualAiplatformPaths).contains(ROUTE_PREFIX + "/workbench/overview");
        assertThat(new TreeSet<>(expected.keySet())).contains(ROUTE_PREFIX + "/workbench/overview");

        // 逐路径断言 HTTP 方法一致（get/post/put/delete 逐一路径对齐）
        for (Map.Entry<String, Set<String>> entry : expected.entrySet()) {
            Set<String> actualMethods = new TreeSet<>();
            paths.path(entry.getKey()).fieldNames().forEachRemaining(actualMethods::add);
            assertThat(actualMethods)
                    .as("路径 %s 的 HTTP 方法应与 controller 映射一致", entry.getKey())
                    .isEqualTo(entry.getValue());
        }
    }

    @Test
    @DisplayName("权限注解复核：除工作台总览（登录即可、无权限码）外每映射方法恰一码、46 码清单精确一致（46 码体系全量）；旧码不再注册")
    void given_aiplatformControllers_when_scanPermissionAnnotations_then_codesMatchSpecList() {
        Set<String> codes = new TreeSet<>();
        int annotatedEndpointCount = 0;
        int loginOnlyEndpointCount = 0;

        for (Class<?> controller : CONTROLLERS) {
            for (Method method : controller.getDeclaredMethods()) {
                if (AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class) == null) {
                    continue; // 非映射方法（辅助/私有方法不挂注解）
                }
                RequirePermission[] annotations = method.getAnnotationsByType(RequirePermission.class);
                if (controller == AiplatformWorkbenchController.class && method.getName().equals("overview")) {
                    // 工作台总览＝登录即可访问、无新权限码（spec #160 第 6 节）：零 @RequirePermission、
                    // 必挂 @RequireAuth（未登录 401 由拦截器挡；块过滤由控制器按读码自算）
                    assertThat(annotations)
                            .as("工作台总览不得挂管理权限码（登录即可访问）")
                            .isEmpty();
                    assertThat(AnnotatedElementUtils.findMergedAnnotation(method, RequireAuth.class))
                            .as("工作台总览必须挂 @RequireAuth（未登录 401）")
                            .isNotNull();
                    loginOnlyEndpointCount++;
                    continue;
                }
                assertThat(annotations)
                        .as("%s#%s 是北向映射方法，必须恰挂一个 @RequirePermission（无裸奔端点）",
                                controller.getSimpleName(), method.getName())
                        .hasSize(1);
                codes.add(annotations[0].value());
                annotatedEndpointCount++;
            }
        }

        assertThat(annotatedEndpointCount)
                .as("带权限注解的端点计数应为 141（142 端点减工作台总览登录即可 1 个）")
                .isEqualTo(EXPECTED_PERMISSION_ANNOTATED_ENDPOINT_COUNT);
        assertThat(loginOnlyEndpointCount)
                .as("登录即可端点计数应为 1（工作台总览）")
                .isEqualTo(EXPECTED_LOGIN_ONLY_ENDPOINT_COUNT);
        assertThat(annotatedEndpointCount + loginOnlyEndpointCount)
                .as("带权限注解＋登录即可合计＝全量端点计数 142（与 swagger 冒烟映射计数同一事实源）")
                .isEqualTo(EXPECTED_ENDPOINT_COUNT);
        assertThat(codes)
                .as("distinct 权限码集合应与 46 个已挂端点新码清单精确一致（46 码体系全量）")
                .isEqualTo(EXPECTED_PERMISSION_CODES);

        // 显式点名（spec #160 第 4 节）：payment / production 两域（2026-12-30 补回）
        assertThat(codes).contains(
                "admin:aiplatform:payment:read",
                "admin:aiplatform:payment:write",
                "admin:aiplatform:payment:verify",
                "admin:aiplatform:production:read",
                "admin:aiplatform:production:write");
        // 显式点名：敏感动作独立码
        assertThat(codes).contains(
                "admin:aiplatform:project:reclaim",
                "admin:aiplatform:workspace:reclaim",
                "admin:aiplatform:contract:withdraw",
                "admin:aiplatform:contract:void",
                "admin:aiplatform:billing:grant",
                "admin:aiplatform:billing:manual-topup",
                "admin:aiplatform:billing:adjust",
                "admin:aiplatform:billing:deduction-source",
                "admin:aiplatform:billing:param",
                "admin:aiplatform:resource:sweep");
        // 域级 write 合并码
        assertThat(codes).contains(
                "admin:aiplatform:project:write",
                "admin:aiplatform:workspace:write",
                "admin:aiplatform:order:write",
                "admin:aiplatform:contract:write",
                "admin:aiplatform:price-entry:write",
                "admin:aiplatform:material:write",
                "admin:aiplatform:sediment-draft:write",
                "admin:aiplatform:provider-account:write",
                "admin:aiplatform:model-config:write",
                "admin:aiplatform:capability-config:write",
                "admin:aiplatform:skill:write",
                "admin:aiplatform:agent-config:write");
        // billing:read 随 #163 余额与流水五读口注册；user:read 已在 #162 注册
        assertThat(codes).contains("admin:aiplatform:user:read", "admin:aiplatform:billing:read");
        // 旧 87 码不再注册（退场集合点名）
        assertThat(codes).doesNotContain(
                "admin:aiplatform:account:read",
                "admin:aiplatform:agent-tool:read",
                "admin:aiplatform:agent-tool:toggle",
                "admin:aiplatform:agent-config:update",
                "admin:aiplatform:order:quote",
                "admin:aiplatform:order:scope",
                "admin:aiplatform:order:cancel",
                "admin:aiplatform:order:retry-archive",
                "admin:aiplatform:workspace:wake",
                "admin:aiplatform:workspace:hibernate",
                "admin:aiplatform:workspace:rebuild",
                "admin:aiplatform:workspace:seal",
                "admin:aiplatform:price-entry:reprice",
                "admin:aiplatform:price-entry:deactivate",
                "admin:aiplatform:material:disable",
                "admin:aiplatform:material:enable",
                "admin:aiplatform:material:delete",
                "admin:aiplatform:skill:install",
                "admin:aiplatform:skill:disable",
                "admin:aiplatform:skill:enable",
                "admin:aiplatform:skill:uninstall",
                "admin:aiplatform:skill:assign",
                "admin:aiplatform:skill:update",
                "admin:aiplatform:contract:create",
                "admin:aiplatform:contract:advance",
                "admin:aiplatform:contract:fail",
                "admin:aiplatform:contract:sign",
                "admin:aiplatform:contract:record",
                "admin:aiplatform:payment:update-plan",
                "admin:aiplatform:payment:reject",
                "admin:aiplatform:production:update",
                "admin:aiplatform:production:advance",
                "admin:aiplatform:production:supplement",
                "admin:aiplatform:provider-account:create",
                "admin:aiplatform:provider-account:update",
                "admin:aiplatform:provider-account:delete",
                "admin:aiplatform:provider-account:balance-refresh",
                "admin:aiplatform:provider-account:balance-alert-settings",
                "admin:aiplatform:provider-account:balance-threshold",
                "admin:aiplatform:model-config:create",
                "admin:aiplatform:model-config:update",
                "admin:aiplatform:model-config:delete",
                "admin:aiplatform:candidate:create",
                "admin:aiplatform:candidate:update",
                "admin:aiplatform:candidate:delete",
                "admin:aiplatform:capability-config:create",
                "admin:aiplatform:capability-config:update",
                "admin:aiplatform:capability-config:delete",
                "admin:aiplatform:sediment-draft:activate",
                "admin:aiplatform:sediment-draft:reject",
                "admin:aiplatform:sediment-draft:relabel",
                "admin:aiplatform:project:keep-running",
                "admin:aiplatform:time-band-rule:read",
                "admin:aiplatform:time-band-rule:open",
                "admin:aiplatform:time-band-rule:rewindow",
                "admin:aiplatform:time-band-rule:deactivate",
                "admin:aiplatform:flywheel:read",
                "admin:aiplatform:model-provider:read",
                "admin:aiplatform:model-tier:read",
                "admin:aiplatform:skill-draft:read");
    }

    /**
     * 反射扫描二十六个 controller 的映射注解，派生「路径 → HTTP 方法集」期望集
     * （类级 + 方法级 {@code @RequestMapping} 合并；路径取首个值——本包约定每方法单路径）。
     */
    private static Map<String, Set<String>> deriveFromControllers() {
        Map<String, Set<String>> out = new TreeMap<>();
        for (Class<?> controller : CONTROLLERS) {
            RequestMapping classMapping =
                    AnnotatedElementUtils.findMergedAnnotation(controller, RequestMapping.class);
            String prefix = classMapping == null || classMapping.path().length == 0
                    ? ""
                    : classMapping.path()[0];
            for (Method method : controller.getDeclaredMethods()) {
                RequestMapping mapping =
                        AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
                if (mapping == null) {
                    continue;
                }
                String path = prefix + (mapping.path().length == 0 ? "" : mapping.path()[0]);
                Set<String> methods = out.computeIfAbsent(path, key -> new TreeSet<>());
                for (RequestMethod requestMethod : mapping.method()) {
                    methods.add(requestMethod.name().toLowerCase());
                }
            }
        }
        return out;
    }
}
