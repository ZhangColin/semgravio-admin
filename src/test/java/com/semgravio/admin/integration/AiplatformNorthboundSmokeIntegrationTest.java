package com.semgravio.admin.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestMapping;

import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformAccountController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformAgentConfigController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformAgentToolController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformBillingController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformContractController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformCostController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformFlywheelController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformKnowledgeController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformRunRecordController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformCapabilityConfigController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformSafetyRecordController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformMaterialController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformProviderAccountController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformModelConfigCandidateController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformModelConfigController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformOrderController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformPaymentController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformProductionController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformPriceEntryController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformProjectController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformSedimentDraftController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformResourceController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformTimeBandRuleController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformSkillController;
import com.semgravio.admin.aiplatform.endpoints.controller.AiplatformWorkspaceController;
import com.cartisan.security.annotation.RequirePermission;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * aiplatform BFF 北向全量冒烟复核（issue #72 T10 六域收口、#80–#85 技能线 T1–T6
 * 逐票扩入 15 端点、#86 七域收口、#90 指派双头预检——技能域第 16 端点〔#140 退役〕、#92 草稿
 * 审核面——技能域第 17–20 端点〔#140 退役〕、#93 使用计数观测扩展追平——清单/详情增
 * loadCount/lastLoadedAt、详情另增 resources scripts/ 资源面（#261 观测面＋#253 漂移补齐；
 * 纯字段无新端点无新权限码，端点计数/码清单不变）、#96 设计能力线 T1——订单域设计资产包
 * 取件第 55 端点〔#140 退役；交付物类型字段对留存〕（镜像 provider #298）、#98 设计能力线 T3——成本域
 * 按张档位（镜像 provider #288，后随 #153 计费项改造改称 billingItem 第 6 档存量；纯字段无新端点
 * 无新权限码，端点计数/码清单不变）、#104 合同域 A1——清单/详情/创建重建三端点
 * （55→58）、#105 合同域 A2——六态推进写口 advance/fail/withdraw/void/sign/record
 * 六端点（58→64，35→41 码）、#106 付款核验域 A3——计划详情/节点录入/到账核验/打回/
 * 凭证二进制五端点（64→69，41→45 码）、#107 生产承接域 A4——承接详情/信息整组更新/
 * 两态推进/需用户补充置位四端点（69→73，45→49 码）、#108 订单域 A5——范围录入写口
 * POST orders/{id}/scope 一端点（73→74，49→50 码；既有四端点语义重对位与 V37 双版本/
 * scope 三段字段镜像为纯文档/纯字段——计数只动本端点）、#110 供应商账号域 B1——通道
 * CRUD/远端清单拉取/变更留痕七端点（74→81，50→54 码——spec #101 B 批；remote-models/
 * traces 复用 read）、#111 模型档位域 B2——档位 CRUD/变更留痕六端点（81→87，54→58 码
 * ——spec #101 B 批；traces 复用 read；#138 已整体替换为模型配置域 /model-configs 六端点，
 * 103/70 不变——改名不改数）、#112 agent-configs 档位化与边缘点 B3——边缘
 * 调用点读/写/留痕三端点（87→90，58 码不变——edge 复用 agent-config:read/update 两码
 * 零新码；同票 routingStrongModelId 字段对与 modelId 档位键语义为纯字段/纯文档，计数只
 * 动三端点——#141 对接 aiplatform #660 第 2 节②后字段面重设：读 13／写 4／留痕 12、
 * 旧名 modelId 改 modelConfigKey，端点/码数仍不变）、#124 沉淀草稿「数据标注」域——标注队列/详情/激活/拒绝/改标签五端点
 * （90→95，58→62 码——aiplatform #464 采集层人审口，知识域第二面；队列/详情两读端点
 * 复用 read、三键各一码）、#61 冒烟四项之「域内全端点」就绪态）。
 *
 * <p>十五域 103 端点合入后的收口审计（#128 资源面 95→97、62→64 码——aiplatform #489
 * 资源大盘＋手动清扫；#129 一键回收 97→99、64→66 码——aiplatform #490 项目级/工作区级
 * reclaim 同形回执、动刀类各一独立写码〔ADR-0045〕；#130 时段规则 99→103、66→70 码——
 * aiplatform #497／ADR-0044 峰谷 1/4：time-band-rules 清单/开行/原子改窗/停用四端点，
 * 一单 N 窗口＝一个版本，三写口各一码；#139 候选队列 103→108、70→73 码——aiplatform #559
 * ／#137 阶段 2：模型配置子资源 /model-configs/{configKey}/candidates 五端点〔清单/增/改/删/
 * 留痕〕，清单与留痕复用 model-config:read、三写口各一码 candidate:create/update/delete
 * ——候选误操作面与配置本体分权，无菜单叶；<strong>#140 退场包 108→102、73→70 码</strong>
 * ——aiplatform #660 第 1 节／#638／#611：技能草稿面 4〔原 #90/#92 两组〕＋指派预检 1＋设计
 * 资产包取件 1 六端点拆除，skill-draft 三码删除〔V28 清存量绑定行、叶 250 DELETE〕，预检与
 * design-package 原复用码零变动；<strong>#144 账户运营 102→107、70→75 码</strong>
 * ——aiplatform #535／#137 阶段 7：billing 赠送/手动充值录入/余额调整/扣减源调整/计费运营
 * 参数调整五写口，每写口一码 billing:grant/manual-topup/adjust/deduction-source/param，
 * 零读面无菜单叶；<strong>#145 飞轮/知识 107→110、75→77 码</strong>——aiplatform #643／#639
 * ／#137 阶段 8：flywheel-stats 飞轮三个数统计单读口＋knowledge-retrievals 命中留痕清单与
 * knowledge-health 向量服务健康两读口，flywheel:read 一码、knowledge:read 两读口共用一码，
 * 菜单叶 320/330 随 V29 种入），两条腿：</p>
 * <ul>
 *   <li><b>swagger 全量可见</b>：拉 {@code /v3/api-docs}（springdoc 真实输出），与反射扫描
 *       二十五个 controller 的映射注解派生的期望集<b>精确相等</b>（前缀 {@code /api/admin/aiplatform}
 *       下既不缺端点也不多端点，方法逐一路径一致——退场六路径自然不在集内）——admin-web 按
 *       api-docs 对接（spec #62 user story 35）的前提被钉死。期望集源自代码本身（单一事实源），
 *       端点计数 131 显式断言。</li>
 *   <li><b>权限注解与权限码清单一致</b>：每个北向映射方法恰一个 {@code @RequirePermission}；
 *       distinct 权限码集合 == 权限码清单（spec #62 十九码 + spec #79 技能线十一码
 *       read/install/disable/enable/uninstall/assign/update＋agent-config:read/update
 *       ＋agent-tool:read/toggle——留痕读面复用 read；#104 合同域 read/create 两码——清单/详情
 *       复用 read、创建重建独立 create；#105 合同域六态推进六写码 advance/fail/withdraw/void/sign/record——
 *       每写操作一码；#106 付款核验域 read/update-plan/verify/reject 四码——计划详情＋
 *       凭证直出复用 read、三写口各一码；#107 生产承接域 read/update/advance/supplement
 *       四码——详情读口一码、三写口各一码；#108 订单域 scope 一码——范围录入独立写口、
 *       与 quote/cancel/retry-archive 三写码互不串；#110 供应商账号域 read/create/
 *       update/delete 四码——清单/单行/远端清单拉取/留痕四读端点复用 read〔remote-models
 *       只读探测不动库〕、三写口各一码；#138 模型配置域 read/create/update/delete 四码
 *       ——清单/单行/留痕三读端点复用 read、三写口各一码，与通道四码互不串〔通道/配置
 *       分权〕；#139 候选队列 candidate:create/update/delete 三写码——清单/留痕两读端点复用
 *       model-config:read、三写口各一码，与配置三写码互不串〔候选误操作面与配置本体分权〕；
 *       #144 billing 五写码——账户运营五写口各一码〔赠送/手动充值录入/余额调整/扣减源调整/
 *       计费运营参数调整，零读面〕；#145 flywheel:read/knowledge:read 两读码——飞轮三个数
 *       读口一码、命中留痕与向量健康两读口共用一码〔同域同观测性质〕；
 *       #140 skill-draft 三码不再注册）。注解计数 == 110（一端点一码，
 *       无裸奔端点；预检与 design-package 原复用码随端点退场零变动）。与
 *       {@code AiplatformRbacEnforcementIntegrationTest}（运行期三态行为）
 *       互补——此处钉静态清单完整性，防后续增删端点时清单漂移。</li>
 * </ul>
 *
 * <p>纯反射部分不依赖种子/登录；swagger 部分走 {@code RANDOM_PORT} 真实 MVC（api-docs 不在
 * 认证拦截范围）。#61 冒烟四项中的签名负例三连归联调环境执行，本票只保证端点与注解齐备
 * （本类 + 既有 RBAC/BFF/wire 契约测试共同构成就绪态证据）。</p>
 *
 * @since 0.1.0
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AiplatformNorthboundSmokeIntegrationTest {

    /** spec #62 + #79 技能线 T1–T6 + #93 观测扩展（纯字段不加端点）+ #104 合同域 A1（清单/详情/创建重建三端点）+ #105 合同域 A2（六态推进六写口）+ #106 付款核验域 A3（计划详情/节点录入/核验/打回/凭证二进制五端点）+ #107 生产承接域 A4（详情/整组更新/两态推进/需用户补充四端点）+ #108 订单域 A5（范围录入写口一端点）+ #110 供应商账号域 B1（通道 CRUD＋远端清单拉取＋留痕七端点）+ #138 模型配置域（配置 CRUD＋留痕六端点——#137 阶段 1 替换 #111 模型档位域 B2 六端点，同数）+ #139 候选队列（模型配置子资源 /model-configs/{configKey}/candidates 清单/增/改/删/留痕五端点——#137 阶段 2，aiplatform #559；两读端点复用 model-config:read、三写口各一码，无菜单叶）+ #112 agent-configs 档位化与边缘点 B3（边缘调用点读/写/留痕三端点——复用 agent-config 两码零新码）+ #124 沉淀草稿「数据标注」域（标注队列/详情/激活/拒绝/改标签五端点——aiplatform #464 采集层人审口，知识域第二面）+ #128「资源面」（资源大盘 overview＋手动清扫 sweep 两端点——aiplatform #489 #473/ADR-0045 资源回收通道观测与手动处置面）+ #129「一键回收」（projects/{id}/reclaim＋workspaces/{id}/reclaim 两端点同形回执——aiplatform #490 #473/ADR-0045，动刀类各一独立写码）+ #130「时段规则」（time-band-rules 清单/开行/原子改窗/停用四端点——aiplatform #497／ADR-0044 峰谷 1/4，一单 N 窗口＝一个版本，三写口各一码）− #140 退场包（对接 aiplatform #660 第 1 节／#638／#611：技能草稿面 4＋指派预检 1＋设计资产包取件 1 六端点拆除，108→102——原 #90 预检、#92 草稿审核面、#96 design-package 三组退场）+ #144 账户运营（billing 赠送/手动充值录入/余额调整/扣减源调整/计费运营参数调整五写口——#137 阶段 7，aiplatform #535；每写口一码，零读面无菜单叶）+ #145 飞轮/知识（flywheel-stats 飞轮三个数统计单读口＋knowledge-retrievals 命中留痕清单与 knowledge-health 向量服务健康两读口——#137 阶段 8，aiplatform #643/#639；flywheel:read 一码、knowledge:read 两读口共用一码）+ #147 生成过程统计（run-records/projects/{projectId} 逐场列表＋daily/errors/time-breakdown/distributions/signals 五聚合口六端点——镜像 aiplatform #677/#682/#683；run-records:read 一码六口共用，菜单叶 340 随 V30 种入）+ #149 批次（#150 供应商账号改名——北向路径/权限码改名＋V31 叶 270 改名，零端点增减；#152 能力配置新域六端点＋四码＋V32 叶 350；#153 计费项改造——单价表/成本纯字段换；#154 模型配置输入模态——纯字段；#155 智能体配置内容安全开关＋生成上限——纯字段）+ #151 供应商账号余额提醒（balances/refresh post＋balance-alerts get＋balance-alert-settings get+put＋balance-alert-traces get＋{providerKey}/balance-threshold put 六端点——镜像 aiplatform #723；三新写码 provider-account:balance-refresh/balance-alert-settings/balance-threshold，三读口复用 provider-account:read，账号行 +8 余额字段，无新叶）+ #156 工具面生成内核行＋槽位写口（PUT /agent-tools/{slot}/{toolName} 新端点，镜像 aiplatform #721；旧 PUT /agent-tools/{toolName} 保留等价 main，两路径共用 agent-tool:toggle 零新码，GET 清单改 main＋executor 两行，无新码/叶/controller/迁移）+ #157 审核记录计数（GET /safety-records/weekly-counts 单读口，镜像 aiplatform #715；safety-record:read 一读码，V33 种叶 360）：二十五域 131 端点 = 订单 7 + 项目 11 + 沙箱 7 + 成本 4 + 单价表 3 + 素材 5 + 技能 10 + 智能体配置 6 + 工具面 3 + 账号 1 + 合同 9 + 付款 5 + 生产承接 4 + 供应商账号 13 + 模型配置 6 + 候选队列 5 + 数据标注 5 + 资源面 2 + 时段规则 4 + 账户运营 5 + 飞轮 1 + 知识观测 2 + 生成过程统计 6 + 能力配置 6 + 审核记录计数 1。 */
    private static final int EXPECTED_ENDPOINT_COUNT = 131;

    private static final String ROUTE_PREFIX = "/api/admin/aiplatform";

    private static final List<Class<?>> CONTROLLERS = List.of(
            AiplatformOrderController.class,
            AiplatformProjectController.class,
            AiplatformWorkspaceController.class,
            AiplatformCostController.class,
            AiplatformPriceEntryController.class,
            AiplatformMaterialController.class,
            AiplatformSkillController.class,
            AiplatformAgentConfigController.class,
            AiplatformAgentToolController.class,
            AiplatformAccountController.class,
            AiplatformContractController.class,
            AiplatformPaymentController.class,
            AiplatformProductionController.class,
            AiplatformProviderAccountController.class,
            AiplatformModelConfigController.class,
            AiplatformModelConfigCandidateController.class,
            AiplatformSedimentDraftController.class,
            AiplatformResourceController.class,
            AiplatformTimeBandRuleController.class,
            AiplatformBillingController.class,
            AiplatformFlywheelController.class,
            AiplatformKnowledgeController.class,
            AiplatformRunRecordController.class,
            AiplatformCapabilityConfigController.class,
            AiplatformSafetyRecordController.class);

    /** 权限码清单（87）：二十三读码（七域＋智能体配置＋工具面＋account＋合同＋付款＋生产承接＋模型供应商＋模型配置＋数据标注＋资源面＋飞轮＋知识观测＋生成过程统计＋能力配置＋审核记录计数）＋六十四写码（spec #62＋#79 技能线 T1 read/T2 四写码/T3 assign/T4 update/T5 agent-config:update/T6 agent-tool:read+toggle——留痕读面复用 agent-config:read；#104 合同域 read/create 两码——清单/详情复用 read、创建重建独立 create；#105 合同域六态推进六写码——每写操作一码；#106 付款核验域 read/update-plan/verify/reject 四码——计划详情＋凭证直出复用 read、三写口各一码；#107 生产承接域 read/update/advance/supplement 四码——详情读口一码、三写口各一码；#108 订单域 scope 一码——范围录入独立写口、与既有三写码互不串；#110 供应商账号域 read/create/update/delete 四码——清单/单行/远端清单拉取/留痕四读端点复用 read〔remote-models 只读探测不动库〕、三写口各一码；#138 模型配置域 read/create/update/delete 四码——#137 阶段 1 把 #111 的 model-tier 四码改名（V27 存量绑定码值 UPDATE，改名不改数），清单/单行/留痕三读端点复用 read、三写口各一码，读写不串写码互不串、与通道四码互不串〔通道/配置分权〕；#139 候选队列 candidate/create/update/delete 三写码——#137 阶段 2，清单/留痕两读端点复用 model-config:read 零新读码、三写口各一码，与配置三写码互不串〔候选误操作面与配置本体分权〕；#124「数据标注」域 read/activate/reject/relabel 四码——标注队列/详情两读端点复用 read、三键各一码，激活权/拒绝权/分诊权独立授受；#128「资源面」resource:read/sweep 两码——大盘读口一码、清扫动刀写码一码〔观测权与动刀权分权〕；#130「时段规则」time-band-rule:read/open/rewindow/deactivate 四码——清单读口一码、开行/改窗/停用三写口各一码〔调窗权/停用权独立授受，对称单价表域〕；#129「一键回收」project:reclaim/workspace:reclaim 两码——项目级/工作区级 reclaim 同形回执、动刀类各一独立写码〔ADR-0045 动刀类走 admin 手动＋留痕〕；#144 billing 五写码 billing:grant/manual-topup/adjust/deduction-source/param——#137 阶段 7，账户运营五写口各一码〔零读面无菜单叶，运行期注解扫描注册无迁移〕；#145 飞轮/知识两读码 flywheel:read/knowledge:read——#137 阶段 8，飞轮三个数读口一码、命中留痕与向量健康两读口同域同观测性质共用一码〔观测面分域授受，菜单叶 320/330 随 V29 种入〕；#151 余额提醒三写码 provider-account:balance-refresh/balance-alert-settings/balance-threshold（三读口复用 read）；#152 capability-config 四码——三读端点（清单/候选队列/留痕）共用 read＋create/update/delete 三写口各一码；#140 退场包：skill-draft:read/promote/reject 三码随技能草稿面退役删除（V28 清存量绑定行）——原 #92 三码不计；预检原复用 skill:assign 零码不变、design-package 原复用 order:read 零码不变）。 */
    private static final Set<String> EXPECTED_PERMISSION_CODES = Set.of(
            "admin:aiplatform:order:read",
            "admin:aiplatform:project:read",
            "admin:aiplatform:order:scope",
            "admin:aiplatform:workspace:read",
            "admin:aiplatform:cost:read",
            "admin:aiplatform:price-entry:read",
            "admin:aiplatform:material:read",
            "admin:aiplatform:account:read",
            "admin:aiplatform:skill:read",
            "admin:aiplatform:agent-config:read",
            "admin:aiplatform:contract:read",
            "admin:aiplatform:order:quote",
            "admin:aiplatform:order:cancel",
            "admin:aiplatform:order:retry-archive",
            "admin:aiplatform:workspace:wake",
            "admin:aiplatform:workspace:hibernate",
            "admin:aiplatform:workspace:rebuild",
            "admin:aiplatform:workspace:seal",
            "admin:aiplatform:material:disable",
            "admin:aiplatform:material:enable",
            "admin:aiplatform:material:delete",
            "admin:aiplatform:price-entry:reprice",
            "admin:aiplatform:price-entry:deactivate",
            "admin:aiplatform:skill:install",
            "admin:aiplatform:skill:disable",
            "admin:aiplatform:skill:enable",
            "admin:aiplatform:skill:uninstall",
            "admin:aiplatform:skill:assign",
            "admin:aiplatform:skill:update",
            "admin:aiplatform:agent-config:update",
            "admin:aiplatform:agent-tool:read",
            "admin:aiplatform:agent-tool:toggle",
            "admin:aiplatform:contract:create",
            "admin:aiplatform:contract:advance",
            "admin:aiplatform:contract:fail",
            "admin:aiplatform:contract:withdraw",
            "admin:aiplatform:contract:void",
            "admin:aiplatform:contract:sign",
            "admin:aiplatform:contract:record",
            "admin:aiplatform:payment:read",
            "admin:aiplatform:payment:update-plan",
            "admin:aiplatform:payment:verify",
            "admin:aiplatform:payment:reject",
            "admin:aiplatform:production:read",
            "admin:aiplatform:production:update",
            "admin:aiplatform:production:advance",
            "admin:aiplatform:production:supplement",
            "admin:aiplatform:provider-account:read",
            "admin:aiplatform:provider-account:create",
            "admin:aiplatform:provider-account:update",
            "admin:aiplatform:provider-account:delete",
            "admin:aiplatform:provider-account:balance-refresh",
            "admin:aiplatform:provider-account:balance-alert-settings",
            "admin:aiplatform:provider-account:balance-threshold",
            "admin:aiplatform:model-config:read",
            "admin:aiplatform:model-config:create",
            "admin:aiplatform:model-config:update",
            "admin:aiplatform:model-config:delete",
            "admin:aiplatform:candidate:create",
            "admin:aiplatform:candidate:update",
            "admin:aiplatform:candidate:delete",
            "admin:aiplatform:sediment-draft:read",
            "admin:aiplatform:sediment-draft:activate",
            "admin:aiplatform:sediment-draft:reject",
            "admin:aiplatform:sediment-draft:relabel",
            "admin:aiplatform:resource:read",
            "admin:aiplatform:resource:sweep",
            "admin:aiplatform:time-band-rule:read",
            "admin:aiplatform:time-band-rule:open",
            "admin:aiplatform:time-band-rule:rewindow",
            "admin:aiplatform:time-band-rule:deactivate",
            "admin:aiplatform:project:reclaim",
            "admin:aiplatform:workspace:reclaim",
            "admin:aiplatform:project:keep-running",
            "admin:aiplatform:billing:grant",
            "admin:aiplatform:billing:manual-topup",
            "admin:aiplatform:billing:adjust",
            "admin:aiplatform:billing:deduction-source",
            "admin:aiplatform:billing:param",
            "admin:aiplatform:flywheel:read",
            "admin:aiplatform:knowledge:read",
            "admin:aiplatform:run-records:read",
            "admin:aiplatform:capability-config:read",
            "admin:aiplatform:capability-config:create",
            "admin:aiplatform:capability-config:update",
            "admin:aiplatform:capability-config:delete",
            "admin:aiplatform:safety-record:read");

    private final TestRestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final int port;

    @Autowired
    AiplatformNorthboundSmokeIntegrationTest(
            TestRestTemplate restTemplate, ObjectMapper objectMapper, @Value("${local.server.port}") int port) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.port = port;
    }

    @Test
    @DisplayName("swagger 冒烟：/v3/api-docs 中 aiplatform 131 端点全量可见（与 controller 映射精确相等）")
    void given_openApiDocs_when_fetch_then_all131AiplatformEndpointsVisible() throws Exception {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "http://localhost:" + port + "/v3/api-docs", String.class);
        assertThat(response.getStatusCode()).as("api-docs 应可匿名拉取：%s", response.getBody())
                .isEqualTo(HttpStatus.OK);

        // 期望集从 controller 映射注解派生（代码即单一事实源），计数钉死 110
        // （materials/{id} 同路径 get+delete 双方法、agent-configs/{agentKey} 同路径 get+put
        // 双方法、agent-tools/{toolName} 与 agent-tools/{slot}/{toolName} 路径 put——按「路径×方法」对计数，非路径数；
        // #140 退场包：原 #90 预检 assignments/{slot}/precheck post、#92 草稿面四路径
        // drafts get＋drafts/{id} get＋promote post＋reject post、#96 design-package get
        // 六路径随平台退役拆除——不在期望集；#105 合同六写口
        // contracts/{id}/advance|fail|withdraw|void|sign|record 六 post、#106 付款核验域
        // 五端点 orders/{orderId}/payment-plan get＋payment-plan/nodes post＋
        // payment-nodes/{nodeId}/verify|reject 两 post＋payment-vouchers/{voucherId}/content
        // get——付款域无统一顶层路径，照 provider 路由原形嵌 orders/ 与 payment-vouchers/ 下、
        // #107 生产承接域四端点 projects/{projectId}/production-handoff get＋update|advance|
        // needs-user-supplement 三 post——承接挂项目唯一，嵌项目域路径下无独立顶层、
        // #110 供应商账号域七端点 provider-accounts get＋provider-accounts/{providerKey} get+put
        // +delete 三方法同路径＋provider-accounts 顶层 post＋{providerKey}/remote-models post
        // ＋{providerKey}/traces get——顶层独立域路径，与 provider 路由原形一致、
        // #138 模型配置域六端点 model-configs get＋model-configs/{configKey} get+put+delete
        // 三方法同路径＋model-configs 顶层 post＋{configKey}/traces get——顶层独立域路径，
        // 与 provider 路由原形一致（#137 阶段 1：替换 #111 的 /model-tiers 六端点，同数）、
        // #139 候选队列五端点 model-configs/{configKey}/candidates get+post 两方法同路径
        // ＋candidates/{priority} put+delete 两方法同路径＋candidates/traces get——嵌模型配置
        // 域寻址段下的子资源路径，与 provider 路由原形一致、
        // #112 边缘调用点三端点 agent-configs/edge/{edgeKey}
        // get+put 双方法同路径＋edge/{edgeKey}/traces get——嵌智能体配置域路径下与
        // provider /edge/ 路由原形一致、
        // #144 账户运营五端点 billing 顶层 post＋manual-topups post＋adjustments post＋
        // projects/{projectId}/deduction-source post＋params/{paramKey} post——顶层独立域路径，
        // 与 provider /billing/ 路由原形一致、
        // #145 飞轮/知识三端点 flywheel-stats get＋knowledge-retrievals get＋knowledge-health
        // get——三顶层路径与 provider 路由原形一致〔provider 两控制器三顶层路径，admin 飞轮/
        // 知识两控制器照跟〕）
        Map<String, Set<String>> expected = deriveFromControllers();
        int endpointPairCount = expected.values().stream().mapToInt(Set::size).sum();
        assertThat(endpointPairCount).as("二十五 controller 映射（路径×方法）对应为 131（spec #62 + #79 技能线 T1–T6 + #96 交付物类型字段对〔design-package 取件端点 #140 退役〕+ #104 合同域三端点 + #105 合同六态推进写口 + #106 付款核验域五端点 + #107 生产承接域四端点 + #108 订单范围录入写口 + #110 供应商账号域七端点 + #138 模型配置域六端点〔替换 #111 模型档位域六端点，改名不改数〕+ #139 候选队列五端点〔model-configs/{configKey}/candidates 清单/增/改/删/留痕——模型配置子资源，无菜单叶〕+ #112 边缘调用点三端点 + #124 数据标注域五端点 + #128 资源面两端点 + #129 一键回收两端点〔projects/{id}/reclaim＋workspaces/{id}/reclaim 同形回执〕+ #130 时段规则四端点〔time-band-rules 清单/开行/rewindow/deactivate——一单 N 窗口＝一个版本〕+ #144 账户运营五写口〔billing 赠送/手动充值录入/余额调整/扣减源调整/计费运营参数调整——零读面无菜单叶〕+ #145 飞轮/知识三读口〔flywheel-stats＋knowledge-retrievals＋knowledge-health——菜单叶 320/330〕+ #147 生成过程统计六读口〔run-records/projects/{projectId}＋daily/errors/time-breakdown/distributions/signals——菜单叶 340，V30〕+ #151 供应商账号余额提醒六口〔balances/refresh post＋balance-alerts get＋balance-alert-settings get+put＋balance-alert-traces get＋{providerKey}/balance-threshold put——三读口复用 read、三新写码各一码〕+ #152 能力配置新域六端点〔capability-configs get＋{capabilityKey}/candidates get+post＋{capabilityKey}/candidates/{priority} put+delete＋{capabilityKey}/traces get——三读端点复用 capability-config:read、三写码各一码、V32 种叶 350〕+ #156 工具面槽位写口一端点〔agent-tools/{slot}/{toolName} put——与旧 {toolName} 并存共用 agent-tool:toggle〕+ #157 审核记录计数单读口〔safety-records/weekly-counts get——safety-record:read 一读码、V33 种叶 360〕+ #159 保持运行开关写口一端点〔projects/{id}/keep-running put——project:keep-running 一写码、项目读面 keepRunning 字段与筛选〕− #140 退场六端点〔技能草稿 4＋指派预检 1＋设计资产包取件 1〕）")
                .isEqualTo(EXPECTED_ENDPOINT_COUNT);

        JsonNode paths = objectMapper.readTree(response.getBody()).path("paths");
        assertThat(paths.isObject()).as("api-docs 应含 paths 对象：%s", response.getBody()).isTrue();

        // 前缀下精确相等：既不缺端点（全量可见）、也不多端点（无意外暴露——如 provider「开行」）
        Set<String> actualAiplatformPaths = new TreeSet<>();
        paths.fieldNames().forEachRemaining(path -> {
            if (path.startsWith(ROUTE_PREFIX)) {
                actualAiplatformPaths.add(path);
            }
        });
        assertThat(actualAiplatformPaths)
                .as("api-docs 的 aiplatform 路径集应与 controller 映射精确相等")
                .isEqualTo(expected.keySet());
        // #150 改名后旧北向路径不得残留（无兼容期、无别名）
        assertThat(actualAiplatformPaths).doesNotContain(
                ROUTE_PREFIX + "/model-providers",
                ROUTE_PREFIX + "/model-providers/{providerKey}",
                ROUTE_PREFIX + "/model-providers/{providerKey}/remote-models",
                ROUTE_PREFIX + "/model-providers/{providerKey}/traces");

        // 逐路径断言 HTTP 方法一致（get/post/delete 逐一路径对齐）
        for (Map.Entry<String, Set<String>> entry : expected.entrySet()) {
            Set<String> actualMethods = new TreeSet<>();
            paths.path(entry.getKey()).fieldNames().forEachRemaining(actualMethods::add);
            assertThat(actualMethods)
                    .as("路径 %s 的 HTTP 方法应与 controller 映射一致", entry.getKey())
                    .isEqualTo(entry.getValue());
        }
    }

    @Test
    @DisplayName("权限注解复核：每映射方法恰一码、87 码清单精确一致（含 account:read/skill:read/agent-config:read/agent-tool:read/contract:read/payment:read/production:read/provider-account:read/model-config:read/sediment-draft:read/resource:read/flywheel:read/knowledge:read——合同清单/详情复用 contract:read、六态推进六写口各一码、付款计划详情＋凭证直出复用 payment:read 三写口各一码、生产承接详情读口一码三写口各一码、订单范围录入独立 scope 码与既有三写码互不串、模型供应商清单/单行/远端清单拉取/留痕四读端点复用 read 三写口各一码、模型配置清单/单行/留痕三读端点复用 read 三写口各一码、候选队列清单/留痕两读端点复用 model-config:read 零新读码三写口 candidate:create/update/delete 各一码、边缘调用点读/留痕读面复用 agent-config:read 写面复用 agent-config:update 零新码、工具面两写路径共用 agent-tool:toggle、数据标注队列/详情两读端点复用 sediment-draft:read 三键各一码、资源面大盘读口 resource:read 与手动清扫 resource:sweep 动刀写码分权〔ADR-0045〕、时段规则读口 time-band-rule:read 与开行/改窗/停用三写码互不串〔对称单价表域〕、一键回收项目级 project:reclaim 与工作区级 workspace:reclaim 两动刀写码互不串〔ADR-0045〕；账户运营五写口 billing:grant/manual-topup/adjust/deduction-source/param 各一码〔零读面〕；飞轮三个数读口 flywheel:read 一码、命中留痕与向量健康两读口共用 knowledge:read 一码〔同域同观测性质〕；#147 run-records:read 一码六口共用〔逐场下钻同域同码，先例＝成本下钻〕；#152 capability-config 四码〔三读端点共用 read＋三写口各一码〕；#157 safety-record:read 一读码〔weekly-counts 单读口〕；#159 project:keep-running 一写码〔projects/{id}/keep-running 单写口、与读码/回收写码分权〕；#140 退场：skill-draft 三码不再注册）、注解计数=131")
    void given_aiplatformControllers_when_scanPermissionAnnotations_then_codesMatchSpecList() {
        Set<String> codes = new TreeSet<>();
        int annotatedEndpointCount = 0;

        for (Class<?> controller : CONTROLLERS) {
            for (Method method : controller.getDeclaredMethods()) {
                if (AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class) == null) {
                    continue; // 非映射方法（辅助/私有方法不挂注解）
                }
                RequirePermission[] annotations = method.getAnnotationsByType(RequirePermission.class);
                assertThat(annotations)
                        .as("%s#%s 是北向映射方法，必须恰挂一个 @RequirePermission（无裸奔端点）",
                                controller.getSimpleName(), method.getName())
                        .hasSize(1);
                codes.add(annotations[0].value());
                annotatedEndpointCount++;
            }
        }

        assertThat(annotatedEndpointCount)
                .as("带权限注解的端点计数应为 131（与 swagger 冒烟的映射计数同一事实源）")
                .isEqualTo(EXPECTED_ENDPOINT_COUNT);
        assertThat(codes)
                .as("distinct 权限码集合应与权限码清单精确一致（二十三读 + 六十四写，不缺不多）")
                .isEqualTo(EXPECTED_PERMISSION_CODES);
        // 显式点名（spec #72 验收）：account:read 有码（嵌抽屉用、无页面）
        assertThat(codes).contains("admin:aiplatform:account:read");
        // 显式点名（spec #79 验收）：agent-tool:read 有码（并入智能体配置页区块、无独立页面）
        assertThat(codes).contains("admin:aiplatform:agent-tool:read");
        // 显式点名（#140 验收）：skill-draft 三码随技能草稿面退役不再被扫描注册（V28 已 DELETE
        // 存量绑定行——旧码退场）；预检原复用 skill:assign 码留指派 PUT 专用、design-package 原
        // 复用 order:read 零码变动
        assertThat(codes).doesNotContain(
                "admin:aiplatform:skill-draft:read",
                "admin:aiplatform:skill-draft:promote",
                "admin:aiplatform:skill-draft:reject");
        assertThat(codes).contains("admin:aiplatform:skill:assign");
        // 显式点名（spec #102 A 批验收）：contract:read 有码（合同管理页 260 承载、与 create 读写分权）
        assertThat(codes).contains("admin:aiplatform:contract:read");
        assertThat(codes).contains("admin:aiplatform:contract:create");
        // 显式点名（spec #102 A 批 A2 验收）：六态推进六写码齐备（每写操作一码——最小授权逐动作授受）
        assertThat(codes).contains(
                "admin:aiplatform:contract:advance",
                "admin:aiplatform:contract:fail",
                "admin:aiplatform:contract:withdraw",
                "admin:aiplatform:contract:void",
                "admin:aiplatform:contract:sign",
                "admin:aiplatform:contract:record");
        // 显式点名（spec #102 A 批 A3 验收）：payment:read 有码（计划详情＋凭证直出共用、嵌订单
        // 详情无独立页面）＋三写码各一码（update-plan/verify/reject——每写操作一码）
        assertThat(codes).contains(
                "admin:aiplatform:payment:read",
                "admin:aiplatform:payment:update-plan",
                "admin:aiplatform:payment:verify",
                "admin:aiplatform:payment:reject");
        // 显式点名（spec #102 A 批 A4 验收）：production:read 有码（承接详情读口、嵌项目详情
        // 无独立页面）＋三写码各一码（update/advance/supplement——每写操作一码）
        assertThat(codes).contains(
                "admin:aiplatform:production:read",
                "admin:aiplatform:production:update",
                "admin:aiplatform:production:advance",
                "admin:aiplatform:production:supplement");
        // 显式点名（spec #102 A 批 A5 验收）：order:scope 有码（范围录入独立写口——合同冻结集
        // 底稿，与 quote/cancel/retry-archive 三写码分权）
        assertThat(codes).contains("admin:aiplatform:order:scope");
        // 显式点名（spec #101 B 批 B1 验收，issue #150 随平台 #724 改名）：provider-account 四码齐备
        // （remote-models/traces 复用 read——只读探测不动库/留痕读面；三写口各一码——最小授权逐动作授受）；
        // 旧码 model-provider:* 不再被扫描注册（V31 已把存量绑定码值 UPDATE 为新名——旧码退场无别名）
        assertThat(codes).contains(
                "admin:aiplatform:provider-account:read",
                "admin:aiplatform:provider-account:create",
                "admin:aiplatform:provider-account:update",
                "admin:aiplatform:provider-account:delete");
        assertThat(codes).doesNotContain(
                "admin:aiplatform:model-provider:read",
                "admin:aiplatform:model-provider:create",
                "admin:aiplatform:model-provider:update",
                "admin:aiplatform:model-provider:delete");
        // 显式点名（#138 验收）：model-config 四码齐备（traces 复用 read——留痕读面；三写口
        // 各一码——最小授权逐动作授受；与通道四码互不串——通道/配置分权）；旧码 model-tier:*
        // 不再被扫描注册（V27 已把存量绑定码值 UPDATE 为新名——改名不改数、旧码退场）
        assertThat(codes).contains(
                "admin:aiplatform:model-config:read",
                "admin:aiplatform:model-config:create",
                "admin:aiplatform:model-config:update",
                "admin:aiplatform:model-config:delete");
        assertThat(codes).doesNotContain(
                "admin:aiplatform:model-tier:read",
                "admin:aiplatform:model-tier:create",
                "admin:aiplatform:model-tier:update",
                "admin:aiplatform:model-tier:delete");
        // 显式点名（#144 验收）：账户运营五写码齐备（赠送/手动充值录入/余额调整/扣减源调整/
        // 计费运营参数调整各一码——每写口一码最小授权，零读面无菜单叶；码随端点落地经
        // PermissionScanner 注解扫描注册，无迁移）
        assertThat(codes).contains(
                "admin:aiplatform:billing:grant",
                "admin:aiplatform:billing:manual-topup",
                "admin:aiplatform:billing:adjust",
                "admin:aiplatform:billing:deduction-source",
                "admin:aiplatform:billing:param");
        // 显式点名（#139 验收）：candidate 三写码齐备（增/改/删各一码——候选误操作面与配置
        // 本体分权；清单/留痕两读端点复用 model-config:read 零新读码——码清单只 +3 不 +5）
        assertThat(codes).contains(
                "admin:aiplatform:candidate:create",
                "admin:aiplatform:candidate:update",
                "admin:aiplatform:candidate:delete");
        // 显式点名（#145 验收）：飞轮/知识两读码齐备（飞轮三个数读口 flywheel:read 一码；
        // 命中留痕＋向量健康两读端点同域同观测性质共用 knowledge:read 一码——码清单只 +2 不 +3；
        // 观测面分域授受、两码互不串）
        assertThat(codes).contains(
                "admin:aiplatform:flywheel:read",
                "admin:aiplatform:knowledge:read");
        // 显式点名（#147 验收）：生成过程统计读码齐备（六读口共用一码——逐场下钻同域同码，
        // 先例＝成本下钻同 cost:read；观测面分域授受、与飞轮/知识读码互不串）
        assertThat(codes).contains("admin:aiplatform:run-records:read");
        // 显式点名（#152 验收）：能力配置新域四码齐备（清单/候选队列/留痕三读端点共用
        // capability-config:read＋create/update/delete 三写口各一码）
        assertThat(codes).contains(
                "admin:aiplatform:capability-config:read",
                "admin:aiplatform:capability-config:create",
                "admin:aiplatform:capability-config:update",
                "admin:aiplatform:capability-config:delete");
        // 显式点名（#157 验收）：审核记录计数读码齐备（weekly-counts 单读口一码，与能力配置/
        // 生成过程统计等读码互不串）
        assertThat(codes).contains("admin:aiplatform:safety-record:read");
        // 显式点名（spec #101 B 批 B3 验收）：edge 三端点复用 agent-config 两码零新码
        // （读面/留痕读面 read、写面 update——同域槽位扩展，码集合 58 不变）
        assertThat(codes).contains(
                "admin:aiplatform:agent-config:read",
                "admin:aiplatform:agent-config:update");
        // 显式点名（issue #124 验收）：「数据标注」域四码齐备（队列/详情两读端点复用 read、
        // 三键各一码——激活权/拒绝权/分诊权独立授受，读写不串、三写码互不串）
        assertThat(codes).contains(
                "admin:aiplatform:sediment-draft:read",
                "admin:aiplatform:sediment-draft:activate",
                "admin:aiplatform:sediment-draft:reject",
                "admin:aiplatform:sediment-draft:relabel",
            "admin:aiplatform:resource:read",
            "admin:aiplatform:resource:sweep");
        // 显式点名（issue #129 验收）：「一键回收」两写码齐备（项目级 project:reclaim＋工作区级
        // workspace:reclaim——动刀类各一独立写码〔ADR-0045〕，与读码/其余写码互不串）
        assertThat(codes).contains(
                "admin:aiplatform:project:reclaim",
                "admin:aiplatform:workspace:reclaim");
    }

    /**
     * 反射扫描二十五个 controller 的映射注解，派生「路径 → HTTP 方法集」期望集
     * （类级 + 方法级 {@code @RequestMapping} 合并；路径取首个值——本包约定每方法单路径）。
     */
    private static Map<String, Set<String>> deriveFromControllers() {
        Map<String, Set<String>> out = new TreeMap<>();
        for (Class<?> controller : CONTROLLERS) {
            RequestMapping classMapping =
                    AnnotatedElementUtils.findMergedAnnotation(controller, RequestMapping.class);
            String prefix = classMapping == null || classMapping.path().length == 0
                    ? ""
                    : classMapping.path()[0];
            for (Method method : controller.getDeclaredMethods()) {
                RequestMapping mapping =
                        AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
                if (mapping == null) {
                    continue;
                }
                String path = prefix + (mapping.path().length == 0 ? "" : mapping.path()[0]);
                Set<String> methods = out.computeIfAbsent(path, key -> new TreeSet<>());
                for (RequestMethod requestMethod : mapping.method()) {
                    methods.add(requestMethod.name().toLowerCase());
                }
            }
        }
        return out;
    }
}
