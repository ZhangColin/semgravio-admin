package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;
import java.util.List;

/**
 * aiplatform 平台账号清单行的 wire 镜像——与 aiplatform {@code BackofficeAccountSummaryResponse}
 * （#745，GET /api/backoffice/accounts）字段同构：稳定寻址键 accountId、显示名、全部登录标识、
 * 语言、注册时间、账户池余额与名下项目数。只列平台账号（idn_accounts），不含访客。
 *
 * @param accountId        账号标识（TSID 十进制字符串）
 * @param displayName      显示名
 * @param loginIdentifiers 登录标识列表（可多条）
 * @param language         界面语言偏好（zh／en；未设置过为 null）
 * @param createdAt        建档时间
 * @param balance          账户池余额（分；无池为 0）
 * @param projectCount     名下项目数（含已归档）
 */
public record AiplatformUserSummaryWireResponse(
        String accountId,
        String displayName,
        List<AiplatformLoginIdentifierWireResponse> loginIdentifiers,
        String language,
        LocalDateTime createdAt,
        long balance,
        long projectCount
) {
}
