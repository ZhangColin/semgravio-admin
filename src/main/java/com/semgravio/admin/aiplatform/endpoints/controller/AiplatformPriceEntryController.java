package com.semgravio.admin.aiplatform.endpoints.controller;

import com.semgravio.admin.aiplatform.application.AiplatformPriceEntryAppService;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformPriceEntryRepriceCommand;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformPriceEntryQuery;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUnitPriceEntryRepriceResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformUnitPriceEntryResponse;
import com.semgravio.admin.constants.AdminScopes;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.security.annotation.RequirePermission;
import com.cartisan.web.response.ApiResponse;
import com.cartisan.web.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 平台单价表控制器——BFF 核价（含历史行清单）＋原子改价＋停用三端点，issue #68。
 *
 * <p>北向 {@code /api/admin/aiplatform/price-entries/**} 逐字镜像 aiplatform
 * {@code /api/backoffice/price-entries/**}（#160 成本运营＋#165 写口唯一化）——查询参数名、
 * 缺省值、分页基准（page 1-based，缺省 1/20）与 provider controller 同形。<strong>provider 的
 * 「开行」端点（POST /price-entries，种子脚本通道）不建北向</strong>（spec #62）——web 改价只走
 * 原子 reprice（#498 起 provider 开行命令体新增可选 band 时段带〔1=峰 2=谷，缺省＝不区分时段〕
 * 与响应 band/bandName 两列，本面逐字镜像响应两列；开行仍归种子脚本签名通道，北向不加端点）。错误经 {@code AiplatformUpstreamErrorAdvice} 原样透传（如 400 METER_009→3009、
 * 404 METER_006→3006、409 METER_007→3007、409 METER_008→3008、400 METER_023→3023 操作者必填）。</p>
 *
 * <p>权限码：读 {@code price-entry:read} 一码；写操作共用 {@code price-entry:write} 一码
 * （改价/停用＋时段规则开行/改窗/停用）——读写分权。操作者身份由框架 OpenApiClient 自动透传 {@code X-User-Id/X-User-Name} 出站头（identity 同款），
 * 平台 #755 起两头必填、缺任一 400 METER_023＝数字业务码 3023 原样透传；
 * provider 落痕改价新行/停用被关行——北向命令体不含操作者字段，前端无法伪造留痕。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/price-entries")
@Validated
@Tag(name = "Admin Aiplatform Price Entry", description = "AI 平台 · 单价表")
public class AiplatformPriceEntryController {

    private final AiplatformPriceEntryAppService priceEntryAppService;

    public AiplatformPriceEntryController(AiplatformPriceEntryAppService priceEntryAppService) {
        this.priceEntryAppService = priceEntryAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏——spec #62）；错误码以 description 文档化（METER_009 等）。
    @GetMapping
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:price-entry:read",
            name = "AI 平台 / 单价表查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "单价行清单（含历史行，provider/model 过滤，分页 1-based）——透传 aiplatform",
            description = "运营核价工作面：现行与历史行全量（价史全貌），排序服务端定死＝生效起点倒序"
                    + "（新段在前，同起点 id 倒序稳定）。provider/model 均为匹配键成分＝精确等值过滤、"
                    + "均可缺省（缺省＝全量行）；effectiveTo 为 null 即当前行。行字段：billingItem 为"
                    + "计费项 Integer code（1=输入（缓存未命中） 2=输出 3=输入（缓存命中） 4=缓存写"
                    + "〔存量〕 5=思考〔只记参考数，不可配价〕 6=按张〔存量〕 7=网页搜索）＋"
                    + "billingItemName 中文名＋meteringUnit 计量单位（token／张／次）随行；band 时段带"
                    + "两列（1=峰 2=谷＋bandName「峰/谷」随行，null＝不区分时段——按张/按次项不带"
                    + "时段维）；unitPrice 语义为每 unitSize 个计量单位的价格——本端读回为 String"
                    + " 精确十进制串（BigDecimal 语义；改价入参侧为 number，两侧类型有意不对称、"
                    + "照实各自呈现）；unitSize 为每 N 个计量单位的 N（数字，存量行＝1）；"
                    + "operatorId/operatorName 留痕（该行最近管理动作——开行或停用；存量行/种子"
                    + "脚本种入行为 null）。page 1 基（缺省 1）、size 缺省 20（provider 上界 100），"
                    + "clamp 由 provider 执行、回显 provider 回报值。绑定裁决两段：非整数 page/size"
                    + " 在本服务绑定层 404（框架类型不匹配口径，不到 provider）；provider 侧绑定失败"
                    + "（非法分页值）400 METER_009（数字业务码 3009）仅在 provider 契约演进时可能"
                    + "出现，错误信封忠实透传。")
    public ApiResponse<PageResponse<AiplatformUnitPriceEntryResponse>> entries(
            @RequestParam(required = false) String provider,
            @RequestParam(required = false) String model,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(priceEntryAppService.list(
                new AiplatformPriceEntryQuery(provider, model), page, size));
    }

    @PostMapping("/{id}/reprice")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:price-entry:write",
            name = "AI 平台 / 单价表维护",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "原子改价（单调用关当前行＋开新行，可预发布）——透传 aiplatform",
            description = "同事务两步：被关行落 effectiveTo＝新起点（保留其原开行操作者，不被改写），"
                    + "新行沿用匹配键（含 billingItem 计费项与 band 时段带——带是匹配键成分，不在"
                    + "改价命令内、新行沿用被关行 band 不可漂移，#498）、单价/unitSize/币种取命令、"
                    + "敞口生效。命令体逐字镜像 {unitPrice, unitSize, currency, effectiveFrom}："
                    + "unitPrice 入参侧为 JSON number（每 N 个计量单位多少元；BigDecimal 语义明文"
                    + "小数，响应侧读回为十进制字符串——两侧类型有意不对称、照实各自呈现）；"
                    + "unitSize 可空 int64（每 N 个计量单位的 N；null／缺省＝沿用被关行；须为正"
                    + "整数）；effectiveFrom ISO-8601 Instant（UTC 带 Z）可空＝缺省即时，含未来"
                    + "时点＝预发布（对齐供应商凌晨调价，窗口前旧价仍生效）——预发布与同键同带"
                    + "区间重叠校验语义由 provider 承担，BFF 不代填时点不预判。回执 {closed, opened}"
                    + " 双行（库内事实，两行 band 如实回显且相等——新行沿用被关行）。X-User-Id/"
                    + "X-User-Name 透传头自动落痕新行（平台 #755 起两头必填，缺任一 400 "
                    + "<strong>METER_023</strong>＝数字业务码 3023）。行不存在（含畸形 id）404 METER_006"
                    + "（3006）；字段不完整/单价负数 400 METER_004（3004）；币种非 ISO 4217 400"
                    + " METER_010（3010）；起点早于被关行起点 400 METER_005（3005）；目标非当前行"
                    + " 409 METER_007（3007）；区间重叠 409 METER_008（3008）；unitSize 非正整数"
                    + " 400 METER_019（3019）；思考等参考数计费项不可配价 400 METER_020（3020）；"
                    + "按次/按张项带时段带 400 METER_022（3022）——错误信封原样透传。")
    public ApiResponse<AiplatformUnitPriceEntryRepriceResponse> reprice(
            @PathVariable String id, @RequestBody AiplatformPriceEntryRepriceCommand command) {
        return ApiResponse.ok(priceEntryAppService.reprice(id, command));
    }

    @PostMapping("/{id}/deactivate")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:price-entry:write",
            name = "AI 平台 / 单价表维护",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "停用（即时生效，关行不接新行）——透传 aiplatform",
            description = "关当前行（effectiveTo＝现在），不开新行——此后该匹配键用量进 unpriced"
                    + "（缺价不伪装 0、不阻断聚合），成本警示面可据此发现缺口。对未生效的预发布行停用＝"
                    + "钳到自身起点成空区间（从未生效）。无请求体。回执被关行单行——billingItem/"
                    + "meteringUnit/unitSize 与 band 时段带如实回显（停用语义不变，#498）。"
                    + "X-User-Id/X-User-Name 透传头自动落痕被关行（停用不接新行，被关行是唯一落点；"
                    + "平台 #755 起两头必填，缺任一 400 <strong>METER_023</strong>＝3023）。行不存在"
                    + "（含畸形 id）404 METER_006（3006）；目标非当前行 409"
                    + " METER_007（3007）。")
    public ApiResponse<AiplatformUnitPriceEntryResponse> deactivate(@PathVariable String id) {
        return ApiResponse.ok(priceEntryAppService.deactivate(id));
    }
}
