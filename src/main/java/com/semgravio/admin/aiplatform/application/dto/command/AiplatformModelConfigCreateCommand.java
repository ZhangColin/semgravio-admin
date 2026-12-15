package com.semgravio.admin.aiplatform.application.dto.command;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台模型配置创建北向命令——运营人员提交的「新建配置（语义键）」意图，逐字镜像
 * aiplatform {@code ModelConfigCreateCommand}（#554 改名，#370 深度思考开关；父 spec #137
 * 阶段 1，issue #138——整体替换 #111 B2 的 {@code AiplatformModelTierCreateCommand}，
 * {@code tierKey→configKey}）。语义键随体：已存在 409 PRJ_068＝数字业务码 4068（语义键
 * 唯一——改既有档走 PUT）；所属通道必须已有行（400 PRJ_071＝4071——先建通道行再挂配置）；
 * 实际模型名必填（400 PRJ_070＝4070）——均由 provider 聚合守卫裁决，错误信封原样透传。
 *
 * <p><strong>刻意不带 bean 校验注解</strong>（照 {@code AiplatformProviderAccountCreateCommand}
 * 先例）：字段合法性由 provider 写用例裁决，BFF 不加戏不重复校验。语义键即引用腿
 * ——建行后即可被绑定（绑定改配置写口的即时校验放行值＝清单 enabled=true 键集）；
 * 「勾选入库」（远端清单建议入库条）复用本写口：modelName 填所选条目 modelId、语义键
 * 人工命名。{@code displayName} 可空（null/空白＝回落语义键展示）；{@code enabled}/
 * {@code thinkingEnabled} 为 <strong>Boolean 装箱</strong>（与 provider 命令同型）：
 * 缺省＝null 透传＝provider 缺省（enabled true 启用、thinkingEnabled false 显式关）
 * ——若用原生 boolean，北向缺省会被绑定层落成 false（enabled 语义反了：停用）。
 * {@code inputModalities} 为支持输入模态（#711：如 ["text","image"]；未填/空数组＝
 * 当作不支持看图）——List 原样透传不归一。
 * 操作者身份不在命令体——经框架 {@code RequestContext}→{@code X-User-Id/X-User-Name}
 * 自动透传出站（创建即留痕，缺头由 provider 域面守卫 PRJ_034＝4034 拦，admin 不拦）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformModelConfigCreateCommand(

        /** 配置语义键（运营短名——引用腿：两座智能体/边缘点绑定的值；已存在 409 PRJ_068） */
        @Schema(description = "配置语义键（运营短名，如 flash/pro——引用腿：智能体运营配置与"
                + "边缘点绑定的就是它；已存在 409 PRJ_068＝数字业务码 4068，语义键唯一——改既有"
                + "档走 PUT）", example = "doubao-lite")
        String configKey,

        /** 所属通道键（必须已存在——先建通道行再挂配置；不存在 400 PRJ_071） */
        @Schema(description = "所属通道键（必须已存在——先建通道行再挂配置；不存在 400 "
                + "PRJ_071＝数字业务码 4071）", example = "deepseek")
        String providerKey,

        /** 实际模型名（通道侧 Model ID——版本升级改配置行指向；必填 400 PRJ_070） */
        @Schema(description = "实际模型名（通道侧 Model ID，方舟名带日期后缀——季度级版本升级"
                + "改配置行指向、全部引用自动跟上；必填——缺省 400 PRJ_070＝数字业务码 4070；"
                + "「勾选入库」时填远端清单所选条目 modelId）", example = "deepseek-flash")
        String modelName,

        /** 运营显示名（后台绑定下拉的人话标签；可空＝回落语义键展示） */
        @Schema(description = "运营显示名（后台绑定下拉的人话标签；可空＝回落语义键展示）",
                example = "快模型档")
        String displayName,

        /** 启用态（装箱——缺省 null＝provider 缺省 true 启用；停用＝既有绑定装配报错、新绑定被即时校验拒绝） */
        @Schema(description = "启用态（缺省 true＝启用；停用＝既有绑定装配报错 PRJ_061、"
                + "新绑定被即时校验拒绝 PRJ_075——临时下线用停用不删行）")
        Boolean enabled,

        /** 深度思考开关（装箱——缺省 null＝provider 缺省 false 显式关；开态影响首轮延迟/质量/token） */
        @Schema(description = "深度思考开关（缺省 false＝显式关——不配置不默认拖慢首 token；开态"
                + "影响首轮延迟/质量/token，细测对比后按档开启；改完下一轮命令构建即生效）")
        Boolean thinkingEnabled,

        /** 支持输入模态（#711：如 ["text","image"]；未填/空＝当作不支持看图） */
        @Schema(description = "支持输入模态（#711：如 [\"text\", \"image\"]；未填/空数组＝"
                + "当作不支持看图）", example = "[\"text\",\"image\"]")
        List<String> inputModalities
) {
}
