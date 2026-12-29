package com.semgravio.admin.aiplatform.application;

import java.util.List;

import com.semgravio.admin.aiplatform.application.dto.query.AiplatformWorkspaceQuery;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformReclaimResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkspaceDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformWorkspaceSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformReclaimWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformWorkspaceDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformWorkspaceListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformWorkspaceSummaryWireResponse;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import com.cartisan.web.response.PageResponse;
import org.springframework.stereotype.Service;

/**
 * aiplatform 沙箱域 BFF 应用服务——观测面（清单两维过滤/详情全量）＋四干预动作（唤醒/强制休眠/
 * 强制重建/封存），issue #66。
 *
 * <p>admin 作为 BFF：调接口 + DTO 转换，不持业务逻辑、不持沙箱数据、不记业务审计（操作留痕归
 * aiplatform 动作行）。下游错误已由 {@link AiplatformClient} 统一翻译为 {@link AiplatformUpstreamException}
 * （provider 信封原样透传，spec #62 定稿：aiplatform 不做映射），本层不再 try/catch。</p>
 *
 * <p>四干预动作的回执＝详情 DTO（动作后的观测详情、新事实），与详情读同一映射；操作者身份经框架
 * {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传（identity 同款，AppService 不经手）。
 * 动作回执的实态列是动作前采样帧（#487：desiredState/status 即时生效，containerState 等下轮
 * 采样刷新）——动作后立即轮询看到旧实态属预期。</p>
 *
 * <p>分页（spec #62 平台分页统一决议目标态）：北向请求 page <strong>1-based</strong>，出站直传
 * 零换算；回显取 provider 回报的 page/size 原值（含 provider clamp 后的值），BFF 不重复夹取。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformWorkspaceAppService {

    private final AiplatformClient aiplatformClient;

    public AiplatformWorkspaceAppService(AiplatformClient aiplatformClient) {
        this.aiplatformClient = aiplatformClient;
    }

    /**
     * 沙箱清单（三维过滤，透传 aiplatform，issue #164 增 projectId）——期望态/实态分示发现漂移：
     * desired（1=运行 2=休眠 3=封存）/actual（1=运行中 2=已停止 3=无容器 4=未知）均单选、可组合、
     * 可缺省；projectId 按所属项目精确筛选（查无/非数值＝空清单 200）；新沙箱在前（provider 定死
     * TSID 倒序）。实态列与卷大小为采样快照（aiplatform #487，issue #126）：扫描轮采样落库约 5 分钟
     * 新鲜度，sampledAt 标注采样时刻——未采样三字段全 null。另带在册失联标记 lostAt（aiplatform
     * #488，issue #127，纯透传不改语义）：非 null＝项目行已删而物理资源仍在。
     */
    public PageResponse<AiplatformWorkspaceSummaryResponse> list(AiplatformWorkspaceQuery query, int page, int size) {
        PageResponse<AiplatformWorkspaceSummaryWireResponse> wirePage = aiplatformClient.listWorkspaces(
                new AiplatformWorkspaceListWireRequest(query.desired(), query.actual(), query.projectId()),
                page, size);
        List<AiplatformWorkspaceSummaryResponse> items = wirePage.items().stream()
                .map(AiplatformWorkspaceAppService::toSummary)
                .toList();
        // 回显 provider 的 page/size 原值（1-based，含 clamp 后值）——不是北向入参回声
        return new PageResponse<>(items, wirePage.total(), wirePage.page(), wirePage.size());
    }

    /**
     * 沙箱详情（透传 aiplatform）——清单行超集：全量字段＋所属项目引用＋中间件资源清单
     * （连接串原文，容器内回环形态）＋置备失败原因/封存包寻址键/审计列。
     */
    public AiplatformWorkspaceDetailResponse getDetail(String id) {
        return toDetail(aiplatformClient.getWorkspace(id));
    }

    /**
     * 唤醒（透传 aiplatform）——收敛到 READY＋（已生成项目）应用在服，同步等结果；容器缺失/被杀
     * 走幂等重建（卷保留）；封存态走深度唤醒（解包回卷＋依赖重装，分钟级）。回执＝动作后的观测详情。
     */
    public AiplatformWorkspaceDetailResponse wake(String id) {
        return toDetail(aiplatformClient.wakeWorkspace(id));
    }

    /**
     * 强制休眠（透传 aiplatform）——管理员的即时止损口：删容器保卷、期望态置休眠；已休眠＝幂等成功。
     * 封存态拒 400 WSP_009、run 在途拒 409 WSP_015、收敛任务在途 409 WSP_017——原样透传。
     */
    public AiplatformWorkspaceDetailResponse hibernate(String id) {
        return toDetail(aiplatformClient.hibernateWorkspace(id));
    }

    /**
     * 强制重建（透传 aiplatform）——「预览死了」型漂移的标准化处置：在跑但坏了的容器也杀（卷保留），
     * 走唤醒内核同一重建路径收敛回 READY。封存态拒 400 WSP_009（先唤醒）、重建重试上限落 FAILED
     * 时 500 WSP_010（可再触发）——原样透传。
     */
    public AiplatformWorkspaceDetailResponse rebuild(String id) {
        return toDetail(aiplatformClient.rebuildWorkspace(id));
    }

    /**
     * 封存（透传 aiplatform）——动作序同闲置满期的自动封存：删容器→整卷打包落平台存储→期望态置
     * 封存＋包元数据→删卷；RUNNING 起点可用（即时深回收）。重复封存拒 400 WSP_009——原样透传。
     */
    public AiplatformWorkspaceDetailResponse seal(String id) {
        return toDetail(aiplatformClient.sealWorkspace(id));
    }

    /**
     * 工作区级一键回收（透传 aiplatform，issue #129 镜像 aiplatform #490）——单台三清（容器/
     * 卷/注册表行），项目行与其余资产不动（回执 projectRow＝UNTOUCHED）；#488 在册失联行的
     * 人工裁决出口。回执＝同形回收报告：三面逐面 CLEAN/RESIDUE/UNKNOWN＋residueFree 零残留
     * 判据（UNKNOWN 不算清——回执如实红不报错重试，残留归收编通道）＋runsStopped。操作者经
     * 框架 {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传落痕（AppService 不
     * 经手；平台 #755 起两头必填，缺任一 400 WSP_020＝数字业务码 1020 由 provider 裁决原样
     * 透传——被拒不落行）；错误（404 WSP_001〔含畸形 id〕、销毁自身失败
     * 500〔未成不留痕可重试〕）经 {@link AiplatformClient} 原样透传，本层不 try/catch。
     */
    public AiplatformReclaimResponse reclaim(String id) {
        return toReclaim(aiplatformClient.reclaimWorkspace(id));
    }

    private static AiplatformReclaimResponse toReclaim(AiplatformReclaimWireResponse wire) {
        return new AiplatformReclaimResponse(
                wire.scope(), wire.projectId(), wire.workspaceId(), wire.runsStopped(),
                wire.container(), wire.volume(), wire.registryRow(), wire.projectRow(),
                wire.residueFree(), wire.operatorId(), wire.operatorName(), wire.reclaimedAt());
    }

    private static AiplatformWorkspaceSummaryResponse toSummary(AiplatformWorkspaceSummaryWireResponse wire) {
        return new AiplatformWorkspaceSummaryResponse(
                wire.workspaceId(), wire.containerName(),
                wire.kind(), wire.kindName(), wire.status(), wire.statusName(),
                wire.desiredState(), wire.desiredStateName(),
                wire.containerState(), wire.containerStateName(),
                wire.lastTouchAt(), wire.volumeSizeBytes(), wire.sampledAt(), wire.lostAt(),
                wire.sealedAt(), wire.archiveSizeBytes(),
                wire.project() == null ? null : toProjectRef(wire.project()));
    }

    private static AiplatformWorkspaceDetailResponse toDetail(AiplatformWorkspaceDetailWireResponse wire) {
        return new AiplatformWorkspaceDetailResponse(
                wire.workspaceId(), wire.containerName(), wire.networkName(),
                wire.kind(), wire.kindName(), wire.status(), wire.statusName(), wire.provisionError(),
                wire.desiredState(), wire.desiredStateName(),
                wire.containerState(), wire.containerStateName(),
                wire.lastTouchAt(), wire.volumeSizeBytes(), wire.sampledAt(), wire.lostAt(), wire.sealedAt(),
                wire.archivePath(), wire.archiveSizeBytes(), wire.createdAt(), wire.updatedAt(),
                wire.resources() == null ? null : wire.resources().stream()
                        .map(AiplatformWorkspaceAppService::toMiddlewareResource)
                        .toList(),
                wire.project() == null ? null : toProjectRef(wire.project()));
    }

    private static AiplatformWorkspaceSummaryResponse.ProjectRef toProjectRef(
            AiplatformWorkspaceSummaryWireResponse.ProjectRef wire) {
        return new AiplatformWorkspaceSummaryResponse.ProjectRef(
                wire.projectId(), wire.name(), wire.archived(), wire.keepRunning());
    }

    private static AiplatformWorkspaceDetailResponse.MiddlewareResourceObservation toMiddlewareResource(
            AiplatformWorkspaceDetailWireResponse.MiddlewareResourceObservation wire) {
        return new AiplatformWorkspaceDetailResponse.MiddlewareResourceObservation(
                wire.kind(), wire.containerName(), wire.internalUrl());
    }
}
