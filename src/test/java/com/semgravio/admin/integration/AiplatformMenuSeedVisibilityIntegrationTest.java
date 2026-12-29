package com.semgravio.admin.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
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
 * AI 平台菜单种子（V15 六域＋V17/V18/V19 技能线三叶＋V20 草稿审核叶〔V28 随 #140 退役 DELETE〕
 * ＋V22 合同管理叶＋V23 模型供应商/模型档位两叶＋V24 数据标注叶＋V25 资源面叶＋V26 时段规则叶
 * ＋V27 叶 280 改名为模型配置＋档位四码改名＋V28 删叶 250 与 skill-draft 三码绑定行
 * ＋V29 飞轮三个数/知识观测两叶）可见性与
 * 权限汇总集成断言
 * （issue #72 T10 六域收口、#80/#82/#84 技能线 T1/T3/T5 逐叶种入、#86 七域收口、#92 草稿审核叶
 * 〔#140 退役〕、#104 合同管理叶——spec #102 A 批 A1、#110 模型供应商/模型档位两叶——spec #101
 * B 批 B1、#111 档位四码随票生效——spec #101 B 批 B2、#124 数据标注叶——aiplatform #464 采集层
 * 人审口、#138 模型配置域改名——#137 阶段 1：V27 UPDATE 叶 280 与 model-tier→model-config 四码、
 * #140 退场包——#137 阶段 3：V28 DELETE 叶 250＋skill-draft:read/promote/reject 三码存量绑定行、
 * #145 飞轮/知识观测两叶——#137 阶段 8：V29 种叶 320/330＋flywheel:read/knowledge:read 两读码、
 * #147 生成过程统计叶——V30 种叶 340＋run-records:read 一读码〔六读口共用〕、#152 能力配置叶——V32 种叶 350＋capability-config 四码、#157 审核记录计数叶——V33 种叶 360＋safety-record:read 一读码）。
 *
 * <p><b>为什么跑在独立 Flyway schema 上</b>：常规测试库 {@code flyway.enabled=false} +
 * {@code ddl-auto=create}（空表、无种子），种子可见性在常规环境不可达；本类照
 * {@code RoleAssignmentFlywaySchemaIntegrationTest} 先例在独立 schema
 * {@code aiplatform_seed_flyway} 全量跑 Flyway 链（V1–V33）+ {@code ddl-auto=none}，
 * 复刻生产 schema 后以 HTTP 外部行为断言消费面事实。与「不写种子快照测试」口径
 * （V12 教训）不冲突：不比对种子行快照，断言的是<b>运营登录即可见</b>的行为——
 * {@code /menus/my} 下发 AI 平台目录与二十叶子菜单（六域 + 技能管理 + 指派配置 + 智能体配置 + 合同管理 + 供应商账号 + 模型配置 + 数据标注 + 资源面 + 时段规则 + 飞轮三个数 + 知识观测 + 生成过程统计 + 能力配置 + 审核计数，Soybean 元数据齐备；草稿审核叶 250 随 #140 退役不在树），
 * 位于支付管理之后账号管理之前（sort_order=3 与 payment 同序、id 82&gt;80 兜底排其后——spec #62 字面值）；
 * 账号读口不种页面（children 恰二十叶——嵌订单/项目详情抽屉用；工具面并入智能体配置页区块、不单独种页——
 * spec #79）；非超管经角色分配（只配
 * 叶子 id，目录由祖先补全出现）+ 87 权限码（spec #62 + #79 技能线 T1–T6 + #104 合同域 read/create 两码 + #105 合同六态推进六写码 + #106 付款核验域 read/update-plan/verify/reject 四码 + #107 生产承接域 read/update/advance/supplement 四码 + #108 订单范围录入 scope 一码 + #110 模型供应商域 read/create/update/delete 四码〔#150 改名 provider-account:*〕 + #151 余额提醒 balance-refresh/balance-alert-settings/balance-threshold 三写码 + #138 模型配置域 read/create/update/delete 四码〔#111 model-tier 改名〕 + #124 数据标注域 read/activate/reject/relabel 四码 + #128 资源面 read/sweep 两码 + #130 时段规则 read/open/rewindow/deactivate 四码（清单读口一码、三写口各一码）+ #129 一键回收 project:reclaim/workspace:reclaim 两码〔无菜单叶——回收按钮挂项目/沙箱详情页〕− #140 skill-draft 三码退役 + #144 billing:grant/manual-topup/adjust/deduction-source/param 五写码〔#137 阶段 7 账户运营——零读面不立叶，入口位置由 admin-web 定夺〕 + #145 flywheel:read/knowledge:read 两读码〔#137 阶段 8 飞轮/知识观测三读口——命中留痕与向量健康共用 knowledge:read〕 + #147 run-records:read 一读码〔生成过程统计六读口共用——逐场下钻同域同码，先例＝成本下钻〕 + #152 能力配置域 capability-config:read/create/update/delete 四码〔三读端点复用 read、三写口各一码〕 + #157 审核记录计数读码 safety-record:read 一码〔weekly-counts 单读口〕 + #159 保持运行开关写码 project:keep-running 一码〔无菜单叶〕）既见菜单又汇总权限；禁用角色后spec #62 + #79 技能线 T1–T6 + #104 合同域 read/create 两码 + #105 合同六态推进六写码 + #106 付款核验域 read/update-plan/verify/reject 四码 + #107 生产承接域 read/update/advance/supplement 四码 + #108 订单范围录入 scope 一码 + #110 模型供应商域 read/create/update/delete 四码 + #138 模型配置域 read/create/update/delete 四码〔#111 model-tier 改名〕 + #124 数据标注域 read/activate/reject/relabel 四码 + #128 资源面 read/sweep 两码 + #130 时段规则 read/open/rewindow/deactivate 四码（清单读口一码、三写口各一码）+ #129 一键回收 project:reclaim/workspace:reclaim 两码〔无菜单叶——回收按钮挂项目/沙箱详情页〕− #140 skill-draft 三码退役 + #144 billing:grant/manual-topup/adjust/deduction-source/param 五写码〔#137 阶段 7 账户运营——零读面不立叶，入口位置由 admin-web 定夺〕 + #145 flywheel:read/knowledge:read 两读码〔#137 阶段 8 飞轮/知识观测三读口——命中留痕与向量健康共用 knowledge:read〕 + #147 run-records:read 一读码〔生成过程统计六读口共用——逐场下钻同域同码，先例＝成本下钻〕 + #152 能力配置域 capability-config:read/create/update/delete 四码〔三读端点复用 read、三写口各一码〕 + #157 审核记录计数读码 safety-record:read 一码〔weekly-counts 单读口〕 + #159 保持运行开关写码 project:keep-running 一码〔无菜单叶〕）既见菜单又汇总权限；禁用角色后
 * 菜单与权限贡献均剔除（CONTEXT.md「RBAC」既定口径在新种子上不回归）。</p>
 *
 * <p>种子 ID 为迁移契约确定性常量（同破窗 ID=1 先例）：directory=82、leaves=160/170/180/190/200/210/220/230/240/260/270/280/290/300/310/320/330/340/350/360
 * （250 草稿审核叶 V28 DELETE——id 保留不复用）。超管用例不新建 SUPER_ADMIN code 角色（V2 已种 id=1、code 唯一），为新建运营挂种子角色。
 * HTTP 基建同 {@code MyMenusNavigationIntegrationTest}：{@code RANDOM_PORT} +
 * {@link TestRestTemplate} 走真实过滤器链；UUID 后缀保证类内用例互不冲突。</p>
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

    /** V15+V17+V18+V19+V22+V23+V24+V25+V26+V29+V30+V32+V33 种子确定性 ID：二十叶（订单/项目/沙箱/成本/单价表/知识素材 + 技能管理 + 指派配置 + 智能体配置 + 合同管理 + 供应商账号 + 模型配置〔id 280，V27 由模型档位改名〕 + 数据标注 + 资源面 + 时段规则 + 飞轮三个数 + 知识观测 + 生成过程统计 + 能力配置【id 350】 + 审核计数【id 360】，sort 1-9/11-21〔10 随叶 250 退役空缺〕；目录 82 由祖先补全；草稿审核叶 250 V28 DELETE——#140）。 */
    private static final List<Long> AIPLATFORM_LEAF_IDS = List.of(160L, 170L, 180L, 190L, 200L, 210L, 220L, 230L, 240L, 260L, 270L, 280L, 290L, 300L, 310L, 320L, 330L, 340L, 350L, 360L);

    private static final String AIPLATFORM_ROUTE = "aiplatform";
    /** 二十叶 route_name 顺序 = sortOrder 顺序（spec #62 六域 + #79 技能线 T1 技能管理/T3 指派配置/T5 智能体配置 + #104 合同管理 + #101 B 批模型供应商/模型配置两新叶〔后者 id 280 由 #138 V27 自 aiplatform_model_tier 改名〕 + #124 数据标注 + #128 资源面 + #130 时段规则——V26/V27 + #145 飞轮三个数/知识观测两叶——V29 + #147 生成过程统计叶——V30 + #152 能力配置叶——V32 + #157 审核记录计数叶——V33；#92 草稿审核叶随 #140 V28 DELETE 不在列）。 */
    private static final List<String> TWENTY_LEAF_ROUTES = List.of(
            "aiplatform_order", "aiplatform_project", "aiplatform_workspace",
            "aiplatform_cost", "aiplatform_price_entry", "aiplatform_material", "aiplatform_skill",
            "aiplatform_skill_assignment", "aiplatform_agent_config",
            "aiplatform_contract", "aiplatform_provider_account", "aiplatform_model_config",
            "aiplatform_sediment_draft", "aiplatform_resource", "aiplatform_time_band_rule",
            "aiplatform_flywheel", "aiplatform_knowledge", "aiplatform_run_records",
            "aiplatform_capability_config", "aiplatform_safety_record");

    /** 权限码清单（87）：二十三读码（七域＋智能体配置＋工具面＋account＋合同＋付款＋生产承接＋模型供应商＋模型配置＋数据标注＋资源面＋飞轮＋知识观测＋生成过程统计＋能力配置＋审核记录计数）＋六十四写码（spec #62＋#79 技能线 T1 read/T2 四写码/T3 assign/T4 update/T5 agent-config:update/T6 agent-tool:read+toggle——工具面并入智能体配置页区块不单独种页；#112 B3 边缘调用点三端点复用 agent-config 两码零新码；#104 合同域 read/create——清单/详情复用 read、创建重建独立 create；#105 合同域六态推进六写码——每写操作一码；#106 付款核验域 read/update-plan/verify/reject 四码——计划详情＋凭证直出复用 read〔嵌订单详情无独立页面〕、三写口各一码；#107 生产承接域 read/update/advance/supplement 四码——详情读口一码〔嵌项目详情无独立页面〕、三写口各一码；#108 订单域 scope 一码；#110 模型供应商域 read/create/update/delete 四码——清单/单行/远端清单拉取/留痕四读端点复用 read、三写口各一码〔remote-models 只读探测不动库〕；#151 余额提醒三写码 balance-refresh／balance-alert-settings／balance-threshold（三读口复用 read、与账号四码互不串）；#138 模型配置域 read/create/update/delete 四码——#111 model-tier 四码改名〔V27 存量绑定码值 UPDATE〕，清单/单行/留痕三读端点复用 read、三写口各一码；#139 候选队列 candidate:create/update/delete 三写码——模型配置子资源清单/留痕两读端点复用 model-config:read 零新读码、三写口各一码〔候选误操作面与配置本体分权，无菜单叶无迁移〕；#124 数据标注域 read/activate/reject/relabel 四码——队列/详情两读端点复用 read、三键各一码〔激活权/拒绝权/分诊权独立授受〕；#128 资源面 resource:read/sweep 两码——大盘读口/清扫动刀分权；#130 时段规则 time-band-rule:read/open/rewindow/deactivate 四码——清单读口一码、三写口各一码〔对称单价表域〕；#129 一键回收 project:reclaim/workspace:reclaim 两码——动刀类各一独立写码〔ADR-0045，无菜单叶配项目/沙箱详情页按钮〕；#144 billing:grant/manual-topup/adjust/deduction-source/param 五写码——#137 阶段 7 账户运营五写口各一码〔零读面不立叶无迁移，运行期注解扫描注册〕；#145 flywheel:read＋knowledge:read 两读码——#137 阶段 8 飞轮/知识观测三读口〔命中留痕与向量健康同域同观测性质共用 knowledge:read 一码〕；#147 run-records:read 一读码——run-records 六读口共用一码〔逐场下钻同域同码，先例＝成本下钻〕；#152 capability-config 四码——三读端点（清单/候选队列/留痕）共用 read＋create/update/delete 三写口各一码；#157 safety-record:read 一读码——审核记录计数单读口〔V33 种叶 360〕；#140 退场：skill-draft:read/promote/reject 三码随草稿审核叶退役删除〔V28 DELETE 存量绑定行〕）。 */
    private static final List<String> ALL_AIPLATFORM_PERMISSIONS = List.of(
            "admin:aiplatform:order:read",
            "admin:aiplatform:project:read",
            "admin:aiplatform:workspace:read",
            "admin:aiplatform:cost:read",
            "admin:aiplatform:price-entry:read",
            "admin:aiplatform:material:read",
            "admin:aiplatform:account:read",
            "admin:aiplatform:skill:read",
            "admin:aiplatform:agent-config:read",
            "admin:aiplatform:agent-tool:read",
            "admin:aiplatform:contract:read",
            "admin:aiplatform:order:quote",
            "admin:aiplatform:order:cancel",
            "admin:aiplatform:order:retry-archive",
            "admin:aiplatform:order:scope",
            "admin:aiplatform:workspace:wake",
            "admin:aiplatform:workspace:hibernate",
            "admin:aiplatform:workspace:rebuild",
            "admin:aiplatform:workspace:seal",
            "admin:aiplatform:material:disable",
            "admin:aiplatform:material:enable",
            "admin:aiplatform:material:delete",
            "admin:aiplatform:price-entry:reprice",
            "admin:aiplatform:price-entry:deactivate",
            "admin:aiplatform:skill:install",
            "admin:aiplatform:skill:disable",
            "admin:aiplatform:skill:enable",
            "admin:aiplatform:skill:uninstall",
            "admin:aiplatform:skill:assign",
            "admin:aiplatform:skill:update",
            "admin:aiplatform:agent-config:update",
            "admin:aiplatform:agent-tool:toggle",
            "admin:aiplatform:contract:create",
            "admin:aiplatform:contract:advance",
            "admin:aiplatform:contract:fail",
            "admin:aiplatform:contract:withdraw",
            "admin:aiplatform:contract:void",
            "admin:aiplatform:contract:sign",
            "admin:aiplatform:contract:record",
            "admin:aiplatform:payment:read",
            "admin:aiplatform:payment:update-plan",
            "admin:aiplatform:payment:verify",
            "admin:aiplatform:payment:reject",
            "admin:aiplatform:production:read",
            "admin:aiplatform:production:update",
            "admin:aiplatform:production:advance",
            "admin:aiplatform:production:supplement",
            "admin:aiplatform:provider-account:read",
            "admin:aiplatform:provider-account:create",
            "admin:aiplatform:provider-account:update",
            "admin:aiplatform:provider-account:delete",
            "admin:aiplatform:provider-account:balance-refresh",
            "admin:aiplatform:provider-account:balance-alert-settings",
            "admin:aiplatform:provider-account:balance-threshold",
            "admin:aiplatform:model-config:read",
            "admin:aiplatform:model-config:create",
            "admin:aiplatform:model-config:update",
            "admin:aiplatform:model-config:delete",
            "admin:aiplatform:candidate:create",
            "admin:aiplatform:candidate:update",
            "admin:aiplatform:candidate:delete",
            "admin:aiplatform:sediment-draft:read",
            "admin:aiplatform:sediment-draft:activate",
            "admin:aiplatform:sediment-draft:reject",
            "admin:aiplatform:sediment-draft:relabel",
            "admin:aiplatform:resource:read",
            "admin:aiplatform:resource:sweep",
            "admin:aiplatform:time-band-rule:read",
            "admin:aiplatform:time-band-rule:open",
            "admin:aiplatform:time-band-rule:rewindow",
            "admin:aiplatform:time-band-rule:deactivate",
            "admin:aiplatform:project:reclaim",
            "admin:aiplatform:workspace:reclaim",
            "admin:aiplatform:project:keep-running",
            "admin:aiplatform:billing:grant",
            "admin:aiplatform:billing:manual-topup",
            "admin:aiplatform:billing:adjust",
            "admin:aiplatform:billing:deduction-source",
            "admin:aiplatform:billing:param",
            "admin:aiplatform:flywheel:read",
            "admin:aiplatform:knowledge:read",
            "admin:aiplatform:run-records:read",
            "admin:aiplatform:capability-config:read",
            "admin:aiplatform:capability-config:create",
            "admin:aiplatform:capability-config:update",
            "admin:aiplatform:capability-config:delete",
            "admin:aiplatform:safety-record:read");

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
    @DisplayName("超管：/menus/my 见 AI 平台目录 + 二十叶（Soybean 元数据齐、二十叶有序、草稿审核叶 250 不在树、无账号页面）")
    void given_superAdmin_when_my_then_aiplatformTreeVisibleWithTwentyLeaves() {
        // 超管不新建 SUPER_ADMIN code（V2 已种 id=1、code 唯一）——新建运营挂种子超管角色
        String superUsername = "aiplatmenu" + suffix;
        Long superUserId = userAppService.create(
                new CreateAdminUserCommand(superUsername, PASSWORD, "超管", null, null, null));
        userAppService.assignRoles(superUserId, new AssignRolesCommand(List.of(SEEDED_SUPER_ADMIN_ROLE_ID)));

        JsonNode menus = myData(login(superUsername)).path("menus");

        // 目录节点：menuType=directory(1)、路由前缀容器元数据齐（ADR-0004 Soybean 口径）
        JsonNode directory = findRootByRouteName(menus, AIPLATFORM_ROUTE);
        assertThat(directory).as("超管经 bypass 应见全树，AI 平台目录必须存在").isNotNull();
        assertThat(directory.path("menuType").asInt()).isEqualTo(1);
        assertThat(directory.path("routePath").asText()).isEqualTo("/aiplatform");
        assertThat(directory.path("component").asText()).isEqualTo("layout.base");
        assertThat(directory.path("i18nKey").asText()).isEqualTo("route.aiplatform");
        assertThat(directory.path("icon").asText()).isEqualTo("carbon:machine-learning-model");
        assertThat(directory.path("status").asInt()).isEqualTo(1);

        // 二十叶：恰好二十叶（账号读口不种页面、工具面并入智能体配置页区块、草稿审核叶 250 随 #140 V28
        // DELETE——无回潮）、顺序 = sortOrder 1-9/11-21（10 空缺）、Soybean 元数据齐
        JsonNode children = directory.path("children");
        assertThat(stringList(children, "routeName"))
                .as("二十叶子菜单恰二十叶且按 sortOrder 排序；账号读口不种页面、草稿审核叶 250 已退役")
                .containsExactlyElementsOf(TWENTY_LEAF_ROUTES);
        assertThat(stringList(children, "routeName"))
                .as("草稿审核叶（aiplatform_skill_draft，id 250）随 #140 退役不得回潮")
                .doesNotContain("aiplatform_skill_draft");
        for (JsonNode leaf : children) {
            assertThat(leaf.path("menuType").asInt()).isEqualTo(2);
            assertThat(leaf.path("routePath").asText()).startsWith("/aiplatform/");
            assertThat(leaf.path("component").asText()).startsWith("view.aiplatform_");
            assertThat(leaf.path("i18nKey").asText()).startsWith("route.aiplatform_");
            assertThat(leaf.path("icon").asText()).isNotBlank();
            assertThat(leaf.path("iconType").asInt()).isEqualTo(1);
            assertThat(leaf.path("status").asInt()).isEqualTo(1);
            assertThat(leaf.path("sortOrder").asInt()).isBetween(1, 21);
        }

        // #150 / V31：叶 270 由「模型供应商」改名为「供应商账号」——id 不变、五列新元数据到位、
        // icon 沿用 carbon:gateway、sort 12 不变（V23 种、V31 UPDATE in place）
        JsonNode accountLeaf = null;
        for (JsonNode leaf : children) {
            if ("aiplatform_provider_account".equals(leaf.path("routeName").asText())) {
                accountLeaf = leaf;
            }
        }
        assertThat(accountLeaf).as("V31 后供应商账号叶 270 应按新路由名下发").isNotNull();
        assertThat(accountLeaf.path("id").asLong()).isEqualTo(270L);
        assertThat(accountLeaf.path("menuName").asText()).isEqualTo("供应商账号");
        assertThat(accountLeaf.path("routePath").asText()).isEqualTo("/aiplatform/provider/account");
        assertThat(accountLeaf.path("component").asText()).isEqualTo("view.aiplatform_provider_account");
        assertThat(accountLeaf.path("i18nKey").asText()).isEqualTo("route.aiplatform_provider_account");
        assertThat(accountLeaf.path("icon").asText()).isEqualTo("carbon:gateway");
        assertThat(accountLeaf.path("sortOrder").asInt()).isEqualTo(12);

        // #152 / V32：叶 350「能力配置」——独立页面，sort=20、icon carbon:connect、
        // route_path 取正典推导 /aiplatform/capability/config（两段下划线推成嵌套路径）
        JsonNode capabilityLeaf = null;
        for (JsonNode leaf : children) {
            if ("aiplatform_capability_config".equals(leaf.path("routeName").asText())) {
                capabilityLeaf = leaf;
            }
        }
        assertThat(capabilityLeaf).as("V32 后能力配置叶 350 应按新路由名下发").isNotNull();
        assertThat(capabilityLeaf.path("id").asLong()).isEqualTo(350L);
        assertThat(capabilityLeaf.path("menuName").asText()).isEqualTo("能力配置");
        assertThat(capabilityLeaf.path("routePath").asText()).isEqualTo("/aiplatform/capability/config");
        assertThat(capabilityLeaf.path("component").asText()).isEqualTo("view.aiplatform_capability_config");
        assertThat(capabilityLeaf.path("i18nKey").asText()).isEqualTo("route.aiplatform_capability_config");
        assertThat(capabilityLeaf.path("icon").asText()).isEqualTo("carbon:connect");
        assertThat(capabilityLeaf.path("sortOrder").asInt()).isEqualTo(20);

        // #157 / V33：叶 360「审核计数」——独立页面，sort=21、icon carbon:security、
        // route_path 取正典推导 /aiplatform/safety/record
        JsonNode safetyLeaf = null;
        for (JsonNode leaf : children) {
            if ("aiplatform_safety_record".equals(leaf.path("routeName").asText())) {
                safetyLeaf = leaf;
            }
        }
        assertThat(safetyLeaf).as("V33 后审核计数叶 360 应按新路由名下发").isNotNull();
        assertThat(safetyLeaf.path("id").asLong()).isEqualTo(360L);
        assertThat(safetyLeaf.path("menuName").asText()).isEqualTo("审核计数");
        assertThat(safetyLeaf.path("routePath").asText()).isEqualTo("/aiplatform/safety/record");
        assertThat(safetyLeaf.path("component").asText()).isEqualTo("view.aiplatform_safety_record");
        assertThat(safetyLeaf.path("i18nKey").asText()).isEqualTo("route.aiplatform_safety_record");
        assertThat(safetyLeaf.path("icon").asText()).isEqualTo("carbon:security");
        assertThat(safetyLeaf.path("sortOrder").asInt()).isEqualTo(21);

        // 侧边栏位置：应用管理之后、系统管理之前（spec #62 字面 sort_order=3——与 payment 同序，
        // id 82>80 兜底排支付管理之后；账号管理 sort=4 在其后锚定「系统管理之前」）
        List<String> rootOrder = stringList(menus, "routeName");
        int paymentIdx = rootOrder.indexOf("payment");
        int aiplatformIdx = rootOrder.indexOf(AIPLATFORM_ROUTE);
        int accountIdx = rootOrder.indexOf("account");
        assertThat(paymentIdx).as("支付管理目录种子应在侧边栏（锚定排序断言前提）").isGreaterThanOrEqualTo(0);
        assertThat(accountIdx).as("账号管理目录种子应在侧边栏（锚定排序断言前提）").isGreaterThanOrEqualTo(0);
        assertThat(aiplatformIdx).as("AI 平台目录排序：支付管理 < AI 平台 < 账号管理（sort=3/id 兜底）")
                .isGreaterThan(paymentIdx).isLessThan(accountIdx);
    }

    @Test
    @DisplayName("非超管：角色配二十叶种子（祖先补全出目录）+ 87 码 → 菜单与权限均汇总可见（#152 能力配置四码一叶＋#157 审核记录计数一码一叶＋#159 保持运行开关写码无新叶）")
    void given_roleWithSeedMenusAndAllPermissions_when_my_then_treeVisibleAndPermissionsAggregated() {
        Long roleId = roleAppService.create(
                new CreateRoleCommand("AI平台运营_" + suffix, "AIPLAMENU_" + suffix,
                        "AI 平台二十叶菜单 + 全量 87 权限码", 88, null));
        // 只分配叶子 id——目录经祖先链补全出现（MenuTreeAssembler 既定行为在真种子上复证）
        roleAppService.assignMenus(roleId, new AssignMenusCommand(AIPLATFORM_LEAF_IDS));
        roleAppService.assignPermissions(roleId, new AssignPermissionsCommand(ALL_AIPLATFORM_PERMISSIONS));
        String username = "aiplatop" + suffix;
        Long userId = userAppService.create(
                new CreateAdminUserCommand(username, PASSWORD, "AI 平台运营", null, null, null));
        userAppService.assignRoles(userId, new AssignRolesCommand(List.of(roleId)));
        String token = login(username);

        // 码清单计数钉死 86（#147：77 + run-records:read 一读码→78；#151：+ balance-refresh／
        // balance-alert-settings／balance-threshold 三写码→81；#152 能力配置新域 + read/create/update/delete
        // 四码→85、V32 种叶 350→19 叶；#157 审核记录计数 + safety-record:read 一读码→86、V33 种叶 360→20 叶；
        // #159 保持运行开关 + project:keep-running 一写码→87、无新叶）
        assertThat(ALL_AIPLATFORM_PERMISSIONS).hasSize(87);
        assertThat(AIPLATFORM_LEAF_IDS).hasSize(20);

        // 菜单：二十叶 + 补全出的目录（消费面下发即运营登录可见）
        JsonNode menus = myData(token).path("menus");
        JsonNode directory = findRootByRouteName(menus, AIPLATFORM_ROUTE);
        assertThat(directory).as("分配二十叶后目录应经祖先补全出现").isNotNull();
        assertThat(stringList(directory.path("children"), "routeName"))
                .containsExactlyElementsOf(TWENTY_LEAF_ROUTES);

        // 权限汇总：/auth/current permissions = 87 码全集（account:read 配抽屉用、agent-tool:read
        // 配智能体配置页区块用——均有码无独立页面；contract 两码配合同
        // 管理页；payment 四码嵌订单详情付款核验区、production 四码嵌项目详情承接区〔V22 已一次记账零
        // 迁移零新菜单〕；provider-account 四码配供应商账号页〔remote-models/traces 复用 read〕、
        // model-config 四码配模型配置页〔traces 复用 read〕——V23 已一次记账 B 批 8 码，
        // #110 落通道四码＋#111 落档位四码均生效，#138 V27 把 model-tier 四码改名（存量绑定
        // 码值 UPDATE、旧码退场，叶 280 同步改名）；candidate 三写码配模型配置页候选队列抽屉
        // 〔清单/留痕复用 model-config:read，候选误操作面与配置本体分权〕——随票 #139 生效、
        // 无菜单叶无迁移；sediment-draft 四码配数据标注页
        // 〔队列/详情复用 read〕——V24 随票 #124 生效；resource:read/sweep 两码配资源面页〔大盘读口/清扫动刀分权〕——V25 随票 #128 生效；time-band-rule 四码配时段规则页〔清单读口一码、三写口各一码，对称单价表域〕——V26 随票 #130 生效；project:reclaim/workspace:reclaim 两码配项目/沙箱详情页回收按钮〔动刀类独立写码 ADR-0045〕——随票 #129 生效、无菜单叶无迁移；billing 五写码配账户运营入口〔赠送/手动充值录入/余额调整/扣减源调整/计费运营参数调整——零读面不立叶，入口位置由 admin-web 定夺〕——随票 #144 生效、无菜单叶无迁移；flywheel:read 配飞轮三个数页、knowledge:read 配知识观测页〔命中留痕＋向量健康合一页、两读口共用一码〕——V29 随票 #145 生效；run-records:read 配生成过程统计页〔六读口共用一码——逐场下钻挂项目详情页〕——V30 随票 #147 生效；capability-config 四码配能力配置页——V32 随票 #152 生效；safety-record:read 配审核计数页〔weekly-counts 单读口一码〕——V33 随票 #157 生效；project:keep-running 配项目详情/项目清单页保持运行开关〔写口一码、读面沿用 project:read，无菜单叶无迁移〕——随票 #159 生效）
        JsonNode current = okData(getWithToken("/api/admin/auth/current", token));
        assertThat(plainStringList(current.path("permissions")))
                .containsExactlyInAnyOrderElementsOf(ALL_AIPLATFORM_PERMISSIONS);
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

    // ========== JSON 树辅助 ==========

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
