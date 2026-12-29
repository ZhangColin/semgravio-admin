package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台项目「保持运行」开关操作记录条目——北向出口，逐字镜像 aiplatform
 * {@code BackofficeKeepRunningActionResponse}（GET /api/backoffice/projects/{id}/keep-running-actions，
 * #748，issue #164）：id、action（1=打开 2=关闭）+ actionName、note、operatorId/operatorName、actedAt。
 *
 * @since 0.1.0
 */
public record AiplatformKeepRunningActionResponse(

        /** 动作记录 id */
        @Schema(description = "动作记录 id（TSID 十进制字符串）", example = "700200")
        String id,

        /** 动作码（1=打开 2=关闭） */
        @Schema(description = "动作码（1=打开 2=关闭）", example = "1")
        Integer action,

        /** 动作名（打开／关闭） */
        @Schema(description = "动作名（打开／关闭）", example = "打开")
        String actionName,

        /** 本次调用所附备注（可选，空白归一 null；重复打开/关闭同样留行） */
        @Schema(description = "本次调用所附备注（可选，空白归一 null；重复打开/关闭同样留行）",
                example = "给客户A演示")
        String note,

        /** 操作者标识（admin 侧 TSID 十进制字符串） */
        @Schema(description = "操作者标识（admin 侧 TSID 十进制字符串）", example = "700100")
        String operatorId,

        /** 操作者昵称 */
        @Schema(description = "操作者昵称", example = "运营·小刘")
        String operatorName,

        /** 动作时间（业务时间，新在前排序键） */
        @Schema(description = "动作时间（业务时间，新在前排序键）", example = "2026-12-29T10:00:00")
        LocalDateTime actedAt
) {
}
