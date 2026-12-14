package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 余额提醒收件邮箱修改命令体的 wire 镜像——与 aiplatform
 * {@code ProviderBalanceAlertSettingsCommand}（#723）字段同构：单字段 {@code recipientEmail}。
 * null／空＝清空（只提示不发邮件，null 出站在场由全局 Jackson 保真）；格式校验归
 * provider（400 PRJ_108）、操作者头由框架自动透传（缺头 400 PRJ_034）。
 *
 * @param recipientEmail 低余额提醒收件邮箱（全平台一个；空＝清空）
 */
public record AiplatformProviderAccountBalanceAlertSettingsWireRequest(
        String recipientEmail
) {
}
