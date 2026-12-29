package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;
import java.util.List;

/**
 * aiplatform 平台账号详情的 wire 镜像——与 aiplatform {@code BackofficeAccountDetailResponse}
 * （#745，GET /api/backoffice/accounts/{accountId}）字段同构：清单字段全量＋进行中/已归档项目数。
 *
 * @param accountId            账号标识（TSID 十进制字符串）
 * @param displayName          显示名
 * @param loginIdentifiers     登录标识列表（可多条）
 * @param language             界面语言偏好（zh／en；未设置过为 null）
 * @param createdAt            建档时间
 * @param balance              账户池余额（分；无池为 0）
 * @param projectCount         名下项目数（含已归档）
 * @param activeProjectCount   进行中项目数（未归档）
 * @param archivedProjectCount 已归档项目数
 */
public record AiplatformUserDetailWireResponse(
        String accountId,
        String displayName,
        List<AiplatformLoginIdentifierWireResponse> loginIdentifiers,
        String language,
        LocalDateTime createdAt,
        long balance,
        long projectCount,
        long activeProjectCount,
        long archivedProjectCount
) {
}
