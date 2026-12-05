package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.Instant;

/**
 * aiplatform 向量服务健康读面的 wire 镜像——与 aiplatform {@code BackofficeVectorHealthResponse}
 * （#639）字段同构三件：当次探活结果（可用／不可用、检查时间、耗时毫秒）。
 *
 * <p>{@code elapsedMs} 为 primitive long——cartisan-web 的 JacksonConfiguration 对
 * {@code Long.class} 与 {@code Long.TYPE} 均注册 ToStringSerializer，故 provider 出参
 * 与本服务北向出口同为 JSON string。探活走服务已有健康路径、短超时；探活失败
 * 不影响检索或入库——读面只反映当次探活。</p>
 *
 * @param available 服务是否可用（当次探活结果）
 * @param checkedAt 检查时间
 * @param elapsedMs 探活耗时（毫秒）
 * @since 0.1.0
 */
public record AiplatformVectorHealthWireResponse(
        boolean available,
        Instant checkedAt,
        long elapsedMs) {
}
