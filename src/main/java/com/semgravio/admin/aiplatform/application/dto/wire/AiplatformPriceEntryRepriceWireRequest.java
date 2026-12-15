package com.semgravio.admin.aiplatform.application.dto.wire;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;

/**
 * aiplatform 原子改价命令体的 wire 镜像——与 aiplatform {@code RepricePriceEntryCommand}
 * （#160 后台机机面；#709 每 N 个单位——issue #153 追平）字段同构：单调用原子「关当前行＋
 * 开新行」——新行沿用被关行的匹配键（provider/model/billingItem/band），单价与币种取本命令，
 * {@code unitSize} 缺省沿用被关行。
 *
 * <p>出站序列化口径：{@code unitPrice} 为 BigDecimal → JSON 明文小数（cartisan-web 全局
 * {@code WRITE_BIGDECIMAL_AS_PLAIN} 已启用，不落科学计数）；{@code unitSize} 为
 * BigInteger → JSON number（int64 数字型别，不套 Long 字符串口径；null 照常序列化在场＝
 * 沿用被关行，由 provider 裁决）；{@code effectiveFrom} 为 Instant → ISO-8601（UTC 带 Z），
 * null 字段照常序列化在场（全局 Jackson 含 null）——「缺省即时」由 provider 裁决
 * （{@code null → Instant.now()}），BFF 不代填时点。</p>
 *
 * @param unitPrice     新价格（每 N 个计量单位多少元；非负；0＝免费档——合法性归 provider 聚合守卫 METER_004）
 * @param unitSize      每 N 个计量单位的 N（可空＝沿用被关行；须为正整数——非正归 provider METER_019）
 * @param currency      新币种（ISO 4217 代码，如 USD——非 ISO 归 provider METER_010）
 * @param effectiveFrom 新行生效起点（可空＝缺省即时；含未来时点＝预发布，对齐供应商凌晨调价；
 *                      须不早于被关行起点，否则 provider METER_005）
 */
public record AiplatformPriceEntryRepriceWireRequest(
        BigDecimal unitPrice,
        BigInteger unitSize,
        String currency,
        Instant effectiveFrom
) {
}
