package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;
import java.util.List;

/**
 * aiplatform 订单详情的 wire 镜像——与 aiplatform {@code BackofficeOrderDetailResponse}
 * （#155 价目留痕已冻结＋#298 交付物类型字段对＋#336 范围文本三段＋#629 confirmedVersionNo）
 * 字段同构（30 字段 + 内嵌价目历史），逐字镜像。
 *
 * <p>报价依据全量事实：PRD 快照正文（下单冻结）、版本引用三肢（#335 双版本随单冻结＋#629
 * 收敛后的 confirmedVersionNo）、范围文本三段（scope 工作副本现值——scope 录入端点的读面）、
 * 价目历史（append-only 全量，新 → 旧，带操作者）、全部状态时点。取消/归档操作者两肢为
 * admin 侧管理员标识（透传头落痕），存量行/历史种子行 NULL。</p>
 *
 * @since 0.1.0
 */
public record AiplatformOrderDetailWireResponse(

        /** 订单标识（TSID 十进制字符串） */
        String id,

        /** 所属项目标识（TSID 十进制字符串） */
        String projectId,

        /** 项目名（软引用缺档为 null） */
        String projectName,

        /** 归属账号 id（稳定账号标识，后台账号读口的寻址键；访客单为 null） */
        String ownerAccountId,

        /** 归属类型码（1=账号 2=访客） */
        Integer ownerKind,

        /** 归属类型名（账号／访客） */
        String ownerKindName,

        /** 下单用户显示名（访客单或账号缺档为 null） */
        String ownerDisplayName,

        /** 订单状态（1=待报价 2=已报价 3=已支付 4=已归档 5=已取消） */
        Integer status,

        /** 状态中文名（provider 出口提供） */
        String statusName,

        /**
         * 交付物类型（#297 下单冻结；#611 收窄为系统单值——交付物取件走 /{id}/source-package：
         * 设计线退役 #140，存量 1/3 行已收敛为 2=系统）。Integer code 直通不建 typed enum
         * （provider 枚举非本应用领域枚举，对齐 billingItem 先例）。
         */
        Integer deliverableType,

        /** 交付物类型中文名（provider 出口提供） */
        String deliverableTypeName,

        /**
         * 下单冻结的已确认 PRD 版本号（#335 V37 双版本引用——#120 按契约先行镜像对接 aiplatform
         * #391 详情读面增补；#629 起新单不写、遗留单 null——历史单照读）。Integer 直通不建
         * typed enum（版本号是计数非枚举）。
         */
        Integer prdVersionNo,

        /** 下单冻结的已确认 Demo 版本号（#335；#629 起新单不写、遗留单 null，口径同 prdVersionNo） */
        Integer demoVersionNo,

        /**
         * 下单冻结的已确认用户面版本号（#629：旧的两套版本引用收敛为一个；null＝遗留单）。
         * Integer 直通不建 typed enum（版本号是计数非枚举）。
         */
        Integer confirmedVersionNo,

        /** 当前总价（分；待报价 NULL） */
        Long amount,

        /** 币种（v1 恒 CNY；待报价 NULL） */
        String currency,

        /** 当前后台备注（最新价目行；待报价 NULL） */
        String note,

        /** 范围文本·交付清单（provider #336 后台录入工作副本现值；未录入 null——scope 录入端点的现值回显） */
        String scopeDeliverables,

        /** 范围文本·验收方式（provider #336；未录入 null） */
        String scopeAcceptance,

        /** 范围文本·工期口径（provider #336；未录入 null） */
        String scopeTimeline,

        /** 价目历史（新 → 旧，append-only 全量；带操作者，存量行操作者为空；待报价空表） */
        List<AiplatformPriceEntryWireResponse> priceEntries,

        /** 下单时 PRD 全文快照（交易标的，只插不改） */
        String prdSnapshot,

        /** 下单时间 */
        LocalDateTime createdAt,

        /** 首次报价时点（改价不刷新；待报价 NULL） */
        LocalDateTime quotedAt,

        /** 支付成功时点（未支付 NULL） */
        LocalDateTime paidAt,

        /** 归档时点（未归档 NULL） */
        LocalDateTime archivedAt,

        /** 重试归档操作者 id（#158；支付链自动归档/早期存量行为 null；平台 #754 起后台写口两头必填） */
        String archiveOperatorId,

        /** 重试归档操作者名（直读；口径同取消留痕两列） */
        String archiveOperatorName,

        /** 取消时点（未取消 NULL） */
        LocalDateTime cancelledAt,

        /** 取消原因（#157 运营取消必填留痕，运营内部口径；用户取消/未取消为 null） */
        String cancelReason,

        /** 取消操作者 id（admin 侧管理员 TSID；用户取消/早期存量行为 null） */
        String cancelOperatorId,

        /** 取消操作者名（直读；口径同价目行 operator） */
        String cancelOperatorName
) {
}
