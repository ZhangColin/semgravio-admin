package com.semgravio.admin.aiplatform.application.dto.command;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台能力候选新增北向命令——运营人员提交的「能力候选入队」意图，逐字镜像 aiplatform
 * {@code CapabilityCandidateCreateCommand}（#708；父 spec #149 阶段 3，issue #152）。候选身份
 * ＝供应商账号行（{@code providerKey}，须已在供应商账号面建行——不存在 400 PRJ_071＝4071），
 * {@code providerKey} 必填（缺省 400 PRJ_096＝4096）、队列内重复 409 PRJ_099＝4099——均由
 * provider 聚合守卫裁决，错误信封原样透传。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>：字段合法性由 provider 写用例裁决，BFF 不加戏不
 * 重复校验。{@code priority} <strong>Integer 装箱</strong>：缺省＝null 透传＝provider 缺省
 * 追加队尾，显式 1..队尾+1＝插位（既有候选顺移，越界 400 PRJ_098＝4098）；{@code enabled}
 * <strong>Boolean 装箱</strong>：缺省＝null 透传＝provider 缺省 true——若用原生 boolean，北向
 * 缺省会被绑定层落成 false（候选入队即不参调用，语义反了）。回执＝整队列。操作者身份不在
 * 命令体——经框架自动透传 {@code X-User-Id/X-User-Name} 出站（入队即留痕，缺头由 provider
 * 域面守卫 PRJ_034＝4034 拦，admin 不拦）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformCapabilityCandidateCreateCommand(

        /** 供应商账号行键（必填 400 PRJ_096；不存在 400 PRJ_071；队列内重复 409 PRJ_099） */
        @Schema(description = "供应商账号行键（须已在供应商账号面建行——不存在 400 PRJ_071＝数字业务码 4071；"
                + "必填——缺省 400 PRJ_096＝4096；队列内重复 409 PRJ_099＝4099）", example = "deepseek")
        String providerKey,

        /** 队列序（装箱——缺省 null＝追加队尾；显式 1..队尾+1＝插位，越界 400 PRJ_098） */
        @Schema(description = "队列序（缺省＝追加队尾；显式 1..队尾+1＝插位——既有候选顺移，越界 "
                + "400 PRJ_098＝数字业务码 4098；首位即首选）", example = "1")
        Integer priority,

        /** 行级启停（装箱——缺省 null＝provider 缺省 true 启用；false＝该候选退出可用队列） */
        @Schema(description = "行级启停（缺省 true；false＝该候选退出可用队列）")
        Boolean enabled
) {
}
