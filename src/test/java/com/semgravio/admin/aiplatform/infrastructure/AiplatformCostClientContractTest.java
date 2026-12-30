package com.semgravio.admin.aiplatform.infrastructure;

import java.time.Instant;
import java.math.BigDecimal;
import java.math.BigInteger;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformCostQuery;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformCostOverviewResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectCostDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectCostResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUnpricedUsageResponse;
import com.cartisan.web.response.PageResponse;

/**
 * aiplatform 成本域（全局总览 / unpriced 全局警示 / 项目成本清单 / 单项目下钻）的 wire 契约测试
 * （对接 aiplatform #161/#164 契约，issue #67；#288 按张档位追平——issue #98）。
 *
 * <p>契约事实（2026-09-16 对照 aiplatform 源码 {@code BackofficeCostController} /
 * {@code BackofficeCostOverviewResponse} / {@code BackofficeUnpricedUsageResponse} /
 * {@code BackofficeProjectCostResponse} / {@code BackofficeProjectCostDetailResponse} /
 * {@code MeteringMessage} / {@code ErrorCodePrefix} 核实；2026-10-08 对照 {@code TokenKind}
 * （IMAGE(6,"按张")）/{@code UsageEventAggregationsImpl}（档位展开 KIND_COLUMNS 第六对
 * (IMAGE, images)——成本换算与未配价对六档同一公式）/{@code MeteringImagePricingTest} 补按张）：</p>
 * <ul>
 *   <li>四端点均包 {@code ApiResponse<T>} 信封，按信封反序列化取 {@code .data()}；项目成本清单 data 为
 *       {@code PageResponse{items,total,page,size}}（page 1-based、total JSON string——cartisan-web
 *       全局 Long→ToStringSerializer），其余三端点 data 为裸对象。</li>
 *   <li>时间窗 {@code from}/{@code to} 半开区间 [from, to)、ISO-8601 Instant（UTC 带 Z）；
 *       provider 侧可缺省（缺省＝该侧不限），北向<strong>必填</strong>（issue #67：不设默认窗口）、
 *       值逐字透传。from/to 原样回显（北向必填 ⇒ 响应恒有值）。</li>
 *   <li>{@code total}/{@code tokens} 为 TokenUsage 五档（input/output/cacheRead/cacheWrite/reasoning，
 *       primitive long——provider 序列化为 JSON 数字，非 cartisan-web 的 Long 字符串口径）；
 *       <strong>按张用量不在五档</strong>（#288 张与 token 并列不混算——按张事件 token 五档为零，
 *       张数只进成本换算与未配价标注的档位展开）。</li>
 *   <li>{@code cost} 为 {@code Map<币种, BigDecimal>}（键 = ISO 4217 币种码，分桶直读不折算）；
 *       <strong>含图片生成成本</strong>（按张档位行 × 张数、与 token 成本同桶相加不单列——token 与
 *       按张对六档同一换算公式，混算后 JSON 无从区分按张分量）；无生效单价的分量不进 cost
 *       （不伪装 0，按张档同口径），其档位在 unpriced 如实呈现。</li>
 *   <li>{@code byModel}/{@code byAgentKind} 分解镜像：byModel＝provider+model+tokens 三字段；
 *       byAgentKind＝agentKind 裸维度串（dims 原值）+ agentKindName 中文名随行（aiplatform#186
 *       已落——主链经智能体配置回解，naming/classify 等辅助标记为 null）+ tokens；
 *       {@code byBillingItem}（#710 计费项改造，issue #153）＝计费项聚合项五件
 *       billingItem/billingItemName/meteringUnit/quantity/cost（各计费项单位不同，数量只在
 *       同项内合计含缺价分量，缺价项 cost 为空对象不伪装 0；思考参考数不单列）。</li>
 *   <li>{@code byModelCost}（#499 峰谷维度，ADR-0044 读时归段）＝分模型金额按带拆：
 *       provider+model+band+bandName+cost（cost 为币种分桶 Map）五字段；band Integer code
 *       （1=峰 2=谷）+bandName 随行，null＝不区分时段分量——无规则行通道与按张行恒落此桶；
 *       与全局 cost 同源互补不重叠（各带行币种分桶直加即回全局 cost）。</li>
 *   <li>unpriced 计费项（#710 计费项改造，issue #153）：全局警示项与项目下钻项同形八件
 *       provider/model/billingItem/billingItemName/meteringUnit/band/bandName/quantity；
 *       billingItem 为 Integer code（1=输入（缓存未命中） 2=输出 3=输入（缓存命中） 4=缓存写
 *       5=思考〔参考数，不出现〕 6=按张 <strong>7=网页搜索</strong>）+ billingItemName 随附＋
 *       meteringUnit（token／张／次）；quantity 只计无价分量（同计费项部分有价部分无价时
 *       只计无价部分；单位随计量单位，跨单位不合计）；band/bandName 两列随附（#499：事件
 *       时点归带，null＝不区分时段——按张/按次项不受带影响）。</li>
 *   <li>项目成本清单排序服务端定死成本降序、全未配价项目排后且 allUnpriced=true；分页 provider clamp
 *       （page≥1、size∈[1,100] 默认 20）行为透传、回显 provider 回报值。</li>
 *   <li>错误透传（数字业务码＝域码 3×1000＋序号）：METER_011→3011（400，无效的成本查询参数）。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire 反序列化
 * ——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP
 * 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformCostClientContractTest {

    /**
     * aiplatform GET /api/backoffice/costs/overview 的真实成功响应形状：窗口回显 + 五档总量 +
     * 双币种成本分桶 + 双模型分解 + 双智能体分解（主链带名、辅助标记 agentKindName=null）+
     * byBillingItem 计费项聚合三行（#710：token/张/次三种计量单位、含缺价项 cost 空对象）+
     * byModelCost 按带拆三行（#499 峰谷维度：band 1=峰/2=谷 带名随行、null＝不区分时段——
     * 按张行恒落 null 桶）+ byBucket 成本观测切片桶两行（#536：1=获客成本 2=用户费用——
     * 两桶互补不重叠，桶用量/桶成本直加即回 total/cost）。TokenUsage 五档为 JSON 数字
     * （provider 侧 primitive long）；cost 值为 JSON 数字（BigDecimal）。
     */
    private static final String COST_OVERVIEW_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "from": "2026-09-01T00:00:00Z",
                "to": "2026-09-16T00:00:00Z",
                "total": {
                  "input": 5000,
                  "output": 1200,
                  "cacheRead": 300,
                  "cacheWrite": 0,
                  "reasoning": 800
                },
                "cost": {
                  "CNY": 12.3456,
                  "USD": 1.7500
                },
                "byModel": [
                  {
                    "provider": "anthropic",
                    "model": "claude-fable-5",
                    "tokens": { "input": 3000, "output": 1000, "cacheRead": 300, "cacheWrite": 0, "reasoning": 800 }
                  },
                  {
                    "provider": "openai",
                    "model": "gpt-5.2",
                    "tokens": { "input": 2000, "output": 200, "cacheRead": 0, "cacheWrite": 0, "reasoning": 0 }
                  }
                ],
                "byAgentKind": [
                  {
                    "agentKind": "main",
                    "agentKindName": "主编排",
                    "tokens": { "input": 4000, "output": 1000, "cacheRead": 300, "cacheWrite": 0, "reasoning": 800 }
                  },
                  {
                    "agentKind": "naming",
                    "agentKindName": null,
                    "tokens": { "input": 1000, "output": 200, "cacheRead": 0, "cacheWrite": 0, "reasoning": 0 }
                  }
                ],
                "byBillingItem": [
                  { "billingItem": 1, "billingItemName": "输入（缓存未命中）", "meteringUnit": "token",
                    "quantity": 5000, "cost": { "CNY": 6.0, "USD": 1.75 } },
                  { "billingItem": 6, "billingItemName": "按张", "meteringUnit": "张",
                    "quantity": 3, "cost": { "CNY": 0.6 } },
                  { "billingItem": 7, "billingItemName": "网页搜索", "meteringUnit": "次",
                    "quantity": 1200, "cost": {} }
                ],
                "byModelCost": [
                  { "provider": "anthropic", "model": "claude-fable-5", "band": 1, "bandName": "峰",
                    "cost": { "CNY": 3.0 } },
                  { "provider": "anthropic", "model": "claude-fable-5", "band": 2, "bandName": "谷",
                    "cost": { "CNY": 3.0 } },
                  { "provider": "imgprov", "model": "qwen-image", "band": null, "bandName": null,
                    "cost": { "CNY": 0.6 } }
                ],
                "byBucket": [
                  { "bucket": 1, "bucketName": "获客成本",
                    "tokens": { "input": 3500, "output": 1000, "cacheRead": 300, "cacheWrite": 0, "reasoning": 800 },
                    "cost": { "CNY": 9.0, "USD": 1.75 } },
                  { "bucket": 2, "bucketName": "用户费用",
                    "tokens": { "input": 1500, "output": 200, "cacheRead": 0, "cacheWrite": 0, "reasoning": 0 },
                    "cost": { "CNY": 3.3456 } }
                ]
              },
              "requestId": "req-c1o2v",
              "errors": null
            }
            """;

    /**
     * 窗口内无翻转后用量的总览（用量驱动，#536）：只出现获客成本桶——未翻转项目全量落该桶，
     * 桶用量/桶成本即全局口径；用户费用桶<strong>缺席</strong>（不伪装 0）。
     */
    private static final String ACQUISITION_ONLY_OVERVIEW_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "from": "2026-09-01T00:00:00Z",
                "to": "2026-09-16T00:00:00Z",
                "total": {
                  "input": 1000,
                  "output": 200,
                  "cacheRead": 0,
                  "cacheWrite": 0,
                  "reasoning": 0
                },
                "cost": { "CNY": 2.5 },
                "byModel": [],
                "byAgentKind": [],
                "byBillingItem": [],
                "byModelCost": [],
                "byBucket": [
                  { "bucket": 1, "bucketName": "获客成本",
                    "tokens": { "input": 1000, "output": 200, "cacheRead": 0, "cacheWrite": 0, "reasoning": 0 },
                    "cost": { "CNY": 2.5 } }
                ]
              },
              "requestId": "req-b1u2c",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/costs/unpriced 的真实成功响应形状：窗口回显 + 四档未配价
     * 计费项（#710 新形八件 provider/model/billingItem/billingItemName/meteringUnit/band/bandName/
     * quantity）——前三档 band 落空 null（按张项不受带影响），第四档 demo-pro 只配峰行、谷段
     * 分量按 band=2/谷 单列进缺价面（不伪装 0）；token 计费项 quantity=token 数、按张项
     * meteringUnit=张 quantity=张数。
     */
    private static final String UNPRICED_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "from": "2026-09-01T00:00:00Z",
                "to": "2026-09-16T00:00:00Z",
                "items": [
                  {
                    "provider": "openai",
                    "model": "gpt-5.2",
                    "billingItem": 1,
                    "billingItemName": "输入（缓存未命中）",
                    "meteringUnit": "token",
                    "band": null,
                    "bandName": null,
                    "quantity": 700
                  },
                  {
                    "provider": "deepseek",
                    "model": "deepseek-v4",
                    "billingItem": 2,
                    "billingItemName": "输出",
                    "meteringUnit": "token",
                    "band": null,
                    "bandName": null,
                    "quantity": 300
                  },
                  {
                    "provider": "imgprov",
                    "model": "qwen-image",
                    "billingItem": 6,
                    "billingItemName": "按张",
                    "meteringUnit": "张",
                    "band": null,
                    "bandName": null,
                    "quantity": 3
                  },
                  {
                    "provider": "demopro",
                    "model": "demo-pro",
                    "billingItem": 1,
                    "billingItemName": "输入（缓存未命中）",
                    "meteringUnit": "token",
                    "band": 2,
                    "bandName": "谷",
                    "quantity": 100
                  }
                ]
              },
              "requestId": "req-c3u4n",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/costs/projects 的真实成功响应形状（信封 + PageResponse）：
     * 成本降序两行——首行有价有量（allUnpriced=false、双币种分桶），次行全未配价（cost 空、
     * allUnpriced=true、排后）。total 为 JSON string（cartisan-web 全局 Long→ToStringSerializer）。
     * 行内 byBucket（#536）：两行都是未翻转项目——全量落获客成本桶、用户费用桶缺席；首行该桶
     * cost 与行 cost 同源相等，次行有用量无价分量故桶 cost 为空对象（不伪装 0）。
     */
    private static final String PROJECT_COST_PAGE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [
                  {
                    "projectId": "3829492007654321",
                    "projectName": "宠物诊所系统",
                    "total": { "input": 3000, "output": 1000, "cacheRead": 300, "cacheWrite": 0, "reasoning": 800 },
                    "cost": { "CNY": 12.3456, "USD": 1.7500 },
                    "allUnpriced": false,
                    "byBucket": [
                      { "bucket": 1, "bucketName": "获客成本",
                        "tokens": { "input": 3000, "output": 1000, "cacheRead": 300, "cacheWrite": 0, "reasoning": 800 },
                        "cost": { "CNY": 12.3456, "USD": 1.7500 } }
                    ]
                  },
                  {
                    "projectId": "3829492005555444",
                    "projectName": null,
                    "total": { "input": 1000, "output": 200, "cacheRead": 0, "cacheWrite": 0, "reasoning": 0 },
                    "cost": {},
                    "allUnpriced": true,
                    "byBucket": [
                      { "bucket": 1, "bucketName": "获客成本",
                        "tokens": { "input": 1000, "output": 200, "cacheRead": 0, "cacheWrite": 0, "reasoning": 0 },
                        "cost": {} }
                    ]
                  }
                ],
                "total": "2",
                "page": 1,
                "size": 20
              },
              "requestId": "req-c5p6r",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/costs/projects/{projectId} 的真实成功响应形状：subject 原值
     * 回显 + 窗口回显 + 五档总量 + 成本分桶 + 未配价计费项两档（#710 新形含 quantity/meteringUnit，
     * band/bandName 两列随行〔#499〕——openai 项 band 落空、demo-pro 项 band=2/谷）+ 双分解 +
     * byBillingItem 两行（#710）。
     */
    private static final String PROJECT_COST_DETAIL_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "projectId": "3829492007654321",
                "from": "2026-09-01T00:00:00Z",
                "to": "2026-09-16T00:00:00Z",
                "total": { "input": 3000, "output": 1000, "cacheRead": 300, "cacheWrite": 0, "reasoning": 800 },
                "cost": { "CNY": 12.3456 },
                "unpriced": [
                  { "provider": "openai", "model": "gpt-5.2", "billingItem": 1,
                    "billingItemName": "输入（缓存未命中）", "meteringUnit": "token",
                    "band": null, "bandName": null, "quantity": 700 },
                  { "provider": "demopro", "model": "demo-pro", "billingItem": 1,
                    "billingItemName": "输入（缓存未命中）", "meteringUnit": "token",
                    "band": 2, "bandName": "谷", "quantity": 100 }
                ],
                "byModel": [
                  {
                    "provider": "anthropic",
                    "model": "claude-fable-5",
                    "tokens": { "input": 3000, "output": 1000, "cacheRead": 300, "cacheWrite": 0, "reasoning": 800 }
                  }
                ],
                "byAgentKind": [
                  {
                    "agentKind": "executor",
                    "agentKindName": "执行智能体",
                    "tokens": { "input": 3000, "output": 1000, "cacheRead": 300, "cacheWrite": 0, "reasoning": 800 }
                  }
                ],
                "byBillingItem": [
                  { "billingItem": 1, "billingItemName": "输入（缓存未命中）", "meteringUnit": "token",
                    "quantity": 3000, "cost": { "CNY": 12.3456 } },
                  { "billingItem": 2, "billingItemName": "输出", "meteringUnit": "token",
                    "quantity": 1000, "cost": {} }
                ]
              },
              "requestId": "req-c7d8e",
              "errors": null
            }
            """;

    /** aiplatform 成本查询参数绑定失败（非法时间窗/分页值）：HTTP 400 + 信封 code=3011（METER_011，域码 3）。 */
    private static final String METER_011_ERROR_ENVELOPE = """
            {
              "code": 3011,
              "message": "无效的成本查询参数",
              "data": null,
              "requestId": "req-c9t0i",
              "errors": null
            }
            """;

    private static final Instant FROM = Instant.parse("2026-09-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-09-16T00:00:00Z");

    // ========== 全局总览（时间窗 + 五档总量 + 成本分桶 + 双分解）==========

    @Test
    void given_costWindow_when_getOverview_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.costAppServiceWithStubTransport(
                COST_OVERVIEW_ENVELOPE, wireUrl);

        appService.overview(new AiplatformCostQuery(FROM, TO, null));

        // 出站 wire 形状逐字镜像 provider 契约：from/to 为 ISO-8601 Instant（UTC 带 Z），
        // ':' URL 编码为 %3A——与 provider 签名侧 raw query string 同形入签
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/costs/overview"
                + "?from=2026-09-01T00%3A00%3A00Z"
                + "&to=2026-09-16T00%3A00%3A00Z");
    }

    @Test
    void given_overviewEnvelope_when_getOverview_then_envelopeUnwrappedAndTypesBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.costAppServiceWithStubTransport(
                COST_OVERVIEW_ENVELOPE, wireUrl);

        AiplatformCostOverviewResponse overview = appService.overview(new AiplatformCostQuery(FROM, TO, null));

        // 信封正确拆开——证明 COST_OVERVIEW_TYPEREF 按 ApiResponse<…> 反序列化并取 .data()；
        // 窗口原样回显（北向必填 ⇒ 恒有值）
        assertThat(overview.from()).isEqualTo(FROM);
        assertThat(overview.to()).isEqualTo(TO);

        // 五档总量（primitive long——provider 序列化为 JSON 数字，非 Long 字符串口径）
        assertThat(overview.total().input()).isEqualTo(5000L);
        assertThat(overview.total().output()).isEqualTo(1200L);
        assertThat(overview.total().cacheRead()).isEqualTo(300L);
        assertThat(overview.total().cacheWrite()).isEqualTo(0L);
        assertThat(overview.total().reasoning()).isEqualTo(800L);

        // 平台成本按币种分桶直读（键 = ISO 4217 币种码、值 BigDecimal）
        assertThat(overview.cost())
                .containsEntry("CNY", new BigDecimal("12.3456"))
                .containsEntry("USD", new BigDecimal("1.7500"));

        // byModel：provider+model+tokens 三字段
        assertThat(overview.byModel()).hasSize(2);
        var model = overview.byModel().get(0);
        assertThat(model.provider()).isEqualTo("anthropic");
        assertThat(model.model()).isEqualTo("claude-fable-5");
        assertThat(model.tokens().input()).isEqualTo(3000L);

        // byAgentKind：agentKind 裸维度串原值透传 + agentKindName 随行（#186 已落——主链回解有值，
        // 辅助标记 null 不臆造映射）
        assertThat(overview.byAgentKind()).hasSize(2);
        var main = overview.byAgentKind().get(0);
        assertThat(main.agentKind()).isEqualTo("main");
        assertThat(main.agentKindName()).isEqualTo("主编排");
        assertThat(main.tokens().reasoning()).isEqualTo(800L);
        var naming = overview.byAgentKind().get(1);
        assertThat(naming.agentKind()).isEqualTo("naming");
        assertThat(naming.agentKindName()).isNull();

        // byBillingItem（#710 计费项聚合）：五件 billingItem/billingItemName/meteringUnit/quantity/cost——
        // 各计费项单位不同、quantity 只同项内合计（JSON 数字），缺价项 cost 为空对象不伪装 0
        assertThat(overview.byBillingItem()).hasSize(3);
        var inputItem = overview.byBillingItem().get(0);
        assertThat(inputItem.billingItem()).isEqualTo(1);
        assertThat(inputItem.billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(inputItem.meteringUnit()).isEqualTo("token");
        assertThat(inputItem.quantity()).isEqualTo(BigInteger.valueOf(5000));
        assertThat(inputItem.cost())
                .containsEntry("CNY", new BigDecimal("6.0"))
                .containsEntry("USD", new BigDecimal("1.75"));
        var imageItem = overview.byBillingItem().get(1);
        assertThat(imageItem.billingItem()).isEqualTo(6);
        assertThat(imageItem.billingItemName()).isEqualTo("按张");
        assertThat(imageItem.meteringUnit()).isEqualTo("张");
        assertThat(imageItem.quantity()).isEqualTo(BigInteger.valueOf(3));
        assertThat(imageItem.cost()).containsEntry("CNY", new BigDecimal("0.6"));
        var webSearchItem = overview.byBillingItem().get(2);
        assertThat(webSearchItem.billingItem()).isEqualTo(7);
        assertThat(webSearchItem.billingItemName()).isEqualTo("网页搜索");
        assertThat(webSearchItem.meteringUnit()).isEqualTo("次");
        assertThat(webSearchItem.quantity()).isEqualTo(BigInteger.valueOf(1200));
        assertThat(webSearchItem.cost()).isEmpty();

        // byModelCost（#499 峰谷维度）：分模型金额按带拆——band Integer code（1=峰 2=谷）+bandName
        // 随行，cost 按币种分桶与全局 cost 同源互补不重叠；null＝不区分时段分量（按张行恒落此桶）
        assertThat(overview.byModelCost()).hasSize(3);
        var peak = overview.byModelCost().get(0);
        assertThat(peak.provider()).isEqualTo("anthropic");
        assertThat(peak.model()).isEqualTo("claude-fable-5");
        assertThat(peak.band()).isEqualTo(1);
        assertThat(peak.bandName()).isEqualTo("峰");
        assertThat(peak.cost()).containsEntry("CNY", new BigDecimal("3.0"));
        var valley = overview.byModelCost().get(1);
        assertThat(valley.band()).isEqualTo(2);
        assertThat(valley.bandName()).isEqualTo("谷");
        assertThat(valley.cost()).containsEntry("CNY", new BigDecimal("3.0"));
        var unbanded = overview.byModelCost().get(2);
        assertThat(unbanded.band()).isNull();
        assertThat(unbanded.bandName()).isNull();
        assertThat(unbanded.cost()).containsEntry("CNY", new BigDecimal("0.6"));

        // byBucket（#536 成本观测切片桶）：bucket Integer code（1=获客成本 2=用户费用）+ bucketName
        // 随行＋该桶五档用量＋该桶已配价分量按币种分桶——两桶互补不重叠、直加即回 total/cost
        // （桶行序＝桶码升序，provider 排定；admin 不排序不重算）
        assertThat(overview.byBucket()).hasSize(2);
        var acquisition = overview.byBucket().get(0);
        assertThat(acquisition.bucket()).isEqualTo(1);
        assertThat(acquisition.bucketName()).isEqualTo("获客成本");
        assertThat(acquisition.tokens().input()).isEqualTo(3500L);
        assertThat(acquisition.tokens().output()).isEqualTo(1000L);
        assertThat(acquisition.tokens().cacheRead()).isEqualTo(300L);
        assertThat(acquisition.tokens().cacheWrite()).isEqualTo(0L);
        assertThat(acquisition.tokens().reasoning()).isEqualTo(800L);
        assertThat(acquisition.cost())
                .containsEntry("CNY", new BigDecimal("9.0"))
                .containsEntry("USD", new BigDecimal("1.75"));
        var userFee = overview.byBucket().get(1);
        assertThat(userFee.bucket()).isEqualTo(2);
        assertThat(userFee.bucketName()).isEqualTo("用户费用");
        assertThat(userFee.tokens().input()).isEqualTo(1500L);
        assertThat(userFee.tokens().reasoning()).isEqualTo(0L);
        assertThat(userFee.cost()).hasSize(1).containsEntry("CNY", new BigDecimal("3.3456"));
    }

    /**
     * 用量驱动：窗口内无翻转后用量时用户费用桶缺席（不伪装 0）——未翻转项目全量落获客成本桶，
     * 该桶用量/成本即全局口径；其余分桶为空清单（provider 空分桶照读）。
     */
    @Test
    void given_overviewEnvelopeWithoutPostFlipUsage_when_getOverview_then_userFeeBucketAbsent() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.costAppServiceWithStubTransport(
                ACQUISITION_ONLY_OVERVIEW_ENVELOPE, wireUrl);

        AiplatformCostOverviewResponse overview = appService.overview(new AiplatformCostQuery(FROM, TO, null));

        assertThat(overview.byBucket()).hasSize(1);
        var acquisition = overview.byBucket().get(0);
        assertThat(acquisition.bucket()).isEqualTo(1);
        assertThat(acquisition.bucketName()).isEqualTo("获客成本");
        assertThat(acquisition.tokens().input()).isEqualTo(1000L);
        assertThat(acquisition.tokens().output()).isEqualTo(200L);
        assertThat(acquisition.cost()).containsEntry("CNY", new BigDecimal("2.5"));
        assertThat(overview.byModel()).isEmpty();
        assertThat(overview.byBillingItem()).isEmpty();
        assertThat(overview.byModelCost()).isEmpty();
    }

    // ========== unpriced 全局警示（用量驱动，档位带 token 计数）==========

    @Test
    void given_costWindow_when_getUnpriced_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.costAppServiceWithStubTransport(
                UNPRICED_ENVELOPE, wireUrl);

        appService.unpriced(new AiplatformCostQuery(FROM, TO, null));

        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/costs/unpriced"
                + "?from=2026-09-01T00%3A00%3A00Z"
                + "&to=2026-09-16T00%3A00%3A00Z");
    }

    @Test
    void given_unpricedEnvelope_when_getUnpriced_then_tierCodesNamesAndCountsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.costAppServiceWithStubTransport(
                UNPRICED_ENVELOPE, wireUrl);

        AiplatformUnpricedUsageResponse unpriced = appService.unpriced(new AiplatformCostQuery(FROM, TO, null));

        assertThat(unpriced.from()).isEqualTo(FROM);
        assertThat(unpriced.to()).isEqualTo(TO);

        // 未配价计费项：#710 新形八件 provider/model/billingItem/billingItemName/meteringUnit/
        // band/bandName/quantity——billingItem Integer code + billingItemName + meteringUnit 随行；
        // quantity 只计无价分量（JSON 数字，int64）、单位随计量单位
        assertThat(unpriced.items()).hasSize(4);
        var inputTier = unpriced.items().get(0);
        assertThat(inputTier.provider()).isEqualTo("openai");
        assertThat(inputTier.model()).isEqualTo("gpt-5.2");
        assertThat(inputTier.billingItem()).isEqualTo(1);
        assertThat(inputTier.billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(inputTier.meteringUnit()).isEqualTo("token");
        assertThat(inputTier.band()).isNull();
        assertThat(inputTier.bandName()).isNull();
        assertThat(inputTier.quantity()).isEqualTo(BigInteger.valueOf(700));
        var outputTier = unpriced.items().get(1);
        assertThat(outputTier.billingItem()).isEqualTo(2);
        assertThat(outputTier.billingItemName()).isEqualTo("输出");
        assertThat(outputTier.meteringUnit()).isEqualTo("token");
        assertThat(outputTier.quantity()).isEqualTo(BigInteger.valueOf(300));
        // 按张项（billingItem=6 存量）：未配价的按张分量同公式进警示清单——meteringUnit＝张、
        // quantity＝张数
        var perImageTier = unpriced.items().get(2);
        assertThat(perImageTier.provider()).isEqualTo("imgprov");
        assertThat(perImageTier.model()).isEqualTo("qwen-image");
        assertThat(perImageTier.billingItem()).isEqualTo(6);
        assertThat(perImageTier.billingItemName()).isEqualTo("按张");
        assertThat(perImageTier.meteringUnit()).isEqualTo("张");
        assertThat(perImageTier.quantity()).isEqualTo(BigInteger.valueOf(3));
        // band 列随档位如实透传：按张项不受带影响落空 null（不伪装 0/不臆造归带）
        assertThat(perImageTier.band()).isNull();
        assertThat(perImageTier.bandName()).isNull();
        // 峰行有谷行无场景（#499 缺价带维）：谷段分量按 band=2/谷 单列进缺价面——不伪装 0、
        // 不阻断聚合（消费端按 band 分组成「峰缺价/谷缺价」）
        var valleyTier = unpriced.items().get(3);
        assertThat(valleyTier.provider()).isEqualTo("demopro");
        assertThat(valleyTier.model()).isEqualTo("demo-pro");
        assertThat(valleyTier.billingItem()).isEqualTo(1);
        assertThat(valleyTier.meteringUnit()).isEqualTo("token");
        assertThat(valleyTier.band()).isEqualTo(2);
        assertThat(valleyTier.bandName()).isEqualTo("谷");
        assertThat(valleyTier.quantity()).isEqualTo(BigInteger.valueOf(100));
    }

    // ========== 项目成本清单（成本降序分页 + allUnpriced 标记 + 1-based 回显）==========

    @Test
    void given_costWindowKeywordAndPage_when_listProjectCosts_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.costAppServiceWithStubTransport(
                PROJECT_COST_PAGE_ENVELOPE, wireUrl);

        appService.listProjectCosts(new AiplatformCostQuery(FROM, TO, "pets"), 1, 20);

        // page 1-based 直传零换算（同订单/项目/沙箱）；from/to 时间窗随行；#755 keyword
        // （项目名包含匹配）居末出站
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/costs/projects"
                + "?page=1&size=20"
                + "&from=2026-09-01T00%3A00%3A00Z"
                + "&to=2026-09-16T00%3A00%3A00Z"
                + "&keyword=pets");
    }

    @Test
    void given_costWindowWithoutKeyword_when_listProjectCosts_then_keywordAbsentFromWireUrl() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.costAppServiceWithStubTransport(
                PROJECT_COST_PAGE_ENVELOPE, wireUrl);

        appService.listProjectCosts(new AiplatformCostQuery(FROM, TO, null), 1, 20);

        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/costs/projects"
                + "?page=1&size=20"
                + "&from=2026-09-01T00%3A00%3A00Z"
                + "&to=2026-09-16T00%3A00%3A00Z");
    }

    @Test
    void given_projectCostPageEnvelope_when_listProjectCosts_then_pageEchoedAndRowsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.costAppServiceWithStubTransport(
                PROJECT_COST_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformProjectCostResponse> page =
                appService.listProjectCosts(new AiplatformCostQuery(FROM, TO, null), 1, 20);

        // 信封正确拆开——证明 PROJECT_COST_PAGE_TYPEREF 按 ApiResponse<PageResponse<…>> 反序列化；
        // 分页回显 provider 回报值（1-based，含 clamp 后值）——BFF 不夹取不换算
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(20);

        // 首行：有价有量（成本降序在前）、双币种分桶 + allUnpriced=false
        var costly = page.items().get(0);
        assertThat(costly.projectId()).isEqualTo("3829492007654321");
        // #755 平台最终契约：行补 projectName（按 subject 回查项目档案；项目缺档为 null）
        assertThat(costly.projectName()).isEqualTo("宠物诊所系统");
        assertThat(costly.total().input()).isEqualTo(3000L);
        assertThat(costly.cost()).containsEntry("CNY", new BigDecimal("12.3456"));
        assertThat(costly.allUnpriced()).isFalse();
        // 行内 byBucket（#536）：未翻转项目全量落获客成本桶——该桶用量/成本与行 total/cost
        // 同源相等；用户费用桶缺席（窗口内无翻转后用量，不伪装 0）
        assertThat(costly.byBucket()).hasSize(1);
        var costlyBucket = costly.byBucket().get(0);
        assertThat(costlyBucket.bucket()).isEqualTo(1);
        assertThat(costlyBucket.bucketName()).isEqualTo("获客成本");
        assertThat(costlyBucket.tokens().input()).isEqualTo(3000L);
        assertThat(costlyBucket.tokens().reasoning()).isEqualTo(800L);
        assertThat(costlyBucket.cost())
                .containsEntry("CNY", new BigDecimal("12.3456"))
                .containsEntry("USD", new BigDecimal("1.7500"));

        // 次行：全未配价（有用量但无任何已配价分量）——cost 空 Map 不伪装 0、排后且 allUnpriced=true；
        // 行内获客成本桶有用量无价分量：桶 cost 同为空对象
        var allUnpriced = page.items().get(1);
        assertThat(allUnpriced.projectId()).isEqualTo("3829492005555444");
        assertThat(allUnpriced.projectName()).isNull();
        assertThat(allUnpriced.cost()).isEmpty();
        assertThat(allUnpriced.allUnpriced()).isTrue();
        assertThat(allUnpriced.byBucket()).hasSize(1);
        var unpricedBucket = allUnpriced.byBucket().get(0);
        assertThat(unpricedBucket.bucket()).isEqualTo(1);
        assertThat(unpricedBucket.bucketName()).isEqualTo("获客成本");
        assertThat(unpricedBucket.tokens().input()).isEqualTo(1000L);
        assertThat(unpricedBucket.cost()).isEmpty();
    }

    // ========== 单项目下钻（byModel/byAgentKind 分解 + unpriced 档位无计数）==========

    @Test
    void given_costWindow_when_getProjectCostDetail_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.costAppServiceWithStubTransport(
                PROJECT_COST_DETAIL_ENVELOPE, wireUrl);

        appService.getProjectCostDetail("3829492007654321", new AiplatformCostQuery(FROM, TO, null));

        // projectId = 计量 subject 原值（写侧口径 projectId 十进制串，provider 不解释存在性）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/costs/projects/3829492007654321"
                        + "?from=2026-09-01T00%3A00%3A00Z"
                        + "&to=2026-09-16T00%3A00%3A00Z");
    }

    @Test
    void given_projectCostDetailEnvelope_when_getProjectCostDetail_then_breakdownsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.costAppServiceWithStubTransport(
                PROJECT_COST_DETAIL_ENVELOPE, wireUrl);

        AiplatformProjectCostDetailResponse detail =
                appService.getProjectCostDetail("3829492007654321", new AiplatformCostQuery(FROM, TO, null));

        assertThat(detail.projectId()).isEqualTo("3829492007654321");
        assertThat(detail.from()).isEqualTo(FROM);
        assertThat(detail.to()).isEqualTo(TO);
        assertThat(detail.total().cacheRead()).isEqualTo(300L);
        assertThat(detail.cost()).containsEntry("CNY", new BigDecimal("12.3456"));

        // 未配价计费项（#710 新形八件，与全局 unpriced 同形——含 quantity 无价数量与 meteringUnit）；
        // band/bandName 两列随行如实透传（#499：null＝不区分时段、band=2＝谷段分量单列）
        assertThat(detail.unpriced()).hasSize(2);
        var tier = detail.unpriced().get(0);
        assertThat(tier.provider()).isEqualTo("openai");
        assertThat(tier.model()).isEqualTo("gpt-5.2");
        assertThat(tier.billingItem()).isEqualTo(1);
        assertThat(tier.billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(tier.meteringUnit()).isEqualTo("token");
        assertThat(tier.band()).isNull();
        assertThat(tier.bandName()).isNull();
        assertThat(tier.quantity()).isEqualTo(BigInteger.valueOf(700));
        var valleyTier = detail.unpriced().get(1);
        assertThat(valleyTier.provider()).isEqualTo("demopro");
        assertThat(valleyTier.billingItem()).isEqualTo(1);
        assertThat(valleyTier.meteringUnit()).isEqualTo("token");
        assertThat(valleyTier.band()).isEqualTo(2);
        assertThat(valleyTier.bandName()).isEqualTo("谷");
        assertThat(valleyTier.quantity()).isEqualTo(BigInteger.valueOf(100));

        // byBillingItem（#710）逐字段映射：量与计量单位＋已配价金额同全局总览口径（缺价项空对象）
        assertThat(detail.byBillingItem()).hasSize(2);
        var inputItem = detail.byBillingItem().get(0);
        assertThat(inputItem.billingItem()).isEqualTo(1);
        assertThat(inputItem.billingItemName()).isEqualTo("输入（缓存未命中）");
        assertThat(inputItem.meteringUnit()).isEqualTo("token");
        assertThat(inputItem.quantity()).isEqualTo(BigInteger.valueOf(3000));
        assertThat(inputItem.cost()).containsEntry("CNY", new BigDecimal("12.3456"));
        var outputItem = detail.byBillingItem().get(1);
        assertThat(outputItem.billingItem()).isEqualTo(2);
        assertThat(outputItem.cost()).isEmpty();

        // 双分解：byModel（provider+model）/ byAgentKind（裸维度串 + 中文名随行）
        assertThat(detail.byModel()).hasSize(1);
        assertThat(detail.byModel().get(0).tokens().input()).isEqualTo(3000L);
        assertThat(detail.byAgentKind()).hasSize(1);
        assertThat(detail.byAgentKind().get(0).agentKind()).isEqualTo("executor");
        assertThat(detail.byAgentKind().get(0).agentKindName()).isEqualTo("执行智能体");
    }

    // ========== 错误透传（METER_011 → 3011，不映射）==========

    @Test
    void given_meter011ErrorEnvelope_when_getOverview_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.costAppServiceWithErrorTransport(
                400, METER_011_ERROR_ENVELOPE, wireUrl);

        // 忠实透传（spec #62）：HTTP 400 + 数字业务码 3011（METER_011＝域码 3×1000＋11）+ provider message 原样
        assertThatThrownBy(() -> appService.overview(new AiplatformCostQuery(FROM, TO, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(3011);
                    assertThat(upstream.getMessage()).isEqualTo("无效的成本查询参数");
                });
    }
}
