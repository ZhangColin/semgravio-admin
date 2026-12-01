package com.semgravio.admin.aiplatform.application;

import java.util.List;

import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigCandidateCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigCandidateUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformModelConfigCandidateResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformModelConfigCandidateTraceResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCandidateCreateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCandidateTraceWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCandidateUpdateWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformModelConfigCandidateWireResponse;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import org.springframework.stereotype.Service;

/**
 * aiplatform 候选队列域 BFF 应用服务——模型配置子资源的候选增删/改序启停/编排留痕（父 spec
 * #137 阶段 2，issue #139，镜像 aiplatform #559）：候选清单/增/改/删/留痕读面五端点，全挂
 * {@code /model-configs/{configKey}/candidates} 下。候选身份＝通道×实际模型名（队列内唯一——
 * 同故障物理单元无备胎价值）；priority 升序＝队列序、主备＝队列前两名；配置行现列恒＝队列头。
 * 候选归 aiplatform business.project 上下文——admin 不持业务逻辑、不持候选数据。
 *
 * <p>admin 作为 BFF 忠实透传：寻址键 {@code configKey} 字符串路径参数与 {@code priority} 队列序
 * int 路径参数均透传不解析不预校验，未知键由 provider 判 404 PRJ_066（数字业务码 4066；留痕读面
 * 不要求配置存在——未知键空清单 200 非 404）、无此队列序 404 PRJ_089。守卫（字段不完整 400
 * PRJ_088、通道不存在 400 PRJ_071、队列序越界 400 PRJ_090、候选已在队列 409 PRJ_091、最后
 * 一个候选不可删 409 PRJ_092）等错误经 {@link AiplatformClient} 统一翻译为
 * {@link AiplatformUpstreamException} 原样透传，本层不 try/catch。<strong>四端点回执同形＝
 * 整队列</strong>（编排结果一次可见——增/改/删三写口回执皆整队列 List，区别于模型配置删除口的
 * void）。缺省肢（创建 priority null＝追加队尾、enabled null＝缺省 true；改四肢 null＝保持
 * 现值/原地）在 wire 请求体上保真（可空肢不臆造默认值）。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformModelConfigCandidateAppService {

    private final AiplatformClient aiplatformClient;

    public AiplatformModelConfigCandidateAppService(AiplatformClient aiplatformClient) {
        this.aiplatformClient = aiplatformClient;
    }

    /**
     * 候选清单读面（透传 aiplatform）——该配置全部候选行按队列序（priority 升序，含停用行
     * ——启停过滤是装配语义，读面不剔除）：队列序/通道/实际模型名/行级启停＋最近写者。主备＝
     * 队列前两名；配置行现列恒＝队列头。{@code configKey} 字符串路径参数原样出站，未知键由
     * provider 判 404 PRJ_066（数字业务码 4066）。
     */
    public List<AiplatformModelConfigCandidateResponse> listCandidates(String configKey) {
        return toQueue(aiplatformClient.listConfigCandidates(configKey));
    }

    /**
     * 候选编排留痕读面（透传 aiplatform）——该配置候选全部编排留痕按时间倒序（最近先）。
     * 身份轴 diff：新增痕 old 四件全 null、删除痕 new 四件全 null、移动/启停痕同身份 priority/
     * enabled 两侧前后可见；换指向＝旧身份删除痕＋新身份新增痕两痕成对。append-only 跨行存活
     * ——留痕读面不要求配置存在（未知键空清单 200 非 404，空清单＝从未编排过）。回滚＝按痕
     * 旧值写回（重排/重建候选＝一次新编排留新痕）。
     */
    public List<AiplatformModelConfigCandidateTraceResponse> listTraces(String configKey) {
        return aiplatformClient.listConfigCandidateTraces(configKey).stream()
                .map(AiplatformModelConfigCandidateAppService::toTrace)
                .toList();
    }

    /**
     * 候选增（透传 aiplatform）——新候选入队：priority 缺省＝追加队尾、显式 1..队尾+1＝插位
     * （既有候选顺移，越界 400 PRJ_090）；候选身份＝通道×实际模型名队列内唯一（409 PRJ_091）；
     * 通道须已有行（400 PRJ_071）、providerKey/modelName 必填（400 PRJ_088）。配置无候选行时
     * 配置行现列即隐式首选候选（先进队列再插新行不被顶掉）。回执＝整队列（编排结果一次
     * 可见）。创建缺省肢（priority Integer/enabled Boolean 装箱）在 wire 请求体上保真——null
     * 在场＝provider 缺省追加队尾/启用，不臆造默认值。
     */
    public List<AiplatformModelConfigCandidateResponse> addCandidate(
            String configKey, AiplatformModelConfigCandidateCreateCommand command) {
        return toQueue(aiplatformClient.addConfigCandidate(configKey,
                new AiplatformModelConfigCandidateCreateWireRequest(
                        command.providerKey(), command.modelName(),
                        command.priority(), command.enabled())));
    }

    /**
     * 候选改（透传 aiplatform）——寻址＝队列序（无行 404 PRJ_089）：providerKey/modelName 各自
     * 缺省＝保持现值（换指向即换候选身份——留痕＝旧身份删除痕＋新身份新增痕）；enabled 缺省
     * ＝保持、显式 true/false 才翻转；priority 缺省＝原地（改是寻址动词缺省不动位——与增的
     * 「缺省＝队尾」不同属），显式值＝移动目标队列序（区间候选顺移补位——排序即此）。动到队列
     * 头（priority 1）＝配置行现列镜像跟随。值面无动＝幂等回执不落痕；回滚＝留痕旧值写回
     * （一次新编排留新痕）。<strong>四肢缺省肢在 wire 请求体上保真</strong>（可空肢 null 在场
     * ＝保持现值，不臆造默认值）。回执＝整队列。
     */
    public List<AiplatformModelConfigCandidateResponse> updateCandidate(
            String configKey, int priority, AiplatformModelConfigCandidateUpdateCommand command) {
        return toQueue(aiplatformClient.updateConfigCandidate(configKey, priority,
                new AiplatformModelConfigCandidateUpdateWireRequest(
                        command.providerKey(), command.modelName(),
                        command.enabled(), command.priority())));
    }

    /**
     * 候选删（透传 aiplatform）——删该队列序的候选（无行 404 PRJ_089）：后续候选顺移补位
     * （priority 密集无空洞——补位候选各留同身份移动痕）。最后一个候选不可删（409 PRJ_092
     * ——配置供给定义非空，整队下线走配置停用不删空）。删成留痕 new 全 null；回滚＝按痕旧值
     * 原位重建。操作者经框架透传头落痕（缺头由 provider 域面守卫 PRJ_034 拦，admin 不拦）。
     * 回执＝整队列（压实结果一次可见——区别于模型配置删除口的 void）。
     */
    public List<AiplatformModelConfigCandidateResponse> deleteCandidate(String configKey, int priority) {
        return toQueue(aiplatformClient.deleteConfigCandidate(configKey, priority));
    }

    /** wire 整队列 → 北向整队列（四端点回执同形——逐行直通，BFF 零推导零重排）。 */
    private static List<AiplatformModelConfigCandidateResponse> toQueue(
            List<AiplatformModelConfigCandidateWireResponse> wires) {
        return wires.stream()
                .map(AiplatformModelConfigCandidateAppService::toCandidate)
                .toList();
    }

    /** wire 候选行 → 北向候选行（队列序/通道/实际模型名/行级启停＋最近写者——逐字段直通，BFF 零推导）。 */
    private static AiplatformModelConfigCandidateResponse toCandidate(AiplatformModelConfigCandidateWireResponse wire) {
        return new AiplatformModelConfigCandidateResponse(
                wire.priority(), wire.providerKey(), wire.modelName(), wire.enabled(),
                wire.operatorId(), wire.operatorName(), wire.updatedAt());
    }

    /** wire 留痕行 → 北向留痕行（old/new 四件对快照——逐字段直通，BFF 零推导）。 */
    private static AiplatformModelConfigCandidateTraceResponse toTrace(AiplatformModelConfigCandidateTraceWireResponse wire) {
        return new AiplatformModelConfigCandidateTraceResponse(
                wire.id(),
                wire.oldPriority(), wire.oldProviderKey(), wire.oldModelName(), wire.oldEnabled(),
                wire.newPriority(), wire.newProviderKey(), wire.newModelName(), wire.newEnabled(),
                wire.operatorId(), wire.operatorName(), wire.operatedAt());
    }
}
