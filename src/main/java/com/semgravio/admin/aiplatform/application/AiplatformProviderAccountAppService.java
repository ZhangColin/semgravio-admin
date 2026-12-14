package com.semgravio.admin.aiplatform.application;

import java.util.List;

import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountBalanceAlertSettingsCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountBalanceThresholdCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformProviderAccountUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountBalanceAlertSettingsResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountBalanceAlertTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountBalanceAlertsResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProviderAccountTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformRemoteModelCatalogResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountBalanceAlertSettingsWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountBalanceAlertSettingsWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountBalanceAlertTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountBalanceAlertsWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountBalanceThresholdWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountCreateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProviderAccountWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformRemoteModelCatalogWireResponse;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import org.springframework.stereotype.Service;

/**
 * aiplatform 供应商账号域 BFF 应用服务——账号全生命周期管理（issue #110 B1，spec
 * #101 B 批，镜像 aiplatform #367 账号 CRUD＋留痕 / #368 远端清单拉取）：供应商账号
 * （账号）行的清单/单行/创建/更新/删除/远端模型清单手动拉取/变更留痕读面。账号配置归
 * aiplatform business.project 上下文——admin 不持业务逻辑、不持账号数据（与模型配置域
 * 独立 controller 面，账号/配置分权）。
 *
 * <p>admin 作为 BFF 忠实透传（spec #101）：寻址键 {@code providerKey} 为字符串路径
 * 参数——透传不解析不预校验，未知键由 provider 判 404 PRJ_065（数字业务码 4065）。
 * <strong>apiKey 全链只写不读明文</strong>：写口收全量原样出站（创建/换 key 的唯一
 * 明文入口）；读面与留痕快照 provider 已掩码（尾 4 位）——admin 忠实透传掩码值，不
 * 二次处理不尝试解掩。PUT 缺省肢（vendor/apiKey/enabled null＝保持现值）在 wire 请求体上
 * 保真（可空肢不臆造默认值）。{@code vendor} 归一供应商——同供应商多账号行同填、不等同
 * providerKey，admin 原样透传不推导（缺省同值/保持现值/受控值校验 PRJ_087 全归 provider）。
 * 删除被配置或候选行引用 409 PRJ_072、上游不可用 502 PRJ_077
 * 等错误经 {@link AiplatformClient} 统一翻译为 {@link AiplatformUpstreamException}
 * 原样透传，本层不 try/catch；remote-models 为只读探测不动库（挂 read 码——勾选入库
 * 复用配置创建写口，权限在彼处自然拦截）。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformProviderAccountAppService {

    private final AiplatformClient aiplatformClient;

    public AiplatformProviderAccountAppService(AiplatformClient aiplatformClient) {
        this.aiplatformClient = aiplatformClient;
    }

    /**
     * 账号清单读面（透传 aiplatform）——全部账号行按键序；apiKey 只出掩码形（尾 4 位，
     * null＝未配置），admin 忠实透传掩码值不二次处理。种子单账号：deepseek 官方
     * （provider V79 收敛后净效果——volcengine 行已清）。
     */
    public List<AiplatformProviderAccountResponse> listProviders() {
        return aiplatformClient.listProviderAccounts().stream()
                .map(AiplatformProviderAccountAppService::toProvider)
                .toList();
    }

    /**
     * 账号单行读面（透传 aiplatform）——掩码形同清单。{@code providerKey} 字符串路径
     * 参数原样出站（键名即协议路由前缀——volcengine/deepseek 等，不解析不预校验），
     * 未知键由 provider 判 404 PRJ_065（数字业务码 4065）。
     */
    public AiplatformProviderAccountResponse getProvider(String providerKey) {
        return toProvider(aiplatformClient.getProviderAccount(providerKey));
    }

    /**
     * 账号创建（透传 aiplatform）——新建接入账号：键名（＝协议路由前缀，OpenAI 兼容
     * 统一接、SDK 内置前缀走原生 provider）随体、已存在 409 PRJ_067；baseUrl 必填
     * （PRJ_069）；vendor 归一供应商缺省＝providerKey 同值（显式值受控值校验 PRJ_087
     * ——均归 provider，admin 不代填）；apiKey 收全量值（null/空白＝暂不配置——装配按
     * PRJ_063 明确报错）；enabled 缺省 true。回执 apiKey 已掩码（尾 4 位忠实透传）。
     * 创建即落痕（old 全 null）。新账号接入＝建账号行＋配置行两步（配置面 POST
     * /model-configs），不动结构。
     */
    public AiplatformProviderAccountResponse createProvider(AiplatformProviderAccountCreateCommand command) {
        return toProvider(aiplatformClient.createProviderAccount(
                new AiplatformProviderAccountCreateWireRequest(
                        command.providerKey(), command.vendor(), command.baseUrl(),
                        command.apiKey(), command.enabled())));
    }

    /**
     * 账号更新（透传 aiplatform）——PUT 全量语义：baseUrl 终态替换；vendor、apiKey 与
     * enabled 缺省＝保持现值（vendor 是计量与单价匹配的维度腿；apiKey 读面只出掩码、缺省
     * 清空＝读一次即丢 key；enabled 缺省翻转会把停用账号在换 key 时意外复启——三肢皆
     * 显式写才动）。缺省肢在 wire 请求体上保真（可空肢 null 在场＝保持现值）。换归一携
     * 显式新值（受控值校验 PRJ_087 归 provider）；换 key 携全量新值（写面唯一明文入口）；
     * 清除 key 无写面（下线账号走 enabled=false）。值面无动＝幂等回执不落痕；回滚＝
     * 留痕旧值快照写回（换 key 回滚＝操作者重输旧 key 全量值——留痕只出掩码，不作密钥
     * 找回面）。换 key/换地址下一轮命令构建即生效（模型实例缓存键含账号指纹——进行中
     * run 不定格）。
     */
    public AiplatformProviderAccountResponse updateProvider(
            String providerKey, AiplatformProviderAccountUpdateCommand command) {
        return toProvider(aiplatformClient.updateProviderAccount(providerKey,
                new AiplatformProviderAccountUpdateWireRequest(
                        command.vendor(), command.baseUrl(), command.apiKey(), command.enabled())));
    }

    /**
     * 账号删除（透传 aiplatform）——删除账号行；仍被模型配置或候选行引用即 409 PRJ_072
     * （先删改这些配置行——候选随档删，悬空引用不留静默坑）。删成落痕（new 全 null，留痕跨行存活）。
     * 操作者经框架透传头落痕（缺头由 provider 域面守卫 PRJ_034 拦，admin 不拦）。
     */
    public void deleteProvider(String providerKey) {
        aiplatformClient.deleteProviderAccount(providerKey);
    }

    /**
     * 远端模型清单手动拉取（透传 aiplatform）——按账号行真拉远端模型清单（OpenAI 兼容
     * GET {baseUrl}/models）并与库内配置对照：条目 trackedConfigKeys 空＝远端有库里无
     * （建议入库）；staleConfigs＝库内指向远端已无（提示过时）。每次全量真拉无缓存（手动
     * 同步——自动定时同步备案未来增强）。条目 status 如实转述上游（方舟：无 status＝活跃、
     * Shutdown/Retiring＝下架/退场中）。上游不可用明确报错不静默（502 PRJ_077 带理由）；
     * 账号 key 空 400 PRJ_076；停用账号可拉（巡检语义）。纯读动作零留痕——「勾选入库」
     * 不经此响应回写，复用配置创建写口。
     */
    public AiplatformRemoteModelCatalogResponse pullRemoteModels(String providerKey) {
        return toCatalog(aiplatformClient.pullRemoteModels(providerKey));
    }

    /**
     * 账号变更留痕读面（透传 aiplatform）——该账号全部变更留痕按时间倒序（最近先）。
     * 每痕＝一次实际变更（幂等重写不落痕）：前后全量值快照（apiKey 快照读面一律掩码
     * ——尾 4 位足以比对哪次换了哪把 key，不作密钥找回面）＋操作者＋时刻。创建痕 old
     * 全 null、删除痕 new 全 null；append-only 跨行存活——行删除后留痕仍可读（空清单
     * ＝从未有行，行读面负责 404 判别）。
     */
    public List<AiplatformProviderAccountTraceResponse> listTraces(String providerKey) {
        return aiplatformClient.listProviderAccountTraces(providerKey).stream()
                .map(AiplatformProviderAccountAppService::toTrace)
                .toList();
    }

    /**
     * 立即查询全部可查余额账号（透传 aiplatform，余额提醒写口）——触发上游查询并更新
     * 余额快照／告警（非幂等只读探测，挂独立写码 balance-refresh）；回执＝刷新后的账号
     * 清单（行形状同清单，含 8 个余额字段；null 面原样透传不伪装 0/false）。
     */
    public List<AiplatformProviderAccountResponse> refreshProviderBalances() {
        return aiplatformClient.refreshProviderAccountBalances().stream()
                .map(AiplatformProviderAccountAppService::toProvider)
                .toList();
    }

    /**
     * 页面顶部余额告警读面（透传 aiplatform）——只列低于阈值或已标红的账号（账号键序），
     * 收件邮箱随包返回（null＝未配置）；纯读。
     */
    public AiplatformProviderAccountBalanceAlertsResponse getBalanceAlerts() {
        return toAlerts(aiplatformClient.getProviderAccountBalanceAlerts());
    }

    /**
     * 余额提醒全局设置读面（透传 aiplatform）——收件邮箱（全平台一个，null＝未配置）＋
     * 最近调整操作者与时刻；阈值在账号行 balanceThreshold，不在此。
     */
    public AiplatformProviderAccountBalanceAlertSettingsResponse getBalanceAlertSettings() {
        return toAlertSettings(aiplatformClient.getProviderAccountBalanceAlertSettings());
    }

    /**
     * 改余额提醒收件邮箱（透传 aiplatform，写口）——空＝清空（只提示不发邮件）；格式非法
     * 400 PRJ_108、缺操作者头 400 PRJ_034 由 provider 拦并透传，BFF 零校验原样出站。
     */
    public AiplatformProviderAccountBalanceAlertSettingsResponse updateBalanceAlertSettings(
            AiplatformProviderAccountBalanceAlertSettingsCommand command) {
        return toAlertSettings(aiplatformClient.updateProviderAccountBalanceAlertSettings(
                new AiplatformProviderAccountBalanceAlertSettingsWireRequest(command.recipientEmail())));
    }

    /**
     * 余额提醒配置变更留痕读面（透传 aiplatform）——append-only、最近先；阈值变更带账号键、
     * 收件邮箱变更为 null；id 为 int64 JSON number（BigInteger 承接，不套 TSID 字符串）。
     */
    public List<AiplatformProviderAccountBalanceAlertTraceResponse> listBalanceAlertTraces() {
        return aiplatformClient.listProviderAccountBalanceAlertTraces().stream()
                .map(AiplatformProviderAccountAppService::toBalanceAlertTrace)
                .toList();
    }

    /**
     * 改单账号低余额阈值（透传 aiplatform，写口）——阈值元、>0（400 PRJ_107，入库两位小数
     * 归 provider）、账号不存在 404 PRJ_065、缺操作者头 400 PRJ_034 均原样透传；回执＝该账号行。
     */
    public AiplatformProviderAccountResponse updateBalanceThreshold(
            String providerKey, AiplatformProviderAccountBalanceThresholdCommand command) {
        return toProvider(aiplatformClient.updateProviderAccountBalanceThreshold(providerKey,
                new AiplatformProviderAccountBalanceThresholdWireRequest(command.threshold())));
    }

    /** wire 行 → 北向行（掩码值、vendor 与 8 个余额字段忠实透传——null 不伪装 0／false）。 */
    private static AiplatformProviderAccountResponse toProvider(AiplatformProviderAccountWireResponse wire) {
        return new AiplatformProviderAccountResponse(
                wire.providerKey(), wire.vendor(), wire.baseUrl(), wire.apiKeyMasked(), wire.enabled(),
                wire.operatorId(), wire.operatorName(), wire.updatedAt(),
                wire.balanceQueryable(), wire.balanceThreshold(), wire.balanceAmount(),
                wire.balanceCurrency(), wire.balanceAvailable(), wire.balanceLow(), wire.balanceRed(),
                wire.balanceCheckedAt());
    }

    /** wire 告警读面 → 北向告警读面（收件邮箱 null 原样、告警行七字段逐字段镜像）。 */
    private static AiplatformProviderAccountBalanceAlertsResponse toAlerts(
            AiplatformProviderAccountBalanceAlertsWireResponse wire) {
        return new AiplatformProviderAccountBalanceAlertsResponse(
                wire.recipientEmail(),
                wire.alerts().stream()
                        .map(entry -> new AiplatformProviderAccountBalanceAlertsResponse.AlertEntry(
                                entry.providerKey(), entry.balanceAmount(), entry.balanceCurrency(),
                                entry.balanceThreshold(), entry.low(), entry.red(), entry.checkedAt()))
                        .toList());
    }

    /** wire 设置读面／写回执 → 北向设置读面／写回执（四字段逐字段镜像，null 原样）。 */
    private static AiplatformProviderAccountBalanceAlertSettingsResponse toAlertSettings(
            AiplatformProviderAccountBalanceAlertSettingsWireResponse wire) {
        return new AiplatformProviderAccountBalanceAlertSettingsResponse(
                wire.recipientEmail(), wire.operatorId(), wire.operatorName(), wire.updatedAt());
    }

    /** wire 余额提醒留痕行 → 北向留痕行（id BigInteger 数字型别原样、kind code 与 kindName 随行）。 */
    private static AiplatformProviderAccountBalanceAlertTraceResponse toBalanceAlertTrace(
            AiplatformProviderAccountBalanceAlertTraceWireResponse wire) {
        return new AiplatformProviderAccountBalanceAlertTraceResponse(
                wire.id(), wire.kind(), wire.kindName(), wire.providerKey(),
                wire.oldValue(), wire.newValue(), wire.operatorId(), wire.operatorName(), wire.createdAt());
    }

    /** wire 留痕行 → 北向留痕行（apiKey 快照掩码值与 vendor 新旧值忠实透传）。 */
    private static AiplatformProviderAccountTraceResponse toTrace(AiplatformProviderAccountTraceWireResponse wire) {
        return new AiplatformProviderAccountTraceResponse(
                wire.id(),
                wire.oldVendor(), wire.oldBaseUrl(), wire.oldApiKeyMasked(), wire.oldEnabled(),
                wire.newVendor(), wire.newBaseUrl(), wire.newApiKeyMasked(), wire.newEnabled(),
                wire.operatorId(), wire.operatorName(), wire.operatedAt());
    }

    /** wire 拉取回执 → 北向回执（对照结构逐字镜像：条目与过时配置嵌套行同形）。 */
    private static AiplatformRemoteModelCatalogResponse toCatalog(AiplatformRemoteModelCatalogWireResponse wire) {
        return new AiplatformRemoteModelCatalogResponse(
                wire.providerKey(), wire.pulledAt(),
                wire.remoteModels().stream()
                        .map(entry -> new AiplatformRemoteModelCatalogResponse.RemoteModelEntry(
                                entry.modelId(), entry.name(), entry.status(), entry.domain(),
                                entry.inputModalities(), entry.trackedConfigKeys()))
                        .toList(),
                wire.staleConfigs().stream()
                        .map(stale -> new AiplatformRemoteModelCatalogResponse.StaleConfig(
                                stale.configKey(), stale.modelName(), stale.displayName(), stale.enabled()))
                        .toList());
    }
}
