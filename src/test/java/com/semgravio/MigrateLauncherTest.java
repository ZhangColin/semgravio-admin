package com.semgravio;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.UUID;

import org.junit.jupiter.api.Test;

/**
 * 发布脚本一次性迁移入口（MigrateLauncher）契约：{@code --migrate-only} 参数识别、
 * 无 web 起上下文跑迁移后的退出码（0＝迁移成功；非 0＝迁移失败，发布脚本据此中止、
 * 不启动新版本）。成功路径用独立 schema 全量迁移、结束即删；失败路径用指向不存在
 * 库的数据源 URL 触发连接失败，不造破坏性迁移。
 */
class MigrateLauncherTest {

    private static final String TEST_DB_URL = "jdbc:postgresql://localhost:25432/semgravio_test";
    private static final String TEST_DB_USER = "semgravio_test";
    private static final String TEST_DB_PASSWORD = "test123";

    @Test
    void given_migrateOnlyArg_when_isMigrateOnly_then_detectedOnlyWhenPresent() {
        assertThat(MigrateLauncher.isMigrateOnly()).isFalse();
        assertThat(MigrateLauncher.isMigrateOnly("--spring.profiles.active=test")).isFalse();
        assertThat(MigrateLauncher.isMigrateOnly("--migrate-only")).isTrue();
        assertThat(MigrateLauncher.isMigrateOnly("--spring.profiles.active=test", "--migrate-only")).isTrue();
    }

    @Test
    void given_reachableEmptySchema_when_runMigrate_then_exitsZero() throws Exception {
        String schema = "migrate_only_test_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        try {
            int exitCode = MigrateLauncher.runMigrate(
                    "--spring.profiles.active=test",
                    "--spring.datasource.url=" + TEST_DB_URL + "?currentSchema=" + schema,
                    "--spring.flyway.schemas=" + schema,
                    "--spring.flyway.default-schema=" + schema);

            assertThat(exitCode).isZero();
        } finally {
            dropSchema(schema);
        }
    }

    @Test
    void given_unreachableDatabase_when_runMigrate_then_exitsNonZero() {
        int exitCode = MigrateLauncher.runMigrate(
                "--spring.profiles.active=test",
                "--spring.datasource.url=jdbc:postgresql://localhost:25432/no_such_db_migrate_drill");

        assertThat(exitCode).isNotZero();
    }

    private static void dropSchema(String schema) throws Exception {
        try (Connection connection = DriverManager.getConnection(TEST_DB_URL, TEST_DB_USER, TEST_DB_PASSWORD);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }
}
