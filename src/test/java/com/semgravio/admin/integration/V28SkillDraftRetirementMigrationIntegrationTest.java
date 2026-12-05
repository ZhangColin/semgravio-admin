package com.semgravio.admin.integration;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * V28「技能草稿面退役」迁移的集成断言（issue #140，#137 阶段 3——对接 aiplatform #660 第 1 节／#638）：
 * 在一次性 schema 上用 Flyway 程序化把链跑到 <strong>V27</strong>，经 JDBC 插入绑了
 * {@code skill-draft:read|promote|reject} 三码的角色权限行（＋一枚无关对照码）、给叶 250 挂一行
 * 角色菜单勾选，再推到 <strong>V28</strong>，断言：
 * <ul>
 *   <li>三码存量绑定行<strong>物理删除</strong>（不是改名——码随端点退场，留着即孤儿化：
 *       角色汇总里挂永远匹配不到任何端点的死码）；</li>
 *   <li>无关码（如 skill:assign——指派面保留）不受波及——WHERE 精确到三码；</li>
 *   <li>菜单叶 id=250「草稿审核」DELETE；持有它的 {@code sys_admin_role_menus} 行经 FK
 *       {@code ON DELETE CASCADE}（V3）自动级联消亡——运营手工勾过该叶的角色不留悬空行；</li>
 *   <li>相邻叶（240 智能体配置 / 260 合同管理）原样不动——只删 250 一行。</li>
 * </ul>
 *
 * <p>为什么单独写（照 {@link V27ModelConfigRenameMigrationIntegrationTest} 先例）：常规测试库
 * {@code flyway.enabled=false}，跑全链的 {@code AiplatformMenuSeedVisibilityIntegrationTest} 在 V28
 * 之前库里<strong>没有</strong>绑三码的行也没有勾 250 的角色（V20 明示「无 role 种子行」、超管走
 * bypass）——V28 两段 DELETE 在既有自动化里各命中 0 行，「清存量绑定行」与「级联清角色勾选」
 * 的逻辑未被钉住。本测试补上这一面：真实 Flyway 迁移＋真实 DELETE/FK 语义。</p>
 *
 * <p>不起 Spring 上下文——纯 Flyway API＋JDBC，直连测试容器（25432）；schema 用后即删。</p>
 *
 * @since 0.1.0
 */
class V28SkillDraftRetirementMigrationIntegrationTest {

    private static final String JDBC_URL = "jdbc:postgresql://localhost:25432/semgravio_test";
    private static final String DB_USER = "semgravio_test";
    private static final String DB_PASSWORD = "test123";
    private static final String SCHEMA = "v28_retire_check";

    /** V2 种子 SUPER_ADMIN 角色 id（code 唯一）——借用其 id 挂旧码权限行与叶勾选（不新建角色）。 */
    private static final long SEEDED_ROLE_ID = 1L;

    /** 随技能草稿面退役的三码（V20 时 @RequirePermission 的 value）。 */
    private static final List<String> RETIRED_CODES = List.of(
            "admin:aiplatform:skill-draft:read",
            "admin:aiplatform:skill-draft:promote",
            "admin:aiplatform:skill-draft:reject");

    /** 对照码：同技能域、指派面保留（预检端点退役但 PUT 指派在——#140 票面「skill:assign 码保留」）。 */
    private static final String CONTROL_CODE = "admin:aiplatform:skill:assign";
    private static final String CONTROL_NAME = "AI 平台 / 技能指派";

    /** V20 种子的草稿审核叶 id（本票 DELETE 对象）与相邻叶（不动）。 */
    private static final long RETIRED_MENU_ID = 250L;
    private static final long NEIGHBOUR_BEFORE = 240L;
    private static final long NEIGHBOUR_AFTER = 260L;

    @BeforeAll
    static void migrateToV27AndSeedLegacyBindings() throws Exception {
        flywayTo("27").migrate();
        try (Connection c = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASSWORD)) {
            c.setSchema(SCHEMA);
            int id = 920_000_001;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO sys_admin_role_permissions (id, role_id, permission_code, permission_name) VALUES (?, ?, ?, ?)")) {
                for (String code : RETIRED_CODES) {
                    ps.setLong(1, id++);
                    ps.setLong(2, SEEDED_ROLE_ID);
                    ps.setString(3, code);
                    ps.setString(4, "AI 平台 / 技能草稿" + code.substring(code.lastIndexOf(':') + 1));
                    ps.addBatch();
                }
                ps.setLong(1, id);
                ps.setLong(2, SEEDED_ROLE_ID);
                ps.setString(3, CONTROL_CODE);
                ps.setString(4, CONTROL_NAME);
                ps.addBatch();
                ps.executeBatch();
            }
            // 运营给角色勾过草稿审核叶（V20 无 role 种子行——手工授权即存量）
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO sys_admin_role_menus (id, role_id, menu_id) VALUES (?, ?, ?)")) {
                ps.setLong(1, 920_000_100);
                ps.setLong(2, SEEDED_ROLE_ID);
                ps.setLong(3, RETIRED_MENU_ID);
                ps.executeUpdate();
            }
            // 前置事实：叶 250 在 V27 终态仍在（V20 种入、V27 只改 280）
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT route_name FROM sys_admin_menus WHERE id = " + RETIRED_MENU_ID)) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getString(1)).isEqualTo("aiplatform_skill_draft");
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
    @DisplayName("V27→V28：skill-draft 三码存量绑定行 DELETE（对照码 skill:assign 不波及），叶 250 DELETE 且角色勾选经 FK 级联，相邻叶不动")
    void given_legacySkillDraftBindingsAndLeafCheck_when_migrateV28_then_rowsDeletedAndCascaded()
            throws Exception {
        flywayTo("28").migrate();

        try (Connection c = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASSWORD)) {
            c.setSchema(SCHEMA);

            // ① 角色权限行：三码零残留、对照码原样——行数从 4 收为 1
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT permission_code, permission_name FROM sys_admin_role_permissions "
                                 + "WHERE role_id = " + SEEDED_ROLE_ID
                                 + " ORDER BY permission_code")) {
                int rows = 0;
                String survivingCode = null;
                String survivingName = null;
                while (rs.next()) {
                    rows++;
                    survivingCode = rs.getString(1);
                    survivingName = rs.getString(2);
                }
                assertThat(rows).as("三码删除后该角色应只剩对照码一行").isEqualTo(1);
                assertThat(survivingCode).isEqualTo(CONTROL_CODE);
                assertThat(survivingName).as("对照码显示名不得被动").isEqualTo(CONTROL_NAME);
            }
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT COUNT(*) FROM sys_admin_role_permissions WHERE permission_code LIKE "
                                 + "'admin:aiplatform:skill-draft:%'")) {
                rs.next();
                assertThat(rs.getInt(1)).as("skill-draft:* 前缀全库零残留").isZero();
            }

            // ② 菜单叶 250 删除；角色勾选行级联消亡（不手工 DELETE——FK ON DELETE CASCADE 的直接证据）
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT COUNT(*) FROM sys_admin_menus WHERE id = " + RETIRED_MENU_ID)) {
                rs.next();
                assertThat(rs.getInt(1)).as("叶 250 应已 DELETE").isZero();
            }
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT COUNT(*) FROM sys_admin_role_menus WHERE menu_id = " + RETIRED_MENU_ID)) {
                rs.next();
                assertThat(rs.getInt(1)).as("勾了叶 250 的角色菜单行应经 FK 级联消亡（无悬空行）").isZero();
            }

            // ③ 相邻叶原样——只删 250 一行
            for (long neighbour : new long[] {NEIGHBOUR_BEFORE, NEIGHBOUR_AFTER}) {
                try (Statement st = c.createStatement();
                     ResultSet rs = st.executeQuery(
                             "SELECT COUNT(*) FROM sys_admin_menus WHERE id = " + neighbour)) {
                    rs.next();
                    assertThat(rs.getInt(1)).as("相邻叶 %d 不得被波及", neighbour).isEqualTo(1);
                }
            }
            // ④ 该角色其余叶的勾选不受影响（本测试只勾了 250——此处断言 role_menus 对该角色零行，
            //    与级联一致；若误删 role_menus 全表也会在此暴露为对照码角色权限行仍在而菜单行全无）
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT COUNT(*) FROM sys_admin_role_menus WHERE role_id = " + SEEDED_ROLE_ID)) {
                rs.next();
                assertThat(rs.getInt(1)).as("该角色只勾过 250——级联后零行").isZero();
            }
        }
    }
}
