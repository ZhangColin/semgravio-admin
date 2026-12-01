package com.semgravio.admin.aiplatform.infrastructure;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.semgravio.admin.aiplatform.application.AiplatformUpstreamException;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigCandidateCreateCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformModelConfigCandidateUpdateCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformModelConfigCandidateResponse;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformModelConfigCandidateTraceResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * aiplatform 候选队列（模型配置子资源：候选增删/改序启停/编排留痕）的 wire 契约测试（对接
 * aiplatform #559，父 spec #137 阶段 2——issue #139；字段级口径＝#660 成稿评论＋运行实例
 * swagger {@code /v3/api-docs} 2026-12-01 实读）。
 *
 * <p>五端点全挂 {@code /api/backoffice/model-configs/{configKey}/candidates} 下（清单 GET、
 * 增 POST、改 PUT {@code .../{priority}}、删 DELETE {@code .../{priority}}、留痕 GET
 * {@code .../traces}），寻址段 {@code configKey} 字符串路径参数＋{@code priority} 队列序
 * int 路径参数——均透传不解析不预校验。</p>
 *
 * <p>契约事实（2026-12-01 对照 swagger {@code BackofficeModelConfigCandidateController} /
 * {@code BackofficeModelConfigCandidateResponse} / {@code BackofficeModelConfigCandidateTraceResponse} /
 * {@code ModelConfigCandidateCreateCommand} / {@code ModelConfigCandidateUpdateCommand}，provider 源
 * {@code ProjectMessage} 错误文案现行字串与 {@code BackofficeModelChannelAppService} 占位符实参，
 * 开发库 {@code prj_model_config_candidates} 种子行实值）：</p>
 * <ul>
 *   <li>五端点均包 {@code ApiResponse<T>} 信封，按信封反序列化取 {@code .data()}，data 为
 *       <strong>裸 List</strong>（候选行/留痕行有界，List 直出不造分页）。<strong>四端点回执同形
 *       ＝整队列</strong>：清单读面与增/改/删三写口回执皆 {@code List<候选行>}（编排结果一次
 *       可见——区别于模型配置删除口的 {@code ApiResponse<Void>}）；留痕读面 data 为
 *       {@code List<留痕行>}。</li>
 *   <li>候选行（7 件）：{@code priority}（队列序，小者先——主备＝队列前两名；原生 int 恒在场）
 *       ＋{@code providerKey}（通道键＝切换单元：endpoint×账号 key）＋{@code modelName}
 *       （实际模型名——计量/单价行匹配腿）＋{@code enabled}（行级启停，原生 boolean——false＝
 *       读面剔除不参队；清单含停用行，启停过滤是装配语义）＋最近写者两肢（null＝种子/迁移
 *       写入）＋{@code updatedAt}。候选身份＝通道×实际模型名，队列内唯一。</li>
 *   <li>创建命令体（4 件）：{@code {providerKey, modelName, priority, enabled}}——逐字镜像
 *       {@code ModelConfigCandidateCreateCommand}（字段序同 swagger）。providerKey/modelName
 *       必填（400 PRJ_088）；{@code priority} <strong>Integer 装箱</strong>——null 出站在场＝
 *       缺省追加队尾，显式 1..队尾+1＝插位（既有候选顺移，越界 PRJ_090）；{@code enabled}
 *       <strong>Boolean 装箱</strong>——null＝provider 缺省 true。</li>
 *   <li>更新命令体（4 件）：{@code {providerKey, modelName, enabled, priority}}——逐字镜像
 *       {@code ModelConfigCandidateUpdateCommand}（字段序同 swagger——注意 priority 在
 *       enabled 之后，与创建命令体序不同）。四肢皆可空、<strong>缺省＝保持现值/原地</strong>：
 *       providerKey/modelName 各自缺省＝保持现值（换指向即换候选身份）；enabled 缺省＝保持、
 *       显式 true/false 才翻转；priority 缺省＝原地（与创建的「缺省＝队尾」不同属——改是寻址
 *       动词缺省不动位），显式值＝移动目标队列序。可空肢在 wire 请求体上保真，不臆造默认值。</li>
 *   <li>留痕行（12 件）：{@code id}（TSID 十进制串）＋old&#42;/new&#42; 四件对（priority/
 *       providerKey/modelName/enabled——oldPriority/newPriority Integer、oldEnabled/newEnabled
 *       Boolean 装箱：新增痕 old 全 null、删除痕 new 全 null、移动/启停痕同身份两侧 priority/
 *       enabled 前后可见）＋操作者两肢＋{@code operatedAt}。append-only 跨行存活；<strong>留痕
 *       读面不要求配置存在</strong>——未知键空清单 200 非 404（swagger 错误码只列 401）。</li>
 *   <li>错误透传（PRJ 域码 4×1000＋序号）：PRJ_066→4066（404 配置不存在——清单/增/改/删
 *       四端点；留痕读面不在族内）；PRJ_088→4088（400 候选字段不完整——增）；PRJ_089→4089
 *       （404 该配置无此队列序的候选：{configKey}#{priority}——改/删）；PRJ_090→4090（400
 *       队列序越界：{priority}（须为 1..{max} 的整数）——增 max＝队尾+1、改 max＝队长）；
 *       PRJ_091→4091（409 候选已在队列：{providerKey}:{modelName}——增/改）；PRJ_092→4092
 *       （409 配置须保留至少一个候选——删）；PRJ_071→4071（400 所属通道不存在——增/改）；
 *       PRJ_034→4034（400 操作者不能为空——三写口）——fail-fast 原样透传，admin 不映射不翻译。</li>
 * </ul>
 *
 * <p>本测试 <strong>不</strong> mock {@code AiplatformClient}（方法边界 mock 会绕过 wire 反序列化
 * ——已知反例），经 {@link AiplatformWireTestSupport} 子类化 {@code OpenApiClient} 仅替换 HTTP
 * 传输，真实 {@code TypeReference} 反序列化 + 真实 AppService 映射完整保留。</p>
 *
 * @since 0.1.0
 */
class AiplatformModelConfigCandidateClientContractTest {

    /** 配置语义键（开发库种子两档之一）：flash 快模型档——候选队列挂其下。 */
    private static final String CONFIG_KEY = "flash";

    /** 队列序寻址代表值：2（改/删 .../candidates/{priority} 路径参数）。 */
    private static final int PRIORITY = 2;

    /**
     * aiplatform GET /api/backoffice/model-configs/{configKey}/candidates 的真实成功响应形状
     * （亦为 POST/PUT/DELETE 三写口回执同形——整队列）：flash 三候选按队列序——priority 1
     * ＝种子镜像行（配置行现列恒＝队列头，最近写者 null＝种子写入、2026-11-20 种子时刻）；
     * priority 2＝换指向后的主备（deepseek-v4-flash-ga-261201，最近写者 700214）；
     * priority 3＝停用的第二通道候选（deepseek-2，enabled false 如实在清单——含停用行）。
     * data 为裸 List。
     */
    private static final String CANDIDATES_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "priority": 1,
                  "providerKey": "deepseek",
                  "modelName": "deepseek-flash",
                  "enabled": true,
                  "operatorId": null,
                  "operatorName": null,
                  "updatedAt": "2026-11-20T13:37:22"
                },
                {
                  "priority": 2,
                  "providerKey": "deepseek",
                  "modelName": "deepseek-v4-flash-ga-261201",
                  "enabled": true,
                  "operatorId": "700214",
                  "operatorName": "运营·候选队列管理员",
                  "updatedAt": "2026-12-01T10:45:00"
                },
                {
                  "priority": 3,
                  "providerKey": "deepseek-2",
                  "modelName": "deepseek-v4-pro",
                  "enabled": false,
                  "operatorId": "700214",
                  "operatorName": "运营·候选队列管理员",
                  "updatedAt": "2026-12-01T10:30:00"
                }
              ],
              "requestId": "req-cd1a2b",
              "errors": null
            }
            """;

    /**
     * aiplatform GET .../candidates/traces 的真实成功响应形状：裸 List、append-only 时间倒序
     * （最近先）。七痕覆盖四形且与上方终态队列链衔接（同一次编排多痕按生成序逆序——µs 步进
     * 保证确定可读）：首二条＝换指向的两痕（旧身份删除痕 new 全 null＋新身份新增痕 old 全 null
     * ——换指向即换身份，10:45）；三条＝启停痕（priority 3 enabled true→false，10:30）；
     * 四/五条＝移动的一对同身份移动痕（主动移动 3→2 与补位 2→3，09:45）；六/七条＝两条
     * 新增痕（追加队尾 2、3，09:15/09:30）。oldPriority/newPriority Integer、oldEnabled/
     * newEnabled Boolean 装箱。
     */
    private static final String CANDIDATE_TRACES_ENVELOPE = """
            {
              "code": 0,
              "message": "ok",
              "data": [
                {
                  "id": "3920000007777777",
                  "oldPriority": 2,
                  "oldProviderKey": "deepseek",
                  "oldModelName": "deepseek-v4-flash-ga-261031",
                  "oldEnabled": true,
                  "newPriority": null,
                  "newProviderKey": null,
                  "newModelName": null,
                  "newEnabled": null,
                  "operatorId": "700214",
                  "operatorName": "运营·候选队列管理员",
                  "operatedAt": "2026-12-01T10:45:00"
                },
                {
                  "id": "3920000006666666",
                  "oldPriority": null,
                  "oldProviderKey": null,
                  "oldModelName": null,
                  "oldEnabled": null,
                  "newPriority": 2,
                  "newProviderKey": "deepseek",
                  "newModelName": "deepseek-v4-flash-ga-261201",
                  "newEnabled": true,
                  "operatorId": "700214",
                  "operatorName": "运营·候选队列管理员",
                  "operatedAt": "2026-12-01T10:45:00"
                },
                {
                  "id": "3920000005555555",
                  "oldPriority": 3,
                  "oldProviderKey": "deepseek-2",
                  "oldModelName": "deepseek-v4-pro",
                  "oldEnabled": true,
                  "newPriority": 3,
                  "newProviderKey": "deepseek-2",
                  "newModelName": "deepseek-v4-pro",
                  "newEnabled": false,
                  "operatorId": "700214",
                  "operatorName": "运营·候选队列管理员",
                  "operatedAt": "2026-12-01T10:30:00"
                },
                {
                  "id": "3920000004444444",
                  "oldPriority": 2,
                  "oldProviderKey": "deepseek-2",
                  "oldModelName": "deepseek-v4-pro",
                  "oldEnabled": true,
                  "newPriority": 3,
                  "newProviderKey": "deepseek-2",
                  "newModelName": "deepseek-v4-pro",
                  "newEnabled": true,
                  "operatorId": "700214",
                  "operatorName": "运营·候选队列管理员",
                  "operatedAt": "2026-12-01T09:45:00"
                },
                {
                  "id": "3920000003333333",
                  "oldPriority": 3,
                  "oldProviderKey": "deepseek",
                  "oldModelName": "deepseek-v4-flash-ga-261031",
                  "oldEnabled": true,
                  "newPriority": 2,
                  "newProviderKey": "deepseek",
                  "newModelName": "deepseek-v4-flash-ga-261031",
                  "newEnabled": true,
                  "operatorId": "700214",
                  "operatorName": "运营·候选队列管理员",
                  "operatedAt": "2026-12-01T09:45:00"
                },
                {
                  "id": "3920000002222222",
                  "oldPriority": null,
                  "oldProviderKey": null,
                  "oldModelName": null,
                  "oldEnabled": null,
                  "newPriority": 3,
                  "newProviderKey": "deepseek",
                  "newModelName": "deepseek-v4-flash-ga-261031",
                  "newEnabled": true,
                  "operatorId": "700214",
                  "operatorName": "运营·候选队列管理员",
                  "operatedAt": "2026-12-01T09:30:00"
                },
                {
                  "id": "3920000001111111",
                  "oldPriority": null,
                  "oldProviderKey": null,
                  "oldModelName": null,
                  "oldEnabled": null,
                  "newPriority": 2,
                  "newProviderKey": "deepseek-2",
                  "newModelName": "deepseek-v4-pro",
                  "newEnabled": true,
                  "operatorId": "700214",
                  "operatorName": "运营·候选队列管理员",
                  "operatedAt": "2026-12-01T09:15:00"
                }
              ],
              "requestId": "req-cd3e4f",
              "errors": null
            }
            """;

    /** 配置不存在：HTTP 404 + 信封 code=4066（PRJ_066——清单/增/改/删四端点同语义；留痕读面不 404）。 */
    private static final String PRJ_066_ERROR_ENVELOPE = """
            {
              "code": 4066,
              "message": "模型配置不存在",
              "data": null,
              "requestId": "req-cdi5j6",
              "errors": null
            }
            """;

    // ========== 清单读面（GET .../candidates：裸 List，队列序＝priority 升序，含停用行）==========

    @Test
    void given_configKey_when_listCandidates_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.candidateAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, wireUrl, new String[1]);

        appService.listCandidates(CONFIG_KEY);

        // 出站 wire 形状逐字镜像 provider 契约：GET /api/backoffice/model-configs/{configKey}/candidates
        // （子资源路径直挂配置寻址段下；无查询参数——候选行有界不造分页；configKey 透传不预校验）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/model-configs/" + CONFIG_KEY + "/candidates");
    }

    @Test
    void given_candidatesEnvelope_when_listCandidates_then_candidateRowShapeBoundWithQueueSemantics() {
        var appService = AiplatformWireTestSupport.candidateAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, new String[1], new String[1]);

        List<AiplatformModelConfigCandidateResponse> candidates = appService.listCandidates(CONFIG_KEY);

        // 信封正确拆开——证明 MODEL_CONFIG_CANDIDATE_LIST_TYPEREF 按 ApiResponse<List<…>> 裸 List
        // 反序列化；三候选按队列序
        assertThat(candidates).hasSize(3);

        // 队列头（priority 1）＝种子镜像行：配置行现列恒＝队列头；最近写者两肢 null＝种子写入
        var head = candidates.get(0);
        assertThat(head.priority()).isEqualTo(1);
        assertThat(head.providerKey()).isEqualTo("deepseek");
        assertThat(head.modelName()).isEqualTo("deepseek-flash");
        assertThat(head.enabled()).isTrue();
        assertThat(head.operatorId()).isNull();
        assertThat(head.operatorName()).isNull();
        assertThat(head.updatedAt()).isEqualTo("2026-11-20T13:37:22");

        // priority 2＝主备（换指向后现值）：最近写者两肢俱全
        var backup = candidates.get(1);
        assertThat(backup.priority()).isEqualTo(2);
        assertThat(backup.modelName()).isEqualTo("deepseek-v4-flash-ga-261201");
        assertThat(backup.enabled()).isTrue();
        assertThat(backup.operatorId()).isEqualTo("700214");
        assertThat(backup.operatorName()).isEqualTo("运营·候选队列管理员");

        // priority 3＝停用行如实在清单（含停用行——启停过滤是装配语义，读面不剔除）＋第二通道
        var disabled = candidates.get(2);
        assertThat(disabled.priority()).isEqualTo(3);
        assertThat(disabled.providerKey()).isEqualTo("deepseek-2");
        assertThat(disabled.modelName()).isEqualTo("deepseek-v4-pro");
        assertThat(disabled.enabled()).isFalse();
        assertThat(disabled.updatedAt()).isEqualTo("2026-12-01T10:30:00");
    }

    @Test
    void given_prj066ErrorEnvelope_when_listCandidates_then_passThroughWithoutMapping() {
        // 未知键由 provider 裁决（admin 不预检 configKey 字符串路径参数）：HTTP 404 + 数字业务码
        // 4066（PRJ_066）+ message 原样
        assertUpstream(404, PRJ_066_ERROR_ENVELOPE, 4066, "模型配置不存在", "list");
    }

    // ========== 留痕读面（GET .../candidates/traces：四件对快照＋新增/删除痕 null 形＋移动/启停痕）==========

    @Test
    void given_configKey_when_listTraces_then_wireUrlMirrorsProviderContract() {
        String[] wireUrl = new String[1];
        var appService = AiplatformWireTestSupport.candidateAppServiceWithStubTransport(
                CANDIDATE_TRACES_ENVELOPE, wireUrl, new String[1]);

        appService.listTraces(CONFIG_KEY);

        // 寻址同清单读面（configKey 透传不预校验），留痕子路径 /traces 直挂候选路径下——留痕读面
        // 不要求配置存在（未知键空清单 200 非 404）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/model-configs/" + CONFIG_KEY + "/candidates/traces");
    }

    @Test
    void given_candidateTracesEnvelope_when_listTraces_then_sevenTracesBoundWithFourFormsAndChainCoherent() {
        var appService = AiplatformWireTestSupport.candidateAppServiceWithStubTransport(
                CANDIDATE_TRACES_ENVELOPE, new String[1], new String[1]);

        List<AiplatformModelConfigCandidateTraceResponse> traces = appService.listTraces(CONFIG_KEY);

        // 信封正确拆开——data 为裸 List（append-only 时间倒序，最近先）；七痕覆盖四形
        assertThat(traces).hasSize(7);

        // 首条（换指向·旧身份删除痕）：new 四件全 null——候选已出队列；old＝换指向前的主备身份
        var removed = traces.get(0);
        assertThat(removed.id()).isEqualTo("3920000007777777");
        assertThat(removed.oldPriority()).isEqualTo(2);
        assertThat(removed.oldProviderKey()).isEqualTo("deepseek");
        assertThat(removed.oldModelName()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(removed.oldEnabled()).isTrue();
        assertThat(removed.newPriority()).isNull();
        assertThat(removed.newProviderKey()).isNull();
        assertThat(removed.newModelName()).isNull();
        assertThat(removed.newEnabled()).isNull();
        assertThat(removed.operatorId()).isEqualTo("700214");
        assertThat(removed.operatorName()).isEqualTo("运营·候选队列管理员");
        assertThat(removed.operatedAt()).isEqualTo("2026-12-01T10:45:00");

        // 次条（换指向·新身份新增痕）：old 四件全 null——候选此前不在队列；new＝换指向后身份，
        // 与删除痕同刻同序 2（换指向即换身份：旧身份删除痕＋新身份新增痕两痕成对）
        var repointed = traces.get(1);
        assertThat(repointed.id()).isEqualTo("3920000006666666");
        assertThat(repointed.oldPriority()).isNull();
        assertThat(repointed.oldProviderKey()).isNull();
        assertThat(repointed.oldModelName()).isNull();
        assertThat(repointed.oldEnabled()).isNull();
        assertThat(repointed.newPriority()).isEqualTo(2);
        assertThat(repointed.newProviderKey()).isEqualTo("deepseek");
        assertThat(repointed.newModelName()).isEqualTo("deepseek-v4-flash-ga-261201");
        assertThat(repointed.newEnabled()).isTrue();
        assertThat(repointed.operatedAt()).isEqualTo(removed.operatedAt());
        assertThat(repointed.newPriority()).isEqualTo(removed.oldPriority());

        // 三条（启停痕）：同身份 priority 两侧同值、enabled true→false——行级启停前后可见
        var toggled = traces.get(2);
        assertThat(toggled.id()).isEqualTo("3920000005555555");
        assertThat(toggled.oldPriority()).isEqualTo(3);
        assertThat(toggled.newPriority()).isEqualTo(3);
        assertThat(toggled.oldProviderKey()).isEqualTo("deepseek-2");
        assertThat(toggled.newProviderKey()).isEqualTo("deepseek-2");
        assertThat(toggled.oldModelName()).isEqualTo("deepseek-v4-pro");
        assertThat(toggled.newModelName()).isEqualTo("deepseek-v4-pro");
        assertThat(toggled.oldEnabled()).isTrue();
        assertThat(toggled.newEnabled()).isFalse();
        assertThat(toggled.operatedAt()).isEqualTo("2026-12-01T10:30:00");

        // 四条（移动·补位痕）：同身份 enabled 两侧同值、priority 2→3——区间候选顺移补位各留同身份移动痕
        var shifted = traces.get(3);
        assertThat(shifted.id()).isEqualTo("3920000004444444");
        assertThat(shifted.oldPriority()).isEqualTo(2);
        assertThat(shifted.newPriority()).isEqualTo(3);
        assertThat(shifted.oldEnabled()).isTrue();
        assertThat(shifted.newEnabled()).isTrue();
        assertThat(shifted.oldModelName()).isEqualTo("deepseek-v4-pro");
        assertThat(shifted.operatedAt()).isEqualTo("2026-12-01T09:45:00");

        // 五条（移动·主动痕）：priority 3→2，与补位痕同刻——一次编排多痕按生成序逆序
        var moved = traces.get(4);
        assertThat(moved.id()).isEqualTo("3920000003333333");
        assertThat(moved.oldPriority()).isEqualTo(3);
        assertThat(moved.newPriority()).isEqualTo(2);
        assertThat(moved.oldModelName()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(moved.newModelName()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(moved.oldEnabled()).isTrue();
        assertThat(moved.newEnabled()).isTrue();
        assertThat(moved.operatedAt()).isEqualTo(shifted.operatedAt());

        // 六条（新增痕·追加队尾 3）：old 全 null——与五条主动移动痕的 old 链衔接（追加在 3、后移到 2）
        var appendedThird = traces.get(5);
        assertThat(appendedThird.id()).isEqualTo("3920000002222222");
        assertThat(appendedThird.oldPriority()).isNull();
        assertThat(appendedThird.oldEnabled()).isNull();
        assertThat(appendedThird.newPriority()).isEqualTo(3);
        assertThat(appendedThird.newModelName()).isEqualTo("deepseek-v4-flash-ga-261031");
        assertThat(appendedThird.newEnabled()).isTrue();
        assertThat(appendedThird.newModelName()).isEqualTo(moved.oldModelName());
        assertThat(appendedThird.newPriority()).isEqualTo(moved.oldPriority());

        // 七条（新增痕·追加队尾 2，最早）：old 全 null——与四条补位痕的 old 链衔接
        var appendedSecond = traces.get(6);
        assertThat(appendedSecond.id()).isEqualTo("3920000001111111");
        assertThat(appendedSecond.oldPriority()).isNull();
        assertThat(appendedSecond.oldProviderKey()).isNull();
        assertThat(appendedSecond.oldModelName()).isNull();
        assertThat(appendedSecond.oldEnabled()).isNull();
        assertThat(appendedSecond.newPriority()).isEqualTo(2);
        assertThat(appendedSecond.newProviderKey()).isEqualTo("deepseek-2");
        assertThat(appendedSecond.newModelName()).isEqualTo("deepseek-v4-pro");
        assertThat(appendedSecond.newEnabled()).isTrue();
        assertThat(appendedSecond.operatedAt()).isEqualTo("2026-12-01T09:15:00");
        assertThat(appendedSecond.newModelName()).isEqualTo(shifted.oldModelName());
    }

    // ========== 候选增（POST .../candidates：四件命令体——priority/enabled 装箱缺省保真，回执＝整队列）==========

    @Test
    void given_createCommandWithExplicitLimbs_when_addCandidate_then_wireUrlAndBodyMirrorProviderContract()
            throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.candidateAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, wireUrl, wireBody);

        // 插位到 2（既有候选顺移）＋显式启用：第二通道候选入队
        appService.addCandidate(CONFIG_KEY, new AiplatformModelConfigCandidateCreateCommand(
                "deepseek-2", "deepseek-flash", 2, true));

        // 出站 wire 形状逐字镜像 provider 契约：POST /api/backoffice/model-configs/{configKey}/candidates，
        // 命令体 {providerKey, modelName, priority, enabled} 四字段——逐字镜像
        // ModelConfigCandidateCreateCommand（字段序同 swagger），无增删
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/model-configs/" + CONFIG_KEY + "/candidates");
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly(
                "providerKey", "modelName", "priority", "enabled");
        assertThat(body.path("providerKey").asText()).isEqualTo("deepseek-2");
        assertThat(body.path("modelName").asText()).isEqualTo("deepseek-flash");
        assertThat(body.path("priority").asInt()).isEqualTo(2);
        assertThat(body.path("enabled").asBoolean()).isTrue();
    }

    @Test
    void given_createCommandWithDefaults_when_addCandidate_then_nullsSerializedPresentNotOmitted()
            throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.candidateAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, new String[1], wireBody);

        // 追加队尾（priority 缺省）＋provider 缺省启用（enabled 缺省）：两肢 null 出站——null 在场
        // 而非缺省（全局 Jackson 含 null，模型配置创建先例）；两肢装箱 Integer/Boolean 与 provider
        // 命令同型——原生类型会把 priority 缺省绑成 0（越界 400 PRJ_090）、enabled 缺省绑成 false
        //（入队即不参队），语义都反了
        appService.addCandidate(CONFIG_KEY, new AiplatformModelConfigCandidateCreateCommand(
                "deepseek-2", "deepseek-flash", null, null));

        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly(
                "providerKey", "modelName", "priority", "enabled");
        assertThat(body.path("providerKey").asText()).isEqualTo("deepseek-2");
        assertThat(body.path("modelName").asText()).isEqualTo("deepseek-flash");
        assertThat(body.path("priority").isNull()).isTrue();
        assertThat(body.path("enabled").isNull()).isTrue();
    }

    @Test
    void given_candidatesEnvelope_when_addCandidate_then_receiptBoundAsWholeQueue() {
        var appService = AiplatformWireTestSupport.candidateAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, new String[1], new String[1]);

        List<AiplatformModelConfigCandidateResponse> receipt = appService.addCandidate(CONFIG_KEY,
                new AiplatformModelConfigCandidateCreateCommand("deepseek-2", "deepseek-flash", null, null));

        // 回执＝整队列（provider 落库后重读同一视图——编排结果一次可见，区别于单对象回执）：
        // MODEL_CONFIG_CANDIDATE_LIST_TYPEREF 复用于写口；三候选按队列序，priority 1 镜像行在头
        assertThat(receipt).hasSize(3);
        assertThat(receipt.get(0).priority()).isEqualTo(1);
        assertThat(receipt.get(0).modelName()).isEqualTo("deepseek-flash");
        assertThat(receipt.get(0).operatorId()).isNull();
        assertThat(receipt.get(1).priority()).isEqualTo(2);
        assertThat(receipt.get(1).modelName()).isEqualTo("deepseek-v4-flash-ga-261201");
        assertThat(receipt.get(2).priority()).isEqualTo(3);
        assertThat(receipt.get(2).enabled()).isFalse();
        assertThat(receipt.get(2).operatorName()).isEqualTo("运营·候选队列管理员");
    }

    // ========== 候选改（PUT .../candidates/{priority}：寻址＝队列序，四件命令体序异于创建，四肢缺省保真）==========

    @Test
    void given_updateCommandWithExplicitLimbs_when_updateCandidate_then_wireUrlAndBodyMirrorProviderContract()
            throws Exception {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.candidateAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, wireUrl, wireBody);

        // 换指向＋启停＋移动三合一：队列序 2 的候选换到第二通道、停用、移到队头
        appService.updateCandidate(CONFIG_KEY, PRIORITY, new AiplatformModelConfigCandidateUpdateCommand(
                "deepseek-2", "deepseek-v4-pro", false, 1));

        // 出站 wire 形状逐字镜像 provider 契约：PUT .../candidates/{priority}（寻址＝队列序 int 路径
        // 参数），命令体 {providerKey, modelName, enabled, priority} 四字段——逐字镜像
        // ModelConfigCandidateUpdateCommand（字段序同 swagger：priority 在 enabled 之后，与创建
        // 命令体序不同，逐字镜像不归一）
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/model-configs/" + CONFIG_KEY
                        + "/candidates/" + PRIORITY);
        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly(
                "providerKey", "modelName", "enabled", "priority");
        assertThat(body.path("providerKey").asText()).isEqualTo("deepseek-2");
        assertThat(body.path("modelName").asText()).isEqualTo("deepseek-v4-pro");
        assertThat(body.path("enabled").asBoolean()).isFalse();
        assertThat(body.path("priority").asInt()).isEqualTo(1);
    }

    @Test
    void given_updateCommandWithDefaultedLimbs_when_updateCandidate_then_fourLimbsKeepCurrentOnWire()
            throws Exception {
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.candidateAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, new String[1], wireBody);

        // 只启停：providerKey/modelName/priority 缺省——null 出站在场（全局 Jackson 含 null）＝
        // 保持现值/原地不动，不臆造默认值（改是寻址动词缺省不动位，与创建的「缺省＝队尾」
        // 不同属）；原生类型会把 priority 缺省绑成 0（越界）、enabled 缺省绑成 false（误停用）
        appService.updateCandidate(CONFIG_KEY, PRIORITY, new AiplatformModelConfigCandidateUpdateCommand(
                null, null, false, null));

        var body = new ObjectMapper().readTree(wireBody[0]);
        assertThat(body.fieldNames()).toIterable().containsExactly(
                "providerKey", "modelName", "enabled", "priority");
        assertThat(body.path("providerKey").isNull()).isTrue();
        assertThat(body.path("modelName").isNull()).isTrue();
        assertThat(body.path("enabled").asBoolean()).isFalse();
        assertThat(body.path("priority").isNull()).isTrue();
    }

    @Test
    void given_candidatesEnvelope_when_updateCandidate_then_receiptBoundAsWholeQueue() {
        var appService = AiplatformWireTestSupport.candidateAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, new String[1], new String[1]);

        List<AiplatformModelConfigCandidateResponse> receipt = appService.updateCandidate(CONFIG_KEY, PRIORITY,
                new AiplatformModelConfigCandidateUpdateCommand(null, null, true, null));

        // 回执＝整队列（值面无动＝幂等回执不落痕亦回整队列）：启停痕落在新写者两肢
        assertThat(receipt).hasSize(3);
        assertThat(receipt.get(1).priority()).isEqualTo(PRIORITY);
        assertThat(receipt.get(1).enabled()).isTrue();
        assertThat(receipt.get(1).operatorId()).isEqualTo("700214");
        assertThat(receipt.get(2).updatedAt()).isEqualTo("2026-12-01T10:30:00");
    }

    // ========== 候选删（DELETE .../candidates/{priority}：DELETE 动词＋无请求体＋回执＝整队列而非 void）==========

    @Test
    void given_priority_when_deleteCandidate_then_wireUrlMirrorsProviderContractWithNoBodyAndQueueReceipt() {
        String[] wireUrl = new String[1];
        String[] wireBody = new String[1];
        var appService = AiplatformWireTestSupport.candidateAppServiceWithStubTransport(
                CANDIDATES_ENVELOPE, wireUrl, wireBody);

        List<AiplatformModelConfigCandidateResponse> receipt = appService.deleteCandidate(CONFIG_KEY, PRIORITY);

        // DELETE 动词唯一出口（openApiClient.delete 无 body 参数）、无请求体（wireBody 记 null——
        // stub delete 分支钉死）；寻址＝队列序 int 路径参数拼入 URL
        assertThat(wireUrl[0]).isEqualTo(
                "http://stub-aiplatform/api/backoffice/model-configs/" + CONFIG_KEY
                        + "/candidates/" + PRIORITY);
        assertThat(wireBody[0]).isNull();
        // 回执＝整队列 List（区别于模型配置删除口的 ApiResponse<Void>——队列压实结果一次可见）：
        // 证明 delete 分支同样按 MODEL_CONFIG_CANDIDATE_LIST_TYPEREF 反序列化
        assertThat(receipt).hasSize(3);
        assertThat(receipt.get(0).priority()).isEqualTo(1);
    }

    // ========== 错误族透传（PRJ_066/088/089/090/091/092/071/034 数字业务码，不映射）==========

    /** 候选配置字段不完整：HTTP 400 + 信封 code=4088（PRJ_088——增，providerKey/modelName 必填）。 */
    private static final String PRJ_088_ERROR_ENVELOPE = """
            {
              "code": 4088,
              "message": "候选配置字段不完整（providerKey/modelName 必填）",
              "data": null,
              "requestId": "req-cdk7m8",
              "errors": null
            }
            """;

    /** 该配置无此队列序的候选：HTTP 404 + 信封 code=4089（PRJ_089——改/删；占位符 {configKey}#{priority}）。 */
    private static final String PRJ_089_ERROR_ENVELOPE = """
            {
              "code": 4089,
              "message": "该配置无此队列序的候选：flash#9",
              "data": null,
              "requestId": "req-cdm9n1",
              "errors": null
            }
            """;

    /** 候选队列序越界：HTTP 400 + 信封 code=4090（PRJ_090——增 max＝队尾+1、改 max＝队长；占位符 {priority}（须为 1..{max} 的整数））。 */
    private static final String PRJ_090_ERROR_ENVELOPE = """
            {
              "code": 4090,
              "message": "候选队列序越界：9（须为 1..4 的整数）",
              "data": null,
              "requestId": "req-cdp2q3",
              "errors": null
            }
            """;

    /** 候选已在队列（身份重复）：HTTP 409 + 信封 code=4091（PRJ_091——增/改；占位符 {providerKey}:{modelName}）。 */
    private static final String PRJ_091_ERROR_ENVELOPE = """
            {
              "code": 4091,
              "message": "候选已在队列：deepseek:deepseek-flash（同通道×同模型的重复候选无备胎价值——换实际模型名或通道）",
              "data": null,
              "requestId": "req-cdr4s5",
              "errors": null
            }
            """;

    /** 最后一个候选不可删：HTTP 409 + 信封 code=4092（PRJ_092——删，配置供给定义非空）。 */
    private static final String PRJ_092_ERROR_ENVELOPE = """
            {
              "code": 4092,
              "message": "配置须保留至少一个候选（整队下线走配置停用，不删空供给定义）",
              "data": null,
              "requestId": "req-cds6t7",
              "errors": null
            }
            """;

    /** 所属通道不存在（换指向到未建行的通道）：HTTP 400 + 信封 code=4071（PRJ_071——增/改）。 */
    private static final String PRJ_071_ERROR_ENVELOPE = """
            {
              "code": 4071,
              "message": "配置所属的模型供应商通道不存在：kimi（先建通道行）",
              "data": null,
              "requestId": "req-cdt8u9",
              "errors": null
            }
            """;

    /** 操作者缺头（写操作必留痕——域面守卫拦）：HTTP 400 + 信封 code=4034（PRJ_034）。 */
    private static final String PRJ_034_ERROR_ENVELOPE = """
            {
              "code": 4034,
              "message": "操作者不能为空",
              "data": null,
              "requestId": "req-cdu1v2",
              "errors": null
            }
            """;

    @Test
    void given_prj092ErrorEnvelope_when_deleteCandidate_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.candidateAppServiceWithErrorTransport(
                409, PRJ_092_ERROR_ENVELOPE, new String[1]);

        // 最后一个候选不可删（配置供给定义非空——整队下线走配置停用不删空）：HTTP 409 + 数字
        // 业务码 4092（PRJ_092＝域码 4×1000＋92）+ provider message 原样——admin 不映射不翻译
        assertThatThrownBy(() -> appService.deleteCandidate(CONFIG_KEY, 1))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(409);
                    assertThat(upstream.envelopeCode()).isEqualTo(4092);
                    assertThat(upstream.getMessage())
                            .isEqualTo("配置须保留至少一个候选（整队下线走配置停用，不删空供给定义）");
                });
    }

    @Test
    void given_prj088ErrorEnvelope_when_addCandidate_then_passThroughWithoutMapping() {
        var appService = AiplatformWireTestSupport.candidateAppServiceWithErrorTransport(
                400, PRJ_088_ERROR_ENVELOPE, new String[1]);

        // 候选字段不完整（providerKey/modelName 必填——归 provider 写用例裁决，BFF 不代判）：
        // HTTP 400 + 数字业务码 4088（PRJ_088）
        assertThatThrownBy(() -> appService.addCandidate(CONFIG_KEY,
                new AiplatformModelConfigCandidateCreateCommand("deepseek", null, null, null)))
                .isInstanceOf(AiplatformUpstreamException.class)
                .satisfies(e -> {
                    var upstream = (AiplatformUpstreamException) e;
                    assertThat(upstream.httpStatus()).isEqualTo(400);
                    assertThat(upstream.envelopeCode()).isEqualTo(4088);
                    assertThat(upstream.getMessage()).isEqualTo("候选配置字段不完整（providerKey/modelName 必填）");
                });
    }

    @Test
    void given_prj089ErrorEnvelope_when_updateOrDeleteCandidate_then_passThroughWithoutMapping() {
        // 无此队列序（寻址＝队列序，admin 不预检 priority）：改/删同语义——HTTP 404 + 数字业务码
        // 4089（PRJ_089），message 带占位符实参 {configKey}#{priority}
        assertUpstream(404, PRJ_089_ERROR_ENVELOPE, 4089,
                "该配置无此队列序的候选：flash#9", "update", "delete");
    }

    @Test
    void given_prj090ErrorEnvelope_when_addOrUpdateCandidate_then_passThroughWithoutMapping() {
        // 队列序越界（增 max＝队尾+1 可取、改 max＝队长；缺省位由 provider 定）：增/改同语义
        // ——HTTP 400 + 数字业务码 4090（PRJ_090），message 带占位符实参 {priority}（须为 1..{max}）
        assertUpstream(400, PRJ_090_ERROR_ENVELOPE, 4090,
                "候选队列序越界：9（须为 1..4 的整数）", "add", "update");
    }

    @Test
    void given_prj091ErrorEnvelope_when_addOrUpdateCandidate_then_passThroughWithoutMapping() {
        // 候选已在队列（身份＝通道×实际模型名队列内唯一——同故障物理单元无备胎价值）：增/改
        // 同语义——HTTP 409 + 数字业务码 4091（PRJ_091），message 带占位符实参 {providerKey}:{modelName}
        assertUpstream(409, PRJ_091_ERROR_ENVELOPE, 4091,
                "候选已在队列：deepseek:deepseek-flash（同通道×同模型的重复候选无备胎价值——换实际模型名或通道）",
                "add", "update");
    }

    @Test
    void given_prj071ErrorEnvelope_when_addOrUpdateCandidate_then_passThroughWithoutMapping() {
        // 所属通道不存在（FK 裸错的读面化——先建通道行再挂候选）：增/改同语义——HTTP 400 +
        // 数字业务码 4071（PRJ_071）
        assertUpstream(400, PRJ_071_ERROR_ENVELOPE, 4071,
                "配置所属的模型供应商通道不存在：kimi（先建通道行）", "add", "update");
    }

    @Test
    void given_prj066ErrorEnvelope_when_threeWriteEndpoints_then_passThroughWithoutMapping() {
        // 未知键由 provider 裁决（admin 不预检 configKey）：增/改/删三写口同语义——HTTP 404 +
        // 数字业务码 4066（PRJ_066）。留痕读面不在族内（留痕读面不要求配置存在——未知键空清单
        // 200 非 404）；清单读面由 listCandidates 用例覆盖
        assertUpstream(404, PRJ_066_ERROR_ENVELOPE, 4066, "模型配置不存在", "add", "update", "delete");
    }

    @Test
    void given_prj034ErrorEnvelope_when_threeWriteEndpoints_then_passThroughWithoutMapping() {
        // 操作者缺头由 provider 域面守卫拦截（写操作必留痕，admin 不拦——透传断言即证据）：
        // 增/改/删三写口同语义——HTTP 400 + 数字业务码 4034（PRJ_034）
        assertUpstream(400, PRJ_034_ERROR_ENVELOPE, 4034, "操作者不能为空", "add", "update", "delete");
    }

    /**
     * 按端点族断言错误信封透传：HTTP 状态＋数字业务码＋message 原样。{@code endpoints} 取
     * {@code add}/{@code update}/{@code delete}/{@code list}。
     */
    private static void assertUpstream(
            int httpStatus, String errorEnvelope, int envelopeCode, String message, String... endpoints) {
        for (String endpoint : endpoints) {
            var appService = AiplatformWireTestSupport.candidateAppServiceWithErrorTransport(
                    httpStatus, errorEnvelope, new String[1]);

            Runnable invocation = switch (endpoint) {
                case "list" -> () -> appService.listCandidates("doubao-lite");
                case "add" -> () -> appService.addCandidate("doubao-lite",
                        new AiplatformModelConfigCandidateCreateCommand("kimi", "kimi-k2-261031", null, null));
                case "update" -> () -> appService.updateCandidate("doubao-lite", 9,
                        new AiplatformModelConfigCandidateUpdateCommand("kimi", "kimi-k2-261031", null, null));
                case "delete" -> () -> appService.deleteCandidate("doubao-lite", 9);
                default -> throw new IllegalArgumentException("未知端点族: " + endpoint);
            };

            assertThatThrownBy(invocation::run)
                    .as("数字业务码 %d 应经 %s 透传", envelopeCode, endpoint)
                    .isInstanceOf(AiplatformUpstreamException.class)
                    .satisfies(e -> {
                        var upstream = (AiplatformUpstreamException) e;
                        assertThat(upstream.httpStatus()).isEqualTo(httpStatus);
                        assertThat(upstream.envelopeCode()).isEqualTo(envelopeCode);
                        assertThat(upstream.getMessage()).isEqualTo(message);
                    });
        }
    }
}
