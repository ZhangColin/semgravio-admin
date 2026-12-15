package com.semgravio.admin.aiplatform.application.dto.wire;

import java.util.List;

/**
 * aiplatform 模型配置创建命令体的 wire 镜像——与 aiplatform
 * {@code ModelConfigCreateCommand}（#554 改名，#370 深度思考开关）字段同构：语义键随体
 * （已存在 409 PRJ_068）、所属通道必须已有行（PRJ_071——先建通道再挂配置）、实际模型名
 * 必填（PRJ_070）、显示名可空（＝回落语义键）、enabled 缺省 true、thinkingEnabled 缺省
 * false（显式关——不配置不默认拖慢首 token）、inputModalities 支持输入模态（#711：未填/
 * 空数组＝当作不支持看图）。
 *
 * <p>字段合法性（语义键唯一、通道存在性、modelName 必填、操作者缺头 400 PRJ_034）由
 * provider 聚合守卫裁决，BFF 不代判不代填——同
 * {@link AiplatformProviderAccountCreateWireRequest} 形制。{@code enabled}/
 * {@code thinkingEnabled} 为 Boolean 装箱（与 provider 命令同型）——null 出站在场＝
 * provider 缺省。</p>
 *
 * @param configKey       配置语义键（运营短名——引用腿）
 * @param providerKey     所属通道键（必须已存在）
 * @param modelName       实际模型名（必填）
 * @param displayName     运营显示名（null/空白＝回落语义键）
 * @param enabled         启用态（缺省 true）
 * @param thinkingEnabled 深度思考开关（缺省 false）
 * @param inputModalities 支持输入模态（#711：如 ["text","image"]；未填/空＝当作不支持）
 */
public record AiplatformModelConfigCreateWireRequest(
        String configKey,
        String providerKey,
        String modelName,
        String displayName,
        Boolean enabled,
        Boolean thinkingEnabled,
        List<String> inputModalities
) {
}
