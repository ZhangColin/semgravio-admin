package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigInteger;
import java.time.LocalDate;

/**
 * aiplatform 审核记录按周计数 wire 响应行——与 aiplatform
 * {@code BackofficeSafetyRecordWeeklyCountResponse}（#715）字段同构：四类审核记录按周一起始
 * 的 UTC 周与类型计数，data 为裸 List（按周倒序、同周按类型升序；无数据为空数组）。
 *
 * <p>{@code type} 为数字 1–4（1=用户的话被挡下、2=回答或图片被拦、3=超限后不带审核重发、
 * 4=供应商不支持所以没审核）；{@code weekStart} 为"YYYY-MM-DD"（UTC 周一起始日）；
 * {@code count} 为 int64 JSON number——用 BigInteger 承接可避免 cartisan-web 全局
 * {@code Long/long → ToStringSerializer} 把它序列化为字符串。</p>
 *
 * @param type      审核记录类型 code（1–4）
 * @param weekStart 周起始日（UTC 周一起始，YYYY-MM-DD）
 * @param count     该周该类型审核记录条数（int64 JSON number）
 */
public record AiplatformSafetyRecordWeeklyCountWireResponse(
        Integer type,
        LocalDate weekStart,
        BigInteger count
) {
}
