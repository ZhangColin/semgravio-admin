package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform「保持运行」开关命令体的 wire 镜像——与 aiplatform {@code KeepRunningToggleCommand}
 * （#740，issue #159）字段同构：{@code enabled} 必填 Boolean 装箱、{@code note} 可选 String。
 *
 * <p>出站序列化口径：{@code enabled} 为 <strong>Boolean 装箱</strong>——北向缺省＝null 出站
 * 在场（全局 Jackson 含 null），provider 侧判目标态必填违例（400 PRJ_112＝数字业务码 4112，
 * 无缺省翻转语义）；{@code note} null 出站在场（空白归一与超长判归 provider）。目标态合法性、
 * 备注长度、未生成项目守卫均由 provider 裁决，BFF 不预校验不代判（忠实透传零加戏）。</p>
 *
 * @param enabled 开关目标态（必填、无缺省翻转语义：true=打开 / false=关闭）
 * @param note    本次操作备注（可选、至多 200 字；空白归一 null）
 */
public record AiplatformKeepRunningToggleWireRequest(
        Boolean enabled,
        String note
) {
}
