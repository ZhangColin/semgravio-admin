package com.semgravio.admin.integration;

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
 * V27「模型档位→模型配置」改名迁移的集成断言（issue #138，#137 阶段 1）：在一次性 schema 上
 * 用 Flyway 程序化把链跑到 <strong>V26</strong>，经 JDBC 插入绑了 {@code model-tier:*} 旧码的
 * 角色权限行（＋一行无关对照码），再推到 <strong>V27</strong>，断言：
 * <ul>
 *   <li>四枚旧码一对一改为 {@code model-config:*}，{@code permission_name} 同步换词
 *       （模型档位→模型配置）——「码按字符串落库绑角色，不改名即孤儿化」的直接证据；</li>
 *   <li>无关码（如 model-provider:*）不受波及——WHERE 条件精确；</li>
 *   <li>菜单叶 id=280 五列改到位且 id 不变——角色勾选不悬空；</li>
 *   <li>旧码零残留。</li>
 * </ul>
 *
 * <p>为什么单独写：常规测试库 {@code flyway.enabled=false}，而跑全链的
 * {@code AiplatformMenuSeedVisibilityIntegrationTest} 在 V27 之前库里<strong>没有</strong>绑旧码的
 * 行（V23 明示「无 role 种子行」、超管走 bypass）——V27 第一段 UPDATE 在既有自动化里命中 0 行，
 * 「改写存量绑定码值」的逻辑未被钉住。本测试补上这一面：真实 Flyway 迁移＋真实 UPDATE 语义。</p>
 *
 * <p>不起 Spring 上下文——纯 Flyway API＋JDBC，直连测试容器（25432）；schema 用后即删。</p>
 *
 * @since 0.1.0
 */
class V27ModelConfigRenameMigrationIntegrationTest {

    private static final String JDBC_URL = "jdbc:postgresql://localhost:25432/semgravio_test";
    private static final String DB_USER = "semgravio_test";
    private static final String DB_PASSWORD = "test123";
    private static final String SCHEMA = "v27_rename_check";

    /** V2 种子 SUPER_ADMIN 角色 id（code 唯一）——借用其 id 挂旧码权限行（不新建角色）。 */
    private static final long SEEDED_ROLE_ID = 1L;

    /** 旧码 → 期望新名（四码一对一；permission_name 以 V23 时 @RequirePermission 的 name 为准）。 */
    private static final Map<String, String> TIER_CODE_TO_CONFIG_NAME = new LinkedHashMap<>();
    static {
        TIER_CODE_TO_CONFIG_NAME.put("admin:aiplatform:model-tier:read", "AI 平台 / 模型配置查看");
        TIER_CODE_TO_CONFIG_NAME.put("admin:aiplatform:model-tier:create", "AI 平台 / 模型配置创建");
        TIER_CODE_TO_CONFIG_NAME.put("admin:aiplatform:model-tier:update", "AI 平台 / 模型配置维护");
        TIER_CODE_TO_CONFIG_NAME.put("admin:aiplatform:model-tier:delete", "AI 平台 / 模型配置删除");
    }

    /** 对照码：同前缀家族但不同域，V27 的 WHERE 不得波及。 */
    private static final String CONTROL_CODE = "admin:aiplatform:model-provider:read";
    private static final String CONTROL_NAME = "AI 平台 / 模型供应商查看";

    @BeforeAll
    static void migrateToV26AndSeedLegacyBindings() throws Exception {
        flywayTo("26").migrate();
        try (Connection c = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASSWORD)) {
            c.setSchema(SCHEMA);
            int id = 910_000_001;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO sys_admin_role_permissions (id, role_id, permission_code, permission_name) VALUES (?, ?, ?, ?)")) {
                for (Map.Entry<String, String> e : TIER_CODE_TO_CONFIG_NAME.entrySet()) {
                    String oldName = e.getValue().replace("模型配置", "模型档位");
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
            // 叶 280 在 V26 终态仍是旧名（V23 种）——前置事实
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT route_name FROM sys_admin_menus WHERE id = 280")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getString(1)).isEqualTo("aiplatform_model_tier");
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
    @DisplayName("V26→V27：绑了 model-tier:* 旧码的角色权限行一对一改为 model-config:*＋显示名换词，无关码不波及，旧码零残留")
    void given_legacyModelTierBindings_when_migrateV27_then_codesRenamedInPlaceAndOthersUntouched()
            throws Exception {
        flywayTo("27").migrate();

        try (Connection c = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASSWORD)) {
            c.setSchema(SCHEMA);
            Map<String, String> codeToName = new LinkedHashMap<>();
            int total;
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT permission_code, permission_name FROM sys_admin_role_permissions "
                                 + "WHERE role_id = " + SEEDED_ROLE_ID
                                 + " ORDER BY permission_code")) {
                while (rs.next()) {
                    codeToName.put(rs.getString(1), rs.getString(2));
                }
            }
            total = codeToName.size();

            // 四码一对一改名：行数不变（UPDATE 不增不删），新码＋新显示名逐枚到位
            assertThat(total).isEqualTo(TIER_CODE_TO_CONFIG_NAME.size() + 1);
            for (Map.Entry<String, String> e : TIER_CODE_TO_CONFIG_NAME.entrySet()) {
                String newCode = e.getKey().replace("model-tier", "model-config");
                assertThat(codeToName).as("旧码 %s 应已改名为 %s", e.getKey(), newCode).containsKey(newCode);
                assertThat(codeToName.get(newCode)).isEqualTo(e.getValue());
                assertThat(codeToName).as("旧码 %s 不得残留", e.getKey()).doesNotContainKey(e.getKey());
            }

            // 对照码原样（WHERE 精确到 model-tier 前缀）
            assertThat(codeToName.get(CONTROL_CODE)).isEqualTo(CONTROL_NAME);

            // 菜单叶 280：id 不变、五列改到位
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT menu_name, route_name, route_path, component, i18n_key "
                                 + "FROM sys_admin_menus WHERE id = 280")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getString("route_name")).isEqualTo("aiplatform_model_config");
                assertThat(rs.getString("menu_name")).isEqualTo("模型配置");
                assertThat(rs.getString("route_path")).isEqualTo("/aiplatform/model/config");
                assertThat(rs.getString("component")).isEqualTo("view.aiplatform_model_config");
                assertThat(rs.getString("i18n_key")).isEqualTo("route.aiplatform_model_config");
            }
        }
    }
}
