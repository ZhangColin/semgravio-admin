package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台候选队列读面行——北向出口，逐字镜像 aiplatform {@code BackofficeModelConfigCandidateResponse}
 * （#559；父 spec #137 阶段 2，issue #139）：GET 清单、POST 增、PUT 改、DELETE 删四端点回执
 * 同形＝<strong>整队列</strong>（List 按 priority 升序，编排结果一次可见）。
 *
 * <p>候选＝模型配置子资源，候选身份＝{@code providerKey}×{@code modelName}（通道×实际模型名，
 * 队列内唯一——同故障物理单元无备胎价值）。队列序 {@code priority} 小者先、主备＝队列前两名；
 * 配置行现列恒＝队列头（priority 1 镜像不变式）。{@code enabled} 行级启停与配置行启停正交
 * （false＝读面剔除不参队；清单含停用行如实呈现）。{@code priority}/{@code enabled} 为原生
 * int/boolean（provider 恒在场），admin 同型镜像。</p>
 *
 * @since 0.1.0
 */
public record AiplatformModelConfigCandidateResponse(

        /** 队列序（小者先；主备＝队列前两名；配置行现列恒＝队列头） */
        @Schema(description = "队列序（小者先——主备＝队列前两名；配置行现列恒＝队列头 priority 1 镜像不变式）",
                example = "2")
        int priority,

        /** 通道键（切换单元＝故障物理单元：endpoint×账号 key） */
        @Schema(description = "通道键（切换单元＝故障物理单元：endpoint×账号 key——候选身份＝通道×"
                + "实际模型名，队列内唯一）", example = "deepseek-2")
        String providerKey,

        /** 实际模型名（计量/单价行匹配腿） */
        @Schema(description = "实际模型名（计量/单价行匹配腿）", example = "deepseek-flash")
        String modelName,

        /** 行级启停（false＝读面剔除不参队；与配置行启停正交） */
        @Schema(description = "行级启停（false＝读面剔除不参队，装配跳过该候选；与配置行启停正交——"
                + "清单含停用行如实呈现，启停过滤是装配语义）")
        boolean enabled,

        /** 最近写者 id（null＝种子/迁移写入） */
        @Schema(description = "最近写者 id（admin 侧 TSID 十进制串；null＝种子/迁移写入——配置无候选"
                + "行时配置行现列即隐式首选候选）", example = "700214")
        String operatorId,

        /** 最近写者名（直读展示） */
        @Schema(description = "最近写者名（直读展示）", example = "运营·候选队列管理员")
        String operatorName,

        /** 最近写入时刻 */
        @Schema(description = "最近写入时刻")
        LocalDateTime updatedAt
) {
}
