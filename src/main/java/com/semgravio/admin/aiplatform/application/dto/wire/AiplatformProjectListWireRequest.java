package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform {@code GET /api/backoffice/projects} 列表查询的 wire 请求——BFF 出站多维过滤的载荷形状。
 *
 * <p>与北向 {@link com.semgravio.admin.aiplatform.application.dto.query.AiplatformProjectQuery}
 * 字段同构，由 {@code AiplatformProjectAppService} 映射。独立成 wire 类型，是为了让 infrastructure
 * {@link com.semgravio.admin.aiplatform.infrastructure.AiplatformClient} 只依赖 wire 层
 * （query DTO 是应用层内部概念，不应被基础设施 import——payment/订单同款约定）。</p>
 *
 * <p>{@code status} 为<strong>单选</strong> Integer code（1=进行中 3=已归档），单值直传——
 * 无订单域的逗号拼接（多选拼接只在多选维度存在）。#164 起删 {@code externalId}：归属筛选改
 * {@code ownerAccountId}（精确）；新增 {@code keyword}（项目名或所属用户显示名包含匹配）、
 * {@code containerStatus}（1–6 六档）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformProjectListWireRequest(

        /** 状态三档单选（1=进行中 3=已归档）；null = 全部（归档项目缺省含） */
        Integer status,

        /** 创建时间下界（含，ISO-8601） */
        LocalDateTime createdFrom,

        /** 创建时间上界（含，ISO-8601） */
        LocalDateTime createdTo,

        /** 归属账号 id 精确（查无/非数值＝空清单 200） */
        String ownerAccountId,

        /** 项目 id 精确（TSID 十进制；查无/非数值＝空清单 200） */
        String projectId,

        /** 保持运行开关筛选（true=只看开着 / false=只看关闭；null = 全部，不携带） */
        Boolean keepRunning,

        /** 关键字（项目名或所属用户显示名包含匹配，不匹配登录标识） */
        String keyword,

        /** 容器状态（1=未生成 2=启动中 3=已封存 4=休眠 5=运行中 6=异常；非法码 400 原样透传） */
        Integer containerStatus
) {
}
