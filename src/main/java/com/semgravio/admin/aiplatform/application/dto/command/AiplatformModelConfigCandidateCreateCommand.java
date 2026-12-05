package com.semgravio.admin.aiplatform.application.dto.command;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台候选增北向命令——运营人员提交的「新候选入队」意图，逐字镜像 aiplatform
 * {@code ModelConfigCandidateCreateCommand}（#559；父 spec #137 阶段 2，issue #139）。通道键与
 * 实际模型名必填（400 PRJ_088＝数字业务码 4088）、通道须已有行（400 PRJ_071＝4071——先建
 * 通道行再挂候选）、候选身份（通道×实际模型名）队列内唯一（409 PRJ_091＝4091——同故障
 * 物理单元无备胎价值）——均由 provider 聚合守卫裁决，错误信封原样透传。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>（照模型配置创建命令先例）：字段合法性由 provider
 * 写用例裁决，BFF 不加戏不重复校验。{@code priority} <strong>Integer 装箱</strong>：缺省＝null
 * 透传＝provider 缺省追加队尾，显式 1..队尾+1＝插位（既有候选顺移，越界 400 PRJ_090）；
 * {@code enabled} <strong>Boolean 装箱</strong>：缺省＝null 透传＝provider 缺省 true 启用——若用
 * 原生 boolean，北向缺省会被绑定层落成 false（候选入队即不参队，语义反了）。回执＝整队列。
 * 配置无候选行时配置行现列即隐式首选候选（先进队列再插新行不被顶掉）。操作者身份不在命令体
 * ——经框架 {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传出站（入队即留痕，
 * 缺头由 provider 域面守卫 PRJ_034＝4034 拦，admin 不拦）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformModelConfigCandidateCreateCommand(

        /** 通道键（必须已在通道面建行；必填 400 PRJ_088；不存在 400 PRJ_071） */
        @Schema(description = "通道键（一行＝endpoint×账号 key；必须已在通道面建行——先建通道行再挂候选，"
                + "不存在 400 PRJ_071＝数字业务码 4071；必填——缺省 400 PRJ_088＝4088）", example = "deepseek-2")
        String providerKey,

        /** 实际模型名（必填 400 PRJ_088；与通道键合成候选身份，队列内唯一 409 PRJ_091） */
        @Schema(description = "实际模型名（计量/单价行匹配腿；与通道键合成候选身份——同通道×同模型"
                + "重复 409 PRJ_091＝数字业务码 4091，同故障物理单元无备胎价值；必填 400 PRJ_088）",
                example = "deepseek-flash")
        String modelName,

        /** 队列序（装箱——缺省 null＝追加队尾；显式 1..队尾+1＝插位，越界 400 PRJ_090） */
        @Schema(description = "队列序（缺省＝追加队尾；显式 1..队尾+1＝插位——既有候选顺移，越界 "
                + "400 PRJ_090＝数字业务码 4090；主备＝队列前两名）", example = "2")
        Integer priority,

        /** 行级启停（装箱——缺省 null＝provider 缺省 true 启用；false＝读面剔除不参队） */
        @Schema(description = "行级启停（缺省 true＝启用；false＝读面剔除不参队，装配跳过该候选）")
        Boolean enabled
) {
}
