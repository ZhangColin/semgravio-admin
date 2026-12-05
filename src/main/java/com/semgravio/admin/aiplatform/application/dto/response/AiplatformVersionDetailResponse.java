package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台版本详情——北向出口，逐字镜像 aiplatform {@code VersionDetailResponse}（#91/#93），
 * 无增删字段、无换型（spec #62 忠实透传）。版本元数据＋{@code closing} 载荷位——<strong>恒为
 * null</strong>：版本与收尾卡的联接随收口成版提交退役，收尾卡内容看对话史 kind=5 条目。
 * {@code runId}＝成版 run 标识（用户面版本携带；旧回滚版本为 null）；{@code rollbackFrom} 锚定
 * 源版本（仅旧回滚版本携带）。
 *
 * @since 0.1.0
 */
public record AiplatformVersionDetailResponse(

        /** 成版 commit hash（hex 40 位） */
        String commitHash,

        /** commit 主题 */
        String subject,

        /** 成版 run 标识（旧回滚版本为 null） */
        String runId,

        /** 回滚锚定的源版本 commit hash（仅旧回滚版本携带，其余为 null） */
        String rollbackFrom,

        /** 成版时刻 */
        LocalDateTime committedAt,

        /** 收尾卡载荷位（恒为 null——版本不挂收尾卡，收尾卡内容看对话史 kind=5 条目） */
        @Schema(description = "收尾卡载荷位，恒为 null——版本不挂收尾卡（收尾卡内容看对话史 kind=5 条目）")
        Map<String, Object> closing
) {
}
