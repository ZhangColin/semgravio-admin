package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform {@code GET /api/backoffice/workspaces} 列表查询的 wire 请求——BFF 出站期望态/实态/
 * 项目三维过滤的载荷形状（issue #66 沙箱域；#164 增 {@code projectId}）。
 *
 * <p>与北向 {@link com.semgravio.admin.aiplatform.application.dto.query.AiplatformWorkspaceQuery}
 * 字段同构，由 {@code AiplatformWorkspaceAppService} 映射。独立成 wire 类型，是为了让 infrastructure
 * {@link com.semgravio.admin.aiplatform.infrastructure.AiplatformClient} 只依赖 wire 层
 * （query DTO 是应用层内部概念，不应被基础设施 import——payment/订单/项目同款约定）。</p>
 *
 * <p>期望态/实态均为<strong>单选</strong> Integer code、可组合、可缺省（null＝该维不过滤）：{@code desired}
 * 期望态（1=运行 2=休眠 3=封存，DB 意图侧）；{@code actual} 容器实态（1=运行中 2=已停止 3=无容器
 * 4=未知，按最近采样帧内存过滤（实态列自 aiplatform #487 起为扫描轮采样快照，非请求时现场探查）
 * ——actual=3 即捞「期望运行而实态已亡」漂移清单）。{@code projectId} 按所属项目精确筛选。</p>
 *
 * @since 0.1.0
 */
public record AiplatformWorkspaceListWireRequest(

        /** 期望态单选（1=运行 2=休眠 3=封存）；null = 全量 */
        Integer desired,

        /** 容器实态单选（1=运行中 2=已停止 3=无容器 4=未知）；null = 全量 */
        Integer actual,

        /** 所属项目 id 精确（查无/非数值＝空清单 200）；null = 全部 */
        String projectId
) {
}
