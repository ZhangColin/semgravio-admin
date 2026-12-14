package com.semgravio.admin.integration;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * V31「模型供应商→供应商账号」改名迁移的集成断言（issue #150，spec #149 阶段 1）：
 * 在一次性 schema 上用 Flyway 程序化把链跑到 <strong>V30</strong>，经 JDBC 插入绑了
 * {@code model-provider:*} 旧码的角色权限行（＋一行无关对照码），再推到 <strong>V31</strong>，断言：
 * <ul>
 *   <li>四枚旧码一对一改为 {@code provider-account:*}，{@code permission_name} 同步换词
 *       （模型供应商→供应商账号）——「码按字符串落库绑角色，不改名即孤儿化」的直接证据；</li>
 *   <li>无关码（如 model-config:*）不受波及——WHERE 条件精确；</li>
 *   <li>菜单叶 id=270 五列改到位（menu_name/route_name/route_path/component/i18n_key）且
 *       id 不变、icon 沿用 carbon:gateway、sort 12 不变——角色勾选不悬空；</li>
 *   <li>旧码零残留；迁移 SQL 重复执行幂等（零行命中、值不变）。</li>
 * </ul>
 *
 * <p>为什么单独写：常规测试库 {@code flyway.enabled=false}，而跑全链的
 * {@code AiplatformMenuSeedVisibilityIntegrationTest} 在 V31 之前库里<strong>没有</strong>绑旧码的
 * 行（V23 明示「无 role 种子行」、超管走 bypass）——V31 第一段 UPDATE 在既有自动化里命中 0 行，
 * 「改写存量绑定码值」的逻辑未被钉住。本测试补上这一面：真实 Flyway 迁移＋真实 UPDATE 语义。</p>
 *
 * <p>不起 Spring 上下文——纯 Flyway API＋JDBC，直连测试容器（25432）；schema 用后即删。</p>
 *
 * @since 0.1.0
 */
class V31ProviderAccountRenameMigrationIntegrationTest {

    private static final String JDBC_URL = "jdbc:postgresql://localhost:25432/semgravio_test";
    private static final String DB_USER = "semgravio_test";
    private static final String DB_PASSWORD = "test123";
    private static final String SCHEMA = "v31_rename_check";

    /** V2 种子 SUPER_ADMIN 角色 id（code 唯一）——借用其 id 挂旧码权限行（不新建角色）。 */
    private static final long SEEDED_ROLE_ID = 1L;

    /** 旧码 → 期望新名（四码一对一；permission_name 以 V31 换词后的 @RequirePermission 的 name 为准）。 */
    private static final Map<String, String> PROVIDER_CODE_TO_ACCOUNT_NAME = new LinkedHashMap<>();
    static {
        PROVIDER_CODE_TO_ACCOUNT_NAME.put("admin:aiplatform:model-provider:read", "AI 平台 / 供应商账号查看");
        PROVIDER_CODE_TO_ACCOUNT_NAME.put("admin:aiplatform:model-provider:create", "AI 平台 / 供应商账号创建");
        PROVIDER_CODE_TO_ACCOUNT_NAME.put("admin:aiplatform:model-provider:update", "AI 平台 / 供应商账号维护");
        PROVIDER_CODE_TO_ACCOUNT_NAME.put("admin:aiplatform:model-provider:delete", "AI 平台 / 供应商账号删除");
    }

    /** 对照码：同前缀家族但不同域，V31 的 WHERE 不得波及。 */
    private static final String CONTROL_CODE = "admin:aiplatform:model-config:read";
    private static final String CONTROL_NAME = "AI 平台 / 模型配置查看";

    @BeforeAll
    static void migrateToV30AndSeedLegacyBindings() throws Exception {
        flywayTo("30").migrate();
        try (Connection c = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASSWORD)) {
            c.setSchema(SCHEMA);
            int id = 920_000_001;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO sys_admin_role_permissions (id, role_id, permission_code, permission_name) VALUES (?, ?, ?, ?)")) {
                for (Map.Entry<String, String> e : PROVIDER_CODE_TO_ACCOUNT_NAME.entrySet()) {
                    String oldName = e.getValue().replace("供应商账号", "模型供应商");
                    ps.setLong(1, id++);
                    ps.setLong(2, SEEDED_ROLE_ID);
                    ps.setString(3, e.getKey());
                    ps.setString(4, oldName);
                    ps.addBatch();
                }
                ps.setLong(1, id);
                ps.setLong(2, SEEDED_ROLE_ID);
                ps.setString(3, CONTROL_CODE);
                ps.setString(4, CONTROL_NAME);
                ps.addBatch();
                ps.executeBatch();
            }
            // 叶 270 在 V30 终态仍是旧名（V23 种）——前置事实
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT menu_name, route_name, route_path FROM sys_admin_menus WHERE id = 270")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getString("menu_name")).isEqualTo("模型供应商");
                assertThat(rs.getString("route_name")).isEqualTo("aiplatform_model_provider");
                assertThat(rs.getString("route_path")).isEqualTo("/aiplatform/model/provider");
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
    @DisplayName("V30→V31：绑了 model-provider:* 旧码的角色权限行一对一改为 provider-account:*＋显示名换词，无关码不波及，旧码零残留，叶 270 改名保 id")
    void given_legacyModelProviderBindings_when_migrateV31_then_codesRenamedInPlaceAndOthersUntouched()
            throws Exception {
        flywayTo("31").migrate();

        try (Connection c = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASSWORD)) {
            c.setSchema(SCHEMA);
            assertRenamedState(c);

            // 幂等：迁移 SQL 重复执行零行命中、值不变（两段 UPDATE 均以旧值为 WHERE）
            reexecuteV31Sql(c);
            assertRenamedState(c);
        }
    }

    private static void assertRenamedState(Connection c) throws Exception {
        Map<String, String> codeToName = new LinkedHashMap<>();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT permission_code, permission_name FROM sys_admin_role_permissions "
                             + "WHERE role_id = " + SEEDED_ROLE_ID
                             + " ORDER BY permission_code")) {
            while (rs.next()) {
                codeToName.put(rs.getString(1), rs.getString(2));
            }
        }

        // 四码一对一改名：行数不变（UPDATE 不增不删），新码＋新显示名逐枚到位
        assertThat(codeToName).hasSize(PROVIDER_CODE_TO_ACCOUNT_NAME.size() + 1);
        for (Map.Entry<String, String> e : PROVIDER_CODE_TO_ACCOUNT_NAME.entrySet()) {
            String newCode = e.getKey().replace("model-provider", "provider-account");
            assertThat(codeToName).as("旧码 %s 应已改名为 %s", e.getKey(), newCode).containsKey(newCode);
            assertThat(codeToName.get(newCode)).isEqualTo(e.getValue());
            assertThat(codeToName).as("旧码 %s 不得残留", e.getKey()).doesNotContainKey(e.getKey());
        }

        // 对照码原样（WHERE 精确到 model-provider 前缀）
        assertThat(codeToName.get(CONTROL_CODE)).isEqualTo(CONTROL_NAME);

        // 菜单叶 270：id 不变、五列改到位、icon 沿用 carbon:gateway、sort 12 不变
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT menu_name, route_name, route_path, component, i18n_key, icon, sort_order, parent_id "
                             + "FROM sys_admin_menus WHERE id = 270")) {
            assertThat(rs.next()).isTrue();
            assertThat(rs.getString("menu_name")).isEqualTo("供应商账号");
            assertThat(rs.getString("route_name")).isEqualTo("aiplatform_provider_account");
            assertThat(rs.getString("route_path")).isEqualTo("/aiplatform/provider/account");
            assertThat(rs.getString("component")).isEqualTo("view.aiplatform_provider_account");
            assertThat(rs.getString("i18n_key")).isEqualTo("route.aiplatform_provider_account");
            assertThat(rs.getString("icon")).isEqualTo("carbon:gateway");
            assertThat(rs.getInt("sort_order")).isEqualTo(12);
            assertThat(rs.getLong("parent_id")).isEqualTo(82L);
        }
    }

    /** 再执行一次 V31 迁移脚本文本（去掉注释行、按分号切分）——幂等验证。 */
    private static void reexecuteV31Sql(Connection c) throws Exception {
        String resource = "/db/migration/V31__rename_model_provider_to_provider_account.sql";
        String sql;
        try (InputStream in = V31ProviderAccountRenameMigrationIntegrationTest.class.getResourceAsStream(resource)) {
            assertThat(in).as("迁移脚本 %s 应在 classpath", resource).isNotNull();
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        StringBuilder cleaned = new StringBuilder();
        for (String line : sql.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                cleaned.append(line).append('\n');
            }
        }
        try (Statement st = c.createStatement()) {
            for (String statement : cleaned.toString().split(";")) {
                if (!statement.isBlank()) {
                    st.execute(statement);
                }
            }
        }
    }
}
