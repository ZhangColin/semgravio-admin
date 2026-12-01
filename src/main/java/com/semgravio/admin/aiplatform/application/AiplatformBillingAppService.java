package com.semgravio.admin.aiplatform.application;

import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingAdjustParamCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingBalanceAdjustCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingGrantCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingManualTopupCommand;
import com.semgravio.admin.aiplatform.application.dto.command.AiplatformBillingReselectSourceCommand;
import com.semgravio.admin.aiplatform.application.dto.response.AiplatformBillingActionResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingActionWireResponse;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingAdjustParamWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingBalanceAdjustWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingGrantWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingManualTopupWireRequest;
import com.semgravio.admin.aiplatform.application.dto.wire.AiplatformBillingReselectSourceWireRequest;
import com.semgravio.admin.aiplatform.infrastructure.AiplatformClient;
import org.springframework.stereotype.Service;

/**
 * aiplatform 账户运营域 BFF 应用服务——赠送/手动充值录入/余额调整/扣减源调整/计费运营参数调整
 * 五写口（父 spec #137 阶段 7，issue #144，镜像 aiplatform #535 计费⑤／ADR-0047「后台账户运营」）。
 * 账户与余额归 aiplatform business.billing 上下文——admin 不持余额、不做账、不校验账务规则，
 * 只做命令体北向→wire 逐字段映射与回执 wire→北向逐字段映射。
 *
 * <p>admin 作为 BFF 忠实透传：目标恰选其一、金额正负、凭证三字段必填、池是否已存在、扣减源码
 * 取值、参数键是否存在等守卫全归 provider 写用例裁决；错误经 {@link AiplatformClient} 统一翻译为
 * {@link AiplatformUpstreamException} 原样透传（BILL 域码 8：BILL_nnn→8nnn），本层不 try/catch。
 * 命令体可空肢在 wire 请求体上保真（null 在场，不臆造默认值）。操作者不在命令体——经框架
 * {@code RequestContext}→{@code X-User-Id/X-User-Name} 自动透传出站落痕，<strong>缺头落空
 * NULL</strong>（provider 账户运营面无操作者守卫，admin 同样不拦）。</p>
 *
 * @since 0.1.0
 */
@Service
public class AiplatformBillingAppService {

    private final AiplatformClient aiplatformClient;

    public AiplatformBillingAppService(AiplatformClient aiplatformClient) {
        this.aiplatformClient = aiplatformClient;
    }

    /**
     * 赠送（透传 aiplatform）——入账＋流水＋动作留痕三行同事务；目标账户与项目恰选其一（账户池
     * 为缺省去向；项目池入账即选定该项目扣减源——动作即选择）。回执＝动作回执六件。
     */
    public AiplatformBillingActionResponse grant(AiplatformBillingGrantCommand command) {
        return toAction(aiplatformClient.grant(new AiplatformBillingGrantWireRequest(
                command.accountId(), command.projectId(), command.amountFen(), command.note())));
    }

    /**
     * 手动充值录入（透传 aiplatform）——对公转账的仿凭证核验留痕：实到金额/到账时间/依据三字段
     * 必填（缺失 400 BILL_021，零副作用），核验字段随动作明细落痕；入账口径与赠送同（项目池入账
     * 即选源）。回执＝动作回执六件。
     */
    public AiplatformBillingActionResponse recordManualTopup(AiplatformBillingManualTopupCommand command) {
        return toAction(aiplatformClient.recordManualTopup(new AiplatformBillingManualTopupWireRequest(
                command.accountId(), command.projectId(), command.receivedAmountFen(),
                command.receivedAt(), command.evidence(), command.note())));
    }

    /**
     * 余额调整（透传 aiplatform）——平台故障退款返还与运营纠错的同载体：目标池必须已存在（404
     * BILL_022，调整不是入账）；调整额非零带符号（正＝补入/返还、负＝追回），原因必填。回执＝动作
     * 回执六件。
     */
    public AiplatformBillingActionResponse adjustBalance(AiplatformBillingBalanceAdjustCommand command) {
        return toAction(aiplatformClient.adjustBalance(new AiplatformBillingBalanceAdjustWireRequest(
                command.accountId(), command.projectId(), command.delta(), command.reason())));
    }

    /**
     * 扣减源调整（透传 aiplatform）——用户选错池的后台救济通道：覆盖既有选定＋操作者留痕（动作行落
     * 旧/新源快照）；源调整不动账，回执的流水/池/余额三件如实 null。{@code projectId} Long 路径参数
     * 透传不预校验。
     */
    public AiplatformBillingActionResponse reselectDeductionSource(
            Long projectId, AiplatformBillingReselectSourceCommand command) {
        return toAction(aiplatformClient.reselectDeductionSource(projectId,
                new AiplatformBillingReselectSourceWireRequest(command.source(), command.accountId())));
    }

    /**
     * 计费运营参数调整（透传 aiplatform）——全局折算率等参数的值调整：参数行 UPDATE 自带操作者留痕
     * （非 append-only），只影响此后结算（扣减行带快照不漂移）。回执 {@code data null}（信封即回执）。
     * {@code paramKey} 字符串路径参数透传不预校验（未知键 404 BILL_015）。
     */
    public void adjustParam(String paramKey, AiplatformBillingAdjustParamCommand command) {
        aiplatformClient.adjustParam(paramKey,
                new AiplatformBillingAdjustParamWireRequest(command.value()));
    }

    /** wire 动作回执 → 北向动作回执（四写口回执同形——逐字段直通，BFF 零推导）。 */
    private static AiplatformBillingActionResponse toAction(AiplatformBillingActionWireResponse wire) {
        return new AiplatformBillingActionResponse(
                wire.actionId(), wire.actionType(), wire.actionTypeName(),
                wire.entryId(), wire.poolId(), wire.balanceAfter());
    }
}
