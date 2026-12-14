package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;
import java.util.List;

/**
 * aiplatform 模型配置 wire 响应——与 aiplatform
 * {@code BackofficeModelConfigResponse}（#554 改名，#370 深度思考开关）字段同构：GET 清单/
 * 单行、POST 创建、PUT 更新回执同形。
 *
 * <p>配置＝语义键（{@code configKey} 引用腿——绑定面绑定的值）→实际模型名＋所属通道＋
 * 显示名＋启用态＋深度思考开关＋支持输入模态（清单 {@code enabled=true} 键集＝绑定下拉
 * 数据源与改配置写口即时校验放行值域）。{@code displayName} null＝回落语义键展示；
 * {@code enabled}/{@code thinkingEnabled} 为原生 boolean（provider 恒在场）；
 * {@code inputModalities} 为字符串数组（#711：如 ["text","image"]；空数组＝未填＝
 * 当作不支持看图）。issue #138 整体替换 #111 B2 的
 * {@code AiplatformModelTierWireResponse}（{@code tierKey→configKey}）。</p>
 *
 * @param configKey       配置语义键（引用腿）
 * @param providerKey     所属通道键（模型串前缀腿）
 * @param modelName       实际模型名（版本升级改此处、全部引用自动跟上）
 * @param displayName     运营显示名（null＝回落语义键）
 * @param enabled         启用态
 * @param thinkingEnabled 深度思考开关（缺省 false＝显式关）
 * @param inputModalities 支持输入模态（空数组＝未填＝当作不支持看图）
 * @param operatorId      最近写者 id（null＝种子/迁移写入）
 * @param operatorName    最近写者名（直读展示）
 * @param updatedAt       最近写入时刻
 */
public record AiplatformModelConfigWireResponse(
        String configKey,
        String providerKey,
        String modelName,
        String displayName,
        boolean enabled,
        boolean thinkingEnabled,
        List<String> inputModalities,
        String operatorId,
        String operatorName,
        LocalDateTime updatedAt
) {
}
