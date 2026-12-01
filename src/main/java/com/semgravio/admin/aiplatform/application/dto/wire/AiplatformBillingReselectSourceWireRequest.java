package com.semgravio.admin.aiplatform.application.dto.wire;

/**
 * aiplatform 扣减源调整命令体的 wire 镜像——与 aiplatform {@code ReselectSourceCommand}（#535）
 * 字段同构：{@code {source, accountId}}（字段序同 swagger）。源码缺失/未知 BILL_024、选账户余额缺
 * 账户定格 BILL_009 归 provider 裁决。
 *
 * <p>出站序列化口径：source 为 Integer code → JSON number（ToStringSerializer 只覆盖 Long），
 * accountId Long → JSON string；null 肢照常序列化在场（source 缺省 null＝provider 判 BILL_024、
 * 项目源 accountId null＝被忽略）。</p>
 *
 * @param source    新扣减源（Integer code：1=账户余额 2=项目余额——必填 BILL_024）
 * @param accountId 选「账户余额」时的账户定格（该源必填 BILL_009；项目源忽略）
 */
public record AiplatformBillingReselectSourceWireRequest(
        Integer source,
        Long accountId
) {
}
