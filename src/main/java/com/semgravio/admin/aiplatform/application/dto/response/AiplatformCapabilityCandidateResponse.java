package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台能力候选队列读面行——北向出口，逐字镜像 aiplatform
 * {@code BackofficeCapabilityCandidateResponse}（#708；父 spec #149 阶段 3，issue #152）：
 * 候选队列读面与增/改/删三写口回执同形＝<strong>整队列</strong>（List 按 priority 升序）。
 *
 * <p>每项独立接口类能力一份全平台共用的候选队列：{@code priority} 升序＝队列序、首位即首选、
 * 含停用行（启停过滤是装配语义，读面不剔除）。候选行＝队列序/供应商账号行键/{@code vendor}
 * 归一供应商依据/{@code baseUrl}/{@code apiKeyMasked} 掩码忠实透传/行级启停＋最近写者。</p>
 *
 * @since 0.1.0
 */
public record AiplatformCapabilityCandidateResponse(

        /** 队列序（小者先；首位即首选） */
        @Schema(description = "队列序（小者先；首位即首选）", example = "1")
        int priority,

        /** 供应商账号行键 */
        @Schema(description = "供应商账号行键", example = "deepseek")
        String providerKey,

        /** 归一供应商（决定用哪份供应商实现） */
        @Schema(description = "归一供应商（决定用哪份供应商实现）", example = "deepseek")
        String vendor,

        /** 账号行 baseUrl */
        @Schema(description = "账号行 baseUrl", example = "https://api.deepseek.com")
        String baseUrl,

        /** 账号行 apiKey 掩码形（尾 4 位；null＝未配置） */
        @Schema(description = "账号行 apiKey 掩码形（尾 4 位；null＝未配置）", example = "****ab12")
        String apiKeyMasked,

        /** 行级启停（false＝读面保留但不参调用） */
        @Schema(description = "行级启停（false＝读面保留但不参调用）")
        boolean enabled,

        /** 最近写者 id（null＝种子/迁移写入） */
        @Schema(description = "最近写者 id（null＝种子/迁移写入）", example = "700220")
        String operatorId,

        /** 最近写者名（直读展示） */
        @Schema(description = "最近写者名（直读展示）", example = "运营·能力配置管理员")
        String operatorName,

        /** 最近写入时刻 */
        @Schema(description = "最近写入时刻")
        LocalDateTime updatedAt
) {
}
