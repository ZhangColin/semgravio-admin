package com.semgravio.admin.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

import com.semgravio.admin.application.AdminUserManagementAppService;
import com.semgravio.admin.application.RoleManagementAppService;
import com.semgravio.admin.application.dto.command.AssignMenusCommand;
import com.semgravio.admin.application.dto.command.AssignPermissionsCommand;
import com.semgravio.admin.application.dto.command.AssignRolesCommand;
import com.semgravio.admin.application.dto.command.CreateAdminUserCommand;
import com.semgravio.admin.application.dto.command.CreateRoleCommand;
import com.semgravio.admin.domain.enums.AdminRoleStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.config.SaTokenConfig;

/**
 * AI 平台菜单树与权限底座种子（V34，issue #161 / 父 spec #160 第 3/4/5/9 节）的可见性与
 * 权限汇总集成断言。
 *
 * <p>为什么跑在独立 Flyway schema 上：常规测试库 {@code flyway.enabled=false} +
 * {@code ddl-auto=create}（空表、无种子），种子可见性在常规环境不可达；本类照
 * {@code RoleAssignmentFlywaySchemaIntegrationTest} 先例在独立 schema
 * {@code aiplatform_seed_flyway} 全量跑 Flyway 链（V1–V34）+ {@code ddl-auto=none}，
 * 复刻生产 schema 后以 HTTP 外部行为断言消费面事实：</p>
 * <ul>
 *   <li>超管 /menus/my：工作台行（无管理权限码即可见）、AI 平台目录下 5 个二级目录 +
 *       19 叶（业务运营 5 / 资金与成本 3 / 内容与知识 3 / 平台配置 5 / 观测与治理 3），
 *       退役三叶（230 指派配置 / 310 时段规则 / 320 飞轮三个数）不在树；其他四域菜单原样；</li>
 *   <li>非超管：角色配 19 叶种子（祖先补全出目录）+ 44 个已挂端点的新码（46 码体系中
 *       user:read / billing:read 待 #162/#163 挂端点后注册）→ 菜单与权限均汇总可见；</li>
 *   <li>五个模板角色（运营/财务/内容审核/配置管理员/只读）由 V34 幂等种入并绑定对应菜单叶
 *       与权限码；只读角色行为：登录可见 5 目录 + 19 叶、权限汇总为全部 21 个读码；</li>
 *   <li>禁用角色后菜单与权限贡献均剔除（既有汇总口径在新种子上不回归）。</li>
 * </ul>
 *
 * @since 0.1.0
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:postgresql://localhost:25432/semgravio_test?currentSchema=aiplatform_seed_flyway",
        "spring.flyway.enabled=true",
        "spring.flyway.schemas=aiplatform_seed_flyway",
        "spring.flyway.default-schema=aiplatform_seed_flyway",
        "spring.jpa.hibernate.ddl-auto=none"
})
class AiplatformMenuSeedVisibilityIntegrationTest {

    private static final String PASSWORD = "Test1234";

    /** V2 种子 SUPER_ADMIN 角色 id（code 唯一约束——超管用例挂种子角色而非新建）。 */
    private static final long SEEDED_SUPER_ADMIN_ROLE_ID = 1L;

    /** V34 新树 19 叶确定性 id（既有 17 叶 id 不变 + 新叶 380 用户/381 余额与流水）。 */
    private static final List<Long> AIPLATFORM_LEAF_IDS = List.of(
            160L, 170L, 180L, 190L, 200L, 210L, 220L, 240L, 260L, 270L,
            280L, 290L, 300L, 330L, 340L, 350L, 360L, 380L, 381L);

    private static final String AIPLATFORM_ROUTE = "aiplatform";

    /** 5 个二级目录 route_name → 其下叶子 route_name 顺序（spec #160 第 3 节）。 */
    private static final Map<String, List<String>> NEW_TREE = new LinkedHashMap<>();
    static {
        NEW_TREE.put("aiplatform_operation", List.of(
                "aiplatform_user", "aiplatform_project", "aiplatform_workspace",
                "aiplatform_order", "aiplatform_contract"));
        NEW_TREE.put("aiplatform_finance", List.of(
                "aiplatform_billing", "aiplatform_cost", "aiplatform_price_entry"));
        NEW_TREE.put("aiplatform_content", List.of(
                "aiplatform_material", "aiplatform_sediment_draft", "aiplatform_knowledge"));
        NEW_TREE.put("aiplatform_config", List.of(
                "aiplatform_provider_account", "aiplatform_model_config",
                "aiplatform_capability_config", "aiplatform_skill", "aiplatform_agent_config"));
        NEW_TREE.put("aiplatform_observability", List.of(
                "aiplatform_run_records", "aiplatform_safety_record", "aiplatform_resource"));
    }

    private static final List<String> ALL_NINETEEN_LEAF_ROUTES = NEW_TREE.values().stream()
            .flatMap(List::stream)
            .toList();

    /** 退役三叶 route_name（230 指派配置 / 310 时段规则 / 320 飞轮三个数）——不得回潮。 */
    private static final List<String> RETIRED_LEAF_ROUTES = List.of(
            "aiplatform_skill_assignment", "aiplatform_time_band_rule", "aiplatform_flywheel");

    /**
     * 46 个新权限码全量（spec #160 第 4 节：域级 read/write 两档 + 敏感动作独立码）。
     */
    private static final List<String> ALL_46_PERMISSIONS = List.of(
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

    /**
     * 已挂北向端点的 44 码（46 码体系中 user:read 与 billing:read 尚无端点注解——
     * PermissionScanner 未扫描注册，经 assignPermissions API 只能授这 44 码；两码在模板角色
     * 种子里已直接落库，待 #162 平台用户 / #163 余额与流水读口落地后由注解注册）。
     */
    private static final List<String> ENDPOINT_REGISTERED_44_PERMISSIONS = ALL_46_PERMISSIONS.stream()
            .filter(code -> !code.equals("admin:aiplatform:user:read")
                    && !code.equals("admin:aiplatform:billing:read"))
            .toList();

    private final AdminUserManagementAppService userAppService;
    private final RoleManagementAppService roleAppService;
    private final TestRestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final int port;
    private final DataSource dataSource;

    private String suffix;

    @Autowired
    AiplatformMenuSeedVisibilityIntegrationTest(
            AdminUserManagementAppService userAppService,
            RoleManagementAppService roleAppService,
            TestRestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${local.server.port}") int port,
            DataSource dataSource) {
        this.userAppService = userAppService;
        this.roleAppService = roleAppService;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.port = port;
        this.dataSource = dataSource;
    }

    @AfterAll
    void dropSchema() throws Exception {
        // 清理：删除本测试专用的独立 schema，不污染共享测试库（req7 先例）
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS aiplatform_seed_flyway CASCADE");
        }
    }

    @BeforeEach
    void setUp() {
        suffix = uuidSuffix();
    }

    @Test
    @DisplayName("超管：/menus/my 见工作台行 + AI 平台 5 目录 19 叶（有序、元数据齐、退役三叶不在树）；其他四域菜单原样")
    void given_superAdmin_when_my_then_newAiPlatformTreeAndWorkbenchVisible() {
        // 超管不新建 SUPER_ADMIN code（V2 已种 id=1、code 唯一）——新建运营挂种子超管角色
        String superUsername = "aiplatmenu" + suffix;
        Long superUserId = userAppService.create(
                new CreateAdminUserCommand(superUsername, PASSWORD, "超管", null, null, null));
        userAppService.assignRoles(superUserId, new AssignRolesCommand(List.of(SEEDED_SUPER_ADMIN_ROLE_ID)));

        JsonNode menus = myData(login(superUsername)).path("menus");

        // 工作台行：原首页（id=50）改名/改路由，登录即可见（无管理权限码），原 home 路由退役
        JsonNode workbench = findRootByRouteName(menus, "workbench");
        assertThat(workbench).as("工作台行（原首页 id=50）应在根层").isNotNull();
        assertThat(workbench.path("menuName").asText()).isEqualTo("工作台");
        assertThat(workbench.path("routePath").asText()).isEqualTo("/workbench");
        assertThat(workbench.path("component").asText()).isEqualTo("layout.base$view.workbench");
        assertThat(workbench.path("i18nKey").asText()).isEqualTo("route.workbench");
        assertThat(workbench.path("menuType").asInt()).isEqualTo(2);
        assertThat(workbench.path("status").asInt()).isEqualTo(1);
        assertThat(findRootByRouteName(menus, "home")).as("原 home 路由已退役").isNull();

        // 其他四域菜单原样（应用管理 / 支付管理 / 账号管理 / 系统管理 不动）
        assertThat(stringList(findRootByRouteName(menus, "app").path("children"), "routeName"))
                .containsExactly("app_list");
        assertThat(stringList(findRootByRouteName(menus, "payment").path("children"), "routeName"))
                .containsExactly("payment_stats", "payment_order", "payment_refund",
                        "payment_channel_log", "payment_operation");
        assertThat(stringList(findRootByRouteName(menus, "account").path("children"), "routeName"))
                .containsExactly("account_list");
        assertThat(stringList(findRootByRouteName(menus, "manage").path("children"), "routeName"))
                .containsExactly("manage_user", "manage_role", "manage_menu");

        // AI 平台目录（id=82）元数据原样：5 个二级目录（menuType=directory）有序
        JsonNode directory = findRootByRouteName(menus, AIPLATFORM_ROUTE);
        assertThat(directory).as("超管经 bypass 应见全树，AI 平台目录必须存在").isNotNull();
        assertThat(directory.path("menuType").asInt()).isEqualTo(1);
        assertThat(directory.path("routePath").asText()).isEqualTo("/aiplatform");
        assertThat(directory.path("component").asText()).isEqualTo("layout.base");
        assertThat(directory.path("i18nKey").asText()).isEqualTo("route.aiplatform");
        assertThat(directory.path("icon").asText()).isEqualTo("carbon:machine-learning-model");
        assertThat(directory.path("status").asInt()).isEqualTo(1);

        JsonNode directories = directory.path("children");
        assertThat(stringList(directories, "routeName"))
                .as("AI 平台目录下恰 5 个二级目录且按 sortOrder 排序")
                .containsExactly("aiplatform_operation", "aiplatform_finance", "aiplatform_content",
                        "aiplatform_config", "aiplatform_observability");

        List<String> seenLeaves = new ArrayList<>();
        for (JsonNode dir : directories) {
            String dirRoute = dir.path("routeName").asText();
            assertThat(dir.path("menuType").asInt()).as("二级目录 %s 应为 directory", dirRoute).isEqualTo(1);
            assertThat(dir.path("component").asText()).isEqualTo("layout.base");
            assertThat(dir.path("routePath").asText()).isEqualTo("/" + dirRoute.replace("_", "/"));
            assertThat(dir.path("i18nKey").asText()).isEqualTo("route." + dirRoute);
            assertThat(dir.path("icon").asText()).isNotBlank();
            assertThat(dir.path("status").asInt()).isEqualTo(1);

            JsonNode leaves = dir.path("children");
            assertThat(stringList(leaves, "routeName"))
                    .as("目录 %s 下叶子顺序（sortOrder）", dirRoute)
                    .containsExactlyElementsOf(NEW_TREE.get(dirRoute));
            for (JsonNode leaf : leaves) {
                seenLeaves.add(leaf.path("routeName").asText());
                assertThat(leaf.path("menuType").asInt()).isEqualTo(2);
                assertThat(leaf.path("routePath").asText()).startsWith("/aiplatform/");
                assertThat(leaf.path("component").asText()).startsWith("view.aiplatform_");
                assertThat(leaf.path("i18nKey").asText()).startsWith("route.aiplatform_");
                assertThat(leaf.path("icon").asText()).isNotBlank();
                assertThat(leaf.path("iconType").asInt()).isEqualTo(1);
                assertThat(leaf.path("status").asInt()).isEqualTo(1);
            }
        }
        assertThat(seenLeaves).as("全树恰 19 叶").hasSize(19).doesNotHaveDuplicates();
        assertThat(seenLeaves).doesNotContainAnyElementsOf(RETIRED_LEAF_ROUTES);

        // 既有叶 route_name/route_path/component/i18n_key 保持不变（仅改父级与排序）——点名复核
        JsonNode projectLeaf = findLeaf(directories, "aiplatform_project");
        assertThat(projectLeaf.path("id").asLong()).isEqualTo(170L);
        assertThat(projectLeaf.path("routePath").asText()).isEqualTo("/aiplatform/project");
        assertThat(projectLeaf.path("component").asText()).isEqualTo("view.aiplatform_project");
        assertThat(projectLeaf.path("i18nKey").asText()).isEqualTo("route.aiplatform_project");
        JsonNode providerLeaf = findLeaf(directories, "aiplatform_provider_account");
        assertThat(providerLeaf.path("id").asLong()).isEqualTo(270L);
        assertThat(providerLeaf.path("menuName").asText()).isEqualTo("供应商账号");
        assertThat(providerLeaf.path("icon").asText()).isEqualTo("carbon:gateway");

        // 新增两叶：用户(380) 与 余额与流水(381)
        JsonNode userLeaf = findLeaf(directories, "aiplatform_user");
        assertThat(userLeaf.path("id").asLong()).isEqualTo(380L);
        assertThat(userLeaf.path("menuName").asText()).isEqualTo("用户");
        assertThat(userLeaf.path("routePath").asText()).isEqualTo("/aiplatform/user");
        assertThat(userLeaf.path("component").asText()).isEqualTo("view.aiplatform_user");
        assertThat(userLeaf.path("i18nKey").asText()).isEqualTo("route.aiplatform_user");
        JsonNode billingLeaf = findLeaf(directories, "aiplatform_billing");
        assertThat(billingLeaf.path("id").asLong()).isEqualTo(381L);
        assertThat(billingLeaf.path("menuName").asText()).isEqualTo("余额与流水");
        assertThat(billingLeaf.path("routePath").asText()).isEqualTo("/aiplatform/billing");
        assertThat(billingLeaf.path("component").asText()).isEqualTo("view.aiplatform_billing");
        assertThat(billingLeaf.path("i18nKey").asText()).isEqualTo("route.aiplatform_billing");

        // 退役三叶不在库（id 230/310/320 已 DELETE、id 不复用）
        assertThat(countRows("SELECT COUNT(*) FROM sys_admin_menus WHERE id IN (230, 310, 320)")).isZero();
        assertThat(countRows("SELECT COUNT(*) FROM sys_admin_menus WHERE route_name IN "
                + "('aiplatform_skill_assignment','aiplatform_time_band_rule','aiplatform_flywheel')")).isZero();

        // 侧边栏位置：工作台 sort=1 最前；支付管理 < AI 平台 < 账号管理 锚定不变
        List<String> rootOrder = stringList(menus, "routeName");
        assertThat(rootOrder.get(0)).as("工作台 sort=1 应为首个根菜单").isEqualTo("workbench");
        assertThat(rootOrder.indexOf("payment")).isGreaterThanOrEqualTo(0);
        assertThat(rootOrder.indexOf(AIPLATFORM_ROUTE)).isGreaterThan(rootOrder.indexOf("payment"));
        assertThat(rootOrder.indexOf(AIPLATFORM_ROUTE)).isLessThan(rootOrder.indexOf("account"));
    }

    @Test
    @DisplayName("非超管：角色配 19 叶 + 已挂端点 44 新码 → 菜单与权限均汇总可见")
    void given_roleWithSeedMenusAndEndpointPermissions_when_my_then_treeVisibleAndPermissionsAggregated() {
        Long roleId = roleAppService.create(
                new CreateRoleCommand("AI平台运营_" + suffix, "AIPLAMENU_" + suffix,
                        "AI 平台十九叶菜单 + 已挂端点 44 新码", 88, null));
        // 只分配叶子 id——目录经祖先链补全出现（MenuTreeAssembler 既定行为在真种子上复证）
        roleAppService.assignMenus(roleId, new AssignMenusCommand(AIPLATFORM_LEAF_IDS));
        roleAppService.assignPermissions(roleId,
                new AssignPermissionsCommand(ENDPOINT_REGISTERED_44_PERMISSIONS));
        String username = "aiplatop" + suffix;
        Long userId = userAppService.create(
                new CreateAdminUserCommand(username, PASSWORD, "AI 平台运营", null, null, null));
        userAppService.assignRoles(userId, new AssignRolesCommand(List.of(roleId)));
        String token = login(username);

        assertThat(ALL_46_PERMISSIONS).hasSize(46);
        assertThat(ENDPOINT_REGISTERED_44_PERMISSIONS).hasSize(44);
        assertThat(AIPLATFORM_LEAF_IDS).hasSize(19);

        // 菜单：5 目录 + 19 叶（消费面下发即运营登录可见）
        JsonNode directory = findRootByRouteName(myData(token).path("menus"), AIPLATFORM_ROUTE);
        assertThat(directory).as("分配 19 叶后目录应经祖先补全出现").isNotNull();
        JsonNode directories = directory.path("children");
        assertThat(stringList(directories, "routeName"))
                .containsExactlyElementsOf(NEW_TREE.keySet());
        for (JsonNode dir : directories) {
            String dirRoute = dir.path("routeName").asText();
            assertThat(stringList(dir.path("children"), "routeName"))
                    .containsExactlyElementsOf(NEW_TREE.get(dirRoute));
        }

        // 权限汇总：/auth/current permissions = 已挂端点的 44 新码全集
        JsonNode current = okData(getWithToken("/api/admin/auth/current", token));
        assertThat(plainStringList(current.path("permissions")))
                .containsExactlyInAnyOrderElementsOf(ENDPOINT_REGISTERED_44_PERMISSIONS);
    }

    @Test
    @DisplayName("五个模板角色：V34 幂等种入并绑定对应菜单叶与权限码（五角色并集 = 41 码；5 敏感码不在模板内）")
    void given_flywayV34_when_queryTemplateRoles_thenBindingsMatchSpec() throws Exception {
        Map<String, TemplateRole> expected = new LinkedHashMap<>();
        expected.put("AIPLATFORM_OPERATION", new TemplateRole(101L, "运营",
                List.of(50L, 380L, 170L, 180L, 160L, 260L, 210L, 290L, 330L, 340L, 360L),
                List.of("user:read", "project:read", "project:write", "workspace:read",
                        "workspace:write", "order:read", "order:write", "contract:read",
                        "contract:write", "production:read", "production:write", "material:read",
                        "material:write", "sediment-draft:read", "sediment-draft:write",
                        "payment:read", "knowledge:read", "run-records:read", "safety-record:read")));
        expected.put("AIPLATFORM_FINANCE", new TemplateRole(102L, "财务",
                List.of(50L, 380L, 170L, 160L, 260L, 381L, 190L, 200L),
                List.of("billing:read", "billing:grant", "billing:manual-topup", "billing:adjust",
                        "billing:deduction-source", "billing:param", "cost:read",
                        "price-entry:read", "price-entry:write", "payment:read", "payment:write",
                        "payment:verify", "contract:read", "order:read", "project:read", "user:read")));
        expected.put("AIPLATFORM_CONTENT_AUDIT", new TemplateRole(103L, "内容审核",
                List.of(50L, 210L, 290L, 330L),
                List.of("material:read", "material:write", "sediment-draft:read",
                        "sediment-draft:write", "knowledge:read")));
        expected.put("AIPLATFORM_CONFIG_ADMIN", new TemplateRole(104L, "配置管理员",
                List.of(50L, 200L, 270L, 280L, 350L, 220L, 240L),
                List.of("provider-account:read", "provider-account:write", "model-config:read",
                        "model-config:write", "capability-config:read", "capability-config:write",
                        "skill:read", "skill:write", "agent-config:read", "agent-config:write",
                        "price-entry:read", "price-entry:write")));
        List<Long> readonlyMenus = new ArrayList<>();
        readonlyMenus.add(50L);
        readonlyMenus.addAll(AIPLATFORM_LEAF_IDS);
        expected.put("AIPLATFORM_READONLY", new TemplateRole(105L, "只读",
                readonlyMenus,
                ALL_46_PERMISSIONS.stream().filter(c -> c.endsWith(":read"))
                        .map(c -> c.substring("admin:aiplatform:".length())).toList()));

        Set<String> unionCodes = new java.util.TreeSet<>();
        for (Map.Entry<String, TemplateRole> entry : expected.entrySet()) {
            String code = entry.getKey();
            TemplateRole role = entry.getValue();
            try (Connection connection = dataSource.getConnection();
                 Statement st = connection.createStatement()) {
                try (ResultSet rs = st.executeQuery(
                        "SELECT id, name, status FROM sys_admin_roles WHERE code = '" + code + "'")) {
                    assertThat(rs.next()).as("模板角色 %s 应已种入", code).isTrue();
                    assertThat(rs.getLong("id")).as("确定性角色 id").isEqualTo(role.id());
                    assertThat(rs.getString("name")).isEqualTo(role.name());
                    assertThat(rs.getInt("status")).as("模板角色应启用").isEqualTo(1);
                    assertThat(rs.next()).as("角色 code 唯一").isFalse();
                }
                List<Long> menuIds = new ArrayList<>();
                try (ResultSet rs = st.executeQuery(
                        "SELECT menu_id FROM sys_admin_role_menus WHERE role_id = " + role.id()
                                + " ORDER BY menu_id")) {
                    while (rs.next()) {
                        menuIds.add(rs.getLong(1));
                    }
                }
                assertThat(menuIds).as("%s 菜单叶绑定", code)
                        .containsExactlyInAnyOrderElementsOf(role.menuIds());
                List<String> permCodes = new ArrayList<>();
                try (ResultSet rs = st.executeQuery(
                        "SELECT permission_code, permission_name FROM sys_admin_role_permissions "
                                + "WHERE role_id = " + role.id() + " ORDER BY permission_code")) {
                    while (rs.next()) {
                        assertThat(rs.getString(2)).as("permission_name 非空").isNotBlank();
                        permCodes.add(rs.getString(1).substring("admin:aiplatform:".length()));
                    }
                }
                assertThat(permCodes).as("%s 权限码绑定", code)
                        .containsExactlyInAnyOrderElementsOf(role.codes());
                unionCodes.addAll(permCodes);
            }
        }
        // 五模板角色权限码并集 = 46 码体系中的 41 码；5 个敏感动作码不在模板内（spec #160 第 5 节
        // 模板清单字面未授：项目/沙箱回收、合同撤回/作废、资源清扫——留给自定义角色/超管）
        List<String> templateUnion = ALL_46_PERMISSIONS.stream()
                .map(c -> c.substring("admin:aiplatform:".length()))
                .filter(c -> !List.of("project:reclaim", "workspace:reclaim", "contract:withdraw",
                        "contract:void", "resource:sweep").contains(c))
                .toList();
        assertThat(templateUnion).as("46 码 − 5 个敏感独立码 = 41").hasSize(41);
        assertThat(unionCodes).as("五模板并集应覆盖 41 码（敏感动作码不在模板内）")
                .containsExactlyInAnyOrderElementsOf(templateUnion);
    }

    @Test
    @DisplayName("只读模板角色行为：登录后 /menus/my 见 5 目录 19 叶，/auth/current 权限 = 21 个读码")
    void given_readonlyTemplateRole_when_my_then_menusAndReadPermissionsAggregated() {
        String username = "aiplatrdo" + suffix;
        Long userId = userAppService.create(
                new CreateAdminUserCommand(username, PASSWORD, "AI 平台只读", null, null, null));
        userAppService.assignRoles(userId, new AssignRolesCommand(List.of(105L)));
        String token = login(username);

        JsonNode menus = myData(token).path("menus");
        assertThat(findRootByRouteName(menus, "workbench"))
                .as("模板角色绑定工作台行——运营登录即可见（无管理权限码）").isNotNull();
        JsonNode directory = findRootByRouteName(menus, AIPLATFORM_ROUTE);
        assertThat(directory).as("只读模板角色应见 AI 平台目录（祖先补全）").isNotNull();
        JsonNode directories = directory.path("children");
        assertThat(stringList(directories, "routeName")).containsExactlyElementsOf(NEW_TREE.keySet());
        int leafCount = 0;
        for (JsonNode dir : directories) {
            String dirRoute = dir.path("routeName").asText();
            assertThat(stringList(dir.path("children"), "routeName"))
                    .containsExactlyElementsOf(NEW_TREE.get(dirRoute));
            leafCount += dir.path("children").size();
        }
        assertThat(leafCount).isEqualTo(19);

        List<String> readCodes = ALL_46_PERMISSIONS.stream().filter(c -> c.endsWith(":read")).toList();
        assertThat(readCodes).hasSize(21);
        JsonNode current = okData(getWithToken("/api/admin/auth/current", token));
        assertThat(plainStringList(current.path("permissions")))
                .containsExactlyInAnyOrderElementsOf(readCodes);
    }

    @Test
    @DisplayName("禁用角色后：AI 平台菜单与权限贡献均剔除（既有汇总口径在新种子上不回归）")
    void given_roleDisabled_when_my_then_aiplatformContributionExcluded() {
        Long roleId = roleAppService.create(
                new CreateRoleCommand("AI平台临时_" + suffix, "AIPLATMP_" + suffix,
                        "AI 平台临时角色（将被禁用）", 89, null));
        roleAppService.assignMenus(roleId, new AssignMenusCommand(AIPLATFORM_LEAF_IDS));
        roleAppService.assignPermissions(roleId,
                new AssignPermissionsCommand(List.of("admin:aiplatform:order:read")));
        String username = "aiplattmp" + suffix;
        Long userId = userAppService.create(
                new CreateAdminUserCommand(username, PASSWORD, "临时运营", null, null, null));
        userAppService.assignRoles(userId, new AssignRolesCommand(List.of(roleId)));
        String token = login(username);

        // 基线：禁用前菜单与权限均在（否则「剔除」断言无区分度）
        assertThat(findRootByRouteName(myData(token).path("menus"), AIPLATFORM_ROUTE)).isNotNull();
        assertThat(plainStringList(okData(getWithToken("/api/admin/auth/current", token)).path("permissions")))
                .containsExactly("admin:aiplatform:order:read");

        roleAppService.updateStatus(roleId, AdminRoleStatus.DISABLED);

        // 禁用角色在任何汇总聚合中视为不存在：菜单与权限双双剔除（CONTEXT.md「RBAC」决策①）
        assertThat(findRootByRouteName(myData(token).path("menus"), AIPLATFORM_ROUTE)).isNull();
        assertThat(plainStringList(okData(getWithToken("/api/admin/auth/current", token)).path("permissions")))
                .isEmpty();
    }

    // ========== 辅助记录 ==========

    private record TemplateRole(long id, String name, List<Long> menuIds, List<String> codes) {
    }

    private long countRows(String sql) {
        try (Connection connection = dataSource.getConnection();
             Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        } catch (Exception e) {
            throw new AssertionError("SQL 查询失败：" + sql, e);
        }
    }

    /** 在 5 目录下按 routeName 定位叶子节点。 */
    private static JsonNode findLeaf(JsonNode directories, String routeName) {
        for (JsonNode dir : directories) {
            for (JsonNode leaf : dir.path("children")) {
                if (routeName.equals(leaf.path("routeName").asText())) {
                    return leaf;
                }
            }
        }
        throw new AssertionError("未找到叶子 " + routeName);
    }

    /** 在根层数组中按 routeName 定位节点（找不到返回 null——供「存在/剔除」两侧断言共用）。 */
    private static JsonNode findRootByRouteName(JsonNode menus, String routeName) {
        for (JsonNode node : menus) {
            if (routeName.equals(node.path("routeName").asText())) {
                return node;
            }
        }
        return null;
    }

    private List<String> stringList(JsonNode arrayNode, String field) {
        List<String> out = new ArrayList<>();
        arrayNode.forEach(node -> out.add(node.path(field).asText()));
        return out;
    }

    /** 扁平字符串数组（如 /auth/current 的 permissions）收集为 List。 */
    private List<String> plainStringList(JsonNode arrayNode) {
        List<String> out = new ArrayList<>();
        arrayNode.forEach(node -> out.add(node.asText()));
        return out;
    }

    // ========== HTTP / JSON 辅助（同 MyMenusNavigationIntegrationTest 先例） ==========

    private JsonNode myData(String token) {
        return okData(getWithToken("/api/admin/menus/my", token));
    }

    private JsonNode okData(ResponseEntity<String> response) {
        assertThat(response.getStatusCode()).as("请求应 200：%s", response.getBody()).isEqualTo(HttpStatus.OK);
        try {
            return objectMapper.readTree(response.getBody()).path("data");
        } catch (Exception e) {
            throw new AssertionError("解析响应失败：" + response.getBody(), e);
        }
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
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            SaTokenConfig cfg = SaManager.getConfig();
            String value = (cfg.getTokenPrefix() == null || cfg.getTokenPrefix().isEmpty())
                    ? token
                    : cfg.getTokenPrefix() + " " + token;
            headers.set(cfg.getTokenName(), value);
        }
        return restTemplate.exchange(url(path), HttpMethod.GET, new HttpEntity<>(headers), String.class);
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private String uuidSuffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
