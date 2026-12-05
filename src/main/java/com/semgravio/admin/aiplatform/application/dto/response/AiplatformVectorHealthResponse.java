package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 向量服务健康响应（BFF 北向出口）——逐字镜像 aiplatform {@code BackofficeVectorHealthResponse}
 * （issue #145，#137 阶段 8——provider #639）：当次探活结果——可用／不可用、检查时间、耗时。
 * 探活走服务已有健康路径、短超时；探活失败不影响检索或入库——读面只反映当次探活，
 * 命中为空时可据此一眼区分「真没有」与「服务挂了」。
 *
 * @since 0.1.0
 */
public record AiplatformVectorHealthResponse(

        /** 服务是否可用（当次探活结果——探活失败只报不可用，不影响检索或入库） */
        @Schema(description = "向量服务是否可用（当次探活结果——探活失败只报不可用，"
                + "不影响检索或入库）")
        boolean available,

        /** 检查时间 */
        Instant checkedAt,

        /** 探活耗时（毫秒；long——cartisan-web 对 Long/long 均注册 ToStringSerializer，出 JSON string） */
        long elapsedMs
) {
}
