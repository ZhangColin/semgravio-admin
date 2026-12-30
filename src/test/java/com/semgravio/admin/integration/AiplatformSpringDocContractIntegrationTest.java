package com.semgravio.admin.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;

import cn.hutool.core.map.MapUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * aiplatform BFF swagger 自描述契约（issue #75，admin 侧镜像 aiplatform #242）：拉
 * {@code /v3/api-docs}（springdoc 真实输出）断 components.schemas——钉住三处此前只能
 * 反向读源码的真实结构（wire 零变化，纯 @Schema 注解的自描述面；quote 载荷除外——其为
 * provider #203 后新增字段，wire/北向镜像同步补齐）：
 *
 * <ul>
 *   <li>成本金额字段（四个承载面）：币种分桶结构说明（键 = ISO 4217 币种码、值 = 金额）
 *       ＋示例——不再是 additionalProperties 裸空对象，前端按 api-docs 即可渲染「按币种成本」
 *       （admin-web #56）；</li>
 *   <li>对话条目四载荷（question / closing / attachments / quote）：描述＋示例非空
 *       （quote 须注明不含金额——视镜语义，aiplatform ADR-0017）；</li>
 *   <li>unitPrice 出入参：响应侧 string（精确十进制串交接，规避 BigDecimal 直出 JSON 落
 *       科学计数）、改价入参侧 number——两侧类型有意不对称、照实各自显式呈现
 *       （provider #160 定稿口径，BFF 忠实透传不做类型统一）；</li>
 *   <li>技能管理六端点 @Operation 描述镜像（issue #80 读面镜像 aiplatform #247 技能线 T1；
 *       issue #81 写面镜像 #248 技能线 T2）：清单/详情/安装/停用⇄启用/卸载的 summary＋
 *       description 逐字镜像 provider——opaque 串两形制柄
 *       （builtin:&lt;技能名&gt;／TSID 十进制串）、有界目录不分页、审核面「所见即运行时注入面」、
 *       404 SKL_001＝数字业务码 7001、安装 fail-fast 失败族 SKL_002–SKL_007/009 数字码、
 *       卸载守卫 SKL_008＝7008＋DELETE 动词等关键语义须在 api-docs 在场；北向 schema 的
 *       id/frontmatter/content 与安装命令体 repoUrl/excludeDirs 同步自描述；</li>
 *   <li>槽位指派两端点 @Operation 描述镜像（issue #82 镜像 aiplatform #249 技能线 T3）：
 *       读面（职能槽位、含停用行实态、动态查库生效）与写面（PUT 整包替换——清单即终态、
 *       空清单＝清空）的 summary＋description 逐字镜像 provider——槽位<strong>两把</strong>
 *       main/executor（#140 对接 aiplatform #660 第 2 节⑧／#638 技能清场后 subagent 槽已拆，
 *       不得回潮）、未知槽位 SKL_010＝7010、内置柄不可指派 SKL_011＝7011 等关键语义须在
 *       api-docs 在场；北向 schema 的 slot/skills 与指派命令体 skillIds 同步自描述；清单来源
 *       code 三值（1=内置 2=安装 3=自产——#90 纠偏，自产行 sourcePackage/version＝固定虚拟值
 *       self）在场；</li>
 *   <li>退场六端点不再可见（#140 对接 aiplatform #660 第 1 节／#638／#611）：技能草稿面 4
 *       （drafts 清单/详情/promote/reject）＋指派双头预检 1（assignments/{slot}/precheck——
 *       预检从未运行）＋设计资产包取件 1（orders/{id}/design-package——设计线整条退役）的
 *       路径与回执/命令 schema 在 api-docs 零残留；</li>
 *   <li>显式更新＋更新留痕读面两端点 @Operation 描述镜像（issue #83 镜像 aiplatform #250
 *       技能线 T4）：更新写面（重拉快照＋版本留痕、永不自动跟新、同名行原地翻新柄稳定、
 *       远端未前进＝幂等回执不落痕不写行）与留痕读面（时间倒序、append-only 卸载不删留痕）
 *       的 summary＋description 逐字镜像 provider——SKL_013＝7013（移除项有指派在身整体拒）、
 *       SKL_012＝7012（来源包未安装）、SKL_014＝7014（来源包标识不能为空）等关键语义须在
 *       api-docs 在场；北向 schema 的更新命令体 sourcePackage、更新回执 fromVersion/
 *       removedSkillNames/skills 与留痕行 operatedAt 同步自描述；</li>
 *   <li>智能体配置三端点＋边缘调用点三端点 @Operation 描述镜像（issue #84 镜像 aiplatform
 *       #251 技能线 T5；issue #112 B3 镜像 #366 边缘调用点＋#367 配置键即时校验；#141 对接
 *       aiplatform #660 第 2 节②——平台重设后的现行面：两座智能体、modelConfigKey 语义、
 *       路由/验证/生成形态/决策提示四族与旧名 modelId 不在场；#714 内容安全审核开关＋#669
 *       生成上限，issue #155）：读面（生效值＋覆盖标记＋枚举默认预览＋工具开关存储态＋
 *       内容安全审核开关＋生成上限三件生效值／三覆盖标记／三默认预览＋最近写者、无覆盖行
 *       ＝全回落、main/executor 两把稳定键、未知键 PRJ_033＝4033）、全量写（PUT 全量语义
 *       ——请求体即覆盖态终态、null/缺省/纯空白＝清空回落、开关（含安全审核）缺省 true、
 *       生成上限三件可空整数（null 回落缺省／非正显式不限／小数 400 PRJ_093＝4093）、配置键
 *       即时校验缺行 PRJ_074＝4074/停用 PRJ_075＝4075、同值重写幂等不落痕、回滚＝留痕旧值
 *       快照写回、缺头 PRJ_034＝4034、缺省值会改写状态须先读后写全量携带）与留痕读面
 *       （old&#42;/new&#42; 对——prompt/配置/上限三件可空、三开关恒在场、时间倒序、append-only）
 *       的 summary＋description 逐字镜像 provider；边缘三端点（值面仅配置键、四把稳定键
 *       naming/compaction/classification/refinement——预检边缘点退场不在场、缺省配置 flash、
 *       窄命令体 {modelConfigKey}、即时校验同口径、未知键 PRJ_064＝4064、快照列与两座同形）
 *       同款镜像；北向 schema 的字段名与声明序逐字段对齐 provider swagger（读面 23 件／
 *       命令 8 件／留痕 20 件／边缘读面 8 件／边缘命令 1 件）并同步自描述；</li>
 *   <li>工具面三端点 @Operation 描述镜像（issue #85 镜像 aiplatform #252 技能线 T6；
 *       #721 生成内核行＋槽位写口，issue #156——清单槽位两座 main＋executor 均有实行集）：
 *       清单读面（职能槽位两座、平台资产呈现源——骨架/增强、骨架结构性锁死 ADR-0021、
 *       开关面只收增强两件、清单读面即全集、已拆的 subagent 槽不在场）与两条增强工具开关
 *       写路径（旧 {toolName} 等价 main 行；新 {slot}/{toolName} 按槽位各自独立、缺省开；
 *       窄幅：关即退出装配面、开即回归、动态生效进行中 run 不定格、配置留痕同机制、
 *       PRJ_035＝4035／PRJ_036＝4036／PRJ_037＝4037／PRJ_034＝4034）的 summary＋
 *       description 逐字镜像 provider；北向 schema 的 slot 两座/kind 三类别/enabled 挂载态
 *       与开关命令体 enabled（必填、无缺省）同步自描述。</li>
 *   <li>订单交付物类型字段对 @Operation 自描述（issue #96 镜像 aiplatform #297/#298，#95 设计
 *       能力线 T1；#143 对接 aiplatform #611 收窄为<strong>系统单值</strong>）：清单/详情的
 *       交付物类型语义（系统单值 2=系统、下单冻结）须在 api-docs 在场、旧三值口径不在场；
 *       设计资产包取件端点随设计线退役（#140／aiplatform #611）——描述不再指向 design-package；
 *       北向 schema 的 deliverableType（三个订单出口面：清单/详情/写回执）同步自描述。</li>
 *   <li>confirmedVersionNo 全链（#143 对接 aiplatform #660 第 2 节④⑤与合并项）：订单详情＋四写
 *       回执、合同详情＋七写回执共用同一响应记录——各写口描述均在场；版本引用三肢
 *       （confirmedVersionNo／prdVersionNo／demoVersionNo）自描述，清单行不带；订单/合同读面
 *       schema 字段名与声明序逐字对齐 provider swagger（30/21/13/24 件）。</li>
 *   <li>项目版本列表三件（#143 对接 aiplatform #660 第 2 节⑥）：versionNo（vN）／current（序列
 *       首条＝最新交付）／confirmed（项目确认指针所指、已用于签约）语义与旧回滚版本口径在
 *       api-docs 在场；版本详情 closing 恒为 null（收尾卡内容看对话史 kind=5 条目）——summary
 *       不再写「锚定收尾卡」；两 schema 字段名与声明序逐字对齐 provider swagger（8/6 件）。</li>
 *   <li>成本观测切片桶 byBucket（#143 对接 aiplatform #660 第 2 节⑩）：总览与项目成本清单行
 *       的切片桶语义（1=获客成本 2=用户费用、按付费状态翻转时点分桶、按用量产生没用量的桶
 *       不出现）须在 api-docs 在场；BucketCost 桶项与两承载面 schema 字段名和声明序逐字对齐
 *       provider swagger（8/5/4 件）。</li>
 *   <li>账户运营五端点 @Operation 描述镜像（issue #144，#137 阶段 7——镜像 aiplatform #535
 *       计费⑤／ADR-0047）：赠送（目标恰选其一、项目池入账即选源）、手动充值录入（凭证三字段
 *       必填、零副作用）、余额调整（调整不是入账、带符号调整额、原因必填）、扣减源调整
 *       （不动账、选账户余额须带账户定格）、计费运营参数调整（只影响此后结算、回执 data null）
 *       的 summary＋description 逐字镜像 provider——BILL_001~006/009/015/016/021/022/024
 *       数字码与「操作者必填 BILL_028＝8028」须在 api-docs 在场；北向六个 schema（回执 6／赠送 4／手动
 *       充值 6／余额调整 4／扣减源 2／调参 1 件）字段名、声明序与 JSON 类型逐字对齐 provider
 *       swagger。</li>
 *   <li>计费项改造自描述（issue #153 镜像 aiplatform #709/#710，父 spec #149 阶段 4）：单价行
 *       billingItem 七项枚举（1=输入（缓存未命中）…5=思考…6=按张 7=网页搜索）＋billingItemName/
 *       meteringUnit/unitSize 自描述，tokenKind/tokenKindName 不在场；改价命令体含可空 unitSize
 *       （int64 数字型别）＋METER_019/020/022 错误码入描述；成本总览/项目下钻 byBillingItem
 *       五件（缺价项 cost 空对象不伪装 0）＋unpriced 新形八件（quantity 替 tokens、含
 *       meteringUnit）须在 api-docs 在场；北向 schema 字段声明序与 JSON 类型逐字对齐 provider
 *       swagger。</li>
 *   <li>合同域三端点 @Operation 描述镜像（issue #104，spec #102 A 批 A1——镜像 aiplatform
 *       #336）：清单（六态枚举＋四维检索＋TSID 倒序定死）、详情（三段承接全量面——「需更新」
 *       派生标志/范围快照冻结面/PRD 确认版全文冗余拷贝/append-only 动作时间线）、创建重建
 *       （撤回/作废后新号新合同、与用户 confirmScope 共用创建正本、无请求体、前置门
 *       ORD_001/021/024/025/026 数字码）的 summary＋description 逐字镜像 provider；北向
 *       schema 的六态 status/needsUpdate 与留痕行 action 同步自描述。</li>
 *   <li>合同六态推进写口 @Operation 描述镜像（issue #105，spec #102 A 批 A2——镜像
 *       aiplatform #336）：advance（线性单步推进、末边双方均签守卫 ORD_027、推进到签署完成
 *       触发开工判定、advance 不动版本）、fail（旁落「签署失败或过期」——待核对与签署/
 *       签署进行中可达、已落签署位定格保留）、withdraw（任何非终态可达、此后换新号重建）、
 *       void（守卫与去向同撤回、留痕 action 2=撤回 3=作废分立可审计）、sign（落一方签署位
 *       不自动迁移、party 1=甲方 2=乙方 Integer code、已落签幂等拒 ORD_028）、record
 *       （「需更新」处置正路——同号重录/预览字段整组录入/冻结集取现值重新定格/版本 +1/
 *       「需更新」清零、窗口 ORD_031、超长 ORD_032、前置门 ORD_025/026）六端点语义＋
 *       依据必填 ORD_022/023 数字码须在 api-docs 在场；北向命令 schema 的 party（两值
 *       Integer code 直通）、basis（必填留痕正身）与 record 四预览字段（可空整组录入）
 *       同步自描述。</li>
 *   <li>付款核验域五端点 @Operation 描述镜像（issue #106，spec #102 A 批 A3——镜像
 *       aiplatform #337 凭证核验承接；<strong>与既有支付服务 BFF 上下文无关</strong>）：
 *       计划详情（核验承接全量面——五态枚举/凭证清单追加保留/留痕时间线/历史计划行）、
 *       节点录入（整组替换＋开工门设定＋<strong>支付未开始为唯一重录窗口</strong> ORD_044）、
 *       到账核验（<strong>全额判定</strong>＝累计核到账 ≥ 节点金额——足额转已到账、不足留痕
 *       回待支付；渠道流水号落值）、打回（<strong>依据必填</strong>留痕、回待支付不动累计）、
 *       凭证内容（二进制直出无信封、双 header 原值）的 summary＋description 逐字镜像
 *       provider——ORD_036/037/038/039/041/042/043/044/045 数字码须在 api-docs 在场；
 *       北向 schema 的五态 status/kickoffGate/channelRefNo、留痕行 action（1=到账核验
 *       2=打回）与三命令体（nodes 规格三字段/actualAmount/voucherId+basis）同步自描述。</li>
 *   <li>生产承接域四端点 @Operation 描述镜像（issue #107，spec #102 A 批 A4——镜像
 *       aiplatform #338 交付承接）：详情（承接全量面——<strong>两态</strong> 1=待安排生产
 *       2=生产中/留痕时间线<strong>系统触发建档</strong>〔创建行操作者＝system〕/挂项目
 *       只建一次/承接创建无人工口）、信息更新（整组替换 null 即清空、状态不动留痕
 *       from=to）、推进（<strong>两态唯一边</strong>、生产中稳态再推进 409 PRJ_056）、
 *       「需用户补充」置位/清零（<strong>前台六态盖帽</strong>语义归后台人工判定、
 *       provider 只落项目级标志）的 summary＋description 逐字镜像 provider——
 *       PRJ_001/055/056/057/058/059 数字码须在 api-docs 在场；北向 schema 的两态
 *       status、留痕行 action（1=创建 2=推进 3=信息更新）与命令体（更新五字段/依据/
 *       required 布尔）同步自描述。</li>
 *   <li>供应商账号域七端点 @Operation 描述镜像（issue #110，spec #101 B 批 B1——镜像
 *       aiplatform #367/#368 通道维护＋清单拉取；issue #142 对接 aiplatform #660 第 2 节⑨
 *       ——通道行 vendor 归一供应商、留痕新旧值、对照结构配置键字段名）：清单/单行
 *       （<strong>apiKey 一律掩码</strong>尾 4 位——provider 单点掩码、admin 忠实透传
 *       <strong>不二次处理不尝试解掩</strong>）、创建（键名即协议路由前缀、vendor 缺省＝
 *       providerKey 同值由 provider 落定、apiKey 收全量值＝写面唯一明文入口、创建即留痕）、
 *       更新（baseUrl 终态替换；vendor/apiKey/enabled <strong>缺省＝保持现值</strong>——缺省肢
 *       在 wire 请求体上保真不臆造默认值；换 key 携现值掩码形同判保持＝round-trip 安全；
 *       换归一＝显式写新值）、删除（被配置或候选行引用 409 PRJ_072——文案 #146 终检追平上游）、远端清单拉取（对照结构
 *       trackedConfigKeys/staleConfigs、只读探测不动库、勾选入库复用配置创建写口、上游不可用
 *       502 PRJ_077）、留痕（key 快照掩码、append-only 跨行存活）的 summary＋description
 *       逐字镜像 provider——<strong>换 key/换 baseUrl 不重启</strong>（下一轮命令构建即生效
 *       ——模型实例缓存键含通道指纹）与 PRJ_063/065/067/069/087/034/072/076/077 数字码须在
 *       api-docs 在场；北向 schema 的 apiKeyMasked 掩码口径、vendor 归一供应商、留痕行掩码
 *       快照两肢与 vendor 新旧值、更新命令体缺省肢语义、创建命令体 enabled 缺省 true 装箱与
 *       对照结构（RemoteModelEntry/StaleConfig 嵌套行）同步自描述，字段名与声明序逐字段对齐
 *       provider swagger。</li>
 *   <li>生成过程统计六读端点 @Operation 描述镜像（issue #147——镜像 aiplatform #677/#682/#683
 *       run-records 面）：按项目逐场列表（行内 stats 原样含 runType/platformVersion/
 *       errorCategories 新键、#677 前老档 null 不伪装、查无＝空清单 200）、按日汇总（老档
 *       unknown 桶、无场次日期不出现、runType/version 筛选）、错误类别聚合（九类机制码、
 *       白烧时间近似、未归类排前前 10、runKind 记录种类）、耗时结构（四桶＋占比＋命令动作
 *       分布、totalMs 非墙钟之和）、时长与费用分位数（最近秩法不取平均、费用按币种各算、
 *       首建/迭代分开看）、失控苗头触发率（三信号定义、分母 0＝null 不伪装 0）的 summary＋
 *       description 逐字镜像 provider；北向十三 schema（逐场行 7／日汇总 3＋DaySummary 5／
 *       错误 3＋CategoryRow 6＋ProjectCount 2＋TopReason 3／耗时 11／分位 3＋Quantile 2＋
 *       CostQuantile 3／苗头 3＋SignalRate 3 件）字段名、声明序与 JSON 类型逐字对齐 provider
 *       swagger。</li>
 * </ul>
 *
 * <p>载具照 {@link AiplatformNorthboundSmokeIntegrationTest} 先例（RANDOM_PORT 真实 MVC
 * 拉 api-docs，不在认证拦截范围）；断言形制照 provider {@code SpringDocBackofficeContractTest}
 * （aiplatform #242）。与冒烟（端点全量可见）互补——此处钉 schema 形状自描述，防注解
 * 漂移回「裸对象」。</p>
 *
 * @since 0.1.0
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AiplatformSpringDocContractIntegrationTest {

    /** 四个成本承载面 schema 名（CostSummary 为 AiplatformProjectDetailResponse 嵌套 record，springdoc 平铺命名）。 */
    private static final List<String> COST_SURFACES = List.of(
            "AiplatformCostOverviewResponse",
            "AiplatformProjectCostResponse",
            "AiplatformProjectCostDetailResponse",
            "CostSummary");

    private final TestRestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final int port;

    @Autowired
    AiplatformSpringDocContractIntegrationTest(
            TestRestTemplate restTemplate, ObjectMapper objectMapper, @Value("${local.server.port}") int port) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.port = port;
    }

    @Test
    @DisplayName("swagger 契约：四个成本承载面的 cost 均自描述币种分桶（键 = ISO 4217 币种码）＋附示例")
    void given_costSurfaces_when_readSchemas_then_currencyBucketsSelfDescribed() throws Exception {
        for (String schema : COST_SURFACES) {
            JsonNode cost = property(schema, "cost");
            assertThat(cost.path("description").asText(""))
                    .as("%s.cost 应写明币种分桶结构（键 = ISO 4217 币种码、值 = 金额）", schema)
                    .contains("ISO 4217")
                    .contains("币种");
            assertThat(exampleText(cost))
                    .as("%s.cost 应附结构示例", schema)
                    .isNotBlank();
        }
    }

    @Test
    @DisplayName("swagger 契约：对话条目五载荷（question/closing/attachments/quote/failure）结构说明＋示例齐备")
    void given_conversationEntry_when_readPayloads_then_fivePayloadsDocumented() throws Exception {
        JsonNode entry = schemas().path("AiplatformConversationEntryResponse");
        assertThat(entry.isMissingNode())
                .as("api-docs 应含 AiplatformConversationEntryResponse（缺 schema 视为契约漂移）")
                .isFalse();
        for (String field : List.of("question", "closing", "attachments", "quote", "failure")) {
            JsonNode payload = entry.path("properties").path(field);
            assertThat(payload.isMissingNode())
                    .as("AiplatformConversationEntryResponse.%s 缺字段（契约漂移）", field)
                    .isFalse();
            assertThat(payload.path("description").asText(""))
                    .as("AiplatformConversationEntryResponse.%s 应有结构说明", field)
                    .isNotBlank();
            assertThat(exampleText(payload))
                    .as("AiplatformConversationEntryResponse.%s 应附示例", field)
                    .isNotBlank();
        }
        // quote 专项：视镜语义不含金额（aiplatform ADR-0017）——消费方不得误以为对话史里有报价金额可取
        assertThat(entry.path("properties").path("quote").path("description").asText(""))
                .as("quote 载荷说明须注明不含金额")
                .contains("不含金额");
        // failure 专项（#146 终检补镜）：kind=8 失败留账携带、其余 kind 为 null——说明须自描述携带口径
        assertThat(entry.path("properties").path("failure").path("description").asText(""))
                .as("failure 载荷说明须写明 kind=8 失败留账携带、其余 kind 为 null")
                .contains("kind=8")
                .contains("其余 kind 为 null");
        // questionOrdinal 专项（#140 对接 aiplatform #660 第 2 节①）：「第 N 问」序号——说明须自描述
        // kind=3 携带/其余 null 与服务端单源口径，示例为实值序号；sessionSource/sessionSourceName
        // 会话来源对随设计线退役已删——字段不在场（防注解漂移回旧形）
        JsonNode ordinal = entry.path("properties").path("questionOrdinal");
        assertThat(ordinal.isMissingNode())
                .as("AiplatformConversationEntryResponse.questionOrdinal 缺字段（契约漂移，#140）")
                .isFalse();
        assertThat(ordinal.path("description").asText(""))
                .as("questionOrdinal 说明须写明「第 N 问」序号、kind=3 携带/其余 null、服务端单源")
                .contains("第 N 问")
                .contains("kind=3")
                .contains("其余 kind 为 null");
        assertThat(exampleText(ordinal)).as("questionOrdinal 应附实值示例").isEqualTo("1");
        assertThat(entry.path("properties").path("sessionSource").isMissingNode())
                .as("sessionSource 随设计线退役不得回潮（#140）").isTrue();
        assertThat(entry.path("properties").path("sessionSourceName").isMissingNode())
                .as("sessionSourceName 随设计线退役不得回潮（#140）").isTrue();
    }

    @Test
    @DisplayName("swagger 契约：unitPrice 响应侧 string、改价入参侧 number——类型照实呈现且两侧均说明")
    void given_unitPriceSurfaces_when_readSchemas_then_typesAsIsWithNotes() throws Exception {
        // 响应侧：十进制原串（BigDecimal 直出 JSON 会落科学计数）；清单行/停用回执/改价回执共形同 schema
        JsonNode response = property("AiplatformUnitPriceEntryResponse", "unitPrice");
        assertThat(response.path("type").asText(null))
                .as("unitPrice 响应侧类型照实 = string")
                .isEqualTo("string");
        // 入参侧（改价）：number，类型不统一、各自如实
        JsonNode command = property("AiplatformPriceEntryRepriceCommand", "unitPrice");
        assertThat(command.path("type").asText(null))
                .as("AiplatformPriceEntryRepriceCommand.unitPrice 入参侧类型照实 = number")
                .isEqualTo("number");
        // 两处均须显式说明＋示例（类型不对称是坑，说明是本票要点）
        for (Map.Entry<String, JsonNode> unitPrice : Map.of(
                "AiplatformUnitPriceEntryResponse", response,
                "AiplatformPriceEntryRepriceCommand", command
        ).entrySet()) {
            assertThat(unitPrice.getValue().path("description").asText(""))
                    .as("%s.unitPrice 应有类型说明", unitPrice.getKey())
                    .isNotBlank();
            assertThat(exampleText(unitPrice.getValue()))
                    .as("%s.unitPrice 应附示例", unitPrice.getKey())
                    .isNotBlank();
        }
    }

    @Test
    @DisplayName("swagger 契约：计费项改造自描述（#153 镜像 aiplatform #709/#710）——billingItem 七项/unitSize/meteringUnit＋byBillingItem/unpriced 新形＋METER_019/020/022")
    void given_billingItemSurfaces_when_readSchemasAndOperations_then_billingItemsSelfDescribed() throws Exception {
        // 单价行 schema 15 件：billingItem/billingItemName/meteringUnit 替换 tokenKind/tokenKindName，
        // unitSize 紧跟 unitPrice 之后（声明序与 JSON 类型逐字对齐 provider swagger）
        assertPropertyOrder("AiplatformUnitPriceEntryResponse",
                "id", "provider", "model",
                "billingItem", "billingItemName", "meteringUnit",
                "band", "bandName", "unitPrice", "unitSize",
                "currency", "effectiveFrom", "effectiveTo", "operatorId", "operatorName");
        assertPropertyType("AiplatformUnitPriceEntryResponse", "billingItem", "integer", "int32");
        assertPropertyType("AiplatformUnitPriceEntryResponse", "billingItemName", "string", "");
        assertPropertyType("AiplatformUnitPriceEntryResponse", "meteringUnit", "string", "");
        assertPropertyType("AiplatformUnitPriceEntryResponse", "unitPrice", "string", "");
        assertPropertyType("AiplatformUnitPriceEntryResponse", "unitSize", "integer", "int64");
        assertThat(schemas().path("AiplatformUnitPriceEntryResponse").path("properties").has("tokenKind"))
                .as("tokenKind 已随计费项改造移除").isFalse();
        assertThat(schemas().path("AiplatformUnitPriceEntryResponse").path("properties").has("tokenKindName"))
                .as("tokenKindName 已随计费项改造移除").isFalse();

        // billingItem：七项计费项枚举自描述（1=输入（缓存未命中）…5=思考〔参考数〕6=按张 7=网页搜索）
        JsonNode billingItem = property("AiplatformUnitPriceEntryResponse", "billingItem");
        assertThat(billingItem.path("description").asText(""))
                .as("billingItem 应自描述七项计费项（含 7=网页搜索）")
                .contains("1=输入（缓存未命中）")
                .contains("5=思考")
                .contains("6=按张")
                .contains("7=网页搜索");
        assertThat(exampleText(billingItem)).as("billingItem 应附示例").isNotBlank();
        // meteringUnit 与 unitSize 自描述与示例
        assertThat(property("AiplatformUnitPriceEntryResponse", "meteringUnit")
                .path("description").asText(""))
                .contains("token").contains("张").contains("次");
        JsonNode unitSize = property("AiplatformUnitPriceEntryResponse", "unitSize");
        assertThat(unitSize.path("description").asText(""))
                .as("unitSize 应自描述每 N 个计量单位、存量行＝1")
                .contains("每 N 个计量单位")
                .contains("存量行＝1");
        assertThat(exampleText(unitSize)).as("unitSize 应附示例").isNotBlank();

        // unitPrice：响应侧 string、语义每 N 个计量单位的价格——说明＋示例在场
        JsonNode unitPrice = property("AiplatformUnitPriceEntryResponse", "unitPrice");
        assertThat(unitPrice.path("description").asText(""))
                .contains("每 N 个计量单位的价格")
                .contains("string");
        assertThat(exampleText(unitPrice)).isNotBlank();

        // 时段带 band：#498/ADR-0044——1=峰 2=谷、null＝不区分时段自描述；bandName 随行列在场
        JsonNode band = property("AiplatformUnitPriceEntryResponse", "band");
        assertThat(band.path("description").asText(""))
                .as("band 应自描述时段带（1=峰 2=谷、null＝不区分时段，#498）")
                .contains("1=峰")
                .contains("2=谷")
                .contains("不区分时段");
        assertThat(exampleText(band)).as("band 应附示例").isNotBlank();
        assertThat(property("AiplatformUnitPriceEntryResponse", "bandName").isMissingNode())
                .as("AiplatformUnitPriceEntryResponse 应含 bandName 随行列")
                .isFalse();

        // 改价命令体四件：{unitPrice, unitSize, currency, effectiveFrom}——unitSize int64 可空
        assertPropertyOrder("AiplatformPriceEntryRepriceCommand",
                "unitPrice", "unitSize", "currency", "effectiveFrom");
        assertPropertyType("AiplatformPriceEntryRepriceCommand", "unitPrice", "number", "");
        assertPropertyType("AiplatformPriceEntryRepriceCommand", "unitSize", "integer", "int64");
        assertThat(property("AiplatformPriceEntryRepriceCommand", "unitSize")
                .path("description").asText(""))
                .contains("沿用被关行")
                .contains("正整数");

        JsonNode paths = apiDocs().path("paths");

        // 单价行清单 @Operation：新计费项字段在场，旧 tokenKind 口径不在场
        JsonNode entries = paths.path("/api/admin/aiplatform/price-entries").path("get");
        assertThat(entries.isMissingNode()).as("api-docs 应含单价行清单端点").isFalse();
        assertThat(entries.path("description").asText(""))
                .contains("billingItem")
                .contains("7=网页搜索")
                .contains("meteringUnit")
                .contains("unitSize")
                .contains("每 unitSize 个计量单位的价格")
                .doesNotContain("tokenKind");

        // 原子改价 @Operation：unitSize 可空语义＋新错误码 METER_019/020/022 数字码在场
        JsonNode reprice = paths.path("/api/admin/aiplatform/price-entries/{id}/reprice").path("post");
        assertThat(reprice.isMissingNode()).as("api-docs 应含单价改价端点").isFalse();
        assertThat(reprice.path("description").asText(""))
                .contains("billingItem")
                .contains("unitSize")
                .contains("沿用被关行")
                .contains("METER_019").contains("3019")
                .contains("METER_020").contains("3020")
                .contains("METER_022").contains("3022");

        // 成本总览 @Operation：byBillingItem 口径在场（各计费项单位不同、缺价项 cost 空对象不伪装 0）
        JsonNode overview = paths.path("/api/admin/aiplatform/costs/overview").path("get");
        assertThat(overview.isMissingNode()).as("api-docs 应含成本总览端点").isFalse();
        assertThat(overview.path("description").asText(""))
                .contains("byBillingItem")
                .contains("meteringUnit")
                .contains("token/张/次")
                .contains("缺价项 cost 为空对象不伪装 0")
                .doesNotContain("tokenKind");

        // unpriced @Operation：新形八件（billingItem/billingItemName/meteringUnit/quantity）在场
        JsonNode unpriced = paths.path("/api/admin/aiplatform/costs/unpriced").path("get");
        assertThat(unpriced.isMissingNode()).as("api-docs 应含 unpriced 端点").isFalse();
        assertThat(unpriced.path("description").asText(""))
                .contains("billingItem")
                .contains("7=网页搜索")
                .contains("meteringUnit")
                .contains("quantity")
                .contains("int64")
                .doesNotContain("tokenKind");
    }

    @Test
    @DisplayName("swagger 契约：技能清单/详情 @Operation 描述镜像 provider（#80，opaque 两形制柄 + 审核面语义在场）")
    void given_skillEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 清单：summary 与 description 逐字镜像 provider（#247）——同权呈现、字段语义、
        // 服务端定死排序、有界目录不分页不过滤、opaque 串两形制柄
        JsonNode list = paths.path("/api/admin/aiplatform/skills").path("get");
        assertThat(list.isMissingNode()).as("api-docs 应含技能清单端点").isFalse();
        assertThat(list.path("summary").asText(""))
                .contains("内置＋安装同权").contains("不分页");
        assertThat(list.path("description").asText(""))
                .contains("空库时仍呈现内置技能")
                .contains("来源 code（1=内置 2=安装 3=自产）")
                .contains("固定虚拟值 self")
                .contains("内置在前").contains("来源包、名称序")
                .contains("有界目录")
                .contains("不分页不过滤")
                .contains("opaque 串两形制")
                .contains("builtin:<技能名>").contains("TSID 十进制串");

        // 详情：审核面语义（所见即运行时注入面）＋ frontmatter/正文分面＋ 404 SKL_001 数字码
        JsonNode detail = paths.path("/api/admin/aiplatform/skills/{id}").path("get");
        assertThat(detail.isMissingNode()).as("api-docs 应含技能详情端点").isFalse();
        assertThat(detail.path("summary").asText(""))
                .contains("元数据＋frontmatter＋正文").contains("审核面");
        assertThat(detail.path("description").asText(""))
                .contains("所见即运行时注入面")
                .contains("frontmatter 全量")
                .contains("SKL_001").contains("7001");

        // 北向行 schema 自描述：id 柄 opaque 两形制（前端勿做数值假设——#75 自描述先例同款）
        JsonNode skillId = property("AiplatformSkillSummaryResponse", "id");
        assertThat(skillId.path("description").asText(""))
                .contains("opaque 串两形制")
                .contains("builtin:<技能名>").contains("TSID 十进制串");
        assertThat(exampleText(skillId)).isEqualTo("builtin:prd-writing");

        // 详情 schema 自描述：frontmatter 自由键值（逐字透传、不做形状断言）＋正文审核承载面
        JsonNode frontmatter = property("AiplatformSkillDetailResponse", "frontmatter");
        assertThat(frontmatter.path("description").asText("")).contains("frontmatter 全量");
        assertThat(exampleText(frontmatter)).isNotBlank();
        assertThat(property("AiplatformSkillDetailResponse", "content")
                .path("description").asText("")).contains("审核承载面");

        // 使用计数观测面 schema 自描述（#93 T2 追平）：loadCount 口径（load 实际发生、
        // 指派/启停/清单重建不计数；0＝从未加载；内置恒 null 不适用）＋JSON string 形态提示、
        // lastLoadedAt 时刻语义
        JsonNode loadCount = property("AiplatformSkillSummaryResponse", "loadCount");
        assertThat(loadCount.path("description").asText(""))
                .contains("load 实际发生")
                .contains("指派/启停/清单重建不计数")
                .contains("0＝从未被加载过")
                .contains("内置技能恒 null 不适用")
                .contains("string 形态");
        assertThat(exampleText(loadCount)).isEqualTo("3");
        assertThat(property("AiplatformSkillSummaryResponse", "lastLoadedAt")
                .path("description").asText("")).contains("从未被加载过");

        // resources 资源面 schema 自描述（#253 漂移补齐）：相对路径→内容全文、
        // 空对象＝无 scripts／内置
        JsonNode resources = property("AiplatformSkillDetailResponse", "resources");
        assertThat(resources.path("description").asText(""))
                .contains("内容全文")
                .contains("空对象＝无 scripts／内置技能");
        assertThat(exampleText(resources)).isNotBlank();
    }

    @Test
    @DisplayName("swagger 契约：技能四写端点 @Operation 描述镜像 provider（#81，失败族数字码 + DELETE 动词在场）")
    void given_skillWriteEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 安装：快照固化语义＋excludeDirs 排除＋SKL_002–SKL_007/009 失败族数字码＋回执共形
        JsonNode install = paths.path("/api/admin/aiplatform/skills/install").path("post");
        assertThat(install.isMissingNode()).as("api-docs 应含技能安装端点").isFalse();
        assertThat(install.path("summary").asText(""))
                .contains("安装技能包").contains("快照固化");
        assertThat(install.path("description").asText(""))
                .contains("ADR-0021")
                .contains("excludeDirs")
                .contains("段名精确匹配")
                .contains("fail-fast")
                .contains("SKL_002").contains("7002")
                .contains("SKL_003").contains("7003")
                .contains("SKL_004").contains("7004")
                .contains("SKL_005").contains("7005")
                .contains("SKL_006").contains("7006")
                .contains("SKL_007").contains("7007")
                .contains("SKL_009").contains("7009")
                .contains("回执＝本次装入的条目清单");

        // 停用：可逆开关＋幂等＋缺头守卫数字码＋404 SKL_001
        JsonNode disable = paths.path("/api/admin/aiplatform/skills/{id}/disable").path("post");
        assertThat(disable.isMissingNode()).as("api-docs 应含技能停用端点").isFalse();
        assertThat(disable.path("summary").asText("")).contains("停用技能").contains("可逆开关");
        assertThat(disable.path("description").asText(""))
                .contains("退出装配候选")
                .contains("重复停用幂等")
                .contains("SKL_009").contains("7009")
                .contains("SKL_001").contains("7001")
                .contains("回执＝翻转后清单行");

        // 启用：停用的可逆侧＋口径同停用
        JsonNode enable = paths.path("/api/admin/aiplatform/skills/{id}/enable").path("post");
        assertThat(enable.isMissingNode()).as("api-docs 应含技能启用端点").isFalse();
        assertThat(enable.path("summary").asText("")).contains("启用技能").contains("恢复装配候选");
        assertThat(enable.path("description").asText(""))
                .contains("重复启用幂等")
                .contains("SKL_009").contains("7009")
                .contains("SKL_001").contains("7001");

        // 卸载：不可逆＋指派守卫 SKL_008 数字码＋删除前终态回执＋DELETE 动词
        JsonNode uninstall = paths.path("/api/admin/aiplatform/skills/{id}").path("delete");
        assertThat(uninstall.isMissingNode()).as("api-docs 应含技能卸载端点（DELETE 动词）").isFalse();
        assertThat(uninstall.path("summary").asText("")).contains("卸载技能").contains("不可逆");
        assertThat(uninstall.path("description").asText(""))
                .contains("SKL_008").contains("7008")
                .contains("先解绑再卸")
                .contains("回执＝删除前终态")
                .contains("内置技能不可卸")
                .contains("SKL_001").contains("7001")
                .contains("DELETE");

        // 安装命令 schema 自描述：repoUrl 装时固化快照语义＋excludeDirs 任一段命中即不入库
        JsonNode repoUrl = property("AiplatformSkillInstallCommand", "repoUrl");
        assertThat(repoUrl.path("description").asText("")).contains("git 地址");
        assertThat(exampleText(repoUrl)).isNotBlank();
        JsonNode excludeDirs = property("AiplatformSkillInstallCommand", "excludeDirs");
        assertThat(excludeDirs.path("description").asText("")).contains("任一段命中即不入库");
        assertThat(exampleText(excludeDirs)).isNotBlank();
    }

    @Test
    @DisplayName("swagger 契约：槽位指派两端点 @Operation 描述镜像 provider（#82，整包替换 + 槽位两把 main/executor + SKL_010/011 数字码在场）")
    void given_slotAssignmentEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 读面：职能槽位语义＋含停用行实态＋动态查库生效＋未知槽位 404 SKL_010 数字码；
        // #140 对接 aiplatform #660 第 2 节⑧（#638 技能清场后 subagent 槽已拆）：槽位两把
        // main/executor，subagent 不得回潮
        JsonNode read = paths.path("/api/admin/aiplatform/skills/assignments/{slot}").path("get");
        assertThat(read.isMissingNode()).as("api-docs 应含槽位指派读面端点").isFalse();
        assertThat(read.path("summary").asText(""))
                .contains("槽位指派读面").contains("职能槽位各自独立");
        assertThat(read.path("description").asText(""))
                .contains("与技能清单行共形")
                .contains("含停用行")
                .contains("槽位两把")
                .contains("main=主智能体")
                .contains("executor=run 执行体")
                .doesNotContain("subagent")
                .contains("SKL_010").contains("7010")
                .contains("动态查库")
                .contains("进行中 run 不定格不打断")
                .contains("回执与 PUT 同形");

        // 写面：PUT 全量语义（清单即终态）＋内置柄不可指派 SKL_011＋柄/缺头/槽位错误族数字码＋PUT 动词
        JsonNode put = paths.path("/api/admin/aiplatform/skills/assignments/{slot}").path("put");
        assertThat(put.isMissingNode()).as("api-docs 应含槽位指派写面端点（PUT 动词）").isFalse();
        assertThat(put.path("summary").asText(""))
                .contains("槽位指派整包替换").contains("清单即终态");
        assertThat(put.path("description").asText(""))
                .contains("skillIds 即该槽位终态")
                .contains("未列入即解绑")
                .contains("空清单＝清空")
                .contains("槽位寻址同 GET")
                .doesNotContain("subagent")
                .contains("SKL_011").contains("7011")
                .contains("SKL_001").contains("7001")
                .contains("SKL_009").contains("7009")
                .contains("SKL_010").contains("7010")
                .contains("回执＝替换后读面")
                .contains("PUT");

        // 指派命令 schema 自描述：skillIds 整包替换语义＋空清单清空＋内置柄拒
        JsonNode skillIds = property("AiplatformSkillAssignCommand", "skillIds");
        assertThat(skillIds.path("description").asText(""))
                .contains("整包替换")
                .contains("清单即终态")
                .contains("空清单＝清空该槽位")
                .contains("SKL_011");
        assertThat(exampleText(skillIds)).isNotBlank();

        // 回执 schema 自描述：slot 两把稳定键（main/executor）＋skills 含停用行实态
        JsonNode slot = property("AiplatformSlotAssignmentResponse", "slot");
        assertThat(slot.path("description").asText(""))
                .contains("main=主智能体")
                .contains("executor=run 执行体")
                .doesNotContain("subagent")
                .contains("SKL_010");
        assertThat(exampleText(slot)).isEqualTo("executor");
        assertThat(property("AiplatformSlotAssignmentResponse", "skills")
                .path("description").asText("")).contains("含停用行");
    }

    /**
     * #140 退场包（对接 aiplatform #660 第 1 节拆 12 中的 6 个、#638/#611）：技能草稿面 4＋指派预检 1
     * ＋设计资产包取件 1——平台已不存在的端点 admin 不得继续暴露（api-docs 不可见、schema 不残留）。
     * 与 {@link AiplatformNorthboundSmokeIntegrationTest} 的路径集精确相等互补：那边钉总数 102，
     * 这边逐路径点名钉死「哪六个没了」＋其回执/命令 schema 零残留。
     */
    @Test
    @DisplayName("swagger 契约：退场六端点不再可见（技能草稿 4＋指派预检 1＋设计资产包取件 1）＋其 schema 零残留（#140）")
    void given_retiredEndpoints_when_readApiDocs_then_pathsAndSchemasAbsent() throws Exception {
        JsonNode paths = apiDocs().path("paths");
        for (String retired : List.of(
                "/api/admin/aiplatform/skills/drafts",
                "/api/admin/aiplatform/skills/drafts/{id}",
                "/api/admin/aiplatform/skills/drafts/{id}/promote",
                "/api/admin/aiplatform/skills/drafts/{id}/reject",
                "/api/admin/aiplatform/skills/assignments/{slot}/precheck",
                "/api/admin/aiplatform/orders/{id}/design-package")) {
            assertThat(paths.path(retired).isMissingNode())
                    .as("退场端点 %s 不得在 api-docs 可见（#140）", retired)
                    .isTrue();
        }

        // 回执/命令 schema 零残留（springdoc 只为被引用的 record 出 schema——端点删即 schema 消）
        JsonNode schemas = apiDocs().path("components").path("schemas");
        for (String retiredSchema : List.of(
                "AiplatformSkillDraftSummaryResponse",
                "AiplatformSkillDraftDetailResponse",
                "AiplatformSkillDraftRejectCommand",
                "AiplatformSkillPrecheckResponse",
                "PrecheckHint",
                "AiplatformDesignPackageResponse")) {
            assertThat(schemas.path(retiredSchema).isMissingNode())
                    .as("退场 schema %s 不得残留（#140）", retiredSchema)
                    .isTrue();
        }
    }

    @Test
    @DisplayName("swagger 契约：显式更新＋留痕读面两端点 @Operation 描述镜像 provider（#83，幂等语义 + SKL_012/013/014 数字码在场）")
    void given_skillUpdateEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 显式更新：来源包原值回传＋翻新语义（柄稳定）＋幂等回执＋失败族数字码＋回执三肢
        JsonNode update = paths.path("/api/admin/aiplatform/skills/update").path("post");
        assertThat(update.isMissingNode()).as("api-docs 应含技能显式更新端点").isFalse();
        assertThat(update.path("summary").asText(""))
                .contains("显式更新技能包").contains("重拉快照＋版本留痕");
        assertThat(update.path("description").asText(""))
                .contains("永不自动跟新")
                .contains("sourcePackage 取清单行原值回传")
                .contains("TSID 柄")
                .contains("SKL_013").contains("7013")
                .contains("幂等回执").contains("from==to").contains("不落痕不写行")
                .contains("SKL_009").contains("7009")
                .contains("SKL_014").contains("7014")
                .contains("SKL_012").contains("7012")
                .contains("SKL_004").contains("7004")
                .contains("SKL_005").contains("7005")
                .contains("SKL_007").contains("7007")
                .contains("from/to 版本＋被移除技能名＋更新后终态行集");

        // 留痕读面：时间倒序＋append-only（卸载不删留痕）＋sourcePackage 必填校验数字码
        JsonNode traces = paths.path("/api/admin/aiplatform/skills/update-traces").path("get");
        assertThat(traces.isMissingNode()).as("api-docs 应含更新留痕读面端点").isFalse();
        assertThat(traces.path("summary").asText(""))
                .contains("更新留痕读面").contains("历史版本可查");
        assertThat(traces.path("description").asText(""))
                .contains("from→to 版本＋操作者＋时刻")
                .contains("时间倒序")
                .contains("append-only")
                .contains("卸载不删留痕")
                .contains("装时版本经链条首个 from 回溯")
                .contains("SKL_014").contains("7014");

        // 更新命令 schema 自描述：sourcePackage 取清单行原值回传（同源身份单源）
        JsonNode sourcePackage = property("AiplatformSkillUpdateCommand", "sourcePackage");
        assertThat(sourcePackage.path("description").asText(""))
                .contains("取技能清单行 sourcePackage 原值回传")
                .contains("永不自动跟新");
        assertThat(exampleText(sourcePackage)).isNotBlank();

        // 更新回执 schema 自描述：幂等语义（from==to）＋移除名＋终态行集同形
        JsonNode fromVersion = property("AiplatformSkillUpdateResponse", "fromVersion");
        assertThat(fromVersion.path("description").asText("")).contains("幂等回执");
        assertThat(property("AiplatformSkillUpdateResponse", "removedSkillNames")
                .path("description").asText("")).contains("SKL_013");
        assertThat(property("AiplatformSkillUpdateResponse", "skills")
                .path("description").asText("")).contains("清单行同形");

        // 留痕行 schema 自描述：时刻倒序语义
        assertThat(property("AiplatformSkillUpdateTraceResponse", "operatedAt")
                .path("description").asText("")).contains("时间倒序");
    }

    @Test
    @DisplayName("swagger 契约：智能体配置三端点 @Operation 描述镜像 provider（两座智能体＋模型配置键语义＋已删四族不在场，覆盖标记/默认预览 + 幂等回滚语义 + PRJ_033/034/074/075 数字码在场）")
    void given_agentConfigEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 读面：生效值＋覆盖标记＋默认预览＋工具开关＋最近写者——无覆盖行全回落、两把稳定
        // 键、边缘点指路、未知键 404 PRJ_033 数字码；路由/验证/生成形态/决策提示四族、旧名
        // modelId 与已退役的第三座 designer 不得回潮
        JsonNode config = paths.path("/api/admin/aiplatform/agent-configs/{agentKey}").path("get");
        assertThat(config.isMissingNode()).as("api-docs 应含智能体配置读面端点").isFalse();
        assertThat(config.path("summary").asText(""))
                .contains("智能体配置读面").contains("生效值＋覆盖标记＋默认预览");
        assertThat(config.path("description").asText(""))
                .contains("库覆盖值或枚举默认")
                .contains("systemPromptOverridden/modelConfigKeyOverridden")
                .contains("defaultSystemPrompt/defaultModelConfigKey")
                .contains("清空覆盖即落此值")
                .contains("webSearchEnabled/fetchUrlEnabled")
                .contains("safetyCheckEnabled")
                .contains("内容安全审核")
                .contains("roundsLimit／durationLimitMinutes／promptTokensLimit")
                .contains("roundsLimitOverridden")
                .contains("defaultPromptTokensLimit")
                .contains("代码缺省 0／180／500000000")
                .contains("最近写者")
                .contains("无覆盖行＝全回落")
                .contains("寻址稳定键两把")
                .contains("main=主智能体").contains("executor=run 执行体")
                .contains("main/executor 两座智能体")
                .contains("/edge/{edgeKey}")
                .contains("PRJ_033").contains("4033")
                .doesNotContain("designer")
                .doesNotContain("三座")
                .doesNotContain("modelId")
                .doesNotContain("routing")
                .doesNotContain("decisionHint")
                .doesNotContain("Gate");

        // 全量写：PUT 全量语义（请求体即覆盖态终态）＋清空回落＋开关缺省 true＋配置键即时
        // 校验（PRJ_074/075，值域正本＝模型配置面）＋幂等不落痕＋回滚＝留痕旧值写回＋缺头
        // PRJ_034 数字码＋回执同形＋PUT 动词；已删四族与其越界码 PRJ_081/082/083 不在场
        JsonNode update = paths.path("/api/admin/aiplatform/agent-configs/{agentKey}").path("put");
        assertThat(update.isMissingNode()).as("api-docs 应含智能体配置全量写端点（PUT 动词）").isFalse();
        assertThat(update.path("summary").asText(""))
                .contains("智能体配置全量写").contains("覆盖态终态＋变更留痕");
        assertThat(update.path("description").asText(""))
                .contains("PUT 全量语义")
                .contains("systemPrompt/modelConfigKey 全文替换")
                .contains("null/缺省/纯空白＝清空覆盖")
                .contains("缺省 true＝开")
                .contains("safetyCheckEnabled")
                .contains("roundsLimit/durationLimitMinutes/promptTokensLimit")
                .contains("小数 400 PRJ_093")
                .contains("4093")
                .contains("缺省值会改写状态，调用方需先读后写、全量携带当前值")
                .contains("BFF 不做服务端回填")
                .contains("即时校验")
                .contains("/model-configs")
                .doesNotContain("/model-tiers")
                .contains("PRJ_074").contains("4074")
                .contains("PRJ_075").contains("4075")
                .contains("进行中 run 不定格")
                .contains("append-only")
                .contains("同值重写＝幂等回执不落痕")
                .contains("回滚＝把留痕旧值快照写回")
                .contains("PRJ_034").contains("4034")
                .contains("PRJ_033").contains("4033")
                .contains("回执与 GET 同形")
                .contains("PUT")
                .doesNotContain("modelId")
                .doesNotContain("routing")
                .doesNotContain("缺省方向不一致")
                .doesNotContain("表单须带全字段")
                .doesNotContain("PRJ_081").doesNotContain("PRJ_082").doesNotContain("PRJ_083");

        // 留痕读面：时间倒序＋old*/new* 对（prompt/配置/生成上限三件可空——回滚依据）＋
        // append-only＋未知键数字码
        JsonNode traces = paths.path("/api/admin/aiplatform/agent-configs/{agentKey}/traces").path("get");
        assertThat(traces.isMissingNode()).as("api-docs 应含配置变更留痕读面端点").isFalse();
        assertThat(traces.path("summary").asText(""))
                .contains("配置变更留痕读面").contains("回滚依据");
        assertThat(traces.path("description").asText(""))
                .contains("时间倒序")
                .contains("同值幂等重写不落痕")
                .contains("old*/new* 对")
                .contains("oldSafetyCheckEnabled")
                .contains("newSafetyCheckEnabled")
                .contains("oldRoundsLimit")
                .contains("newPromptTokensLimit")
                .contains("读面可改就必须可回滚")
                .contains("append-only")
                .contains("留痕不随任何动作删除")
                .contains("旧值快照 PUT 回写")
                .contains("PRJ_033").contains("4033")
                .doesNotContain("routing")
                .doesNotContain("decisionHint");

        // 读面 schema：字段名与声明序＝provider swagger 的 BackofficeAgentConfigResponse
        // 23 件精确相等（多一件少一件换序都红）；键/覆盖标记/默认预览/开关/上限/写者可空自描述
        assertThat(schemas().path("AiplatformAgentConfigResponse").path("properties").fieldNames()).toIterable()
                .containsExactly("agentKey", "agentName", "systemPrompt", "modelConfigKey",
                        "systemPromptOverridden", "modelConfigKeyOverridden",
                        "defaultSystemPrompt", "defaultModelConfigKey",
                        "webSearchEnabled", "fetchUrlEnabled",
                        "safetyCheckEnabled",
                        "roundsLimit", "durationLimitMinutes", "promptTokensLimit",
                        "roundsLimitOverridden", "durationLimitMinutesOverridden",
                        "promptTokensLimitOverridden",
                        "defaultRoundsLimit", "defaultDurationLimitMinutes", "defaultPromptTokensLimit",
                        "operatorId", "operatorName", "updatedAt");
        // JSON 类型与声明序一样逐字对齐 provider swagger（int64 JSON number——BigInteger 承接）
        assertPropertyType("AiplatformAgentConfigResponse", "safetyCheckEnabled", "boolean", "");
        assertPropertyType("AiplatformAgentConfigResponse", "roundsLimit", "integer", "int32");
        assertPropertyType("AiplatformAgentConfigResponse", "durationLimitMinutes", "integer", "int32");
        assertPropertyType("AiplatformAgentConfigResponse", "promptTokensLimit", "integer", "int64");
        assertPropertyType("AiplatformAgentConfigResponse", "roundsLimitOverridden", "boolean", "");
        assertPropertyType("AiplatformAgentConfigResponse", "durationLimitMinutesOverridden", "boolean", "");
        assertPropertyType("AiplatformAgentConfigResponse", "promptTokensLimitOverridden", "boolean", "");
        assertPropertyType("AiplatformAgentConfigResponse", "defaultRoundsLimit", "integer", "int32");
        assertPropertyType("AiplatformAgentConfigResponse", "defaultDurationLimitMinutes", "integer", "int32");
        assertPropertyType("AiplatformAgentConfigResponse", "defaultPromptTokensLimit", "integer", "int64");
        assertThat(property("AiplatformAgentConfigResponse", "safetyCheckEnabled")
                .path("description").asText("")).contains("内容安全审核").contains("缺省 true");
        assertThat(property("AiplatformAgentConfigResponse", "roundsLimit")
                .path("description").asText("")).contains("0／非正＝不限");
        assertThat(property("AiplatformAgentConfigResponse", "defaultRoundsLimit")
                .path("description").asText("")).contains("清空覆盖即落此值");
        assertThat(exampleText(property("AiplatformAgentConfigResponse", "durationLimitMinutes")))
                .isEqualTo("180");
        assertThat(exampleText(property("AiplatformAgentConfigResponse", "promptTokensLimit")))
                .isEqualTo("500000000");
        JsonNode agentKey = property("AiplatformAgentConfigResponse", "agentKey");
        assertThat(agentKey.path("description").asText(""))
                .contains("main=主智能体").contains("executor=run 执行体")
                .contains("PRJ_033").contains("4033");
        assertThat(exampleText(agentKey)).isEqualTo("main");
        // example 值逐字对齐 provider swagger（BackofficeAgentConfigResponse）
        assertThat(property("AiplatformAgentConfigResponse", "modelConfigKey")
                .path("description").asText("")).contains("ADR-0031 语义键");
        assertThat(exampleText(property("AiplatformAgentConfigResponse", "modelConfigKey")))
                .isEqualTo("flash");
        assertThat(property("AiplatformAgentConfigResponse", "systemPromptOverridden")
                .path("description").asText("")).contains("是否库覆盖值");
        assertThat(property("AiplatformAgentConfigResponse", "modelConfigKeyOverridden")
                .path("description").asText("")).contains("是否库覆盖值");
        assertThat(property("AiplatformAgentConfigResponse", "defaultSystemPrompt")
                .path("description").asText("")).contains("清空覆盖即落此值");
        assertThat(exampleText(property("AiplatformAgentConfigResponse", "defaultModelConfigKey")))
                .isEqualTo("flash");
        assertThat(property("AiplatformAgentConfigResponse", "operatorId")
                .path("description").asText("")).contains("null＝从未配置");

        // 全量写命令 schema：字段名与声明序＝provider swagger 的 AgentConfigUpdateCommand
        // 8 件精确相等；清空回落语义＋配置键即时校验（PRJ_074/075）＋开关缺省 true＋安全审核
        // 开关＋生成上限三件（BigDecimal 可空整数，小数 PRJ_093）＋全量写高风险提示自描述
        assertThat(schemas().path("AiplatformAgentConfigUpdateCommand").path("properties").fieldNames())
                .toIterable().containsExactly("systemPrompt", "modelConfigKey", "webSearchEnabled", "fetchUrlEnabled",
                        "safetyCheckEnabled", "roundsLimit", "durationLimitMinutes", "promptTokensLimit");
        assertPropertyType("AiplatformAgentConfigUpdateCommand", "safetyCheckEnabled", "boolean", "");
        assertPropertyType("AiplatformAgentConfigUpdateCommand", "roundsLimit", "number", "");
        assertPropertyType("AiplatformAgentConfigUpdateCommand", "durationLimitMinutes", "number", "");
        assertPropertyType("AiplatformAgentConfigUpdateCommand", "promptTokensLimit", "number", "");
        assertThat(property("AiplatformAgentConfigUpdateCommand", "systemPrompt")
                .path("description").asText("")).contains("null/缺省/纯空白＝清空覆盖");
        assertThat(property("AiplatformAgentConfigUpdateCommand", "modelConfigKey")
                .path("description").asText(""))
                .contains("即时校验").contains("PRJ_074").contains("PRJ_075");
        assertThat(exampleText(property("AiplatformAgentConfigUpdateCommand", "modelConfigKey")))
                .isEqualTo("pro");
        assertThat(property("AiplatformAgentConfigUpdateCommand", "webSearchEnabled")
                .path("description").asText("")).contains("缺省 true＝开");
        assertThat(property("AiplatformAgentConfigUpdateCommand", "fetchUrlEnabled")
                .path("description").asText("")).contains("缺省 true＝开");
        assertThat(property("AiplatformAgentConfigUpdateCommand", "safetyCheckEnabled")
                .path("description").asText(""))
                .contains("缺省 true＝开").contains("内容安全审核")
                .contains("缺省值会改写状态，调用方需先读后写、全量携带当前值");
        assertThat(property("AiplatformAgentConfigUpdateCommand", "roundsLimit")
                .path("description").asText(""))
                .contains("非正值＝显式不限").contains("PRJ_093")
                .contains("缺省值会改写状态，调用方需先读后写、全量携带当前值");
        assertThat(property("AiplatformAgentConfigUpdateCommand", "durationLimitMinutes")
                .path("description").asText("")).contains("PRJ_093");
        assertThat(property("AiplatformAgentConfigUpdateCommand", "promptTokensLimit")
                .path("description").asText("")).contains("500000000").contains("PRJ_093");

        // 留痕行 schema：字段名与声明序＝provider swagger 的 BackofficeAgentConfigTraceResponse
        // 20 件精确相等；old 侧可空语义（回滚写回依据）＋安全审核／生成上限新旧件＋时刻倒序自描述
        assertThat(schemas().path("AiplatformAgentConfigTraceResponse").path("properties").fieldNames())
                .toIterable().containsExactly("id", "oldSystemPrompt", "oldModelConfigKey",
                        "oldWebSearchEnabled", "oldFetchUrlEnabled", "oldSafetyCheckEnabled",
                        "oldRoundsLimit", "oldDurationLimitMinutes", "oldPromptTokensLimit",
                        "newSystemPrompt", "newModelConfigKey", "newWebSearchEnabled", "newFetchUrlEnabled",
                        "newSafetyCheckEnabled", "newRoundsLimit", "newDurationLimitMinutes",
                        "newPromptTokensLimit", "operatorId", "operatorName", "operatedAt");
        assertPropertyType("AiplatformAgentConfigTraceResponse", "oldSafetyCheckEnabled", "boolean", "");
        assertPropertyType("AiplatformAgentConfigTraceResponse", "oldRoundsLimit", "integer", "int32");
        assertPropertyType("AiplatformAgentConfigTraceResponse", "oldDurationLimitMinutes", "integer", "int32");
        assertPropertyType("AiplatformAgentConfigTraceResponse", "oldPromptTokensLimit", "integer", "int64");
        assertPropertyType("AiplatformAgentConfigTraceResponse", "newSafetyCheckEnabled", "boolean", "");
        assertPropertyType("AiplatformAgentConfigTraceResponse", "newRoundsLimit", "integer", "int32");
        assertPropertyType("AiplatformAgentConfigTraceResponse", "newDurationLimitMinutes", "integer", "int32");
        assertPropertyType("AiplatformAgentConfigTraceResponse", "newPromptTokensLimit", "integer", "int64");
        assertThat(property("AiplatformAgentConfigTraceResponse", "oldSystemPrompt")
                .path("description").asText("")).contains("回滚即把此值写回");
        assertThat(property("AiplatformAgentConfigTraceResponse", "oldModelConfigKey")
                .path("description").asText("")).contains("null＝此前即缺省回落");
        assertThat(property("AiplatformAgentConfigTraceResponse", "oldSafetyCheckEnabled")
                .path("description").asText("")).contains("内容安全审核");
        assertThat(property("AiplatformAgentConfigTraceResponse", "oldRoundsLimit")
                .path("description").asText("")).contains("null＝此前即缺省回落");
        assertThat(property("AiplatformAgentConfigTraceResponse", "newSafetyCheckEnabled")
                .path("description").asText("")).contains("内容安全审核");
        assertThat(property("AiplatformAgentConfigTraceResponse", "newPromptTokensLimit")
                .path("description").asText("")).contains("null＝本次清空回落缺省");
        assertThat(property("AiplatformAgentConfigTraceResponse", "newModelConfigKey")
                .path("description").asText("")).contains("null＝本次清空回落");
        assertThat(property("AiplatformAgentConfigTraceResponse", "operatedAt")
                .path("description").asText("")).contains("时间倒序");
    }

    @Test
    @DisplayName("swagger 契约：边缘调用点三端点 @Operation 描述镜像 provider（四把取值含 refinement、预检边缘点退场不在场、值面仅配置键 + PRJ_064/034/074/075 数字码在场）")
    void given_edgeModelEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 边缘读面：值面仅模型配置键（无 prompt/工具开关）＋四把稳定键（naming=项目取名/
        // compaction=上下文压缩/classification=入口分类/refinement=候选经验提炼——#641
        // 新增入列）＋缺省配置 flash＋下一轮命令构建即生效＋未知键 404 PRJ_064 数字码；
        // 已退场的技能预检边缘点不在四点之内、旧名 modelId 与停用的「档位」叫法（连「重档」
        // 这类简写一并）不得残留
        JsonNode config = paths.path("/api/admin/aiplatform/agent-configs/edge/{edgeKey}").path("get");
        assertThat(config.isMissingNode()).as("api-docs 应含边缘调用点配置读面端点").isFalse();
        assertThat(config.path("summary").asText(""))
                .contains("边缘调用点配置读面").contains("生效值＋覆盖标记＋默认预览");
        assertThat(config.path("description").asText(""))
                .contains("值面仅模型配置")
                .contains("无 prompt")
                .contains("寻址稳定键四把")
                .contains("naming=项目取名")
                .contains("compaction=上下文压缩")
                .contains("classification=入口分类")
                .contains("refinement=候选经验提炼")
                .contains("naming/compaction/classification/refinement 四点")
                .contains("flash")
                .contains("下一轮命令构建即生效")
                .contains("两座智能体")
                .contains("PRJ_064").contains("4064")
                .doesNotContain("precheck")
                .doesNotContain("三座")
                .doesNotContain("modelId")
                .doesNotContain("档");

        // 边缘写：PUT 全量语义窄值面（{modelConfigKey} 单字段）＋清空回落缺省 flash＋即时
        // 校验（PRJ_074/075，值域正本＝模型配置面）＋留痕同两座机制＋缺头 PRJ_034＋回执
        // 同形＋PUT 动词
        JsonNode update = paths.path("/api/admin/aiplatform/agent-configs/edge/{edgeKey}").path("put");
        assertThat(update.isMissingNode()).as("api-docs 应含边缘调用点配置写端点（PUT 动词）").isFalse();
        assertThat(update.path("summary").asText(""))
                .contains("边缘调用点配置写").contains("窄值面＋变更留痕");
        assertThat(update.path("description").asText(""))
                .contains("PUT 全量语义")
                .contains("{modelConfigKey}")
                .contains("null/缺省/纯空白＝清空覆盖回落代码缺省 flash")
                .contains("两座智能体全量写同机制")
                .contains("即时校验")
                .contains("/model-configs")
                .doesNotContain("/model-tiers")
                .contains("PRJ_074").contains("4074")
                .contains("PRJ_075").contains("4075")
                .contains("值面有动必落痕")
                .contains("同值幂等重写不落痕")
                .contains("PRJ_034").contains("4034")
                .contains("PRJ_064").contains("4064")
                .contains("回执与 GET 同形")
                .contains("PUT")
                .doesNotContain("modelId")
                .doesNotContain("三座")
                .doesNotContain("档");

        // 边缘留痕读面：快照列与两座同形（配置列之外恒缺省态）＋回滚＝modelConfigKey 写回
        // ＋未知键 PRJ_064 数字码
        JsonNode traces = paths.path("/api/admin/aiplatform/agent-configs/edge/{edgeKey}/traces").path("get");
        assertThat(traces.isMissingNode()).as("api-docs 应含边缘调用点配置留痕读面端点").isFalse();
        assertThat(traces.path("summary").asText(""))
                .contains("边缘调用点配置留痕读面").contains("回滚依据");
        assertThat(traces.path("description").asText(""))
                .contains("快照列与两座智能体同形")
                .contains("恒缺省态")
                .contains("modelConfigKey PUT 回写")
                .contains("不做版本树")
                .contains("PRJ_064").contains("4064")
                .doesNotContain("modelId")
                .doesNotContain("三座")
                .doesNotContain("档");

        // 边缘读面 schema：字段名与声明序＝provider swagger 的 BackofficeEdgeModelConfigResponse
        // 8 件精确相等；四把稳定键＋缺省配置预览落点＋写者可空自描述，example 逐字对齐 provider
        assertThat(schemas().path("AiplatformEdgeModelConfigResponse").path("properties").fieldNames())
                .toIterable().containsExactly("agentKey", "agentName", "modelConfigKey",
                        "modelConfigKeyOverridden", "defaultModelConfigKey", "operatorId", "operatorName",
                        "updatedAt");
        JsonNode agentKey = property("AiplatformEdgeModelConfigResponse", "agentKey");
        assertThat(agentKey.path("description").asText(""))
                .contains("naming=项目取名").contains("compaction=上下文压缩")
                .contains("classification=入口分类").contains("refinement=候选经验提炼")
                .doesNotContain("precheck")
                .contains("PRJ_064").contains("4064");
        assertThat(exampleText(agentKey)).isEqualTo("naming");
        assertThat(property("AiplatformEdgeModelConfigResponse", "modelConfigKey")
                .path("description").asText("")).contains("ADR-0031 语义键");
        assertThat(exampleText(property("AiplatformEdgeModelConfigResponse", "modelConfigKey")))
                .isEqualTo("flash");
        assertThat(property("AiplatformEdgeModelConfigResponse", "modelConfigKeyOverridden")
                .path("description").asText("")).contains("代码缺省 flash");
        assertThat(exampleText(property("AiplatformEdgeModelConfigResponse", "defaultModelConfigKey")))
                .isEqualTo("flash");
        assertThat(property("AiplatformEdgeModelConfigResponse", "operatorId")
                .path("description").asText("")).contains("null＝从未配置");

        // 边缘写命令 schema：单字段窄形 {modelConfigKey}＋清空回落缺省＋即时校验（PRJ_074/075）
        assertThat(schemas().path("AiplatformEdgeModelUpdateCommand").path("properties").fieldNames())
                .toIterable().containsExactly("modelConfigKey");
        JsonNode modelConfigKey = property("AiplatformEdgeModelUpdateCommand", "modelConfigKey");
        assertThat(modelConfigKey.path("description").asText(""))
                .contains("null/缺省/纯空白＝清空覆盖")
                .contains("即时校验")
                .contains("PRJ_074").contains("4074")
                .contains("PRJ_075").contains("4075");
        assertThat(exampleText(modelConfigKey)).isEqualTo("pro");
    }

    @Test
    @DisplayName("swagger 契约：工具面两端点 @Operation 描述镜像 provider（清单 main＋executor 两槽均有实行集、槽位开关写口、旧路径已删 + PRJ_035/036/037/034 数字码在场）")
    void given_agentToolEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 清单读面：职能槽位两座（main=主智能体 / executor=生成内核（run 执行体），与技能槽位
        // 同键）＋#721 起两槽均有实行集（executor 行同名增强两件、开关各自独立、缺省开）＋
        // 平台资产呈现源＋骨架结构性锁死＋开关面只收增强两件；已拆的 subagent 槽与退役的
        // 子智能体声明面不得回潮
        JsonNode inventory = paths.path("/api/admin/aiplatform/agent-tools").path("get");
        assertThat(inventory.isMissingNode()).as("api-docs 应含工具面清单端点").isFalse();
        assertThat(inventory.path("summary").asText(""))
                .contains("工具面清单").contains("按职能槽位列当前挂载工具");
        assertThat(inventory.path("description").asText(""))
                .contains("排障/审计面")
                .contains("main=主智能体").contains("executor=生成内核（run 执行体）")
                .contains("两槽均有实行集")
                .contains("web_search").contains("fetch_url")
                .contains("各自独立").contains("缺省开")
                .contains("与技能槽位同键")
                .contains("骨架=编排链路＋项目事实只读件")
                .contains("enabled 按运营配置生效态")
                .contains("false＝在册但退出装配面")
                .contains("ADR-0021")
                .contains("开关面只收增强两件")
                .contains("清单读面即全集")
                .doesNotContain("当前实行集只有 main")
                .doesNotContain("subagent=子智能体")
                .doesNotContain("三槽位")
                .doesNotContain("子智能体声明工具面");

        // 旧路径（等价 main 行的窄幅开关）随平台删除（issue #161）——api-docs 不得回潮
        assertThat(paths.path("/api/admin/aiplatform/agent-tools/{toolName}").isMissingNode())
                .as("旧 PUT /agent-tools/{toolName} 已删除，api-docs 不得再出现").isTrue();

        // 新开关写口（按槽位）：slot/toolName 双路径参数＋main／executor 同名增强各自独立＋
        // 窄幅语义＋配置留痕＋四错误族数字码＋回执同形＋PUT 动词
        JsonNode toggleInSlot = paths.path("/api/admin/aiplatform/agent-tools/{slot}/{toolName}").path("put");
        assertThat(toggleInSlot.isMissingNode()).as("api-docs 应含按槽位增强工具开关端点（PUT 动词）").isFalse();
        assertThat(toggleInSlot.path("summary").asText(""))
                .contains("增强工具开关·按槽位")
                .contains("主智能体 main／生成内核 executor 各自独立");
        assertThat(toggleInSlot.path("description").asText(""))
                .contains("main").contains("executor")
                .contains("web_search").contains("fetch_url")
                .contains("开关互不影响、缺省开")
                .contains("退出该槽位装配面")
                .contains("配置留痕")
                .contains("幂等回执零写入")
                .contains("PRJ_036").contains("4036")
                .contains("PRJ_035").contains("4035")
                .contains("PRJ_037").contains("4037")
                .contains("PRJ_034").contains("4034")
                .contains("回执＝开关后工具行")
                .contains("PUT");
        assertThat(toggleInSlot.path("parameters").findValuesAsText("name"))
                .containsExactly("slot", "toolName");

        // 工具行 schema 自描述：注册名＝按名寻址键（清单读面即全集）＋kind 三类别（开关判定正本）
        // ＋enabled 挂载态（骨架恒 true、增强按生效态）
        JsonNode name = property("AiplatformAgentToolResponse", "name");
        assertThat(name.path("description").asText(""))
                .contains("按名寻址键")
                .contains("清单读面即全集");
        assertThat(exampleText(name)).isEqualTo("web_search");
        JsonNode kind = property("AiplatformAgentToolResponse", "kind");
        assertThat(kind.path("description").asText(""))
                .contains("SKELETON").contains("ENHANCEMENT").contains("HARNESS_BUILTIN")
                .contains("开关判定正本");
        assertThat(exampleText(kind)).isEqualTo("ENHANCEMENT");
        assertThat(property("AiplatformAgentToolResponse", "enabled")
                .path("description").asText(""))
                .contains("在册但退出装配面")
                .contains("恒 true");

        // 槽位行 schema 自描述：槽位稳定键两座（main=主智能体 / executor=生成内核（run 执行体），
        // 与技能槽位同键，subagent 已拆不在场）＋呈现序 provider 定死
        JsonNode slot = property("AiplatformAgentToolSlotResponse", "slot");
        assertThat(slot.path("description").asText(""))
                .contains("main=主智能体").contains("executor=生成内核（run 执行体）")
                .doesNotContain("subagent")
                .contains("与技能槽位同键");
        assertThat(exampleText(slot)).isEqualTo("main");
        assertThat(property("AiplatformAgentToolSlotResponse", "tools")
                .path("description").asText("")).contains("平台资产在前");

        // 开关命令 schema 自描述：enabled 必填、无缺省（缺省 null 透传＝PRJ_037——provider 裁决）
        JsonNode enabled = property("AiplatformAgentToolToggleCommand", "enabled");
        assertThat(enabled.path("description").asText(""))
                .contains("必填")
                .contains("无缺省")
                .contains("PRJ_037");
        assertThat(exampleText(enabled)).isEqualTo("false");
    }

    @Test
    @DisplayName("swagger 契约：「数据标注」五端点 @Operation 描述镜像 provider（#124／#142，队列含终态行 + 宽松 projectId + 已激活≠已入库 + 来源回溯四件与槽位三把 + KNW_006/008/009/010/011 数字码在场；在途序号与 KNW_012 不在场）")
    void given_sedimentDraftEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 标注队列：三过滤维度（projectId 宽松≠kind 非法 400 有意不同）＋含终态行（待办须显式
        // status=1）＋创建时间倒序 provider 定死＋来源回溯四件＋分页 1-based 缺省 1/20；
        // 在途序号 inflightSlot 不得回潮（aiplatform #642 拆在途名额机制）；现行产出路径＝事后
        // 提炼，旧「自荐」措辞不得回潮
        JsonNode queue = paths.path("/api/admin/aiplatform/sediment-drafts").path("get");
        assertThat(queue.isMissingNode()).as("api-docs 应含标注队列端点").isFalse();
        assertThat(queue.path("summary").asText(""))
                .contains("标注队列").contains("按项目/类别/状态/标题关键字过滤").contains("分页");
        assertThat(queue.path("description").asText(""))
                .contains("含终态行")
                .contains("keyword").contains("标题包含匹配")
                .contains("projectName")
                .contains("待办视角须显式 status=1")
                .contains("宽松口径")
                .contains("与 kind 非法即 400 有意不同")
                .contains("CASE/MODULE/RULE")
                .contains("KNW_011").contains("2011")
                .contains("创建时间倒序")
                .contains("事后提炼")
                .doesNotContain("自荐")
                .contains("来源回溯")
                .contains("血统三件")
                .contains("SAFE/CAUTION")
                .doesNotContain("inflightSlot")
                .contains("1 基（缺省 1）");

        // 标注详情：审核面（队列行同形字段含来源回溯四件＋正文＋payload＋findings 逐条＋终态
        // 留痕）＋任意状态可查＋404 KNW_008 数字码＋语义陷阱「已激活≠已入库」文案红线
        JsonNode detail = paths.path("/api/admin/aiplatform/sediment-drafts/{id}").path("get");
        assertThat(detail.isMissingNode()).as("api-docs 应含标注详情端点").isFalse();
        assertThat(detail.path("summary").asText(""))
                .contains("标注详情").contains("终态留痕").contains("审核面");
        assertThat(detail.path("description").asText(""))
                .contains("队列行同形字段（含来源回溯四件）")
                .contains("原样升格不改稿")
                .contains("一期恒空面")
                .contains("patternId/severity/category/file/line/matchText/description")
                .contains("空列表＝无发现")
                .contains("在途恒 null")
                .contains("任意状态可查")
                .contains("KNW_008").contains("2008")
                .contains("「已激活」≠「已入库」");

        // 激活：无请求体＋CAS 已审结 409＋语义陷阱（不得暗示「激活即可被检索」）＋按钮态由
        // 行 status 驱动＋缺操作者 KNW_006＋回执＝终态详情（不占名额——无「释放名额」旧说法）
        JsonNode activate = paths.path("/api/admin/aiplatform/sediment-drafts/{id}/activate").path("post");
        assertThat(activate.isMissingNode()).as("api-docs 应含激活端点").isFalse();
        assertThat(activate.path("summary").asText(""))
                .contains("激活草稿").contains("人审采纳").contains("原样升格不改稿");
        assertThat(activate.path("description").asText(""))
                .contains("CAS")
                .contains("KNW_009").contains("2009")
                .contains("「已激活」≠「已入库」")
                .contains("不得暗示「激活即可被检索」")
                .contains("status=1 才可按")
                .contains("KNW_008").contains("2008")
                .contains("KNW_006").contains("2006")
                .contains("无请求体")
                .contains("终态详情")
                .doesNotContain("释放在途名额");

        // 拒绝：理由必填（KNW_010 库级 CHECK 双锁、可选绑定不前置拦截）＋拒绝即终态不改稿不复活＋
        // body 仅 reason＋回执＝终态详情
        JsonNode reject = paths.path("/api/admin/aiplatform/sediment-drafts/{id}/reject").path("post");
        assertThat(reject.isMissingNode()).as("api-docs 应含拒绝端点").isFalse();
        assertThat(reject.path("summary").asText(""))
                .contains("拒绝草稿").contains("终态留档").contains("理由必填");
        assertThat(reject.path("description").asText(""))
                .contains("KNW_010").contains("2010")
                .contains("不前置拦截")
                .contains("拒绝即终态")
                .contains("重提只能靠未来会话产生新草稿")
                .contains("KNW_009").contains("2009")
                .contains("KNW_008").contains("2008")
                .contains("KNW_006").contains("2006")
                .contains("body 仅 reason")
                .contains("终态详情");

        // 改标签：不占名额（aiplatform #642 起只调整类别——旧「占目标类别在途名额/满 409
        // KNW_012」说法与已注销码位不得回潮）＋同类别幂等 no-op＋不翻终态不动正文＋body 仅
        // kind＋回执＝详情（新类别直读）
        JsonNode relabel = paths.path("/api/admin/aiplatform/sediment-drafts/{id}/relabel").path("post");
        assertThat(relabel.isMissingNode()).as("api-docs 应含改标签端点").isFalse();
        assertThat(relabel.path("summary").asText(""))
                .contains("改标签").contains("不占名额");
        assertThat(relabel.path("description").asText(""))
                .contains("CASE/MODULE/RULE")
                .contains("KNW_011").contains("2011")
                .contains("幂等 no-op")
                .contains("不占名额")
                .doesNotContain("KNW_012")
                .doesNotContain("占目标类别在途名额")
                .contains("不翻终态、不动正文")
                .contains("body 仅 kind")
                .contains("新类别直读");

        // 队列行 schema：字段名与声明序＝provider swagger 的 BackofficeSedimentDraftSummaryResponse
        // 15 件精确相等（多一件少一件换序都红——来源回溯四件 runId 邻位）；在途序号 inflightSlot
        // 不在场；id TSID 十进制串（勿做数值假设）＋kind 三类中文对照＋status 三态自描述
        assertThat(schemas().path("AiplatformSedimentDraftSummaryResponse").path("properties").fieldNames())
                .toIterable()
                .containsExactly("id", "kind", "title", "summary", "slot", "projectId", "projectName", "runId",
                        "sourceProjectName", "sourceVersionNo", "sourceCommitHash", "sourceSentence",
                        "scanVerdict", "status", "statusName", "createdAt");
        assertThat(schemas().path("AiplatformSedimentDraftSummaryResponse").path("properties")
                .has("inflightSlot")).isFalse();
        JsonNode draftId = property("AiplatformSedimentDraftSummaryResponse", "id");
        assertThat(draftId.path("description").asText(""))
                .contains("TSID 十进制串")
                .contains("勿做数值假设")
                .contains("KNW_008");
        JsonNode kind = property("AiplatformSedimentDraftSummaryResponse", "kind");
        assertThat(kind.path("description").asText(""))
                .contains("CASE=需求案例")
                .contains("MODULE=功能模块")
                .contains("RULE=业务规则")
                .doesNotContain("在途名额");
        assertThat(exampleText(kind)).isEqualTo("CASE");
        // 槽位三把自描述（上游现行说法：refinement=候选经验提炼；已拆的 subagent 不得回潮）
        for (String schema : new String[] {"AiplatformSedimentDraftSummaryResponse",
                "AiplatformSedimentDraftDetailResponse"}) {
            JsonNode slot = property(schema, "slot");
            assertThat(slot.path("description").asText(""))
                    .as("%s.slot 描述", schema)
                    .contains("main=主智能体")
                    .contains("executor=run 执行体")
                    .contains("refinement=候选经验提炼")
                    .doesNotContain("subagent");
            assertThat(exampleText(slot)).as("%s.slot 示例", schema).isEqualTo("refinement");
        }
        // 来源回溯四件自描述（项目名快照/版本号/提交哈希/原句——存量行 null 如实）
        assertThat(property("AiplatformSedimentDraftSummaryResponse", "sourceProjectName")
                .path("description").asText(""))
                .contains("来源项目名快照")
                .contains("null");
        assertThat(property("AiplatformSedimentDraftSummaryResponse", "sourceVersionNo")
                .path("description").asText(""))
                .contains("来源用户面版本号")
                .contains("不臆造 0");
        assertThat(property("AiplatformSedimentDraftSummaryResponse", "sourceCommitHash")
                .path("description").asText(""))
                .contains("来源提交哈希");
        assertThat(property("AiplatformSedimentDraftSummaryResponse", "sourceSentence")
                .path("description").asText(""))
                .contains("来源用户原句");
        assertThat(property("AiplatformSedimentDraftSummaryResponse", "status")
                .path("description").asText(""))
                .contains("1=在途 2=已激活 3=已拒绝")
                .contains("队列缺省含终态行");

        // 详情 schema：字段名与声明序＝provider swagger 的 BackofficeSedimentDraftDetailResponse
        // 22 件精确相等（队列行同形 15 件＋正文/载荷/findings/终态留痕四件）
        assertThat(schemas().path("AiplatformSedimentDraftDetailResponse").path("properties").fieldNames())
                .toIterable()
                .containsExactly("id", "kind", "title", "summary", "slot", "projectId", "projectName", "runId",
                        "sourceProjectName", "sourceVersionNo", "sourceCommitHash", "sourceSentence",
                        "scanVerdict", "status", "statusName", "createdAt",
                        "content", "payload", "scanFindings",
                        "operatorId", "operatorName", "reviewedAt", "rejectReason");

        // 详情 schema 自描述：content 原样升格语义＋payload/findings untyped＋终态留痕四字段可空
        assertThat(property("AiplatformSedimentDraftDetailResponse", "content")
                .path("description").asText(""))
                .contains("原样入库")
                .contains("审核者不改稿")
                .contains("所见即入库内容");
        assertThat(property("AiplatformSedimentDraftDetailResponse", "payload")
                .path("description").asText(""))
                .contains("一期恒空面")
                .contains("untyped");
        assertThat(property("AiplatformSedimentDraftDetailResponse", "scanFindings")
                .path("description").asText(""))
                .contains("空列表＝无发现")
                .contains("untyped");
        assertThat(property("AiplatformSedimentDraftDetailResponse", "operatorId")
                .path("description").asText(""))
                .contains("在途为 null")
                .contains("三键审结后回填");
        assertThat(property("AiplatformSedimentDraftDetailResponse", "rejectReason")
                .path("description").asText(""))
                .contains("已拒绝态携带");

        // 三键命令 schema 自描述：拒绝理由终态留档＋空白 KNW_010（provider 裁决不前置拦截）、
        // 改标签类别三类对照＋非法 KNW_011
        JsonNode reason = property("AiplatformSedimentDraftRejectCommand", "reason");
        assertThat(reason.path("description").asText(""))
                .contains("终态留档")
                .contains("KNW_010")
                .contains("不前置拦截");
        assertThat(exampleText(reason)).isNotBlank();
        JsonNode relabelKind = property("AiplatformSedimentDraftRelabelCommand", "kind");
        assertThat(relabelKind.path("description").asText(""))
                .contains("CASE=需求案例")
                .contains("同类别幂等 no-op")
                .contains("KNW_011");
        assertThat(exampleText(relabelKind)).isEqualTo("MODULE");
    }

    @Test
    @DisplayName("swagger 契约：订单交付物类型字段对 @Operation 自描述（#96，类型语义 + 冻结口径在场；#140 取件端点退役后描述不再指向 design-package；#143 取值集收窄为系统单值）")
    void given_orderDesignSurfaces_when_readOperations_then_descriptionsSelfDescribed() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 清单：交付物类型字段对在场（类型列）＋取值集收窄为系统单值＋取件走源码包＋无类型筛选维度
        // （裁决已备案）；#140：设计资产包取件端点随设计线退役（aiplatform #611）——描述不得再指向
        // design-package；清单行不带版本引用（confirmedVersionNo 只在详情与写回执上——schema 层
        // 由字段清单精确相等钉死，见 confirmedVersionNo 全链用例）
        JsonNode list = paths.path("/api/admin/aiplatform/orders").path("get");
        assertThat(list.isMissingNode()).as("api-docs 应含订单清单端点").isFalse();
        assertThat(list.path("description").asText(""))
                .contains("交付物类型字段对")
                .contains("deliverableType/deliverableTypeName")
                .contains("系统单值")
                .contains("2=系统")
                .contains("source-package")
                .doesNotContain("design-package")
                .doesNotContain("1=设计")
                .doesNotContain("系统＋设计")
                .contains("无类型筛选维度")
                .contains("清单行不带版本引用");

        // 详情：基本信息类型 tag 数据面——同款系统单值口径
        JsonNode detail = paths.path("/api/admin/aiplatform/orders/{id}").path("get");
        assertThat(detail.isMissingNode()).as("api-docs 应含订单详情端点").isFalse();
        assertThat(detail.path("description").asText(""))
                .contains("交付物类型")
                .contains("deliverableType/deliverableTypeName")
                .contains("系统单值")
                .contains("2=系统")
                .doesNotContain("design-package")
                .doesNotContain("1=设计")
                .doesNotContain("系统＋设计");

        // 交付物类型 schema 自描述（三个订单出口面同款）：类型语义＋冻结口径＋系统单值
        // （#611 收窄——设计线退役后交付物只剩系统一种，存量 1/3 行已收敛为 2）；旧三值口径不在场
        for (String schema : List.of("AiplatformOrderSummaryResponse",
                "AiplatformOrderDetailResponse", "AiplatformOrderResponse")) {
            JsonNode type = property(schema, "deliverableType");
            assertThat(type.path("description").asText(""))
                    .as("%s.deliverableType 应写明类型语义、冻结口径与系统单值", schema)
                    .contains("下单冻结")
                    .contains("系统单值")
                    .contains("2=系统")
                    .doesNotContain("1=设计")
                    .doesNotContain("系统＋设计")
                    .doesNotContain("design-package");
            assertThat(exampleText(type)).as("%s.deliverableType 示例对齐 provider swagger", schema).isEqualTo("2");
        }
        // 清单/详情两承载面另写明取件走源码包（写回执面不写——回执无取件语义）
        assertThat(property("AiplatformOrderSummaryResponse", "deliverableType")
                .path("description").asText(""))
                .contains("source-package");
        assertThat(property("AiplatformOrderDetailResponse", "deliverableType")
                .path("description").asText(""))
                .contains("source-package");
    }

    @Test
    @DisplayName("swagger 契约：订单域 A5 语义重对位＋scope 端点自描述（#108，四态/ORD_047/唯一归档口/工作副本/双版本引用）")
    void given_orderRealignmentAndScope_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 清单/详情：四态语义重对位（provider #335/#338——3=已支付即开工条件满足〔双门禁〕、
        // 4=已归档即后台人工终局〔归档触发只剩 retry-archive〕）
        for (String path : List.of("/api/admin/aiplatform/orders",
                "/api/admin/aiplatform/orders/{id}")) {
            JsonNode op = paths.path(path).path("get");
            assertThat(op.isMissingNode()).as("api-docs 应含订单端点 %s", path).isFalse();
            assertThat(op.path("description").asText(""))
                    .as("%s 应写明新四态语义", path)
                    .contains("3=已支付即开工条件满足")
                    .contains("4=已归档即后台人工终局");
        }

        // quote：人工落定报价/改价（报价确认是人工决定——后台运营语义正身）
        JsonNode quote = paths.path("/api/admin/aiplatform/orders/{id}/quote").path("post");
        assertThat(quote.path("description").asText(""))
                .contains("人工落定");

        // scope 端点（#108 新增）：三段整组替换＋工作副本语义＋守卫数字码＋独立写码
        JsonNode scope = paths.path("/api/admin/aiplatform/orders/{id}/scope").path("post");
        assertThat(scope.isMissingNode()).as("api-docs 应含范围录入端点（#108）").isFalse();
        assertThat(scope.path("summary").asText(""))
                .contains("范围文本")
                .contains("整组替换");
        assertThat(scope.path("description").asText(""))
                .contains("工作副本")
                .contains("合同冻结集")
                .contains("需更新")
                .contains("操作者不落痕")
                .contains("order:write")
                .contains("ORD_029").contains("5029")
                .contains("ORD_030").contains("5030")
                .contains("ORD_033").contains("5033");

        // cancel：取消门收窄两腿（ORD_005 非未支付既有＋ORD_047 签署完成后关门——需求变化走对话区）
        JsonNode cancel = paths.path("/api/admin/aiplatform/orders/{id}/cancel").path("post");
        assertThat(cancel.path("description").asText(""))
                .contains("取消门收窄")
                .contains("ORD_047").contains("5047")
                .contains("对话区");

        // retry-archive：唯一归档触发口（归档不再自动——后台人工终局动作）
        JsonNode retryArchive = paths.path("/api/admin/aiplatform/orders/{id}/retry-archive").path("post");
        assertThat(retryArchive.path("description").asText(""))
                .contains("唯一归档触发口");

        // 版本引用三肢 schema 自描述（回执面 OrderResponse ＋详情面；清单 Summary 不带——#660 第 2 节④）：
        // confirmedVersionNo＝下单冻结的已确认用户面版本号（#629 旧两套版本引用收敛为一个，null＝遗留单）；
        // prdVersionNo/demoVersionNo 留作遗留单读值（#629 起新单不写）
        for (String schema : List.of("AiplatformOrderResponse", "AiplatformOrderDetailResponse")) {
            JsonNode confirmed = property(schema, "confirmedVersionNo");
            assertThat(confirmed.path("description").asText(""))
                    .as("%s.confirmedVersionNo 应写明已确认用户面版本号与遗留单 null", schema)
                    .contains("已确认用户面版本号")
                    .contains("null＝遗留单");
            assertThat(exampleText(confirmed)).as("%s.confirmedVersionNo 示例", schema).isEqualTo("4");
            for (String field : List.of("prdVersionNo", "demoVersionNo")) {
                JsonNode prop = property(schema, field);
                assertThat(prop.path("description").asText(""))
                        .as("%s.%s 应写明新单不写、遗留单照读", schema, field)
                        .contains("新单不写")
                        .contains("遗留单 null");
                assertThat(exampleText(prop)).as("%s.%s 示例", schema, field)
                        .isEqualTo("prdVersionNo".equals(field) ? "3" : "2");
            }
        }
        assertThat(schemas().path("AiplatformOrderSummaryResponse").path("properties").has("confirmedVersionNo"))
                .as("清单行不带 confirmedVersionNo（#660 第 2 节④：勿加）")
                .isFalse();
        // scope 三段 schema（回执面＋详情面同款：工作副本现值语义＋未录入 null）
        for (String schema : List.of("AiplatformOrderResponse", "AiplatformOrderDetailResponse")) {
            for (String field : List.of("scopeDeliverables", "scopeAcceptance", "scopeTimeline")) {
                JsonNode prop = property(schema, field);
                assertThat(prop.isMissingNode())
                        .as("%s.%s 缺字段（契约漂移）", schema, field)
                        .isFalse();
                assertThat(prop.path("description").asText(""))
                        .as("%s.%s 应写明工作副本现值语义", schema, field)
                        .contains("工作副本")
                        .contains("未录入 null");
            }
        }
    }

    @Test
    @DisplayName("swagger 契约：confirmedVersionNo 全链——订单详情＋四写回执／合同详情＋七写回执 @Operation 在场，读面 schema 字段名与声明序逐字对齐 provider swagger（#143 对接 aiplatform #660 第 2 节④⑤与合并项）")
    void given_confirmedVersionNoEndpoints_when_readOperationsAndSchemas_then_fullChainSelfDescribed() throws Exception {
        JsonNode paths = apiDocs().path("paths");
        JsonNode schemas = schemas();

        // 订单：详情＋四写口（报价/范围录入/运营取消/重试归档）回执共用同一响应记录——五处描述均在场
        assertThat(paths.path("/api/admin/aiplatform/orders/{id}").path("get")
                .path("description").asText(""))
                .contains("confirmedVersionNo");
        for (String action : List.of("quote", "scope", "cancel", "retry-archive")) {
            JsonNode op = paths.path("/api/admin/aiplatform/orders/{id}/" + action).path("post");
            assertThat(op.isMissingNode()).as("api-docs 应含订单写端点 %s", action).isFalse();
            assertThat(op.path("description").asText(""))
                    .as("订单写端点 %s 的回执说明应写明 confirmedVersionNo", action)
                    .contains("confirmedVersionNo");
        }

        // 合同：详情＋七写口（创建重建/推进/失败/撤回/作废/签署标记/草稿重录）回执共用同一响应记录
        assertThat(paths.path("/api/admin/aiplatform/contracts/{id}").path("get")
                .path("description").asText(""))
                .contains("confirmedVersionNo");
        for (String path : List.of("/api/admin/aiplatform/contracts/orders/{orderId}",
                "/api/admin/aiplatform/contracts/{id}/advance",
                "/api/admin/aiplatform/contracts/{id}/fail",
                "/api/admin/aiplatform/contracts/{id}/withdraw",
                "/api/admin/aiplatform/contracts/{id}/void",
                "/api/admin/aiplatform/contracts/{id}/sign",
                "/api/admin/aiplatform/contracts/{id}/record")) {
            JsonNode op = paths.path(path).path("post");
            assertThat(op.isMissingNode()).as("api-docs 应含合同写端点 %s", path).isFalse();
            assertThat(op.path("description").asText(""))
                    .as("合同写端点 %s 的回执说明应写明 confirmedVersionNo", path)
                    .contains("confirmedVersionNo");
        }

        // 读面 schema 字段名与声明序＝provider swagger（多一件少一件换序都红）：
        // BackofficeOrderDetailResponse 30 件（confirmedVersionNo 紧随 demoVersionNo）
        assertThat(schemas.path("AiplatformOrderDetailResponse").path("properties").fieldNames()).toIterable()
                .containsExactly("id", "projectId", "projectName",
                        "ownerAccountId", "ownerKind", "ownerKindName", "ownerDisplayName",
                        "status", "statusName", "deliverableType", "deliverableTypeName",
                        "prdVersionNo", "demoVersionNo", "confirmedVersionNo",
                        "amount", "currency", "note",
                        "scopeDeliverables", "scopeAcceptance", "scopeTimeline",
                        "priceEntries", "prdSnapshot",
                        "createdAt", "quotedAt", "paidAt", "archivedAt",
                        "archiveOperatorId", "archiveOperatorName",
                        "cancelledAt", "cancelReason", "cancelOperatorId", "cancelOperatorName");
        // OrderResponse 21 件（四写回执共用）
        assertThat(schemas.path("AiplatformOrderResponse").path("properties").fieldNames()).toIterable()
                .containsExactly("id", "projectId", "status", "statusName",
                        "deliverableType", "deliverableTypeName",
                        "prdVersionNo", "demoVersionNo", "confirmedVersionNo",
                        "amount", "currency", "note",
                        "scopeDeliverables", "scopeAcceptance", "scopeTimeline",
                        "quotedAt", "priceEntries",
                        "createdAt", "cancelledAt", "paidAt", "archivedAt");
        // BackofficeOrderSummaryResponse 13 件——清单行不带版本引用三肢
        assertThat(schemas.path("AiplatformOrderSummaryResponse").path("properties").fieldNames()).toIterable()
                .containsExactly("id", "projectId", "projectName",
                        "ownerAccountId", "ownerKind", "ownerKindName", "ownerDisplayName",
                        "status", "statusName", "deliverableType", "deliverableTypeName",
                        "amount", "currency", "createdAt", "quotedAt");
        // ContractResponse 24 件（详情 contract 段与七写回执共用；confirmedVersionNo 紧随 demoVersionNo）
        assertThat(schemas.path("AiplatformContractResponse").path("properties").fieldNames()).toIterable()
                .containsExactly("id", "contractNo", "orderId", "status", "statusName", "version", "needsUpdate",
                        "partyA", "partyB", "projectScope", "paymentPlan",
                        "scopeDeliverables", "scopeAcceptance", "scopeTimeline",
                        "amount", "currency",
                        "prdVersionNo", "demoVersionNo", "confirmedVersionNo",
                        "partyASigned", "partyASignedAt", "partyBSigned", "partyBSignedAt", "createdAt");

        // 合同面 confirmedVersionNo 自描述：新合同冻结单个已确认用户面版本号、遗留合同 null；
        // 双版本引用留作遗留合同读值（新合同 null）
        for (String schema : List.of("AiplatformContractResponse")) {
            JsonNode confirmed = property(schema, "confirmedVersionNo");
            assertThat(confirmed.path("description").asText(""))
                    .contains("已确认用户面版本号")
                    .contains("遗留合同 null");
            assertThat(exampleText(confirmed)).isEqualTo("4");
            for (String field : List.of("prdVersionNo", "demoVersionNo")) {
                JsonNode prop = property(schema, field);
                assertThat(prop.path("description").asText(""))
                        .as("%s.%s 应写明新合同 null、历史合同照读", schema, field)
                        .contains("新合同 null")
                        .contains("历史合同照读");
            }
        }
    }

    @Test
    @DisplayName("swagger 契约：项目版本列表三件（versionNo/current/confirmed）＋详情 closing 恒 null 自描述（#143 对接 aiplatform #660 第 2 节⑥与第 6 节说明更正点）")
    void given_versionEndpoints_when_readSchemasAndOperations_then_markersAndClosingSelfDescribed() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 版本列表：三件语义逐项在场——每轮生成探活通过自动记版／序列首条＝最新交付／
        // 项目确认指针所指已用于签约／旧回滚版本 versionNo 为空
        JsonNode list = paths.path("/api/admin/aiplatform/projects/{id}/versions").path("get");
        assertThat(list.isMissingNode()).as("api-docs 应含版本列表端点").isFalse();
        assertThat(list.path("description").asText(""))
                .contains("versionNo")
                .contains("current")
                .contains("confirmed")
                .contains("探活通过")
                .contains("最新交付")
                .contains("已用于签约")
                .contains("confirmedVersionNo")
                .contains("旧回滚版本")
                .contains("versionNo 为空");

        // 版本详情：形态不变——closing 恒为 null（收尾卡内容看对话史 kind=5 条目）、runId＝成版 run 标识
        JsonNode detail = paths.path("/api/admin/aiplatform/projects/{id}/versions/{ref}").path("get");
        assertThat(detail.isMissingNode()).as("api-docs 应含版本详情端点").isFalse();
        assertThat(detail.path("description").asText(""))
                .contains("closing 恒为 null")
                .contains("kind=5")
                .contains("成版 run 标识");
        assertThat(detail.path("summary").asText(""))
                .as("版本详情 summary 不得再写「锚定收尾卡」——版本与收尾卡的联接已退役")
                .doesNotContain("锚定收尾卡");

        // 版本列表行 schema：字段名与声明序＝provider swagger 的 VersionResponse 8 件
        // （subject 后插 versionNo、尾部追加 current/confirmed）；三件自描述
        assertThat(schemas().path("AiplatformVersionResponse").path("properties").fieldNames()).toIterable()
                .containsExactly("commitHash", "subject", "versionNo", "runId", "rollbackFrom",
                        "committedAt", "current", "confirmed");
        JsonNode versionNo = property("AiplatformVersionResponse", "versionNo");
        assertThat(versionNo.path("format").asText("")).isEqualTo("int32");
        assertThat(versionNo.path("description").asText(""))
                .contains("版本号")
                .contains("旧回滚版本");
        assertThat(property("AiplatformVersionResponse", "current").path("type").asText(""))
                .isEqualTo("boolean");
        assertThat(property("AiplatformVersionResponse", "current").path("description").asText(""))
                .contains("序列首条")
                .contains("最新交付");
        assertThat(property("AiplatformVersionResponse", "confirmed").path("type").asText(""))
                .isEqualTo("boolean");
        assertThat(property("AiplatformVersionResponse", "confirmed").path("description").asText(""))
                .contains("已用于签约");

        // 版本详情 schema：形态不变 6 件；closing 自描述恒 null
        assertThat(schemas().path("AiplatformVersionDetailResponse").path("properties").fieldNames()).toIterable()
                .containsExactly("commitHash", "subject", "runId", "rollbackFrom", "committedAt", "closing");
        assertThat(property("AiplatformVersionDetailResponse", "closing").path("description").asText(""))
                .contains("恒为 null")
                .contains("kind=5");
    }

    @Test
    @DisplayName("swagger 契约：成本总览与项目成本行 byBucket 切片桶自描述（#143 对接 aiplatform #660 第 2 节⑩——1=获客成本 2=用户费用、按用量产生、没用量的桶不出现）")
    void given_costBucketSurfaces_when_readSchemasAndOperations_then_byBucketSelfDescribed() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 总览：切片桶语义在场——两桶取值、翻转前后的分桶口径、没用量的桶不出现、不伪装 0
        JsonNode overview = paths.path("/api/admin/aiplatform/costs/overview").path("get");
        assertThat(overview.isMissingNode()).as("api-docs 应含成本总览端点").isFalse();
        assertThat(overview.path("description").asText(""))
                .contains("byBucket")
                .contains("1=获客成本")
                .contains("2=用户费用")
                .contains("付费状态翻转")
                .contains("没用量的桶不出现")
                .contains("不伪装 0");

        // 项目成本清单：行内切片桶同口径——未翻转项目全量获客成本桶、该桶 cost 与行 cost 同源相等
        JsonNode projects = paths.path("/api/admin/aiplatform/costs/projects").path("get");
        assertThat(projects.isMissingNode()).as("api-docs 应含项目成本清单端点").isFalse();
        assertThat(projects.path("description").asText(""))
                .contains("byBucket")
                .contains("1=获客成本")
                .contains("2=用户费用")
                .contains("没用量的桶不出现");

        // 总览 schema：字段名与声明序＝provider swagger 的 BackofficeCostOverviewResponse 9 件
        // （byBillingItem 居 byAgentKind 与 byModelCost 之间、byBucket 居尾）；项目成本行 schema：
        // BackofficeProjectCostResponse 5 件（byBucket 居尾）
        assertPropertyOrder("AiplatformCostOverviewResponse",
                "from", "to", "total", "cost", "byModel", "byAgentKind",
                "byBillingItem", "byModelCost", "byBucket");
        assertPropertyOrder("AiplatformProjectCostResponse",
                "projectId", "projectName", "total", "cost", "allUnpriced", "byBucket");

        // 桶项 schema：与 provider 的 BucketCost 同名同形 4 件（bucket/bucketName/tokens/cost）；
        // 桶码自描述、五档用量引用总览同款 TokenUsage、桶成本币种分桶且无价分量为空对象
        assertThat(schemas().path("BucketCost").path("properties").fieldNames()).toIterable()
                .containsExactly("bucket", "bucketName", "tokens", "cost");
        JsonNode bucket = property("BucketCost", "bucket");
        assertThat(bucket.path("format").asText("")).isEqualTo("int32");
        assertThat(bucket.path("description").asText(""))
                .contains("1=获客成本")
                .contains("2=用户费用");
        assertThat(exampleText(bucket)).isEqualTo("1");
        assertThat(property("BucketCost", "tokens").path("$ref").asText(""))
                .isEqualTo("#/components/schemas/AiplatformTokenUsageResponse");
        assertThat(property("BucketCost", "cost").path("description").asText(""))
                .contains("ISO 4217")
                .contains("不伪装 0");

        // 两承载面的 byBucket 自描述：桶取值两值＋用量驱动
        for (String schema : List.of("AiplatformCostOverviewResponse", "AiplatformProjectCostResponse")) {
            assertThat(property(schema, "byBucket").path("description").asText(""))
                    .as("%s.byBucket 应写明切片桶取值与用量驱动口径", schema)
                    .contains("1=获客成本")
                    .contains("2=用户费用")
                    .contains("没用量的桶不出现");
        }
    }

    @Test
    @DisplayName("swagger 契约：成本观测计费项聚合与 unpriced 新形（#153 镜像 aiplatform #710）——byBillingItem 五件＋UnpricedTier 八件逐字对齐 provider")
    void given_costBillingItemSurfaces_when_readSchemas_then_fieldsAndTypesMirrorProvider() throws Exception {
        // BillingItemUsage（总览/项目下钻共用）：五件 billingItem/billingItemName/meteringUnit/quantity/cost
        assertPropertyOrder("BillingItemUsage",
                "billingItem", "billingItemName", "meteringUnit", "quantity", "cost");
        assertPropertyType("BillingItemUsage", "billingItem", "integer", "int32");
        assertPropertyType("BillingItemUsage", "billingItemName", "string", "");
        assertPropertyType("BillingItemUsage", "meteringUnit", "string", "");
        assertPropertyType("BillingItemUsage", "quantity", "integer", "int64");
        assertPropertyType("BillingItemUsage", "cost", "object", "");
        assertThat(property("BillingItemUsage", "quantity").path("description").asText(""))
                .contains("只同项内合计");
        assertThat(property("BillingItemUsage", "cost").path("description").asText(""))
                .contains("缺价项为空对象")
                .contains("不伪装 0");
        assertThat(exampleText(property("BillingItemUsage", "cost"))).isNotBlank();

        // UnpricedTier（全局警示/项目下钻同形）：八件 provider/model/billingItem/billingItemName/
        // meteringUnit/band/bandName/quantity（quantity 替旧 tokens）
        assertPropertyOrder("UnpricedTier",
                "provider", "model", "billingItem", "billingItemName", "meteringUnit",
                "band", "bandName", "quantity");
        assertPropertyType("UnpricedTier", "billingItem", "integer", "int32");
        assertPropertyType("UnpricedTier", "meteringUnit", "string", "");
        assertPropertyType("UnpricedTier", "band", "integer", "int32");
        assertPropertyType("UnpricedTier", "quantity", "integer", "int64");
        assertThat(schemas().path("UnpricedTier").path("properties").has("tokens"))
                .as("UnpricedTier 旧 tokens 字段已随计费项改造移除").isFalse();
        assertThat(schemas().path("UnpricedTier").path("properties").has("tokenKind")).isFalse();

        // 项目下钻 schema：9 件（byBillingItem 居尾、unpriced 复用 UnpricedTier）
        assertPropertyOrder("AiplatformProjectCostDetailResponse",
                "projectId", "from", "to", "total", "cost", "unpriced",
                "byModel", "byAgentKind", "byBillingItem");
        assertThat(property("AiplatformProjectCostDetailResponse", "byBillingItem")
                .path("description").asText(""))
                .contains("缺价项 cost 为空对象不伪装 0");
        assertThat(property("AiplatformCostOverviewResponse", "byBillingItem")
                .path("description").asText(""))
                .contains("缺价项 cost 为空对象不伪装 0");
        assertThat(property("AiplatformUnpricedUsageResponse", "items")
                .path("items").path("$ref").asText())
                .endsWith("/UnpricedTier");
    }

    @Test
    @DisplayName("swagger 契约：成本域 token 对账口径句在场（#108——失败/重试/并行切片全量计入项目账）")
    void given_costEndpoints_when_readDescriptions_then_reconciliationBasisPresent() throws Exception {
        JsonNode paths = apiDocs().path("paths");
        // 三个成本总量承载面（全局总览/项目清单/单项目下钻）均写明对账口径
        for (String path : List.of("/api/admin/aiplatform/costs/overview",
                "/api/admin/aiplatform/costs/projects",
                "/api/admin/aiplatform/costs/projects/{projectId}")) {
            JsonNode op = paths.path(path).path("get");
            assertThat(op.isMissingNode()).as("api-docs 应含成本端点 %s", path).isFalse();
            assertThat(op.path("description").asText(""))
                    .as("%s 应写明 token 对账口径（失败/重试/并行切片全量计入项目账）", path)
                    .contains("对账口径")
                    .contains("失败")
                    .contains("重试")
                    .contains("并行切片")
                    .contains("全量计入项目账");
        }
    }

    @Test
    @DisplayName("swagger 契约：合同域三端点 @Operation 描述镜像 provider（#104，六态/冻结面/重建语义/ORD_020/021/024/025/026 数字码在场）")
    void given_contractEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 清单：六态枚举＋四维检索＋排序定死
        JsonNode list = paths.path("/api/admin/aiplatform/contracts").path("get");
        assertThat(list.isMissingNode()).as("api-docs 应含合同清单端点").isFalse();
        assertThat(list.path("description").asText(""))
                .contains("新合同在前")
                .contains("1=准备中 2=待核对与签署 3=签署进行中 4=签署完成 5=签署失败或过期 6=已撤回或作废")
                .contains("status=2,4")
                .contains("createdFrom/createdTo")
                .contains("orderId")
                .contains("contractNo")
                .contains("SG-")
                .contains("排序服务端定死不开放");

        // 详情：三段承接全量面（需更新派生标志/范围快照冻结面/PRD 全文冗余拷贝/动作时间线）
        JsonNode detail = paths.path("/api/admin/aiplatform/contracts/{id}").path("get");
        assertThat(detail.isMissingNode()).as("api-docs 应含合同详情端点").isFalse();
        assertThat(detail.path("summary").asText(""))
                .contains("承接全量面")
                .contains("动作时间线");
        assertThat(detail.path("description").asText(""))
                .contains("「需更新」")
                .contains("范围快照冻结面")
                .contains("PRD 确认版全文冗余拷贝")
                .contains("append-only 全量")
                .contains("签署标记不自动迁移状态")
                .contains("1=推进 2=撤回 3=作废 4=签署标记 5=草稿重录 6=失败或过期")
                .contains("操作者必填")
                .contains("ORD_020").contains("5020");

        // 创建重建：重建语义＋共用创建正本＋无请求体＋前置门数字码
        JsonNode create = paths.path("/api/admin/aiplatform/contracts/orders/{orderId}").path("post");
        assertThat(create.isMissingNode()).as("api-docs 应含合同创建重建端点").isFalse();
        assertThat(create.path("summary").asText(""))
                .contains("创建/重建合同")
                .contains("确认范围冻结集取现值");
        assertThat(create.path("description").asText(""))
                .contains("撤回/作废后的重建口")
                .contains("新号新合同")
                .contains("共用同一创建正本")
                .contains("无请求体")
                .contains("前置门全在 provider")
                .contains("ORD_001").contains("5001")
                .contains("ORD_021").contains("5021")
                .contains("ORD_024").contains("5024")
                .contains("ORD_025").contains("5025")
                .contains("ORD_026").contains("5026");

        // 六态 schema 自描述（清单行与全字段面）：六态语义＋终态不删/重建口径
        for (String schema : List.of("AiplatformContractSummaryResponse", "AiplatformContractResponse")) {
            JsonNode status = property(schema, "status");
            assertThat(status.path("description").asText(""))
                    .as("%s.status 应写明六态语义", schema)
                    .contains("1=准备中 2=待核对与签署 3=签署进行中 4=签署完成 5=签署失败或过期 6=已撤回或作废")
                    .contains("已撤回或作废");
            assertThat(exampleText(status)).as("%s.status 应附示例", schema).isNotBlank();
        }
        // 全字段面专属：needsUpdate 派生口径（重录清零/非草稿恒 false）＋留痕行动作六值
        assertThat(property("AiplatformContractResponse", "needsUpdate")
                .path("description").asText(""))
                .contains("待后台重录重新冻结并清零")
                .contains("非草稿态恒 false");
        JsonNode action = property("AiplatformContractTransitionResponse", "action");
        assertThat(action.path("description").asText(""))
                .contains("1=推进 2=撤回 3=作废 4=签署标记 5=草稿重录 6=失败或过期")
                .contains("fromStatus = toStatus");
        assertThat(exampleText(action)).isNotBlank();
    }

    @Test
    @DisplayName("swagger 契约：合同六态推进写口 @Operation 描述镜像 provider（#105，推进语义/守卫/ORD_022/027/028/031/032 数字码在场）")
    void given_contractAdvanceEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // advance：线性单步推进＋末边双方均签守卫＋开工判定触发＋依据必填＋错误族数字码
        JsonNode advance = paths.path("/api/admin/aiplatform/contracts/{id}/advance").path("post");
        assertThat(advance.isMissingNode()).as("api-docs 应含合同推进端点").isFalse();
        assertThat(advance.path("summary").asText(""))
                .contains("推进合同").contains("线性单步");
        assertThat(advance.path("description").asText(""))
                .contains("末边 3→4 须双方签署位均已落签")
                .contains("开工判定")
                .contains("advance 不动版本")
                .contains("ORD_020").contains("5020")
                .contains("ORD_021").contains("5021")
                .contains("ORD_027").contains("5027")
                .contains("ORD_022").contains("5022")
                .contains("ORD_023").contains("5023");

        // fail：旁落「签署失败或过期」终态＋可达态限定
        JsonNode fail = paths.path("/api/admin/aiplatform/contracts/{id}/fail").path("post");
        assertThat(fail.isMissingNode()).as("api-docs 应含合同失败或过期端点").isFalse();
        assertThat(fail.path("summary").asText(""))
                .contains("旁落").contains("签署失败或过期");
        assertThat(fail.path("description").asText(""))
                .contains("待核对与签署/签署进行中")
                .contains("已落签署位如实定格保留")
                .contains("ORD_021").contains("5021");

        // withdraw：任何非终态可达＋重建指向
        JsonNode withdraw = paths.path("/api/admin/aiplatform/contracts/{id}/withdraw").path("post");
        assertThat(withdraw.isMissingNode()).as("api-docs 应含合同撤回端点").isFalse();
        assertThat(withdraw.path("summary").asText("")).contains("撤回合同");
        assertThat(withdraw.path("description").asText(""))
                .contains("任何非终态")
                .contains("换新号重建");

        // void：守卫与去向同撤回＋留痕 action 分立可审计
        JsonNode voidContract = paths.path("/api/admin/aiplatform/contracts/{id}/void").path("post");
        assertThat(voidContract.isMissingNode()).as("api-docs 应含合同作废端点").isFalse();
        assertThat(voidContract.path("summary").asText("")).contains("作废合同");
        assertThat(voidContract.path("description").asText(""))
                .contains("同撤回")
                .contains("2=撤回 3=作废");

        // sign：落一方签署位＋不自动迁移＋party 两值＋幂等拒 ORD_028
        JsonNode sign = paths.path("/api/admin/aiplatform/contracts/{id}/sign").path("post");
        assertThat(sign.isMissingNode()).as("api-docs 应含合同签署标记端点").isFalse();
        assertThat(sign.path("summary").asText("")).contains("签署标记").contains("落一方签署位");
        assertThat(sign.path("description").asText(""))
                .contains("不自动迁移状态")
                .contains("签署进行中")
                .contains("1=甲方").contains("2=乙方")
                .contains("ORD_028").contains("5028")
                .contains("ORD_027");

        // record：同号重录＋版本 +1＋需更新清零＋窗口/超长守卫＋前置门
        JsonNode record = paths.path("/api/admin/aiplatform/contracts/{id}/record").path("post");
        assertThat(record.isMissingNode()).as("api-docs 应含合同草稿重录端点").isFalse();
        assertThat(record.path("summary").asText(""))
                .contains("草稿重录").contains("同号重新冻结").contains("版本递增");
        assertThat(record.path("description").asText(""))
                .contains("「需更新」处置正路")
                .contains("同号重录")
                .contains("版本 +1")
                .contains("「需更新」清零")
                .contains("ORD_031").contains("5031")
                .contains("ORD_032").contains("5032")
                .contains("ORD_025").contains("ORD_026");

        // 命令 schema 自描述：party 两值 Integer code 直通（非法值归 provider 400）＋
        // basis 依据必填语义＋record 四预览字段可空整组录入
        JsonNode party = property("AiplatformContractSignCommand", "party");
        assertThat(party.path("description").asText(""))
                .contains("1=甲方").contains("2=乙方")
                .contains("非法值由 provider 裁决");
        assertThat(exampleText(party)).isEqualTo("2");
        assertThat(property("AiplatformContractSignCommand", "basis")
                .path("description").asText(""))
                .contains("必填").contains("ORD_028");
        assertThat(property("AiplatformContractActionCommand", "basis")
                .path("description").asText(""))
                .contains("必填").contains("ORD_022");
        assertThat(property("AiplatformContractRecordCommand", "partyA")
                .path("description").asText(""))
                .contains("可空").contains("ORD_032").contains("整组录入");
        assertThat(property("AiplatformContractRecordCommand", "basis")
                .path("description").asText(""))
                .contains("版本 +1").contains("「需更新」清零");
    }

    @Test
    @DisplayName("swagger 契约：付款核验域五端点 @Operation 描述镜像 provider（#106，五态/全额判定/打回语义/重录窗口 + ORD_036~045 数字码在场）")
    void given_paymentEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 计划详情：核验承接全量面（五态枚举＋凭证追加保留＋留痕时间线＋历史计划行）
        JsonNode detail = paths.path("/api/admin/aiplatform/orders/{orderId}/payment-plan").path("get");
        assertThat(detail.isMissingNode()).as("api-docs 应含付款计划详情端点").isFalse();
        assertThat(detail.path("summary").asText(""))
                .contains("付款计划详情").contains("核验承接全量面");
        assertThat(detail.path("description").asText(""))
                .contains("1=待支付 2=支付处理中 3=支付失败或关闭 4=线下转账待核验 5=已到账")
                .contains("追加保留")
                .contains("append-only")
                .contains("历史计划行")
                .contains("开工门")
                .contains("渠道流水号")
                .contains("ORD_001").contains("5001")
                .contains("ORD_036").contains("5036");

        // 节点录入：整组替换＋开工门设定＋支付未开始为唯一重录窗口
        JsonNode nodes = paths.path("/api/admin/aiplatform/orders/{orderId}/payment-plan/nodes").path("post");
        assertThat(nodes.isMissingNode()).as("api-docs 应含付款节点录入端点").isFalse();
        assertThat(nodes.path("summary").asText(""))
                .contains("付款节点录入").contains("整组替换").contains("开工门");
        assertThat(nodes.path("description").asText(""))
                .contains("不收半组")
                .contains("录入序即展示序")
                .contains("开工款≠默认全款")
                .contains("重录唯一窗口")
                .contains("撤回重建")
                .contains("ORD_039").contains("5039")
                .contains("ORD_044").contains("5044");

        // 到账核验：全额判定＋不足留痕回待支付＋渠道流水号落值＋操作者必携
        JsonNode verify = paths.path("/api/admin/aiplatform/orders/{orderId}/payment-nodes/{nodeId}/verify").path("post");
        assertThat(verify.isMissingNode()).as("api-docs 应含到账核验录入端点").isFalse();
        assertThat(verify.path("summary").asText(""))
                .contains("到账核验录入").contains("全额判定");
        assertThat(verify.path("description").asText(""))
                .contains("累计核到账 ≥ 节点金额")
                .contains("不足留痕")
                .contains("待支付")
                .contains("累计已核到账不清零")
                .contains("渠道流水号")
                .contains("开工判定")
                .contains("ORD_038").contains("5038")
                .contains("ORD_041").contains("5041")
                .contains("ORD_043").contains("5043")
                .contains("ORD_045").contains("5045")
                .contains("ORD_037").contains("5037");

        // 打回：依据必填留痕＋回待支付不动累计
        JsonNode reject = paths.path("/api/admin/aiplatform/orders/{orderId}/payment-nodes/{nodeId}/reject").path("post");
        assertThat(reject.isMissingNode()).as("api-docs 应含付款打回端点").isFalse();
        assertThat(reject.path("summary").asText(""))
                .contains("打回").contains("依据必填留痕");
        assertThat(reject.path("description").asText(""))
                .contains("回单不清、对不上账")
                .contains("打回不动累计已核到账")
                .contains("ORD_042").contains("5042")
                .contains("ORD_038")
                .contains("可再传凭证");

        // 凭证内容：二进制直出无信封＋双 header 原值＋复用 payment:read
        JsonNode content = paths.path("/api/admin/aiplatform/payment-vouchers/{voucherId}/content").path("get");
        assertThat(content.isMissingNode()).as("api-docs 应含凭证内容二进制端点").isFalse();
        assertThat(content.path("summary").asText(""))
                .contains("凭证内容").contains("二进制直出").contains("无 ApiResponse 信封");
        assertThat(content.path("description").asText(""))
                .contains("看证")
                .contains("provider 原值透传")
                .contains("ORD_045").contains("5045")
                .contains("复用 payment:read");

        // 节点 schema 自描述：五态枚举＋v1 凭证路径（2/3 渠道真接后启用）＋开工门/渠道流水号/附言码
        JsonNode status = property("AiplatformPaymentNodeResponse", "status");
        assertThat(status.path("description").asText(""))
                .contains("1=待支付 2=支付处理中 3=支付失败或关闭 4=线下转账待核验 5=已到账")
                .contains("凭证核验路径")
                .contains("打回回待支付");
        assertThat(exampleText(status)).isEqualTo("4");
        assertThat(property("AiplatformPaymentNodeResponse", "kickoffGate")
                .path("description").asText(""))
                .contains("开工判定").contains("全部到账");
        assertThat(property("AiplatformPaymentNodeResponse", "channelRefNo")
                .path("description").asText(""))
                .contains("核验录入时落值");
        assertThat(property("AiplatformPaymentNodeResponse", "remarkCode")
                .path("description").asText(""))
                .contains("<合同号>-K<序>");

        // 留痕行 schema 自描述：动作两值（1=到账核验 2=打回——append-only 分类位）
        JsonNode action = property("AiplatformPaymentVerificationResponse", "action");
        assertThat(action.path("description").asText(""))
                .contains("1=到账核验 2=打回")
                .contains("append-only");
        assertThat(exampleText(action)).isEqualTo("1");

        // 三命令体 schema 自描述：节点规格三字段（整组替换/绝对额/开工门）＋actualAmount（全额判定
        // 语义）＋basis（打回审计正身，ORD_042 归 provider 不前置拦截）
        JsonNode nodeSpec = property("NodeSpec", "amount");
        assertThat(nodeSpec.path("description").asText(""))
                .contains("绝对额录入")
                .contains("ORD_039");
        assertThat(property("NodeSpec", "kickoffGate")
                .path("description").asText(""))
                .contains("开工款≠默认全款");
        assertThat(property("AiplatformPaymentVerifyCommand", "actualAmount")
                .path("description").asText(""))
                .contains("累计核到账 ≥ 节点金额")
                .contains("不足留痕")
                .contains("ORD_041");
        assertThat(property("AiplatformPaymentRejectCommand", "basis")
                .path("description").asText(""))
                .contains("审计正身")
                .contains("ORD_042");
    }

    @Test
    @DisplayName("swagger 契约：付款面读口（#168）——待核验付款节点清单描述自描述＋分页查询参数＋行 schema 声明序类型；付款计划详情顶层项目归属人六字段")
    void given_ticket168PaymentSurfaces_when_readOperationsAndSchemas_then_newContractMirrored() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 1) 待核验付款节点清单：GET-only、分页参数 page/size，payment:read 与计划详情/凭证内容共用
        String path = "/api/admin/aiplatform/payment-nodes/pending";
        assertThat(paths.path(path).fieldNames()).toIterable()
                .as("待核验付款节点清单路径的 HTTP 方法").containsExactly("get");
        JsonNode op = paths.path(path).path("get");
        assertThat(op.isMissingNode()).as("api-docs 应含待核验付款节点清单端点").isFalse();
        assertThat(op.path("summary").asText(""))
                .contains("待核验付款节点清单").contains("分页").contains("等待最久在前").contains("透传 aiplatform");
        assertThat(op.path("description").asText(""))
                .contains("跨订单").contains("线下转账待核验").contains("旧计划")
                .contains("submittedAt").contains("升序").contains("total")
                .contains("orderId").contains("projectId").contains("projectName")
                .contains("ownerAccountId").contains("ownerDisplayName")
                .contains("ownerKind").contains("1=账号 2=访客").contains("ownerKindName")
                .contains("contractNo").contains("nodeId").contains("nodeName")
                .contains("amount").contains("settledAmount").contains("remainingAmount")
                .contains("voucherCount")
                .contains("page 1 基").contains("size 缺省 20")
                .contains("400").contains("payment:read");
        Map<String, JsonNode> opParams = MapUtil.newHashMap();
        op.path("parameters").forEach(p -> opParams.put(p.path("name").asText(), p));
        assertThat(opParams).containsKeys("page", "size");
        assertThat(opParams.get("page").path("in").asText()).isEqualTo("query");
        assertThat(opParams.get("size").path("in").asText()).isEqualTo("query");
        assertThat(opParams.get("page").path("required").asBoolean(false)).isFalse();
        assertThat(opParams.get("size").path("required").asBoolean(false)).isFalse();

        // 行 schema：声明序与类型对齐平台 BackofficePendingPaymentNodeResponse
        assertPropertyOrder("AiplatformPendingPaymentNodeResponse",
                "orderId", "projectId", "projectName",
                "ownerAccountId", "ownerDisplayName", "ownerKind", "ownerKindName",
                "contractNo", "nodeId", "nodeName",
                "amount", "settledAmount", "remainingAmount", "voucherCount", "submittedAt");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "orderId", "string", "");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "projectId", "string", "");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "projectName", "string", "");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "ownerAccountId", "string", "");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "ownerDisplayName", "string", "");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "ownerKind", "integer", "int32");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "ownerKindName", "string", "");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "contractNo", "string", "");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "nodeId", "string", "");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "nodeName", "string", "");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "amount", "integer", "int64");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "settledAmount", "integer", "int64");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "remainingAmount", "integer", "int64");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "voucherCount", "integer", "int32");
        assertPropertyType("AiplatformPendingPaymentNodeResponse", "submittedAt", "string", "date-time");
        assertThat(property("AiplatformPendingPaymentNodeResponse", "ownerKind")
                .path("description").asText("")).contains("1=账号").contains("2=访客");
        assertThat(property("AiplatformPendingPaymentNodeResponse", "ownerDisplayName")
                .path("description").asText("")).contains("访客").contains("null");
        assertThat(property("AiplatformPendingPaymentNodeResponse", "ownerKindName")
                .path("description").asText("")).contains("账号").contains("访客");

        // 2) 付款计划详情顶层六字段：声明序与类型对齐平台 BackofficePaymentPlanDetailResponse
        JsonNode detail = paths.path("/api/admin/aiplatform/orders/{orderId}/payment-plan").path("get");
        assertThat(detail.path("description").asText(""))
                .contains("顶层带项目与归属人六字段")
                .contains("projectId").contains("projectName")
                .contains("ownerAccountId").contains("ownerDisplayName")
                .contains("ownerKind").contains("ownerKindName");
        assertPropertyOrder("AiplatformPaymentPlanDetailResponse",
                "projectId", "projectName", "ownerAccountId", "ownerDisplayName",
                "ownerKind", "ownerKindName", "plan", "trails", "history");
        assertPropertyType("AiplatformPaymentPlanDetailResponse", "projectId", "string", "");
        assertPropertyType("AiplatformPaymentPlanDetailResponse", "projectName", "string", "");
        assertPropertyType("AiplatformPaymentPlanDetailResponse", "ownerAccountId", "string", "");
        assertPropertyType("AiplatformPaymentPlanDetailResponse", "ownerDisplayName", "string", "");
        assertPropertyType("AiplatformPaymentPlanDetailResponse", "ownerKind", "integer", "int32");
        assertPropertyType("AiplatformPaymentPlanDetailResponse", "ownerKindName", "string", "");
        assertThat(property("AiplatformPaymentPlanDetailResponse", "ownerKind")
                .path("description").asText("")).contains("1=账号").contains("2=访客");
        assertThat(property("AiplatformPaymentPlanDetailResponse", "projectName")
                .path("description").asText("")).contains("缺档").contains("null");
    }

    @Test
    @DisplayName("swagger 契约：生产承接域四端点 @Operation 描述镜像 provider（#107，两态/系统触发建档/盖帽语义 + PRJ_001/055~059 数字码在场）")
    void given_productionEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 详情：承接全量面（两态枚举＋留痕时间线系统触发建档＋挂项目唯一约束）
        JsonNode detail = paths.path("/api/admin/aiplatform/projects/{projectId}/production-handoff").path("get");
        assertThat(detail.isMissingNode()).as("api-docs 应含生产承接详情端点").isFalse();
        assertThat(detail.path("summary").asText(""))
                .contains("生产承接详情").contains("承接全量面");
        assertThat(detail.path("description").asText(""))
                .contains("1=待安排生产 2=生产中")
                .contains("系统操作者")
                .contains("承接创建无人工口")
                .contains("挂项目只建一次")
                .contains("append-only")
                .contains("PRJ_055").contains("4055")
                .contains("PRJ_001").contains("4001");

        // 信息更新：整组替换 null 即清空＋状态不动留痕 from=to＋操作者必携
        JsonNode update =
                paths.path("/api/admin/aiplatform/projects/{projectId}/production-handoff/update").path("post");
        assertThat(update.isMissingNode()).as("api-docs 应含生产承接信息更新端点").isFalse();
        assertThat(update.path("summary").asText(""))
                .contains("信息整组更新").contains("null 即清空");
        assertThat(update.path("description").asText(""))
                .contains("整组替换")
                .contains("仅真实值显示")
                .contains("状态不动")
                .contains("from=to")
                .contains("PRJ_057").contains("4057")
                .contains("PRJ_058").contains("4058")
                .contains("PRJ_059").contains("4059");

        // 推进：两态唯一边＋生产中稳态再推进 409
        JsonNode advance =
                paths.path("/api/admin/aiplatform/projects/{projectId}/production-handoff/advance").path("post");
        assertThat(advance.isMissingNode()).as("api-docs 应含生产承接推进端点").isFalse();
        assertThat(advance.path("summary").asText(""))
                .contains("推进").contains("两态唯一边");
        assertThat(advance.path("description").asText(""))
                .contains("生产中是稳态")
                .contains("再推进 409 PRJ_056")
                .contains("4056")
                .contains("审计正身")
                .contains("PRJ_055")
                .contains("2=生产中");

        // 需用户补充：前台六态盖帽语义＋置位归后台人工判定＋provider 只落标志
        JsonNode supplement = paths
                .path("/api/admin/aiplatform/projects/{projectId}/production-handoff/needs-user-supplement")
                .path("post");
        assertThat(supplement.isMissingNode()).as("api-docs 应含需用户补充置位端点").isFalse();
        assertThat(supplement.path("summary").asText(""))
                .contains("置位/清零").contains("前台六态盖帽");
        assertThat(supplement.path("description").asText(""))
                .contains("需用户补充")
                .contains("对话区沟通")
                .contains("盖帽语义归后台人工判定")
                .contains("只落项目级标志")
                .contains("PRJ_001").contains("4001");

        // 承接 schema 自描述：两态枚举（单向推进无终态概念）
        JsonNode status = property("AiplatformProductionHandoffResponse", "status");
        assertThat(status.path("description").asText(""))
                .contains("1=待安排生产 2=生产中")
                .contains("无终态概念");
        assertThat(exampleText(status)).isEqualTo("1");

        // 留痕行 schema 自描述：动作三值（1=创建 2=推进 3=信息更新——创建行系统触发落）
        // （springdoc 平铺嵌套 record 命名 TransitionResponse——CostSummary 先例）
        JsonNode action = property("TransitionResponse", "action");
        assertThat(action.path("description").asText(""))
                .contains("1=创建 2=推进 3=信息更新")
                .contains("operatorId=system");
        assertThat(exampleText(action)).isEqualTo("1");

        // 三命令体 schema 自描述：更新五字段（null 即清空/人工措辞）＋basis（依据正身）＋required（盖帽布尔）
        assertThat(property("AiplatformProductionUpdateCommand", "estimatedStartAt")
                .path("description").asText(""))
                .contains("null 即清空")
                .contains("仅录入真实值才显示");
        assertThat(property("AiplatformProductionUpdateCommand", "progressNote")
                .path("description").asText(""))
                .contains("不上工程术语");
        assertThat(property("AiplatformProductionActionCommand", "basis")
                .path("description").asText(""))
                .contains("PRJ_057")
                .contains("PRJ_058");
        assertThat(property("AiplatformProductionSupplementCommand", "required")
                .path("description").asText(""))
                .contains("true＝置位")
                .contains("对话区沟通");
    }

    @Test
    @DisplayName("swagger 契约：供应商账号域七端点 @Operation 描述镜像 provider（#110／#142／#150，账号语义/vendor 归一供应商/掩码口径/缺省肢语义/换 key 不重启 + PRJ_065~077/087 数字码在场；对照结构配置键字段名；旧 /model-providers 路径不在场）")
    void given_providerAccountEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 清单：apiKey 一律掩码＋admin 忠实透传不二次处理＋换 key/换 baseUrl 不重启口径
        JsonNode list = paths.path("/api/admin/aiplatform/provider-accounts").path("get");
        assertThat(list.isMissingNode()).as("api-docs 应含供应商账号清单端点").isFalse();
        assertThat(list.path("summary").asText(""))
                .contains("账号清单读面").contains("apiKey 一律掩码");
        assertThat(list.path("description").asText(""))
                .contains("尾 4 位")
                .contains("忠实透传不二次处理不尝试解掩")
                .contains("零明文 key")
                .contains("不发版不重启")
                .contains("下一轮命令构建即生效")
                .contains("账号指纹");

        // 单行：掩码形同清单＋寻址键即协议路由前缀＋PRJ_065
        JsonNode detail = paths.path("/api/admin/aiplatform/provider-accounts/{providerKey}").path("get");
        assertThat(detail.isMissingNode()).as("api-docs 应含供应商账号单行端点").isFalse();
        assertThat(detail.path("summary").asText(""))
                .contains("账号单行读面").contains("掩码形");
        assertThat(detail.path("description").asText(""))
                .contains("掩码形同清单")
                .contains("协议路由前缀")
                .contains("不解析不预校验")
                .contains("PRJ_065").contains("4065");

        // 创建：apiKey 收全量值（写面唯一明文入口）＋创建即留痕＋键名即协议路由前缀＋vendor
        // 归一供应商（缺省＝providerKey 同值由 provider 落定；受控值非法 PRJ_087）
        JsonNode create = paths.path("/api/admin/aiplatform/provider-accounts").path("post");
        assertThat(create.isMissingNode()).as("api-docs 应含供应商账号创建端点").isFalse();
        assertThat(create.path("summary").asText(""))
                .contains("账号创建").contains("创建即留痕");
        assertThat(create.path("description").asText(""))
                .contains("apiKey 收").contains("全量值")
                .contains("唯一明文入口")
                .contains("暂不配置")
                .contains("PRJ_063")
                .contains("PRJ_067").contains("4067")
                .contains("PRJ_069").contains("4069")
                .contains("缺省 true")
                .contains("PRJ_034").contains("4034")
                .contains("归一供应商")
                .contains("缺省＝providerKey 同值")
                .contains("不从 providerKey 推导")
                .contains("PRJ_087").contains("4087");

        // 更新：baseUrl 终态替换＋缺省肢＝保持现值（wire 保真不臆造默认值；vendor 居其列）＋
        // 换 key 不重启＋round-trip＋换归一＝显式写新值
        JsonNode update = paths.path("/api/admin/aiplatform/provider-accounts/{providerKey}").path("put");
        assertThat(update.isMissingNode()).as("api-docs 应含供应商账号更新端点").isFalse();
        assertThat(update.path("summary").asText(""))
                .contains("账号更新").contains("换 key").contains("停启用");
        assertThat(update.path("description").asText(""))
                .contains("baseUrl 终态替换")
                .contains("缺省＝保持现值")
                .contains("意外复启")
                .contains("缺省肢在 wire 请求体上保真")
                .contains("不臆造默认值")
                .contains("round-trip 安全")
                .contains("清除 key 无写面")
                .contains("换 key/换 baseUrl 不重启")
                .contains("进行中 run 不定格")
                .contains("不作密钥找回面")
                .contains("PRJ_065").contains("4065")
                .contains("PRJ_069").contains("4069")
                .contains("PRJ_034").contains("4034")
                .contains("归一供应商")
                .contains("换归一")
                .contains("PRJ_087").contains("4087");

        // 删除：被模型配置或候选行引用即拒（悬空引用不留静默坑）＋删成落痕跨行存活
        // （PRJ_072 文案 #146 终检追平上游——旧称「档位行」不回潮）
        JsonNode delete = paths.path("/api/admin/aiplatform/provider-accounts/{providerKey}").path("delete");
        assertThat(delete.isMissingNode()).as("api-docs 应含供应商账号删除端点").isFalse();
        assertThat(delete.path("summary").asText(""))
                .contains("账号删除").contains("被配置或候选行引用即拒");
        assertThat(delete.path("description").asText(""))
                .contains("PRJ_072").contains("4072")
                .contains("先删改这些配置行")
                .doesNotContain("档位行")
                .contains("留痕跨行存活")
                .contains("PRJ_065").contains("4065")
                .contains("PRJ_034").contains("4034");

        // 远端清单拉取：对照结构（trackedConfigKeys/staleConfigs——配置键字段名随模型配置域改名，
        // 旧名 trackedTierKeys/staleTiers 不得回潮）＋只读探测不动库＋勾选入库复用配置创建写口
        JsonNode pull = paths
                .path("/api/admin/aiplatform/provider-accounts/{providerKey}/remote-models").path("post");
        assertThat(pull.isMissingNode()).as("api-docs 应含远端模型清单拉取端点").isFalse();
        assertThat(pull.path("summary").asText(""))
                .contains("远端模型清单手动拉取").contains("对照库内配置");
        assertThat(pull.path("description").asText(""))
                .contains("GET {baseUrl}/models")
                .contains("trackedConfigKeys")
                .contains("远端有库里无（建议入库）")
                .contains("staleConfigs")
                .contains("库内指向远端已无（提示过时）")
                .doesNotContain("trackedTierKeys")
                .doesNotContain("staleTiers")
                .contains("remoteModels[] 每项带 inputModalities")
                .contains("未给为空数组")
                .contains("staleConfigs 结构不变")
                .contains("每次全量真拉无缓存")
                .contains("自动定时同步备案未来增强")
                .doesNotContain("自动定时同步明确不做")
                .contains("只读探测不动库")
                .contains("复用配置创建写口")
                .contains("POST /model-configs")
                .contains("权限在彼处自然拦截")
                .contains("Shutdown/Retiring")
                .contains("上游不可用明确报错不静默")
                .contains("PRJ_077").contains("4077")
                .contains("PRJ_076").contains("4076")
                .contains("停用账号可拉")
                .contains("纯读动作零留痕");

        // 留痕：key 快照掩码＋append-only 跨行存活＋创建痕/删除痕 null 形
        JsonNode traces =
                paths.path("/api/admin/aiplatform/provider-accounts/{providerKey}/traces").path("get");
        assertThat(traces.isMissingNode()).as("api-docs 应含供应商账号变更留痕端点").isFalse();
        assertThat(traces.path("summary").asText(""))
                .contains("账号变更留痕读面").contains("key 快照掩码");
        assertThat(traces.path("description").asText(""))
                .contains("时间倒序")
                .contains("幂等重写不落痕")
                .contains("掩码")
                .contains("不作密钥找回面")
                .contains("创建痕 old 全 null")
                .contains("删除痕 new 全 null")
                .contains("跨行存活")
                .contains("行读面负责 404 判别")
                .contains("PRJ_065").contains("4065");

        // 读面 schema 自描述：掩码口径（provider 已掩码、admin 忠实透传不二次处理不尝试解掩）
        assertThat(property("AiplatformProviderAccountResponse", "apiKeyMasked")
                .path("description").asText(""))
                .contains("尾 4 位")
                .contains("未配置")
                .contains("不二次处理不尝试解掩");
        // 留痕行 schema 自描述：掩码快照两肢（创建痕/删除痕对应侧 null）
        assertThat(property("AiplatformProviderAccountTraceResponse", "oldApiKeyMasked")
                .path("description").asText(""))
                .contains("尾 4 位")
                .contains("此前未配置或创建痕");
        // 命令体 schema 自描述：缺省肢语义（apiKey round-trip 安全/enabled 保持现值/创建缺省 true 装箱）
        assertThat(property("AiplatformProviderAccountUpdateCommand", "apiKey")
                .path("description").asText(""))
                .contains("全量新值＝换 key")
                .contains("null/空白/等于现值掩码形＝保持现值")
                .contains("round-trip")
                .contains("清除 key 无写面");
        assertThat(property("AiplatformProviderAccountUpdateCommand", "enabled")
                .path("description").asText(""))
                .contains("缺省＝保持现值")
                .contains("意外复启");
        assertThat(property("AiplatformProviderAccountCreateCommand", "enabled")
                .path("description").asText(""))
                .contains("缺省 true")
                .contains("不静默换道");
        // 对照结构 schema 自描述：trackedConfigKeys（空＝建议入库）＋StaleConfig.configKey
        // （配置语义键——过时判据）
        assertThat(property("RemoteModelEntry", "trackedConfigKeys")
                .path("description").asText(""))
                .contains("空＝远端有库里无——建议入库")
                .contains("配置键清单")
                .contains("复用配置创建写口");
        // #711 远端条目输入模态自描述：供应商给了就预填，未给为空数组
        assertThat(property("RemoteModelEntry", "inputModalities")
                .path("description").asText(""))
                .contains("支持输入模态")
                .contains("供应商给了就预填")
                .contains("未给为空数组")
                .contains("不支持");
        assertThat(property("StaleConfig", "configKey")
                .path("description").asText(""))
                .contains("配置语义键");
        assertThat(property("StaleConfig", "modelName")
                .path("description").asText(""))
                .contains("不在远端清单——过时判据");

        // 读面 schema：字段名与声明序＝provider swagger 的 BackofficeProviderAccountResponse 16 件
        // 精确相等（vendor 紧随 providerKey；8 个余额字段紧随 updatedAt，序照 #151 运行实例 swagger）
        assertThat(schemas().path("AiplatformProviderAccountResponse").path("properties").fieldNames()).toIterable()
                .containsExactly("providerKey", "vendor", "baseUrl", "apiKeyMasked", "enabled",
                        "operatorId", "operatorName", "updatedAt",
                        "balanceQueryable", "balanceThreshold", "balanceAmount", "balanceCurrency",
                        "balanceAvailable", "balanceLow", "balanceRed", "balanceCheckedAt");
        assertThat(property("AiplatformProviderAccountResponse", "vendor")
                .path("description").asText(""))
                .contains("归一供应商")
                .contains("同供应商多账号行同填");
        // 创建命令 schema：5 件精确相等（providerKey→vendor→baseUrl→apiKey→enabled）；vendor
        // 可空肢自描述（缺省＝providerKey 同值、受控值 PRJ_087）
        assertThat(schemas().path("AiplatformProviderAccountCreateCommand").path("properties").fieldNames())
                .toIterable()
                .containsExactly("providerKey", "vendor", "baseUrl", "apiKey", "enabled");
        assertThat(property("AiplatformProviderAccountCreateCommand", "vendor")
                .path("description").asText(""))
                .contains("受控值")
                .contains("缺省＝providerKey 同值")
                .contains("PRJ_087").contains("4087");
        // 更新命令 schema：4 件精确相等（vendor 居首）；vendor 缺省＝保持现值、换归一须显式写
        assertThat(schemas().path("AiplatformProviderAccountUpdateCommand").path("properties").fieldNames())
                .toIterable()
                .containsExactly("vendor", "baseUrl", "apiKey", "enabled");
        assertThat(property("AiplatformProviderAccountUpdateCommand", "vendor")
                .path("description").asText(""))
                .contains("缺省＝保持现值")
                .contains("换归一")
                .contains("PRJ_087").contains("4087");
        // 留痕行 schema：12 件精确相等（oldVendor 紧随 id、newVendor 紧随 oldEnabled）；
        // vendor 新旧值两肢可空自描述（创建痕/V80 前历史痕、删除痕）
        assertThat(schemas().path("AiplatformProviderAccountTraceResponse").path("properties").fieldNames())
                .toIterable()
                .containsExactly("id", "oldVendor", "oldBaseUrl", "oldApiKeyMasked", "oldEnabled",
                        "newVendor", "newBaseUrl", "newApiKeyMasked", "newEnabled",
                        "operatorId", "operatorName", "operatedAt");
        assertThat(property("AiplatformProviderAccountTraceResponse", "oldVendor")
                .path("description").asText(""))
                .contains("变更前归一供应商")
                .contains("创建痕")
                .contains("V80 前历史痕");
        assertThat(property("AiplatformProviderAccountTraceResponse", "newVendor")
                .path("description").asText(""))
                .contains("变更后归一供应商")
                .contains("删除痕");
        // 远端清单回执 schema：4 件与两个嵌套行（RemoteModelEntry 5 件／StaleConfig 4 件）精确
        // 相等；旧嵌套 schema 名 StaleTier 不在场
        assertThat(schemas().path("AiplatformRemoteModelCatalogResponse").path("properties").fieldNames())
                .toIterable()
                .containsExactly("providerKey", "pulledAt", "remoteModels", "staleConfigs");
        assertThat(schemas().path("RemoteModelEntry").path("properties").fieldNames()).toIterable()
                .containsExactly("modelId", "name", "status", "domain", "inputModalities",
                        "trackedConfigKeys");
        assertPropertyType("RemoteModelEntry", "inputModalities", "array", "");
        assertThat(property("RemoteModelEntry", "inputModalities")
                .path("items").path("type").asText()).isEqualTo("string");
        assertThat(schemas().path("StaleConfig").path("properties").fieldNames()).toIterable()
                .containsExactly("configKey", "modelName", "displayName", "enabled");
        assertThat(schemas().has("StaleTier")).isFalse();

        // 旧路径整体拆除（无兼容期）：/model-providers 七端点不得残留
        assertThat(paths.has("/api/admin/aiplatform/model-providers")).isFalse();
        assertThat(paths.has("/api/admin/aiplatform/model-providers/{providerKey}")).isFalse();
        assertThat(paths.has("/api/admin/aiplatform/model-providers/{providerKey}/remote-models")).isFalse();
        assertThat(paths.has("/api/admin/aiplatform/model-providers/{providerKey}/traces")).isFalse();
    }

    @Test
    @DisplayName("swagger 契约：供应商账号余额提醒六端点＋账号行 8 余额字段＋余额提醒 schema（#151，镜像 provider #723）"
            + "——路径×方法/描述自描述/错误码/字段声明序/JSON 类型（traces.id 数字 int64）逐字对齐")
    void given_providerAccountBalanceEndpoints_when_inspectApiDocs_then_shapesMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");
        String base = "/api/admin/aiplatform/provider-accounts";

        // 六端点动词：refresh post、alerts get、settings get+put、traces get、threshold put（GET-only/动词核对）
        JsonNode refresh = paths.path(base + "/balances/refresh");
        assertThat(refresh.isMissingNode()).isFalse();
        assertThat(refresh.fieldNames()).toIterable().containsExactly("post");
        assertThat(refresh.path("post").path("summary").asText(""))
                .contains("立即查询全部可查余额的账号").contains("刷新后账号清单回执");
        assertThat(refresh.path("post").path("description").asText(""))
                .contains("GET /provider-accounts")
                .contains("8 个余额字段")
                .contains("非幂等只读探测")
                .contains("provider-account:write")
                .contains("零留痕");
        assertThat(refresh.path("post").path("requestBody").isMissingNode()).isTrue();

        JsonNode alerts = paths.path(base + "/balance-alerts");
        assertThat(alerts.fieldNames()).toIterable().containsExactly("get");
        assertThat(alerts.path("get").path("summary").asText(""))
                .contains("页面顶部余额告警读面").contains("低于阈值或已标红");
        assertThat(alerts.path("get").path("description").asText(""))
                .contains("账号键序")
                .contains("recipientEmail")
                .contains("balanceThreshold")
                .contains("checkedAt")
                .contains("provider-account:read");

        JsonNode settings = paths.path(base + "/balance-alert-settings");
        assertThat(settings.fieldNames()).toIterable().containsExactly("get", "put");
        assertThat(settings.path("get").path("summary").asText(""))
                .contains("余额提醒全局设置读面").contains("收件邮箱全平台一个");
        assertThat(settings.path("get").path("description").asText(""))
                .contains("recipientEmail")
                .contains("null＝未配置")
                .contains("balanceThreshold");
        JsonNode settingsPut = settings.path("put");
        assertThat(settingsPut.path("summary").asText(""))
                .contains("改余额提醒收件邮箱").contains("留痕");
        assertThat(settingsPut.path("description").asText(""))
                .contains("{recipientEmail}")
                .contains("空／null＝清空")
                .contains("只提示不发邮件")
                .contains("幂等回执零写入")
                .contains("append-only")
                .contains("/balance-alert-traces")
                .contains("X-User-Id/X-User-Name")
                .contains("PRJ_034").contains("4034")
                .contains("PRJ_108").contains("4108")
                .contains("provider-account:write");
        assertThat(settingsPut.path("requestBody").path("content").path("application/json")
                .path("schema").path("$ref").asText())
                .endsWith("/AiplatformProviderAccountBalanceAlertSettingsCommand");

        JsonNode traces = paths.path(base + "/balance-alert-traces");
        assertThat(traces.fieldNames()).toIterable().containsExactly("get");
        assertThat(traces.path("get").path("summary").asText(""))
                .contains("余额提醒配置变更留痕").contains("最近先");
        assertThat(traces.path("get").path("description").asText(""))
                .contains("append-only")
                .contains("kind 为数字 code")
                .contains("1 收件邮箱")
                .contains("2 阈值")
                .contains("id 按平台契约是数字型别")
                .contains("int64 JSON number")
                .contains("不套其他域 TSID 字符串")
                .contains("provider-account:read");

        JsonNode threshold = paths.path(base + "/{providerKey}/balance-threshold");
        assertThat(threshold.fieldNames()).toIterable().containsExactly("put");
        assertThat(threshold.path("put").path("summary").asText(""))
                .contains("改单账号低余额阈值").contains("留痕");
        assertThat(threshold.path("put").path("description").asText(""))
                .contains("{threshold}")
                .contains("大于 0")
                .contains("两位小数")
                .contains("幂等回执零写入")
                .contains("回执＝该账号行")
                .contains("PRJ_065").contains("4065")
                .contains("PRJ_107").contains("4107")
                .contains("PRJ_034").contains("4034")
                .contains("provider-account:write");
        assertThat(threshold.path("put").path("requestBody").path("content").path("application/json")
                .path("schema").path("$ref").asText())
                .endsWith("/AiplatformProviderAccountBalanceThresholdCommand");
        assertThat(pathParameter(threshold.path("put"), "providerKey").path("type").asText())
                .isEqualTo("string");

        // 账号行 16 件：8 余额字段声明序与 JSON 类型逐字对齐 provider swagger
        assertPropertyOrder("AiplatformProviderAccountResponse",
                "providerKey", "vendor", "baseUrl", "apiKeyMasked", "enabled",
                "operatorId", "operatorName", "updatedAt",
                "balanceQueryable", "balanceThreshold", "balanceAmount", "balanceCurrency",
                "balanceAvailable", "balanceLow", "balanceRed", "balanceCheckedAt");
        assertPropertyType("AiplatformProviderAccountResponse", "balanceQueryable", "boolean", "");
        assertPropertyType("AiplatformProviderAccountResponse", "balanceThreshold", "number", "");
        assertPropertyType("AiplatformProviderAccountResponse", "balanceAmount", "number", "");
        assertPropertyType("AiplatformProviderAccountResponse", "balanceCurrency", "string", "");
        assertPropertyType("AiplatformProviderAccountResponse", "balanceAvailable", "boolean", "");
        assertPropertyType("AiplatformProviderAccountResponse", "balanceLow", "boolean", "");
        assertPropertyType("AiplatformProviderAccountResponse", "balanceRed", "boolean", "");
        assertPropertyType("AiplatformProviderAccountResponse", "balanceCheckedAt", "string", "date-time");
        // null 面不伪装自描述（尚未查询 null 不伪装 0/false）
        assertThat(property("AiplatformProviderAccountResponse", "balanceAmount")
                .path("description").asText(""))
                .contains("null＝尚未查询").contains("不伪装 0");
        assertThat(property("AiplatformProviderAccountResponse", "balanceAvailable")
                .path("description").asText(""))
                .contains("null＝尚未查询").contains("不伪装 false");
        assertThat(property("AiplatformProviderAccountResponse", "balanceCheckedAt")
                .path("description").asText(""))
                .contains("null＝尚未查询");

        // 告警读面 schema：recipientEmail＋alerts（元素 AlertEntry 七件精确序）
        assertPropertyOrder("AiplatformProviderAccountBalanceAlertsResponse", "recipientEmail", "alerts");
        assertPropertyOrder("AlertEntry", "providerKey", "balanceAmount", "balanceCurrency",
                "balanceThreshold", "low", "red", "checkedAt");
        assertPropertyType("AlertEntry", "balanceAmount", "number", "");
        assertPropertyType("AlertEntry", "balanceCurrency", "string", "");
        assertPropertyType("AlertEntry", "balanceThreshold", "number", "");
        assertPropertyType("AlertEntry", "low", "boolean", "");
        assertPropertyType("AlertEntry", "red", "boolean", "");
        assertPropertyType("AlertEntry", "checkedAt", "string", "date-time");

        // 设置读面 schema：四件精确序
        assertPropertyOrder("AiplatformProviderAccountBalanceAlertSettingsResponse",
                "recipientEmail", "operatorId", "operatorName", "updatedAt");
        assertPropertyType("AiplatformProviderAccountBalanceAlertSettingsResponse", "updatedAt",
                "string", "date-time");

        // 余额提醒配置留痕 schema：九件精确序；id 数字型别 int64（不套 Long→字符串口径）
        assertPropertyOrder("AiplatformProviderAccountBalanceAlertTraceResponse",
                "id", "kind", "kindName", "providerKey", "oldValue", "newValue",
                "operatorId", "operatorName", "createdAt");
        assertPropertyType("AiplatformProviderAccountBalanceAlertTraceResponse", "id", "integer", "int64");
        assertPropertyType("AiplatformProviderAccountBalanceAlertTraceResponse", "kind", "integer", "int32");
        assertPropertyType("AiplatformProviderAccountBalanceAlertTraceResponse", "kindName", "string", "");
        assertPropertyType("AiplatformProviderAccountBalanceAlertTraceResponse", "providerKey", "string", "");
        assertPropertyType("AiplatformProviderAccountBalanceAlertTraceResponse", "oldValue", "string", "");
        assertPropertyType("AiplatformProviderAccountBalanceAlertTraceResponse", "newValue", "string", "");
        assertPropertyType("AiplatformProviderAccountBalanceAlertTraceResponse", "createdAt",
                "string", "date-time");
        assertThat(property("AiplatformProviderAccountBalanceAlertTraceResponse", "id")
                .path("description").asText(""))
                .contains("int64 JSON number")
                .contains("不套其它域 TSID 字符串");

        // 命令体 schema：设置 {recipientEmail}、阈值 {threshold number}
        assertPropertyOrder("AiplatformProviderAccountBalanceAlertSettingsCommand", "recipientEmail");
        assertPropertyOrder("AiplatformProviderAccountBalanceThresholdCommand", "threshold");
        assertPropertyType("AiplatformProviderAccountBalanceThresholdCommand", "threshold", "number", "");
    }

    @Test
    @DisplayName("swagger 契约：模型配置域六端点 @Operation 描述镜像 provider（#138，#154 补 inputModalities 输入模态与 null/[] 语义区分，configKey 寻址/深度思考开关/语义键与模型版本解耦/绑定下拉数据源/停用提示/先建通道再挂配置 + PRJ_066~073 数字码在场；旧 /model-tiers 路径不在场）")
    void given_modelConfigEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 旧路径整体拆除：/model-tiers 六端点不得残留（无兼容期一次性切换）
        assertThat(paths.has("/api/admin/aiplatform/model-tiers")).as("旧 /model-tiers 路径应已拆").isFalse();
        assertThat(paths.has("/api/admin/aiplatform/model-tiers/{tierKey}")).isFalse();
        assertThat(paths.has("/api/admin/aiplatform/model-tiers/{tierKey}/traces")).isFalse();

        // 清单：enabled=true 键集＝绑定下拉数据源＋语义键与模型版本解耦＋停用态提示口径
        JsonNode list = paths.path("/api/admin/aiplatform/model-configs").path("get");
        assertThat(list.isMissingNode()).as("api-docs 应含模型配置清单端点").isFalse();
        assertThat(list.path("summary").asText(""))
                .contains("配置清单读面").contains("绑定下拉数据源");
        assertThat(list.path("description").asText(""))
                .contains("enabled=true 键集")
                .contains("即时校验放行值域")
                .contains("停用态提示")
                .contains("非过滤")
                .contains("PRJ_075")
                .contains("PRJ_061")
                .contains("语义键与模型版本解耦")
                .contains("全部绑定引用不动")
                .contains("深度思考开关")
                .contains("inputModalities")
                .contains("空数组＝未填＝当作不支持看图");

        // 单行：寻址键即绑定引用腿＋PRJ_066（路径段 configKey）
        JsonNode detail = paths.path("/api/admin/aiplatform/model-configs/{configKey}").path("get");
        assertThat(detail.isMissingNode()).as("api-docs 应含模型配置单行端点").isFalse();
        assertThat(detail.path("summary").asText(""))
                .contains("配置单行读面");
        assertThat(detail.path("description").asText(""))
                .contains("寻址键即绑定引用腿")
                .contains("不解析不预校验")
                .contains("PRJ_066").contains("4066");

        // 创建：语义键随体＋先建通道再挂配置＋勾选入库复用本写口＋创建即落痕＋两开关缺省口径
        JsonNode create = paths.path("/api/admin/aiplatform/model-configs").path("post");
        assertThat(create.isMissingNode()).as("api-docs 应含模型配置创建端点").isFalse();
        assertThat(create.path("summary").asText(""))
                .contains("配置创建").contains("建行即可被绑定");
        assertThat(create.path("description").asText(""))
                .contains("PRJ_068").contains("4068")
                .contains("PRJ_071").contains("4071")
                .contains("先建通道再挂配置")
                .contains("PRJ_070").contains("4070")
                .contains("显示名可空")
                .contains("enabled 缺省 true")
                .contains("thinkingEnabled 缺省 false")
                .contains("inputModalities 可带")
                .contains("未填/空数组＝当作不支持看图")
                .contains("创建即落痕")
                .contains("勾选入库")
                .contains("语义键人工命名")
                .contains("PRJ_034").contains("4034");

        // 更新：终态替换＋两开关缺省＝保持现值（不复启/不意外关）＋深度思考开关跟配置走＋
        // 升模型版本全部引用自动跟上＋停用不删行＋回滚口径
        JsonNode update = paths.path("/api/admin/aiplatform/model-configs/{configKey}").path("put");
        assertThat(update.isMissingNode()).as("api-docs 应含模型配置更新端点").isFalse();
        assertThat(update.path("summary").asText(""))
                .contains("配置更新").contains("换通道").contains("升模型版本")
                .contains("改显示名").contains("停启用").contains("开深度思考");
        assertThat(update.path("description").asText(""))
                .contains("终态替换")
                .contains("清显示名回落语义键")
                .contains("缺省＝保持现值")
                .contains("不被意外复启")
                .contains("不被意外关")
                .contains("缺省肢在 wire 请求体上保真")
                .contains("不臆造默认值")
                .contains("inputModalities")
                .contains("null／缺省＝保持现值、显式空数组＝清空为不支持")
                .contains("原样出站不归一")
                .contains("深度思考开关")
                .contains("thinking 腿")
                .contains("新模型实例")
                .contains("全部引用自动跟上")
                .contains("语义键与模型版本解耦")
                .contains("换供应商只动配置不动绑定")
                .contains("下一轮命令构建即生效")
                .contains("停用＝既有绑定装配报错 PRJ_061")
                .contains("PRJ_075")
                .contains("临时下线用停用不删行")
                .contains("幂等回执不落痕")
                .contains("行已删＝按旧值重建行")
                .contains("PRJ_066").contains("4066")
                .contains("PRJ_071").contains("4071")
                .contains("PRJ_070").contains("4070")
                .contains("PRJ_034").contains("4034");

        // 删除：被绑定引用即拒（悬空绑定不留静默坑——绑定引用腿已随改名换 model_config_key）
        // ＋临时下线用停用不删行＋删成落痕跨行存活
        JsonNode delete = paths.path("/api/admin/aiplatform/model-configs/{configKey}").path("delete");
        assertThat(delete.isMissingNode()).as("api-docs 应含模型配置删除端点").isFalse();
        assertThat(delete.path("summary").asText(""))
                .contains("配置删除").contains("被绑定引用即拒");
        assertThat(delete.path("description").asText(""))
                .contains("model_config_key")
                .doesNotContain("routing_strong_model_id")
                .contains("PRJ_073").contains("4073")
                .contains("先改绑或清空绑定再删")
                .contains("临时下线用停用不删行")
                .contains("留痕跨行存活")
                .contains("PRJ_066").contains("4066")
                .contains("PRJ_034").contains("4034");

        // 留痕：append-only 跨行存活＋创建痕/删除痕 null 形＋五件对含深度思考开关＋
        // 留痕读面不要求行存在＋回滚口径
        JsonNode traces =
                paths.path("/api/admin/aiplatform/model-configs/{configKey}/traces").path("get");
        assertThat(traces.isMissingNode()).as("api-docs 应含配置变更留痕端点").isFalse();
        assertThat(traces.path("summary").asText(""))
                .contains("配置变更留痕读面").contains("回滚依据");
        assertThat(traces.path("description").asText(""))
                .contains("时间倒序")
                .contains("创建痕 old 全 null")
                .contains("删除痕 new 全 null")
                .contains("newDisplayName null")
                .contains("清空回落语义键")
                .contains("六件对")
                .contains("深度思考开关")
                .contains("inputModalities")
                .contains("跨行存活")
                .contains("留痕读面不要求行存在")
                .contains("未知键空清单 200 非 404")
                .contains("行读面负责 404 判别")
                .contains("行已删＝按旧值重建行")
                .contains("不做版本树");

        // 读面 schema 自描述：语义键（引用腿＋放行值域口径）与模型版本解耦（升版改指向）
        assertThat(property("AiplatformModelConfigResponse", "configKey")
                .path("description").asText(""))
                .contains("引用腿")
                .contains("enabled=true 键集")
                .contains("即时校验放行值域");
        assertThat(property("AiplatformModelConfigResponse", "modelName")
                .path("description").asText(""))
                .contains("版本升级")
                .contains("全部引用自动跟上");
        assertThat(property("AiplatformModelConfigResponse", "enabled")
                .path("description").asText(""))
                .contains("停用＝既有绑定装配报错 PRJ_061")
                .contains("新绑定被即时校验拒绝 PRJ_075")
                .contains("临时下线用停用不删行");
        assertThat(property("AiplatformModelConfigResponse", "thinkingEnabled")
                .path("description").asText(""))
                .contains("深度思考开关")
                .contains("thinking 腿");
        // 命令体 schema 自描述：创建先建通道再挂配置/勾选入库/思考开关缺省关；更新
        // displayName 终态清空与通道 apiKey「null＝保持现值」之别＋两开关保持现值
        assertThat(property("AiplatformModelConfigCreateCommand", "providerKey")
                .path("description").asText(""))
                .contains("必须已存在")
                .contains("先建通道行再挂配置");
        assertThat(property("AiplatformModelConfigCreateCommand", "modelName")
                .path("description").asText(""))
                .contains("勾选入库")
                .contains("modelId");
        assertThat(property("AiplatformModelConfigCreateCommand", "thinkingEnabled")
                .path("description").asText(""))
                .contains("缺省 false＝显式关");
        assertThat(property("AiplatformModelConfigUpdateCommand", "displayName")
                .path("description").asText(""))
                .contains("null/空白＝清空")
                .contains("回落语义键展示")
                .contains("区别于")
                .contains("保持现值");
        assertThat(property("AiplatformModelConfigUpdateCommand", "enabled")
                .path("description").asText(""))
                .contains("缺省＝保持现值")
                .contains("意外复启");
        assertThat(property("AiplatformModelConfigUpdateCommand", "thinkingEnabled")
                .path("description").asText(""))
                .contains("缺省＝保持现值")
                .contains("意外关");
        // 留痕行 schema 自描述：newDisplayName null＝本次清空回落语义键；思考开关对随创建/删除痕 null
        assertThat(property("AiplatformModelConfigTraceResponse", "newDisplayName")
                .path("description").asText(""))
                .contains("本次清空回落语义键");
        assertThat(property("AiplatformModelConfigTraceResponse", "newThinkingEnabled")
                .path("description").asText(""))
                .contains("删除痕");

        // #711 输入模态 schema 对齐 provider swagger：字段名/声明序/JSON 类型与自描述
        assertPropertyOrder("AiplatformModelConfigResponse",
                "configKey", "providerKey", "modelName", "displayName", "enabled",
                "thinkingEnabled", "inputModalities", "operatorId", "operatorName", "updatedAt");
        assertPropertyType("AiplatformModelConfigResponse", "inputModalities", "array", "");
        assertThat(property("AiplatformModelConfigResponse", "inputModalities")
                .path("items").path("type").asText()).isEqualTo("string");
        assertThat(property("AiplatformModelConfigResponse", "inputModalities")
                .path("description").asText(""))
                .contains("支持输入模态")
                .contains("空数组＝未填")
                .contains("不支持看图");
        assertPropertyOrder("AiplatformModelConfigCreateCommand",
                "configKey", "providerKey", "modelName", "displayName", "enabled",
                "thinkingEnabled", "inputModalities");
        assertPropertyType("AiplatformModelConfigCreateCommand", "inputModalities", "array", "");
        assertThat(property("AiplatformModelConfigCreateCommand", "inputModalities")
                .path("description").asText(""))
                .contains("支持输入模态")
                .contains("未填/空数组＝当作不支持看图");
        assertPropertyOrder("AiplatformModelConfigUpdateCommand",
                "providerKey", "modelName", "displayName", "enabled", "thinkingEnabled",
                "inputModalities");
        assertPropertyType("AiplatformModelConfigUpdateCommand", "inputModalities", "array", "");
        assertThat(property("AiplatformModelConfigUpdateCommand", "inputModalities")
                .path("description").asText(""))
                .contains("缺省＝保持现值")
                .contains("显式空数组＝清空为不支持")
                .contains("原样出站不归一");
        assertPropertyOrder("AiplatformModelConfigTraceResponse",
                "id", "oldProviderKey", "oldModelName", "oldDisplayName", "oldEnabled",
                "oldThinkingEnabled", "oldInputModalities",
                "newProviderKey", "newModelName", "newDisplayName", "newEnabled",
                "newThinkingEnabled", "newInputModalities",
                "operatorId", "operatorName", "operatedAt");
        assertPropertyType("AiplatformModelConfigTraceResponse", "oldInputModalities", "array", "");
        assertPropertyType("AiplatformModelConfigTraceResponse", "newInputModalities", "array", "");
        assertThat(property("AiplatformModelConfigTraceResponse", "oldInputModalities")
                .path("description").asText(""))
                .contains("创建痕");
        assertThat(property("AiplatformModelConfigTraceResponse", "newInputModalities")
                .path("description").asText(""))
                .contains("删除痕");
    }

    @Test
    @DisplayName("swagger 契约：候选队列五端点 @Operation 描述镜像 provider（#139，模型配置子资源 configKey/candidates/{priority} 寻址/追加插位/改序启停换指向/最后候选不可删/回执＝整队列 + PRJ_066/071/088~092/034 数字码在场；两读端点复用 model-config:read）")
    void given_candidateEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");
        String candidates = "/api/admin/aiplatform/model-configs/{configKey}/candidates";

        // 清单：队列序＝priority 升序＋含停用行＋候选身份＋配置行现列＝队列头＋PRJ_066＋复用 read
        JsonNode list = paths.path(candidates).path("get");
        assertThat(list.isMissingNode()).as("api-docs 应含候选队列清单端点").isFalse();
        assertThat(list.path("summary").asText(""))
                .contains("候选队列读面").contains("priority 升序＝队列序").contains("透传 aiplatform");
        assertThat(list.path("description").asText(""))
                .contains("含停用行")
                .contains("启停过滤是装配语义")
                .contains("主备＝队列前两名")
                .contains("通道×实际模型名")
                .contains("队列内唯一")
                .contains("配置行现列恒＝队列头")
                .contains("隐式首选候选")
                .contains("不解析不预校验")
                .contains("PRJ_066").contains("4066")
                .contains("不立菜单叶")
                .contains("复用 model-config:read");

        // 增：追加/插位＋身份唯一＋通道须已有行＋字段必填＋回执＝整队列＋创建即落痕＋PRJ 三码
        JsonNode add = paths.path(candidates).path("post");
        assertThat(add.isMissingNode()).as("api-docs 应含候选增端点").isFalse();
        assertThat(add.path("summary").asText(""))
                .contains("候选增").contains("追加/插位");
        assertThat(add.path("description").asText(""))
                .contains("缺省＝追加队尾")
                .contains("插位")
                .contains("既有候选顺移")
                .contains("PRJ_090").contains("4090")
                .contains("队列内唯一")
                .contains("PRJ_091").contains("4091")
                .contains("同故障物理单元无备胎价值")
                .contains("PRJ_071").contains("4071")
                .contains("先建通道行")
                .contains("PRJ_088").contains("4088")
                .contains("enabled 缺省 true")
                .contains("隐式首选候选")
                .contains("回执＝整队列")
                .contains("下一轮命令构建即生效")
                .contains("入队即落痕")
                .contains("PRJ_066").contains("4066")
                .contains("PRJ_034").contains("4034");

        // 改：寻址＝队列序＋四肢缺省＝保持现值/原地＋排序即此＋镜像跟随＋缺省肢保真＋幂等不落痕
        JsonNode update = paths.path(candidates + "/{priority}").path("put");
        assertThat(update.isMissingNode()).as("api-docs 应含候选改端点").isFalse();
        assertThat(update.path("summary").asText(""))
                .contains("候选改").contains("换指向/启停/移动排序").contains("寻址＝队列序");
        assertThat(update.path("description").asText(""))
                .contains("PRJ_089").contains("4089")
                .contains("缺省＝保持现值")
                .contains("换指向即换候选身份")
                .contains("旧身份删除痕＋新身份新增痕")
                .contains("PRJ_091").contains("4091")
                .contains("PRJ_071").contains("4071")
                .contains("显式 true/false 才翻转")
                .contains("priority 缺省＝原地")
                .contains("与增的「缺省＝队尾」不同属")
                .contains("区间候选顺移补位")
                .contains("排序即此")
                .contains("PRJ_090").contains("4090")
                .contains("配置行现列镜像跟随")
                .contains("缺省肢在 wire 请求体上保真")
                .contains("不臆造默认值")
                .contains("幂等回执不落痕")
                .contains("回执＝整队列")
                .contains("PRJ_066").contains("4066")
                .contains("PRJ_034").contains("4034")
                .contains("PUT");

        // 删：队列压实＋最后候选不可删＋回执＝整队列（区别于配置删除口 data null）＋PUT/DELETE 动词
        JsonNode delete = paths.path(candidates + "/{priority}").path("delete");
        assertThat(delete.isMissingNode()).as("api-docs 应含候选删端点").isFalse();
        assertThat(delete.path("summary").asText(""))
                .contains("候选删").contains("队列压实");
        assertThat(delete.path("description").asText(""))
                .contains("PRJ_089").contains("4089")
                .contains("顺移补位")
                .contains("priority 密集无空洞")
                .contains("最后一个候选不可删")
                .contains("PRJ_092").contains("4092")
                .contains("配置供给定义非空")
                .contains("整队下线走配置停用不删空")
                .contains("new 全 null")
                .contains("原位重建")
                .contains("回执＝整队列")
                .contains("区别于配置删除口的 data null")
                .contains("PRJ_066").contains("4066")
                .contains("PRJ_034").contains("4034")
                .contains("DELETE");

        // 留痕：身份轴前后快照＋新增/删除痕 null 形＋换指向成对＋留痕读面不要求配置存在＋复用 read
        JsonNode traces = paths.path(candidates + "/traces").path("get");
        assertThat(traces.isMissingNode()).as("api-docs 应含候选编排留痕端点").isFalse();
        assertThat(traces.path("summary").asText(""))
                .contains("候选编排留痕读面").contains("回滚依据");
        assertThat(traces.path("description").asText(""))
                .contains("时间倒序")
                .contains("身份轴前后快照")
                .contains("新增痕 old 四件全 null")
                .contains("删除痕 new 四件全 null")
                .contains("priority/enabled 前后可见")
                .contains("旧身份删除痕＋新身份新增痕两痕成对")
                .contains("µs 步进")
                .contains("append-only 跨行存活")
                .contains("留痕读面不要求配置存在")
                .contains("未知键空清单 200 非 404")
                .contains("行读面负责 404 判别")
                .contains("不做版本树")
                .contains("复用 model-config:read");

        // 路径形：五端点全挂 /model-configs/{configKey}/candidates 下（子资源路径——与 provider 路由
        // 原形一致），candidates 与 candidates/{priority} 各两方法同路径
        assertThat(paths.path(candidates).fieldNames()).toIterable()
                .containsExactlyInAnyOrder("get", "post");
        assertThat(paths.path(candidates + "/{priority}").fieldNames()).toIterable()
                .containsExactlyInAnyOrder("put", "delete");

        // 读面 schema 自描述：队列序＝队列头镜像不变式；候选身份；行级启停含停用行；种子写者 null
        assertThat(property("AiplatformModelConfigCandidateResponse", "priority")
                .path("description").asText(""))
                .contains("主备＝队列前两名")
                .contains("配置行现列恒＝队列头");
        assertThat(property("AiplatformModelConfigCandidateResponse", "providerKey")
                .path("description").asText(""))
                .contains("故障物理单元")
                .contains("队列内唯一");
        assertThat(property("AiplatformModelConfigCandidateResponse", "enabled")
                .path("description").asText(""))
                .contains("读面剔除不参队")
                .contains("含停用行");
        assertThat(property("AiplatformModelConfigCandidateResponse", "operatorId")
                .path("description").asText(""))
                .contains("null＝种子/迁移写入")
                .contains("隐式首选候选");
        // 命令体 schema 自描述：创建先建通道行/插位越界/缺省启用；更新四肢缺省保持现值、原地不动
        assertThat(property("AiplatformModelConfigCandidateCreateCommand", "providerKey")
                .path("description").asText(""))
                .contains("必须已在通道面建行")
                .contains("先建通道行")
                .contains("PRJ_088");
        assertThat(property("AiplatformModelConfigCandidateCreateCommand", "modelName")
                .path("description").asText(""))
                .contains("候选身份")
                .contains("同故障物理单元无备胎价值");
        assertThat(property("AiplatformModelConfigCandidateCreateCommand", "priority")
                .path("description").asText(""))
                .contains("缺省＝追加队尾")
                .contains("PRJ_090");
        assertThat(property("AiplatformModelConfigCandidateCreateCommand", "enabled")
                .path("description").asText(""))
                .contains("缺省 true＝启用");
        assertThat(property("AiplatformModelConfigCandidateUpdateCommand", "enabled")
                .path("description").asText(""))
                .contains("缺省＝保持现值")
                .contains("显式 true/false 才翻转");
        assertThat(property("AiplatformModelConfigCandidateUpdateCommand", "priority")
                .path("description").asText(""))
                .contains("缺省＝原地不动")
                .contains("排序即此")
                .contains("配置行现列镜像跟随");
        // 留痕行 schema 自描述：新增/删除痕 null 语义＋µs 步进
        assertThat(property("AiplatformModelConfigCandidateTraceResponse", "oldPriority")
                .path("description").asText(""))
                .contains("null＝新增痕");
        assertThat(property("AiplatformModelConfigCandidateTraceResponse", "newEnabled")
                .path("description").asText(""))
                .contains("null＝删除痕");
        assertThat(property("AiplatformModelConfigCandidateTraceResponse", "operatedAt")
                .path("description").asText(""))
                .contains("µs 步进");
    }

    @Test
    @DisplayName("swagger 契约：能力配置新域六端点 @Operation 描述镜像 provider（#152，capabilityKey/candidates/{priority} 寻址/追加插位/改序启停换指向/回执＝整队列/允许删空 + PRJ_034/071/095~099 数字码在场 + schema 字段名声明序与类型逐字对齐；三读端点复用 capability-config:read）")
    void given_capabilityConfigEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");
        String base = "/api/admin/aiplatform/capability-configs";

        // 路径形：清单 GET、候选队列 GET/POST、候选改/删 PUT/DELETE、留痕 GET——逐字镜像 provider 路由
        assertThat(paths.path(base).fieldNames()).toIterable().containsExactly("get");
        assertThat(paths.path(base + "/{capabilityKey}/candidates").fieldNames()).toIterable()
                .containsExactlyInAnyOrder("get", "post");
        assertThat(paths.path(base + "/{capabilityKey}/candidates/{priority}").fieldNames()).toIterable()
                .containsExactlyInAnyOrder("put", "delete");
        assertThat(paths.path(base + "/{capabilityKey}/traces").fieldNames()).toIterable().containsExactly("get");

        // 清单：全平台共用候选队列＋固定能力键＋含停用行＋apiKey 掩码忠实透传＋复用 read
        JsonNode list = paths.path(base).path("get");
        assertThat(list.isMissingNode()).as("api-docs 应含能力配置清单端点").isFalse();
        assertThat(list.path("summary").asText(""))
                .contains("能力配置清单").contains("透传 aiplatform");
        assertThat(list.path("description").asText(""))
                .contains("web_search").contains("web_fetch")
                .contains("含停用行")
                .contains("掩码")
                .contains("不二次处理不尝试解掩")
                .contains("capability-config:read");

        // 候选队列读面：路径参数 capabilityKey 字符串＋PRJ_095＋含停用行＋复用 read
        JsonNode candidates = paths.path(base + "/{capabilityKey}/candidates").path("get");
        assertThat(candidates.isMissingNode()).as("api-docs 应含候选队列读面端点").isFalse();
        assertThat(candidates.path("summary").asText(""))
                .contains("候选队列读面").contains("priority 升序＝队列序");
        assertThat(candidates.path("description").asText(""))
                .contains("含停用行")
                .contains("PRJ_095").contains("4095")
                .contains("web_search").contains("web_fetch")
                .contains("capability-config:read");
        assertThat(pathParameter(candidates, "capabilityKey").path("type").asText())
                .isEqualTo("string");

        // 候选增：缺省＝追加队尾/插位顺移/账号须已有行/必填/重复/越界/回执＝整队列/操作者留痕
        JsonNode add = paths.path(base + "/{capabilityKey}/candidates").path("post");
        assertThat(add.isMissingNode()).as("api-docs 应含候选增端点").isFalse();
        assertThat(add.path("summary").asText(""))
                .contains("候选增").contains("追加/插位");
        assertThat(add.path("description").asText(""))
                .contains("缺省＝追加队尾")
                .contains("插位")
                .contains("既有候选顺移")
                .contains("PRJ_096").contains("4096")
                .contains("PRJ_071").contains("4071")
                .contains("PRJ_095").contains("4095")
                .contains("PRJ_098").contains("4098")
                .contains("PRJ_099").contains("4099")
                .contains("enabled 缺省 true")
                .contains("回执＝整队列")
                .contains("下一次调用即生效")
                .contains("PRJ_034").contains("4034");

        // 候选改：寻址＝队列序/三肢缺省保持现值/移动目标队列序/幂等/回执＝整队列/PUT 动词
        JsonNode update = paths.path(base + "/{capabilityKey}/candidates/{priority}").path("put");
        assertThat(update.isMissingNode()).as("api-docs 应含候选改端点").isFalse();
        assertThat(update.path("summary").asText(""))
                .contains("候选改").contains("寻址＝队列序");
        assertThat(update.path("description").asText(""))
                .contains("PRJ_097").contains("4097")
                .contains("缺省＝保持现值")
                .contains("移动目标队列序")
                .contains("PRJ_071").contains("4071")
                .contains("PRJ_098").contains("4098")
                .contains("PRJ_099").contains("4099")
                .contains("PRJ_095").contains("4095")
                .contains("同值幂等零写入零留痕")
                .contains("回执＝整队列")
                .contains("缺省肢在 wire 请求体上保真")
                .contains("PRJ_034").contains("4034")
                .contains("PUT");
        assertThat(pathParameter(update, "capabilityKey").path("type").asText()).isEqualTo("string");
        assertThat(pathParameter(update, "priority").path("type").asText()).isEqualTo("integer");
        assertThat(pathParameter(update, "priority").path("format").asText()).isEqualTo("int32");

        // 候选删：顺移补位/允许删空/PRJ_095/097/034/回执＝整队列/DELETE 动词
        JsonNode delete = paths.path(base + "/{capabilityKey}/candidates/{priority}").path("delete");
        assertThat(delete.isMissingNode()).as("api-docs 应含候选删端点").isFalse();
        assertThat(delete.path("summary").asText(""))
                .contains("候选删").contains("顺移补位");
        assertThat(delete.path("description").asText(""))
                .contains("PRJ_097").contains("4097")
                .contains("顺移补位")
                .contains("允许删空")
                .contains("PRJ_095").contains("4095")
                .contains("回执＝整队列")
                .contains("PRJ_034").contains("4034")
                .contains("DELETE");

        // 留痕：最近先＋身份轴前后快照/新增 old null/删除 new null/append-only/PRJ_095/复用 read
        JsonNode traces = paths.path(base + "/{capabilityKey}/traces").path("get");
        assertThat(traces.isMissingNode()).as("api-docs 应含能力候选留痕端点").isFalse();
        assertThat(traces.path("summary").asText(""))
                .contains("候选编排留痕读面").contains("倒序最近先");
        assertThat(traces.path("description").asText(""))
                .contains("最近先")
                .contains("身份轴前后快照")
                .contains("新增痕 old 全 null")
                .contains("删除痕 new 全 null")
                .contains("append-only 跨行存活")
                .contains("PRJ_095").contains("4095")
                .contains("capability-config:read");

        // schema 字段名/声明序/类型逐字对齐 provider swagger
        assertPropertyOrder("AiplatformCapabilityConfigResponse", "capabilityKey", "displayName", "candidates");
        assertPropertyOrder("AiplatformCapabilityCandidateResponse",
                "priority", "providerKey", "vendor", "baseUrl", "apiKeyMasked", "enabled",
                "operatorId", "operatorName", "updatedAt");
        assertPropertyType("AiplatformCapabilityCandidateResponse", "priority", "integer", "int32");
        assertPropertyType("AiplatformCapabilityCandidateResponse", "enabled", "boolean", "");
        assertPropertyType("AiplatformCapabilityCandidateResponse", "updatedAt", "string", "date-time");
        assertPropertyOrder("AiplatformCapabilityCandidateTraceResponse",
                "id", "oldPriority", "oldProviderKey", "oldEnabled",
                "newPriority", "newProviderKey", "newEnabled",
                "operatorId", "operatorName", "operatedAt");
        assertPropertyType("AiplatformCapabilityCandidateTraceResponse", "id", "string", "");
        assertPropertyType("AiplatformCapabilityCandidateTraceResponse", "oldPriority", "integer", "int32");
        assertPropertyType("AiplatformCapabilityCandidateTraceResponse", "oldEnabled", "boolean", "");
        assertPropertyType("AiplatformCapabilityCandidateTraceResponse", "operatedAt", "string", "date-time");
        assertPropertyOrder("AiplatformCapabilityCandidateCreateCommand", "providerKey", "priority", "enabled");
        assertPropertyType("AiplatformCapabilityCandidateCreateCommand", "priority", "integer", "int32");
        assertPropertyType("AiplatformCapabilityCandidateCreateCommand", "enabled", "boolean", "");
        assertPropertyOrder("AiplatformCapabilityCandidateUpdateCommand", "providerKey", "enabled", "priority");
        assertPropertyType("AiplatformCapabilityCandidateUpdateCommand", "enabled", "boolean", "");
        assertPropertyType("AiplatformCapabilityCandidateUpdateCommand", "priority", "integer", "int32");

        // 命令体 schema 自描述：缺省语义＋错误码在场
        assertThat(property("AiplatformCapabilityCandidateCreateCommand", "providerKey")
                .path("description").asText(""))
                .contains("PRJ_096").contains("PRJ_071").contains("PRJ_099");
        assertThat(property("AiplatformCapabilityCandidateCreateCommand", "priority")
                .path("description").asText(""))
                .contains("缺省＝追加队尾").contains("PRJ_098");
        assertThat(property("AiplatformCapabilityCandidateUpdateCommand", "providerKey")
                .path("description").asText(""))
                .contains("缺省＝保持现值").contains("PRJ_071").contains("PRJ_099");
        assertThat(property("AiplatformCapabilityCandidateUpdateCommand", "priority")
                .path("description").asText(""))
                .contains("缺省＝原地不动").contains("PRJ_098");
    }

    @Test
    @DisplayName("swagger 契约：「资源面」两端点 @Operation 描述镜像 provider（#128，null＝缺测≠0＝真零/在册≠无主/ADR-0045 准绳/逐项处置三因/WSP_002 数字码在场）")
    void given_resourceEndpoints_when_readOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 资源大盘：六面齐备＋null≠零两态呈现红线＋失联计数出口（在册≠无主，出口＝一键回收）
        // ＋ADR-0045 准绳（可回收口径不进本面）＋最近清扫收编结果面
        JsonNode overview = paths.path("/api/admin/aiplatform/resources/overview").path("get");
        assertThat(overview.isMissingNode()).as("api-docs 应含资源大盘端点").isFalse();
        assertThat(overview.path("summary").asText(""))
                .contains("资源大盘")
                .contains("主机盘");
        assertThat(overview.path("description").asText(""))
                .contains("null＝缺测")
                .contains("0＝真零")
                .contains("采样中")
                .contains("在册≠无主")
                .contains("一键回收 reclaim")
                .contains("ADR-0045")
                .contains("永不进本面")
                .contains("纯读库零 docker 调用")
                .contains("lastSweep")
                .contains("sampledAt");

        // 手动清扫：同准绳（保留集/宽限线/点名删非 prune）＋逐项处置三因＋registryReachable
        // false 一刀未动＋操作者透传头两头必填（#755 缺任一 400 WSP_020＝1020）＋无请求体＋WSP_002 数字码
        JsonNode sweep = paths.path("/api/admin/aiplatform/resources/sweep").path("post");
        assertThat(sweep.isMissingNode()).as("api-docs 应含手动清扫端点").isFalse();
        assertThat(sweep.path("summary").asText(""))
                .contains("手动清扫")
                .contains("逐项处置报告");
        assertThat(sweep.path("description").asText(""))
                .contains("同一实现同一准绳")
                .contains("保留集＝")
                .contains("宽限线")
                .contains("点名删非 prune")
                .contains("REGISTERED")
                .contains("GRACE_WINDOW")
                .contains("TIMESTAMP_UNREADABLE")
                .contains("一刀未动")
                .contains("如实呈报不重试")
                .contains("WSP_020").contains("1020")
                .contains("无请求体")
                .contains("WSP_002").contains("1002");

        // 大盘 schema 自描述：失联计数出口＋在册≠无主；docker/orphans 为嵌套 record（$ref 形）
        // ——语义自描述在 @Operation 与标量字段上钉死，此处钉 ref 在场即契约未漂移
        assertThat(property("AiplatformResourceOverviewResponse", "lostWorkspaceCount")
                .path("description").asText(""))
                .contains("在册失联")
                .contains("一键回收 reclaim")
                .contains("在册≠无主");
        assertThat(property("AiplatformResourceOverviewResponse", "docker").isMissingNode()).isFalse();
        assertThat(property("AiplatformResourceOverviewResponse", "orphans").isMissingNode()).isFalse();
        assertThat(property("AiplatformResourceOverviewResponse", "host").isMissingNode()).isFalse();
        assertThat(property("AiplatformResourceOverviewResponse", "lastSweep").isMissingNode()).isFalse();

        // 清扫回执 schema 自描述：registryReachable 一刀未动、逐项处置行三因＋SWEPT/FAILED
        // skipReason 为 null、宽限线窗口保护语义
        assertThat(property("AiplatformResourceSweepResponse", "registryReachable")
                .path("description").asText(""))
                .contains("一刀未动")
                .contains("不重试");
        assertThat(property("AiplatformResourceSweepResponse", "graceLine")
                .path("description").asText(""))
                .contains("宽限线")
                .contains("10 分钟");
        assertThat(property("AiplatformResourceSweepResponse", "items")
                .path("description").asText(""))
                .contains("逐项处置");
        assertThat(property("SweepItem", "skipReason")
                .path("description").asText(""))
                .contains("REGISTERED")
                .contains("GRACE_WINDOW")
                .contains("TIMESTAMP_UNREADABLE")
                .contains("SWEPT/FAILED 为 null");
        assertThat(property("SweepItem", "resourceCreatedAt")
                .path("description").asText(""))
                .contains("在册项未起 inspect")
                .contains("恒 null");
    }

    @Test
    @DisplayName("swagger 契约：「时段规则」四端点 @Operation 描述镜像 provider（#130，窗不跨午夜 METER_013/一单 N 窗口＝一个版本/closed opened 双段/band 1=峰 2=谷/dayMask Mon=1…Sun=64/METER_023 操作者必填/METER_015/016/008 数字码在场）")
    void given_timeBandRuleEndpoints_when_operations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 清单：含历史版本分页＋effectiveTo null＝当前行＋UTC 分钟 end 不含
        JsonNode entries = paths.path("/api/admin/aiplatform/time-band-rules").path("get");
        assertThat(entries.isMissingNode()).as("api-docs 应含时段规则清单端点").isFalse();
        assertThat(entries.path("summary").asText(""))
                .contains("时段规则行清单")
                .contains("历史版本");
        assertThat(entries.path("description").asText(""))
                .contains("effectiveTo 为 null 即当前行")
                .contains("end 不含")
                .contains("周一至周五")
                .contains("operatorId/operatorName");

        // 开行：一单 N 窗口＝一个版本＋窗不跨午夜拆两行＋band/dayMask 编码口径
        JsonNode open = paths.path("/api/admin/aiplatform/time-band-rules").path("post");
        assertThat(open.isMissingNode()).as("api-docs 应含时段规则开行端点").isFalse();
        assertThat(open.path("summary").asText(""))
                .contains("开行")
                .contains("一个规则版本");
        assertThat(open.path("description").asText(""))
                .contains("1=峰 2=谷")
                .contains("Mon=1")
                .contains("Sun=64")
                .contains("跨午夜窗口 v1 不")
                .contains("METER_013")
                .contains("3013")
                .contains("METER_008")
                .contains("3008")
                .contains("METER_023").contains("3023");

        // 原子改窗：closed/opened 双段＋被关行保留原操作者＋METER_014/016 在场
        JsonNode rewindow = paths.path("/api/admin/aiplatform/time-band-rules/{id}/rewindow").path("post");
        assertThat(rewindow.isMissingNode()).as("api-docs 应含时段规则改窗端点").isFalse();
        assertThat(rewindow.path("summary").asText(""))
                .contains("原子改窗")
                .contains("closed/opened");
        assertThat(rewindow.path("description").asText(""))
                .contains("保留其原")
                .contains("清单即终态")
                .contains("METER_014")
                .contains("3014")
                .contains("METER_016")
                .contains("3016")
                .contains("METER_015")
                .contains("3015")
                .contains("METER_023").contains("3023");

        // 停用：关版本不接新行＋无请求体＋被关行是唯一落点
        JsonNode deactivate = paths.path("/api/admin/aiplatform/time-band-rules/{id}/deactivate").path("post");
        assertThat(deactivate.isMissingNode()).as("api-docs 应含时段规则停用端点").isFalse();
        assertThat(deactivate.path("summary").asText(""))
                .contains("停用")
                .contains("不接新行");
        assertThat(deactivate.path("description").asText(""))
                .contains("钳到自身起点")
                .contains("无请求体")
                .contains("唯一")
                .contains("METER_023").contains("3023");

        // 行 schema 在场即契约未漂移（bandName/dayMaskName/effectiveTo——行形十二字段的
        // 语义自描述在 @Operation 与窗口命令项 @Schema 上钉死，此处钉 ref 在场）；
        // 窗口命令项 schema：跨午夜拆两行提示＋band/dayMask 编码口径
        assertThat(property("AiplatformTimeBandRuleResponse", "bandName").isMissingNode()).isFalse();
        assertThat(property("AiplatformTimeBandRuleResponse", "dayMaskName").isMissingNode()).isFalse();
        assertThat(property("AiplatformTimeBandRuleResponse", "effectiveTo").isMissingNode()).isFalse();
        assertThat(property("AiplatformTimeWindowCommand", "endMinute")
                .path("description").asText(""))
                .contains("跨午夜窗口拆两行");
        assertThat(property("AiplatformTimeWindowCommand", "dayMask")
                .path("description").asText(""))
                .contains("Mon=1")
                .contains("Sun=64");
        assertThat(property("AiplatformTimeWindowCommand", "band")
                .path("description").asText(""))
                .contains("1=峰 2=谷");
    }

    @Test
    @DisplayName("swagger 契约：「一键回收」两端点 @Operation 描述镜像 provider（#129，UNKNOWN 不算清/RESIDUE 如实红不报错重试/UNTOUCHED 如实分示/回收范围确认弹窗/PRJ_001/WSP_001 数字码在场）")
    void given_reclaimEndpoints_when_postOperations_then_descriptionsMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 项目级回收：级联停止→销毁→真删级联（受理即删）＋四面逐面三态＋UNKNOWN 不算清＋
        // 残留如实红不报错重试＋无凭证属主照收＋动刀类留痕（操作者两头必填 #755 缺任一 400 PRJ_114＝4114）＋确认弹窗回收范围
        JsonNode projectReclaim = paths.path("/api/admin/aiplatform/projects/{id}/reclaim").path("post");
        assertThat(projectReclaim.isMissingNode()).as("api-docs 应含项目级回收端点").isFalse();
        assertThat(projectReclaim.path("summary").asText(""))
                .contains("项目级一键回收")
                .contains("四面报告");
        assertThat(projectReclaim.path("description").asText(""))
                .contains("先级联停止")
                .contains("受理即删")
                .contains("UNKNOWN 不算清")
                .contains("如实红不报错重试")
                .contains("无凭证属主的账户项目照收")
                .contains("PRJ_114").contains("4114")
                .contains("项目连同工作区全删")
                .contains("PRJ_001").contains("4001");

        // 工作区级回收：单台三清＋项目其余不动（UNTOUCHED 如实分示）＋失联裁决出口＋
        // 确认弹窗回收范围（只删单台沙箱，项目仍在）
        JsonNode workspaceReclaim = paths.path("/api/admin/aiplatform/workspaces/{id}/reclaim").path("post");
        assertThat(workspaceReclaim.isMissingNode()).as("api-docs 应含工作区级回收端点").isFalse();
        assertThat(workspaceReclaim.path("summary").asText(""))
                .contains("工作区级一键回收")
                .contains("项目其余部分不动");
        assertThat(workspaceReclaim.path("description").asText(""))
                .contains("UNTOUCHED")
                .contains("人工裁决出口")
                .contains("只删单台沙箱，项目仍在")
                .contains("含畸形 id")
                .contains("WSP_020").contains("1020")
                .contains("WSP_001").contains("1001");

        // 回执 schema 自描述：逐面三态＋UNKNOWN 不算清 residueFree 判据＋UNTOUCHED 语义＋
        // runsStopped 口径＋操作者两头必填口径
        assertThat(property("AiplatformReclaimResponse", "container")
                .path("description").asText(""))
                .contains("CLEAN")
                .contains("RESIDUE")
                .contains("UNKNOWN");
        assertThat(property("AiplatformReclaimResponse", "projectRow")
                .path("description").asText(""))
                .contains("UNTOUCHED")
                .contains("非清非残留");
        assertThat(property("AiplatformReclaimResponse", "residueFree")
                .path("description").asText(""))
                .contains("UNKNOWN 不算清");
        assertThat(property("AiplatformReclaimResponse", "runsStopped")
                .path("description").asText(""))
                .contains("级联停止");
        assertThat(property("AiplatformReclaimResponse", "operatorId")
                .path("description").asText(""))
                .contains("两头必填")
                .contains("PRJ_114")
                .contains("WSP_020")
                .contains("wsp_reclaim_actions");
    }

    @Test
    @DisplayName("swagger 契约：余额与流水域（#163）五读口＋项目扣减源新路径写口描述自描述＋旧混合路径不在场＋schema 声明序对齐")
    void given_billingEndpoints_when_readOperationsAndSchemas_then_descriptionsAndSchemasMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");
        String root = "/api/admin/aiplatform";
        String billing = root + "/billing";

        // 旧混合写口三路径已删除（#162 改挂用户路径 /users/{accountId}/billing/**，无兼容期）
        assertThat(paths.path(billing + "/grant").isMissingNode()).as("旧 /billing/grant 应已删除").isTrue();
        assertThat(paths.path(billing + "/manual-topups").isMissingNode()).as("旧 /billing/manual-topups 应已删除").isTrue();
        assertThat(paths.path(billing + "/adjustments").isMissingNode()).as("旧 /billing/adjustments 应已删除").isTrue();
        // 旧扣减源混合路径已删除（#163 迁至 /projects/{projectId}/billing/deduction-source，无兼容期）
        assertThat(paths.path(billing + "/projects/{projectId}/deduction-source").isMissingNode())
                .as("旧 /billing/projects/{projectId}/deduction-source 应已删除").isTrue();

        // 余额池清单：kind 1=账户池 2=项目池、keyword、分页、可为负余额、新在前
        JsonNode pools = paths.path(billing + "/pools").path("get");
        assertThat(pools.isMissingNode()).as("api-docs 应含余额池清单端点").isFalse();
        assertThat(pools.path("summary").asText("")).contains("余额池清单").contains("billing/pools");
        assertThat(pools.path("description").asText(""))
                .contains("1=账户池").contains("2=项目池")
                .contains("keyword")
                .contains("可为负").contains("新在前")
                .contains("page 1 基").contains("空页 200").contains("只读");
        assertThat(paths.path(billing + "/pools").fieldNames()).toIterable().containsExactly("get");
        List<String> poolParams = new ArrayList<>();
        pools.path("parameters").forEach(p -> poolParams.add(p.path("name").asText()));
        assertThat(poolParams).containsExactlyInAnyOrder("kind", "keyword", "page", "size");

        // 流水清单：poolId/accountId/projectId/kind 可组合、入账来源仅入账行、带符号金额、balanceAfter 可负
        JsonNode entries = paths.path(billing + "/entries").path("get");
        assertThat(entries.isMissingNode()).as("api-docs 应含流水清单端点").isFalse();
        assertThat(entries.path("summary").asText("")).contains("流水清单").contains("billing/entries");
        assertThat(entries.path("description").asText(""))
                .contains("poolId").contains("accountId").contains("projectId")
                .contains("1=入账 2=扣减 3=调整")
                .contains("1=自助充值 2=赠送 3=手动充值")
                .contains("带符号").contains("balanceAfter").contains("可负")
                .contains("新在前").contains("空页 200").contains("page 1 基");
        assertThat(paths.path(billing + "/entries").fieldNames()).toIterable().containsExactly("get");
        List<String> entryParams = new ArrayList<>();
        entries.path("parameters").forEach(p -> entryParams.add(p.path("name").asText()));
        assertThat(entryParams).containsExactlyInAnyOrder(
                "poolId", "accountId", "projectId", "kind", "page", "size");

        // 操作记录：actionType 四值、accountId/projectId、detail 原样、前后余额快照
        JsonNode actions = paths.path(billing + "/actions").path("get");
        assertThat(actions.isMissingNode()).as("api-docs 应含运营操作记录清单端点").isFalse();
        assertThat(actions.path("summary").asText("")).contains("运营操作记录清单").contains("billing/actions");
        assertThat(actions.path("description").asText(""))
                .contains("1=赠送 2=手动充值 3=余额调整 4=扣减源调整")
                .contains("accountId").contains("projectId")
                .contains("balanceBefore").contains("balanceAfter")
                .contains("detail").contains("原样")
                .contains("新在前").contains("空页 200").contains("page 1 基");
        assertThat(paths.path(billing + "/actions").fieldNames()).toIterable().containsExactly("get");
        List<String> actionParams = new ArrayList<>();
        actions.path("parameters").forEach(p -> actionParams.add(p.path("name").asText()));
        assertThat(actionParams).containsExactlyInAnyOrder(
                "actionType", "accountId", "projectId", "page", "size");

        // 计费参数清单：不分页全量数组、paramKey 升序、初始 conversion_rate 可见
        JsonNode params = paths.path(billing + "/params").path("get");
        assertThat(params.isMissingNode()).as("api-docs 应含计费参数清单端点").isFalse();
        assertThat(params.path("summary").asText("")).contains("计费参数清单").contains("不分页全量");
        assertThat(params.path("description").asText(""))
                .contains("不分页").contains("paramKey 升序")
                .contains("conversion_rate").contains("paramValue")
                .contains("operatorId").contains("updatedAt").contains("只读");
        assertThat(paths.path(billing + "/params").fieldNames()).toIterable().containsExactly("get");

        // 项目余额与扣减源只读：pool 可 null、扣减源两值、PRJ_001 原样透传、只读
        JsonNode projectBilling = paths.path(root + "/projects/{projectId}/billing").path("get");
        assertThat(projectBilling.isMissingNode()).as("api-docs 应含项目余额与扣减源只读端点").isFalse();
        assertThat(projectBilling.path("summary").asText(""))
                .contains("项目余额与扣减源只读").contains("projects/{projectId}/billing");
        assertThat(projectBilling.path("description").asText(""))
                .contains("pool").contains("从未入池为 null")
                .contains("1=账户余额").contains("2=项目余额")
                .contains("sourceAccountId").contains("sourceSelectedAt")
                .contains("flippedAt").contains("paid")
                .contains("PRJ_001").contains("4001").contains("畸形 id")
                .contains("原样透传").contains("只读");
        assertThat(paths.path(root + "/projects/{projectId}/billing").fieldNames()).toIterable()
                .containsExactly("get");
        assertThat(pathParameter(projectBilling, "projectId").path("type").asText(null)).isEqualTo("string");

        // 扣减源调整（新路径）：不动账＋选账户余额须带账户定格＋源码取值两把 Integer code 直通＋BILL_028
        JsonNode deductionSource = paths.path(root + "/projects/{projectId}/billing/deduction-source").path("post");
        assertThat(deductionSource.isMissingNode()).as("api-docs 应含新路径扣减源调整端点").isFalse();
        assertThat(deductionSource.path("summary").asText(""))
                .contains("扣减源调整").contains("用户选错池的后台救济通道");
        assertThat(deductionSource.path("description").asText(""))
                .contains("覆盖既有选定")
                .contains("BILL_009").contains("8009")
                .contains("BILL_024").contains("8024")
                .contains("1=账户余额").contains("2=项目余额")
                .contains("不动账")
                .contains("不预校验")
                .contains("BILL_028").contains("8028")
                .contains("/billing/projects/{projectId}/deduction-source 已删除");
        assertThat(paths.path(root + "/projects/{projectId}/billing/deduction-source").fieldNames()).toIterable()
                .containsExactly("post");
        assertThat(pathParameter(deductionSource, "projectId").path("type").asText(null)).isEqualTo("integer");
        assertThat(pathParameter(deductionSource, "projectId").path("format").asText("")).isEqualTo("int64");

        // 计费运营参数调整：键不存在/值非正两码＋只影响此后结算＋回执 data null＋操作者必填 BILL_028
        JsonNode adjustParam = paths.path(billing + "/params/{paramKey}").path("post");
        assertThat(adjustParam.isMissingNode()).as("api-docs 应含计费运营参数调整端点").isFalse();
        assertThat(adjustParam.path("summary").asText(""))
                .contains("计费运营参数调整").contains("全局折算率");
        assertThat(adjustParam.path("description").asText(""))
                .contains("BILL_015").contains("8015")
                .contains("BILL_016").contains("8016")
                .contains("只影响此后结算")
                .contains("paramKey")
                .contains("BILL_028").contains("8028")
                .contains("data null");
        assertThat(paths.path(billing + "/params/{paramKey}").fieldNames()).toIterable()
                .containsExactly("post");
        assertThat(pathParameter(adjustParam, "paramKey").path("type").asText(null)).isEqualTo("string");

        // 写口回执与剩余命令 schema：字段名与声明序逐字对齐
        assertPropertyOrder("AiplatformBillingActionResponse",
                "actionId", "actionType", "actionTypeName", "entryId", "poolId", "balanceAfter");
        assertPropertyOrder("AiplatformBillingReselectSourceCommand", "source", "accountId");
        assertPropertyOrder("AiplatformBillingAdjustParamCommand", "value");
        assertPropertyType("AiplatformBillingActionResponse", "actionId", "integer", "int64");
        assertPropertyType("AiplatformBillingActionResponse", "actionType", "integer", "int32");
        assertPropertyType("AiplatformBillingReselectSourceCommand", "source", "integer", "int32");
        assertPropertyType("AiplatformBillingAdjustParamCommand", "value", "number", "");
        assertThat(property("AiplatformBillingReselectSourceCommand", "source").path("description").asText(""))
                .contains("1=账户余额 2=项目余额").contains("BILL_024");
        assertThat(property("AiplatformBillingAdjustParamCommand", "value").path("description").asText(""))
                .contains("BILL_016");
        assertThat(exampleText(property("AiplatformBillingReselectSourceCommand", "source"))).isEqualTo("2");
        assertThat(exampleText(property("AiplatformBillingActionResponse", "actionType"))).isEqualTo("1");
        assertThat(exampleText(property("AiplatformBillingAdjustParamCommand", "value"))).isEqualTo("1.25");

        // 新读面四 schema（余额池/计费参数/项目资金/项目池）：字段名、声明序与 JSON 类型对齐平台契约
        assertPropertyOrder("AiplatformBillingPoolResponse",
                "poolId", "kind", "kindName", "accountId", "accountName",
                "projectId", "projectName", "balance", "currency");
        assertPropertyType("AiplatformBillingPoolResponse", "poolId", "string", "");
        assertPropertyType("AiplatformBillingPoolResponse", "kind", "integer", "int32");
        assertPropertyType("AiplatformBillingPoolResponse", "kindName", "string", "");
        assertPropertyType("AiplatformBillingPoolResponse", "accountId", "string", "");
        assertPropertyType("AiplatformBillingPoolResponse", "projectId", "string", "");
        assertPropertyType("AiplatformBillingPoolResponse", "balance", "integer", "int64");
        assertPropertyType("AiplatformBillingPoolResponse", "currency", "string", "");
        assertThat(property("AiplatformBillingPoolResponse", "kind").path("description").asText(""))
                .contains("1=账户池 2=项目池");
        assertThat(exampleText(property("AiplatformBillingPoolResponse", "kind"))).isEqualTo("1");

        assertPropertyOrder("AiplatformBillingParamResponse",
                "paramKey", "paramValue", "operatorId", "operatorName", "updatedAt");
        assertPropertyType("AiplatformBillingParamResponse", "paramKey", "string", "");
        assertPropertyType("AiplatformBillingParamResponse", "paramValue", "number", "");
        assertPropertyType("AiplatformBillingParamResponse", "operatorId", "string", "");
        assertPropertyType("AiplatformBillingParamResponse", "operatorName", "string", "");
        assertPropertyType("AiplatformBillingParamResponse", "updatedAt", "string", "date-time");
        assertThat(exampleText(property("AiplatformBillingParamResponse", "paramKey")))
                .isEqualTo("conversion_rate");

        assertPropertyOrder("AiplatformProjectBillingResponse",
                "projectId", "pool", "deductionSource", "deductionSourceName",
                "sourceAccountId", "sourceAccountName", "sourceSelectedAt", "flippedAt", "paid");
        assertPropertyType("AiplatformProjectBillingResponse", "projectId", "string", "");
        assertThat(property("AiplatformProjectBillingResponse", "pool").path("$ref").asText(""))
                .as("pool 应引用嵌套 Pool schema（$ref 形）")
                .endsWith("/Pool");
        assertPropertyType("AiplatformProjectBillingResponse", "deductionSource", "integer", "int32");
        assertPropertyType("AiplatformProjectBillingResponse", "deductionSourceName", "string", "");
        assertPropertyType("AiplatformProjectBillingResponse", "sourceAccountId", "string", "");
        assertPropertyType("AiplatformProjectBillingResponse", "sourceAccountName", "string", "");
        assertPropertyType("AiplatformProjectBillingResponse", "sourceSelectedAt", "string", "date-time");
        assertPropertyType("AiplatformProjectBillingResponse", "flippedAt", "string", "date-time");
        assertPropertyType("AiplatformProjectBillingResponse", "paid", "boolean", "");
        assertThat(property("AiplatformProjectBillingResponse", "deductionSource")
                .path("description").asText(""))
                .contains("1=账户余额 2=项目余额");

        assertPropertyOrder("Pool", "poolId", "balance", "currency");
        assertPropertyType("Pool", "poolId", "string", "");
        assertPropertyType("Pool", "balance", "integer", "int64");
        assertPropertyType("Pool", "currency", "string", "");
    }

    @Test
    @DisplayName("swagger 契约：平台用户八端点（#162）描述自描述（IDN_004/accountId 单目标/BILL 数字码）＋用户/流水/操作记录 schema 字段名、声明序与 JSON 类型逐字对齐平台契约")
    void given_userEndpoints_when_readOperationsAndSchemas_then_descriptionsAndSchemasMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");
        String users = "/api/admin/aiplatform/users";

        // 用户清单：keyword/分页、只列平台账号不含访客、登录标识三件＋balance/projectCount
        JsonNode list = paths.path(users).path("get");
        assertThat(list.isMissingNode()).as("api-docs 应含平台用户清单端点").isFalse();
        assertThat(list.path("summary").asText(""))
                .contains("平台用户清单").contains("关键词搜索").contains("分页");
        assertThat(list.path("description").asText(""))
                .contains("仅列平台账号").contains("不含访客").contains("新账号在前")
                .contains("keyword").contains("大小写不敏感")
                .contains("loginIdentifiers")
                .contains("1=OIDC 2=EMAIL 3=PHONE")
                .contains("balance").contains("projectCount")
                .contains("page 1 基").contains("上界 100");
        assertThat(paths.path(users).fieldNames()).toIterable().containsExactly("get");
        List<String> listParams = new ArrayList<>();
        list.path("parameters").forEach(p -> listParams.add(p.path("name").asText()));
        assertThat(listParams).containsExactlyInAnyOrder("keyword", "page", "size");

        // 用户详情：清单全量＋active/archived 计数；不存在或非数值 404 IDN_004（6004）原样透传
        JsonNode detail = paths.path(users + "/{accountId}").path("get");
        assertThat(detail.isMissingNode()).as("api-docs 应含平台用户详情端点").isFalse();
        assertThat(detail.path("summary").asText("")).contains("平台用户详情").contains("按 accountId");
        assertThat(detail.path("description").asText(""))
                .contains("accountId").contains("loginIdentifiers")
                .contains("activeProjectCount").contains("archivedProjectCount")
                .contains("IDN_004").contains("6004").contains("非数值").contains("原样透传");
        assertThat(paths.path(users + "/{accountId}").fieldNames()).toIterable().containsExactly("get");
        assertThat(pathParameter(detail, "accountId").path("type").asText(null)).isEqualTo("string");

        // 名下项目：项目清单 ownerAccountId 精确筛选组合
        JsonNode userProjects = paths.path(users + "/{accountId}/projects").path("get");
        assertThat(userProjects.isMissingNode()).as("api-docs 应含平台用户名下项目端点").isFalse();
        assertThat(userProjects.path("description").asText(""))
                .contains("ownerAccountId").contains("精确筛选").contains("查无/非数值 accountId 返回空清单 200")
                .contains("page 1 基");
        assertThat(paths.path(users + "/{accountId}/projects").fieldNames()).toIterable().containsExactly("get");
        List<String> projectParams = new ArrayList<>();
        userProjects.path("parameters").forEach(p -> projectParams.add(p.path("name").asText()));
        assertThat(projectParams).containsExactlyInAnyOrder("accountId", "page", "size");

        // 用户流水：billing/entries?accountId= 入账来源仅入账行、金额带符号、变动后余额
        JsonNode entries = paths.path(users + "/{accountId}/billing/entries").path("get");
        assertThat(entries.isMissingNode()).as("api-docs 应含平台用户流水端点").isFalse();
        assertThat(entries.path("summary").asText("")).contains("billing/entries?accountId=");
        assertThat(entries.path("description").asText(""))
                .contains("accountId 筛选")
                .contains("1=自助充值 2=赠送 3=手动充值")
                .contains("带符号").contains("balanceAfter").contains("balanceAfter")
                .contains("新在前").contains("空页 200").contains("page 1 基");
        assertThat(paths.path(users + "/{accountId}/billing/entries").fieldNames()).toIterable()
                .containsExactly("get");

        // 用户操作记录：billing/actions?accountId= 动作种类四值、detail 原样、前后余额快照
        JsonNode actions = paths.path(users + "/{accountId}/billing/actions").path("get");
        assertThat(actions.isMissingNode()).as("api-docs 应含平台用户操作记录端点").isFalse();
        assertThat(actions.path("summary").asText("")).contains("billing/actions?accountId=");
        assertThat(actions.path("description").asText(""))
                .contains("accountId 筛选")
                .contains("1=赠送 2=手动充值 3=余额调整 4=扣减源调整")
                .contains("balanceBefore").contains("balanceAfter")
                .contains("detail").contains("新在前").contains("空页 200").contains("page 1 基");
        assertThat(paths.path(users + "/{accountId}/billing/actions").fieldNames()).toIterable()
                .containsExactly("get");

        // 三动账写口：用户路径 accountId 单目标、出站平台原路径带 accountId、旧混合写口删除说明、BILL 码
        JsonNode grant = paths.path(users + "/{accountId}/billing/grant").path("post");
        assertThat(grant.isMissingNode()).as("api-docs 应含用户账户赠送端点").isFalse();
        assertThat(grant.path("description").asText(""))
                .contains("accountId 单目标").contains("projectId 恒 null")
                .contains("BILL_002").contains("8002")
                .contains("BILL_006").contains("8006")
                .contains("BILL_028").contains("8028")
                .contains("动作回执六件").contains("/billing/grant 已删除");
        JsonNode manualTopup = paths.path(users + "/{accountId}/billing/manual-topups").path("post");
        assertThat(manualTopup.isMissingNode()).as("api-docs 应含用户手动充值录入端点").isFalse();
        assertThat(manualTopup.path("description").asText(""))
                .contains("accountId 单目标").contains("projectId 恒 null")
                .contains("BILL_021").contains("8021").contains("零副作用")
                .contains("BILL_002").contains("BILL_006")
                .contains("BILL_028").contains("8028")
                .contains("对公转账手动充值").contains("/billing/manual-topups 已删除");
        JsonNode adjust = paths.path(users + "/{accountId}/billing/adjustments").path("post");
        assertThat(adjust.isMissingNode()).as("api-docs 应含用户余额调整端点").isFalse();
        assertThat(adjust.path("description").asText(""))
                .contains("accountId 单目标").contains("projectId 恒 null")
                .contains("调整不是入账").contains("BILL_022").contains("8022")
                .contains("正＝补入/返还、负＝追回").contains("BILL_003").contains("8003")
                .contains("BILL_005").contains("8005").contains("BILL_006")
                .contains("BILL_028").contains("8028")
                .contains("/billing/adjustments 已删除");
        for (String suffix : List.of("/{accountId}/billing/grant", "/{accountId}/billing/manual-topups",
                "/{accountId}/billing/adjustments")) {
            assertThat(paths.path(users + suffix).fieldNames()).toIterable()
                    .as("路径 %s 的 HTTP 方法", suffix).containsExactly("post");
        }
        // 同段 {accountId} 写路径绑定 Long（integer int64）；读路径为 string（平台 accountId 为 TSID 字符串）
        assertThat(pathParameter(grant, "accountId").path("type").asText(null)).isEqualTo("integer");
        assertThat(pathParameter(grant, "accountId").path("format").asText("")).isEqualTo("int64");

        // 五 schema 字段名与声明序逐字对齐平台契约（顺序/件数换一处都红）
        assertPropertyOrder("AiplatformUserSummaryResponse",
                "accountId", "displayName", "loginIdentifiers", "language",
                "createdAt", "balance", "projectCount");
        assertPropertyOrder("AiplatformUserDetailResponse",
                "accountId", "displayName", "loginIdentifiers", "language",
                "createdAt", "balance", "projectCount", "activeProjectCount", "archivedProjectCount");
        assertPropertyOrder("AiplatformLoginIdentifierResponse", "provider", "providerName", "identifier");
        assertPropertyOrder("AiplatformBillingEntryResponse",
                "entryId", "poolId", "kind", "kindName", "source", "sourceName",
                "amount", "balanceAfter", "currency", "accountId", "accountName",
                "projectId", "projectName", "note", "operatorId", "operatorName", "createdAt");
        assertPropertyOrder("AiplatformBillingActionRecordResponse",
                "id", "actionType", "actionTypeName", "accountId", "accountName",
                "projectId", "projectName", "poolId", "amount", "balanceBefore", "balanceAfter",
                "detail", "operatorId", "operatorName", "createdAt");

        // JSON 类型照平台 swagger：TSID 字符串为 string；long→integer int64；Integer code→integer int32；
        // LocalDateTime→string date-time；detail→object
        assertPropertyType("AiplatformUserSummaryResponse", "accountId", "string", "");
        assertPropertyType("AiplatformUserSummaryResponse", "loginIdentifiers", "array", "");
        assertPropertyType("AiplatformUserSummaryResponse", "createdAt", "string", "date-time");
        assertPropertyType("AiplatformUserSummaryResponse", "balance", "integer", "int64");
        assertPropertyType("AiplatformUserSummaryResponse", "projectCount", "integer", "int64");
        assertPropertyType("AiplatformUserDetailResponse", "activeProjectCount", "integer", "int64");
        assertPropertyType("AiplatformUserDetailResponse", "archivedProjectCount", "integer", "int64");
        assertPropertyType("AiplatformLoginIdentifierResponse", "provider", "integer", "int32");
        assertPropertyType("AiplatformLoginIdentifierResponse", "providerName", "string", "");
        assertPropertyType("AiplatformLoginIdentifierResponse", "identifier", "string", "");
        assertPropertyType("AiplatformBillingEntryResponse", "entryId", "string", "");
        assertPropertyType("AiplatformBillingEntryResponse", "kind", "integer", "int32");
        assertPropertyType("AiplatformBillingEntryResponse", "source", "integer", "int32");
        assertPropertyType("AiplatformBillingEntryResponse", "amount", "integer", "int64");
        assertPropertyType("AiplatformBillingEntryResponse", "balanceAfter", "integer", "int64");
        assertPropertyType("AiplatformBillingEntryResponse", "accountId", "string", "");
        assertPropertyType("AiplatformBillingEntryResponse", "createdAt", "string", "date-time");
        assertPropertyType("AiplatformBillingActionRecordResponse", "id", "string", "");
        assertPropertyType("AiplatformBillingActionRecordResponse", "actionType", "integer", "int32");
        assertPropertyType("AiplatformBillingActionRecordResponse", "amount", "integer", "int64");
        assertPropertyType("AiplatformBillingActionRecordResponse", "balanceBefore", "integer", "int64");
        assertPropertyType("AiplatformBillingActionRecordResponse", "balanceAfter", "integer", "int64");
        assertPropertyType("AiplatformBillingActionRecordResponse", "detail", "object", "");
        assertPropertyType("AiplatformBillingActionRecordResponse", "createdAt", "string", "date-time");

        // 三写口命令体（用户路径去 accountId/projectId，只留业务字段）
        assertPropertyOrder("AiplatformBillingGrantCommand", "amountFen", "note");
        assertPropertyOrder("AiplatformBillingManualTopupCommand",
                "receivedAmountFen", "receivedAt", "evidence", "note");
        assertPropertyOrder("AiplatformBillingBalanceAdjustCommand", "delta", "reason");
        assertPropertyType("AiplatformBillingGrantCommand", "amountFen", "integer", "int64");
        assertPropertyType("AiplatformBillingManualTopupCommand", "receivedAmountFen", "integer", "int64");
        assertPropertyType("AiplatformBillingManualTopupCommand", "receivedAt", "string", "date-time");
        assertPropertyType("AiplatformBillingBalanceAdjustCommand", "delta", "integer", "int64");

        // 字段自描述：登录标识三值/余额无限为 0/项目数含归档；流水入账来源三值/带符号；动作 detail 原样
        assertThat(property("AiplatformLoginIdentifierResponse", "provider").path("description").asText(""))
                .contains("1=OIDC 2=EMAIL 3=PHONE");
        assertThat(property("AiplatformUserSummaryResponse", "balance").path("description").asText(""))
                .contains("分").contains("无池为 0");
        assertThat(property("AiplatformUserSummaryResponse", "projectCount").path("description").asText(""))
                .contains("含已归档");
        assertThat(property("AiplatformBillingEntryResponse", "sourceName").path("description").asText(""))
                .contains("自助充值").contains("赠送").contains("手动充值");
        assertThat(property("AiplatformBillingEntryResponse", "amount").path("description").asText(""))
                .contains("带符号");
        assertThat(property("AiplatformBillingActionRecordResponse", "actionType").path("description").asText(""))
                .contains("1=赠送 2=手动充值 3=余额调整 4=扣减源调整");
        assertThat(property("AiplatformBillingActionRecordResponse", "detail").path("description").asText(""))
                .contains("原样").contains("receivedAmount").contains("reason").contains("oldSource");
        assertThat(property("AiplatformBillingGrantCommand", "amountFen").path("description").asText(""))
                .contains("BILL_002");
        assertThat(property("AiplatformBillingManualTopupCommand", "receivedAt").path("description").asText(""))
                .contains("必填").contains("BILL_021");
        assertThat(property("AiplatformBillingManualTopupCommand", "evidence").path("description").asText(""))
                .contains("必填").contains("BILL_021");
        assertThat(property("AiplatformBillingBalanceAdjustCommand", "delta").path("description").asText(""))
                .contains("正＝补入/返还、负＝追回").contains("BILL_003");
        assertThat(property("AiplatformBillingBalanceAdjustCommand", "reason").path("description").asText(""))
                .contains("必填").contains("BILL_005");
        assertThat(exampleText(property("AiplatformBillingManualTopupCommand", "receivedAt")))
                .isEqualTo("2026-11-15T09:30:00Z");
        assertThat(exampleText(property("AiplatformUserSummaryResponse", "accountId")))
                .isNotBlank();
    }

    @Test
    @DisplayName("swagger 契约：飞轮/知识观测三读端点（#145，#137 阶段 8）描述自描述（分组汇总全量口径/闭区间/降级可区分/当次探活）＋六 schema 字段名与声明序逐字对齐 provider（飞轮回执 5/项目行 7/汇总 6/留痕行 5/命中条目 4/健康 3 件）")
    void given_flywheelAndKnowledgeEndpoints_when_readOperationsAndSchemas_then_descriptionsAndSchemasMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 飞轮三个数：单读口 GET-only——分组汇总全量口径＋空数据零值＋行序定死＋total JSON string
        JsonNode stats = paths.path("/api/admin/aiplatform/flywheel-stats").path("get");
        assertThat(stats.isMissingNode()).as("api-docs 应含飞轮三个数端点").isFalse();
        assertThat(stats.path("summary").asText(""))
                .contains("飞轮三个数统计").contains("透传 aiplatform");
        assertThat(stats.path("description").asText(""))
                .contains("全量项目口径，不随分页变化")
                .contains("组内零项目平均值为 0")
                .contains("项目 id 倒序")
                .contains("JSON string")
                .contains("空数据返回零值");
        assertThat(paths.path("/api/admin/aiplatform/flywheel-stats").fieldNames()).toIterable()
                .as("飞轮三个数路径的 HTTP 方法").containsExactly("get");

        // 命中留痕：闭区间（区别于成本域半开必填）＋降级与「真没有」可区分＋查无＝空清单＋检索时间倒序
        JsonNode retrievals = paths.path("/api/admin/aiplatform/knowledge-retrievals").path("get");
        assertThat(retrievals.isMissingNode()).as("api-docs 应含命中留痕清单端点").isFalse();
        assertThat(retrievals.path("summary").asText(""))
                .contains("命中留痕清单").contains("透传 aiplatform");
        assertThat(retrievals.path("description").asText(""))
                .contains("闭区间")
                .contains("degraded=true")
                .contains("真没有").contains("服务挂了")
                .contains("查无＝空清单")
                .contains("检索时间倒序");
        assertThat(paths.path("/api/admin/aiplatform/knowledge-retrievals").fieldNames()).toIterable()
                .as("命中留痕路径的 HTTP 方法").containsExactly("get");
        // 查询参数五件：projectId/from/to 可缺省＋page/size（sort 不镜像——排序不开放）
        List<String> retrievalParams = new ArrayList<>();
        retrievals.path("parameters").forEach(p -> retrievalParams.add(p.path("name").asText()));
        assertThat(retrievalParams).containsExactlyInAnyOrder("projectId", "from", "to", "page", "size");

        // 向量健康：当次探活三件＋探活失败只报不可用
        JsonNode health = paths.path("/api/admin/aiplatform/knowledge-health").path("get");
        assertThat(health.isMissingNode()).as("api-docs 应含向量服务健康端点").isFalse();
        assertThat(health.path("summary").asText(""))
                .contains("向量服务健康探活").contains("透传 aiplatform");
        assertThat(health.path("description").asText(""))
                .contains("available").contains("checkedAt").contains("elapsedMs")
                .contains("不影响检索或入库");
        assertThat(paths.path("/api/admin/aiplatform/knowledge-health").fieldNames()).toIterable()
                .as("向量健康路径的 HTTP 方法").containsExactly("get");

        // 六 schema 字段名与声明序逐字对齐 provider swagger（多一件少一件换序都红；
        // 嵌套 record springdoc 平铺命名——同 CostSummary 先例）
        assertPropertyOrder("AiplatformFlywheelStatsResponse", "items", "total", "page", "size", "summary");
        assertPropertyOrder("ProjectRow", "projectId", "projectName", "modificationRounds",
                "missedRounds", "hitCount", "latestHitAt", "hasHit");
        assertPropertyOrder("GroupSummary", "withHitProjectCount", "withoutHitProjectCount",
                "withHitAverageModificationRounds", "withHitAverageMissedRounds",
                "withoutHitAverageModificationRounds", "withoutHitAverageMissedRounds");
        assertPropertyOrder("AiplatformKnowledgeRetrievalResponse",
                "id", "projectId", "projectName", "recordedAt", "degraded", "hits");
        assertPropertyOrder("HitItem", "kind", "sourceProjectName", "title", "chunk");
        assertPropertyOrder("AiplatformVectorHealthResponse", "available", "checkedAt", "elapsedMs");

        // JSON 类型照 provider swagger：long→integer int64（ToStringSerializer 不改 springdoc
        // 类型推断，provider swagger 同为 int64）、int→int32、Instant→string date-time、
        // boolean→boolean、double→number double
        assertPropertyType("AiplatformFlywheelStatsResponse", "total", "integer", "int64");
        assertPropertyType("ProjectRow", "modificationRounds", "integer", "int32");
        assertPropertyType("ProjectRow", "latestHitAt", "string", "date-time");
        assertPropertyType("ProjectRow", "hasHit", "boolean", "");
        assertPropertyType("GroupSummary", "withHitAverageModificationRounds", "number", "double");
        assertPropertyType("AiplatformKnowledgeRetrievalResponse", "projectName", "string", "");
        assertPropertyType("AiplatformKnowledgeRetrievalResponse", "recordedAt", "string", "date-time");
        assertPropertyType("AiplatformKnowledgeRetrievalResponse", "degraded", "boolean", "");
        assertPropertyType("AiplatformVectorHealthResponse", "available", "boolean", "");
        assertPropertyType("AiplatformVectorHealthResponse", "checkedAt", "string", "date-time");
        assertPropertyType("AiplatformVectorHealthResponse", "elapsedMs", "integer", "int64");

        // 字段自描述：三个数口径／降级可区分／kind 原值透出／当次探活
        assertThat(property("ProjectRow", "modificationRounds").path("description").asText(""))
                .contains("v2、v3");
        assertThat(property("ProjectRow", "missedRounds").path("description").asText(""))
                .contains("同一轮多条只算一轮");
        assertThat(property("ProjectRow", "hasHit").path("description").asText(""))
                .contains("检索成功但 0 条与降级都算无命中");
        assertThat(property("AiplatformKnowledgeRetrievalResponse", "degraded").path("description").asText(""))
                .contains("真没有").contains("服务挂了");
        assertThat(property("HitItem", "kind").path("description").asText(""))
                .contains("kind 原值");
        assertThat(property("AiplatformVectorHealthResponse", "available").path("description").asText(""))
                .contains("当次探活").contains("不影响检索或入库");
        // 示例为实值（非占位）
        assertThat(exampleText(property("ProjectRow", "modificationRounds"))).isEqualTo("3");
        assertThat(exampleText(property("HitItem", "kind"))).isEqualTo("CASE");
    }

    @Test
    @DisplayName("swagger 契约：生成过程统计六读端点（#147）描述自描述（窗口闭区间缺省近 7 天/老档不进不伪装/分位不取平均/苗头分母 0 null/首建迭代分开）＋十三 schema 字段名与声明序逐字对齐 provider（逐场行 7/日汇总 3+5/错误行 3+6+2+3/耗时 11/分位 3+2+3/苗头 3+3 件）")
    void given_runRecordsEndpoints_when_readOperationsAndSchemas_then_descriptionsAndSchemasMirrorProvider() throws Exception {
        JsonNode paths = apiDocs().path("paths");
        String base = "/api/admin/aiplatform/run-records";

        // 按项目逐场列表：行内 stats 原样（含 #682/#683 新键）＋老档 null 不伪装＋查无＝空清单 200
        JsonNode projectRuns = paths.path(base + "/projects/{projectId}").path("get");
        assertThat(projectRuns.isMissingNode()).as("api-docs 应含按项目逐场列表端点").isFalse();
        assertThat(projectRuns.path("summary").asText(""))
                .contains("按项目列出每场记录").contains("透传 aiplatform");
        assertThat(projectRuns.path("description").asText(""))
                .contains("stats.runType")
                .contains("stats.platformVersion")
                .contains("stats.errorCategories")
                .contains("老档无 stats 为 null，不伪装")
                .contains("空清单 200");
        assertThat(paths.path(base + "/projects/{projectId}").fieldNames()).toIterable()
                .as("逐场列表路径的 HTTP 方法").containsExactly("get");
        List<String> projectRunsParams = new ArrayList<>();
        projectRuns.path("parameters").forEach(p -> projectRunsParams.add(p.path("name").asText()));
        assertThat(projectRunsParams).containsExactlyInAnyOrder("projectId", "page", "size");

        // 按日汇总：老档 unknown 桶＋无场次日期不出现＋runType/version 筛选
        JsonNode daily = paths.path(base + "/daily").path("get");
        assertThat(daily.isMissingNode()).as("api-docs 应含按日汇总端点").isFalse();
        assertThat(daily.path("description").asText(""))
                .contains("unknown 桶")
                .contains("无场次的日期不出现")
                .contains("不携该键的场只在未筛选时进汇总");
        assertThat(paths.path(base + "/daily").fieldNames()).toIterable()
                .as("按日汇总路径的 HTTP 方法").containsExactly("get");
        List<String> dailyParams = new ArrayList<>();
        daily.path("parameters").forEach(p -> dailyParams.add(p.path("name").asText()));
        assertThat(dailyParams).containsExactlyInAnyOrder("from", "to", "runType", "version");

        // 错误类别：九类码清单＋白烧时间近似口径＋对比两窗对齐＋runKind 记录种类
        JsonNode errors = paths.path(base + "/errors").path("get");
        assertThat(errors.isMissingNode()).as("api-docs 应含错误类别聚合端点").isFalse();
        assertThat(errors.path("description").asText(""))
                .contains("guard_rejected")
                .contains("白烧时间近似")
                .contains("runKind")
                .contains("不归 unclassified 不伪装");
        assertThat(paths.path(base + "/errors").fieldNames()).toIterable()
                .as("错误类别路径的 HTTP 方法").containsExactly("get");
        List<String> errorsParams = new ArrayList<>();
        errors.path("parameters").forEach(p -> errorsParams.add(p.path("name").asText()));
        assertThat(errorsParams)
                .containsExactlyInAnyOrder("from", "to", "projectId", "runKind", "runType", "version");

        // 耗时结构：四桶＋totalMs 非墙钟之和＋命令动作分布＋老档不进
        JsonNode breakdown = paths.path(base + "/time-breakdown").path("get");
        assertThat(breakdown.isMissingNode()).as("api-docs 应含耗时结构聚合端点").isFalse();
        assertThat(breakdown.path("description").asText(""))
                .contains("非各场墙钟之和")
                .contains("install/build/typecheck")
                .contains("老档不进");
        assertThat(paths.path(base + "/time-breakdown").fieldNames()).toIterable()
                .as("耗时结构路径的 HTTP 方法").containsExactly("get");

        // 分位数：最近秩法不取平均＋费用按币种各算＋首建/迭代分开看
        JsonNode dist = paths.path(base + "/distributions").path("get");
        assertThat(dist.isMissingNode()).as("api-docs 应含时长与费用分位端点").isFalse();
        assertThat(dist.path("summary").asText(""))
                .contains("最近秩法").contains("不取平均");
        assertThat(dist.path("description").asText(""))
                .contains("最近秩法")
                .contains("均值会骗人")
                .contains("原值直读不折算")
                .contains("首建与迭代基准完全不同");
        assertThat(paths.path(base + "/distributions").fieldNames()).toIterable()
                .as("分位数路径的 HTTP 方法").containsExactly("get");

        // 苗头：三信号定义＋分母 0＝null 不伪装 0
        JsonNode signals = paths.path(base + "/signals").path("get");
        assertThat(signals.isMissingNode()).as("api-docs 应含失控苗头触发率端点").isFalse();
        assertThat(signals.path("description").asText(""))
                .contains("重复提醒")
                .contains("最长连续出错＞3")
                .contains("超 30 分钟")
                .contains("分母 0＝null，不伪装 0");
        assertThat(paths.path(base + "/signals").fieldNames()).toIterable()
                .as("苗头路径的 HTTP 方法").containsExactly("get");

        // 十三 schema 字段名与声明序逐字对齐 provider swagger（嵌套 record springdoc 平铺命名）
        assertPropertyOrder("AiplatformRunRecordResponse",
                "runId", "kind", "kindName", "createdAt", "ending", "continued", "stats");
        assertPropertyOrder("AiplatformRunDailySummaryResponse", "from", "to", "days");
        assertPropertyOrder("DaySummary", "date", "runs", "byEnding", "durationMs", "cost");
        assertPropertyOrder("AiplatformErrorSummaryResponse", "from", "to", "rows", "unclassifiedTopReasons");
        assertPropertyOrder("CategoryRow", "category", "count", "projects", "recovered",
                "wastedMsApprox", "byProject");
        assertPropertyOrder("ProjectCount", "projectId", "projectName", "count");
        assertPropertyOrder("TopReason", "tool", "reason", "count");
        assertPropertyOrder("AiplatformTimeBreakdownResponse",
                "from", "to", "runs", "modelMs", "commandMs", "toolMs", "platformMs", "totalMs",
                "proportions", "commandByAction", "handbacks");
        assertPropertyOrder("AiplatformDistributionResponse", "from", "to", "runs", "durationMs", "cost");
        assertPropertyOrder("Quantile", "medianMs", "p90Ms");
        assertPropertyOrder("CostQuantile", "runs", "median", "p90");
        assertPropertyOrder("AiplatformSignalsResponse", "from", "to",
                "repeatReminders", "errorStreak", "todoStuck");
        assertPropertyOrder("SignalRate", "triggered", "runs", "rate");

        // JSON 类型照 provider swagger：long→integer int64、int→int32、LocalDate→string date、
        // LocalDateTime→string date-time、Double→number double、BigDecimal→number（任意精度）
        assertPropertyType("AiplatformRunRecordResponse", "kind", "integer", "int32");
        assertPropertyType("AiplatformRunRecordResponse", "createdAt", "string", "date-time");
        assertPropertyType("AiplatformRunRecordResponse", "stats", "object", "");
        assertPropertyType("AiplatformRunDailySummaryResponse", "from", "string", "date");
        assertPropertyType("DaySummary", "runs", "integer", "int64");
        assertPropertyType("DaySummary", "cost", "object", "");
        assertPropertyType("CategoryRow", "projects", "integer", "int32");
        assertPropertyType("CategoryRow", "count", "integer", "int64");
        assertPropertyType("ProjectCount", "projectName", "string", "");
        assertPropertyType("AiplatformTimeBreakdownResponse", "modelMs", "integer", "int64");
        assertPropertyType("AiplatformTimeBreakdownResponse", "proportions", "object", "");
        assertPropertyType("Quantile", "medianMs", "integer", "int64");
        assertPropertyType("CostQuantile", "median", "number", "");
        assertPropertyType("SignalRate", "rate", "number", "double");

        // 字段自描述：五新键口径／白烧近似／恢复归属／版本戳互查／continued 位
        assertThat(property("AiplatformRunRecordResponse", "stats").path("description").asText(""))
                .contains("runType").contains("platformVersion").contains("errorCategories");
        assertThat(property("AiplatformRunRecordResponse", "continued").path("description").asText(""))
                .contains("继续做完");
        assertThat(property("CategoryRow", "wastedMsApprox").path("description").asText(""))
                .contains("白烧时间近似").contains("平均一轮耗时");
        assertThat(property("CategoryRow", "recovered").path("description").asText(""))
                .contains("下一次调用即成功");
        assertThat(property("CostQuantile", "runs").path("description").asText(""))
                .contains("携该币种费用的场");
        assertThat(property("SignalRate", "runs").path("description").asText(""))
                .contains("不进分母");
    }

    @Test
    @DisplayName("swagger 契约：审核记录计数单端点（#157）描述自描述（四类码/UTC 周一起始/周倒序类型升序/半开窗可缺省/空数组/不含原文/绑定失败信封）＋ type/from/to 查询参数与 schema 字段名声明序类型逐字对齐 provider")
    void given_safetyRecordWeeklyCountsEndpoint_when_readOperationsAndSchemas_then_descriptionsAndSchemasMirrorProvider()
            throws Exception {
        JsonNode paths = apiDocs().path("paths");
        String path = "/api/admin/aiplatform/safety-records/weekly-counts";

        // 单端点 GET-only
        assertThat(paths.path(path).fieldNames()).toIterable()
                .as("审核记录计数路径的 HTTP 方法").containsExactly("get");
        JsonNode op = paths.path(path).path("get");
        assertThat(op.isMissingNode()).as("api-docs 应含审核记录计数端点").isFalse();
        assertThat(op.path("summary").asText(""))
                .contains("审核记录按类型与周聚合计数").contains("透传 aiplatform");
        assertThat(op.path("description").asText(""))
                .contains("1=用户的话被挡下")
                .contains("2=回答或图片被拦")
                .contains("3=超限后不带审核重发")
                .contains("4=供应商不支持所以没审核")
                .contains("按周倒序、同周按类型升序")
                .contains("无数据返回空数组")
                .contains("type 可缺省")
                .contains("半开时间窗 [from, to)")
                .contains("ISO-8601 Instant")
                .contains("UTC 带 Z")
                .contains("均可缺省")
                .contains("参数名/缺省/绑定行为逐字镜像平台")
                .contains("不额外收紧校验")
                .contains("不含原文")
                .contains("int64 JSON number")
                .contains("400 BAD_REQUEST")
                .contains("404 NOT_FOUND")
                .contains("safety-record:read")
                .contains("未登录 401");

        // 查询参数三件：type/from/to 均 query 且可缺省；type integer、from/to string/date-time
        Map<String, JsonNode> params = new java.util.HashMap<>();
        op.path("parameters").forEach(p -> params.put(p.path("name").asText(), p));
        assertThat(params.keySet()).containsExactlyInAnyOrder("type", "from", "to");
        assertThat(params.get("type").path("in").asText()).isEqualTo("query");
        assertThat(params.get("type").path("required").asBoolean(false)).isFalse();
        assertThat(params.get("type").path("schema").path("type").asText()).isEqualTo("integer");
        assertThat(params.get("from").path("in").asText()).isEqualTo("query");
        assertThat(params.get("from").path("required").asBoolean(false)).isFalse();
        assertThat(params.get("from").path("schema").path("type").asText()).isEqualTo("string");
        assertThat(params.get("from").path("schema").path("format").asText()).isEqualTo("date-time");
        assertThat(params.get("to").path("in").asText()).isEqualTo("query");
        assertThat(params.get("to").path("required").asBoolean(false)).isFalse();
        assertThat(params.get("to").path("schema").path("type").asText()).isEqualTo("string");
        assertThat(params.get("to").path("schema").path("format").asText()).isEqualTo("date-time");

        // schema：字段名与声明序逐字对齐 provider swagger（type/weekStart/count）
        assertPropertyOrder("AiplatformSafetyRecordWeeklyCountResponse", "type", "weekStart", "count");
        // JSON 类型：type integer（admin Integer 出 int32；provider 枚举 swagger 省略 format——同为 JSON number）、
        // weekStart string/date、count integer/int64（BigInteger JSON number，不落 ToStringSerializer）
        assertPropertyType("AiplatformSafetyRecordWeeklyCountResponse", "type", "integer", "int32");
        assertPropertyType("AiplatformSafetyRecordWeeklyCountResponse", "weekStart", "string", "date");
        assertPropertyType("AiplatformSafetyRecordWeeklyCountResponse", "count", "integer", "int64");

        // 字段自描述
        assertThat(property("AiplatformSafetyRecordWeeklyCountResponse", "type")
                .path("description").asText(""))
                .contains("1=用户的话被挡下").contains("4=供应商不支持所以没审核");
        assertThat(property("AiplatformSafetyRecordWeeklyCountResponse", "weekStart")
                .path("description").asText(""))
                .contains("UTC").contains("周一");
        assertThat(property("AiplatformSafetyRecordWeeklyCountResponse", "count")
                .path("description").asText(""))
                .contains("int64 JSON number");
    }

    // ---------- 装载 ----------
    private JsonNode apiDocs() throws Exception {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "http://localhost:" + port + "/v3/api-docs", String.class);
        assertThat(response.getStatusCode()).as("api-docs 应可匿名拉取：%s", response.getBody())
                .isEqualTo(HttpStatus.OK);
        return objectMapper.readTree(response.getBody());
    }

    private JsonNode schemas() throws Exception {
        JsonNode schemas = apiDocs().path("components").path("schemas");
        assertThat(schemas.isObject()).as("api-docs 应含 components.schemas").isTrue();
        return schemas;
    }

    @Test
    @DisplayName("swagger 契约：保持运行开关单写端点（#159）描述自描述（开关语义/失败族 4109~4112 与 4001/幂等/正在启动/操作者透传）＋清单 keepRunning 查询参数与三处读面 schema 字段声明序类型逐字对齐 provider")
    void given_keepRunningEndpoint_when_readOperationsAndSchemas_then_descriptionsAndSchemasMirrorProvider()
            throws Exception {
        JsonNode paths = apiDocs().path("paths");
        String path = "/api/admin/aiplatform/projects/{id}/keep-running";

        // 单写端点 PUT-only
        assertThat(paths.path(path).fieldNames()).toIterable()
                .as("保持运行开关路径的 HTTP 方法").containsExactly("put");
        JsonNode op = paths.path(path).path("put");
        assertThat(op.isMissingNode()).as("api-docs 应含保持运行开关端点").isFalse();
        assertThat(op.path("summary").asText(""))
                .contains("保持运行").contains("项目详情").contains("透传 aiplatform");
        assertThat(op.path("description").asText(""))
                .contains("自动休眠").contains("自动封存")
                .contains("正在启动").contains("keepRunningStarting")
                .contains("异步唤醒")
                .contains("关闭即恢复正常回收")
                .contains("enabled 必填").contains("无缺省翻转语义")
                .contains("至多 200 字").contains("空白归一 null")
                .contains("X-User-Id/X-User-Name")
                .contains("PRJ_109").contains("4109")
                .contains("PRJ_110").contains("4110")
                .contains("PRJ_111").contains("4111")
                .contains("PRJ_112").contains("4112")
                .contains("PRJ_001").contains("4001")
                .contains("幂等")
                .contains("保持原打开时间")
                .contains("操作记录")
                .contains("不额外收紧校验")
                .contains("PUT");
        assertThat(pathParameter(op, "id").path("type").asText()).isEqualTo("string");

        // 清单查询参数新增 keepRunning（query、可缺省、boolean），#164 起改七维：删 externalId，
        // 增 ownerAccountId/keyword/containerStatus
        JsonNode listOp = paths.path("/api/admin/aiplatform/projects").path("get");
        assertThat(listOp.path("summary").asText("")).contains("七维检索");
        assertThat(listOp.path("description").asText(""))
                .contains("keepRunning")
                .contains("true=只看开着")
                .contains("false=只看关闭")
                .contains("ownerAccountId")
                .contains("keyword")
                .contains("containerStatus")
                .contains("previewUrl")
                .contains("ownerKind")
                .contains("externalId 参数已随平台最终契约删除");
        Map<String, JsonNode> listParams = MapUtil.newHashMap();
        listOp.path("parameters").forEach(p -> listParams.put(p.path("name").asText(), p));
        assertThat(listParams).containsKey("keepRunning");
        assertThat(listParams.get("keepRunning").path("in").asText()).isEqualTo("query");
        assertThat(listParams.get("keepRunning").path("required").asBoolean(false)).isFalse();
        assertThat(listParams.get("keepRunning").path("schema").path("type").asText()).isEqualTo("boolean");
        assertThat(listParams).containsKeys("ownerAccountId", "keyword", "containerStatus");
        assertThat(listParams.get("containerStatus").path("schema").path("type").asText()).isEqualTo("integer");
        assertThat(listParams.get("ownerAccountId").path("schema").path("type").asText()).isEqualTo("string");
        assertThat(listParams.get("keyword").path("schema").path("type").asText()).isEqualTo("string");
        assertThat(listParams).doesNotContainKey("externalId");

        // 项目清单行 schema（#748 平台最终契约）：归属人四字段居前、previewUrl/containerStatus 三件居末
        assertPropertyOrder("AiplatformProjectSummaryResponse",
                "id", "name", "ownerAccountId", "ownerKind", "ownerKindName", "ownerDisplayName",
                "type", "typeName",
                "status", "statusName", "archived", "createdAt", "updatedAt", "keepRunning",
                "previewUrl", "containerStatus", "containerStatusName");
        assertPropertyType("AiplatformProjectSummaryResponse", "keepRunning", "boolean", "");
        assertPropertyType("AiplatformProjectSummaryResponse", "ownerAccountId", "string", "");
        assertPropertyType("AiplatformProjectSummaryResponse", "ownerKind", "integer", "int32");
        assertPropertyType("AiplatformProjectSummaryResponse", "ownerKindName", "string", "");
        assertPropertyType("AiplatformProjectSummaryResponse", "ownerDisplayName", "string", "");
        assertPropertyType("AiplatformProjectSummaryResponse", "previewUrl", "string", "");
        assertPropertyType("AiplatformProjectSummaryResponse", "containerStatus", "integer", "int32");
        assertPropertyType("AiplatformProjectSummaryResponse", "containerStatusName", "string", "");
        assertThat(property("AiplatformProjectSummaryResponse", "previewUrl")
                .path("description").asText("")).contains("不探测容器").contains("不触发唤醒");
        assertThat(property("AiplatformProjectSummaryResponse", "containerStatus")
                .path("description").asText("")).contains("1=未生成").contains("6=异常");
        assertThat(property("AiplatformProjectSummaryResponse", "ownerKind")
                .path("description").asText("")).contains("1=账号").contains("2=访客");

        // 项目详情 schema：保持运行四件后接 previewUrl/containerStatus/containerStatusName（声明序对齐 provider swagger）
        assertPropertyOrder("AiplatformProjectDetailResponse",
                "id", "name", "ownerAccountId", "ownerKind", "ownerKindName", "ownerDisplayName", "workspaceId",
                "type", "typeName", "status", "statusName", "archived",
                "createdAt", "updatedAt", "prdProducedAt", "generatedAt",
                "activeOrder", "latestOrder", "costSummary", "needsUserSupplement",
                "keepRunning", "keepRunningNote", "keepRunningEnabledAt", "keepRunningStarting",
                "previewUrl", "containerStatus", "containerStatusName");
        assertPropertyType("AiplatformProjectDetailResponse", "keepRunning", "boolean", "");
        assertPropertyType("AiplatformProjectDetailResponse", "keepRunningNote", "string", "");
        assertPropertyType("AiplatformProjectDetailResponse", "keepRunningEnabledAt", "string", "date-time");
        assertPropertyType("AiplatformProjectDetailResponse", "keepRunningStarting", "boolean", "");
        assertPropertyType("AiplatformProjectDetailResponse", "ownerAccountId", "string", "");
        assertPropertyType("AiplatformProjectDetailResponse", "ownerKind", "integer", "int32");
        assertPropertyType("AiplatformProjectDetailResponse", "ownerKindName", "string", "");
        assertPropertyType("AiplatformProjectDetailResponse", "ownerDisplayName", "string", "");
        assertPropertyType("AiplatformProjectDetailResponse", "previewUrl", "string", "");
        assertPropertyType("AiplatformProjectDetailResponse", "containerStatus", "integer", "int32");
        assertPropertyType("AiplatformProjectDetailResponse", "containerStatusName", "string", "");
        assertThat(property("AiplatformProjectDetailResponse", "keepRunning")
                .path("description").asText("")).contains("保持运行").contains("自动休眠");
        assertThat(property("AiplatformProjectDetailResponse", "keepRunningStarting")
                .path("description").asText("")).contains("正在启动");

        // 写命令体 schema：enabled/note 声明序与类型
        assertPropertyOrder("AiplatformKeepRunningToggleCommand", "enabled", "note");
        assertPropertyType("AiplatformKeepRunningToggleCommand", "enabled", "boolean", "");
        assertPropertyType("AiplatformKeepRunningToggleCommand", "note", "string", "");

        // 沙箱所属项目引用 schema：keepRunning boolean 居末
        assertPropertyOrder("ProjectRef", "projectId", "name", "archived", "keepRunning");
        assertPropertyType("ProjectRef", "keepRunning", "boolean", "");
    }

    @Test
    @DisplayName("swagger 契约：项目「保持运行」操作记录读口（#164）描述自描述＋分页查询参数＋行 schema 声明序类型；沙箱清单 projectId 筛选参数")
    void given_keepRunningActionsEndpoint_when_readOperationsAndSchemas_then_descriptionsAndSchemasMirrorProvider()
            throws Exception {
        JsonNode paths = apiDocs().path("paths");
        String path = "/api/admin/aiplatform/projects/{id}/keep-running-actions";

        // 读口 GET-only
        assertThat(paths.path(path).fieldNames()).toIterable()
                .as("保持运行操作记录路径的 HTTP 方法").containsExactly("get");
        JsonNode op = paths.path(path).path("get");
        assertThat(op.isMissingNode()).as("api-docs 应含保持运行操作记录端点").isFalse();
        assertThat(op.path("summary").asText(""))
                .contains("保持运行").contains("操作记录").contains("新在前").contains("透传 aiplatform");
        assertThat(op.path("description").asText(""))
                .contains("1=打开").contains("2=关闭")
                .contains("actionName").contains("note")
                .contains("operatorId").contains("operatorName").contains("actedAt")
                .contains("page 1 基").contains("size 缺省 20")
                .contains("PRJ_001").contains("4001")
                .contains("只读");
        assertThat(pathParameter(op, "id").path("type").asText()).isEqualTo("string");
        Map<String, JsonNode> opParams = MapUtil.newHashMap();
        op.path("parameters").forEach(p -> opParams.put(p.path("name").asText(), p));
        assertThat(opParams).containsKeys("id", "page", "size");
        assertThat(opParams.get("page").path("in").asText()).isEqualTo("query");
        assertThat(opParams.get("size").path("in").asText()).isEqualTo("query");

        // 行 schema：声明序与类型对齐平台 BackofficeKeepRunningActionResponse
        assertPropertyOrder("AiplatformKeepRunningActionResponse",
                "id", "action", "actionName", "note", "operatorId", "operatorName", "actedAt");
        assertPropertyType("AiplatformKeepRunningActionResponse", "id", "string", "");
        assertPropertyType("AiplatformKeepRunningActionResponse", "action", "integer", "int32");
        assertPropertyType("AiplatformKeepRunningActionResponse", "actionName", "string", "");
        assertPropertyType("AiplatformKeepRunningActionResponse", "note", "string", "");
        assertPropertyType("AiplatformKeepRunningActionResponse", "operatorId", "string", "");
        assertPropertyType("AiplatformKeepRunningActionResponse", "operatorName", "string", "");
        assertPropertyType("AiplatformKeepRunningActionResponse", "actedAt", "string", "date-time");
        assertThat(property("AiplatformKeepRunningActionResponse", "action")
                .path("description").asText("")).contains("1=打开").contains("2=关闭");

        // 沙箱清单查询参数新增 projectId（query、可缺省、string，精确筛选）
        JsonNode workspaceList = paths.path("/api/admin/aiplatform/workspaces").path("get");
        Map<String, JsonNode> workspaceParams = MapUtil.newHashMap();
        workspaceList.path("parameters").forEach(p -> workspaceParams.put(p.path("name").asText(), p));
        assertThat(workspaceParams).containsKey("projectId");
        assertThat(workspaceParams.get("projectId").path("in").asText()).isEqualTo("query");
        assertThat(workspaceParams.get("projectId").path("required").asBoolean(false)).isFalse();
        assertThat(workspaceParams.get("projectId").path("schema").path("type").asText()).isEqualTo("string");
        assertThat(workspaceList.path("description").asText("")).contains("projectId").contains("空清单 200");
    }

    @Test
    @DisplayName("swagger 契约：#165 订单/合同/生产/成本/统计/知识/标注/素材/飞轮——归属人四字段、projectName 补全与 keyword 筛选（描述、查询参数、schema 声明序类型逐字对齐 provider）")
    void given_ticket165ReadSurfaces_when_readOperationsAndSchemas_then_newContractMirrored() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 1) 订单清单/详情：五维检索（删 externalId、增 ownerAccountId/keyword）；归属人四字段（去 ownerExternalId）
        JsonNode orders = paths.path("/api/admin/aiplatform/orders").path("get");
        assertThat(orders.path("summary").asText("")).contains("五维检索");
        assertThat(orders.path("description").asText(""))
                .contains("ownerAccountId").contains("keyword")
                .contains("不匹配登录标识")
                .contains("externalId 参数已随平台最终契约删除")
                .contains("ownerKind").contains("ownerKindName");
        Map<String, JsonNode> orderParams = MapUtil.newHashMap();
        orders.path("parameters").forEach(p -> orderParams.put(p.path("name").asText(), p));
        assertThat(orderParams).containsKeys(
                "status", "createdFrom", "createdTo", "ownerAccountId", "orderId", "keyword", "page", "size");
        assertThat(orderParams).doesNotContainKey("externalId");
        assertThat(orderParams.get("ownerAccountId").path("schema").path("type").asText()).isEqualTo("string");
        assertThat(orderParams.get("keyword").path("schema").path("type").asText()).isEqualTo("string");
        assertThat(orderParams.get("keyword").path("in").asText()).isEqualTo("query");
        assertThat(orderParams.get("keyword").path("required").asBoolean(false)).isFalse();
        assertThat(paths.path("/api/admin/aiplatform/orders/{id}").path("get").path("description").asText(""))
                .contains("归属人四字段").contains("ownerKindName");

        assertPropertyOrder("AiplatformOrderSummaryResponse",
                "id", "projectId", "projectName",
                "ownerAccountId", "ownerKind", "ownerKindName", "ownerDisplayName",
                "status", "statusName", "deliverableType", "deliverableTypeName",
                "amount", "currency", "createdAt", "quotedAt");
        assertPropertyOrder("AiplatformOrderDetailResponse",
                "id", "projectId", "projectName",
                "ownerAccountId", "ownerKind", "ownerKindName", "ownerDisplayName",
                "status", "statusName", "deliverableType", "deliverableTypeName",
                "prdVersionNo", "demoVersionNo", "confirmedVersionNo",
                "amount", "currency", "note",
                "scopeDeliverables", "scopeAcceptance", "scopeTimeline",
                "priceEntries", "prdSnapshot",
                "createdAt", "quotedAt", "paidAt", "archivedAt",
                "archiveOperatorId", "archiveOperatorName",
                "cancelledAt", "cancelReason", "cancelOperatorId", "cancelOperatorName");
        for (String schema : List.of("AiplatformOrderSummaryResponse", "AiplatformOrderDetailResponse")) {
            assertThat(schemas().path(schema).path("properties").has("ownerExternalId"))
                    .as("%s.ownerExternalId 已随平台最终契约删除", schema).isFalse();
            assertPropertyType(schema, "ownerAccountId", "string", "");
            assertPropertyType(schema, "ownerKind", "integer", "int32");
            assertPropertyType(schema, "ownerKindName", "string", "");
            assertPropertyType(schema, "ownerDisplayName", "string", "");
            assertThat(property(schema, "ownerKind").path("description").asText(""))
                    .contains("1=账号").contains("2=访客");
            assertThat(property(schema, "ownerDisplayName").path("description").asText(""))
                    .contains("访客");
        }

        // 2) 合同清单/详情：keyword 检索；清单行与详情顶层 projectId/projectName；不新增订单号字段
        JsonNode contracts = paths.path("/api/admin/aiplatform/contracts").path("get");
        assertThat(contracts.path("summary").asText("")).contains("五维检索");
        assertThat(contracts.path("description").asText(""))
                .contains("keyword").contains("合同号、项目名或所属用户显示名包含匹配")
                .contains("不匹配登录标识")
                .contains("orderId 即订单号").contains("不另设订单号字段");
        Map<String, JsonNode> contractParams = MapUtil.newHashMap();
        contracts.path("parameters").forEach(p -> contractParams.put(p.path("name").asText(), p));
        assertThat(contractParams).containsKeys(
                "status", "createdFrom", "createdTo", "orderId", "contractNo", "keyword", "page", "size");
        assertThat(contractParams).doesNotContainKey("orderNo");
        assertThat(contractParams.get("keyword").path("schema").path("type").asText()).isEqualTo("string");
        assertThat(paths.path("/api/admin/aiplatform/contracts/{id}").path("get").path("description").asText(""))
                .contains("顶层所属项目两件").contains("orderId 即订单号");
        assertPropertyOrder("AiplatformContractSummaryResponse",
                "id", "contractNo", "orderId", "projectId", "projectName",
                "status", "statusName", "version", "amount", "currency", "createdAt");
        assertPropertyOrder("AiplatformContractDetailResponse",
                "projectId", "projectName", "contract", "prdSnapshot", "transitions");
        for (String schema : List.of("AiplatformContractSummaryResponse", "AiplatformContractDetailResponse")) {
            assertPropertyType(schema, "projectId", "string", "");
            assertPropertyType(schema, "projectName", "string", "");
        }
        assertThat(schemas().path("AiplatformContractSummaryResponse").path("properties").has("orderNo")).isFalse();
        assertThat(schemas().path("AiplatformContractResponse").path("properties").has("orderNo")).isFalse();

        // 3) 生产承接：补 projectName（缺档 null）
        assertThat(paths.path("/api/admin/aiplatform/projects/{projectId}/production-handoff").path("get")
                .path("description").asText("")).contains("projectName").contains("缺档为 null");
        assertPropertyOrder("AiplatformProductionHandoffResponse",
                "id", "projectId", "orderId", "projectName", "status", "statusName",
                "contact", "nextStep", "progressNote", "estimatedStartAt", "createdAt", "transitions");
        assertPropertyType("AiplatformProductionHandoffResponse", "projectName", "string", "");

        // 4) 成本项目清单：projectName 行字段＋keyword 项目名包含匹配
        JsonNode costProjects = paths.path("/api/admin/aiplatform/costs/projects").path("get");
        assertThat(costProjects.path("description").asText(""))
                .contains("projectName").contains("keyword 项目名包含匹配");
        Map<String, JsonNode> costParams = MapUtil.newHashMap();
        costProjects.path("parameters").forEach(p -> costParams.put(p.path("name").asText(), p));
        assertThat(costParams).containsKeys("from", "to", "keyword", "page", "size");
        assertThat(costParams.get("keyword").path("schema").path("type").asText()).isEqualTo("string");
        assertThat(costParams.get("keyword").path("in").asText()).isEqualTo("query");
        assertPropertyOrder("AiplatformProjectCostResponse",
                "projectId", "projectName", "total", "cost", "allUnpriced", "byBucket");
        assertPropertyType("AiplatformProjectCostResponse", "projectName", "string", "");
        assertThat(property("AiplatformProjectCostResponse", "projectName").path("description").asText(""))
                .contains("项目缺档").contains("null").contains("不报错");

        // 5) 生成过程统计：run-records/errors rows[].byProject[] 补 projectName
        JsonNode errors = paths.path("/api/admin/aiplatform/run-records/errors").path("get");
        assertThat(errors.path("description").asText("")).contains("projectName").contains("缺档为");
        assertPropertyOrder("ProjectCount", "projectId", "projectName", "count");
        assertPropertyType("ProjectCount", "projectId", "integer", "int64");
        assertPropertyType("ProjectCount", "projectName", "string", "");
        assertPropertyType("ProjectCount", "count", "integer", "int64");

        // 6) 知识命中：knowledge-retrievals 行补 projectName
        JsonNode retrievals = paths.path("/api/admin/aiplatform/knowledge-retrievals").path("get");
        assertThat(retrievals.path("description").asText("")).contains("projectName");
        assertPropertyOrder("AiplatformKnowledgeRetrievalResponse",
                "id", "projectId", "projectName", "recordedAt", "degraded", "hits");
        assertPropertyType("AiplatformKnowledgeRetrievalResponse", "projectName", "string", "");
        assertThat(property("AiplatformKnowledgeRetrievalResponse", "projectName").path("description").asText(""))
                .contains("项目缺档").contains("null");

        // 7) 数据标注：队列 keyword（标题包含匹配）＋行/详情 projectName（保留 sourceProjectName）
        JsonNode drafts = paths.path("/api/admin/aiplatform/sediment-drafts").path("get");
        assertThat(drafts.path("description").asText(""))
                .contains("keyword").contains("标题包含匹配").contains("projectName");
        Map<String, JsonNode> draftParams = MapUtil.newHashMap();
        drafts.path("parameters").forEach(p -> draftParams.put(p.path("name").asText(), p));
        assertThat(draftParams).containsKeys("projectId", "kind", "status", "keyword", "page", "size");
        assertThat(draftParams.get("keyword").path("schema").path("type").asText()).isEqualTo("string");
        assertThat(draftParams.get("keyword").path("in").asText()).isEqualTo("query");
        assertPropertyOrder("AiplatformSedimentDraftSummaryResponse",
                "id", "kind", "title", "summary", "slot", "projectId", "projectName", "runId",
                "sourceProjectName", "sourceVersionNo", "sourceCommitHash", "sourceSentence",
                "scanVerdict", "status", "statusName", "createdAt");
        assertPropertyOrder("AiplatformSedimentDraftDetailResponse",
                "id", "kind", "title", "summary", "slot", "projectId", "projectName", "runId",
                "sourceProjectName", "sourceVersionNo", "sourceCommitHash", "sourceSentence",
                "scanVerdict", "status", "statusName", "createdAt",
                "content", "payload", "scanFindings",
                "operatorId", "operatorName", "reviewedAt", "rejectReason");
        for (String schema : List.of("AiplatformSedimentDraftSummaryResponse",
                "AiplatformSedimentDraftDetailResponse")) {
            assertPropertyType(schema, "projectName", "string", "");
            assertThat(schemas().path(schema).path("properties").has("sourceProjectName"))
                    .as("%s 保留 sourceProjectName 与 projectName 并存", schema).isTrue();
            assertThat(property(schema, "projectName").path("description").asText(""))
                    .contains("sourceProjectName");
        }

        // 8) 知识素材：materials 新增 keyword（标题包含匹配）
        JsonNode materials = paths.path("/api/admin/aiplatform/materials").path("get");
        assertThat(materials.path("summary").asText("")).contains("四维过滤");
        assertThat(materials.path("description").asText("")).contains("keyword").contains("标题包含匹配");
        Map<String, JsonNode> materialParams = MapUtil.newHashMap();
        materials.path("parameters").forEach(p -> materialParams.put(p.path("name").asText(), p));
        assertThat(materialParams).containsKeys("status", "sunkFrom", "sunkTo", "projectId", "keyword", "page", "size");
        assertThat(materialParams.get("keyword").path("schema").path("type").asText()).isEqualTo("string");
        assertThat(materialParams.get("keyword").path("in").asText()).isEqualTo("query");

        // 9) 飞轮三个数：flywheel-stats 新增 keyword（项目名包含匹配；total/summary 按筛选后项目口径）
        JsonNode flywheel = paths.path("/api/admin/aiplatform/flywheel-stats").path("get");
        assertThat(flywheel.path("description").asText(""))
                .contains("keyword 项目名包含匹配").contains("按筛选后项目口径");
        Map<String, JsonNode> flywheelParams = MapUtil.newHashMap();
        flywheel.path("parameters").forEach(p -> flywheelParams.put(p.path("name").asText(), p));
        assertThat(flywheelParams).containsKeys("keyword", "page", "size");
        assertThat(flywheelParams.get("keyword").path("schema").path("type").asText()).isEqualTo("string");
        assertThat(flywheelParams.get("keyword").path("in").asText()).isEqualTo("query");
        assertThat(flywheelParams.get("keyword").path("required").asBoolean(false)).isFalse();
        assertPropertyOrder("ProjectRow", "projectId", "projectName", "modificationRounds",
                "missedRounds", "hitCount", "latestHitAt", "hasHit");
    }

    @Test
    @DisplayName("swagger 契约：工作台待办聚合总览（#166）——登录即可/无新码/按读码过滤块/降级记录自描述；六类块、入口、错误信封与嵌套 schema 声明序类型")
    void given_ticket166WorkbenchOverview_when_readOperationsAndSchemas_then_shapesSelfDescribed() throws Exception {
        JsonNode paths = apiDocs().path("paths");

        // 1) 单读口 GET-only、无查询参数/请求体；登录即可（无新权限码）、按调用者读码过滤、来源不可用降级
        String path = "/api/admin/aiplatform/workbench/overview";
        assertThat(paths.path(path).fieldNames()).toIterable()
                .as("工作台总览路径的 HTTP 方法").containsExactly("get");
        JsonNode op = paths.path(path).path("get");
        assertThat(op.isMissingNode()).as("api-docs 应含工作台总览端点").isFalse();
        assertThat(op.path("summary").asText(""))
                .contains("工作台").contains("待办聚合").contains("登录即可").contains("读码");
        assertThat(op.path("description").asText(""))
                .contains("待核验付款凭证").contains("payment-nodes/pending").contains("payment:read")
                .contains("待审核数据标注").contains("sediment-drafts?status=1").contains("sediment-draft:read")
                .contains("供应商余额告警").contains("balance-alerts").contains("provider-account:read")
                .contains("资源异常").contains("resources/overview").contains("无主").contains("在册失联")
                .contains("resource:read")
                .contains("保持运行启动中项目").contains("keepRunning=true&containerStatus=2")
                .contains("project:read")
                .contains("处理中合同/订单").contains("status=1,2,3")
                .contains("contract:read").contains("order:read")
                .contains("登录即可访问，无新权限码").contains("未登录 401")
                .contains("按调用者读码过滤块").contains("无对应读码的块字段不出现")
                .contains("超管").contains("bypass")
                .contains("降级并记录").contains("degraded=true").contains("httpStatus/code/message")
                .contains("原样不映射").contains("warn").contains("缺测≠零");
        assertThat(op.path("parameters").isMissingNode() || op.path("parameters").isEmpty()).isTrue();
        assertThat(op.path("requestBody").isMissingNode()).isTrue();

        // 2) 顶层响应 schema：聚合时刻＋六类块按固定声明序（无权限块经 NON_NULL 省略）
        assertPropertyOrder("AiplatformWorkbenchOverviewResponse",
                "generatedAt", "pendingPaymentVouchers", "pendingSedimentDrafts",
                "providerBalanceAlerts", "resourceAnomalies", "keepRunningStartingProjects",
                "inProgressContractsOrders");
        assertPropertyType("AiplatformWorkbenchOverviewResponse", "generatedAt", "string", "date-time");
        for (String blockField : List.of("pendingPaymentVouchers", "pendingSedimentDrafts",
                "providerBalanceAlerts", "resourceAnomalies", "keepRunningStartingProjects",
                "inProgressContractsOrders")) {
            assertThat(property("AiplatformWorkbenchOverviewResponse", blockField).isMissingNode())
                    .as("AiplatformWorkbenchOverviewResponse.%s 应在场", blockField).isFalse();
        }
        assertThat(property("AiplatformWorkbenchOverviewResponse", "generatedAt")
                .path("description").asText("")).contains("聚合时刻");

        // 3) 单来源块 schema：统一五件（degraded/count/entry/items/error）
        for (String schema : List.of("PendingPaymentVouchersBlock", "PendingSedimentDraftsBlock",
                "ProviderBalanceAlertsBlock", "KeepRunningStartingProjectsBlock",
                "InProgressContractsPart", "InProgressOrdersPart")) {
            assertPropertyOrder(schema, "degraded", "count", "entry", "items", "error");
            assertPropertyType(schema, "degraded", "boolean", "");
            assertPropertyType(schema, "count", "integer", "int64");
            assertThat(property(schema, "degraded").path("description").asText(""))
                    .contains("来源不可用").contains("error");
            assertThat(property(schema, "count").path("description").asText("")).contains("降级时 null");
            assertThat(property(schema, "items").path("description").asText("")).contains("降级时 null");
            assertThat(property(schema, "error").isMissingNode()).isFalse();
            assertThat(property(schema, "entry").isMissingNode()).isFalse();
        }

        // 4) 资源异常块：五件＋四项分解；明细行三件
        assertPropertyOrder("ResourceAnomaliesBlock",
                "degraded", "count", "entry", "items",
                "orphanContainerCount", "orphanVolumeCount", "lostWorkspaceCount", "sampledAt", "error");
        assertPropertyType("ResourceAnomaliesBlock", "degraded", "boolean", "");
        assertPropertyType("ResourceAnomaliesBlock", "count", "integer", "int64");
        assertPropertyType("ResourceAnomaliesBlock", "orphanContainerCount", "integer", "int64");
        assertPropertyType("ResourceAnomaliesBlock", "orphanVolumeCount", "integer", "int64");
        assertPropertyType("ResourceAnomaliesBlock", "lostWorkspaceCount", "integer", "int64");
        assertPropertyType("ResourceAnomaliesBlock", "sampledAt", "string", "date-time");
        assertThat(property("ResourceAnomaliesBlock", "count").path("description").asText(""))
                .contains("无主容器").contains("无主卷").contains("在册失联").contains("缺测≠零");
        assertThat(property("ResourceAnomaliesBlock", "orphanContainerCount").path("description").asText(""))
                .contains("从未采样").contains("缺测≠零");
        assertPropertyOrder("ResourceAnomalyItem", "kind", "kindName", "count");
        assertPropertyType("ResourceAnomalyItem", "kind", "integer", "int32");
        assertPropertyType("ResourceAnomalyItem", "kindName", "string", "");
        assertPropertyType("ResourceAnomalyItem", "count", "integer", "int64");
        assertThat(property("ResourceAnomalyItem", "kind").path("description").asText(""))
                .contains("1=无主容器").contains("2=无主卷").contains("3=在册失联");

        // 5) 处理中合同/订单块：degraded/count/error/contracts/orders；两子块与各自入口
        assertPropertyOrder("InProgressContractsOrdersBlock",
                "degraded", "count", "error", "contracts", "orders");
        assertPropertyType("InProgressContractsOrdersBlock", "degraded", "boolean", "");
        assertPropertyType("InProgressContractsOrdersBlock", "count", "integer", "int64");
        assertThat(property("InProgressContractsOrdersBlock", "count").path("description").asText(""))
                .contains("任一已含子块降级则 null");
        assertThat(property("InProgressContractsOrdersBlock", "contracts").isMissingNode()).isFalse();
        assertThat(property("InProgressContractsOrdersBlock", "orders").isMissingNode()).isFalse();
        assertThat(property("InProgressContractsPart", "entry").isMissingNode()).isFalse();
        assertThat(property("InProgressOrdersPart", "entry").isMissingNode()).isFalse();

        // 6) 跳转入口与降级错误信封（下游错误原样：httpStatus/code/message）
        assertPropertyOrder("WorkbenchEntry", "routePath", "query");
        assertPropertyType("WorkbenchEntry", "routePath", "string", "");
        assertPropertyType("WorkbenchEntry", "query", "object", "");
        assertThat(property("WorkbenchEntry", "routePath").path("description").asText(""))
                .contains("admin-web").contains("route_path").contains("待核验付款清单");
        assertPropertyOrder("WorkbenchUpstreamError", "httpStatus", "code", "message");
        assertPropertyType("WorkbenchUpstreamError", "httpStatus", "integer", "int32");
        assertPropertyType("WorkbenchUpstreamError", "code", "integer", "int32");
        assertPropertyType("WorkbenchUpstreamError", "message", "string", "");
        assertThat(property("WorkbenchUpstreamError", "httpStatus").path("description").asText(""))
                .contains("下游 HTTP 状态").contains("原样");
        assertThat(property("WorkbenchUpstreamError", "code").path("description").asText(""))
                .contains("数字业务码").contains("不映射");
        assertThat(property("WorkbenchUpstreamError", "message").path("description").asText(""))
                .contains("原文");
    }

    @Test
    @DisplayName("swagger 契约：#169 写接口操作者必填 11 码——30 个写端点描述逐口写明缺任一 400 业务码与数字码，旧「缺头落空」口径清零")
    void given_ticket169OperatorRequiredCodes_when_readOperations_then_eachWriteEndpointDocumentsCode()
            throws Exception {
        JsonNode paths = apiDocs().path("paths");
        String root = "/api/admin/aiplatform";
        // 平台 #754/#755 回告第四节逐接口对应（11 码 / 30 个北向写端点；单价表上游开行口不建北向）
        List<String[]> mappings = List.of(
                new String[]{root + "/users/{accountId}/billing/grant", "BILL_028", "8028"},
                new String[]{root + "/users/{accountId}/billing/manual-topups", "BILL_028", "8028"},
                new String[]{root + "/users/{accountId}/billing/adjustments", "BILL_028", "8028"},
                new String[]{root + "/projects/{projectId}/billing/deduction-source", "BILL_028", "8028"},
                new String[]{root + "/billing/params/{paramKey}", "BILL_028", "8028"},
                new String[]{root + "/orders/{id}/quote", "ORD_048", "5048"},
                new String[]{root + "/orders/{id}/scope", "ORD_048", "5048"},
                new String[]{root + "/orders/{id}/cancel", "ORD_048", "5048"},
                new String[]{root + "/orders/{id}/retry-archive", "ORD_048", "5048"},
                new String[]{root + "/contracts/orders/{orderId}", "ORD_049", "5049"},
                new String[]{root + "/contracts/{id}/advance", "ORD_035", "5035"},
                new String[]{root + "/contracts/{id}/fail", "ORD_035", "5035"},
                new String[]{root + "/contracts/{id}/withdraw", "ORD_035", "5035"},
                new String[]{root + "/contracts/{id}/void", "ORD_035", "5035"},
                new String[]{root + "/contracts/{id}/sign", "ORD_035", "5035"},
                new String[]{root + "/contracts/{id}/record", "ORD_035", "5035"},
                new String[]{root + "/orders/{orderId}/payment-plan/nodes", "ORD_050", "5050"},
                new String[]{root + "/orders/{orderId}/payment-nodes/{nodeId}/verify", "ORD_043", "5043"},
                new String[]{root + "/orders/{orderId}/payment-nodes/{nodeId}/reject", "ORD_043", "5043"},
                new String[]{root + "/projects/{projectId}/production-handoff/update", "PRJ_059", "4059"},
                new String[]{root + "/projects/{projectId}/production-handoff/advance", "PRJ_059", "4059"},
                new String[]{root + "/projects/{projectId}/production-handoff/needs-user-supplement",
                        "PRJ_113", "4113"},
                new String[]{root + "/price-entries/{id}/reprice", "METER_023", "3023"},
                new String[]{root + "/price-entries/{id}/deactivate", "METER_023", "3023"},
                new String[]{root + "/time-band-rules", "METER_023", "3023"},
                new String[]{root + "/time-band-rules/{id}/rewindow", "METER_023", "3023"},
                new String[]{root + "/time-band-rules/{id}/deactivate", "METER_023", "3023"},
                new String[]{root + "/projects/{id}/reclaim", "PRJ_114", "4114"},
                new String[]{root + "/workspaces/{id}/reclaim", "WSP_020", "1020"},
                new String[]{root + "/resources/sweep", "WSP_020", "1020"});
        for (String[] mapping : mappings) {
            JsonNode op = paths.path(mapping[0]).path("post");
            assertThat(op.isMissingNode()).as("api-docs 应含写端点 %s", mapping[0]).isFalse();
            assertThat(op.path("description").asText(""))
                    .as("%s 应写明操作者必填 %s＝%s（缺任一 400）", mapping[0], mapping[1], mapping[2])
                    .contains(mapping[1]).contains(mapping[2])
                    .contains("缺任一").contains("400")
                    .doesNotContain("缺头落空");
        }
    }

    /** components.schemas.{schema}.properties.{field}（缺失即契约漂移，直接失败）。 */
    private JsonNode property(String schema, String field) throws Exception {
        JsonNode property = schemas().path(schema).path("properties").path(field);
        assertThat(property.isMissingNode())
                .as("api-docs 应含 %s.%s（缺 schema 视为契约漂移）", schema, field)
                .isFalse();
        return property;
    }

    /** 示例文本（值节点取文本、结构节点取 JSON 串；缺示例 = 空串）。 */
    private static String exampleText(JsonNode property) {
        JsonNode example = property.path("example");
        if (example.isMissingNode() || example.isNull()) {
            return "";
        }
        return example.isValueNode() ? example.asText() : example.toString();
    }

    /** schema 的字段名与声明序精确等于给定序列（多一件少一件换序都红——逐字对齐 provider swagger）。 */
    private void assertPropertyOrder(String schema, String... fields) throws Exception {
        assertThat(schemas().path(schema).path("properties").fieldNames())
                .as("%s 字段名与声明序", schema)
                .toIterable()
                .containsExactly(fields);
    }

    /** schema 字段的 JSON 类型与格式照实对齐 provider swagger（无格式传空串）。 */
    private void assertPropertyType(String schema, String field, String type, String format) throws Exception {
        JsonNode property = property(schema, field);
        assertThat(property.path("type").asText(null)).as("%s.%s type", schema, field).isEqualTo(type);
        assertThat(property.path("format").asText("")).as("%s.%s format", schema, field).isEqualTo(format);
    }

    /** 操作的路径参数节点（按名定位；缺失即契约漂移，直接失败）。 */
    private static JsonNode pathParameter(JsonNode operation, String name) {
        for (JsonNode parameter : operation.path("parameters")) {
            if (name.equals(parameter.path("name").asText()) && "path".equals(parameter.path("in").asText())) {
                return parameter.path("schema");
            }
        }
        throw new AssertionError("api-docs 操作缺路径参数 " + name + "（契约漂移）");
    }
}
