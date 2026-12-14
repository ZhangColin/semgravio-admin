package com.semgravio.admin.aiplatform.infrastructure;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountBalanceAlertSettingsCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountBalanceThresholdCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountBalanceAlertTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformRemoteModelCatalogResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * aiplatform 供应商账号域（通道 CRUD＋远端清单拉取＋变更留痕）的 wire 契约测试
 * （对接 aiplatform #367/#368，spec #364 T3/T4，issue #110 B1——spec #101 B 批）。
 *
 * <p>契约事实（2026-11-03 对照 aiplatform 源码 {@code BackofficeProviderAccountController} /
 * {@code BackofficeProviderAccountResponse} / {@code BackofficeProviderAccountTraceResponse} /
 * {@code BackofficeRemoteModelCatalogResponse} / {@code ProviderAccountCreateCommand} /
 * {@code ProviderAccountUpdateCommand} / {@code ProviderAccount#maskApiKey} / V44 种子 /
 * {@code BackofficeModelCatalogSeamTest} 实值核实）：</p>
 * <ul>
 *   <li>七账号端点＋六余额提醒端点（#151）均包 {@code ApiResponse<T>} 信封，按信封反序列化取 {@code .data()}：清单/
 *       留痕 data 为<strong>裸 List</strong>（通道行/留痕行有界，List 直出不造分页）；
 *       单行/创建/更新回执同形（单对象）；删除回执 {@code ApiResponse<Void>}（data null
 *       ——信封即回执，同生产承接置位口形制）；远端清单拉取回执为单对象（对照结构
 *       嵌套行）。</li>
 *   <li>读面行（8 件）：{@code providerKey}（键名＝协议路由前缀）＋{@code vendor}（归一供应商
 *       ——计量按模型统计与单价/峰谷匹配的维度腿，同供应商多账号行同填、不等同 providerKey，
 *       admin 原样透传不推导；issue #142）＋{@code baseUrl}＋
 *       <strong>{@code apiKeyMasked} 掩码形（尾 4 位——provider {@code maskApiKey}
 *       单点：明文 &lt;8 位出 {@code ****}、≥8 位出 {@code ****}＋尾 4；null＝未配置）</strong>
 *       ——admin 忠实透传掩码值不二次处理不尝试解掩（spec #101）＋{@code enabled}
 *       （原生 boolean 恒在场）＋最近写者两肢（null＝种子/迁移写入）＋{@code updatedAt}。</li>
 *   <li>创建命令体（5 件）：{@code {providerKey, vendor, baseUrl, apiKey, enabled}}——逐字
 *       镜像 {@code ProviderAccountCreateCommand}（声明序同 provider swagger）。vendor 可空肢
 *       ——null 出站＝provider 缺省 providerKey 同值（BFF 不代填）；apiKey 收<strong>全量值
 *       </strong>（写面唯一明文入口；null/空白＝暂不配置）；enabled <strong>Boolean 装箱</strong>
 *       （provider 命令同型）——null 出站在场＝provider 缺省 true，若北向用原生 boolean
 *       缺省会落成 false（停用）语义反了。</li>
 *   <li>更新命令体（4 件）：{@code {vendor, baseUrl, apiKey, enabled}}——逐字镜像
 *       {@code ProviderAccountUpdateCommand}（声明序同 provider swagger，vendor 居首）。baseUrl
 *       终态替换；vendor、apiKey 与 enabled <strong>缺省＝保持现值</strong>（三可空肢在 wire
 *       请求体上保真——null 出站在场＝保持现值，不臆造默认值；携现值掩码形同判保持＝
 *       round-trip 安全；换归一＝显式写新值）。判定全在 provider 侧，admin 零推导。</li>
 *   <li>留痕行（12 件）：{@code id}（TSID 十进制串）＋old&#42;/new&#42; 四件对（vendor/
 *       baseUrl/apiKeyMasked 掩码快照/enabled——oldEnabled/newEnabled 为 Boolean 装箱，
 *       创建痕 old 全 null、删除痕 new 全 null；vendor 两肢 V80 前历史痕皆 null——加列
 *       无回填如实透传）＋操作者两肢＋{@code operatedAt}。append-only 跨行存活（行删除后
 *       留痕仍可读）。</li>
 *   <li>远端清单回执（4 件）：{@code providerKey}＋{@code pulledAt}＋
 *       {@code remoteModels[]}（modelId/name/status/domain/inputModalities/trackedConfigKeys——空＝远端
 *       有库里无建议入库，非空＝已入库配置键清单；status 如实转述上游：无＝活跃、
 *       Shutdown/Retiring＝下架/退场中）＋{@code staleConfigs[]}（configKey/modelName/
 *       displayName/enabled——库内指向远端已无）。字段名随模型配置域改名（tierKey→
 *       configKey，issue #142）。拉取无请求体（null body）。</li>
 *   <li>错误透传（PRJ 域码 4×1000＋序号）：PRJ_065→4065（404 通道不存在——单行/更新/
 *       删除/拉取/留痕五端点同语义）；PRJ_067→4067（409 键名已存在——创建）；PRJ_069→
 *       4069（400 baseUrl 必填——创建/更新）；PRJ_087→4087（400 vendor 受控值不合法
 *       ——创建/更新，显式值才校验）；PRJ_034→4034（400 操作者不能为空——
 *       创建/更新/删除写操作必留痕，admin 不拦）；PRJ_072→4072（409 仍被模型配置或候选行
 *       引用——删除，上游文案 #146 终检追平）；PRJ_076→4076（400 通道 key 空——拉取前置，无凭证不打上游）；
 *       PRJ_077→4077（502 上游不可用——拉取明确报错不静默）——fail-fast 原样透传，
 *       admin 不映射不翻译。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire 反序列化
 * ——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP
 * 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformProviderAccountClientContractTest {

    /** 通道键（V44 种子两通道之一——V79 已清 volcengine 收敛为 deepseek 单通道，fixture 键名沿用历史种子）。 */
    private static final String PROVIDER_KEY = "volcengine";

    /**
     * aiplatform GET /api/backoffice/provider-accounts 的真实成功响应形状（裸 List、按键序）：
     * deepseek 主通道（apiKeyMasked null＝未配置）＋volcengine（掩码尾 4 位）＋deepseek-2
     * 同供应商多账号行——vendor 与 providerKey 不同值（同供应商多账号行同填 deepseek），
     * 钉读面 vendor 原样透传、admin 不从 providerKey 推导。
     */
    private static final String PROVIDERS_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "providerKey": "deepseek",
                  "vendor": "deepseek",
                  "baseUrl": "https://api.deepseek.com",
                  "apiKeyMasked": null,
                  "enabled": true,
                  "operatorId": null,
                  "operatorName": null,
                  "updatedAt": "2026-10-20T10:00:00",
                  "balanceQueryable": true,
                  "balanceThreshold": 100.00,
                  "balanceAmount": null,
                  "balanceCurrency": "CNY",
                  "balanceAvailable": null,
                  "balanceLow": false,
                  "balanceRed": false,
                  "balanceCheckedAt": null
                },
                {
                  "providerKey": "deepseek-2",
                  "vendor": "deepseek",
                  "baseUrl": "https://api.deepseek.com/beta",
                  "apiKeyMasked": "****9f2c",
                  "enabled": true,
                  "operatorId": "700210",
                  "operatorName": "运营·智能体管理员",
                  "updatedAt": "2026-11-02T15:20:00",
                  "balanceQueryable": false,
                  "balanceThreshold": 100.00,
                  "balanceAmount": null,
                  "balanceCurrency": "CNY",
                  "balanceAvailable": null,
                  "balanceLow": false,
                  "balanceRed": false,
                  "balanceCheckedAt": null
                },
                {
                  "providerKey": "volcengine",
                  "vendor": "volcengine",
                  "baseUrl": "https://ark.cn-beijing.volces.com/api/v3",
                  "apiKeyMasked": "****cd12",
                  "enabled": true,
                  "operatorId": null,
                  "operatorName": null,
                  "updatedAt": "2026-10-20T10:00:00",
                  "balanceQueryable": true,
                  "balanceThreshold": 50.00,
                  "balanceAmount": 42.5,
                  "balanceCurrency": "CNY",
                  "balanceAvailable": true,
                  "balanceLow": true,
                  "balanceRed": false,
                  "balanceCheckedAt": "2026-11-02T15:20:00"
                }
              ],
              "requestId": "req-mp1a2b",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/provider-accounts/{providerKey} 与 POST/PUT 回执的真实
     * 成功响应形状（运维中代表面）：apiKey 掩码尾 4 位＋最近写者两肢俱全（区别于种子行
     * null——掩码形照 provider 实值，admin 不二次处理）。
     */
    private static final String PROVIDER_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "providerKey": "volcengine",
                "vendor": "volcengine",
                "baseUrl": "https://ark.cn-beijing.volces.com/api/v3",
                "apiKeyMasked": "****cd12",
                "enabled": true,
                "operatorId": "700210",
                "operatorName": "运营·智能体管理员",
                "updatedAt": "2026-11-02T15:20:00",
                "balanceQueryable": true,
                "balanceThreshold": 100.0,
                "balanceAmount": 42.5,
                "balanceCurrency": "CNY",
                "balanceAvailable": true,
                "balanceLow": true,
                "balanceRed": false,
                "balanceCheckedAt": "2026-11-02T15:20:00"
              },
              "requestId": "req-mp3c4d",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/provider-accounts/{providerKey}/traces 的真实成功响应
     * 形状：裸 List、append-only 时间倒序（最近先）。五痕＝volcengine 键的完整时间线（id 随
     * 时刻递增、相邻痕新旧侧衔接）：首条＝换 key 更新痕（old/new apiKey 掩码两侧各一面
     * ——尾 4 足以比对哪次换了哪把 key；vendor 两侧同值）；次条＝换归一痕（old/new vendor
     * 两侧各一值——归一纠正前后快照可回滚）；三条＝重建痕（old 四件全 null——首代行删后
     * 同键重建）；四条＝删除痕（new 四件全 null——行已不存在，留痕跨行存活；oldVendor
     * 有值＝删前归一快照）；末条＝V80 前创建痕（newVendor null——加列无回填，如实）。
     * oldEnabled/newEnabled 为 Boolean 装箱（创建痕 old 侧 null、删除痕 new 侧 null）。
     */
    private static final String TRACES_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "id": "3900000005555555",
                  "oldVendor": "volcengine",
                  "oldBaseUrl": "https://ark.cn-beijing.volces.com/api/v3",
                  "oldApiKeyMasked": "****ab12",
                  "oldEnabled": true,
                  "newVendor": "volcengine",
                  "newBaseUrl": "https://ark.cn-beijing.volces.com/api/v3",
                  "newApiKeyMasked": "****cd12",
                  "newEnabled": true,
                  "operatorId": "700210",
                  "operatorName": "运营·智能体管理员",
                  "operatedAt": "2026-11-02T15:20:00"
                },
                {
                  "id": "3900000004444444",
                  "oldVendor": "doubao",
                  "oldBaseUrl": "https://ark.cn-beijing.volces.com/api/v3",
                  "oldApiKeyMasked": "****ab12",
                  "oldEnabled": true,
                  "newVendor": "volcengine",
                  "newBaseUrl": "https://ark.cn-beijing.volces.com/api/v3",
                  "newApiKeyMasked": "****ab12",
                  "newEnabled": true,
                  "operatorId": "700210",
                  "operatorName": "运营·智能体管理员",
                  "operatedAt": "2026-10-21T09:00:00"
                },
                {
                  "id": "3900000003333333",
                  "oldVendor": null,
                  "oldBaseUrl": null,
                  "oldApiKeyMasked": null,
                  "oldEnabled": null,
                  "newVendor": "doubao",
                  "newBaseUrl": "https://ark.cn-beijing.volces.com/api/v3",
                  "newApiKeyMasked": "****ab12",
                  "newEnabled": true,
                  "operatorId": "700100",
                  "operatorName": "运营·平台管理员",
                  "operatedAt": "2026-10-20T10:00:00"
                },
                {
                  "id": "3900000002222222",
                  "oldVendor": "volcengine",
                  "oldBaseUrl": "https://ark.cn-beijing.volces.com/api/v2",
                  "oldApiKeyMasked": "****9f2c",
                  "oldEnabled": true,
                  "newVendor": null,
                  "newBaseUrl": null,
                  "newApiKeyMasked": null,
                  "newEnabled": null,
                  "operatorId": "700210",
                  "operatorName": "运营·智能体管理员",
                  "operatedAt": "2026-10-18T09:30:00"
                },
                {
                  "id": "3900000001111111",
                  "oldVendor": null,
                  "oldBaseUrl": null,
                  "oldApiKeyMasked": null,
                  "oldEnabled": null,
                  "newVendor": null,
                  "newBaseUrl": "https://ark.cn-beijing.volces.com/api/v2",
                  "newApiKeyMasked": "****9f2c",
                  "newEnabled": true,
                  "operatorId": "700100",
                  "operatorName": "运营·平台管理员",
                  "operatedAt": "2026-10-12T08:00:00"
                }
              ],
              "requestId": "req-mp5e6f",
              "errors": null
            }
            """;

    /**
     * aiplatform POST /api/backoffice/provider-accounts/{providerKey}/remote-models 的真实
     * 成功响应形状（种子实值＋BackofficeModelCatalogSeamTest 语义缩影）：远端五条
     * （modelId 序稳定）——已入库三条（trackedConfigKeys 非空：flash→
     * deepseek-v4-flash-ga-260731／pro→deepseek-v4-pro-ga-260813／doubao-flagship→
     * doubao-seed-2-1-pro-260915）＋建议入库一条（trackedConfigKeys 空——远端有库里无）
     * ＋下架一条（status=Shutdown 如实转述，未入库）；库内过时一条（staleConfigs——实际
     * 模型名 deepseek-v3-0324 不在远端清单〔对照语义的定义判据，provider 自家 seam 测试
     * 用不在清单的 m-gone-2512 同款〕）。
     */
    private static final String REMOTE_CATALOG_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "providerKey": "volcengine",
                "pulledAt": "2026-11-03T09:00:00",
                "remoteModels": [
                  {
                    "modelId": "deepseek-v4-flash-ga-260731",
                    "name": "DeepSeek V4 Flash",
                    "status": null,
                    "domain": "LLM",
                    "inputModalities": ["text", "image"],
                    "trackedConfigKeys": ["flash"]
                  },
                  {
                    "modelId": "deepseek-v4-pro-ga-260813",
                    "name": "DeepSeek V4 Pro",
                    "status": null,
                    "domain": "LLM",
                    "inputModalities": ["text"],
                    "trackedConfigKeys": ["pro"]
                  },
                  {
                    "modelId": "doubao-seed-2-1-flash-250615",
                    "name": "Doubao Seed 2.1 Flash",
                    "status": null,
                    "domain": "LLM",
                    "inputModalities": [],
                    "trackedConfigKeys": []
                  },
                  {
                    "modelId": "doubao-seed-2-1-pro-260915",
                    "name": "Doubao Seed 2.1 Pro",
                    "status": null,
                    "domain": "LLM",
                    "inputModalities": ["text", "image"],
                    "trackedConfigKeys": ["doubao-flagship"]
                  },
                  {
                    "modelId": "doubao-seed-1-6-250615",
                    "name": "Doubao Seed 1.6",
                    "status": "Shutdown",
                    "domain": "LLM",
                    "inputModalities": [],
                    "trackedConfigKeys": []
                  }
                ],
                "staleConfigs": [
                  {
                    "configKey": "deepseek-v3",
                    "modelName": "deepseek-v3-0324",
                    "displayName": "DeepSeek V3（退场版）",
                    "enabled": false
                  }
                ]
              },
              "requestId": "req-mp7g8h",
              "errors": null
            }
            """;

    /** 删除回执（ApiResponse<Void>——data null，信封即回执）：删成无面。 */
    private static final String VOID_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": null,
              "requestId": "req-mp9i0j",
              "errors": null
            }
            """;

    /** 余额告警读面（#151 镜像 provider #723）：收件邮箱随包＋两告警行（低余额不红／标红不低）。 */
    private static final String BALANCE_ALERTS_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "recipientEmail": "ops@example.com",
                "alerts": [
                  {
                    "providerKey": "deepseek",
                    "balanceAmount": 42.5,
                    "balanceCurrency": "CNY",
                    "balanceThreshold": 100.00,
                    "low": true,
                    "red": false,
                    "checkedAt": "2026-12-14T09:00:00"
                  },
                  {
                    "providerKey": "volcengine",
                    "balanceAmount": 0.0,
                    "balanceCurrency": "CNY",
                    "balanceThreshold": 50.00,
                    "low": false,
                    "red": true,
                    "checkedAt": "2026-12-14T09:00:00"
                  }
                ]
              },
              "requestId": "req-bal1a2",
              "errors": null
            }
            """;

    /** 余额提醒全局设置读面／写口回执：收件邮箱＋最近调整操作者两肢＋时刻。 */
    private static final String BALANCE_ALERT_SETTINGS_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "recipientEmail": "ops@example.com",
                "operatorId": "700210",
                "operatorName": "运营·余额管理员",
                "updatedAt": "2026-12-14T09:30:00"
              },
              "requestId": "req-bal3c4",
              "errors": null
            }
            """;

    /** 余额提醒全局设置读面（未配置态）：recipientEmail 与最近调整操作者全部 null——如实透传不伪装空串。 */
    private static final String BALANCE_ALERT_SETTINGS_NULL_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "recipientEmail": null,
                "operatorId": null,
                "operatorName": null,
                "updatedAt": "2026-12-14T09:30:00"
              },
              "requestId": "req-bal5d6",
              "errors": null
            }
            """;

    /**
     * 余额提醒配置变更留痕（裸 List，最近先）：首条阈值变更（kind=2，带 providerKey、
     * old/new 值）＋次条收件邮箱变更（kind=1，providerKey null、oldValue null）——id 为
     * int64 JSON number（不套 TSID 字符串）。
     */
    private static final String BALANCE_ALERT_TRACES_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "id": 700300000000002,
                  "kind": 2,
                  "kindName": "阈值",
                  "providerKey": "deepseek",
                  "oldValue": "100.00",
                  "newValue": "80.00",
                  "operatorId": "700210",
                  "operatorName": "运营·余额管理员",
                  "createdAt": "2026-12-14T09:30:00"
                },
                {
                  "id": 700300000000001,
                  "kind": 1,
                  "kindName": "收件邮箱",
                  "providerKey": null,
                  "oldValue": null,
                  "newValue": "ops@example.com",
                  "operatorId": "700100",
                  "operatorName": "运营·平台管理员",
                  "createdAt": "2026-12-14T09:00:00"
                }
              ],
              "requestId": "req-bal7e8",
              "errors": null
            }
            """;

    /** 通道不存在：HTTP 404 + 信封 code=4065（PRJ_065，域码 4——单行/更新/删除/拉取/留痕同语义）。 */
    private static final String PRJ_065_ERROR_ENVELOPE = """
            {
              "code": 4065,
              "message": "模型供应商通道不存在",
              "data": null,
              "requestId": "req-mpk1l2",
              "errors": null
            }
            """;

    /** 键名已存在：HTTP 409 + 信封 code=4067（PRJ_067——创建）。 */
    private static final String PRJ_067_ERROR_ENVELOPE = """
            {
              "code": 4067,
              "message": "模型供应商通道已存在（键名唯一——改既有行走 PUT）",
              "data": null,
              "requestId": "req-mpm3n4",
              "errors": null
            }
            """;

    /** baseUrl 必填：HTTP 400 + 信封 code=4069（PRJ_069——创建/更新）。 */
    private static final String PRJ_069_ERROR_ENVELOPE = """
            {
              "code": 4069,
              "message": "通道配置字段不完整（baseUrl 必填）",
              "data": null,
              "requestId": "req-mpo5p6",
              "errors": null
            }
            """;

    /** vendor 受控值不合法（显式值才校验——创建/更新同语义）：HTTP 400 + 信封 code=4087（PRJ_087）。 */
    private static final String PRJ_087_ERROR_ENVELOPE = """
            {
              "code": 4087,
              "message": "通道 vendor 受控值不合法：DeepSeek（小写字母/数字/连字符，1-50 位、字母数字起止）",
              "data": null,
              "requestId": "req-mpy5z6",
              "errors": null
            }
            """;

    /** 操作者缺头（写操作必留痕——域面守卫拦）：HTTP 400 + 信封 code=4034（PRJ_034）。 */
    private static final String PRJ_034_ERROR_ENVELOPE = """
            {
              "code": 4034,
              "message": "操作者不能为空",
              "data": null,
              "requestId": "req-mpq7r8",
              "errors": null
            }
            """;

    /** 余额提醒阈值必须大于 0（元）：HTTP 400 + 信封 code=4107（PRJ_107）。 */
    private static final String PRJ_107_ERROR_ENVELOPE = """
            {
              "code": 4107,
              "message": "余额提醒阈值必须大于 0（元）：0",
              "data": null,
              "requestId": "req-bal107x",
              "errors": null
            }
            """;

    /** 收件邮箱格式不对：HTTP 400 + 信封 code=4108（PRJ_108）。 */
    private static final String PRJ_108_ERROR_ENVELOPE = """
            {
              "code": 4108,
              "message": "收件邮箱格式不对：not-an-email",
              "data": null,
              "requestId": "req-bal108x",
              "errors": null
            }
            """;

    /** 仍被模型配置或候选行引用（悬空引用拦截）：HTTP 409 + 信封 code=4072（PRJ_072——删除，上游现行文案）。 */
    private static final String PRJ_072_ERROR_ENVELOPE = """
            {
              "code": 4072,
              "message": "该通道仍被模型配置或候选行引用，先删改这些配置行（候选随档删）再删通道",
              "data": null,
              "requestId": "req-mps9t0",
              "errors": null
            }
            """;

    /** 通道 key 空（拉取前置——无凭证不打上游）：HTTP 400 + 信封 code=4076（PRJ_076）。 */
    private static final String PRJ_076_ERROR_ENVELOPE = """
            {
              "code": 4076,
              "message": "该通道未配置 apiKey，无法拉取模型清单：deepseek（先在通道配置填 key 后重试）",
              "data": null,
              "requestId": "req-mpu1v2",
              "errors": null
            }
            """;

    /** 上游不可用（明确报错不静默——带理由）：HTTP 502 + 信封 code=4077（PRJ_077）。 */
    private static final String PRJ_077_ERROR_ENVELOPE = """
            {
              "code": 4077,
              "message": "模型清单拉取失败：ConnectTimeout（上游不可用或响应异常——检查通道 baseUrl/key 与供应商可用性后重拉）",
              "data": null,
              "requestId": "req-mpw3x4",
              "errors": null
            }
            """;

    // ========== 清单读面（GET /provider-accounts：裸 List + apiKeyMasked 掩码形照实绑定）==========

    @Test
    void given_providersRead_when_listProviders_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                PROVIDERS_ENVELOPE, wireUrl, new String[1]);

        appService.listProviders();

        // 出站 wire 形状逐字镜像 provider 契约：GET /api/backoffice/provider-accounts（裸顶层、
        // 无查询参数——通道行有界不造分页）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/provider-accounts");
    }

    @Test
    void given_providersEnvelope_when_listProviders_then_maskedKeyBoundAsIsOrNullForUnset() {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                PROVIDERS_ENVELOPE, new String[1], new String[1]);

        List<AiplatformProviderAccountResponse> providers = appService.listProviders();

        // 信封正确拆开——证明 MODEL_PROVIDER_LIST_TYPEREF 按 ApiResponse<List<…>> 裸 List
        // 反序列化；三通道行按键序
        assertThat(providers).hasSize(3);

        // 未配置通道：apiKeyMasked null 如实绑定（掩码单点 null＝未配置——admin 不二次处理）
        var deepseek = providers.get(0);
        assertThat(deepseek.providerKey()).isEqualTo("deepseek");
        assertThat(deepseek.vendor()).isEqualTo("deepseek");
        assertThat(deepseek.baseUrl()).isEqualTo("https://api.deepseek.com");
        assertThat(deepseek.apiKeyMasked()).isNull();
        assertThat(deepseek.enabled()).isTrue();
        // 种子写入：最近写者两肢 null
        assertThat(deepseek.operatorId()).isNull();
        assertThat(deepseek.operatorName()).isNull();
        assertThat(deepseek.updatedAt()).isEqualTo("2026-10-20T10:00:00");
        // 余额字段八件：尚未查询的账号 null 如实绑定不伪装 0/false
        assertThat(deepseek.balanceQueryable()).isTrue();
        assertThat(deepseek.balanceThreshold()).isEqualByComparingTo("100.00");
        assertThat(deepseek.balanceAmount()).isNull();
        assertThat(deepseek.balanceCurrency()).isEqualTo("CNY");
        assertThat(deepseek.balanceAvailable()).isNull();
        assertThat(deepseek.balanceLow()).isFalse();
        assertThat(deepseek.balanceRed()).isFalse();
        assertThat(deepseek.balanceCheckedAt()).isNull();

        // 同供应商多账号行：vendor（deepseek）≠ providerKey（deepseek-2）——归一供应商原样
        // 透传，admin 不从 providerKey 推导
        var secondAccount = providers.get(1);
        assertThat(secondAccount.providerKey()).isEqualTo("deepseek-2");
        assertThat(secondAccount.vendor()).isEqualTo("deepseek");
        assertThat(secondAccount.baseUrl()).isEqualTo("https://api.deepseek.com/beta");
        assertThat(secondAccount.apiKeyMasked()).isEqualTo("****9f2c");
        assertThat(secondAccount.balanceQueryable()).isFalse();

        // 已配置通道：apiKeyMasked 掩码形照 provider 实值绑定（尾 4 位——不二次处理不尝试解掩）
        var volcengine = providers.get(2);
        assertThat(volcengine.providerKey()).isEqualTo("volcengine");
        assertThat(volcengine.vendor()).isEqualTo("volcengine");
        assertThat(volcengine.baseUrl()).isEqualTo("https://ark.cn-beijing.volces.com/api/v3");
        assertThat(volcengine.apiKeyMasked()).isEqualTo("****cd12");
        assertThat(volcengine.enabled()).isTrue();
        // 已查询账号八件全绑定（数值 JSON number 绑定 BigDecimal，可空 Boolean 装箱 true）
        assertThat(volcengine.balanceQueryable()).isTrue();
        assertThat(volcengine.balanceThreshold()).isEqualByComparingTo("50.00");
        assertThat(volcengine.balanceAmount()).isEqualByComparingTo("42.5");
        assertThat(volcengine.balanceCurrency()).isEqualTo("CNY");
        assertThat(volcengine.balanceAvailable()).isTrue();
        assertThat(volcengine.balanceLow()).isTrue();
        assertThat(volcengine.balanceRed()).isFalse();
        assertThat(volcengine.balanceCheckedAt()).isEqualTo("2026-11-02T15:20:00");
    }

    // ========== 单行读面（GET /provider-accounts/{providerKey}：providerKey 路径参数透传）==========

    @Test
    void given_providerKey_when_getProvider_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                PROVIDER_ENVELOPE, wireUrl, new String[1]);

        appService.getProvider(PROVIDER_KEY);

        // providerKey 为字符串路径参数透传（键名即协议路由前缀），admin 不解析不预校验——
        // 未知键由 provider 判 404 PRJ_065（spec #101）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/provider-accounts/" + PROVIDER_KEY);
    }

    @Test
    void given_providerEnvelope_when_getProvider_then_eightFacetsBoundWithMaskedKey() {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                PROVIDER_ENVELOPE, new String[1], new String[1]);

        AiplatformProviderAccountResponse provider = appService.getProvider(PROVIDER_KEY);

        // 信封正确拆开——证明 MODEL_PROVIDER_TYPEREF 按 ApiResponse<…> 单对象反序列化；
        // 八件全绑定（运维中代表面：掩码＋最近写者俱全；vendor 紧随 providerKey）
        assertThat(provider.providerKey()).isEqualTo("volcengine");
        assertThat(provider.vendor()).isEqualTo("volcengine");
        assertThat(provider.baseUrl()).isEqualTo("https://ark.cn-beijing.volces.com/api/v3");
        assertThat(provider.apiKeyMasked()).isEqualTo("****cd12");
        assertThat(provider.enabled()).isTrue();
        assertThat(provider.operatorId()).isEqualTo("700210");
        assertThat(provider.operatorName()).isEqualTo("运营·智能体管理员");
        assertThat(provider.updatedAt()).isEqualTo("2026-11-02T15:20:00");
        // 余额字段八件（#151）：阈值/余额/可用/低阈值/标红/查询时刻全绑定
        assertThat(provider.balanceQueryable()).isTrue();
        assertThat(provider.balanceThreshold()).isEqualByComparingTo("100.0");
        assertThat(provider.balanceAmount()).isEqualByComparingTo("42.5");
        assertThat(provider.balanceCurrency()).isEqualTo("CNY");
        assertThat(provider.balanceAvailable()).isTrue();
        assertThat(provider.balanceLow()).isTrue();
        assertThat(provider.balanceRed()).isFalse();
        assertThat(provider.balanceCheckedAt()).isEqualTo("2026-11-02T15:20:00");
    }

    // ========== 创建（POST /provider-accounts：五件命令体——vendor 归一供应商、apiKey 收全量、enabled 装箱）==========

    @Test
    void given_createCommand_when_createProvider_then_wireUrlAndBodyMirrorProviderContract() throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                PROVIDER_ENVELOPE, wireUrl, wireBody);

        appService.createProvider(new AiplatformProviderAccountCreateCommand(
                "deepseek-2", "deepseek", "https://api.deepseek.com", "sk-real-secret-key-9f2c", true));

        // 出站 wire 形状逐字镜像 provider 契约：POST /api/backoffice/provider-accounts，
        // 命令体 {providerKey, vendor, baseUrl, apiKey, enabled} 五字段——逐字镜像
        // ProviderAccountCreateCommand（声明序同 provider swagger），无增删；vendor 归一供应商
        // 原样出站（同供应商多账号行同填——BFF 不从 providerKey 推导）；apiKey 全量值原样
        // 出站（写面唯一明文入口）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/provider-accounts");
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable()
                .containsExactly("providerKey", "vendor", "baseUrl", "apiKey", "enabled");
        assertThat(body.path("providerKey").asText()).isEqualTo("deepseek-2");
        assertThat(body.path("vendor").asText()).isEqualTo("deepseek");
        assertThat(body.path("baseUrl").asText()).isEqualTo("https://api.deepseek.com");
        assertThat(body.path("apiKey").asText()).isEqualTo("sk-real-secret-key-9f2c");
        assertThat(body.path("enabled").asBoolean()).isTrue();
    }

    @Test
    void given_createCommandWithDefaults_when_createProvider_then_nullsSerializedPresentNotOmitted() throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                PROVIDER_ENVELOPE, new String[1], wireBody);

        // vendor 缺省＋暂不配置 key＋enabled 缺省：vendor/apiKey/enabled null 出站——null
        // 在场而非缺省（全局 Jackson 含 null）；enabled 装箱 Boolean 与 provider 命令同型
        // ——原生 boolean 会把缺省绑成 false 停用，语义反了；vendor「缺省＝providerKey 同值」
        // 归 provider 写用例裁决，BFF 不代填
        appService.createProvider(new AiplatformProviderAccountCreateCommand(
                "moonshot", null, "https://api.moonshot.cn/v1", null, null));

        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable()
                .containsExactly("providerKey", "vendor", "baseUrl", "apiKey", "enabled");
        assertThat(body.path("vendor").isNull()).isTrue();
        assertThat(body.path("apiKey").isNull()).isTrue();
        assertThat(body.path("enabled").isNull()).isTrue();
    }

    @Test
    void given_createReceiptEnvelope_when_createProvider_then_receiptMasked() {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                PROVIDER_ENVELOPE, new String[1], new String[1]);

        AiplatformProviderAccountResponse receipt = appService.createProvider(
                new AiplatformProviderAccountCreateCommand(
                        "volcengine", null, "https://ark.cn-beijing.volces.com/api/v3",
                        "sk-real-secret-key-cd12", null));

        // 回执 apiKey 已掩码（尾 4 位忠实透传——provider 单点掩码，admin 不触碰明文不二次处理）
        assertThat(receipt.providerKey()).isEqualTo("volcengine");
        assertThat(receipt.apiKeyMasked()).isEqualTo("****cd12");
        assertThat(receipt.updatedAt()).isEqualTo("2026-11-02T15:20:00");
        // 创建回执同形含 8 余额字段
        assertThat(receipt.balanceQueryable()).isTrue();
        assertThat(receipt.balanceThreshold()).isEqualByComparingTo("100.0");
        assertThat(receipt.balanceAmount()).isEqualByComparingTo("42.5");
        assertThat(receipt.balanceCurrency()).isEqualTo("CNY");
        assertThat(receipt.balanceAvailable()).isTrue();
        assertThat(receipt.balanceLow()).isTrue();
        assertThat(receipt.balanceRed()).isFalse();
        assertThat(receipt.balanceCheckedAt()).isEqualTo("2026-11-02T15:20:00");
    }

    // ========== 更新（PUT /provider-accounts/{providerKey}：vendor 居首四件命令体，缺省肢＝保持现值，wire 保真）==========

    @Test
    void given_updateCommandWithExplicitLimbs_when_updateProvider_then_wireUrlAndBodyMirrorProviderContract() throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                PROVIDER_ENVELOPE, wireUrl, wireBody);

        appService.updateProvider(PROVIDER_KEY, new AiplatformProviderAccountUpdateCommand(
                "doubao", "https://ark.cn-beijing.volces.com/api/v3", "sk-new-secret-key-77e1", false));

        // 出站 wire 形状逐字镜像 provider 契约：PUT /api/backoffice/provider-accounts/{providerKey}，
        // 命令体 {vendor, baseUrl, apiKey, enabled} 四字段——逐字镜像 ProviderAccountUpdateCommand
        // （声明序同 provider swagger，vendor 居首）；显式写 vendor＝换归一原样出站、换 key 携
        // 全量新值（写面唯一明文入口）、显式 false＝有意停用
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/provider-accounts/" + PROVIDER_KEY);
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable()
                .containsExactly("vendor", "baseUrl", "apiKey", "enabled");
        assertThat(body.path("vendor").asText()).isEqualTo("doubao");
        assertThat(body.path("baseUrl").asText()).isEqualTo("https://ark.cn-beijing.volces.com/api/v3");
        assertThat(body.path("apiKey").asText()).isEqualTo("sk-new-secret-key-77e1");
        assertThat(body.path("enabled").asBoolean()).isFalse();
    }

    @Test
    void given_updateCommandWithDefaultedLimbs_when_updateProvider_then_nullsKeepCurrentOnWire() throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                PROVIDER_ENVELOPE, new String[1], wireBody);

        // 只换 baseUrl（换地址）：vendor/apiKey/enabled 缺省＝保持现值——三可空肢 null 出站在场
        // （全局 Jackson 含 null），不臆造默认值；provider 侧 null＝保持现值（apiKey 读面只出
        // 掩码、缺省清空＝读一次即丢 key；enabled 缺省翻转会把停用通道意外复启；vendor 缺省
        // 翻转会误切计量/单价匹配维度）
        appService.updateProvider(PROVIDER_KEY,
                new AiplatformProviderAccountUpdateCommand(null, "https://ark.cn-beijing.volces.com/api/v4", null, null));

        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable()
                .containsExactly("vendor", "baseUrl", "apiKey", "enabled");
        assertThat(body.path("vendor").isNull()).isTrue();
        assertThat(body.path("baseUrl").asText()).isEqualTo("https://ark.cn-beijing.volces.com/api/v4");
        assertThat(body.path("apiKey").isNull()).isTrue();
        assertThat(body.path("enabled").isNull()).isTrue();
    }

    @Test
    void given_updateReceiptEnvelope_when_updateProvider_then_receiptSameShapeAsGet() {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                PROVIDER_ENVELOPE, new String[1], new String[1]);

        AiplatformProviderAccountResponse receipt = appService.updateProvider(PROVIDER_KEY,
                new AiplatformProviderAccountUpdateCommand(null,
                        "https://ark.cn-beijing.volces.com/api/v3", null, null));

        // 回执＝写入后读面（与 GET 同形——provider 落库后重读同一视图）：vendor 随行、十六件全绑定
        assertThat(receipt.vendor()).isEqualTo("volcengine");
        assertThat(receipt.apiKeyMasked()).isEqualTo("****cd12");
        assertThat(receipt.operatorId()).isEqualTo("700210");
        // 更新回执同形含 8 余额字段（全形）
        assertThat(receipt.balanceQueryable()).isTrue();
        assertThat(receipt.balanceThreshold()).isEqualByComparingTo("100.0");
        assertThat(receipt.balanceAmount()).isEqualByComparingTo("42.5");
        assertThat(receipt.balanceCurrency()).isEqualTo("CNY");
        assertThat(receipt.balanceAvailable()).isTrue();
        assertThat(receipt.balanceLow()).isTrue();
        assertThat(receipt.balanceRed()).isFalse();
        assertThat(receipt.balanceCheckedAt()).isEqualTo("2026-11-02T15:20:00");
    }

    // ========== 删除（DELETE /provider-accounts/{providerKey}：DELETE 动词＋无请求体）==========

    @Test
    void given_providerKey_when_deleteProvider_then_wireUrlMirrorsProviderContractWithNoBody() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                VOID_ENVELOPE, wireUrl, wireBody);

        appService.deleteProvider(PROVIDER_KEY);

        // DELETE 动词唯一出口（openApiClient.delete 无 body 参数）、无请求体（wireBody 记 null
        // ——stub delete 分支钉死）；回执 ApiResponse<Void> data null 信封即回执
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/provider-accounts/" + PROVIDER_KEY);
        assertThat(wireBody[0]).isNull();
    }

    // ========== 远端清单拉取（POST /provider-accounts/{providerKey}/remote-models：无请求体＋对照结构）==========

    @Test
    void given_providerKey_when_pullRemoteModels_then_wireUrlMirrorsProviderContractWithNoBody() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                REMOTE_CATALOG_ENVELOPE, wireUrl, wireBody);

        appService.pullRemoteModels(PROVIDER_KEY);

        // 拉取动作非资源创建——provider 路由原形 POST，但无请求体（null body 发空 body，
        // 同重试归档先例）；只读探测不动库（纯读动作零留痕）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/provider-accounts/" + PROVIDER_KEY + "/remote-models");
        assertThat(wireBody[0]).isNull();
    }

    @Test
    void given_remoteCatalogEnvelope_when_pullRemoteModels_then_comparisonStructureBound() {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                REMOTE_CATALOG_ENVELOPE, new String[1], new String[1]);

        AiplatformRemoteModelCatalogResponse catalog = appService.pullRemoteModels(PROVIDER_KEY);

        // 信封正确拆开——证明 REMOTE_MODEL_CATALOG_TYPEREF 按 ApiResponse<…> 单对象（含嵌套行）反序列化
        assertThat(catalog.providerKey()).isEqualTo("volcengine");
        assertThat(catalog.pulledAt()).isEqualTo("2026-11-03T09:00:00");

        // 远端五条（modelId 序稳定）：对照标记如实——已入库三条（trackedConfigKeys 非空：
        // flash→v4-flash／pro→v4-pro／doubao-flagship→doubao-seed-2-1-pro）＋建议入库一条
        // （空——远端有库里无）＋下架一条（status=Shutdown 如实转述上游、未入库）
        assertThat(catalog.remoteModels()).hasSize(5);
        var tracked = catalog.remoteModels().get(0);
        assertThat(tracked.modelId()).isEqualTo("deepseek-v4-flash-ga-260731");
        assertThat(tracked.name()).isEqualTo("DeepSeek V4 Flash");
        assertThat(tracked.status()).isNull();
        assertThat(tracked.domain()).isEqualTo("LLM");
        // #711 输入模态预填：供应商给了就原样预填（数组原序不归一）；未给为空数组
        assertThat(tracked.inputModalities()).containsExactly("text", "image");
        assertThat(tracked.trackedConfigKeys()).containsExactly("flash");
        // 已入库第二条：pro → deepseek-v4-pro-ga-260813（配置键与实际模型名一一对应）
        assertThat(catalog.remoteModels().get(1).modelId()).isEqualTo("deepseek-v4-pro-ga-260813");
        assertThat(catalog.remoteModels().get(1).inputModalities()).containsExactly("text");
        assertThat(catalog.remoteModels().get(1).trackedConfigKeys()).containsExactly("pro");

        var fresh = catalog.remoteModels().get(2);
        assertThat(fresh.modelId()).isEqualTo("doubao-seed-2-1-flash-250615");
        // 供应商未给输入模态＝空数组（空＝未填＝当作不支持看图）——区别于 null 不伪装
        assertThat(fresh.inputModalities()).isEmpty();
        // trackedConfigKeys 空＝远端有库里无（建议入库——勾选后走配置创建写口，modelName 填此 modelId）
        assertThat(fresh.trackedConfigKeys()).isEmpty();

        assertThat(catalog.remoteModels().get(3).modelId()).isEqualTo("doubao-seed-2-1-pro-260915");
        assertThat(catalog.remoteModels().get(3).inputModalities()).containsExactly("text", "image");
        assertThat(catalog.remoteModels().get(3).trackedConfigKeys()).containsExactly("doubao-flagship");

        var shutdown = catalog.remoteModels().get(4);
        assertThat(shutdown.modelId()).isEqualTo("doubao-seed-1-6-250615");
        assertThat(shutdown.status()).isEqualTo("Shutdown");
        assertThat(shutdown.inputModalities()).isEmpty();
        assertThat(shutdown.trackedConfigKeys()).isEmpty();

        // 库内过时一条：实际模型名 deepseek-v3-0324 不在远端清单（对照语义的定义判据——
        // 提示过时，升版或改指向前处置；停用配置行如实出 enabled=false）
        assertThat(catalog.staleConfigs()).hasSize(1);
        var stale = catalog.staleConfigs().get(0);
        assertThat(stale.configKey()).isEqualTo("deepseek-v3");
        assertThat(stale.modelName()).isEqualTo("deepseek-v3-0324");
        assertThat(stale.displayName()).isEqualTo("DeepSeek V3（退场版）");
        assertThat(stale.enabled()).isFalse();
    }

    // ========== 留痕读面（GET /provider-accounts/{providerKey}/traces：掩码快照＋创建/删除痕 null 形）==========

    @Test
    void given_providerKey_when_listTraces_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                TRACES_ENVELOPE, wireUrl, new String[1]);

        appService.listTraces(PROVIDER_KEY);

        // 寻址同 GET 单行读面（providerKey 透传不预校验），留痕子路径 /traces 直挂
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/provider-accounts/" + PROVIDER_KEY + "/traces");
    }

    @Test
    void given_tracesEnvelope_when_listTraces_then_maskedSnapshotsBoundWithCreateDeleteNullShapes() {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                TRACES_ENVELOPE, new String[1], new String[1]);

        List<AiplatformProviderAccountTraceResponse> traces = appService.listTraces(PROVIDER_KEY);

        // 信封正确拆开——data 为裸 List（append-only 时间倒序，最近先）；五痕覆盖五形
        assertThat(traces).hasSize(5);

        // 首条最近（换 key 更新痕）：old/new apiKey 掩码两侧各一面——尾 4 足以比对哪次换了
        // 哪把 key（ab12→cd12），不作密钥找回面；baseUrl/enabled/vendor 同值在场
        var latest = traces.get(0);
        assertThat(latest.id()).isEqualTo("3900000005555555");
        assertThat(latest.oldVendor()).isEqualTo("volcengine");
        assertThat(latest.newVendor()).isEqualTo("volcengine");
        assertThat(latest.oldApiKeyMasked()).isEqualTo("****ab12");
        assertThat(latest.oldEnabled()).isTrue();
        assertThat(latest.newApiKeyMasked()).isEqualTo("****cd12");
        assertThat(latest.newEnabled()).isTrue();
        assertThat(latest.oldBaseUrl()).isEqualTo(latest.newBaseUrl());
        assertThat(latest.operatorId()).isEqualTo("700210");
        assertThat(latest.operatorName()).isEqualTo("运营·智能体管理员");
        assertThat(latest.operatedAt()).isEqualTo("2026-11-02T15:20:00");

        // 次条（换归一痕）：old/new vendor 两侧各一值且不同（doubao→volcengine）——归一纠正
        // 前后快照可回滚；key/地址/启用态同值在场
        var reVendored = traces.get(1);
        assertThat(reVendored.id()).isEqualTo("3900000004444444");
        assertThat(reVendored.oldVendor()).isEqualTo("doubao");
        assertThat(reVendored.newVendor()).isEqualTo("volcengine");
        assertThat(reVendored.oldApiKeyMasked()).isEqualTo("****ab12");
        assertThat(reVendored.newApiKeyMasked()).isEqualTo("****ab12");
        assertThat(reVendored.operatedAt()).isEqualTo("2026-10-21T09:00:00");

        // 三条（重建痕）：old 四件全 null（含 oldVendor）——行此前不存在（首代行已删、同键
        // 重建；创建即落痕 old 全 null）
        var recreated = traces.get(2);
        assertThat(recreated.id()).isEqualTo("3900000003333333");
        assertThat(recreated.oldVendor()).isNull();
        assertThat(recreated.oldBaseUrl()).isNull();
        assertThat(recreated.oldApiKeyMasked()).isNull();
        assertThat(recreated.oldEnabled()).isNull();
        assertThat(recreated.newVendor()).isEqualTo("doubao");
        assertThat(recreated.newBaseUrl()).isEqualTo("https://ark.cn-beijing.volces.com/api/v3");
        assertThat(recreated.newApiKeyMasked()).isEqualTo("****ab12");
        assertThat(recreated.newEnabled()).isTrue();
        assertThat(recreated.operatorId()).isEqualTo("700100");
        assertThat(recreated.operatedAt()).isEqualTo("2026-10-20T10:00:00");
        // 留痕链衔接：相邻痕新旧侧逐环相扣（append-only 时间线诚实可查）——重建痕 new 侧
        // （vendor/key 掩码）＝换归一痕 old 侧；换归一痕 new 侧＝换 key 痕 old 侧
        assertThat(recreated.newVendor()).isEqualTo(reVendored.oldVendor());
        assertThat(recreated.newApiKeyMasked()).isEqualTo(reVendored.oldApiKeyMasked());
        assertThat(reVendored.newVendor()).isEqualTo(latest.oldVendor());
        assertThat(reVendored.newApiKeyMasked()).isEqualTo(latest.oldApiKeyMasked());

        // 四条（删除痕）：new 四件全 null（含 newVendor）——行已不存在；留痕跨行存活
        // （append-only 历史事实不随行消失）；oldVendor 有值＝删前归一快照
        var deleted = traces.get(3);
        assertThat(deleted.id()).isEqualTo("3900000002222222");
        assertThat(deleted.oldVendor()).isEqualTo("volcengine");
        assertThat(deleted.oldBaseUrl()).isEqualTo("https://ark.cn-beijing.volces.com/api/v2");
        assertThat(deleted.oldApiKeyMasked()).isEqualTo("****9f2c");
        assertThat(deleted.oldEnabled()).isTrue();
        assertThat(deleted.newVendor()).isNull();
        assertThat(deleted.newBaseUrl()).isNull();
        assertThat(deleted.newApiKeyMasked()).isNull();
        assertThat(deleted.newEnabled()).isNull();
        assertThat(deleted.operatedAt()).isEqualTo("2026-10-18T09:30:00");

        // 末条（V80 前创建痕）：newVendor null——留痕表加列时存量行无回填，admin 如实透传
        // 不臆造（old 侧创建痕本就全 null）；首代行 new 侧 key 掩码＝删除痕 old 侧
        var legacy = traces.get(4);
        assertThat(legacy.id()).isEqualTo("3900000001111111");
        assertThat(legacy.oldVendor()).isNull();
        assertThat(legacy.newVendor()).isNull();
        assertThat(legacy.oldBaseUrl()).isNull();
        assertThat(legacy.oldApiKeyMasked()).isNull();
        assertThat(legacy.oldEnabled()).isNull();
        assertThat(legacy.newBaseUrl()).isEqualTo("https://ark.cn-beijing.volces.com/api/v2");
        assertThat(legacy.newApiKeyMasked()).isEqualTo("****9f2c");
        assertThat(legacy.newEnabled()).isTrue();
        assertThat(legacy.newApiKeyMasked()).isEqualTo(deleted.oldApiKeyMasked());
    }

    // ========== 余额提醒域（#151 镜像 provider aiplatform #723：六操作＋账号行 8 余额字段）==========

    @Test
    void given_balanceReminderWires_when_refreshBalances_then_wireUrlAndRefreshedListMirrored() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                PROVIDERS_ENVELOPE, wireUrl, wireBody);

        List<AiplatformProviderAccountResponse> refreshed = appService.refreshProviderBalances();

        // 刷新动作非资源创建——provider 路由原形 POST、无请求体；回执＝刷新后的账号清单
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/provider-accounts/balances/refresh");
        assertThat(wireBody[0]).isNull();
        assertThat(refreshed).hasSize(3);
        // 刷新回执含余额字段：已查询账号全形、未查询账号 null 不伪装
        assertThat(refreshed.get(2).providerKey()).isEqualTo("volcengine");
        assertThat(refreshed.get(2).balanceQueryable()).isTrue();
        assertThat(refreshed.get(2).balanceThreshold()).isEqualByComparingTo("50.00");
        assertThat(refreshed.get(2).balanceAmount()).isEqualByComparingTo("42.5");
        assertThat(refreshed.get(2).balanceCurrency()).isEqualTo("CNY");
        assertThat(refreshed.get(2).balanceAvailable()).isTrue();
        assertThat(refreshed.get(2).balanceLow()).isTrue();
        assertThat(refreshed.get(2).balanceRed()).isFalse();
        assertThat(refreshed.get(2).balanceCheckedAt()).isEqualTo("2026-11-02T15:20:00");
        assertThat(refreshed.get(0).balanceAmount()).isNull();
        assertThat(refreshed.get(0).balanceAvailable()).isNull();
        assertThat(refreshed.get(0).balanceCheckedAt()).isNull();
    }

    @Test
    void given_balanceAlertsEnvelope_when_getBalanceAlerts_then_wireUrlAndAlertEntriesMirrored() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                BALANCE_ALERTS_ENVELOPE, wireUrl, new String[1]);

        var alerts = appService.getBalanceAlerts();

        // 只列低于阈值或已标红账号；收件邮箱随包
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/provider-accounts/balance-alerts");
        assertThat(alerts.recipientEmail()).isEqualTo("ops@example.com");
        assertThat(alerts.alerts()).hasSize(2);
        var lowOnly = alerts.alerts().get(0);
        assertThat(lowOnly.providerKey()).isEqualTo("deepseek");
        assertThat(lowOnly.balanceAmount()).isEqualByComparingTo("42.5");
        assertThat(lowOnly.balanceCurrency()).isEqualTo("CNY");
        assertThat(lowOnly.balanceThreshold()).isEqualByComparingTo("100.00");
        assertThat(lowOnly.low()).isTrue();
        assertThat(lowOnly.red()).isFalse();
        assertThat(lowOnly.checkedAt()).isEqualTo("2026-12-14T09:00:00");
        var redOnly = alerts.alerts().get(1);
        assertThat(redOnly.providerKey()).isEqualTo("volcengine");
        assertThat(redOnly.balanceAmount()).isEqualByComparingTo("0.0");
        assertThat(redOnly.low()).isFalse();
        assertThat(redOnly.red()).isTrue();
    }

    @Test
    void given_balanceAlertSettingsEnvelope_when_getSettings_then_wireUrlAndSettingsMirrored() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                BALANCE_ALERT_SETTINGS_ENVELOPE, wireUrl, new String[1]);

        var settings = appService.getBalanceAlertSettings();

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/provider-accounts/balance-alert-settings");
        assertThat(settings.recipientEmail()).isEqualTo("ops@example.com");
        assertThat(settings.operatorId()).isEqualTo("700210");
        assertThat(settings.operatorName()).isEqualTo("运营·余额管理员");
        assertThat(settings.updatedAt()).isEqualTo("2026-12-14T09:30:00");
    }

    @Test
    void given_unconfiguredSettingsEnvelope_when_getSettings_then_nullsPassedThroughNotDisguised() {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                BALANCE_ALERT_SETTINGS_NULL_ENVELOPE, new String[1], new String[1]);

        var settings = appService.getBalanceAlertSettings();

        // 未配置态 null 原样（不伪装空串/默认操作者）
        assertThat(settings.recipientEmail()).isNull();
        assertThat(settings.operatorId()).isNull();
        assertThat(settings.operatorName()).isNull();
        assertThat(settings.updatedAt()).isEqualTo("2026-12-14T09:30:00");
    }

    @Test
    void given_settingsCommand_when_updateBalanceAlertSettings_then_wireUrlBodyAndReceiptMirrored() throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                BALANCE_ALERT_SETTINGS_ENVELOPE, wireUrl, wireBody);

        var receipt = appService.updateBalanceAlertSettings(
                new AiplatformProviderAccountBalanceAlertSettingsCommand("ops@example.com"));

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/provider-accounts/balance-alert-settings");
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly("recipientEmail");
        assertThat(body.path("recipientEmail").asText()).isEqualTo("ops@example.com");
        // 回执同设置读面
        assertThat(receipt.recipientEmail()).isEqualTo("ops@example.com");
        assertThat(receipt.operatorId()).isEqualTo("700210");
        assertThat(receipt.operatorName()).isEqualTo("运营·余额管理员");
        assertThat(receipt.updatedAt()).isEqualTo("2026-12-14T09:30:00");
    }

    @Test
    void given_emptyOrNullRecipientEmail_when_updateBalanceAlertSettings_then_clearedOnWire() throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                BALANCE_ALERT_SETTINGS_NULL_ENVELOPE, new String[1], wireBody);

        // 空串＝清空（只提示不发邮件）原样出站
        var receipt = appService.updateBalanceAlertSettings(
                new AiplatformProviderAccountBalanceAlertSettingsCommand(""));
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.path("recipientEmail").isTextual()).isTrue();
        assertThat(body.path("recipientEmail").asText()).isEmpty();
        assertThat(receipt.recipientEmail()).isNull();

        // null 缺省肢出站在场（全局 Jackson 含 null——不省略字段）
        appService.updateBalanceAlertSettings(
                new AiplatformProviderAccountBalanceAlertSettingsCommand(null));
        var nullBody = new ObjectMapper().readTree(wireBody[0]);
        assertThat(nullBody.has("recipientEmail")).isTrue();
        assertThat(nullBody.path("recipientEmail").isNull()).isTrue();
    }

    @Test
    void given_balanceAlertTracesEnvelope_when_listTraces_then_wireUrlAndNumericIdBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                BALANCE_ALERT_TRACES_ENVELOPE, wireUrl, new String[1]);

        List<AiplatformProviderAccountBalanceAlertTraceResponse> traces =
                appService.listBalanceAlertTraces();

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/provider-accounts/balance-alert-traces");
        // 裸 List、最近先；id 按平台契约是数字（BigInteger 承接 int64 JSON number，不套 TSID 字符串）
        assertThat(traces).hasSize(2);
        var thresholdTrace = traces.get(0);
        assertThat(thresholdTrace.id()).isEqualTo(new BigInteger("700300000000002"));
        assertThat(thresholdTrace.kind()).isEqualTo(2);
        assertThat(thresholdTrace.kindName()).isEqualTo("阈值");
        assertThat(thresholdTrace.providerKey()).isEqualTo("deepseek");
        assertThat(thresholdTrace.oldValue()).isEqualTo("100.00");
        assertThat(thresholdTrace.newValue()).isEqualTo("80.00");
        assertThat(thresholdTrace.operatorId()).isEqualTo("700210");
        assertThat(thresholdTrace.operatorName()).isEqualTo("运营·余额管理员");
        assertThat(thresholdTrace.createdAt()).isEqualTo("2026-12-14T09:30:00");

        var emailTrace = traces.get(1);
        assertThat(emailTrace.id()).isEqualTo(new BigInteger("700300000000001"));
        assertThat(emailTrace.kind()).isEqualTo(1);
        assertThat(emailTrace.kindName()).isEqualTo("收件邮箱");
        assertThat(emailTrace.providerKey()).isNull();
        assertThat(emailTrace.oldValue()).isNull();
        assertThat(emailTrace.newValue()).isEqualTo("ops@example.com");
        assertThat(emailTrace.createdAt()).isEqualTo("2026-12-14T09:00:00");
    }

    @Test
    void given_thresholdCommand_when_updateBalanceThreshold_then_wireUrlBodyAndAccountRowMirrored() throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithStubTransport(
                PROVIDER_ENVELOPE, wireUrl, wireBody);

        AiplatformProviderAccountResponse receipt = appService.updateBalanceThreshold(
                PROVIDER_KEY, new AiplatformProviderAccountBalanceThresholdCommand(new BigDecimal("80.00")));

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/provider-accounts/" + PROVIDER_KEY + "/balance-threshold");
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly("threshold");
        assertThat(body.path("threshold").isNumber()).isTrue();
        assertThat(body.path("threshold").decimalValue()).isEqualByComparingTo("80.00");
        // 回执＝该账号行（含 8 个余额字段）
        assertThat(receipt.providerKey()).isEqualTo(PROVIDER_KEY);
        assertThat(receipt.balanceThreshold()).isEqualByComparingTo("100.0");
        assertThat(receipt.balanceQueryable()).isTrue();
    }

    // ========== 错误族透传（PRJ_065/067/069/087/034/072/076/077/107/108 数字业务码，不映射）==========

    @Test
    void given_prj072ErrorEnvelope_when_deleteProvider_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithErrorTransport(
                409, PRJ_072_ERROR_ENVELOPE, new String[1]);

        // 悬空引用拦截（先删改这些配置行，候选随档删）：HTTP 409 + 数字业务码 4072
        // （PRJ_072＝域码 4×1000＋72）+ provider message 原样——admin 不映射不翻译
        assertThatThrownBy(() -> appService.deleteProvider(PROVIDER_KEY))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(4072);
                    assertThat(upstream.getMessage())
                            .isEqualTo("该通道仍被模型配置或候选行引用，先删改这些配置行（候选随档删）再删通道");
                });
    }

    @Test
    void given_prj077ErrorEnvelope_when_pullRemoteModels_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithErrorTransport(
                502, PRJ_077_ERROR_ENVELOPE, new String[1]);

        // 上游不可用明确报错不静默（带理由）：HTTP 502 + 数字业务码 4077
        // （PRJ_077——检查通道 baseUrl/key 与供应商可用性后重拉）
        assertThatThrownBy(() -> appService.pullRemoteModels(PROVIDER_KEY))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(502);
                    assertThat(upstream.envelopeCode()).isEqualTo(4077);
                    assertThat(upstream.getMessage())
                            .startsWith("模型清单拉取失败：ConnectTimeout");
                });
    }

    @Test
    void given_prj076ErrorEnvelope_when_pullRemoteModels_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithErrorTransport(
                400, PRJ_076_ERROR_ENVELOPE, new String[1]);

        // 拉取前置（通道 key 空——无凭证不打上游）：HTTP 400 + 数字业务码 4076（PRJ_076）
        assertThatThrownBy(() -> appService.pullRemoteModels("deepseek"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4076);
                    assertThat(upstream.getMessage()).startsWith("该通道未配置 apiKey，无法拉取模型清单");
                });
    }

    @Test
    void given_prj065ErrorEnvelope_when_anyEndpoint_then_passThroughWithoutMapping() {
        // 未知键由 provider 裁决（admin 不预检 providerKey 字符串路径参数）：单行/更新/
        // 删除/拉取/留痕五端点同语义——HTTP 404 + 数字业务码 4065（PRJ_065）+ message 原样
        assertPrj065Passthrough("detail");
        assertPrj065Passthrough("update");
        assertPrj065Passthrough("delete");
        assertPrj065Passthrough("pullRemoteModels");
        assertPrj065Passthrough("traces");
        assertPrj065Passthrough("balanceThreshold");
    }

    /** 断言 PRJ_065 经指定端点族透传：HTTP 404＋数字业务码 4065＋message 原样。 */
    private static void assertPrj065Passthrough(String endpoint) {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithErrorTransport(
                404, PRJ_065_ERROR_ENVELOPE, new String[1]);

        var invocation = switch (endpoint) {
            case "detail" -> (Runnable) () -> appService.getProvider("moonshot");
            case "update" -> (Runnable) () -> appService.updateProvider("moonshot",
                    new AiplatformProviderAccountUpdateCommand(null, "https://api.moonshot.cn/v1", null, null));
            case "delete" -> (Runnable) () -> appService.deleteProvider("moonshot");
            case "pullRemoteModels" -> (Runnable) () -> appService.pullRemoteModels("moonshot");
            case "traces" -> (Runnable) () -> appService.listTraces("moonshot");
            case "balanceThreshold" -> (Runnable) () -> appService.updateBalanceThreshold("moonshot",
                    new AiplatformProviderAccountBalanceThresholdCommand(new BigDecimal("80.00")));
            default -> throw new IllegalArgumentException("未知端点族: " + endpoint);
        };

        assertThatThrownBy(invocation::run)
                .as("PRJ_065（数字业务码 4065）应经 %s 透传", endpoint)
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4065);
                    assertThat(upstream.getMessage()).isEqualTo("模型供应商通道不存在");
                });
    }

    @Test
    void given_prj067ErrorEnvelope_when_createProvider_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithErrorTransport(
                409, PRJ_067_ERROR_ENVELOPE, new String[1]);

        // 键名已存在（键名唯一——改既有行走 PUT）：HTTP 409 + 数字业务码 4067（PRJ_067）
        assertThatThrownBy(() -> appService.createProvider(new AiplatformProviderAccountCreateCommand(
                "volcengine", null, "https://ark.cn-beijing.volces.com/api/v3", null, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(4067);
                    assertThat(upstream.getMessage())
                            .isEqualTo("模型供应商通道已存在（键名唯一——改既有行走 PUT）");
                });
    }

    @Test
    void given_prj069ErrorEnvelope_when_createOrUpdate_then_passThroughWithoutMapping() {
        // baseUrl 必填（通道配置字段不完整）——创建/更新同语义：HTTP 400 + 数字业务码 4069
        assertPrj069Passthrough("create");
        assertPrj069Passthrough("update");
    }

    /** 断言 PRJ_069 经创建/更新透传：HTTP 400＋数字业务码 4069＋message 原样。 */
    private static void assertPrj069Passthrough(String endpoint) {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithErrorTransport(
                400, PRJ_069_ERROR_ENVELOPE, new String[1]);

        var invocation = switch (endpoint) {
            case "create" -> (Runnable) () -> appService.createProvider(
                    new AiplatformProviderAccountCreateCommand("moonshot", null, null, null, null));
            case "update" -> (Runnable) () -> appService.updateProvider("volcengine",
                    new AiplatformProviderAccountUpdateCommand(null, null, null, null));
            default -> throw new IllegalArgumentException("未知端点族: " + endpoint);
        };

        assertThatThrownBy(invocation::run)
                .as("PRJ_069（数字业务码 4069）应经 %s 透传", endpoint)
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4069);
                    assertThat(upstream.getMessage()).isEqualTo("通道配置字段不完整（baseUrl 必填）");
                });
    }

    @Test
    void given_prj034ErrorEnvelope_when_writeActions_then_passThroughWithoutMapping() {
        // 操作者缺头由 provider 域面守卫拦截（写操作必留痕，admin 不拦——透传断言即证据）：
        // 创建/更新/删除三写口同语义——HTTP 400 + 数字业务码 4034（PRJ_034）
        assertPrj034Passthrough("create");
        assertPrj034Passthrough("update");
        assertPrj034Passthrough("delete");
        assertPrj034Passthrough("balanceAlertSettingsUpdate");
        assertPrj034Passthrough("balanceThresholdUpdate");
    }

    /** 断言 PRJ_034 经三写口透传：HTTP 400＋数字业务码 4034＋message 原样。 */
    private static void assertPrj034Passthrough(String endpoint) {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithErrorTransport(
                400, PRJ_034_ERROR_ENVELOPE, new String[1]);

        var invocation = switch (endpoint) {
            case "create" -> (Runnable) () -> appService.createProvider(
                    new AiplatformProviderAccountCreateCommand(
                            "moonshot", null, "https://api.moonshot.cn/v1", null, null));
            case "update" -> (Runnable) () -> appService.updateProvider("volcengine",
                    new AiplatformProviderAccountUpdateCommand(null, "https://api.moonshot.cn/v1", null, null));
            case "delete" -> (Runnable) () -> appService.deleteProvider("volcengine");
            case "balanceAlertSettingsUpdate" -> (Runnable) () -> appService.updateBalanceAlertSettings(
                    new AiplatformProviderAccountBalanceAlertSettingsCommand("ops@example.com"));
            case "balanceThresholdUpdate" -> (Runnable) () -> appService.updateBalanceThreshold("volcengine",
                    new AiplatformProviderAccountBalanceThresholdCommand(new BigDecimal("80.00")));
            default -> throw new IllegalArgumentException("未知端点族: " + endpoint);
        };

        assertThatThrownBy(invocation::run)
                .as("PRJ_034（数字业务码 4034）应经 %s 透传", endpoint)
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4034);
                    assertThat(upstream.getMessage()).isEqualTo("操作者不能为空");
                });
    }

    @Test
    void given_prj087ErrorEnvelope_when_createOrUpdateWithInvalidVendor_then_passThroughWithoutMapping() {
        // vendor 受控值校验归 provider（显式值才校验——小写字母/数字/连字符 1-50 位、字母数字
        // 起止；admin 不预校验）：创建/更新同语义——HTTP 400 + 数字业务码 4087（PRJ_087）
        assertPrj087Passthrough("create");
        assertPrj087Passthrough("update");
    }

    /** 断言 PRJ_087 经创建/更新透传：HTTP 400＋数字业务码 4087＋message 原样。 */
    private static void assertPrj087Passthrough(String endpoint) {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithErrorTransport(
                400, PRJ_087_ERROR_ENVELOPE, new String[1]);

        var invocation = switch (endpoint) {
            case "create" -> (Runnable) () -> appService.createProvider(
                    new AiplatformProviderAccountCreateCommand("deepseek-2", "DeepSeek",
                            "https://api.deepseek.com", null, null));
            case "update" -> (Runnable) () -> appService.updateProvider("volcengine",
                    new AiplatformProviderAccountUpdateCommand("DeepSeek",
                            "https://ark.cn-beijing.volces.com/api/v3", null, null));
            default -> throw new IllegalArgumentException("未知端点族: " + endpoint);
        };

        assertThatThrownBy(invocation::run)
                .as("PRJ_087（数字业务码 4087）应经 %s 透传", endpoint)
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4087);
                    assertThat(upstream.getMessage()).isEqualTo(
                            "通道 vendor 受控值不合法：DeepSeek（小写字母/数字/连字符，1-50 位、字母数字起止）");
                });
    }

    @Test
    void given_prj107ErrorEnvelope_when_updateBalanceThreshold_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithErrorTransport(
                400, PRJ_107_ERROR_ENVELOPE, new String[1]);

        // 阈值须大于 0（元）归 provider 裁决：HTTP 400 + 数字业务码 4107（PRJ_107）+ message 原样
        assertThatThrownBy(() -> appService.updateBalanceThreshold(PROVIDER_KEY,
                new AiplatformProviderAccountBalanceThresholdCommand(BigDecimal.ZERO)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4107);
                    assertThat(upstream.getMessage()).isEqualTo("余额提醒阈值必须大于 0（元）：0");
                });
    }

    @Test
    void given_prj108ErrorEnvelope_when_updateBalanceAlertSettings_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.providerAccountAppServiceWithErrorTransport(
                400, PRJ_108_ERROR_ENVELOPE, new String[1]);

        // 收件邮箱格式归 provider 校验：HTTP 400 + 数字业务码 4108（PRJ_108）+ message 原样
        assertThatThrownBy(() -> appService.updateBalanceAlertSettings(
                new AiplatformProviderAccountBalanceAlertSettingsCommand("not-an-email")))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4108);
                    assertThat(upstream.getMessage()).isEqualTo("收件邮箱格式不对：not-an-email");
                });
    }
}
