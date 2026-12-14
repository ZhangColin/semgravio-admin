package com.semgravio.admin.aiplatform.endpoints.controller;

import java.time.Instant;
import java.util.List;

import com.semgravio.admin.aiplatform.application.AiplatformSafetyRecordAppService;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformSafetyRecordWeeklyCountResponse;
import com.semgravio.admin.constants.AdminScopes;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.security.annotation.RequirePermission;
import com.cartisan.web.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 平台审核记录计数控制器——BFF 单读口（safety-records 面），issue #157（父 spec #149
 * 阶段 8，镜像 provider aiplatform #715 的 {@code BackofficeSafetyRecordController}）。
 *
 * <p>北向路径逐字镜像 aiplatform {@code /api/backoffice/safety-records/weekly-counts}
 * （前缀换 {@code /api/admin/aiplatform}）：四类审核记录（1=用户的话被挡下、2=回答或图片被拦、
 * 3=超限后不带审核重发、4=供应商不支持所以没审核）按周一起始的 UTC 周与类型计数，按周倒序、
 * 同周按类型升序；无数据返回空数组。查询参数均可缺省：{@code type}（数字 1–4）、{@code from}／
 * {@code to}（ISO-8601 Instant，UTC 带 Z，半开区间 {@code [from, to)}）。参数名、缺省与绑定
 * 行为逐字镜像平台；绑定失败走框架统一信封（本服务类型不匹配 404 NOT_FOUND／provider 400
 * BAD_REQUEST／404 NOT_FOUND 信封经 {@code AiplatformUpstreamErrorAdvice} 原样透传），BFF 不额外
 * 收紧校验（如 type 取值合法性归 provider 裁决）。只读，不写任何表；记录只含项目、类型、时间
 * 与模型配置，不含原文。</p>
 *
 * <p>权限码：读 {@code safety-record:read} 一码（新域独立读码，注解扫描注册、零码表迁移）；
 * 操作者身份透传不涉及（纯读口）。菜单叶 360「审核计数」V33 种入。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/safety-records")
@Validated
@Tag(name = "Admin Aiplatform Safety Records", description = "AI 平台 · 审核记录计数")
public class AiplatformSafetyRecordController {

    private final AiplatformSafetyRecordAppService safetyRecordAppService;

    public AiplatformSafetyRecordController(AiplatformSafetyRecordAppService safetyRecordAppService) {
        this.safetyRecordAppService = safetyRecordAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏）；错误码以 description 文档化（400 BAD_REQUEST／404 NOT_FOUND）。

    @GetMapping("/weekly-counts")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:safety-record:read",
            name = "AI 平台 / 审核记录计数查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "审核记录按类型与周聚合计数——透传 aiplatform",
            description = "四类审核记录（1=用户的话被挡下、2=回答或图片被拦、"
                    + "3=超限后不带审核重发、4=供应商不支持所以没审核），按周一起始的 UTC 周与类型"
                    + "计数，按周倒序、同周按类型升序；无数据返回空数组。type 可缺省（全部类型）；"
                    + "from/to 为半开时间窗 [from, to)（ISO-8601 Instant，UTC 带 Z，如 "
                    + "2026-11-01T00:00:00Z），均可缺省、缺省肢不出站（窗口与缺省解析归 provider、"
                    + "admin 不额外收紧校验——参数名/缺省/绑定行为逐字镜像平台）。记录只含项目、类型、"
                    + "时间与模型配置，不含原文；count 为 int64 JSON number（数字型别），weekStart 为 "
                    + "YYYY-MM-DD（UTC 周一起始日）。只读，不写任何表。绑定失败走框架统一信封"
                    + "（本服务参数类型不匹配 404 NOT_FOUND；provider 侧绑定失败 400 BAD_REQUEST／"
                    + "404 NOT_FOUND 信封原样透传，不映射）。读面权限 safety-record:read（一读口一码）。"
                    + "北向需登录，未登录 401。")
    public ApiResponse<List<AiplatformSafetyRecordWeeklyCountResponse>> weeklyCounts(
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        return ApiResponse.ok(safetyRecordAppService.weeklyCounts(type, from, to));
    }
}
