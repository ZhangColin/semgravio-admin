package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDate;
import java.util.List;

/**
 * aiplatform 错误类别聚合的 wire 镜像——与 aiplatform {@code BackofficeErrorSummaryResponse}
 * （#682 第一期）字段名与声明序逐字对齐：时间范围内跨项目按错误类别归总——行＝类别码
 * （总次数降序），每行携总次数／涉及项目数／恢复次数／错误关联白烧时间近似／按项目分布；
 * 另携未归类里排前的原始文案。老档（无 stats 或 #682 之前无类别键）不进本面（如实跳过，
 * 不读时猜）。
 *
 * @param from                   窗口起日（yyyy-MM-dd，闭区间；缺省解析——to 缺省＝今天、from 缺省＝to 往前 6 天）
 * @param to                     窗口止日（闭区间）
 * @param rows                   类别行（总次数降序；只含有类别数据的场次贡献的类别）
 * @param unclassifiedTopReasons 未归类错误里排前的原始文案（次数降序取前 10；没有未归类错误为空数组）
 */
public record AiplatformErrorSummaryWireResponse(
        LocalDate from,
        LocalDate to,
        List<CategoryRow> rows,
        List<TopReason> unclassifiedTopReasons) {

    /**
     * 单类别行：五项指标＋按项目分布。
     *
     * @param category       错误类别码（按来源机制的稳定码，跨场次同名同义）
     * @param count          总次数（窗口内各场 stats.errorCategories 同类合计）
     * @param projects       涉及项目数（出现该类别的不同项目个数）
     * @param recovered      恢复次数（错误后下一次调用即成功——归属该类别）
     * @param wastedMsApprox 错误关联白烧时间近似（毫秒）——各场「该类别次数×本场平均一轮耗时」合计
     * @param byProject      按项目分布（次数降序）
     */
    public record CategoryRow(
            String category,
            long count,
            int projects,
            long recovered,
            long wastedMsApprox,
            List<ProjectCount> byProject) {
    }

    /**
     * 单项目计数。
     *
     * @param projectId   项目 id
     * @param projectName 项目名（按项目 id 回查项目档案；项目缺档为 null，不报错——#755 加，issue #165）
     * @param count       该项目该类别次数
     */
    public record ProjectCount(
            Long projectId,
            String projectName,
            long count) {
    }

    /**
     * 未归类排前文案。
     *
     * @param tool   工具名
     * @param reason 原始错误文案（结果文本首行截 80——与 stats.errors 同口径）
     * @param count  窗口内合计次数
     */
    public record TopReason(
            String tool,
            String reason,
            long count) {
    }
}
