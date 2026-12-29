package com.semgravio.admin.aiplatform.endpoints.controller;

import java.util.List;

import com.semgravio.admin.aiplatform.application.AiplatformAgentToolAppService;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformAgentToolToggleCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformAgentToolResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformAgentToolSlotResponse;
import com.semgravio.admin.constants.AdminScopes;
import com.cartisan.security.annotation.RequireAuth;
import com.cartisan.security.annotation.RequirePermission;
import com.cartisan.web.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 平台工具面控制器——技能线 T6 工具面清单＋增强工具开关（issue #85），镜像
 * aiplatform #252（#246 技能线 T6）；#721 生成内核行＋槽位写口（issue #156）新增
 * {@code PUT /agent-tools/{slot}/{toolName}}。独立 controller 面（与技能库/智能体配置面
 * 零代码交集）；UI 并入智能体配置页区块呈现（spec #79——不单独种菜单叶）。
 *
 * <p>北向 {@code /api/admin/aiplatform/agent-tools/**} 逐字镜像 aiplatform
 * {@code /api/backoffice/agent-tools/**}（机机签名出站）。寻址键 {@code slot}／
 * {@code toolName} 为字符串路径参数——admin 透传不解析不预校验（spec #79），未知槽位/
 * 工具名由 provider 判 404 PRJ_035（数字业务码 4035——清单读面即全集）、骨架/harness
 * 内建锁死 403 PRJ_036（数字业务码 4036——ADR-0021 编排权不下放配置）、缺目标态 400
 * PRJ_037（数字业务码 4037）经 {@code AiplatformUpstreamErrorAdvice} 原样还原。清单按
 * 职能槽位分组有界 List 直出（不造分页）：#721 起 main（主智能体）与 executor（生成内核，
 * run 执行体）两行均有实行集，executor 行同名增强两件（web_search／fetch_url）与 main
 * 行各自独立开关、缺省开。旧路径 {@code PUT /agent-tools/{toolName}} 已随平台删除
 * （issue #161），仅保留带槽位写口。</p>
 *
 * <p>权限码：读 {@code agent-config:read} 挂清单读面；写 {@code agent-config:write}
 * 挂按槽位开关写面（工具面并入智能体配置域读写两档，与智能体配置共用域码）。写口操作者经框架
 * {@code OpenApiClient} 自动透传 {@code X-User-Id/X-User-Name} 出站头（identity 同款），
 * provider 落痕（开关写必留痕——与智能体配置共表共留痕机制）——缺头由 provider 域面
 * 守卫 400 PRJ_034（数字业务码 4034）拦截，admin 不拦。开关经框架
 * {@code OpenApiClient.put} 出站——HTTP PUT 动词（provider 窄幅写口形制）。</p>
 *
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/admin/aiplatform/agent-tools")
@Validated
@Tag(name = "Admin Aiplatform Agent Tool", description = "AI 平台 · 工具面")
public class AiplatformAgentToolController {

    private final AiplatformAgentToolAppService agentToolAppService;

    public AiplatformAgentToolController(AiplatformAgentToolAppService agentToolAppService) {
        this.agentToolAppService = agentToolAppService;
    }

    // 不挂 @ErrorCodes：框架 ErrorCodesValidator 要求码在应用自身 CodeMessageRegistry 注册，admin 不镜像
    // provider 错误码目录（忠实透传、零加戏——spec #79）；错误码以 description 文档化（PRJ_035/036/037/034 等）。
    @GetMapping
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:agent-config:read",
            name = "AI 平台 / 智能体配置查看",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "工具面清单（按职能槽位列当前挂载工具）——透传 aiplatform",
            description = "排障/审计面：按职能槽位（main=主智能体 / executor=生成内核（run 执行体），"
                    + "与技能槽位同键；subagent 槽已拆）列当前挂载工具——#721 起两槽均有实行集："
                    + "main 列平台资产（骨架=编排链路＋项目事实只读件；增强=联网搜索/网页抓取），"
                    + "executor 列生成内核同名增强两件（web_search／fetch_url），开关与 main 行"
                    + "各自独立、缺省开。呈现源：平台资产（enabled 按运营配置生效态——false＝"
                    + "在册但退出装配面）。骨架结构性锁死（ADR-0021 编排权不下放配置），开关面"
                    + "只收增强两件（清单读面即全集——PUT 开关按槽位＋注册名寻址）。有界 List "
                    + "直出（不造分页）。")
    public ApiResponse<List<AiplatformAgentToolSlotResponse>> inventory() {
        return ApiResponse.ok(agentToolAppService.listToolSlots());
    }

    @PutMapping("/{slot}/{toolName}")
    @RequireAuth
    @RequirePermission(
            value = "admin:aiplatform:agent-config:write",
            name = "AI 平台 / 智能体配置维护",
            scope = AdminScopes.ADMIN
    )
    @Operation(summary = "增强工具开关·按槽位（主智能体 main／生成内核 executor 各自独立）——透传 aiplatform",
            description = "按槽位＋工具注册名窄幅开关：#721 起生成内核（executor）与主智能体"
                    + "（main）各有一行 web_search／fetch_url，开关互不影响、缺省开。slot 取 "
                    + "main｜executor，toolName 取 web_search｜fetch_url。enabled=false 该工具"
                    + "退出该槽位装配面（模型不可见），true 回归——动态生效：下一轮命令构建即"
                    + "新装配（进行中 run 不定格）。变更走配置留痕（同主智能体行机制：值面有动"
                    + "才落痕、幂等回执零写入、回滚＝旧值写回）。骨架/harness 内建 403 PRJ_036"
                    + "＝数字业务码 4036（编排权不下放配置）；该槽位未知工具名 404 PRJ_035＝数字"
                    + "业务码 4035（清单读面即全集）；enabled 缺 400 PRJ_037＝数字业务码 4037；"
                    + "操作者头缺 400 PRJ_034＝数字业务码 4034。回执＝开关后工具行（与清单嵌套行"
                    + "同形）。HTTP <strong>PUT</strong> 动词。")
    public ApiResponse<AiplatformAgentToolResponse> toggleInSlot(
            @PathVariable String slot, @PathVariable String toolName,
            @RequestBody(required = false) AiplatformAgentToolToggleCommand command) {
        return ApiResponse.ok(agentToolAppService.toggleToolInSlot(slot, toolName, command));
    }
}
