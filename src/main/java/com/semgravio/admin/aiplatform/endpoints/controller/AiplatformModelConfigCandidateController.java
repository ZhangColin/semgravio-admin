package com.semgravio.admin.aiplatform.endpoints.controller;

import java.util.List;

import com.semgravio.admin.aiplatform.application.AiplatformModelConfigCandidateAppService;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigCandidateCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigCandidateUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformModelConfigCandidateResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformModelConfigCandidateTraceResponse;
import com.semgravio.admin.constants.AdminScopes;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.security.annotation.RequirePermission;
import com.cartisan.web.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 平台候选队列控制器——BFF 候选队列域五端点（父 spec #137 阶段 2，issue #139，镜像
 * provider aiplatform #559 的 {@code BackofficeModelConfigCandidateController}）。候选队列是
 * <strong>模型配置的子资源</strong>：全挂 #138 落地的 {@code /model-configs/{configKey}} 路径下
 * （{@code .../candidates}），寻址段 {@code configKey}（配置语义键）＋{@code priority}（队列序）。
 *
 * <p>北向路径逐字镜像 aiplatform {@code /api/backoffice/model-configs/{configKey}/candidates/**}
 * （前缀换 {@code /api/admin/aiplatform}）。候选语义（候选身份＝通道×实际模型名队列内唯一、
 * priority 升序＝队列序、主备＝前两名、配置行现列恒＝队列头、追加/插位、改序启停换指向、
 * 最后一个候选不可删、留痕 append-only 身份轴 diff）全由 provider 裁决，BFF 零推导零校验。
 * <strong>四端点回执同形＝整队列</strong>（清单与增/改/删三写口皆回 List——编排结果一次可见）。
 * 错误经 {@code AiplatformUpstreamErrorAdvice} 原样透传（如 404 PRJ_066→4066、404 PRJ_089→
 * 4089、400 PRJ_088/090/071/034→4088/4090/4071/4034、409 PRJ_091/092→4091/4092）。</p>
 *
 * <p>权限码：读 {@code model-config:read} 一码挂两读端点（清单/留痕——复用配置读码零新读码，
 * 候选队列随模型配置详情/抽屉呈现，与 traces 先例一致）；写 {@code candidate:create/update/
 * delete} 三码——<strong>候选误操作面与配置本体不同，分权有意义</strong>（持配置三写码不自动
 * 可动候选队列，反之亦然）；读写分权、每写操作一码惯例。写口操作者身份由框架
 * {@code OpenApiClient} 自动透传 {@code X-User-Id/X-User-Name} 出站头（写操作必留痕，缺头由
 * provider 域面守卫 PRJ_034 拦，admin 不拦）。不立菜单叶（随模型配置详情/抽屉）。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/model-configs/{configKey}/candidates")
@Validated
@Tag(name = "Admin Aiplatform Model Config Candidate", description = "AI 平台 · 候选队列维护（模型配置子资源：增删/改序启停＋编排留痕）")
public class AiplatformModelConfigCandidateController {

    private final AiplatformModelConfigCandidateAppService candidateAppService;

    public AiplatformModelConfigCandidateController(AiplatformModelConfigCandidateAppService candidateAppService) {
        this.candidateAppService = candidateAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏）；错误码以 description 文档化（PRJ_066/088~092 等）。

    @GetMapping
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:model-config:read",
            name = "AI 平台 / 模型配置查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "候选队列读面（priority 升序＝队列序）——透传 aiplatform",
            description = "该配置全部候选行按队列序（priority 升序——主备＝队列前两名；<strong>含"
                    + "停用行</strong>——启停过滤是装配语义，读面不剔除）：队列序/通道/实际模型名/"
                    + "行级启停＋最近写者。候选身份＝通道×实际模型名（队列内唯一——同故障物理单元"
                    + "无备胎价值）；配置行现列恒＝队列头（priority 1 镜像不变式）；配置无候选行时"
                    + "配置行现列即隐式首选候选。寻址键 configKey 透传不解析不预校验，配置不存在 "
                    + "404 <strong>PRJ_066</strong>（数字业务码 4066）。候选队列是模型配置子资源，"
                    + "随模型配置详情/抽屉呈现（不立菜单叶）。读面复用 model-config:read。")
    public ApiResponse<List<AiplatformModelConfigCandidateResponse>> list(@PathVariable String configKey) {
        return ApiResponse.ok(candidateAppService.listCandidates(configKey));
    }

    @PostMapping
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:candidate:create",
            name = "AI 平台 / 候选创建",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "候选增（追加/插位；编排留痕）——透传 aiplatform",
            description = "新候选入队：priority 缺省＝追加队尾、显式 1..队尾+1＝插位（既有候选顺移，"
                    + "越界 400 <strong>PRJ_090</strong>＝4090）；候选身份＝通道×实际模型名，队列内"
                    + "唯一（重复 409 <strong>PRJ_091</strong>＝4091——同故障物理单元无备胎价值，换"
                    + "实际模型名或通道）；通道须已有行（400 <strong>PRJ_071</strong>＝4071——先建"
                    + "通道行）；providerKey/modelName 必填（400 <strong>PRJ_088</strong>＝4088）；"
                    + "enabled 缺省 true、false＝读面剔除不参队（Boolean 装箱，null 出站在场＝provider "
                    + "缺省）。配置无候选行时配置行现列即隐式首选候选（先进队列再插新行不被顶掉）。"
                    + "<strong>回执＝整队列</strong>（编排结果一次可见）。变更下一轮命令构建即生效"
                    + "（resolve 动态查库）。入队即落痕（old 全 null）。配置不存在 404 "
                    + "<strong>PRJ_066</strong>（4066）；X-User-Id/X-User-Name 透传头必留痕（缺头 400 "
                    + "<strong>PRJ_034</strong>＝4034）。")
    public ApiResponse<List<AiplatformModelConfigCandidateResponse>> add(
            @PathVariable String configKey, @RequestBody AiplatformModelConfigCandidateCreateCommand command) {
        return ApiResponse.ok(candidateAppService.addCandidate(configKey, command));
    }

    @PutMapping("/{priority}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:candidate:update",
            name = "AI 平台 / 候选维护",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "候选改（换指向/启停/移动排序；寻址＝队列序；留痕）——透传 aiplatform",
            description = "寻址＝队列序（无行 404 <strong>PRJ_089</strong>＝4089）：providerKey/"
                    + "modelName 各自<strong>缺省＝保持现值</strong>（换指向即换候选身份——留痕＝旧身份"
                    + "删除痕＋新身份新增痕；撞既有身份 409 <strong>PRJ_091</strong>＝4091、通道不存在 "
                    + "400 <strong>PRJ_071</strong>＝4071）；enabled 缺省＝保持、显式 true/false 才翻转"
                    + "（行级启停——false＝读面剔除不参队）；priority 缺省＝原地（改是寻址动词缺省不动位"
                    + "——与增的「缺省＝队尾」不同属），显式值＝移动目标队列序（区间候选顺移补位——"
                    + "<strong>排序即此</strong>，越界 400 <strong>PRJ_090</strong>＝4090）。动到队列头"
                    + "（priority 1）＝配置行现列镜像跟随。<strong>缺省肢在 wire 请求体上保真</strong>"
                    + "（四肢 Boolean/Integer 装箱，null 在场＝保持现值，不臆造默认值）。值面无动＝"
                    + "幂等回执不落痕；回滚＝留痕旧值写回（一次新编排留新痕）。<strong>回执＝整队列"
                    + "</strong>。配置不存在 404 <strong>PRJ_066</strong>（4066）；X-User-Id/X-User-Name "
                    + "必留痕（缺头 400 <strong>PRJ_034</strong>＝4034）。HTTP <strong>PUT</strong> 动词。")
    public ApiResponse<List<AiplatformModelConfigCandidateResponse>> update(
            @PathVariable String configKey, @PathVariable int priority,
            @RequestBody AiplatformModelConfigCandidateUpdateCommand command) {
        return ApiResponse.ok(candidateAppService.updateCandidate(configKey, priority, command));
    }

    @DeleteMapping("/{priority}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:candidate:delete",
            name = "AI 平台 / 候选删除",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "候选删（队列压实；编排留痕）——透传 aiplatform",
            description = "删该队列序的候选（无行 404 <strong>PRJ_089</strong>＝4089）：后续候选顺移"
                    + "补位（priority 密集无空洞——补位候选各留同身份移动痕）。<strong>最后一个候选不可"
                    + "删</strong>（409 <strong>PRJ_092</strong>＝4092——配置供给定义非空，整队下线走"
                    + "配置停用不删空）。删成留痕 new 全 null；回滚＝按痕旧值原位重建（一次新编排留新痕）。"
                    + "<strong>回执＝整队列</strong>（压实结果一次可见——区别于配置删除口的 data null）。"
                    + "配置不存在 404 <strong>PRJ_066</strong>（4066）；X-User-Id/X-User-Name 必留痕"
                    + "（缺头 400 <strong>PRJ_034</strong>＝4034）。HTTP <strong>DELETE</strong> 动词。")
    public ApiResponse<List<AiplatformModelConfigCandidateResponse>> delete(
            @PathVariable String configKey, @PathVariable int priority) {
        return ApiResponse.ok(candidateAppService.deleteCandidate(configKey, priority));
    }

    @GetMapping("/traces")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:model-config:read",
            name = "AI 平台 / 模型配置查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "候选编排留痕读面（历史可查，回滚依据）——透传 aiplatform",
            description = "该配置候选全部编排留痕按时间倒序（最近先）：<strong>身份轴前后快照</strong>"
                    + "（新增痕 old 四件全 null、删除痕 new 四件全 null、移动/启停/换指向＝同身份 "
                    + "priority/enabled 前后可见——换指向即换身份，旧身份删除痕＋新身份新增痕两痕成对）"
                    + "＋操作者＋时刻；同一编排多痕 µs 步进、读面倒序＝生成序逆。append-only 跨行存活。"
                    + "回滚＝按痕旧值写回（重排/重建候选＝一次新编排留新痕，不做版本树）。"
                    + "<strong>留痕读面不要求配置存在</strong>——未知键空清单 200 非 404（空清单＝从未"
                    + "编排过，行读面负责 404 判别）。留痕读面复用 model-config:read。")
    public ApiResponse<List<AiplatformModelConfigCandidateTraceResponse>> traces(
            @PathVariable String configKey) {
        return ApiResponse.ok(candidateAppService.listTraces(configKey));
    }
}
