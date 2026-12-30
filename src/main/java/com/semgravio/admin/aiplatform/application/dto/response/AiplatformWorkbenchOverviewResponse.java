package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台工作台待办聚合总览——北向出口（父 spec #160 第 6 节「工作台」，issue #166）。
 *
 * <p>平台无聚合接口：BFF 用各域既有清单/计数口组合六类待办块——待核验付款凭证（平台
 * {@code payment-nodes/pending} 的 total）、待审核数据标注（{@code sediment-drafts?status=1}
 * 的 total）、供应商余额告警（{@code balance-alerts}）、资源异常（{@code resources/overview}
 * 无主/在册失联）、保持运行启动中项目（{@code projects?keepRunning=true&containerStatus=2}
 * 的 total）、处理中合同/订单（{@code contracts}/{@code orders} 清单状态筛选 total）。</p>
 *
 * <p><strong>按调用者权限过滤块</strong>：无对应读码的块字段不出现（{@code NON_NULL} 省略；
 * 登录即可访问、无新权限码；超管按框架 bypass 口径视为全读码可见）。待核验付款凭证需
 * {@code admin:aiplatform:payment:read}；待审核数据标注需 {@code admin:aiplatform:sediment-draft:read}；
 * 供应商余额告警需 {@code admin:aiplatform:provider-account:read}；资源异常需
 * {@code admin:aiplatform:resource:read}；保持运行启动中项目需 {@code admin:aiplatform:project:read}；
 * 处理中合同/订单需 {@code admin:aiplatform:contract:read} 与/或 {@code admin:aiplatform:order:read}
 * （只含调用者有读码的子块）。</p>
 *
 * <p><strong>来源不可用降级</strong>：单块来源（或合同/订单子来源）下游不可用时该块
 * {@code degraded=true}、{@code count}/{@code items} 为 null，{@code error} 携带下游错误信封
 * 原值（{@code httpStatus}/{@code code}/{@code message} 原样不映射），服务端记 warn 日志；
 * 其余块照常返回（整响应仍 200）。{@code 0} 与 {@code null} 语义分开：{@code count=0} 表示
 * 真无待办（{@code items} 为空列表），{@code count=null} 表示不可知（降级，或资源面从未采样——
 * 缺测≠零）。</p>
 *
 * <p>每块含数量（{@code count}）、跳转入口（{@code entry：routePath + query}）与前若干条
 * 预览（{@code items}，至多 5 条，行形状与各域清单行同形）。</p>
 *
 * @since 0.1.0
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AiplatformWorkbenchOverviewResponse(

        /** 聚合时刻（服务端生成） */
        @Schema(description = "聚合时刻（服务端生成，ISO-8601）", example = "2026-12-30T10:00:00")
        LocalDateTime generatedAt,

        /** 待核验付款凭证块（需 payment:read；无读码不出现） */
        @Schema(description = "待核验付款凭证块（需 admin:aiplatform:payment:read；无读码不出现）")
        PendingPaymentVouchersBlock pendingPaymentVouchers,

        /** 待审核数据标注块（需 sediment-draft:read；无读码不出现） */
        @Schema(description = "待审核数据标注块（需 admin:aiplatform:sediment-draft:read；无读码不出现）")
        PendingSedimentDraftsBlock pendingSedimentDrafts,

        /** 供应商余额告警块（需 provider-account:read；无读码不出现） */
        @Schema(description = "供应商余额告警块（需 admin:aiplatform:provider-account:read；无读码不出现）")
        ProviderBalanceAlertsBlock providerBalanceAlerts,

        /** 资源异常块（需 resource:read；无读码不出现） */
        @Schema(description = "资源异常块（需 admin:aiplatform:resource:read；无读码不出现）")
        ResourceAnomaliesBlock resourceAnomalies,

        /** 保持运行启动中项目块（需 project:read；无读码不出现） */
        @Schema(description = "保持运行启动中项目块（需 admin:aiplatform:project:read；无读码不出现）")
        KeepRunningStartingProjectsBlock keepRunningStartingProjects,

        /** 处理中合同/订单块（需 contract:read 与/或 order:read；无读码不出现，只含已有读码的子块） */
        @Schema(description = "处理中合同/订单块（需 admin:aiplatform:contract:read 与/或 "
                + "admin:aiplatform:order:read；两码皆无时不出现，只含调用者有读码的子块）")
        InProgressContractsOrdersBlock inProgressContractsOrders
) {

    /**
     * 待核验付款凭证块——平台 {@code GET /api/backoffice/payment-nodes/pending} 的 total ＋
     * 前若干条（等待最久在前，行形状同待核验付款节点清单行）。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PendingPaymentVouchersBlock(

            /** 是否已降级（来源不可用） */
            @Schema(description = "是否已降级（true＝来源不可用——count/items 为 null，error 携下游"
                    + "错误信封原值；其余块照常返回）", example = "false")
            boolean degraded,

            /** 待核验付款凭证数量（平台待核验付款节点清单 total） */
            @Schema(description = "待核验付款凭证数量（＝平台待核验付款节点清单 total）；降级时 null",
                    example = "3")
            Long count,

            /** 跳转入口 */
            @Schema(description = "跳转入口（待核验付款清单页）")
            WorkbenchEntry entry,

            /** 前若干条（至多 5 条，等待最久在前） */
            @Schema(description = "前若干条（至多 5 条，等待最久在前，行形状与待核验付款节点清单行同形）；"
                    + "降级时 null")
            List<AiplatformPendingPaymentNodeResponse> items,

            /** 降级错误（未降级不出现） */
            @Schema(description = "降级错误（仅 degraded=true 时出现；下游错误信封原样：httpStatus/code/message）")
            WorkbenchUpstreamError error
    ) {
    }

    /**
     * 待审核数据标注块——平台 {@code GET /api/backoffice/sediment-drafts?status=1} 的 total ＋
     * 前若干条（新在前，行形状同标注队列行）。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PendingSedimentDraftsBlock(

            /** 是否已降级（来源不可用） */
            @Schema(description = "是否已降级（true＝来源不可用——count/items 为 null，error 携下游"
                    + "错误信封原值；其余块照常返回）", example = "false")
            boolean degraded,

            /** 待审核数据标注数量（status=1 在途草稿 total） */
            @Schema(description = "待审核数据标注数量（sediment-drafts status=1 的 total）；降级时 null",
                    example = "4")
            Long count,

            /** 跳转入口 */
            @Schema(description = "跳转入口（数据标注页，带 status=1 筛选）")
            WorkbenchEntry entry,

            /** 前若干条（至多 5 条，创建时间倒序） */
            @Schema(description = "前若干条（至多 5 条，创建时间倒序，行形状与标注队列行同形）；降级时 null")
            List<AiplatformSedimentDraftSummaryResponse> items,

            /** 降级错误（未降级不出现） */
            @Schema(description = "降级错误（仅 degraded=true 时出现；下游错误信封原样：httpStatus/code/message）")
            WorkbenchUpstreamError error
    ) {
    }

    /**
     * 供应商余额告警块——平台 {@code GET /api/backoffice/provider-accounts/balance-alerts}：
     * 告警行全量即计数来源，前若干条截断至 5 条（账号键序）。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ProviderBalanceAlertsBlock(

            /** 是否已降级（来源不可用） */
            @Schema(description = "是否已降级（true＝来源不可用——count/items 为 null，error 携下游"
                    + "错误信封原值；其余块照常返回）", example = "false")
            boolean degraded,

            /** 告警账号数量（balance-alerts alerts 行数） */
            @Schema(description = "告警账号数量（balance-alerts 告警行数）；降级时 null", example = "2")
            Long count,

            /** 跳转入口 */
            @Schema(description = "跳转入口（供应商账号页顶部告警条）")
            WorkbenchEntry entry,

            /** 前若干条（至多 5 条，账号键序） */
            @Schema(description = "前若干条（至多 5 条，账号键序，行形状与余额告警行同形）；降级时 null")
            List<AiplatformProviderAccountBalanceAlertsResponse.AlertEntry> items,

            /** 降级错误（未降级不出现） */
            @Schema(description = "降级错误（仅 degraded=true 时出现；下游错误信封原样：httpStatus/code/message）")
            WorkbenchUpstreamError error
    ) {
    }

    /**
     * 资源异常块——平台 {@code GET /api/backoffice/resources/overview} 无主/在册失联组合：
     * {@code count ＝ 无主容器 ＋ 无主卷 ＋ 在册失联}；{@code orphans} 为 null（从未采样——
     * 缺测≠零）时 {@code count} 为 null，明细仍保留在册失联项。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ResourceAnomaliesBlock(

            /** 是否已降级（来源不可用） */
            @Schema(description = "是否已降级（true＝来源不可用——count/items 为 null，error 携下游"
                    + "错误信封原值；其余块照常返回）", example = "false")
            boolean degraded,

            /** 资源异常合计（无主容器＋无主卷＋在册失联） */
            @Schema(description = "资源异常合计（无主容器＋无主卷＋在册失联）；orphans 为 null（从未采样"
                    + "——缺测≠零）时 null；降级时 null", example = "6")
            Long count,

            /** 跳转入口 */
            @Schema(description = "跳转入口（资源面页）")
            WorkbenchEntry entry,

            /** 异常明细（仅数量大于 0 的类型；无异常为空列表；降级时 null） */
            @Schema(description = "异常明细（仅数量大于 0 的类型；无异常为空列表；降级时 null）")
            List<ResourceAnomalyItem> items,

            /** 无主容器计数（null＝从未采样——缺测≠零） */
            @Schema(description = "无主容器计数（null＝从未采样——缺测≠零）；降级时 null", example = "1")
            Long orphanContainerCount,

            /** 无主卷计数（null＝从未采样——缺测≠零） */
            @Schema(description = "无主卷计数（null＝从未采样——缺测≠零）；降级时 null", example = "2")
            Long orphanVolumeCount,

            /** 在册失联工作区计数 */
            @Schema(description = "在册失联工作区计数（项目行已删而物理资源仍在——只标记待人工裁决）；"
                    + "降级时 null", example = "3")
            Long lostWorkspaceCount,

            /** 采样时刻（未采样 null） */
            @Schema(description = "采样时刻（未采样为 null——缺测≠零）；降级时 null",
                    example = "2026-12-30T09:55:00")
            LocalDateTime sampledAt,

            /** 降级错误（未降级不出现） */
            @Schema(description = "降级错误（仅 degraded=true 时出现；下游错误信封原样：httpStatus/code/message）")
            WorkbenchUpstreamError error
    ) {
    }

    /**
     * 资源异常明细行——无主容器 / 无主卷 / 在册失联；仅数量大于 0 的类型出行。
     */
    public record ResourceAnomalyItem(

            /** 异常类型码（1=无主容器 2=无主卷 3=在册失联） */
            @Schema(description = "异常类型码（1=无主容器 2=无主卷 3=在册失联）", example = "1")
            Integer kind,

            /** 异常类型名 */
            @Schema(description = "异常类型名（无主容器／无主卷／在册失联）", example = "无主容器")
            String kindName,

            /** 数量 */
            @Schema(description = "数量", example = "1")
            Long count
    ) {
    }

    /**
     * 保持运行启动中项目块——平台 {@code GET /api/backoffice/projects?keepRunning=true&containerStatus=2}
     * 的 total ＋ 前若干条（新项目在前，行形状同项目清单行）。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record KeepRunningStartingProjectsBlock(

            /** 是否已降级（来源不可用） */
            @Schema(description = "是否已降级（true＝来源不可用——count/items 为 null，error 携下游"
                    + "错误信封原值；其余块照常返回）", example = "false")
            boolean degraded,

            /** 保持运行启动中项目数量 */
            @Schema(description = "保持运行启动中项目数量（projects?keepRunning=true&containerStatus=2 "
                    + "的 total）；降级时 null", example = "1")
            Long count,

            /** 跳转入口 */
            @Schema(description = "跳转入口（项目页，带 keepRunning=true&containerStatus=2 筛选）")
            WorkbenchEntry entry,

            /** 前若干条（至多 5 条，新项目在前） */
            @Schema(description = "前若干条（至多 5 条，新项目在前，行形状与项目清单行同形）；降级时 null")
            List<AiplatformProjectSummaryResponse> items,

            /** 降级错误（未降级不出现） */
            @Schema(description = "降级错误（仅 degraded=true 时出现；下游错误信封原样：httpStatus/code/message）")
            WorkbenchUpstreamError error
    ) {
    }

    /**
     * 处理中合同/订单块——两来源各按读码过滤：处理中合同＝六态 1/2/3（准备中、待核对与签署、
     * 签署进行中；4 签署完成及 5/6 旁落终态不计），处理中订单＝五态 1/2/3（待报价、已报价、
     * 已支付；4 已归档、5 已取消不计）。{@code count} 为已含且可用子块之和；任一已含子块降级
     * 则 {@code count} 为 null、{@code degraded=true}、{@code error} 取首个降级子块错误信封
     * 原值。跳转入口见各子块 {@code entry}。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record InProgressContractsOrdersBlock(

            /** 是否已降级（任一已含子块来源不可用） */
            @Schema(description = "是否已降级（任一已含子块来源不可用即为 true；count 为 null，error "
                    + "为首个降级子块的错误信封原值）", example = "false")
            boolean degraded,

            /** 处理中合同/订单合计（已含且全部可用子块 count 之和） */
            @Schema(description = "处理中合同/订单合计（已含且全部可用子块 count 之和；任一已含子块"
                    + "降级则 null）", example = "13")
            Long count,

            /** 降级错误（未降级不出现） */
            @Schema(description = "降级错误（仅 degraded=true 时出现；首个降级子块的下游错误信封原样："
                    + "httpStatus/code/message）")
            WorkbenchUpstreamError error,

            /** 处理中合同子块（需 contract:read；无读码不出现） */
            @Schema(description = "处理中合同子块（需 admin:aiplatform:contract:read；无读码不出现）")
            InProgressContractsPart contracts,

            /** 处理中订单子块（需 order:read；无读码不出现） */
            @Schema(description = "处理中订单子块（需 admin:aiplatform:order:read；无读码不出现）")
            InProgressOrdersPart orders
    ) {
    }

    /** 处理中合同子块——平台 {@code contracts?status=1,2,3} 的 total ＋ 前若干条（新合同在前）。 */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record InProgressContractsPart(

            /** 是否已降级（来源不可用） */
            @Schema(description = "是否已降级（true＝来源不可用——count/items 为 null，error 携下游"
                    + "错误信封原值）", example = "false")
            boolean degraded,

            /** 处理中合同数量 */
            @Schema(description = "处理中合同数量（contracts 清单 status=1,2,3 的 total）；降级时 null",
                    example = "6")
            Long count,

            /** 跳转入口 */
            @Schema(description = "跳转入口（合同页，带 status=1,2,3 筛选）")
            WorkbenchEntry entry,

            /** 前若干条（至多 5 条，新合同在前） */
            @Schema(description = "前若干条（至多 5 条，新合同在前，行形状与合同清单行同形）；降级时 null")
            List<AiplatformContractSummaryResponse> items,

            /** 降级错误（未降级不出现） */
            @Schema(description = "降级错误（仅 degraded=true 时出现；下游错误信封原样：httpStatus/code/message）")
            WorkbenchUpstreamError error
    ) {
    }

    /** 处理中订单子块——平台 {@code orders?status=1,2,3} 的 total ＋ 前若干条（新订单在前）。 */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record InProgressOrdersPart(

            /** 是否已降级（来源不可用） */
            @Schema(description = "是否已降级（true＝来源不可用——count/items 为 null，error 携下游"
                    + "错误信封原值）", example = "false")
            boolean degraded,

            /** 处理中订单数量 */
            @Schema(description = "处理中订单数量（orders 清单 status=1,2,3 的 total）；降级时 null",
                    example = "7")
            Long count,

            /** 跳转入口 */
            @Schema(description = "跳转入口（订单页，带 status=1,2,3 筛选）")
            WorkbenchEntry entry,

            /** 前若干条（至多 5 条，新订单在前） */
            @Schema(description = "前若干条（至多 5 条，新订单在前，行形状与订单清单行同形）；降级时 null")
            List<AiplatformOrderSummaryResponse> items,

            /** 降级错误（未降级不出现） */
            @Schema(description = "降级错误（仅 degraded=true 时出现；下游错误信封原样：httpStatus/code/message）")
            WorkbenchUpstreamError error
    ) {
    }

    /**
     * 工作台待办块跳转入口——admin-web 页面路径＋附带筛选查询参数。
     *
     * @param routePath 跳转路由路径（admin-web 页面路径，按菜单 route_path 口径；
     *                  待核验付款清单为工作台跳转的非菜单页路由 {@code /aiplatform/payment/pending}）
     * @param query     跳转时附带的筛选查询参数（键＝列表查询参数名、值＝参数值；无筛选为空对象）
     */
    public record WorkbenchEntry(

            /** 跳转路由路径 */
            @Schema(description = "跳转路由路径（admin-web 页面路径，按菜单 route_path 口径；待核验付款"
                    + "清单为工作台跳转的非菜单页路由）", example = "/aiplatform/project")
            String routePath,

            /** 跳转时附带的筛选查询参数（无筛选为空对象） */
            @Schema(description = "跳转时附带的筛选查询参数（键＝列表查询参数名、值＝参数值；无筛选为空对象）",
                    example = "{\"keepRunning\":\"true\",\"containerStatus\":\"2\"}")
            Map<String, String> query
    ) {
    }

    /**
     * 降级错误——下游错误信封原样（不映射不顶替）：{@code httpStatus}＝下游 HTTP 状态、
     * {@code code}＝下游信封数字业务码、{@code message}＝下游消息原文。非
     * {@code AiplatformUpstreamException} 的意外异常仅 {@code message} 原值、两个码位为 null。
     */
    public record WorkbenchUpstreamError(

            /** 下游 HTTP 状态（原样） */
            @Schema(description = "下游 HTTP 状态（下游错误信封原样；非信封异常为 null）", example = "500")
            Integer httpStatus,

            /** 下游信封数字业务码（原样） */
            @Schema(description = "下游错误信封数字业务码（原样透传不映射；非信封异常为 null）",
                    example = "1002")
            Integer code,

            /** 下游错误消息原文 */
            @Schema(description = "下游错误消息原文", example = "WSP_002 平台环境异常")
            String message
    ) {
    }
}
