package com.semgravio;

import com.cartisan.data.jpa.config.CartisanDataJpaAutoConfiguration;
import java.util.Arrays;
import java.util.stream.Stream;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * 发布脚本的一次性迁移入口（对齐 aiplatform #725）：Flyway 迁移从「应用启动自跑」
 * 改为发布脚本独立一步——发布时以一次性容器执行本入口（即抛即弃），启动参数
 * {@code --migrate-only} 触发：只起「数据源＋Flyway」瘦上下文（迁移在上下文
 * 刷新期由 Flyway 完成），退出码即迁移成败，发布脚本据此决定是否启动新版本。
 * 应用正常启动不带该参数，路径不变。
 *
 * <p><b>不能起完整上下文</b>：旧版本此刻仍在对外服务，迁移容器不该带起业务组件或
 * web 端口。瘦上下文只有 {@link MigrationOnlyContext} 导入的自动配置，无业务组件、
 * 无调度线程。</p>
 */
final class MigrateLauncher {

    private static final String MIGRATE_ONLY = "--migrate-only";
    /** 迁移入口自带开启参数（命令行优先级最高，压过 prod profile 的 spring.flyway.enabled=false）。 */
    private static final String FLYWAY_ENABLED_ARG = "--spring.flyway.enabled=true";

    private MigrateLauncher() {
    }

    /** 主入口分流判断：是否进入一次性迁移模式（发布容器专用，正常启动恒假）。 */
    static boolean isMigrateOnly(String... args) {
        return Arrays.asList(args).contains(MIGRATE_ONLY);
    }

    /**
     * 跑迁移并返回退出码：0＝Flyway 在上下文刷新期执行成功；非 0＝任何失败
     * （错误详情已打印到 stderr）。自带参数 {@code --migrate-only} 不是 Spring
     * 属性，不透传。
     *
     * <p>连接池必须干脆失败：Druid 缺省 {@code max-wait=-1}（无限等），数据库不可达时
     * 主线程会永远停在池里等连接。这里给迁移路径一个 10s 的兜底上限——只是缺省，
     * 调用方显式配置（命令行/env/yml）照常覆盖
     * （{@link SpringApplicationBuilder#properties} 的缺省属性优先级最低）。</p>
     */
    static int runMigrate(String... args) {
        String[] passArgs = Stream.concat(
                        Arrays.stream(args).filter(arg -> !MIGRATE_ONLY.equals(arg)),
                        Stream.of(FLYWAY_ENABLED_ARG))
                .toArray(String[]::new);
        try (ConfigurableApplicationContext ignored = new SpringApplicationBuilder(MigrationOnlyContext.class)
                .web(WebApplicationType.NONE)
                .properties("spring.datasource.druid.max-wait=10000")
                .run(passArgs)) {
            System.out.println("迁移完成");
            return 0;
        } catch (RuntimeException failure) {
            System.err.println("迁移失败：" + failure);
            return 1;
        }
    }

    /**
     * 迁移专用瘦上下文：只装自动配置（数据源＋Flyway），不扫描业务组件。
     * JPA 三件排除（不让 Hibernate 扫全部实体建 EntityManagerFactory——cartisan
     * 的 JPA 审计自动配置依赖 jpaMappingContext，一并排除）；web 自动配置在
     * {@link WebApplicationType#NONE} 下本不生效。配置属性（spring.flyway.*／
     * spring.datasource.*）照常由 application*.yml 与 env 供给，与完整启动同源。
     *
     * <p><b>刻意不加 @Configuration</b>：它在主应用的组件扫描包内——带了
     * @Configuration 会被主应用当配置类加载（exclude 会把主应用的 JPA 也一并排除）。
     * 只作 {@link SpringApplicationBuilder} 的 source 显式传入。</p>
     */
    @EnableAutoConfiguration(exclude = {
        HibernateJpaAutoConfiguration.class,
        JpaRepositoriesAutoConfiguration.class,
        CartisanDataJpaAutoConfiguration.class
    })
    static class MigrationOnlyContext {
    }
}
