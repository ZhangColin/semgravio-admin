package com.semgravio.admin.aiplatform.infrastructure;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformSedimentDraftRejectCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformSedimentDraftRelabelCommand;
import com.semgravio.admin.aiplatform.application.dto.query.AiplatformSedimentDraftQuery;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformSedimentDraftDetailResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformSedimentDraftSummaryResponse;
import com.cartisan.web.response.PageResponse;

/**
 * aiplatform 沉淀草稿「数据标注」域（标注队列/详情/激活/拒绝/改标签）的 wire 契约测试
 * （对接 aiplatform #464 数据飞轮采集层人审口，issue #124）。
 *
 * <p>契约事实（2026-11-12 对照 aiplatform 源码 {@code BackofficeSedimentDraftController}
 * （43a7966）/{@code SedimentDraftAppService} /{@code BackofficeSedimentDraftSummaryResponse}
 * /{@code BackofficeSedimentDraftDetailResponse} /{@code SedimentDraftStatus} /
 * {@code KnowledgeMessage} 核实）：</p>
 * <ul>
 *   <li>五端点均包 {@code ApiResponse<T>} 信封，按信封反序列化取 {@code .data()}；队列 data
 *       为 {@code PageResponse{items,total,page,size}}（page 1-based、total JSON string——
 *       cartisan-web 全局 Long→ToStringSerializer，provider {@code Pagination} 契约缺省 1/20
 *       上界 100、越界静默 clamp）；详情 data 为队列行同形字段＋content＋payload＋
 *       scanFindings＋终态留痕四件；三键回执共形＝详情单对象（激活/拒绝回终态、改标签回
 *       现值——与 GET 详情同形）。</li>
 *   <li>行字段：{@code id} String（TSID 十进制串）；{@code kind} 类别稳定键（CASE/MODULE/
 *       RULE）；血统三件 projectId/runId/slot（槽位 main/executor/refinement）；来源回溯
 *       四件 sourceProjectName/sourceVersionNo/sourceCommitHash/sourceSentence（Integer
 *       版本号＋三 String；存量行 null——aiplatform #641 加列无回填，issue #142 对接
 *       aiplatform #660 第 2 节⑦）；{@code scanVerdict} SAFE/CAUTION 字符串透传；
 *       {@code status} Integer code（1=在途 2=已激活 3=已拒绝）＋{@code statusName} 中文名
 *       随行；{@code createdAt} LocalDateTime（无 Z 后缀）；{@code payload}/
 *       {@code scanFindings} untyped Map/List 透传（一期恒空面/逐条 patternId-severity-
 *       category-file-line-matchText-description）。</li>
 *   <li>队列三过滤可组合、均可缺省（null 出站省略）：projectId <strong>宽松</strong>（畸形值
 *       provider {@code Tsid.parseOrNull} 归 null 即缺省不过滤——与 kind 非法即 400 有意
 *       不同，admin 原样透传不代判）、kind 类别单选（非法 400 KNW_011 带合法取值表）、
 *       status 状态单选 Integer code（未知 code 骑 provider 框架 400 带合法取值表）；排序
 *       服务端定死＝创建时间倒序（id 倒序稳定）；page 1-based 直传，provider clamp 行为
 *       透传。</li>
 *   <li>激活<strong>无请求体</strong>（{@code post(url, null, …)} 发空 body）；拒绝/改标签
 *       单字段命令体可选绑定不前置拦截（缺 body 由 provider 裁决同码）。</li>
 *   <li>错误透传（数字业务码＝KNW 域码 2×1000＋序号）：KNW_006→2006（400，操作者不能为空
 *       ——缺 X-User-Id/X-User-Name 出站头必被拦，标注动作必留痕）、KNW_008→2008（404，
 *       沉淀草稿不存在——含畸形 id）、KNW_009→2009（409，已审结重按——三键一律要求在途）、
 *       KNW_010→2010（400，拒绝理由空白）、KNW_011→2011（400，类别非法）。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire
 * 反序列化——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient}
 * 仅替换 HTTP 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformSedimentDraftClientContractTest {

    /** 标注队列首行（在途待审代表面）：事后提炼新行——来源回溯四件俱全、status=1，终态留痕不在清单行。 */
    private static final String QUEUE_ROW_PENDING = """
            {
              "id": "3853000001111111",
              "kind": "CASE",
              "title": "排课冲突处理案例",
              "summary": "两名教师同时段占用同一教室的冲突调解流程",
              "slot": "refinement",
              "projectId": "3829492007654321",
              "projectName": "校园排课系统",
              "runId": "run-7c31ab",
              "sourceProjectName": "校园排课系统",
              "sourceVersionNo": 3,
              "sourceCommitHash": "a3f9c1d7e5b2",
              "sourceSentence": "两位老师同时段排课时要能提示冲突并给出调课建议",
              "scanVerdict": "SAFE",
              "status": 1,
              "statusName": "在途",
              "createdAt": "2026-11-10T09:15:30"
            }
            """;

    /**
     * aiplatform GET /api/backoffice/sediment-drafts 的真实成功响应形状（信封＋PageResponse）：
     * 创建时间倒序两行——首行在途（SAFE，事后提炼新行），次行已激活终态（终态留档可查：队列
     * 缺省含终态行——待办视角须显式 status=1；加列前存量行：来源回溯四列 V93 加列
     * 时无回填，全 null 如实出）。total 为 JSON string。
     */
    private static final String QUEUE_PAGE_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "items": [
                  %s,
                  {
                    "id": "3853000002222222",
                    "kind": "RULE",
                    "title": "退款审批业务规则",
                    "summary": "超过 7 天的退款须二级审批",
                    "slot": "main",
                    "projectId": "3829492005555444",
                    "projectName": null,
                    "runId": "run-9f22e1",
                    "sourceProjectName": null,
                    "sourceVersionNo": null,
                    "sourceCommitHash": null,
                    "sourceSentence": null,
                    "scanVerdict": "CAUTION",
                    "status": 2,
                    "statusName": "已激活",
                    "createdAt": "2026-11-08T14:00:00"
                  }
                ],
                "total": "2",
                "page": 1,
                "size": 20
              },
              "requestId": "req-s1d2r",
              "errors": null
            }
            """.formatted(QUEUE_ROW_PENDING);

    /**
     * aiplatform GET /api/backoffice/sediment-drafts/{id} 的真实成功响应形状（在途代表面）：
     * 队列行同形字段（含来源回溯四件）＋正文全文＋payload（一期恒空面）＋scanFindings 逐条
     * 留档（line 为数字——untyped Object 绑定混合类型在场）＋终态留痕四字段在途恒 null
     * （如实绑定）。
     */
    private static final String DETAIL_PENDING_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "id": "3853000001111111",
                "kind": "CASE",
                "title": "排课冲突处理案例",
                "summary": "两名教师同时段占用同一教室的冲突调解流程",
                "slot": "refinement",
                "projectId": "3829492007654321",
                "projectName": "校园排课系统",
                "runId": "run-7c31ab",
                "sourceProjectName": "校园排课系统",
                "sourceVersionNo": 3,
                "sourceCommitHash": "a3f9c1d7e5b2",
                "sourceSentence": "两位老师同时段排课时要能提示冲突并给出调课建议",
                "scanVerdict": "SAFE",
                "status": 1,
                "statusName": "在途",
                "createdAt": "2026-11-10T09:15:30",
                "content": "# 排课冲突处理\\n\\n当两名教师同时段占用同一教室时……\\n\\n## 调解流程\\n\\n1. 查双方可调剂时段",
                "payload": {},
                "scanFindings": [
                  {
                    "patternId": "secret-like-token",
                    "severity": "CAUTION",
                    "category": "security",
                    "file": "CASE.md",
                    "line": 42,
                    "matchText": "sk-***",
                    "description": "疑似密钥形态字符串"
                  }
                ],
                "operatorId": null,
                "operatorName": null,
                "reviewedAt": null,
                "rejectReason": null
              },
              "requestId": "req-s3t4a",
              "errors": null
            }
            """;

    /**
     * aiplatform POST /api/backoffice/sediment-drafts/{id}/reject 的真实成功响应形状（终态
     * 代表面——三键回执共形＝详情）：已拒绝终态、留痕四字段回填直读（操作者/时刻/理由随行
     * 留档）、来源回溯四件随行带到。
     */
    private static final String REJECT_TERMINAL_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "id": "3853000001111111",
                "kind": "CASE",
                "title": "排课冲突处理案例",
                "summary": "两名教师同时段占用同一教室的冲突调解流程",
                "slot": "refinement",
                "projectId": "3829492007654321",
                "projectName": "校园排课系统",
                "runId": "run-7c31ab",
                "sourceProjectName": "校园排课系统",
                "sourceVersionNo": 3,
                "sourceCommitHash": "a3f9c1d7e5b2",
                "sourceSentence": "两位老师同时段排课时要能提示冲突并给出调课建议",
                "scanVerdict": "SAFE",
                "status": 3,
                "statusName": "已拒绝",
                "createdAt": "2026-11-10T09:15:30",
                "content": "# 排课冲突处理\\n\\n……",
                "payload": {},
                "scanFindings": [],
                "operatorId": "3829492001234567",
                "operatorName": "数据标注运营",
                "reviewedAt": "2026-11-12T10:30:00",
                "rejectReason": "与已激活知识「排课冲突案例」内容重叠，无增量价值"
              },
              "requestId": "req-s5j6e",
              "errors": null
            }
            """;

    private static final String DRAFT_ID = "3853000001111111";

    /** 操作者缺（缺 X-User-Id/X-User-Name 出站头）：HTTP 400＋信封 code=2006（KNW_006，域码 2）。 */
    private static final String KNW_006_ERROR_ENVELOPE = """
            {
              "code": 2006,
              "message": "操作者不能为空",
              "data": null,
              "requestId": "req-k6s0p",
              "errors": null
            }
            """;

    /** 沉淀草稿不存在（含畸形 id）：HTTP 404＋信封 code=2008（KNW_008）。 */
    private static final String KNW_008_ERROR_ENVELOPE = """
            {
              "code": 2008,
              "message": "沉淀草稿不存在",
              "data": null,
              "requestId": "req-k8s0p",
              "errors": null
            }
            """;

    /** 已审结重按（三键一律要求在途）：HTTP 409＋信封 code=2009（KNW_009）。 */
    private static final String KNW_009_ERROR_ENVELOPE = """
            {
              "code": 2009,
              "message": "沉淀草稿已审结（已激活/已拒绝），终态不可再审——重提为新草稿",
              "data": null,
              "requestId": "req-k9s0p",
              "errors": null
            }
            """;

    /** 拒绝理由空白：HTTP 400＋信封 code=2010（KNW_010）。 */
    private static final String KNW_010_ERROR_ENVELOPE = """
            {
              "code": 2010,
              "message": "拒绝理由不能为空（终态留档，拒绝须有据）",
              "data": null,
              "requestId": "req-ks10p",
              "errors": null
            }
            """;

    /** 类别非法：HTTP 400＋信封 code=2011（KNW_011，带合法取值表）。 */
    private static final String KNW_011_ERROR_ENVELOPE = """
            {
              "code": 2011,
              "message": "沉淀物类别非法，合法取值：CASE（需求案例）/MODULE（功能模块）/RULE（业务规则）",
              "data": null,
              "requestId": "req-ks11p",
              "errors": null
            }
            """;

    // ========== 队列（三过滤透传＋1-based 分页）==========

    @Test
    void given_filtersAndPage_when_list_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithStubTransport(
                QUEUE_PAGE_ENVELOPE, wireUrl, new String[1]);

        appService.list(new AiplatformSedimentDraftQuery(
                "3829492007654321", "CASE", 1, "conflict"), 1, 20);

        // 出站 wire 形状逐字镜像 provider 契约：page 1-based 直传零换算，四过滤维度
        // projectId/kind/status/keyword（#755 平台最终契约加 keyword——标题包含匹配）逐名透传
        // （projectId 宽松口径＝字符串原样出站，畸形值归 provider 裁决不代判；kind/status 同透传不预校验）
        assertThat(wireUrl[0]).isEqualTo("http://stub-aiplatform/api/backoffice/sediment-drafts"
                + "?page=1&size=20&projectId=3829492007654321&kind=CASE&status=1&keyword=conflict");
    }

    @Test
    void given_nullFilters_when_list_then_filtersOmittedFromWireUrl() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithStubTransport(
                QUEUE_PAGE_ENVELOPE, wireUrl, new String[1]);

        appService.list(new AiplatformSedimentDraftQuery(null, null, null, null), 2, 50);

        // 缺省＝全量（含终态行——终态留档可查，待办视角须显式 status=1）：
        // null 过滤维度不出站；page 直传
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/sediment-drafts?page=2&size=50");
    }

    @Test
    void given_queuePageEnvelope_when_list_then_envelopeUnwrappedAndRowsBound() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithStubTransport(
                QUEUE_PAGE_ENVELOPE, wireUrl, new String[1]);

        PageResponse<AiplatformSedimentDraftSummaryResponse> page = appService.list(
                new AiplatformSedimentDraftQuery(null, null, 1, null), 1, 20);

        // 信封正确拆开——证明 SEDIMENT_DRAFT_PAGE_TYPEREF 按 ApiResponse<PageResponse<…>>
        // 反序列化；total JSON string→long、分页回显 provider 回报值（1-based 含 clamp 后值）
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(20);

        // 首行（最近创建·在途待审，事后提炼新行）：kind 类别稳定键＋血统三件＋来源回溯四件
        // （项目名快照 String／版本号 Integer／提交哈希／原句——原样透传不解析）＋扫描判定
        // SAFE＋status Integer code＋statusName 中文名随行＋createdAt LocalDateTime（无 Z）
        var pending = page.items().get(0);
        assertThat(pending.id()).isEqualTo(DRAFT_ID);
        assertThat(pending.kind()).isEqualTo("CASE");
        assertThat(pending.title()).isEqualTo("排课冲突处理案例");
        assertThat(pending.summary()).isEqualTo("两名教师同时段占用同一教室的冲突调解流程");
        assertThat(pending.slot()).isEqualTo("refinement");
        assertThat(pending.projectId()).isEqualTo("3829492007654321");
        // #755 平台最终契约：行补 projectName（按 projectId 回查项目档案现名，与来源快照并
        // 存；缺档为 null 不报错）
        assertThat(pending.projectName()).isEqualTo("校园排课系统");
        assertThat(pending.runId()).isEqualTo("run-7c31ab");
        assertThat(pending.sourceProjectName()).isEqualTo("校园排课系统");
        assertThat(pending.sourceVersionNo()).isEqualTo(3);
        assertThat(pending.sourceCommitHash()).isEqualTo("a3f9c1d7e5b2");
        assertThat(pending.sourceSentence()).isEqualTo("两位老师同时段排课时要能提示冲突并给出调课建议");
        assertThat(pending.scanVerdict()).isEqualTo("SAFE");
        assertThat(pending.status()).isEqualTo(1);
        assertThat(pending.statusName()).isEqualTo("在途");
        assertThat(pending.createdAt()).isEqualTo(LocalDateTime.of(2026, 11, 10, 9, 15, 30));

        // 次行（终态行代表面，加列前存量行）：队列缺省含终态行——status=2 已激活照常
        // 绑定（终态留档可查）；来源回溯四件存量 null 如实透传（版本号 Integer 装箱不臆造 0）
        var activated = page.items().get(1);
        assertThat(activated.id()).isEqualTo("3853000002222222");
        assertThat(activated.kind()).isEqualTo("RULE");
        assertThat(activated.slot()).isEqualTo("main");
        assertThat(activated.projectName()).isNull();
        assertThat(activated.sourceProjectName()).isNull();
        assertThat(activated.sourceVersionNo()).isNull();
        assertThat(activated.sourceCommitHash()).isNull();
        assertThat(activated.sourceSentence()).isNull();
        assertThat(activated.scanVerdict()).isEqualTo("CAUTION");
        assertThat(activated.status()).isEqualTo(2);
        assertThat(activated.statusName()).isEqualTo("已激活");
    }

    // ========== 详情（正文＋payload＋findings＋终态留痕）==========

    @Test
    void given_draftId_when_getDetail_then_wireUrlMirrorsProvider() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithStubTransport(
                DETAIL_PENDING_ENVELOPE, wireUrl, new String[1]);

        appService.getDetail(DRAFT_ID);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/sediment-drafts/" + DRAFT_ID);
    }

    @Test
    void given_detailEnvelope_when_getDetail_then_contentPayloadFindingsAndNullTraceBound() {
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithStubTransport(
                DETAIL_PENDING_ENVELOPE, new String[1], new String[1]);

        AiplatformSedimentDraftDetailResponse detail = appService.getDetail(DRAFT_ID);

        // 详情＝队列行同形字段＋正文全文（激活原样升格不改稿——所见即入库内容）
        assertThat(detail.id()).isEqualTo(DRAFT_ID);
        assertThat(detail.kind()).isEqualTo("CASE");
        // #755 平台最终契约：详情补 projectName（与来源快照 sourceProjectName 并存）
        assertThat(detail.projectName()).isEqualTo("校园排课系统");
        assertThat(detail.status()).isEqualTo(1);
        assertThat(detail.statusName()).isEqualTo("在途");
        // 来源回溯四件与清单行同形随行＋槽位第三把 refinement（候选经验提炼）字符串透传
        assertThat(detail.slot()).isEqualTo("refinement");
        assertThat(detail.sourceProjectName()).isEqualTo("校园排课系统");
        assertThat(detail.sourceVersionNo()).isEqualTo(3);
        assertThat(detail.sourceCommitHash()).isEqualTo("a3f9c1d7e5b2");
        assertThat(detail.sourceSentence()).isEqualTo("两位老师同时段排课时要能提示冲突并给出调课建议");
        assertThat(detail.content()).startsWith("# 排课冲突处理");
        assertThat(detail.content()).contains("\n\n## 调解流程\n\n1. 查双方可调剂时段");
        // payload 一期恒空面（untyped Map 逐字透传不做形状断言）
        assertThat(detail.payload()).isEmpty();
        // findings untyped map 逐条留档：line 为数字（Object 绑定混合类型在场）
        assertThat(detail.scanFindings()).hasSize(1);
        java.util.Map<String, Object> finding = detail.scanFindings().get(0);
        assertThat(finding.get("patternId")).isEqualTo("secret-like-token");
        assertThat(((Number) finding.get("line")).intValue()).isEqualTo(42);
        assertThat(finding.get("matchText")).isEqualTo("sk-***");
        // 终态留痕四字段在途恒 null（如实出 JSON null——全局 Jackson 含 null）
        assertThat(detail.operatorId()).isNull();
        assertThat(detail.operatorName()).isNull();
        assertThat(detail.reviewedAt()).isNull();
        assertThat(detail.rejectReason()).isNull();
    }

    // ========== 三键（激活无体／拒绝 reason／改标签 kind）==========

    @Test
    void given_draftId_when_activate_then_wireUrlMirrorsProviderNoBodyAndReceiptBound() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithStubTransport(
                DETAIL_PENDING_ENVELOPE, wireUrl, wireBody);

        AiplatformSedimentDraftDetailResponse receipt = appService.activate(DRAFT_ID);

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/sediment-drafts/" + DRAFT_ID + "/activate");
        // 无请求体（provider 端只读路径参数——同技能草稿晋升先例）
        assertThat(wireBody[0]).isNull();
        // 回执＝详情同形：来源回溯四件随行带到（激活不改稿不动血统——回执即留档形状直读）
        assertThat(receipt.slot()).isEqualTo("refinement");
        assertThat(receipt.sourceProjectName()).isEqualTo("校园排课系统");
        assertThat(receipt.sourceVersionNo()).isEqualTo(3);
        assertThat(receipt.sourceCommitHash()).isEqualTo("a3f9c1d7e5b2");
        assertThat(receipt.sourceSentence()).isEqualTo("两位老师同时段排课时要能提示冲突并给出调课建议");
    }

    @Test
    void given_rejectCommand_when_reject_then_wireBodyMirrorsProviderAndTerminalReceiptBound() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithStubTransport(
                REJECT_TERMINAL_ENVELOPE, wireUrl, wireBody);

        AiplatformSedimentDraftDetailResponse receipt = appService.reject(DRAFT_ID,
                new AiplatformSedimentDraftRejectCommand("与已激活知识「排课冲突案例」内容重叠，无增量价值"));

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/sediment-drafts/" + DRAFT_ID + "/reject");
        // 命令体逐字镜像：单字段 {reason}
        assertThat(wireBody[0])
                .isEqualTo("{\"reason\":\"与已激活知识「排课冲突案例」内容重叠，无增量价值\"}");
        // 回执＝终态详情：status=3 已拒绝、留痕四字段回填直读（操作者/时刻/理由随行留档）、
        // 来源回溯四件随行带到（三键回执与 GET 详情同形）
        assertThat(receipt.projectName()).isEqualTo("校园排课系统");
        assertThat(receipt.status()).isEqualTo(3);
        assertThat(receipt.statusName()).isEqualTo("已拒绝");
        assertThat(receipt.slot()).isEqualTo("refinement");
        assertThat(receipt.sourceProjectName()).isEqualTo("校园排课系统");
        assertThat(receipt.sourceVersionNo()).isEqualTo(3);
        assertThat(receipt.sourceCommitHash()).isEqualTo("a3f9c1d7e5b2");
        assertThat(receipt.sourceSentence()).isEqualTo("两位老师同时段排课时要能提示冲突并给出调课建议");
        assertThat(receipt.operatorId()).isEqualTo("3829492001234567");
        assertThat(receipt.operatorName()).isEqualTo("数据标注运营");
        assertThat(receipt.reviewedAt()).isEqualTo(LocalDateTime.of(2026, 11, 12, 10, 30, 0));
        assertThat(receipt.rejectReason()).isEqualTo("与已激活知识「排课冲突案例」内容重叠，无增量价值");
        assertThat(receipt.scanFindings()).isEmpty();
    }

    @Test
    void given_relabelCommand_when_relabel_then_wireBodyMirrorsProviderAndReceiptBound() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithStubTransport(
                DETAIL_PENDING_ENVELOPE, wireUrl, wireBody);

        AiplatformSedimentDraftDetailResponse receipt = appService.relabel(
                DRAFT_ID, new AiplatformSedimentDraftRelabelCommand("MODULE"));

        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/sediment-drafts/" + DRAFT_ID + "/relabel");
        // 命令体逐字镜像：单字段 {kind}（非法取值由 provider 裁决 400 KNW_011——admin 不预校验）
        assertThat(wireBody[0]).isEqualTo("{\"kind\":\"MODULE\"}");
        // 回执＝详情同形：来源回溯四件随行带到（改标签只调整类别——血统与来源回溯不动）
        assertThat(receipt.slot()).isEqualTo("refinement");
        assertThat(receipt.sourceProjectName()).isEqualTo("校园排课系统");
        assertThat(receipt.sourceVersionNo()).isEqualTo(3);
        assertThat(receipt.sourceCommitHash()).isEqualTo("a3f9c1d7e5b2");
        assertThat(receipt.sourceSentence()).isEqualTo("两位老师同时段排课时要能提示冲突并给出调课建议");
    }

    @Test
    void given_nullCommand_when_rejectAndRelabel_then_nullLimbPassedThroughForProviderVerdict() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithStubTransport(
                DETAIL_PENDING_ENVELOPE, wireUrl, wireBody);

        // 缺 body 可选绑定不前置拦截：北向 null 命令 → wire 单字段 record 包 null 肢
        // 出站在场（{"reason":null}——同技能草稿先例），裁决归 provider（拒绝缺 reason →
        // KNW_010；改标签缺 kind → KNW_011，缺 body 与 null 肢同语义同码）
        appService.reject(DRAFT_ID, null);
        assertThat(wireBody[0]).isEqualTo("{\"reason\":null}");
        appService.relabel(DRAFT_ID, null);
        assertThat(wireBody[0]).isEqualTo("{\"kind\":null}");
    }

    // ========== 错误透传（KNW_ 数字业务码，不映射）==========

    @Test
    void given_knw006ErrorEnvelope_when_activate_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithErrorTransport(
                400, KNW_006_ERROR_ENVELOPE, new String[1]);

        // 忠实透传：HTTP 400＋数字业务码 2006（KNW_006＝域码 2×1000＋6）＋provider message
        // 原样——缺 X-User-Id/X-User-Name 出站头时 provider 域面守卫的必拦口径（标注动作
        // 必留痕，无落空通道）
        assertThatThrownBy(() -> appService.activate(DRAFT_ID))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(2006);
                    assertThat(upstream.getMessage()).isEqualTo("操作者不能为空");
                });
    }

    @Test
    void given_knw008ErrorEnvelope_when_getDetail_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithErrorTransport(
                404, KNW_008_ERROR_ENVELOPE, new String[1]);

        // 畸形/未寻址 TSID：HTTP 404＋数字业务码 2008（KNW_008）＋message 原样
        assertThatThrownBy(() -> appService.getDetail(DRAFT_ID))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(404);
                    assertThat(upstream.envelopeCode()).isEqualTo(2008);
                    assertThat(upstream.getMessage()).isEqualTo("沉淀草稿不存在");
                });
    }

    @Test
    void given_knw009ErrorEnvelope_when_reject_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithErrorTransport(
                409, KNW_009_ERROR_ENVELOPE, new String[1]);

        // 已审结重按（三键一律要求在途——CAS 零行命中）：HTTP 409＋数字业务码 2009
        assertThatThrownBy(() -> appService.reject(DRAFT_ID,
                new AiplatformSedimentDraftRejectCommand("理由")))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(2009);
                    assertThat(upstream.getMessage())
                            .isEqualTo("沉淀草稿已审结（已激活/已拒绝），终态不可再审——重提为新草稿");
                });
    }

    @Test
    void given_knw010ErrorEnvelope_when_rejectBlankReason_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithErrorTransport(
                400, KNW_010_ERROR_ENVELOPE, new String[1]);

        // 拒绝理由空白（终态留档拒绝须有据——库级 CHECK 双锁）：HTTP 400＋数字业务码 2010
        assertThatThrownBy(() -> appService.reject(DRAFT_ID,
                new AiplatformSedimentDraftRejectCommand("   ")))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(2010);
                    assertThat(upstream.getMessage()).isEqualTo("拒绝理由不能为空（终态留档，拒绝须有据）");
                });
    }

    @Test
    void given_knw011ErrorEnvelope_when_relabelInvalidKind_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.sedimentDraftAppServiceWithErrorTransport(
                400, KNW_011_ERROR_ENVELOPE, new String[1]);

        // 类别非法（带合法取值表）：HTTP 400＋数字业务码 2011——admin 不预校验不代判
        assertThatThrownBy(() -> appService.relabel(DRAFT_ID,
                new AiplatformSedimentDraftRelabelCommand("PRD")))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(2011);
                    assertThat(upstream.getMessage())
                            .isEqualTo("沉淀物类别非法，合法取值：CASE（需求案例）/MODULE（功能模块）/RULE（业务规则）");
                });
    }
}
