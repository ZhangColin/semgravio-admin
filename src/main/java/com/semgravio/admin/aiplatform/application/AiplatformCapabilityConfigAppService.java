package com.semgravio.admin.aiplatform.application;

import java.util.List;

import com.semgravio.admin.aiplatform.application.dto.command.AiplatformCapabilityCandidateCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformCapabilityCandidateUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformCapabilityCandidateResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformCapabilityCandidateTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformCapabilityConfigResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityCandidateCreateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityCandidateTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityCandidateUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityCandidateWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformCapabilityConfigWireResponse;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import org.springframework.stereotype.Service;

/**
 * aiplatform 能力配置域 BFF 应用服务——独立接口类能力的候选队列（父 spec #149 阶段 3，issue
 * #152，镜像 aiplatform #708）：能力配置清单／候选队列／候选增/改/删／编排留痕六端点，全挂
 * {@code /capability-configs} 下。每项独立接口类能力（固定能力键 {@code web_search} 联网搜索、
 * {@code web_fetch} 网页抓取）一份全平台共用的候选队列：priority 升序＝队列序、首位即首选、
 * 含停用行；候选身份＝供应商账号行（队列内唯一）。优先级规则、队列顺移与改动即时生效均由
 * provider 裁决，BFF 零推导零缓存。
 *
 * <p>admin 作为 BFF 忠实透传：寻址键 {@code capabilityKey} 字符串路径参数与 {@code priority}
 * 队列序 int 路径参数均透传不解析不预校验，未知能力由 provider 判 404 PRJ_095（数字业务码
 * 4095）、无此队列序 404 PRJ_097。守卫（缺 providerKey 400 PRJ_096、账号不存在 400
 * PRJ_071、队列序越界 400 PRJ_098、账号重复 409 PRJ_099、操作者缺头 400 PRJ_034）等错误经
 * {@link AiplatformClient} 统一翻译为 {@link AiplatformUpstreamException} 原样透传，本层不
 * try/catch。<strong>四端点回执同形＝整队列</strong>（读面与增/改/删三写口皆回 List；允许
 * 删空）。缺省肢（创建 priority null＝追加队尾、enabled null＝缺省 true；改三肢 null＝保持
 * 现值/原地）在 wire 请求体上保真（可空肢不臆造默认值）。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformCapabilityConfigAppService {

    private final AiplatformClient aiplatformClient;

    public AiplatformCapabilityConfigAppService(AiplatformClient aiplatformClient) {
        this.aiplatformClient = aiplatformClient;
    }

    /**
     * 能力配置清单读面（透传 aiplatform）——每项独立接口类能力一份全平台共用的候选队列
     * （priority 升序＝队列序，首位即首选，含停用行）；账号 apiKey 一律掩码回显（null＝未配置）。
     * 固定能力键 web_search／web_fetch。
     */
    public List<AiplatformCapabilityConfigResponse> listCapabilities() {
        return aiplatformClient.listCapabilityConfigs().stream()
                .map(AiplatformCapabilityConfigAppService::toConfig)
                .toList();
    }

    /**
     * 候选队列读面（透传 aiplatform）——该能力全部候选行按队列序（priority 升序，含停用行）：
     * 队列序／供应商账号行键／归一供应商／baseUrl／掩码 apiKey／行级启停＋最近写者。未知能力
     * 由 provider 判 404 PRJ_095。
     */
    public List<AiplatformCapabilityCandidateResponse> listCandidates(String capabilityKey) {
        return toQueue(aiplatformClient.listCapabilityCandidates(capabilityKey));
    }

    /**
     * 候选编排留痕读面（透传 aiplatform）——该能力候选全部编排留痕按时间倒序（最近先）。
     * 身份轴前后快照：新增痕 old 全 null、删除痕 new 全 null、移动/启停/换指向两侧前后可见；
     * append-only 跨行存活。未知能力 404 PRJ_095。
     */
    public List<AiplatformCapabilityCandidateTraceResponse> listTraces(String capabilityKey) {
        return aiplatformClient.listCapabilityCandidateTraces(capabilityKey).stream()
                .map(AiplatformCapabilityConfigAppService::toTrace)
                .toList();
    }

    /**
     * 候选增（透传 aiplatform）——新候选入队：priority 缺省＝追加队尾、显式 1..队尾+1＝插位
     * （既有候选顺移，越界 400 PRJ_098）；providerKey 必填（400 PRJ_096）；账号须已有行（400
     * PRJ_071）；账号行队列内唯一（409 PRJ_099）；enabled 缺省 true。回执＝整队列（编排结果
     * 一次可见）。创建缺省肢（priority Integer/enabled Boolean 装箱）在 wire 请求体上保真——
     * null 在场＝provider 缺省追加队尾/启用，不臆造默认值。
     */
    public List<AiplatformCapabilityCandidateResponse> addCandidate(
            String capabilityKey, AiplatformCapabilityCandidateCreateCommand command) {
        return toQueue(aiplatformClient.addCapabilityCandidate(capabilityKey,
                new AiplatformCapabilityCandidateCreateWireRequest(
                        command.providerKey(), command.priority(), command.enabled())));
    }

    /**
     * 候选改（透传 aiplatform）——寻址＝队列序（无行 404 PRJ_097）：providerKey 缺省＝保持
     * 现值（换指向撞既有账号 409 PRJ_099、账号不存在 400 PRJ_071）；enabled 缺省＝保持、显式
     * true/false 才翻转；priority 缺省＝原地，显式值＝移动目标队列序（区间候选顺移补位，越界
     * 400 PRJ_098）。同值幂等零写入零留痕。<strong>三肢缺省肢在 wire 请求体上保真</strong>
     * （可空肢 null 在场＝保持现值，不臆造默认值）。回执＝整队列。
     */
    public List<AiplatformCapabilityCandidateResponse> updateCandidate(
            String capabilityKey, int priority, AiplatformCapabilityCandidateUpdateCommand command) {
        return toQueue(aiplatformClient.updateCapabilityCandidate(capabilityKey, priority,
                new AiplatformCapabilityCandidateUpdateWireRequest(
                        command.providerKey(), command.enabled(), command.priority())));
    }

    /**
     * 候选删（透传 aiplatform）——删该队列序的候选（无行 404 PRJ_097）：后续候选顺移补位；
     * 允许删空（无可用供应商时该能力不可用，不设单独能力总开关）。操作者经框架透传头落痕
     * （缺头由 provider 域面守卫 PRJ_034 拦，admin 不拦）。回执＝整队列。
     */
    public List<AiplatformCapabilityCandidateResponse> deleteCandidate(String capabilityKey, int priority) {
        return toQueue(aiplatformClient.deleteCapabilityCandidate(capabilityKey, priority));
    }

    /** wire 能力配置 → 北向能力配置（候选队列逐行直通——BFF 零推导零重排）。 */
    private static AiplatformCapabilityConfigResponse toConfig(AiplatformCapabilityConfigWireResponse wire) {
        return new AiplatformCapabilityConfigResponse(
                wire.capabilityKey(), wire.displayName(),
                wire.candidates() == null ? null : wire.candidates().stream()
                        .map(AiplatformCapabilityConfigAppService::toCandidate)
                        .toList());
    }

    /** wire 整队列 → 北向整队列（四端点回执同形——逐行直通，BFF 零推导零重排）。 */
    private static List<AiplatformCapabilityCandidateResponse> toQueue(
            List<AiplatformCapabilityCandidateWireResponse> wires) {
        return wires.stream()
                .map(AiplatformCapabilityConfigAppService::toCandidate)
                .toList();
    }

    /** wire 候选行 → 北向候选行（队列序/账号键/归一供应商/baseUrl/掩码/启停＋最近写者——逐字段直通）。 */
    private static AiplatformCapabilityCandidateResponse toCandidate(
            AiplatformCapabilityCandidateWireResponse wire) {
        return new AiplatformCapabilityCandidateResponse(
                wire.priority(), wire.providerKey(), wire.vendor(), wire.baseUrl(),
                wire.apiKeyMasked(), wire.enabled(),
                wire.operatorId(), wire.operatorName(), wire.updatedAt());
    }

    /** wire 留痕行 → 北向留痕行（old/new 三件对快照——逐字段直通，BFF 零推导）。 */
    private static AiplatformCapabilityCandidateTraceResponse toTrace(
            AiplatformCapabilityCandidateTraceWireResponse wire) {
        return new AiplatformCapabilityCandidateTraceResponse(
                wire.id(),
                wire.oldPriority(), wire.oldProviderKey(), wire.oldEnabled(),
                wire.newPriority(), wire.newProviderKey(), wire.newEnabled(),
                wire.operatorId(), wire.operatorName(), wire.operatedAt());
    }
}
