package com.semgravio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 管理后台网关启动类
 */
@SpringBootApplication
public class AdminApplication {
    public static void main(String[] args) {
        // 发布脚本的一次性迁移容器入口（见 MigrateLauncher），正常启动不进
        if (MigrateLauncher.isMigrateOnly(args)) {
            System.exit(MigrateLauncher.runMigrate(args));
        }
        SpringApplication.run(AdminApplication.class, args);
    }
}
