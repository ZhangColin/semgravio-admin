package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * aiplatform 对话史条目的 wire 镜像——与 aiplatform {@code ConversationEntryResponse}
 * （#89 水合载荷）字段同构：对话面全量（用户发言/智能体回复/问答卡/问答作答/收尾卡/平台轻引导），
 * 过程明细（解说段/动作卡流水）不在其中。
 *
 * <p>{@code kind} 为 <strong>Integer code</strong>（1=用户发言 2=智能体回复 3=问答卡 4=问答作答
 * 5=收尾卡 6=平台轻引导 7=报价卡 8=失败留账）+ {@code kindName} 中文名随行（aiplatform#186 已落——2026-09-15 对照
 * provider 源码 f01d984 核实：backoffice 出口已配 *Name，BFF 透传 provider 值、不做本地映射；
 * 2026-09-23 对照 provider 800ad9e（#203 报价感知）补 {@code quote} 载荷肢）。
 * {@code questionOrdinal}（#140，2026-12-01 对照运行实例 swagger——对接 aiplatform #660 第 2 节①）
 * ＝「第 N 问」序号：kind=3 问答卡携带（缺口首次出现序 1..k，同缺口重派复用旧号、挂起卡也占号；
 * provider 读口按对话史重算，服务端单源），其余 kind 为 null（provider 出口显式 null）。Integer 装箱
 * 保真，BFF 不复算不臆造。设计线退役后 {@code sessionSource}/{@code sessionSourceName} 会话来源对
 * <strong>已删</strong>（aiplatform #611）。
 * {@code question}/{@code closing}/{@code quote}/{@code failure} 为事件载荷 JSON 原样（{@code Map}
 * 逐字透传、BFF 不解读）；{@code closing} 是版本详情锚定的权威事实（#88 同载荷）；{@code quote} 为
 * 报价卡载荷（仅事件＋订单引用，不含金额——视镜语义，aiplatform ADR-0017）；{@code failure} 为
 * 失败面载荷（kind=8 失败留账携带，aiplatform #418——2026-12-02 对照运行实例 swagger 补镜：
 * provider 基线实有而本仓漏镜的一肢，#146 终检裁决补，纯字段零新端点零新码）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformConversationEntryWireResponse(

        /** 条目标识（Long；provider Long→JSON string 出口，反序列化回 Long） */
        Long id,

        /** 条目类型（1=用户发言 2=智能体回复 3=问答卡 4=问答作答 5=收尾卡 6=平台轻引导 7=报价卡 8=失败留账） */
        Integer kind,

        /** 条目类型中文名（provider 出口提供，aiplatform#186） */
        String kindName,

        /** 锚定编码 run（用户发言/收尾卡等无 run 语境为 null） */
        String runId,

        /** 正文（用户发言/智能体回复/作答内容；问答卡/收尾卡为 null） */
        String text,

        /** 问答卡载荷原样（question-raised 事件；answered=false 即挂起待答；非问答卡为 null） */
        Map<String, Object> question,

        /** 「第 N 问」序号（kind=3 携带；其余 kind 为 null——provider 出口显式 null 照透） */
        Integer questionOrdinal,

        /** 收尾卡载荷原样（run-finish 收口扩载，#88 同载荷；非收尾卡为 null） */
        Map<String, Object> closing,

        /** 用户发言随带的圈选附件 JSON 数组（#97 圈选 B 档；无附件为 null/空） */
        List<Map<String, Object>> attachments,

        /** 报价卡载荷原样（仅事件＋订单引用，不含金额——视镜语义 ADR-0017；非报价卡为 null） */
        Map<String, Object> quote,

        /** 失败面载荷原样（kind=8 失败留账携带——与 run-failed SSE 扩载同载荷；非失败留账为 null） */
        Map<String, Object> failure,

        /** 问答卡是否已作答（非问答卡恒 false） */
        boolean answered,

        /** 写入时点（id 升序 = 对话序） */
        LocalDateTime at
) {
}
