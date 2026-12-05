package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform 候选队列 wire 响应行——与 aiplatform {@code BackofficeModelConfigCandidateResponse}
 * （#559）字段同构：GET 清单、POST 增、PUT 改、DELETE 删四端点回执同形＝<strong>整队列</strong>
 * （编排结果一次可见——区别于模型配置删除口的 void 回执），data 为裸 List 按 priority 升序
 * （含停用行——启停过滤是装配语义，读面不剔除）。
 *
 * <p>候选＝模型配置子资源：候选身份＝{@code providerKey}×{@code modelName}（通道×实际模型名，
 * 队列内唯一——同故障物理单元无备胎价值）；{@code priority} 队列序小者先、主备＝队列前两名；
 * 配置行现列恒＝队列头（priority 1 镜像不变式）。{@code priority}/{@code enabled} 为原生
 * int/boolean（provider 恒在场）。</p>
 *
 * @param priority     队列序（小者先；主备＝队列前两名）
 * @param providerKey  通道键（切换单元＝故障物理单元：endpoint×账号 key）
 * @param modelName    实际模型名（计量/单价行匹配腿）
 * @param enabled      行级启停（false＝读面剔除不参队；与配置行启停正交）
 * @param operatorId   最近写者 id（null＝种子/迁移写入）
 * @param operatorName 最近写者名（直读展示）
 * @param updatedAt    最近写入时刻
 */
public record AiplatformModelConfigCandidateWireResponse(
        int priority,
        String providerKey,
        String modelName,
        boolean enabled,
        String operatorId,
        String operatorName,
        LocalDateTime updatedAt
) {
}
