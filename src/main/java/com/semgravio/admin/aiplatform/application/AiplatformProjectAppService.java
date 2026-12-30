package com.semgravio.admin.aiplatform.application;

import java.util.List;

import com.semgravio.admin.aiplatform.application.dto.command.AiplatformKeepRunningToggleCommand;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformProjectQuery;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformConversationEntryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformKeepRunningActionResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformOrderBriefResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformPrdResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectFileContentResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectFilesPackageResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectFilesResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectSummaryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformReclaimResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformVersionDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformVersionResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformConversationEntryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKeepRunningActionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformKeepRunningToggleWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformOrderBriefWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformPrdWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectFileContentWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectFilesWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectListWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformProjectSummaryWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformReclaimWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformVersionDetailWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformVersionWireResponse;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import com.cartisan.openapi.client.BinaryResponse;
import com.cartisan.web.response.PageResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

/**
 * aiplatform 项目域 BFF 应用服务——项目读路径聚合（清单五维检索 / 详情带订单引用与成本指针 /
 * 对话史 / PRD / 版本列表与详情 / 文件区三端点）＋「保持运行」开关写口，issue #65 + #71 + #159。
 *
 * <p>admin 作为 BFF：调接口 + DTO 转换，不持业务逻辑、不持项目数据、不记业务审计（审计归
 * aiplatform）。下游错误已由 {@link AiplatformClient} 统一翻译为 {@link AiplatformUpstreamException}
 * （provider 信封原样透传，spec #62 定稿：aiplatform 不做映射），本层不再 try/catch。载荷类字段
 * （对话史 question/closing/attachments/quote/failure、版本 closing、成本 cost map）JSON 原样透传——BFF 不解读
 * 载荷内部结构（provider 契约的开放对象）。</p>
 *
 * <p>分页（spec #62 平台分页统一决议目标态）：北向请求 page <strong>1-based</strong>，出站直传
 * 零换算；回显取 provider 回报的 page/size 原值（含 provider clamp 后的值），BFF 不重复夹取。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformProjectAppService {

    private final AiplatformClient aiplatformClient;

    public AiplatformProjectAppService(AiplatformClient aiplatformClient) {
        this.aiplatformClient = aiplatformClient;
    }

    /**
     * 项目清单（多维检索，透传 aiplatform，issue #164）——状态三档单选（1=进行中 3=已归档，缺省＝全部、
     * 归档项目缺省含）/创建时间区间/ownerAccountId 精确/projectId 精确/keepRunning 开关/keyword
     * （项目名或所属用户显示名包含匹配）/containerStatus 六档（1=未生成 2=启动中 3=已封存 4=休眠
     * 5=运行中 6=异常），新项目在前（provider 定死 TSID 倒序）。{@code externalId} 已随平台最终契约删除。
     */
    public PageResponse<AiplatformProjectSummaryResponse> list(AiplatformProjectQuery query, int page, int size) {
        PageResponse<AiplatformProjectSummaryWireResponse> wirePage = aiplatformClient.listProjects(
                new AiplatformProjectListWireRequest(query.status(), query.createdFrom(), query.createdTo(),
                        query.ownerAccountId(), query.projectId(), query.keepRunning(),
                        query.keyword(), query.containerStatus()),
                page, size);
        List<AiplatformProjectSummaryResponse> items = wirePage.items().stream()
                .map(AiplatformProjectAppService::toSummary)
                .toList();
        // 回显 provider 的 page/size 原值（1-based，含 clamp 后值）——不是北向入参回声
        return new PageResponse<>(items, wirePage.total(), wirePage.page(), wirePage.size());
    }

    /**
     * 按归属账号查项目清单（供平台用户详情「名下项目」组合端点使用，issue #162）——出站
     * {@code GET /api/backoffice/projects?ownerAccountId=}，精确筛选；查无/非数值返回空清单 200。
     * 行映射与项目清单同形（复用 {@link #toSummary}）。
     */
    public PageResponse<AiplatformProjectSummaryResponse> listByOwner(String ownerAccountId, int page, int size) {
        PageResponse<AiplatformProjectSummaryWireResponse> wirePage =
                aiplatformClient.listProjectsByOwner(ownerAccountId, page, size);
        List<AiplatformProjectSummaryResponse> items = wirePage.items().stream()
                .map(AiplatformProjectAppService::toSummary)
                .toList();
        return new PageResponse<>(items, wirePage.total(), wirePage.page(), wirePage.size());
    }

    /**
     * 项目详情（透传 aiplatform）——清单字段全量 + 订单引用（activeOrder 未终结/latestOrder 最近）
     * + 成本指针（costSummary：按币种 BigDecimal + unpriced 标记）+ 保持运行四件（#740/#741）。
     */
    public AiplatformProjectDetailResponse getDetail(String id) {
        return toDetail(aiplatformClient.getProject(id));
    }

    /**
     * 「保持运行」开关写口（透传 aiplatform，issue #159 镜像 aiplatform #739–#743）——打开/关闭
     * 项目上的手动开关，返回更新后的项目详情（含 keepRunning / keepRunningNote /
     * keepRunningEnabledAt / keepRunningStarting）。请求体 {@code {enabled, note?}} 原样出站：
     * enabled 必填（无缺省翻转语义）、note 可选至多 200 字，缺 enabled／备注超长／未生成项目
     * 打开／操作者缺失（PRJ_112/PRJ_110/PRJ_111/PRJ_109）全归 provider 裁决原样透传，BFF 不
     * 前置拦截不二次校验。操作者身份经框架 {@code RequestContext}→{@code X-User-Id/X-User-Name}
     * 自动透传（缺失由 provider 400 PRJ_109 拒）。重复打开/重复关闭幂等成功；项目不存在 404
     * PRJ_001 原样透传；本层不 try/catch。
     */
    public AiplatformProjectDetailResponse setKeepRunning(String id, AiplatformKeepRunningToggleCommand command) {
        // 命令体可选绑定（provider 形态）：缺 body＝null 透传（provider 判 400 PRJ_112），admin 不前置拦截
        return toDetail(aiplatformClient.setProjectKeepRunning(id,
                new AiplatformKeepRunningToggleWireRequest(
                        command == null ? null : command.enabled(),
                        command == null ? null : command.note())));
    }

    /**
     * 项目「保持运行」开关操作记录（透传 aiplatform，issue #164，镜像平台 #748）——出站
     * {@code GET /api/backoffice/projects/{id}/keep-running-actions}，分页新在前（actedAt 倒序，
     * provider 定死）；操作者两肢＋动作码与名＋备注＋动作时间。项目不存在或畸形 id 404 PRJ_001
     * 原样透传（本层不 try/catch）。分页 1-based 直传零换算、回显 provider 回报值。
     */
    public PageResponse<AiplatformKeepRunningActionResponse> listKeepRunningActions(String id, int page, int size) {
        PageResponse<AiplatformKeepRunningActionWireResponse> wirePage =
                aiplatformClient.listProjectKeepRunningActions(id, page, size);
        List<AiplatformKeepRunningActionResponse> items = wirePage.items().stream()
                .map(AiplatformProjectAppService::toKeepRunningAction)
                .toList();
        return new PageResponse<>(items, wirePage.total(), wirePage.page(), wirePage.size());
    }

    /**
     * 项目对话史（透传 aiplatform）——对话面全量同序（id 升序＝对话序），kind Integer code +
     * kindName 中文名（provider 出口提供，aiplatform#186）随行；questionOrdinal「第 N 问」序号
     * 随行（#140 对接 aiplatform #660 第 2 节①——kind=3 携带、其余 kind 为 null，provider 读口
     * 按对话史重算服务端单源，BFF 纯透传不复算）。sessionSource 会话来源对随设计线退役已删
     * （aiplatform #611）。
     */
    public List<AiplatformConversationEntryResponse> getConversation(String id) {
        return aiplatformClient.getConversation(id).stream()
                .map(AiplatformProjectAppService::toConversationEntry)
                .toList();
    }

    /**
     * 项目 PRD（透传 aiplatform）——工作区 docs/PRD.md 直读（v1 无版本链只最新版），
     * markdown 正文 + updatedAt（文件 mtime，秒精度 Instant）。
     */
    public AiplatformPrdResponse getPrd(String id) {
        AiplatformPrdWireResponse wire = aiplatformClient.getPrd(id);
        return new AiplatformPrdResponse(wire.projectId(), wire.content(), wire.updatedAt());
    }

    /**
     * 项目版本列表（透传 aiplatform）——git log 即版本序列，新→旧定死；每条带三个标记字段
     * （versionNo 版本号 vN／current 序列首条＝最新交付／confirmed 项目确认指针所指、已用于签约——
     * 下单时冻结为订单的 confirmedVersionNo）；零版本＝空列表非错误。
     */
    public List<AiplatformVersionResponse> listVersions(String id) {
        return aiplatformClient.listVersions(id).stream()
                .map(AiplatformProjectAppService::toVersion)
                .toList();
    }

    /**
     * 项目版本详情（透传 aiplatform）——版本元数据＋closing 载荷位（恒 null：版本不挂收尾卡，
     * 收尾卡内容在对话史 kind=5 条目；载荷位是开放对象，携带对象时 Map 原样透传不解读）；
     * ref＝commit hash（hex 40 位）。
     */
    public AiplatformVersionDetailResponse getVersion(String id, String ref) {
        return toVersionDetail(aiplatformClient.getVersion(id, ref));
    }

    /**
     * 项目文件树（透传 aiplatform）——交付文件视图＝工作区剔除非交付物后的 [{path, size}] 清单，
     * 按路径稳定排序；只列文件（目录由前端按路径段合成）。未下单项目可浏览（排障不依赖成交）。
     */
    public AiplatformProjectFilesResponse getFiles(String id) {
        AiplatformProjectFilesWireResponse wire = aiplatformClient.getProjectFiles(id);
        return new AiplatformProjectFilesResponse(wire.projectId(), wire.files().stream()
                .map(AiplatformProjectAppService::toFileEntry)
                .toList());
    }

    /**
     * 项目文本文件内容（透传 aiplatform，「点看」）——path 工作区相对路径原样回传，只读策略
     * （机密/逃逸拒、1 MiB 上限、非文本拒 PRJ_020–023）全归 provider 裁决，BFF 不预检不解释。
     */
    public AiplatformProjectFileContentResponse getFileContent(String id, String path) {
        AiplatformProjectFileContentWireResponse wire = aiplatformClient.getProjectFileContent(id, path);
        return new AiplatformProjectFileContentResponse(wire.path(), wire.content());
    }

    /**
     * 下载项目文件包（透传 aiplatform）——tar.gz 二进制流 + provider 响应头 raw 值。
     * sealed/source 两态文件名由 provider 决定（封存包 {id}-archive.tar.gz 整卷口径 /
     * 即时源码包 {id}-source.tar.gz 交付口径），BFF 不判封存态、不重构文件名。
     */
    public AiplatformProjectFilesPackageResponse getFilesPackage(String id) {
        BinaryResponse binary = aiplatformClient.downloadProjectFilesPackage(id);
        // HttpHeaders 大小写不敏感取值；provider 契约恒带两头——缺头兜底为通用二进制附件（HTTP 合法性，
        // 非契约发明）——订单源码包同款
        String contentType = binary.headers().firstValue(HttpHeaders.CONTENT_TYPE)
                .orElse(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        String contentDisposition = binary.headers().firstValue(HttpHeaders.CONTENT_DISPOSITION)
                .orElse("attachment");
        return new AiplatformProjectFilesPackageResponse(binary.body(), contentType, contentDisposition);
    }

    /**
     * 项目级一键回收（透传 aiplatform，issue #129 镜像 aiplatform #490）——删除＋清残＋四面
     * 报告一次完成：在飞 run 先级联停止→工作区销毁→prj_* 真删级联（受理即删）；账户属主无
     * 会话凭证的项目不再裸操改挂属主、生成中项目回收不留僵尸任务。回执＝同形回收报告：四面
     * （容器/卷/注册表行/项目行）逐面 CLEAN/RESIDUE/UNKNOWN＋residueFree 零残留判据
     * （UNKNOWN 不算清——回执如实红不报错重试，物理销毁尽力而为不阻断记录删除，残留归收编
     * 通道）＋runsStopped。操作者经框架 {@code RequestContext}→{@code X-User-Id/X-User-Name}
     * 自动透传落痕（AppService 不经手；平台 #755 起两头必填，缺任一 400 PRJ_114＝数字业务码
     * 4114 由 provider 裁决原样透传——被拒不落行）；错误（404 PRJ_001、
     * 销毁自身失败 500〔未成不留痕可重试〕）经 {@link AiplatformClient} 原样透传，本层不
     * try/catch。
     */
    public AiplatformReclaimResponse reclaim(String id) {
        return toReclaim(aiplatformClient.reclaimProject(id));
    }

    private static AiplatformReclaimResponse toReclaim(AiplatformReclaimWireResponse wire) {
        return new AiplatformReclaimResponse(
                wire.scope(), wire.projectId(), wire.workspaceId(), wire.runsStopped(),
                wire.container(), wire.volume(), wire.registryRow(), wire.projectRow(),
                wire.residueFree(), wire.operatorId(), wire.operatorName(), wire.reclaimedAt());
    }

    private static AiplatformProjectSummaryResponse toSummary(AiplatformProjectSummaryWireResponse wire) {
        return new AiplatformProjectSummaryResponse(
                wire.id(), wire.name(),
                wire.ownerAccountId(), wire.ownerKind(), wire.ownerKindName(), wire.ownerDisplayName(),
                wire.type(), wire.typeName(), wire.status(), wire.statusName(), wire.archived(),
                wire.createdAt(), wire.updatedAt(), wire.keepRunning(),
                wire.previewUrl(), wire.containerStatus(), wire.containerStatusName());
    }

    private static AiplatformProjectDetailResponse toDetail(AiplatformProjectDetailWireResponse wire) {
        return new AiplatformProjectDetailResponse(
                wire.id(), wire.name(),
                wire.ownerAccountId(), wire.ownerKind(), wire.ownerKindName(), wire.ownerDisplayName(),
                wire.workspaceId(),
                wire.type(), wire.typeName(), wire.status(), wire.statusName(), wire.archived(),
                wire.createdAt(), wire.updatedAt(), wire.prdProducedAt(), wire.generatedAt(),
                wire.activeOrder() == null ? null : toOrderBrief(wire.activeOrder()),
                wire.latestOrder() == null ? null : toOrderBrief(wire.latestOrder()),
                wire.costSummary() == null ? null : new AiplatformProjectDetailResponse.CostSummary(
                        wire.costSummary().cost(), wire.costSummary().unpriced()),
                wire.needsUserSupplement(),
                wire.keepRunning(), wire.keepRunningNote(), wire.keepRunningEnabledAt(),
                wire.keepRunningStarting(),
                wire.previewUrl(), wire.containerStatus(), wire.containerStatusName());
    }

    private static AiplatformKeepRunningActionResponse toKeepRunningAction(
            AiplatformKeepRunningActionWireResponse wire) {
        return new AiplatformKeepRunningActionResponse(
                wire.id(), wire.action(), wire.actionName(), wire.note(),
                wire.operatorId(), wire.operatorName(), wire.actedAt());
    }

    private static AiplatformOrderBriefResponse toOrderBrief(AiplatformOrderBriefWireResponse wire) {
        return new AiplatformOrderBriefResponse(wire.id(), wire.status(), wire.statusName());
    }

    private static AiplatformConversationEntryResponse toConversationEntry(
            AiplatformConversationEntryWireResponse wire) {
        return new AiplatformConversationEntryResponse(
                wire.id(), wire.kind(), wire.kindName(),
                wire.runId(), wire.text(),
                wire.question(), wire.questionOrdinal(), wire.closing(), wire.attachments(), wire.quote(),
                wire.failure(), wire.answered(), wire.at());
    }

    private static AiplatformVersionResponse toVersion(AiplatformVersionWireResponse wire) {
        return new AiplatformVersionResponse(
                wire.commitHash(), wire.subject(), wire.versionNo(), wire.runId(), wire.rollbackFrom(),
                wire.committedAt(), wire.current(), wire.confirmed());
    }

    private static AiplatformVersionDetailResponse toVersionDetail(AiplatformVersionDetailWireResponse wire) {
        return new AiplatformVersionDetailResponse(
                wire.commitHash(), wire.subject(), wire.runId(), wire.rollbackFrom(),
                wire.committedAt(), wire.closing());
    }

    private static AiplatformProjectFilesResponse.FileEntry toFileEntry(
            AiplatformProjectFilesWireResponse.FileEntry wire) {
        return new AiplatformProjectFilesResponse.FileEntry(wire.path(), wire.size());
    }
}
