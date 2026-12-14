package com.semgravio.admin.aiplatform.application.dto.command;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台能力候选改北向命令——运营人员提交的「候选换账号/启停/移动」意图，逐字镜像
 * aiplatform {@code CapabilityCandidateUpdateCommand}（#708；父 spec #149 阶段 3，issue #152）。
 * 寻址＝队列序（路径 {@code {priority}}，无行 404 PRJ_097＝4097）。<strong>三肢皆缺省＝保持
 * 现值/原地</strong>：{@code providerKey} 缺省＝保持现值（换账号行，不存在 400 PRJ_071、撞既有
 * 账号 409 PRJ_099）；{@code enabled} 缺省＝保持、显式 true/false 才翻转；{@code priority}
 * 缺省＝原地（显式值＝移动目标队列序，区间候选顺移补位，越界 400 PRJ_098）。同值幂等零写入
 * 零留痕。回执＝整队列。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>：全部判定归 provider 聚合守卫，BFF 零推导零校验。
 * 三肢皆 <strong>装箱可空</strong>（Integer/Boolean）：null 出站在场＝保持现值——若用原生类型，
 * 北向缺省会绑成 false/0（翻转停用/越界），语义反了。操作者身份不在命令体——经框架自动透传
 * {@code X-User-Id/X-User-Name} 出站落痕（缺头 PRJ_034＝4034 由 provider 拦）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformCapabilityCandidateUpdateCommand(

        /** 换指向供应商账号行键（缺省＝保持现值；显式值须已存在 400 PRJ_071） */
        @Schema(description = "换指向供应商账号行键（缺省＝保持现值；显式值须已在供应商账号面建行——"
                + "不存在 400 PRJ_071＝数字业务码 4071；撞既有账号 409 PRJ_099＝4099）", example = "bocha")
        String providerKey,

        /** 行级启停（装箱——缺省 null＝保持现值，显式 true/false 才翻转） */
        @Schema(description = "行级启停（缺省＝保持现值；显式 true/false 才翻转——false＝该候选退出可用队列）")
        Boolean enabled,

        /** 移动目标队列序（装箱——缺省 null＝原地不动；显式值＝移动，越界 400 PRJ_098） */
        @Schema(description = "移动目标队列序（缺省＝原地不动；显式值＝移动，区间候选顺移补位；越界 "
                + "400 PRJ_098＝数字业务码 4098）", example = "1")
        Integer priority
) {
}
