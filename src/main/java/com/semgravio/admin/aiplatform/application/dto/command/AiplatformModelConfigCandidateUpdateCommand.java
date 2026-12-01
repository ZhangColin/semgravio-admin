package com.semgravio.admin.aiplatform.application.dto.command;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台候选改北向命令——运营人员提交的「候选换指向/启停/移动」意图，逐字镜像 aiplatform
 * {@code ModelConfigCandidateUpdateCommand}（#559；父 spec #137 阶段 2，issue #139）。寻址＝
 * 队列序（路径 {@code {priority}}，无行 404 PRJ_089＝4089）。<strong>四肢皆缺省＝保持现值/原地
 * </strong>：{@code providerKey}/{@code modelName} 各自缺省＝保持现值（换指向即换候选身份——
 * 留痕＝旧身份删除痕＋新身份新增痕；撞既有身份 409 PRJ_091、通道不存在 400 PRJ_071）；
 * {@code enabled} 缺省＝保持、显式 true/false 才翻转；{@code priority} 缺省＝原地（与创建的
 * 「缺省＝队尾」不同属——改是寻址动词缺省不动位），显式值＝移动目标队列序（区间候选顺移
 * 补位——排序即此，越界 400 PRJ_090）。动到队列头（priority 1）＝配置行现列镜像跟随。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>（照模型配置更新命令先例）：全部判定归 provider
 * 聚合守卫，BFF 零推导零校验。四肢皆 <strong>装箱可空</strong>（Integer/Boolean）：null 出站在场
 * ＝保持现值——若用原生类型，北向缺省会绑成 false/0（翻转停用/越界），语义反了。值面无动＝
 * 幂等回执不落痕；回执＝整队列。操作者身份不在命令体——经框架自动透传
 * {@code X-User-Id/X-User-Name} 出站落痕（缺头 PRJ_034＝4034 由 provider 拦）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformModelConfigCandidateUpdateCommand(

        /** 换指向通道键（缺省＝保持现值；显式值须已存在 400 PRJ_071） */
        @Schema(description = "换指向通道键（缺省＝保持现值；显式值须已在通道面建行——不存在 400 "
                + "PRJ_071＝数字业务码 4071）", example = "deepseek-2")
        String providerKey,

        /** 换指向实际模型名（缺省＝保持现值；换指向即换候选身份，撞既有身份 409 PRJ_091） */
        @Schema(description = "换指向实际模型名（缺省＝保持现值；换指向即换候选身份——撞既有身份 "
                + "409 PRJ_091＝数字业务码 4091）", example = "deepseek-flash")
        String modelName,

        /** 行级启停（装箱——缺省 null＝保持现值，显式 true/false 才翻转） */
        @Schema(description = "行级启停（缺省＝保持现值，显式 true/false 才翻转——false＝读面剔除不参队）")
        Boolean enabled,

        /** 移动目标队列序（装箱——缺省 null＝原地不动；显式值＝移动，越界 400 PRJ_090） */
        @Schema(description = "移动目标队列序（缺省＝原地不动；显式值＝移动，区间候选顺移补位——"
                + "排序即此；越界 400 PRJ_090＝数字业务码 4090；动到 1＝配置行现列镜像跟随）",
                example = "1")
        Integer priority
) {
}
