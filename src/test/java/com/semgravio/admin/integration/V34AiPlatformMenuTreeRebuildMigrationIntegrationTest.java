package com.semgravio.admin.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * V34「AI 平台菜单树与权限底座重建」迁移的集成断言（issue #161 / 父 spec #160 第 3/4/5/9 节）。
 *
 * <p>在一次性 schema 上用 Flyway 程序化把链跑到 <strong>V33</strong>，经 JDBC 构造「存量」：
 * <ul>
 *   <li>角色权限行：退场旧码（order:quote / flywheel:read / skill:install）＋与新码同名的
 *       order:read（应保留）＋无关域对照码 admin:menu:read（应保留）；</li>
 *   <li>角色菜单勾选：退役叶 230 / 310 / 320（应清理）＋保留叶 170（应保留）；</li>
 *   <li>预先存在的运营模板角色（code=AIPLATFORM_OPERATION，id 非 101）：V34 幂等种入应跳过
 *       插入并按 code 绑定到该既有角色，不产生重复 code。</li>
 * </ul>
 * 再推到 <strong>V34</strong>，断言：旧码绑定物理删除且 46 新码之外零残留、退役三叶及其
 * 角色勾选清除、保留叶与其他四域菜单不被波及、工作台行改名改路由、新树 5 目录 19 叶落位、
 * 五模板角色（含既有角色幂等）绑定齐备。</p>
 *
 * <p>不起 Spring 上下文——纯 Flyway API＋JDBC，直连测试容器（25432）；schema 用后即删。</p>
 *
 * @since 0.1.0
 */
class V34AiPlatformMenuTreeRebuildMigrationIntegrationTest {

    private static final String JDBC_URL = "jdbc:postgresql://localhost:25432/semgravio_test";
    private static final String DB_USER = "semgravio_test";
    private static final String DB_PASSWORD = "test123";
    private static final String SCHEMA = "v34_menu_rebuild_check";

    private static final long SEEDED_ROLE_ID = 1L;
    private static final long PREEXISTING_OPERATION_ROLE_ID = 900_000_001L;

    private static final List<String> NEW_CODES_46 = List.of(
            "admin:aiplatform:user:read",
            "admin:aiplatform:project:read", "admin:aiplatform:project:write",
            "admin:aiplatform:project:reclaim",
            "admin:aiplatform:workspace:read", "admin:aiplatform:workspace:write",
            "admin:aiplatform:workspace:reclaim",
            "admin:aiplatform:order:read", "admin:aiplatform:order:write",
            "admin:aiplatform:contract:read", "admin:aiplatform:contract:write",
            "admin:aiplatform:contract:withdraw", "admin:aiplatform:contract:void",
            "admin:aiplatform:payment:read", "admin:aiplatform:payment:write",
            "admin:aiplatform:payment:verify",
            "admin:aiplatform:production:read", "admin:aiplatform:production:write",
            "admin:aiplatform:billing:read", "admin:aiplatform:billing:grant",
            "admin:aiplatform:billing:manual-topup", "admin:aiplatform:billing:adjust",
            "admin:aiplatform:billing:deduction-source", "admin:aiplatform:billing:param",
            "admin:aiplatform:cost:read",
            "admin:aiplatform:price-entry:read", "admin:aiplatform:price-entry:write",
            "admin:aiplatform:material:read", "admin:aiplatform:material:write",
            "admin:aiplatform:sediment-draft:read", "admin:aiplatform:sediment-draft:write",
            "admin:aiplatform:knowledge:read",
            "admin:aiplatform:provider-account:read", "admin:aiplatform:provider-account:write",
            "admin:aiplatform:model-config:read", "admin:aiplatform:model-config:write",
            "admin:aiplatform:capability-config:read", "admin:aiplatform:capability-config:write",
            "admin:aiplatform:skill:read", "admin:aiplatform:skill:write",
            "admin:aiplatform:agent-config:read", "admin:aiplatform:agent-config:write",
            "admin:aiplatform:run-records:read", "admin:aiplatform:safety-record:read",
            "admin:aiplatform:resource:read", "admin:aiplatform:resource:sweep");

    @BeforeAll
    static void migrateToV33AndSeedLegacyState() throws Exception {
        flywayTo("33").migrate();
        try (Connection c = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASSWORD)) {
            c.setSchema(SCHEMA);
            int id = 930_000_001;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO sys_admin_role_permissions (id, role_id, permission_code, permission_name) VALUES (?, ?, ?, ?)")) {
                String[][] rows = {
                        {"admin:aiplatform:order:quote", "AI 平台 / 订单报价改价"},
                        {"admin:aiplatform:flywheel:read", "AI 平台 / 飞轮三个数查看"},
                        {"admin:aiplatform:skill:install", "AI 平台 / 技能包安装"},
                        {"admin:aiplatform:order:read", "AI 平台 / 订单查看"},
                        {"admin:menu:read", "菜单查看"},
                };
                for (String[] row : rows) {
                    ps.setLong(1, id++);
                    ps.setLong(2, SEEDED_ROLE_ID);
                    ps.setString(3, row[0]);
                    ps.setString(4, row[1]);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO sys_admin_role_menus (id, role_id, menu_id) VALUES (?, ?, ?)")) {
                long[] menuIds = {230L, 310L, 320L, 170L};
                long rid = 930_000_100;
                for (long menuId : menuIds) {
                    ps.setLong(1, rid++);
                    ps.setLong(2, SEEDED_ROLE_ID);
                    ps.setLong(3, menuId);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            // 预置运营模板角色（不同 id、同 code）——验证 V34 幂等种入不重复建角色、按 code 绑定
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO sys_admin_roles (id, name, code, description, sort_order, status) "
                            + "VALUES (?, '运营(预置)', 'AIPLATFORM_OPERATION', '预置运营角色', 50, 1)")) {
                ps.setLong(1, PREEXISTING_OPERATION_ROLE_ID);
                ps.executeUpdate();
            }
            // 前置事实：退役叶 230/310/320 在 V33 终态仍在
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT COUNT(*) FROM sys_admin_menus WHERE id IN (230, 310, 320)")) {
                rs.next();
                assertThat(rs.getInt(1)).isEqualTo(3);
            }
        }
    }

    @AfterAll
    static void dropSchema() throws Exception {
        try (Connection c = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASSWORD);
             Statement st = c.createStatement()) {
            st.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
        }
    }

    private static Flyway flywayTo(String target) {
        return Flyway.configure()
                .dataSource(JDBC_URL, DB_USER, DB_PASSWORD)
                .schemas(SCHEMA)
                .defaultSchema(SCHEMA)
                .target(target)
                .load();
    }

    @Test
    @DisplayName("V33→V34：旧码绑定清理、退役三叶及其勾选清除、工作台与新树落位、五模板角色绑定齐备")
    void given_legacyBindingsAndMenus_when_migrateV34_then_cleanedAndNewTreeRolesSeeded() throws Exception {
        flywayTo("34").migrate();

        try (Connection c = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASSWORD)) {
            c.setSchema(SCHEMA);

            // ① 角色权限行：退场旧码删除；与新码同名者与无关域对照码保留
            List<String> surviving = new ArrayList<>();
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT permission_code FROM sys_admin_role_permissions WHERE role_id = "
                                 + SEEDED_ROLE_ID + " ORDER BY permission_code")) {
                while (rs.next()) {
                    surviving.add(rs.getString(1));
                }
            }
            assertThat(surviving)
                    .as("旧码 order:quote/flywheel:read/skill:install 删除；order:read 与 admin:menu:read 保留")
                    .containsExactlyInAnyOrder("admin:aiplatform:order:read", "admin:menu:read");

            // 全库 admin:aiplatform:% 绑定均落在 46 新码集合内（模板角色绑定纳入在内）
            List<String> outOfSet = new ArrayList<>();
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT DISTINCT permission_code FROM sys_admin_role_permissions "
                                 + "WHERE permission_code LIKE 'admin:aiplatform:%'")) {
                while (rs.next()) {
                    if (!NEW_CODES_46.contains(rs.getString(1))) {
                        outOfSet.add(rs.getString(1));
                    }
                }
            }
            assertThat(outOfSet).as("46 码集合外不得有 admin:aiplatform:% 绑定残留").isEmpty();

            // ② 退役三叶删除；角色勾选经清理/FK 级联消亡；保留叶 170 勾选原样
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT COUNT(*) FROM sys_admin_menus WHERE id IN (230, 310, 320)")) {
                rs.next();
                assertThat(rs.getInt(1)).as("退役三叶应已 DELETE").isZero();
            }
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT COUNT(*) FROM sys_admin_role_menus WHERE menu_id IN (230, 310, 320)")) {
                rs.next();
                assertThat(rs.getInt(1)).as("退役三叶勾选行应已清理").isZero();
            }
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT COUNT(*) FROM sys_admin_role_menus WHERE role_id = "
                                 + SEEDED_ROLE_ID + " AND menu_id = 170")) {
                rs.next();
                assertThat(rs.getInt(1)).as("保留叶 170 的既有勾选不受波及").isEqualTo(1);
            }

            // ③ 工作台行（id=50）改名/改路由；其他四域菜单根与叶子原样
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT menu_name, route_name, route_path, component, i18n_key "
                                 + "FROM sys_admin_menus WHERE id = 50")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getString(1)).isEqualTo("工作台");
                assertThat(rs.getString(2)).isEqualTo("workbench");
                assertThat(rs.getString(3)).isEqualTo("/workbench");
                assertThat(rs.getString(4)).isEqualTo("layout.base$view.workbench");
                assertThat(rs.getString(5)).isEqualTo("route.workbench");
            }
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_menus WHERE id IN (40,70,81,150,60,10,20,30)"))
                    .as("应用管理/账号管理/系统管理菜单原样").isEqualTo(8);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_menus WHERE id IN (80, 100, 110, 120, 130, 140)"))
                    .as("支付管理目录与 5 叶原样").isEqualTo(6);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_menus WHERE parent_id = 40 AND route_name = 'app_list'"))
                    .isEqualTo(1);

            // ④ 新树：5 目录（370-374）under 82；19 叶分布于其下（含新叶 380/381）
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_menus WHERE parent_id = 82 AND menu_type = 1 "
                    + "AND id BETWEEN 370 AND 374")).isEqualTo(5);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_menus WHERE parent_id IN "
                    + "(370,371,372,373,374) AND menu_type = 2")).isEqualTo(19);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_menus WHERE id = 380 AND route_name = 'aiplatform_user' "
                    + "AND parent_id = 370")).isEqualTo(1);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_menus WHERE id = 381 AND route_name = 'aiplatform_billing' "
                    + "AND parent_id = 371")).isEqualTo(1);

            // ⑤ 模板角色：预置运营角色被幂等复用（不重复建 code），其余四个按确定性 id 种入
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_roles WHERE code = 'AIPLATFORM_OPERATION'"))
                    .as("运营模板角色已预置，迁移不得重复建").isEqualTo(1);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_roles WHERE id = 101")).isZero();
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT id, name, code FROM sys_admin_roles WHERE code LIKE 'AIPLATFORM_%' ORDER BY id")) {
                List<String> roles = new ArrayList<>();
                while (rs.next()) {
                    roles.add(rs.getLong(1) + ":" + rs.getString(2) + ":" + rs.getString(3));
                }
                assertThat(roles).containsExactlyInAnyOrder(
                        PREEXISTING_OPERATION_ROLE_ID + ":运营(预置):AIPLATFORM_OPERATION",
                        "102:财务:AIPLATFORM_FINANCE",
                        "103:内容审核:AIPLATFORM_CONTENT_AUDIT",
                        "104:配置管理员:AIPLATFORM_CONFIG_ADMIN",
                        "105:只读:AIPLATFORM_READONLY");
            }
            // 运营（既有角色 id）：19 码 + 11 菜单（工作台 + 10 叶）
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_role_permissions WHERE role_id = "
                    + PREEXISTING_OPERATION_ROLE_ID)).isEqualTo(19);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_role_menus WHERE role_id = "
                    + PREEXISTING_OPERATION_ROLE_ID)).isEqualTo(11);
            // 财务 16 码/8 菜单、内容审核 5 码/4 菜单、配置管理员 12 码/7 菜单、只读 21 码/20 菜单
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_role_permissions WHERE role_id = 102")).isEqualTo(16);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_role_menus WHERE role_id = 102")).isEqualTo(8);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_role_permissions WHERE role_id = 103")).isEqualTo(5);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_role_menus WHERE role_id = 103")).isEqualTo(4);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_role_permissions WHERE role_id = 104")).isEqualTo(12);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_role_menus WHERE role_id = 104")).isEqualTo(7);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_role_permissions WHERE role_id = 105")).isEqualTo(21);
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_role_menus WHERE role_id = 105")).isEqualTo(20);
            // 每个模板均绑定工作台行（id=50）——登录即可见
            assertThat(queryInt(c, "SELECT COUNT(*) FROM sys_admin_role_menus WHERE menu_id = 50 AND role_id IN ("
                    + PREEXISTING_OPERATION_ROLE_ID + ", 102, 103, 104, 105)")).isEqualTo(5);
            // 五模板角色并集 = 46 新码全量
            List<String> union = new ArrayList<>();
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT DISTINCT permission_code FROM sys_admin_role_permissions "
                                 + "WHERE role_id IN (" + PREEXISTING_OPERATION_ROLE_ID
                                 + ", 102, 103, 104, 105)")) {
                while (rs.next()) {
                    union.add(rs.getString(1));
                }
            }
            // 五模板并集 = 46 码体系 − 5 个敏感独立码（项目/沙箱回收、合同撤回/作废、资源清扫
            // 未在模板清单内——留给自定义角色/超管）
            List<String> expectedUnion = NEW_CODES_46.stream()
                    .filter(code -> !List.of("admin:aiplatform:project:reclaim",
                            "admin:aiplatform:workspace:reclaim",
                            "admin:aiplatform:contract:withdraw",
                            "admin:aiplatform:contract:void",
                            "admin:aiplatform:resource:sweep").contains(code))
                    .toList();
            assertThat(expectedUnion).hasSize(41);
            assertThat(union).containsExactlyInAnyOrderElementsOf(expectedUnion);
        }
    }

    private static int queryInt(Connection c, String sql) throws Exception {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }
}
