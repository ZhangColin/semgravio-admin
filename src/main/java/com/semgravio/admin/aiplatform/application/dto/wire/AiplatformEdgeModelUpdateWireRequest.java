package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 边缘调用点配置写命令体的 wire 镜像——与 aiplatform {@code EdgeModelUpdateCommand}
 * （#366）字段同构：值面仅模型配置键一件（窄形拒绝误带——边缘点无 prompt/工具开关语义）。
 *
 * <p>出站序列化口径：单字段 String 无 Long/BigDecimal 特殊口径；null 出站在场（全局 Jackson
 * 含 null）＝provider 侧清空覆盖回落代码缺省 flash。配置键即时校验（#367：非空须在模型配置面
 * 有行且启用——PRJ_074/075）由 provider 写用例裁决，BFF 不代判不预校验。</p>
 *
 * @param modelConfigKey 覆盖模型配置键（null＝清空回落代码缺省 flash）
 */
public record AiplatformEdgeModelUpdateWireRequest(
        String modelConfigKey
) {
}
