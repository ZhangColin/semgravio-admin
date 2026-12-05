package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台边缘调用点配置读面——北向出口，逐字镜像 aiplatform
 * {@code BackofficeEdgeModelConfigResponse}（#366 边缘调用点同表收编）：边缘调用点（一次性
 * 轻调用）的模型配置生效值＋覆盖标记＋缺省预览＋最近写者。GET 读面与 PUT 回执同形（provider
 * 写入后重读同一视图）。
 *
 * <p>与两座智能体读面（{@code AiplatformAgentConfigResponse}）同机制不同值面——边缘点仅模型
 * 配置键（无 systemPrompt/工具开关），字段名对齐两座面（admin 侧同一渲染件可复用）。
 * modelConfigKey 语义＝<strong>模型配置语义键</strong>（ADR-0031）；写口即时校验同两座口径
 * （非空须在模型配置面有行且启用——缺行 400 PRJ_074、停用 400 PRJ_075）。寻址稳定键四把：
 * naming=项目取名 / compaction=上下文压缩 / classification=入口分类 / refinement=候选经验提炼
 * （缺省配置键全部 flash——一次性轻调用不默认占用较重的配置）；未知键 404 PRJ_064（admin
 * 字符串透传不预校验）。无覆盖行＝全回落（覆盖标记 false、写者两肢与 updatedAt null 如实出
 * JSON null）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformEdgeModelConfigResponse(

        @Schema(description = "边缘点稳定键（naming=项目取名 / compaction=上下文压缩 / "
                + "classification=入口分类 / refinement=候选经验提炼；未知键 404 PRJ_064＝"
                + "数字业务码 4064）", example = "naming")
        String agentKey,

        @Schema(description = "展示名", example = "项目取名")
        String agentName,

        @Schema(description = "生效模型配置键（ADR-0031 语义键，如 flash/pro——库覆盖值或"
                + "代码缺省，对照 modelConfigKeyOverridden 知来源）", example = "flash")
        String modelConfigKey,

        @Schema(description = "模型配置是否库覆盖值（true＝覆盖；false＝代码缺省 flash）")
        boolean modelConfigKeyOverridden,

        @Schema(description = "代码缺省模型配置（清空覆盖即落此值）", example = "flash")
        String defaultModelConfigKey,

        @Schema(description = "最近写者 id（admin 侧 TSID；null＝从未配置）", example = "700210")
        String operatorId,

        @Schema(description = "最近写者名（直读展示）", example = "运营·智能体管理员")
        String operatorName,

        @Schema(description = "最近写入时刻（null＝从未配置）")
        LocalDateTime updatedAt
) {
}
