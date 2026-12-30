package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform {@code GET /api/backoffice/projects/{id}/keep-running-actions} 列表条目的 wire 镜像——
 * 与 aiplatform {@code BackofficeKeepRunningActionResponse}（#748，issue #164）字段同构。
 *
 * <p>行字段：{@code id}（动作记录 id，String TSID）；{@code action}（Integer code：1=打开 2=关闭）
 * + {@code actionName} 中文名；{@code note}（本次调用所附备注，可选、空白归一 null；重复打开/关闭
 * 同样留行）；{@code operatorId}/{@code operatorName}（操作者两肢，admin 侧 TSID 十进制字符串）；
 * {@code actedAt}（动作时间，新在前排序键）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformKeepRunningActionWireResponse(

        /** 动作记录 id */
        String id,

        /** 动作码（1=打开 2=关闭） */
        Integer action,

        /** 动作名（打开／关闭） */
        String actionName,

        /** 本次调用所附备注（可选，空白归一 null） */
        String note,

        /** 操作者标识（admin 侧 TSID 十进制字符串） */
        String operatorId,

        /** 操作者昵称 */
        String operatorName,

        /** 动作时间（业务时间，新在前排序键） */
        LocalDateTime actedAt
) {
}
