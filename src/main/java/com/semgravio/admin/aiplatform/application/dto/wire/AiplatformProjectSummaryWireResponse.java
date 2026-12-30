package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform 项目清单条目的 wire 镜像——与 aiplatform {@code BackofficeProjectSummaryResponse}
 * （#159 项目域；#748 归属人四字段＋预览链接与容器状态三件，#164）字段同构。用于 Jackson
 * 反序列化 {@link com.cartisan.openapi.client.OpenApiClient} 响应，不与 aiplatform 内部 DTO 耦合。
 *
 * <p>类型口径（spec #62）：{@code id} 为 <strong>String</strong>（TSID 十进制串）；{@code type}/
 * {@code status}/{@code containerStatus} 为 <strong>Integer code</strong> + {@code *Name} 中文名
 * （provider 已配对，BFF 透传不做 code→中文映射）；{@code status} 为派生态（1=进行中 3=已归档，
 * 归档优先）+ {@code archived} 原始事实位。</p>
 *
 * <p>归属人四字段（平台最终契约）：{@code ownerAccountId}（稳定账号标识；访客项目为 null）、
 * {@code ownerKind}（1=账号 2=访客）+ {@code ownerKindName}、{@code ownerDisplayName}（访客或
 * 缺档为 null）。{@code ownerExternalId} 已随平台契约删除。{@code previewUrl} 为纯计算拼出的
 * 绝对地址（不探测容器、不触发唤醒；未生成过系统为 null）；{@code containerStatus} 六档：
 * 1=未生成 2=启动中 3=已封存 4=休眠 5=运行中 6=异常。</p>
 *
 * @since 0.1.0
 */
public record AiplatformProjectSummaryWireResponse(

        /** 项目标识（TSID 十进制字符串） */
        String id,

        /** 项目名 */
        String name,

        /** 归属账号 id（稳定账号标识；访客项目为 null） */
        String ownerAccountId,

        /** 归属类型码（1=账号 2=访客） */
        Integer ownerKind,

        /** 归属类型名（账号／访客） */
        String ownerKindName,

        /** 归属账号显示名（访客项目或账号缺档为 null） */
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

        /** 「保持运行」开关状态（#740：true=开着 / false=关，默认关） */
        Boolean keepRunning,

        /** 项目预览链接（#747）：按工作区 id 与预览配置纯计算拼出的绝对地址，不探测容器、不触发唤醒；
         * 项目未生成过系统为 null */
        String previewUrl,

        /** 容器状态码（#747 六档：1=未生成 2=启动中 3=已封存 4=休眠 5=运行中 6=异常） */
        Integer containerStatus,

        /** 容器状态名（#747） */
        String containerStatusName
) {
}
