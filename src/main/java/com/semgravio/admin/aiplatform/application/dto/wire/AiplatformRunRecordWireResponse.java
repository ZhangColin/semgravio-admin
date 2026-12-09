package com.semgravio.admin.aiplatform.application.dto.wire;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * aiplatform 每场记录行的 wire 镜像——与 aiplatform {@code BackofficeRunRecordResponse}
 * （#677，规范 #668 G）字段名与声明序逐字对齐：一场生成/迭代的终态记录（工作总结或失败
 * 留账的载荷原样透出）。stats 为每场统计载荷原样（#677 之前的老档为 null，不伪装）；
 * ending 为载荷顶层结束方式原值（老档可能缺席为 null）；continued 为「之后有没有接着做」位。
 *
 * @param runId     场次标识（用户面 runId——与用量事件 run_id、SSE run 字段同源）
 * @param kind      记录种类编码（5=工作总结 8=失败留账）
 * @param kindName  记录种类中文名
 * @param createdAt 记录落库时刻（服务器本地时间）
 * @param ending    结束方式（载荷顶层原值；#677 之前的老档可能缺席为 null）
 * @param continued 之后有没有选「继续做完」并派发接着做（true=接着做了，null/false=没接着做）
 * @param stats     每场统计载荷原样（#683 后含 runType/platformVersion、#682 后含错误类别三键）
 */
public record AiplatformRunRecordWireResponse(
        String runId,
        int kind,
        String kindName,
        LocalDateTime createdAt,
        String ending,
        Boolean continued,
        Map<String, Object> stats) {
}
