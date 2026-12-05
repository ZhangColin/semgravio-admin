package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台智能体配置变更留痕读面行——北向出口，逐字镜像 aiplatform
 * {@code BackofficeAgentConfigTraceResponse}（#251 留痕回滚）：一次实际变更的前后全量值快照
 * （old&#42;/new&#42; 对）＋操作者＋时刻。
 *
 * <p>每痕＝一次实际变更（同值幂等重写不落痕——时间线里没有假变更）；按时间倒序（最近先，
 * provider 定死排序）。append-only——留痕不随任何动作删除。回滚＝把某痕旧值快照经 PUT 写回
 * （即一次新变更、留新痕，不做版本树）——old&#42; 件即写回依据。old&#42;/new&#42; 的 prompt/
 * 配置两件可空（null＝该侧即缺省回落）；开关件 provider 恒在场。边缘调用点留痕行同形复用
 * （/edge/{edgeKey}/traces——边缘行配置列之外快照件恒缺省态：prompt null、两开关恒 true）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformAgentConfigTraceResponse(

        @Schema(description = "留痕标识（TSID 十进制串）")
        String id,

        @Schema(description = "变更前 systemPrompt（null＝此前即缺省回落——回滚即把此值写回）")
        String oldSystemPrompt,

        @Schema(description = "变更前模型配置（null＝此前即缺省回落）")
        String oldModelConfigKey,

        @Schema(description = "变更前联网搜索开关")
        boolean oldWebSearchEnabled,

        @Schema(description = "变更前网页抓取开关")
        boolean oldFetchUrlEnabled,

        @Schema(description = "变更后 systemPrompt（null＝本次清空回落枚举默认）")
        String newSystemPrompt,

        @Schema(description = "变更后模型配置（null＝本次清空回落）")
        String newModelConfigKey,

        @Schema(description = "变更后联网搜索开关")
        boolean newWebSearchEnabled,

        @Schema(description = "变更后网页抓取开关")
        boolean newFetchUrlEnabled,

        @Schema(description = "变更操作者 id", example = "700200")
        String operatorId,

        @Schema(description = "变更操作者名（直读展示）", example = "运营·技能管理员")
        String operatorName,

        @Schema(description = "变更动作时刻（留痕生成时刻——读面按此时间倒序，最近先）")
        LocalDateTime operatedAt
) {
}
