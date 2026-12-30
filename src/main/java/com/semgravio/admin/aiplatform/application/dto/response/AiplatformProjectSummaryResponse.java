package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台项目清单条目——北向出口，逐字镜像 aiplatform {@code BackofficeProjectSummaryResponse}
 * （#159 项目域；#748 归属人四字段＋预览链接与容器状态三件，issue #164），无增删字段、无换型
 * （spec #160 忠实透传）。
 *
 * <p>类型口径：{@code id} 为 String（TSID 十进制串）；{@code type}/{@code status} 为 Integer
 * code + {@code typeName}/{@code statusName} 中文名（前端直读 *Name）；{@code status} 为派生态
 * （1=进行中 3=已归档，归档优先）+ {@code archived} 原始事实位。</p>
 *
 * <p>归属人四字段：{@code ownerAccountId}（稳定账号标识；访客项目为 null）、{@code ownerKind}
 * （1=账号 2=访客）+ {@code ownerKindName}、{@code ownerDisplayName}（访客或账号缺档为 null）。
 * {@code ownerExternalId} 已随平台最终契约删除。{@code previewUrl} 纯计算拼出（不探测容器、
 * 不触发唤醒；未生成过系统为 null）；{@code containerStatus}/{@code containerStatusName} 六档：
 * 1=未生成 2=启动中 3=已封存 4=休眠 5=运行中 6=异常。</p>
 *
 * @since 0.1.0
 */
public record AiplatformProjectSummaryResponse(

        /** 项目标识（TSID 十进制字符串） */
        String id,

        /** 项目名 */
        String name,

        /** 归属账号 id（稳定账号标识，后台账号读面 /api/backoffice/accounts/{accountId} 的寻址键；访客项目为 null） */
        @Schema(description = "归属账号 id（稳定账号标识，后台账号读面 /api/backoffice/accounts/{accountId} "
                + "的寻址键；访客项目为 null）", example = "1001")
        String ownerAccountId,

        /** 归属类型码（1=账号 2=访客） */
        @Schema(description = "归属类型码（1=账号 2=访客）", example = "1")
        Integer ownerKind,

        /** 归属类型名（账号／访客） */
        @Schema(description = "归属类型名（账号／访客）", example = "账号")
        String ownerKindName,

        /** 归属账号显示名（访客项目或账号缺档为 null） */
        @Schema(description = "归属账号显示名（访客项目或账号缺档为 null）", example = "文野")
        String ownerDisplayName,

        /** 项目类型（1=官网 2=电商） */
        Integer type,

        /** 项目类型名（provider 出口提供） */
        String typeName,

        /** 派生项目状态（1=进行中 3=已归档，归档优先） */
        Integer status,

        /** 派生状态名（provider 出口提供） */
        String statusName,

        /** 是否已归档（单向终点） */
        Boolean archived,

        /** 创建时间 */
        LocalDateTime createdAt,

        /** 更新时间（审计列） */
        LocalDateTime updatedAt,

        /** 「保持运行」开关状态（#740：true=开着（平台不自动休眠/封存）/ false=关（默认）） */
        Boolean keepRunning,

        /** 项目预览链接（#747）：按工作区 id 与预览配置纯计算拼出的绝对地址，不探测容器、不触发唤醒；
         * 项目未生成过系统（generatedAt 为空）为 null，其余状态都返回地址 */
        @Schema(description = "项目预览链接（#747）：按工作区 id 与预览配置纯计算拼出的绝对地址，不探测容器、"
                + "不触发唤醒；项目未生成过系统（generatedAt 为空）为 null，其余状态都返回地址",
                example = "http://10001.localhost/")
        String previewUrl,

        /** 容器状态码（#747，六档按固定判定顺序取首条命中）：1=未生成 2=启动中 3=已封存 4=休眠 5=运行中 6=异常 */
        @Schema(description = "容器状态码（#747，六档按固定判定顺序取首条命中）：1=未生成 2=启动中 3=已封存 "
                + "4=休眠 5=运行中 6=异常", example = "5")
        Integer containerStatus,

        /** 容器状态名（#747）：未生成／启动中／已封存／休眠／运行中／异常 */
        @Schema(description = "容器状态名（#747）：未生成／启动中／已封存／休眠／运行中／异常", example = "运行中")
        String containerStatusName
) {
}
