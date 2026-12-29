package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.Instant;

/**
 * AI 平台时段规则行响应——北向出口，逐字镜像 aiplatform {@code TimeBandRuleResponse}
 * （#497／ADR-0044 峰谷 1/4）：通道 × 时段带 × 星期口径 × UTC 窗口 × 生效区间＋操作者。
 * 清单行/开行回执/停用回执共形；改窗回执的 closed/opened 行元素亦本形。
 *
 * <p>{@code effectiveTo} 为 null 即当前行，历史行含区间两端。行操作者两列＝该行最近管理
 * 动作（开行/改窗落新行、停用落被关行）的留痕；存量行/早期种子行可为 null。平台 #755 起
 * 写口操作者两头必填（缺任一 400 METER_023），新落行两列恒有值。
 * 窗不跨午夜（startMinute &lt; endMinute——跨午夜拆两行，服务端拦 METER_013）。</p>
 *
 * @param id            规则行标识（TSID 十进制字符串）
 * @param provider      模型提供方（匹配键）
 * @param band          时段带 code（1=峰 2=谷）
 * @param bandName      时段带名（直读展示）
 * @param dayMask       星期口径 bitmask（ISO 周序 Mon=1…Sun=64）
 * @param dayMaskName   星期口径直读名（连续段压缩：31→「周一至周五」）
 * @param startMinute   UTC 窗口起点（含）
 * @param endMinute     UTC 窗口终点（不含）
 * @param effectiveFrom 生效起点（含）
 * @param effectiveTo   生效终点（不含；null = 当前行）
 * @param operatorId    操作者标识（该行最近管理动作留痕；存量行/早期种子行为 null）
 * @param operatorName  操作者昵称（直读展示；同上）
 */
public record AiplatformTimeBandRuleResponse(
        String id,
        String provider,
        Integer band,
        String bandName,
        Integer dayMask,
        String dayMaskName,
        Integer startMinute,
        Integer endMinute,
        Instant effectiveFrom,
        Instant effectiveTo,
        String operatorId,
        String operatorName
) {
}
