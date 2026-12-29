package com.semgravio.admin.aiplatform.infrastructure;

import java.math.BigDecimal;
import java.net.http.HttpHeaders;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformKeepRunningToggleCommand;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformProjectQuery;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformConversationEntryResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformKeepRunningActionResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectFilesResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformProjectSummaryResponse;
import com.cartisan.openapi.client.BinaryResponse;
import com.cartisan.web.response.PageResponse;

/**
 * aiplatform 项目域读路径的 wire 契约测试（对接 aiplatform #159/#162/#164 契约，issue #65；
 * 文件区三端点对接 #163/#174 契约，issue #71）。
 *
 * <p>契约事实（2026-09-15 对照 aiplatform 源码 {@code BackofficeProjectController} /
 * {@code BackofficeProjectAppService} / 各 response DTO 核实）：</p>
 * <ul>
 *   <li>六端点均包 {@code ApiResponse<T>} 信封，按信封反序列化取 {@code .data()}；清单 data 为
 *       {@code PageResponse{items,total,page,size}}（page 1-based、total JSON string——cartisan-web
 *       全局 Long→ToStringSerializer），对话史/版本列表 data 为<strong>裸 List</strong>。</li>
 *   <li>清单 {@code status} 为<strong>三档单选</strong>（1=进行中 3=已归档，缺省＝全部）——单值直传，
 *       与订单域多选拼逗号有意不同；精确维度 {@code projectId}。</li>
 *   <li>归属人四字段（#748 平台最终契约，issue #164）：{@code ownerAccountId}（稳定账号标识）+
 *       {@code ownerKind}（1=账号 2=访客）+ {@code ownerKindName} + {@code ownerDisplayName}；
 *       访客项目 ownerAccountId/ownerDisplayName 为 null、ownerKind=2；{@code ownerExternalId} 已删。
 *       清单/详情另增 {@code previewUrl}（纯计算不探测不唤醒，未生成 null）与 {@code containerStatus}/
 *       {@code containerStatusName} 六档（1=未生成 2=启动中 3=已封存 4=休眠 5=运行中 6=异常）。</li>
 *   <li>「保持运行」开关操作记录（#748，issue #164）：{@code GET /api/backoffice/projects/{id}/
 *       keep-running-actions} 分页信封（新在前），行含 id/action(1=打开 2=关闭)/actionName/note/
 *       operatorId/operatorName/actedAt；项目不存在或畸形 id 404 PRJ_001。</li>
 *   <li>详情嵌套订单引用（activeOrder/latestOrder：id/status Integer+statusName 三字段）与成本指针
 *       （costSummary.cost＝Map&lt;币种码, BigDecimal&gt; JSON 数字、unpriced boolean）。</li>
 *   <li>对话史 {@code kind} Integer code + {@code kindName} 中文名随行——<strong>aiplatform#186
 *       已落</strong>（provider f01d984，2026-09-15 源码核实；issue #65 body 所记「provider 暂无
 *       kindName」已过时）：BFF 透传 provider 值，不臆造映射。question/closing/attachments 载荷
 *       JSON 原样（Map/List 透传不解读）。</li>
 *   <li>PRD {@code updatedAt} 为 Instant（ISO-8601 UTC 带 Z）；版本 ref＝hex 40 位 commit hash。
 *       版本列表每条带三个标记字段（#626，对接 aiplatform #660 第 2 节⑥）：{@code versionNo}
 *       Integer（版本号 vN——每轮生成探活通过即自动记一个用户面版本；旧回滚版本为空）、
 *       {@code current} boolean（序列首条＝最新交付）、{@code confirmed} boolean（项目确认指针
 *       所指、已用于签约——下单时冻结为订单的 confirmedVersionNo，换选后标记随移）；声明序
 *       {@code subject} 后插 versionNo、尾部追加 current/confirmed。版本详情形态不变：
 *       {@code closing} 恒 null（版本不挂收尾卡——收尾卡内容看对话史 kind=5 条目）。</li>
 *   <li>文件区（#163，issue #71）：文件树/文件内容包 {@code ApiResponse<T>} 信封；条目
 *       {@code size} 为原生 long——全局 Long→ToStringSerializer 对 {@code Long.TYPE} 也注册，
 *       wire 上是 JSON string；文件包为<strong>二进制流无信封</strong>（application/gzip +
 *       Content-Disposition，sealed/source 两态文件名由 provider 决定、raw 值透传）。</li>
 *   <li>错误透传（数字业务码＝域码×1000＋序号）：PRJ_014→4014（400）、PRJ_001→4001（404）、
 *       PRJ_015→4015（404）、PRJ_028→4028（404）、PRJ_020→4020（400）、PRJ_021→4021（404）、
 *       PRJ_022→4022（400）、PRJ_023→4023（400）、WSP_002→1002（500）、WSP_016→1016（404）。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire 反序列化
 * ——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP
 * 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformProjectClientContractTest {

    /** 40-hex commit hash（版本详情/回滚锚定用）。 */
    private static final String COMMIT_HASH = "3f9c1a2b7d84e5f6a0b1c2d3e4f5a6b7c8d9e0f1";

    /** 另一 40-hex commit hash（rollbackFrom 锚定源版本用）。 */
    private static final String SOURCE_HASH = "1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d7e8f9a0b";

    /** 第三枚 40-hex commit hash（已确认版本 v1——项目确认指针所指、已用于签约）。 */
    private static final String CONFIRMED_HASH = "c0ffee1234567890abcdef1234567890abcdef12";

    /**
     * aiplatform GET /api/backoffice/projects 的真实成功响应形状（信封 + PageResponse：两行，
     * 一账号归属进行中、一访客归属已归档）。归属人四字段（#748 平台最终契约，issue #164）：
     * ownerAccountId/ownerKind(1=账号 2=访客)/ownerKindName/ownerDisplayName——访客项目
     * ownerAccountId/ownerDisplayName 为 null；新增 previewUrl（纯计算不探测不唤醒，未生成 null）
     * 与 containerStatus/containerStatusName 六档（1=未生成 2=启动中 3=已封存 4=休眠 5=运行中 6=异常）。
     * Long 字段（total）为 JSON string——cartisan-web 全局 {@code Long→ToStringSerializer} 出口口径。
     */
    private static final String PROJECT_PAGE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [
                  {
                    "id": "3829492007654321",
                    "name": "英语学习助手",
                    "ownerAccountId": "1001",
                    "ownerKind": 1,
                    "ownerKindName": "账号",
                    "ownerDisplayName": "文野",
                    "type": 1,
                    "typeName": "官网",
                    "status": 1,
                    "statusName": "进行中",
                    "archived": false,
                    "createdAt": "2026-09-10T14:20:00",
                    "updatedAt": "2026-09-14T18:30:00",
                    "keepRunning": false,
                    "previewUrl": "http://10001.localhost/",
                    "containerStatus": 5,
                    "containerStatusName": "运行中"
                  },
                  {
                    "id": "3829492001111111",
                    "name": "老官网",
                    "ownerAccountId": null,
                    "ownerKind": 2,
                    "ownerKindName": "访客",
                    "ownerDisplayName": null,
                    "type": 1,
                    "typeName": "官网",
                    "status": 3,
                    "statusName": "已归档",
                    "archived": true,
                    "createdAt": "2026-08-01T09:00:00",
                    "updatedAt": "2026-09-01T12:00:00",
                    "keepRunning": true,
                    "previewUrl": null,
                    "containerStatus": 1,
                    "containerStatusName": "未生成"
                  }
                ],
                "total": "42",
                "page": 3,
                "size": 20
              },
              "requestId": "req-5e6f7a",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/projects/{id} 的真实成功响应形状：归属人四字段＋activeOrder
     * （未终结已报价）+ latestOrder（最近一张已支付）+ costSummary（单币种 CNY + unpriced true）
     * + needsUserSupplement（盖帽标志置位）＋保持运行四件＋previewUrl/containerStatus/containerStatusName。
     */
    private static final String PROJECT_DETAIL_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "id": "3829492007654321",
                "name": "英语学习助手",
                "ownerAccountId": "1001",
                "ownerKind": 1,
                "ownerKindName": "账号",
                "ownerDisplayName": "文野",
                "workspaceId": "3829492009999999",
                "type": 1,
                "typeName": "官网",
                "status": 1,
                "statusName": "进行中",
                "archived": false,
                "createdAt": "2026-09-10T14:20:00",
                "updatedAt": "2026-09-14T18:30:00",
                "prdProducedAt": "2026-09-10T20:00:00",
                "generatedAt": "2026-09-11T08:00:00",
                "activeOrder": {
                  "id": "3829492001234567",
                  "status": 2,
                  "statusName": "已报价"
                },
                "latestOrder": {
                  "id": "3829492005555444",
                  "status": 4,
                  "statusName": "已归档"
                },
                "costSummary": {
                  "cost": {"CNY": 12.3456},
                  "unpriced": true
                },
                "needsUserSupplement": true,
                "keepRunning": true,
                "keepRunningNote": "给客户A演示",
                "keepRunningEnabledAt": "2026-12-29T10:00:00",
                "keepRunningStarting": true,
                "previewUrl": "http://10001.localhost/",
                "containerStatus": 5,
                "containerStatusName": "运行中"
              },
              "requestId": "req-6f7a8b",
              "errors": null
            }
            """;

    /** aiplatform GET /api/backoffice/projects/{id}/keep-running-actions 的真实成功响应形状（分页新在前）。 */
    private static final String KEEP_RUNNING_ACTION_PAGE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [
                  {
                    "id": "700202",
                    "action": 2,
                    "actionName": "关闭",
                    "note": null,
                    "operatorId": "700100",
                    "operatorName": "运营·小刘",
                    "actedAt": "2026-12-29T11:00:00"
                  },
                  {
                    "id": "700201",
                    "action": 1,
                    "actionName": "打开",
                    "note": "给客户A演示",
                    "operatorId": "700100",
                    "operatorName": "运营·小刘",
                    "actedAt": "2026-12-29T10:00:00"
                  }
                ],
                "total": "2",
                "page": 1,
                "size": 20
              },
              "requestId": "req-kra1",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/projects/{id}/conversation 的真实成功响应形状（data 裸 List）：
     * 用户发言（带圈选附件）/问答卡（挂起待答，携 questionOrdinal）/收尾卡（run-finish 载荷）/报价卡
     * （quote 载荷，provider #203 报价感知后新增肢）/失败留账（failure 载荷，provider #418 失败片
     * 落库面——#146 终检补镜）五条，id 升序＝对话序。kindName 随行——
     * aiplatform#186 已落（f01d984），BFF 透传 provider 值。
     *
     * <p>#140 对接 aiplatform #660 第 2 节①（2026-12-01 对照运行实例 swagger）：设计线退役——
     * {@code sessionSource}/{@code sessionSourceName} 会话来源对<strong>已删</strong>；增
     * {@code questionOrdinal}（「第 N 问」序号，kind=3 携带、其余 kind 显式 null——provider 出口
     * 含 null，与 runId/text 同位随行）。#146 终检（2026-12-02 对照运行实例 swagger）：补
     * {@code failure}（kind=8 失败留账携带、其余 kind 显式 null——provider 基线实有而本仓漏镜）。
     * 本 fixture 逐字对齐现行 swagger 字段序。</p>
     */
    private static final String CONVERSATION_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "id": "90001",
                  "kind": 1,
                  "kindName": "用户发言",
                  "runId": null,
                  "text": "首页加一个轮播图",
                  "question": null,
                  "questionOrdinal": null,
                  "closing": null,
                  "attachments": [
                    {"type": "circle", "note": "这个位置", "dom": {"selector": "div.hero"}}
                  ],
                  "quote": null,
                  "failure": null,
                  "answered": false,
                  "at": "2026-09-12T10:00:00"
                },
                {
                  "id": "90002",
                  "kind": 3,
                  "kindName": "问答卡",
                  "runId": null,
                  "text": null,
                  "question": {"questionId": "q-77", "prompt": "轮播图要几张？", "options": ["3 张", "5 张"]},
                  "questionOrdinal": 1,
                  "closing": null,
                  "attachments": null,
                  "quote": null,
                  "failure": null,
                  "answered": false,
                  "at": "2026-09-12T10:01:00"
                },
                {
                  "id": "90003",
                  "kind": 5,
                  "kindName": "收尾卡",
                  "runId": "run-abc123",
                  "text": null,
                  "question": null,
                  "questionOrdinal": null,
                  "closing": {"runId": "run-abc123", "summary": "首页轮播图已上线", "commitHash": "%s"},
                  "attachments": null,
                  "quote": null,
                  "failure": null,
                  "answered": false,
                  "at": "2026-09-12T11:30:00"
                },
                {
                  "id": "90004",
                  "kind": 7,
                  "kindName": "报价卡",
                  "runId": null,
                  "text": null,
                  "question": null,
                  "questionOrdinal": null,
                  "closing": null,
                  "attachments": null,
                  "quote": {"orderId": "3897654321098765432", "event": "quoted"},
                  "failure": null,
                  "answered": false,
                  "at": "2026-09-12T12:00:00"
                },
                {
                  "id": "90005",
                  "kind": 8,
                  "kindName": "失败留账",
                  "runId": "run-def456",
                  "text": null,
                  "question": null,
                  "questionOrdinal": null,
                  "closing": null,
                  "attachments": null,
                  "quote": null,
                  "failure": {"error": "模型响应超时", "durationMs": 183420,
                    "attempts": [{"attempt": 1, "durationMs": 61200, "modelId": "deepseek-v4-flash",
                      "llmMs": 58000, "toolsMs": 2000}]},
                  "answered": false,
                  "at": "2026-09-12T12:30:00"
                }
              ],
              "requestId": "req-7a8b9c",
              "errors": null
            }
            """.formatted(COMMIT_HASH);

    /** aiplatform GET /api/backoffice/projects/{id}/prd 的真实成功响应形状（updatedAt 为 Instant）。 */
    private static final String PRD_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "projectId": "3829492007654321",
                "content": "# PRD\\n\\n做一个英语学习助手……",
                "updatedAt": "2026-09-12T08:30:00Z"
              },
              "requestId": "req-8b9c0d",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/projects/{id}/versions 的真实成功响应形状（新→旧，三行钉三个
     * 标记字段的各种组合）：①序列首条＝v2 最新交付（current true、未确认）；②旧回滚版本
     * （versionNo/runId 皆空、rollbackFrom 锚定源版本）；③v1 已确认版本（项目确认指针所指、
     * 已用于签约——current false、confirmed true）。
     */
    private static final String VERSIONS_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "commitHash": "%s",
                  "subject": "轮播图上线",
                  "versionNo": 2,
                  "runId": "run-abc123",
                  "rollbackFrom": null,
                  "committedAt": "2026-09-13T09:00:00",
                  "current": true,
                  "confirmed": false
                },
                {
                  "commitHash": "%s",
                  "subject": "回滚至首页骨架落地前",
                  "versionNo": null,
                  "runId": null,
                  "rollbackFrom": "%s",
                  "committedAt": "2026-09-12T16:00:00",
                  "current": false,
                  "confirmed": false
                },
                {
                  "commitHash": "%s",
                  "subject": "首页骨架落地",
                  "versionNo": 1,
                  "runId": "run-def456",
                  "rollbackFrom": null,
                  "committedAt": "2026-09-12T11:30:00",
                  "current": false,
                  "confirmed": true
                }
              ],
              "requestId": "req-9c0d1e",
              "errors": null
            }
            """.formatted(COMMIT_HASH, SOURCE_HASH, CONFIRMED_HASH, CONFIRMED_HASH);

    /**
     * aiplatform GET /api/backoffice/projects/{id}/versions/{ref} 的真实成功响应形状：版本元数据
     * ＋closing <strong>恒 null</strong>（版本与收尾卡的联接随收口成版提交退役——收尾卡内容看
     * 对话史 kind=5 条目）。
     */
    private static final String VERSION_DETAIL_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "commitHash": "%s",
                "subject": "轮播图上线",
                "runId": "run-abc123",
                "rollbackFrom": null,
                "committedAt": "2026-09-12T11:30:00",
                "closing": null
              },
              "requestId": "req-0d1e2f",
              "errors": null
            }
            """.formatted(COMMIT_HASH);

    /** aiplatform 清单过滤参数绑定失败：HTTP 400 + 信封 code=4014（PRJ_014 数字业务码＝域码 4×1000＋14）。 */
    private static final String PRJ_014_ERROR_ENVELOPE = """
            {
              "code": 4014,
              "message": "无效的项目过滤参数",
              "data": null,
              "requestId": "req-1e2f3a",
              "errors": null
            }
            """;

    /** aiplatform 项目不存在：HTTP 404 + 信封 code=4001（PRJ_001，含已删项目——真删无墓碑）。 */
    private static final String PRJ_001_ERROR_ENVELOPE = """
            {
              "code": 4001,
              "message": "项目不存在",
              "data": null,
              "requestId": "req-2f3a4b",
              "errors": null
            }
            """;

    /** aiplatform PRD 未产出：HTTP 404 + 信封 code=4015（PRJ_015，区别于 PRJ_001 的项目不存在）。 */
    private static final String PRJ_015_ERROR_ENVELOPE = """
            {
              "code": 4015,
              "message": "PRD 尚未产出",
              "data": null,
              "requestId": "req-3a4b5c",
              "errors": null
            }
            """;

    /** aiplatform 版本 ref 非 commit hash 形态：HTTP 404 + 信封 code=4028（PRJ_028）。 */
    private static final String PRJ_028_ERROR_ENVELOPE = """
            {
              "code": 4028,
              "message": "版本不存在",
              "data": null,
              "requestId": "req-4b5c6d",
              "errors": null
            }
            """;

    /** aiplatform 环境故障（docker exec 自身失败）：HTTP 500 + 信封 code=1002（WSP_002＝域码 1×1000＋2，跨前缀透传）。 */
    private static final String WSP_002_ERROR_ENVELOPE = """
            {
              "code": 1002,
              "message": "环境后端操作失败",
              "data": null,
              "requestId": "req-5c6d7e",
              "errors": null
            }
            """;

    /**
     * aiplatform GET /api/backoffice/projects/{id}/files 的真实成功响应形状（#163 文件区）：交付
     * 文件视图＝工作区剔除非交付物后的 [{path, size}]，按路径稳定排序、只列文件。size 为原生
     * long——cartisan-web 全局 Long→ToStringSerializer 对 {@code Long.TYPE} 也注册（实测定案），
     * 故 wire 上是 JSON string；Jackson 反序列化 string→long 直读。
     */
    private static final String FILES_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "projectId": "3829492007654321",
                "files": [
                  {"path": "README.md", "size": "512"},
                  {"path": "docs/PRD.md", "size": "4096"},
                  {"path": "src/app.js", "size": "1024"}
                ]
              },
              "requestId": "req-6d7e8f",
              "errors": null
            }
            """;

    /** aiplatform GET /api/backoffice/projects/{id}/files/content?path= 的真实成功响应形状（{path, content}）。 */
    private static final String FILE_CONTENT_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "path": "docs/PRD.md",
                "content": "# PRD\\n\\n做一个英语学习助手……"
              },
              "requestId": "req-7e8f9a",
              "errors": null
            }
            """;

    /** aiplatform 非交付物/机密（根级 .env）/逃逸路径：HTTP 400 + 信封 code=4020（PRJ_020，判定层拒绝、工作区不被触达）。 */
    private static final String PRJ_020_ERROR_ENVELOPE = """
            {
              "code": 4020,
              "message": "该文件不在可浏览范围",
              "data": null,
              "requestId": "req-8f9a0b",
              "errors": null
            }
            """;

    /** aiplatform 文件不存在：HTTP 404 + 信封 code=4021（PRJ_021）。 */
    private static final String PRJ_021_ERROR_ENVELOPE = """
            {
              "code": 4021,
              "message": "文件不存在",
              "data": null,
              "requestId": "req-9a0b1c",
              "errors": null
            }
            """;

    /** aiplatform 超在线查看上限（1 MiB，容器侧拦截不读取）：HTTP 400 + 信封 code=4022（PRJ_022）。 */
    private static final String PRJ_022_ERROR_ENVELOPE = """
            {
              "code": 4022,
              "message": "文件太大，暂不支持在线查看",
              "data": null,
              "requestId": "req-0b1c2d",
              "errors": null
            }
            """;

    /** aiplatform 非文本（正文含 NUL）：HTTP 400 + 信封 code=4023（PRJ_023）。 */
    private static final String PRJ_023_ERROR_ENVELOPE = """
            {
              "code": 4023,
              "message": "该文件不是文本文件，暂不支持在线查看",
              "data": null,
              "requestId": "req-1c2d3e",
              "errors": null
            }
            """;

    /** aiplatform 封存态无包记录/包不可读：HTTP 404 + 信封 code=1016（WSP_016，文件包专属）。 */
    private static final String WSP_016_ERROR_ENVELOPE = """
            {
              "code": 1016,
              "message": "封存包不存在或不可读",
              "data": null,
              "requestId": "req-2d3e4f",
              "errors": null
            }
            """;

    /** gzip 字节流 stub（含 0xff/0xfe/NUL/CR——ofString 解码损坏的回归锚点，订单源码包同款）。 */
    private static final byte[] TAR_GZ_BYTES = {
            (byte) 0x1f, (byte) 0x8b, 0x08, 0x00, (byte) 0xff, (byte) 0xfe, 0x41, 0x00, 0x0d, 0x0a
    };

    // ========== 清单（七维检索单选 status + 分页 1-based 透传）==========

    @Test
    void given_fullSevenDimensionFilter_when_listProjects_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                PROJECT_PAGE_ENVELOPE, wireUrl);

        appService.list(new AiplatformProjectQuery(
                3,
                LocalDateTime.of(2026, 9, 1, 0, 0, 0),
                LocalDateTime.of(2026, 9, 15, 23, 59, 59),
                "1001", "3829492007654321", true, "学习", 5), 3, 20);

        // 出站 wire 形状逐字镜像 provider 契约：page 1-based 直传（无 ±1）；status 单选单值直传
        // （1=进行中 3=已归档——与订单域多选拼逗号有意不同）；时间为全秒 ISO；中文 keyword URL 编码；
        // externalId 参数已删除（不再出站）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/projects"
                + "?page=3&size=20"
                + "&status=3"
                + "&createdFrom=2026-09-01T00%3A00%3A00"
                + "&createdTo=2026-09-15T23%3A59%3A59"
                + "&ownerAccountId=1001"
                + "&projectId=3829492007654321"
                + "&keepRunning=true"
                + "&keyword=%E5%AD%A6%E4%B9%A0"
                + "&containerStatus=5");
        assertThat(wireUrl[0]).doesNotContain("externalId");
    }

    @Test
    void given_pageEnvelope_when_listProjects_then_envelopeUnwrappedAndTypesBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                PROJECT_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformProjectSummaryResponse> page =
                appService.list(new AiplatformProjectQuery(null, null, null, null, null, null, null, null),
                        1, 20);

        // 缺省各维（null）不出站：查询串不含 keepRunning/keyword/ownerAccountId/containerStatus
        assertThat(wireUrl[0]).doesNotContain("keepRunning");
        assertThat(wireUrl[0]).doesNotContain("keyword");
        assertThat(wireUrl[0]).doesNotContain("ownerAccountId");
        assertThat(wireUrl[0]).doesNotContain("containerStatus");
        assertThat(wireUrl[0]).doesNotContain("externalId");

        // 信封正确拆开（items 非 null）——证明 PROJECT_PAGE_TYPEREF 按 ApiResponse<PageResponse<…>> 反序列化并取 .data()
        assertThat(page.items()).hasSize(2);

        // 分页回显：provider 回报值原样透传（1-based，含 clamp 后值）——BFF 不夹取不换算
        assertThat(page.total()).isEqualTo(42L);
        assertThat(page.page()).isEqualTo(3);
        assertThat(page.size()).isEqualTo(20);

        var active = page.items().get(0);
        // 类型口径：id String（TSID 十进制串）、type/status Integer code + *Name 中文名、archived Boolean
        assertThat(active.id()).isEqualTo("3829492007654321");
        assertThat(active.name()).isEqualTo("英语学习助手");
        // 归属人四字段（#748，issue #164）：ownerExternalId 已删，改 ownerAccountId＋ownerKind(1=账号 2=访客)
        // ＋ownerKindName＋ownerDisplayName
        assertThat(active.ownerAccountId()).isEqualTo("1001");
        assertThat(active.ownerKind()).isEqualTo(1);
        assertThat(active.ownerKindName()).isEqualTo("账号");
        assertThat(active.ownerDisplayName()).isEqualTo("文野");
        assertThat(active.type()).isEqualTo(1);
        assertThat(active.typeName()).isEqualTo("官网");
        assertThat(active.status()).isEqualTo(1);
        assertThat(active.statusName()).isEqualTo("进行中");
        assertThat(active.archived()).isFalse();
        assertThat(active.createdAt()).isEqualTo(LocalDateTime.of(2026, 9, 10, 14, 20, 0));
        assertThat(active.updatedAt()).isEqualTo(LocalDateTime.of(2026, 9, 14, 18, 30, 0));
        // 保持运行开关（#740，issue #159）：清单行带回 keepRunning，默认关/false 如实透传
        assertThat(active.keepRunning()).isFalse();
        // 预览链接（纯计算不探测不唤醒）与容器状态六档三件（#747，issue #164）
        assertThat(active.previewUrl()).isEqualTo("http://10001.localhost/");
        assertThat(active.containerStatus()).isEqualTo(5);
        assertThat(active.containerStatusName()).isEqualTo("运行中");

        // 归档行照读（provider 缺省含归档、BFF 不二次过滤）：派生 status=3 + archived 原始事实位；
        // 访客项目 ownerAccountId/ownerDisplayName 为 null、ownerKind=2（访客）；未生成 previewUrl null
        var archived = page.items().get(1);
        assertThat(archived.status()).isEqualTo(3);
        assertThat(archived.statusName()).isEqualTo("已归档");
        assertThat(archived.archived()).isTrue();
        assertThat(archived.ownerAccountId()).isNull();
        assertThat(archived.ownerKind()).isEqualTo(2);
        assertThat(archived.ownerKindName()).isEqualTo("访客");
        assertThat(archived.ownerDisplayName()).isNull();
        assertThat(archived.keepRunning()).isTrue();
        assertThat(archived.previewUrl()).isNull();
        assertThat(archived.containerStatus()).isEqualTo(1);
        assertThat(archived.containerStatusName()).isEqualTo("未生成");
    }

    @Test
    void given_prj014ErrorEnvelope_when_listProjects_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithErrorTransport(
                400, PRJ_014_ERROR_ENVELOPE, wireUrl);

        // 忠实透传（spec #62）：HTTP 400 + 数字业务码 4014（PRJ_014）+ provider message 原样
        assertThatThrownBy(() -> appService.list(
                new AiplatformProjectQuery(2, null, null, null, null, null, null, null), 1, 20))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4014);
                    assertThat(upstream.getMessage()).isEqualTo("无效的项目过滤参数");
                });
    }

    // ========== 详情（订单引用 + 成本指针嵌套）==========

    @Test
    void given_detailEnvelope_when_getDetail_then_orderRefsAndCostSummaryBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                PROJECT_DETAIL_ENVELOPE, wireUrl);

        AiplatformProjectDetailResponse detail = appService.getDetail("3829492007654321");

        // 出站路径逐字镜像 provider backoffice 路由
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/3829492007654321");

        // 清单字段全量 + 详情独有（workspaceId/时点组）；归属人四字段（#748）
        assertThat(detail.id()).isEqualTo("3829492007654321");
        assertThat(detail.ownerAccountId()).isEqualTo("1001");
        assertThat(detail.ownerKind()).isEqualTo(1);
        assertThat(detail.ownerKindName()).isEqualTo("账号");
        assertThat(detail.ownerDisplayName()).isEqualTo("文野");
        assertThat(detail.workspaceId()).isEqualTo("3829492009999999");
        assertThat(detail.type()).isEqualTo(1);
        assertThat(detail.typeName()).isEqualTo("官网");
        assertThat(detail.status()).isEqualTo(1);
        assertThat(detail.statusName()).isEqualTo("进行中");
        assertThat(detail.prdProducedAt()).isEqualTo(LocalDateTime.of(2026, 9, 10, 20, 0, 0));
        assertThat(detail.generatedAt()).isEqualTo(LocalDateTime.of(2026, 9, 11, 8, 0, 0));

        // 盖帽标志（#119，对接 aiplatform #390）：Boolean 直读透传——置位态如实 true
        assertThat(detail.needsUserSupplement()).isTrue();

        // 订单引用：activeOrder＝未终结（已报价，有值即冻结迭代）、latestOrder＝最近一张任意状态（已归档）
        assertThat(detail.activeOrder().id()).isEqualTo("3829492001234567");
        assertThat(detail.activeOrder().status()).isEqualTo(2);
        assertThat(detail.activeOrder().statusName()).isEqualTo("已报价");
        assertThat(detail.latestOrder().id()).isEqualTo("3829492005555444");
        assertThat(detail.latestOrder().status()).isEqualTo(4);
        assertThat(detail.latestOrder().statusName()).isEqualTo("已归档");

        // 成本指针：cost 按币种（JSON 数字 → BigDecimal 直读不折算）、unpriced 标记
        assertThat(detail.costSummary().cost())
                .containsOnlyKeys("CNY")
                .containsEntry("CNY", new BigDecimal("12.3456"));
        assertThat(detail.costSummary().unpriced()).isTrue();

        // 保持运行四件（#740/#741，issue #159）：开关态＋备注＋打开时间＋唤醒在途标记
        assertThat(detail.keepRunning()).isTrue();
        assertThat(detail.keepRunningNote()).isEqualTo("给客户A演示");
        assertThat(detail.keepRunningEnabledAt()).isEqualTo(LocalDateTime.of(2026, 12, 29, 10, 0, 0));
        assertThat(detail.keepRunningStarting()).isTrue();

        // 预览链接与容器状态三件（#747，issue #164）
        assertThat(detail.previewUrl()).isEqualTo("http://10001.localhost/");
        assertThat(detail.containerStatus()).isEqualTo(5);
        assertThat(detail.containerStatusName()).isEqualTo("运行中");
    }

    // ========== 「保持运行」开关操作记录读口（#748，issue #164）==========

    @Test
    void given_keepRunningActionPageEnvelope_when_listKeepRunningActions_then_urlAndRowsMapped() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                KEEP_RUNNING_ACTION_PAGE_ENVELOPE, wireUrl);

        PageResponse<AiplatformKeepRunningActionResponse> page =
                appService.listKeepRunningActions("3829492007654321", 1, 20);

        // 出站路径逐字镜像 provider：GET /api/backoffice/projects/{id}/keep-running-actions?page=&size=
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/3829492007654321"
                        + "/keep-running-actions?page=1&size=20");
        // 分页回显 provider 回报值（1-based）
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(20);

        // 新在前：关闭行（action=2）+ 打开行（action=1）；action/actionName 成对、备注与操作者两肢原样
        assertThat(page.items()).hasSize(2);
        var closed = page.items().get(0);
        assertThat(closed.id()).isEqualTo("700202");
        assertThat(closed.action()).isEqualTo(2);
        assertThat(closed.actionName()).isEqualTo("关闭");
        assertThat(closed.note()).isNull();
        assertThat(closed.operatorId()).isEqualTo("700100");
        assertThat(closed.operatorName()).isEqualTo("运营·小刘");
        assertThat(closed.actedAt()).isEqualTo(LocalDateTime.of(2026, 12, 29, 11, 0, 0));
        var opened = page.items().get(1);
        assertThat(opened.id()).isEqualTo("700201");
        assertThat(opened.action()).isEqualTo(1);
        assertThat(opened.actionName()).isEqualTo("打开");
        assertThat(opened.note()).isEqualTo("给客户A演示");
        assertThat(opened.actedAt()).isEqualTo(LocalDateTime.of(2026, 12, 29, 10, 0, 0));
    }

    @Test
    void given_prj001ErrorEnvelope_when_listKeepRunningActions_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithErrorTransport(
                404, PRJ_001_ERROR_ENVELOPE, wireUrl);

        assertThatThrownBy(() -> appService.listKeepRunningActions("not-a-number", 1, 20))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4001);
                    assertThat(upstream.getMessage()).isEqualTo("项目不存在");
                });
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/not-a-number"
                        + "/keep-running-actions?page=1&size=20");
    }

    /**
     * provider 未发版窗口（aiplatform #390 落地前，wire 上无 needsUserSupplement 肢）：
     * Boolean 装箱缺席反序列化为 null——「未知」，不得冒充 false（admin-web 三态开关
     * null＝未下发的降级契约，盲写期与现状同形）。
     */
    @Test
    void given_detailEnvelopeWithoutSupplementFlag_when_getDetail_then_nullNotFalse() {
        // text block 运行时已剥公共缩进：JSON 属性行前导 4 空格（非源码里的 16）。
        // doesNotContain 前置自检：夹具重排缩进致 replace 失配时，在此当场红（信息直指信封构造），
        // 不让字段残留到 isNull() 才以费解方式失败。
        String preDeployEnvelope = PROJECT_DETAIL_ENVELOPE
                .replace("    \"needsUserSupplement\": true,\n", "");
        assertThat(preDeployEnvelope).doesNotContain("needsUserSupplement");
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                preDeployEnvelope, wireUrl);

        AiplatformProjectDetailResponse detail = appService.getDetail("3829492007654321");

        assertThat(detail.needsUserSupplement()).isNull();
    }

    @Test
    void given_prj001ErrorEnvelope_when_getDetail_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithErrorTransport(
                404, PRJ_001_ERROR_ENVELOPE, wireUrl);

        assertThatThrownBy(() -> appService.getDetail("3829499999999999"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4001);
                    assertThat(upstream.getMessage()).isEqualTo("项目不存在");
                });
    }

    // ========== 保持运行开关写口（#740/#741，issue #159 镜像 aiplatform #739–#743）==========

    @Test
    void given_toggleCommand_when_toggleKeepRunning_then_putUrlBodyAndDetailMapped() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.keepRunningProjectAppServiceWithStubTransport(
                PROJECT_DETAIL_ENVELOPE, wireUrl, wireBody);

        AiplatformProjectDetailResponse detail = appService.setKeepRunning("3829492007654321",
                new AiplatformKeepRunningToggleCommand(true, "给客户A演示"));

        // 出站 URL 逐字镜像 provider：PUT /api/backoffice/projects/{id}/keep-running
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/3829492007654321/keep-running");
        // 出站命令体 {enabled, note} 逐字镜像（字段序同 provider 命令）
        assertThat(wireBody[0]).isEqualTo("{\"enabled\":true,\"note\":\"给客户A演示\"}");
        // 回执＝更新后的项目详情：保持运行四件逐字段映射
        assertThat(detail.id()).isEqualTo("3829492007654321");
        assertThat(detail.keepRunning()).isTrue();
        assertThat(detail.keepRunningNote()).isEqualTo("给客户A演示");
        assertThat(detail.keepRunningEnabledAt()).isEqualTo(LocalDateTime.of(2026, 12, 29, 10, 0, 0));
        assertThat(detail.keepRunningStarting()).isTrue();
    }

    @Test
    void given_missingToggleCommand_when_toggleKeepRunning_then_nullFieldsSentInPlace() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.keepRunningProjectAppServiceWithStubTransport(
                PROJECT_DETAIL_ENVELOPE, wireUrl, wireBody);

        // 缺 body（null command）＝provider 形态：missing enabled 出站在场（null）——由 provider 判 400 PRJ_112
        appService.setKeepRunning("3829492007654321", null);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/3829492007654321/keep-running");
        assertThat(wireBody[0]).isEqualTo("{\"enabled\":null,\"note\":null}");
    }

    @Test
    void given_prj109ToPrj112AndPrj001Errors_when_toggleKeepRunning_then_errorEnvelopesPassThroughWithoutMapping() {
        String[][] cases = {
                {"400", "{\"code\":4109,\"message\":\"操作者必填（保持运行开关须携带操作者身份）\",\"data\":null}", "4109"},
                {"400", "{\"code\":4110,\"message\":\"备注超长（至多 200 字）\",\"data\":null}", "4110"},
                {"409", "{\"code\":4111,\"message\":\"项目还没有生成过系统，不能打开「保持运行」——请先完成一次生成\",\"data\":null}", "4111"},
                {"400", "{\"code\":4112,\"message\":\"开关目标态必填（enabled=true/false）\",\"data\":null}", "4112"},
                {"404", "{\"code\":4001,\"message\":\"项目不存在\",\"data\":null}", "4001"},
        };
        for (String[] c : cases) {
            String[] wireUrl = new String[1];
            var appService = AiplatformWireTestSupport.keepRunningProjectAppServiceWithErrorTransport(
                    Integer.parseInt(c[0]), c[1], wireUrl);
            assertThatThrownBy(() -> appService.setKeepRunning("3829492007654321",
                    new AiplatformKeepRunningToggleCommand(true, null)))
                    .isInstanceOf(AiplatformUpstreamException.class)
                    .satisfies(e -> {
                        var upstream = (AiplatformUpstreamException) e;
                        assertThat(upstream.httpStatus()).isEqualTo(Integer.parseInt(c[0]));
                        assertThat(upstream.envelopeCode()).isEqualTo(Integer.parseInt(c[2]));
                    });
            assertThat(wireUrl[0]).isEqualTo(
                    "http://stub-aiplatform/api/backoffice/projects/3829492007654321/keep-running");
        }
    }

    // ========== 对话史（kind + kindName 随行 + 载荷原样透传）==========

    @Test
    void given_conversationEnvelope_when_getConversation_then_kindsAndPayloadsBoundVerbatim() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                CONVERSATION_ENVELOPE, wireUrl);

        List<AiplatformConversationEntryResponse> entries = appService.getConversation("3829492007654321");

        // 出站路径逐字镜像 provider backoffice 路由
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/3829492007654321/conversation");

        // 全量同序（id 升序＝对话序）
        assertThat(entries).hasSize(5);

        // 用户发言（kind=1）：kindName 中文名随行（aiplatform#186 已落——provider 出口提供，BFF 透传）；
        // id 为 Long（provider Long→JSON string 出口、反序列化回 Long）；圈选附件数组原样；
        // questionOrdinal 非 kind=3 恒 null（provider 出口显式 null 照透——#140）
        var user = entries.get(0);
        assertThat(user.id()).isEqualTo(90001L);
        assertThat(user.kind()).isEqualTo(1);
        assertThat(user.kindName()).isEqualTo("用户发言");
        assertThat(user.questionOrdinal()).isNull();
        assertThat(user.runId()).isNull();
        assertThat(user.text()).isEqualTo("首页加一个轮播图");
        assertThat(user.question()).isNull();
        assertThat(user.closing()).isNull();
        assertThat(user.attachments()).hasSize(1);
        assertThat(user.attachments().get(0))
                .containsEntry("type", "circle")
                .containsEntry("note", "这个位置");
        assertThat(user.at()).isEqualTo(LocalDateTime.of(2026, 9, 12, 10, 0, 0));

        // 问答卡（kind=3）：question 载荷 Map 原样透传（answered=false 即挂起待答）——BFF 不解读内部结构；
        // questionOrdinal「第 N 问」序号随行（#140 对接 #660 ②：平台注入、服务端单源——BFF 纯透传
        // 不复算；Integer 装箱 null 容差与非 kind=3 的 null 态区分）
        var question = entries.get(1);
        assertThat(question.kind()).isEqualTo(3);
        assertThat(question.kindName()).isEqualTo("问答卡");
        assertThat(question.text()).isNull();
        assertThat(question.question())
                .containsEntry("questionId", "q-77")
                .containsEntry("prompt", "轮播图要几张？");
        assertThat(question.questionOrdinal()).isEqualTo(1);
        assertThat(question.answered()).isFalse();

        // 收尾卡（kind=5）：run-finish 收口扩载同载荷（版本详情锚定的权威事实）
        var closing = entries.get(2);
        assertThat(closing.kind()).isEqualTo(5);
        assertThat(closing.kindName()).isEqualTo("收尾卡");
        assertThat(closing.questionOrdinal()).isNull();
        assertThat(closing.runId()).isEqualTo("run-abc123");
        assertThat(closing.closing())
                .containsEntry("runId", "run-abc123")
                .containsEntry("commitHash", COMMIT_HASH);

        // 报价卡（kind=7，provider #203）：quote 载荷 Map 原样透传（仅事件＋订单引用，
        // 不含金额——视镜语义 ADR-0017）；orderId 为字符串（防 JS 精度丢失）
        var quote = entries.get(3);
        assertThat(quote.kind()).isEqualTo(7);
        assertThat(quote.kindName()).isEqualTo("报价卡");
        assertThat(quote.questionOrdinal()).isNull();
        assertThat(quote.quote())
                .containsEntry("orderId", "3897654321098765432")
                .containsEntry("event", "quoted");
        assertThat(quote.failure()).isNull();

        // 失败留账（kind=8，provider #418——#146 终检补镜）：failure 载荷 Map 原样透传
        // （与 run-failed SSE 扩载同载荷——stopped?/error?/durationMs/attempts 跨轮累计；
        // 平台分析口径前端不渲染，BFF 不解读内部结构）；其余 kind 的 failure 显式 null 照透
        var failure = entries.get(4);
        assertThat(failure.kind()).isEqualTo(8);
        assertThat(failure.kindName()).isEqualTo("失败留账");
        assertThat(failure.runId()).isEqualTo("run-def456");
        assertThat(failure.questionOrdinal()).isNull();
        assertThat(failure.failure())
                .containsEntry("error", "模型响应超时")
                .containsEntry("durationMs", 183420);
        assertThat((List<Map<String, Object>>) failure.failure().get("attempts"))
                .singleElement()
                .satisfies(attempt -> assertThat(attempt)
                        .containsEntry("attempt", 1)
                        .containsEntry("modelId", "deepseek-v4-flash"));
    }

    // ========== PRD（Instant 秒精度）==========

    @Test
    void given_prdEnvelope_when_getPrd_then_instantAndContentBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                PRD_ENVELOPE, wireUrl);

        var prd = appService.getPrd("3829492007654321");

        // 出站路径逐字镜像 provider backoffice 路由
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/3829492007654321/prd");

        // 正文原样 + updatedAt Instant（文件 mtime，秒精度 UTC）
        assertThat(prd.projectId()).isEqualTo("3829492007654321");
        assertThat(prd.content()).startsWith("# PRD");
        assertThat(prd.updatedAt()).isEqualTo(Instant.parse("2026-09-12T08:30:00Z"));
    }

    @Test
    void given_prj015ErrorEnvelope_when_getPrd_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithErrorTransport(
                404, PRJ_015_ERROR_ENVELOPE, wireUrl);

        // PRD 未产出（工作区无 docs/PRD.md）——4015 与项目不存在 4001 区分透传
        assertThatThrownBy(() -> appService.getPrd("3829492007654321"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4015);
                    assertThat(upstream.getMessage()).isEqualTo("PRD 尚未产出");
                });
    }

    // ========== 版本列表（run 版本与回滚版本互斥＋三个标记字段）==========

    @Test
    void given_versionsEnvelope_when_listVersions_then_runRollbackShapesAndMarkersBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                VERSIONS_ENVELOPE, wireUrl);

        var versions = appService.listVersions("3829492007654321");

        // 出站路径逐字镜像 provider backoffice 路由
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/3829492007654321/versions");

        // 新→旧定死；run 版本（runId 非空、rollbackFrom null）与回滚版本（runId null、rollbackFrom 锚定源）互斥
        assertThat(versions).hasSize(3);
        // 首条＝v2 最新交付：current true（序列首条＝最新交付）、未确认——版本号 Integer 直通
        var current = versions.get(0);
        assertThat(current.commitHash()).isEqualTo(COMMIT_HASH);
        assertThat(current.subject()).isEqualTo("轮播图上线");
        assertThat(current.versionNo()).isEqualTo(2);
        assertThat(current.runId()).isEqualTo("run-abc123");
        assertThat(current.rollbackFrom()).isNull();
        assertThat(current.committedAt()).isEqualTo(LocalDateTime.of(2026, 9, 13, 9, 0, 0));
        assertThat(current.current()).isTrue();
        assertThat(current.confirmed()).isFalse();
        // 旧回滚版本：versionNo/runId 皆空、rollbackFrom 锚定源版本；两标记皆 false
        var rollback = versions.get(1);
        assertThat(rollback.commitHash()).isEqualTo(SOURCE_HASH);
        assertThat(rollback.versionNo()).isNull();
        assertThat(rollback.runId()).isNull();
        assertThat(rollback.rollbackFrom()).isEqualTo(CONFIRMED_HASH);
        assertThat(rollback.current()).isFalse();
        assertThat(rollback.confirmed()).isFalse();
        // v1 已确认版本：项目确认指针所指、已用于签约——confirmed true；非序列首条故 current false
        var confirmed = versions.get(2);
        assertThat(confirmed.commitHash()).isEqualTo(CONFIRMED_HASH);
        assertThat(confirmed.versionNo()).isEqualTo(1);
        assertThat(confirmed.runId()).isEqualTo("run-def456");
        assertThat(confirmed.rollbackFrom()).isNull();
        assertThat(confirmed.current()).isFalse();
        assertThat(confirmed.confirmed()).isTrue();
    }

    // ========== 版本详情（closing 恒 null；载荷位 Map 透传不解读）==========

    @Test
    void given_versionDetailEnvelope_when_getVersion_then_metadataBoundAndClosingNull() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                VERSION_DETAIL_ENVELOPE, wireUrl);

        var version = appService.getVersion("3829492007654321", COMMIT_HASH);

        // 出站路径逐字镜像 provider backoffice 路由（ref＝hex 40 位 commit hash 路径段）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/3829492007654321/versions/" + COMMIT_HASH);

        assertThat(version.commitHash()).isEqualTo(COMMIT_HASH);
        assertThat(version.subject()).isEqualTo("轮播图上线");
        assertThat(version.runId()).isEqualTo("run-abc123");
        assertThat(version.rollbackFrom()).isNull();
        assertThat(version.committedAt()).isEqualTo(LocalDateTime.of(2026, 9, 12, 11, 30, 0));
        // closing 恒 null（版本不挂收尾卡——收尾卡内容看对话史 kind=5 条目）：字段在场出 null，
        // 不臆造空对象
        assertThat(version.closing()).isNull();
    }

    /**
     * 载荷位能力钉：{@code closing} 是开放对象位，BFF 不解读——provider 现行恒 null，但 wire 上
     * 一旦携带对象仍须 Map 逐字透传（形态不变，#660 第 2 节⑥「详情字段形态不变」）。
     */
    @Test
    void given_versionDetailEnvelopeWithClosingPayload_when_getVersion_then_closingPayloadBoundVerbatim() {
        String envelopeWithPayload = VERSION_DETAIL_ENVELOPE.replace(
                "\"closing\": null",
                "\"closing\": {\"runId\": \"run-abc123\", \"summary\": \"首页轮播图已上线\", \"commitHash\": \""
                        + COMMIT_HASH + "\"}");
        assertThat(envelopeWithPayload).contains("\"closing\": {");
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                envelopeWithPayload, wireUrl);

        var version = appService.getVersion("3829492007654321", COMMIT_HASH);

        assertThat(version.closing())
                .containsEntry("runId", "run-abc123")
                .containsEntry("summary", "首页轮播图已上线")
                .containsEntry("commitHash", COMMIT_HASH);
    }

    @Test
    void given_prj028ErrorEnvelope_when_getVersion_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithErrorTransport(
                404, PRJ_028_ERROR_ENVELOPE, wireUrl);

        // 非 hash 形态 ref——provider 裁决 404 PRJ_028（不触工作区，shell 注入防线），原样透传
        assertThatThrownBy(() -> appService.getVersion("3829492007654321", "main"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4028);
                    assertThat(upstream.getMessage()).isEqualTo("版本不存在");
                });
    }

    @Test
    void given_wsp002ErrorEnvelope_when_listVersions_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithErrorTransport(
                500, WSP_002_ERROR_ENVELOPE, wireUrl);

        // 环境故障跨前缀透传（WSP_002 照订单源码包先例）：HTTP 500 + 数字业务码 1002 + message 原样
        assertThatThrownBy(() -> appService.listVersions("3829492007654321"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(500);
                    assertThat(upstream.envelopeCode()).isEqualTo(1002);
                    assertThat(upstream.getMessage()).isEqualTo("环境后端操作失败");
                });
    }

    // ========== 文件树（#163，issue #71）==========

    @Test
    void given_filesEnvelope_when_getFiles_then_fileTreeBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                FILES_ENVELOPE, wireUrl);

        AiplatformProjectFilesResponse files = appService.getFiles("3829492007654321");

        // 出站路径逐字镜像 provider backoffice 路由
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/3829492007654321/files");

        // 信封正确拆开：交付文件视图 [{path, size}]，按路径稳定排序、只列文件
        assertThat(files.projectId()).isEqualTo("3829492007654321");
        assertThat(files.files()).hasSize(3);
        assertThat(files.files().get(0).path()).isEqualTo("README.md");
        // size 为原生 long：wire 上 JSON string（全局 Long→ToStringSerializer 含 Long.TYPE），
        // 反序列化直读 long
        assertThat(files.files().get(0).size()).isEqualTo(512L);
        assertThat(files.files().get(1).path()).isEqualTo("docs/PRD.md");
        assertThat(files.files().get(1).size()).isEqualTo(4096L);
        assertThat(files.files().get(2).path()).isEqualTo("src/app.js");
        assertThat(files.files().get(2).size()).isEqualTo(1024L);
    }

    @Test
    void given_wsp002ErrorEnvelope_when_getFiles_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithErrorTransport(
                500, WSP_002_ERROR_ENVELOPE, wireUrl);

        // 沙箱不可用（docker exec 自身失败）跨前缀透传——BFF 不预检不解释（issue #71）
        assertThatThrownBy(() -> appService.getFiles("3829492007654321"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(500);
                    assertThat(upstream.envelopeCode()).isEqualTo(1002);
                    assertThat(upstream.getMessage()).isEqualTo("环境后端操作失败");
                });
    }

    // ========== 文件内容（只读策略四拒全归 provider，BFF 不预检不解释）==========

    @Test
    void given_fileContentEnvelope_when_getFileContent_then_pathAndContentBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                FILE_CONTENT_ENVELOPE, wireUrl);

        var content = appService.getFileContent("3829492007654321", "docs/PRD.md");

        // 出站路径逐字镜像 provider backoffice 路由；path URL 编码（/ → %2F，provider 解码后绑定）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/3829492007654321/files/content?path=docs%2FPRD.md");

        // {path, content}：path 原样回显、content 工作区文件原样
        assertThat(content.path()).isEqualTo("docs/PRD.md");
        assertThat(content.content()).startsWith("# PRD");
    }

    @Test
    void given_prj020ErrorEnvelope_when_getFileContent_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithErrorTransport(
                400, PRJ_020_ERROR_ENVELOPE, wireUrl);

        // 非交付物/机密（根级 .env）/逃逸路径——判定层拒绝、工作区不被触达，原样透传
        assertThatThrownBy(() -> appService.getFileContent("3829492007654321", ".env"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4020);
                    assertThat(upstream.getMessage()).isEqualTo("该文件不在可浏览范围");
                });
    }

    @Test
    void given_prj021ErrorEnvelope_when_getFileContent_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithErrorTransport(
                404, PRJ_021_ERROR_ENVELOPE, wireUrl);

        // 文件不存在（4021，与项目不存在 PRJ_001 的 4001 区分）
        assertThatThrownBy(() -> appService.getFileContent("3829492007654321", "gone.md"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(4021);
                    assertThat(upstream.getMessage()).isEqualTo("文件不存在");
                });
    }

    @Test
    void given_prj022ErrorEnvelope_when_getFileContent_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithErrorTransport(
                400, PRJ_022_ERROR_ENVELOPE, wireUrl);

        // 超在线查看上限（1 MiB，容器侧拦截不读取）——BFF 不预检大小、provider 裁决透传
        assertThatThrownBy(() -> appService.getFileContent("3829492007654321", "assets/big.bin"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4022);
                    assertThat(upstream.getMessage()).isEqualTo("文件太大，暂不支持在线查看");
                });
    }

    @Test
    void given_prj023ErrorEnvelope_when_getFileContent_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithErrorTransport(
                400, PRJ_023_ERROR_ENVELOPE, wireUrl);

        // 非文本（正文含 NUL）——BFF 不判断文本性、provider 裁决透传
        assertThatThrownBy(() -> appService.getFileContent("3829492007654321", "assets/logo.png"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4023);
                    assertThat(upstream.getMessage()).isEqualTo("该文件不是文本文件，暂不支持在线查看");
                });
    }

    // ========== 文件包（#174，二进制无信封，sealed/source 两态文件名由 provider 决定）==========

    @Test
    void given_sourcePackageDisposition_when_downloadFilesPackage_then_bytesAndHeadersPreserved() {
        String[] wireUrl = new String[1];
        String sourceDisposition = "attachment; filename=\"3829492007654321-source.tar.gz\"";
        HttpHeaders providerHeaders = HttpHeaders.of(Map.of(
                "Content-Type", List.of("application/gzip"),
                "Content-Disposition", List.of(sourceDisposition)), (a, b) -> true);
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                null, new BinaryResponse(200, providerHeaders, TAR_GZ_BYTES), wireUrl);

        var pkg = appService.getFilesPackage("3829492007654321");

        // 出站路径逐字镜像 provider backoffice 路由
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/3829492007654321/files/package");

        // gzip 字节逐位相等（含 0xff/0xfe/NUL——ofString 解码损坏的回归锚点），内存中转无信封
        assertThat(pkg.content()).containsExactly(TAR_GZ_BYTES);
        // provider 响应头 raw 值透传（不打解析、不重构文件名）——未封存项目＝即时源码包态
        assertThat(pkg.contentType()).isEqualTo("application/gzip");
        assertThat(pkg.contentDisposition()).isEqualTo(sourceDisposition);
    }

    @Test
    void given_sealedArchiveDisposition_when_downloadFilesPackage_then_archiveFilenamePassedThrough() {
        String[] wireUrl = new String[1];
        // 已封存项目＝封存包整卷口径（含数据库与机密）——两态文件名由 provider 决定，BFF 不判封存态
        String archiveDisposition = "attachment; filename=\"3829492007654321-archive.tar.gz\"";
        HttpHeaders providerHeaders = HttpHeaders.of(Map.of(
                "Content-Type", List.of("application/gzip"),
                "Content-Disposition", List.of(archiveDisposition)), (a, b) -> true);
        var appService = AiplatformWireTestSupport.projectAppServiceWithStubTransport(
                null, new BinaryResponse(200, providerHeaders, TAR_GZ_BYTES), wireUrl);

        var pkg = appService.getFilesPackage("3829492007654321");

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/projects/3829492007654321/files/package");
        assertThat(pkg.content()).containsExactly(TAR_GZ_BYTES);
        assertThat(pkg.contentType()).isEqualTo("application/gzip");
        assertThat(pkg.contentDisposition()).isEqualTo(archiveDisposition);
    }

    @Test
    void given_wsp016OnDownload_when_downloadFilesPackage_then_passThroughWithoutMapping() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.projectAppServiceWithErrorTransport(
                404, WSP_016_ERROR_ENVELOPE, wireUrl);

        // download 的 ≥400 由框架抛 OpenApiClientException（错误信封在 body 里）——AiplatformClient
        // 同款翻译透传（封存态无包记录/包不可读）
        assertThatThrownBy(() -> appService.getFilesPackage("3829492007654321"))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(1016);
                    assertThat(upstream.getMessage()).isEqualTo("封存包不存在或不可读");
                });
    }
}
