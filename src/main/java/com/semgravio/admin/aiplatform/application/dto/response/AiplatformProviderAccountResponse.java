package com.semgravio.admin.aiplatform.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 平台供应商账号读面行——北向出口，逐字镜像 aiplatform
 * {@code BackofficeProviderAccountResponse}（#367 账号维护，issue #110 B1，spec #101
 * B 批；vendor 随 issue #142 对接 aiplatform #559；余额字段随 issue #151 对接
 * aiplatform #723）：GET 清单/单行、POST 创建、PUT 更新、PUT 阈值设置回执与 POST
 * 余额刷新回执清单同形（单对象行）。
 *
 * <p><strong>apiKey 一律掩码回显</strong>（{@code apiKeyMasked} 尾 4 位；null＝未配置
 * ——接口回显面零明文 key）。掩码由 provider 单点完成（{@code ProviderAccount#maskApiKey}），
 * admin <strong>忠实透传掩码值</strong>——不二次处理、不尝试解掩（spec #101：写口收
 * 全量原样出站，读与留痕一律掩码形照抄）。换账号、换 key、换 baseUrl 皆不发版不重启
 * ——下一轮命令构建即生效（模型实例缓存键含账号指纹）。{@code enabled} 为原生
 * boolean（provider 恒在场），admin 同型镜像。</p>
 *
 * <p>{@code vendor} 归一供应商——计量按模型统计与单价/峰谷匹配的维度腿；同供应商多账号
 * 行同填（如 deepseek/deepseek-2 同填 deepseek），故<strong>不等同</strong> providerKey
 * ——admin 原样透传，不从 providerKey 推导。</p>
 *
 * <p><strong>余额字段八件</strong>（#151 镜像 aiplatform #723，声明序与类型照运行实例
 * swagger）：{@code balanceQueryable}（该账号是否支持余额查询）＋{@code balanceThreshold}
 * （低余额阈值，元，缺省 100.00）＋{@code balanceAmount}（最近一次成功查询的余额；null＝
 * 尚未查询，<strong>不伪装 0</strong>）＋{@code balanceCurrency}（展示币种）＋
 * {@code balanceAvailable}（供应商返回的账户是否可用；null＝尚未查询，<strong>不伪装
 * false</strong>）＋{@code balanceLow}（当前是否低于阈值）＋{@code balanceRed}（是否已
 * 标红）＋{@code balanceCheckedAt}（最近一次成功查询时刻；null＝尚未查询）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformProviderAccountResponse(

        /** 账号键名＝协议路由前缀 */
        @Schema(description = "账号键名＝协议路由前缀", example = "volcengine")
        String providerKey,

        /** 归一供应商（计量按模型统计与单价/峰谷匹配的维度腿；同供应商多账号行同填，如 deepseek/deepseek-2 同填 deepseek） */
        @Schema(description = "归一供应商（计量按模型统计与单价/峰谷匹配的维度腿；同供应商多"
                + "账号行同填，如 deepseek/deepseek-2 同填 deepseek）", example = "deepseek")
        String vendor,

        /** 账号 baseUrl（创建上下文注入 SDK） */
        @Schema(description = "账号 baseUrl（创建上下文注入 SDK）",
                example = "https://ark.cn-beijing.volces.com/api/v3")
        String baseUrl,

        /** apiKey 掩码形（尾 4 位；null＝未配置——接口回显零明文 key，admin 忠实透传不二次处理） */
        @Schema(description = "apiKey 掩码形（尾 4 位；null＝未配置——provider 已掩码、admin "
                + "忠实透传不二次处理不尝试解掩）", example = "****ab12")
        String apiKeyMasked,

        /** 启用态（停用＝引用该账号的装配明确报错，不静默换道） */
        @Schema(description = "启用态（停用＝引用该账号的装配明确报错，不静默换道）")
        boolean enabled,

        /** 最近写者 id（null＝种子/迁移写入） */
        @Schema(description = "最近写者 id（admin 侧 TSID 十进制串；null＝种子/迁移写入）",
                example = "700210")
        String operatorId,

        /** 最近写者名（直读展示） */
        @Schema(description = "最近写者名（直读展示）", example = "运营·智能体管理员")
        String operatorName,

        /** 最近写入时刻 */
        @Schema(description = "最近写入时刻")
        LocalDateTime updatedAt,

        /** 该账号是否支持余额查询（只有供应商提供查询接口时为 true） */
        @Schema(description = "该账号是否支持余额查询（只有供应商提供查询接口时为 true）")
        boolean balanceQueryable,

        /** 低余额提醒阈值（元，缺省 100） */
        @Schema(description = "低余额提醒阈值（元，缺省 100）", example = "100.0")
        BigDecimal balanceThreshold,

        /** 最近一次成功查询的余额（展示币种口径；null＝尚未查询，不伪装 0） */
        @Schema(description = "最近一次成功查询的余额（展示币种口径；null＝尚未查询，不伪装 0）",
                example = "42.5")
        BigDecimal balanceAmount,

        /** 展示币种 */
        @Schema(description = "展示币种", example = "CNY")
        String balanceCurrency,

        /** 供应商返回的账户是否可用（null＝尚未查询，不伪装 false） */
        @Schema(description = "供应商返回的账户是否可用（null＝尚未查询，不伪装 false）")
        Boolean balanceAvailable,

        /** 当前是否低于阈值 */
        @Schema(description = "当前是否低于阈值")
        boolean balanceLow,

        /** 是否已标红（余额不足失败或账户不可用；充值回升后自动恢复） */
        @Schema(description = "是否已标红（余额不足失败或账户不可用；充值回升后自动恢复）")
        boolean balanceRed,

        /** 最近一次成功查询时刻（null＝尚未查询） */
        @Schema(description = "最近一次成功查询时刻（null＝尚未查询）")
        LocalDateTime balanceCheckedAt
) {
}
