package com.semgravio.admin.aiplatform.endpoints.controller;

import com.semgravio.admin.aiplatform.application.AiplatformFlywheelAppService;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformFlywheelStatsResponse;
import com.semgravio.admin.constants.AdminScopes;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.security.annotation.RequirePermission;
import com.cartisan.web.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

/**
 * AI 平台飞轮控制器——BFF 纯观测单读口（飞轮三个数统计：按项目分页＋有命中／无命中分组
 * 汇总），issue #145（#137 阶段 8，镜像 provider aiplatform #643／ADR-0058）。
 *
 * <p>北向 {@code GET /api/admin/aiplatform/flywheel-stats} 逐字镜像 aiplatform
 * {@code /api/backoffice/flywheel-stats}——分页基准（page 1-based，缺省 1/20）与 provider
 * 同形；行序服务端定死＝项目 id 倒序（provider {@code Pagination} 的 sort 组件不镜像——
 * 排序不开放）。错误经 {@code AiplatformUpstreamErrorAdvice} 原样透传。</p>
 *
 * <p>权限码：读 {@code knowledge:read} 一码（知识观测 + 飞轮统计共用）。操作者身份透传不涉及（纯读口）。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/flywheel-stats")
@Validated
@Tag(name = "Admin Aiplatform Flywheel", description = "AI 平台 · 飞轮三个数")
public class AiplatformFlywheelController {

    private final AiplatformFlywheelAppService flywheelAppService;

    public AiplatformFlywheelController(AiplatformFlywheelAppService flywheelAppService) {
        this.flywheelAppService = flywheelAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏——spec #62）；本端点仅 provider 侧 400 框架信封（绑定失败）透传。
    @GetMapping
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:knowledge:read",
            name = "AI 平台 / 知识观测查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "飞轮三个数统计（按项目分页＋分组汇总）——透传 aiplatform",
            description = "只看趋势、不打分不设目标（#643）。每个项目一行：projectId、"
                    + "projectName（项目名快照，取最新提炼记录，无记录回落当前项目名）、"
                    + "modificationRounds（修改轮数＝第一次生成之后的用户面版本 v2、v3……"
                    + "条数，取提炼处理记录里版本号大于 1 的条数）、missedRounds（没做对"
                    + "轮数＝其中判定「需求写明了但没做对」的轮数，同一轮多条只算一轮）、"
                    + "hitCount（命中次数＝含命中条目的留痕条数）、latestHitAt（最近命中"
                    + "时间，从未命中为 null）、hasHit（是否有命中；检索成功但 0 条与降级"
                    + "都算无命中）。summary 给有命中／无命中两组项目数与两组的平均修改"
                    + "轮数、平均没做对轮数（<strong>全量项目口径，不随分页变化</strong>；"
                    + "组内零项目平均值为 0）。没有版本或没有提炼记录的项目返回 0，不报错；"
                    + "空数据返回零值。keyword 项目名包含匹配筛选（可缺省，缺省＝不限；total/summary"
                    + " 按筛选后项目口径——#755 平台最终契约）。行序服务端定死＝项目 id 倒序（sort 参数不镜像——排序"
                    + "不开放）；page 1 基（缺省 1）、size 缺省 20（provider 上界 100），"
                    + "clamp 由 provider 执行、回显 provider 回报值；total 为 JSON string"
                    + "（cartisan-web 对 Long/long 均注册 ToStringSerializer——provider "
                    + "primitive long 同出 JSON string，与清单类端点 PageResponse total 同口径）。只读，不写任何表。绑定裁决：非整数 page/size 在"
                    + "本服务绑定层 404（框架类型不匹配口径，不到 provider）；provider 侧"
                    + "绑定失败 400 框架信封透传。")
    public ApiResponse<AiplatformFlywheelStatsResponse> stats(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(flywheelAppService.getStats(keyword, page, size));
    }
}
