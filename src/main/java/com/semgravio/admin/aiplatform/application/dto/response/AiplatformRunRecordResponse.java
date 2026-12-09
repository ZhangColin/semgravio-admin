package com.semgravio.admin.aiplatform.application.dto.response;

import java.time.LocalDateTime;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 每场记录行（BFF 北向出口）——逐字镜像 aiplatform {@code BackofficeRunRecordResponse}
 * （issue #147，镜像 provider #677）。一场生成/迭代的终态记录：工作总结（kind=5）或失败
 * 留账（kind=8）的载荷原样透出。
 */
public record AiplatformRunRecordResponse(
        @Schema(description = "场次标识（用户面 runId——与用量事件 run_id、SSE run 字段同源）",
                example = "6750001")
        String runId,
        @Schema(description = "记录种类编码：5=工作总结 8=失败留账", example = "5")
        int kind,
        @Schema(description = "记录种类中文名", example = "工作总结")
        String kindName,
        @Schema(description = "记录落库时刻（服务器本地时间）")
        LocalDateTime createdAt,
        @Schema(description = "结束方式（载荷顶层原值；#677 之前的老档可能缺席为 null）",
                example = "natural")
        String ending,
        @Schema(description = "之后有没有选「继续做完」并派发接着做（#671 continued 位——"
                + "true=接着做了，null/false=没接着做）",
                example = "true")
        Boolean continued,
        @Schema(description = "每场统计载荷原样（结束情况/用量/时间拆分/token 与费用/报错/"
                + "失控苗头/任务清单/之后——字段口径见 SSE 事件清单 closing.stats 节；"
                + "含 stats.runType 首建 generate 含「接着做」续场／迭代 fix、"
                + "stats.platformVersion 平台版本戳、stats.errorCategories 等 #682/#683 "
                + "新键；#677 之前的老档为 null，不伪装）",
                example = "{\"runType\":\"generate\",\"platformVersion\":\"e14b9c02\","
                        + "\"durationMs\":1146000,\"modelCalls\":42}")
        Map<String, Object> stats) {
}
