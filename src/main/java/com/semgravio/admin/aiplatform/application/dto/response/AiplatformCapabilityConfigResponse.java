package com.semgravio.admin.aiplatform.application.dto.response;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台能力配置清单行——北向出口，逐字镜像 aiplatform
 * {@code BackofficeCapabilityConfigResponse}（#708；父 spec #149 阶段 3，issue #152）：每项
 * 独立接口类能力一份全平台共用的候选队列（priority 升序＝队列序，首位即首选，含停用行）。
 * 固定能力键 {@code web_search} 联网搜索、{@code web_fetch} 网页抓取。
 *
 * @since 0.1.0
 */
public record AiplatformCapabilityConfigResponse(

        /** 独立接口类能力键 */
        @Schema(description = "独立接口类能力键", example = "web_search")
        String capabilityKey,

        /** 能力展示名 */
        @Schema(description = "能力展示名", example = "联网搜索")
        String displayName,

        /** 候选队列（priority 升序＝队列序，含停用行；空＝无可用供应商） */
        @Schema(description = "候选队列（priority 升序＝队列序，含停用行；空＝无可用供应商）")
        List<AiplatformCapabilityCandidateResponse> candidates
) {
}
