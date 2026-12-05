package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台版本序列单条——北向出口，逐字镜像 aiplatform {@code VersionResponse}（#91/#93，#626
 * 增三个标记字段），无增删字段、无换型（spec #62 忠实透传）。正本＝容器内 git log：每轮生成
 * 探活通过即自动记一个用户面版本；run 版本与回滚版本同形互斥。
 *
 * <p>三个标记字段：{@code versionNo}＝版本号 vN（旧回滚版本为 null）；{@code current}＝序列
 * 首条＝最新交付；{@code confirmed}＝项目确认指针所指、已用于签约（下单时冻结为订单的
 * confirmedVersionNo；未确认过为 false）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformVersionResponse(

        /** 成版 commit hash（hex 40 位） */
        String commitHash,

        /** commit 主题 */
        String subject,

        /** 版本号 vN（每轮生成探活通过即自动记一个用户面版本；旧回滚版本为 null） */
        @Schema(description = "版本号（vN）——每轮生成探活通过即自动记一个用户面版本；旧回滚版本为 null",
                example = "2")
        Integer versionNo,

        /** 成版 run 标识（旧回滚版本为 null） */
        String runId,

        /** 回滚锚定的源版本 commit hash（仅旧回滚版本携带，其余为 null） */
        String rollbackFrom,

        /** 成版时刻 */
        LocalDateTime committedAt,

        /** 当前版（序列首条＝最新交付） */
        @Schema(description = "当前版——序列首条＝最新交付", example = "true")
        boolean current,

        /** 已确认（项目确认指针所指、已用于签约；换选后标记随移，未确认过为 false） */
        @Schema(description = "已确认——项目确认指针所指、已用于签约（下单时冻结为订单的 confirmedVersionNo；"
                + "换选后标记随移，未确认过为 false）", example = "false")
        boolean confirmed
) {
}
