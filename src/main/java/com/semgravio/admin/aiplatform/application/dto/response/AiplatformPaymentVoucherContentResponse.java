package com.semgravio.admin.aiplatform.application.dto.response;

/**
 * AI 平台付款凭证内容——北向出口载体（文件字节 + provider 响应头原值）。
 *
 * <p>二进制端点无 {@code ApiResponse} 信封（spec #102，照源码包范式——设计资产包端点已随
 * 设计线退役，先例措辞 #146 终检收口）：
 * provider 以真实媒体类型（application/pdf | image/png | image/jpeg）+
 * {@code Content-Disposition: attachment} 文件名出流，{@code contentType}/
 * {@code contentDisposition} 为 provider 响应头 <strong>raw 值</strong>原样透传
 * （不打解析、不重构文件名）；{@code content} 为全量缓冲的原始字节（内存中转、
 * 不落盘——provider 侧本身即 byte[] 缓冲出口，经 cartisan-openapi {@code download}
 * 保全）。</p>
 *
 * @since 0.1.0
 */
public record AiplatformPaymentVoucherContentResponse(

        /** 凭证文件原始字节（不做任何字符解码——PDF/图片二进制） */
        byte[] content,

        /** provider 的 Content-Type raw 值（application/pdf | image/png | image/jpeg） */
        String contentType,

        /** provider 的 Content-Disposition raw 值（attachment; filename="..."） */
        String contentDisposition
) {
}
