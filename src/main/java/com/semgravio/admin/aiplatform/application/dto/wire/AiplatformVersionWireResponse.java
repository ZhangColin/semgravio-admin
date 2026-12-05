package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform 版本序列单条的 wire 镜像——与 aiplatform {@code VersionResponse}（#91/#93，#626
 * 增三个标记字段）字段同构：正本＝容器内 git log（无库表），每轮生成探活通过即自动记一个
 * 用户面版本。run 版本与回滚版本同形互斥：run 版本 {@code runId} 非空、{@code rollbackFrom}
 * 为 null；回滚版本反之。
 *
 * <p>三个标记字段：{@code versionNo}＝版本号 vN（用户面版本携带、旧回滚版本为空）；
 * {@code current}＝序列首条（最新交付）；{@code confirmed}＝项目确认指针所指的那一版
 * （已用于签约——下单时冻结为订单的 confirmedVersionNo，换选后标记随移，未确认过为 false）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformVersionWireResponse(

        /** 成版 commit hash（hex 40 位） */
        String commitHash,

        /** commit 主题 */
        String subject,

        /** 版本号 vN（用户面版本携带；旧回滚版本为 null） */
        Integer versionNo,

        /** 成版 run 标识（用户面版本携带；旧回滚版本为 null） */
        String runId,

        /** 回滚锚定的源版本 commit hash（仅旧回滚版本携带，其余为 null） */
        String rollbackFrom,

        /** 成版时刻（git epoch 秒转 JVM 时区） */
        LocalDateTime committedAt,

        /** 当前版（序列首条＝最新交付） */
        boolean current,

        /** 已确认（项目确认指针所指、已用于签约） */
        boolean confirmed
) {
}
