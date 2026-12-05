package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * aiplatform 版本详情的 wire 镜像——与 aiplatform {@code VersionDetailResponse}（#91/#93）
 * 字段同构：版本元数据＋{@code closing} 载荷位。<strong>closing 恒 null</strong>（版本与收尾卡
 * 的联接随收口成版提交退役——收尾卡内容在对话史 kind=5 条目）；{@code runId}＝成版 run 标识
 * （用户面版本携带，旧回滚版本为 null），回滚版本 {@code rollbackFrom} 锚定源版本。载荷位是
 * 开放对象，wire 上携带对象时 Map 逐字透传、BFF 不解读。
 *
 * @since 0.1.0
 */
public record AiplatformVersionDetailWireResponse(

        /** 成版 commit hash（hex 40 位） */
        String commitHash,

        /** commit 主题 */
        String subject,

        /** 成版 run 标识（旧回滚版本为 null） */
        String runId,

        /** 回滚锚定的源版本 commit hash（仅旧回滚版本携带，其余为 null） */
        String rollbackFrom,

        /** 成版时刻（git epoch 秒转 JVM 时区） */
        LocalDateTime committedAt,

        /** 收尾卡载荷位（恒 null；携带对象时 Map 逐字透传、BFF 不解读） */
        Map<String, Object> closing
) {
}
