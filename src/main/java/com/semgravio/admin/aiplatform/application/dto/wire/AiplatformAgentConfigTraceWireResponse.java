package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;

/**
 * aiplatform 智能体配置变更留痕读面行的 wire 镜像——与 aiplatform
 * {@code BackofficeAgentConfigTraceResponse}（#251 留痕回滚）字段同构：一次实际变更的前后
 * 全量值快照（old&#42;/new&#42; 对）＋操作者＋时刻。边缘调用点留痕行同形复用（边缘行配置列
 * 之外的快照件恒缺省态：prompt null、开关 true）。
 *
 * <p>old&#42;/new&#42; 的 prompt/配置两件可空（null＝该侧即缺省回落——回滚写回 null 即清空
 * 覆盖）；开关件 provider 恒在场（原生 boolean，wire 同型）。</p>
 *
 * @param id                  留痕标识（TSID 十进制串）
 * @param oldSystemPrompt     变更前 systemPrompt（null＝此前即缺省回落）
 * @param oldModelConfigKey   变更前模型配置（null＝此前即缺省回落）
 * @param oldWebSearchEnabled 变更前联网搜索开关
 * @param oldFetchUrlEnabled  变更前网页抓取开关
 * @param newSystemPrompt     变更后 systemPrompt（null＝本次清空回落）
 * @param newModelConfigKey   变更后模型配置（null＝本次清空回落）
 * @param newWebSearchEnabled 变更后联网搜索开关
 * @param newFetchUrlEnabled  变更后网页抓取开关
 * @param operatorId          变更操作者 id
 * @param operatorName        变更操作者名
 * @param operatedAt          变更动作时刻（留痕生成时刻）
 */
public record AiplatformAgentConfigTraceWireResponse(
        String id,
        String oldSystemPrompt,
        String oldModelConfigKey,
        boolean oldWebSearchEnabled,
        boolean oldFetchUrlEnabled,
        String newSystemPrompt,
        String newModelConfigKey,
        boolean newWebSearchEnabled,
        boolean newFetchUrlEnabled,
        String operatorId,
        String operatorName,
        LocalDateTime operatedAt
) {
}
