package com.semgravio.admin.aiplatform.infrastructure;

import java.util.List;
import java.util.Map;

import com.semgravio.admin.aiplatform.application.AiplatformCapabilityConfigAppService;
import com.semgravio.admin.aiplatform.application.AiplatformAgentConfigAppService;
import com.semgravio.admin.aiplatform.application.AiplatformAgentToolAppService;
import com.semgravio.admin.aiplatform.application.AiplatformBillingAppService;
import com.semgravio.admin.aiplatform.application.AiplatformContractAppService;
import com.semgravio.admin.aiplatform.application.AiplatformCostAppService;
import com.semgravio.admin.aiplatform.application.AiplatformFlywheelAppService;
import com.semgravio.admin.aiplatform.application.AiplatformKnowledgeAppService;
import com.semgravio.admin.aiplatform.application.AiplatformRunRecordAppService;
import com.semgravio.admin.aiplatform.application.AiplatformSafetyRecordAppService;
import com.semgravio.admin.aiplatform.application.AiplatformMaterialAppService;
import com.semgravio.admin.aiplatform.application.AiplatformProviderAccountAppService;
import com.semgravio.admin.aiplatform.application.AiplatformModelConfigAppService;
import com.semgravio.admin.aiplatform.application.AiplatformModelConfigCandidateAppService;
import com.semgravio.admin.aiplatform.application.AiplatformOrderAppService;
import com.semgravio.admin.aiplatform.application.AiplatformPaymentAppService;
import com.semgravio.admin.aiplatform.application.AiplatformProductionAppService;
import com.semgravio.admin.aiplatform.application.AiplatformPriceEntryAppService;
import com.semgravio.admin.aiplatform.application.AiplatformProjectAppService;
import com.semgravio.admin.aiplatform.application.AiplatformResourceAppService;
import com.semgravio.admin.aiplatform.application.AiplatformSkillAppService;
import com.semgravio.admin.aiplatform.application.AiplatformSedimentDraftAppService;
import com.semgravio.admin.aiplatform.application.AiplatformTimeBandRuleAppService;
import com.semgravio.admin.aiplatform.application.AiplatformUserAppService;
import com.semgravio.admin.aiplatform.application.AiplatformWorkbenchAppService;
import com.semgravio.admin.aiplatform.application.AiplatformWorkspaceAppService;
import com.cartisan.openapi.client.BinaryResponse;
import com.cartisan.openapi.client.OpenApiClient;
import com.cartisan.openapi.client.OpenApiClientException;
import com.cartisan.openapi.config.CartisanOpenapiProperties;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * aiplatform wire 契约测试共享脚手架——子类化 {@link OpenApiClient} 仅替换 HTTP 传输（先例
 * {@code PaymentWireTestSupport}）：用对齐 Spring Boot 默认的 {@link ObjectMapper} 反序列化给定的
 * aiplatform 信封 JSON，其余全真实（真实 {@link AiplatformClient} + 真实 Jackson 反序列化 +
 * 真实 AppService 映射）。唯一被替换的是网络传输——对 wire 反序列化契约无关（方法边界 mock
 * 会绕过反序列化路径，是已知反例）。{@code ObjectMapper} 对齐 Spring Boot 默认
 * （{@code FAIL_ON_UNKNOWN_PROPERTIES=false} + {@code JavaTimeModule}）。
 *
 * <p>供 {@code AiplatformAccountClientContractTest} / {@code AiplatformOrderClientContractTest} /
 * {@code AiplatformProjectClientContractTest} / {@code AiplatformWorkspaceClientContractTest} /
 * {@code AiplatformCostClientContractTest} / {@code AiplatformPriceEntryClientContractTest} /
 * {@code AiplatformMaterialClientContractTest} / {@code AiplatformSkillClientContractTest} /
 * {@code AiplatformAgentConfigClientContractTest} / {@code AiplatformAgentToolClientContractTest} /
 * {@code AiplatformContractClientContractTest}（#104 合同域）/
 * {@code AiplatformPaymentClientContractTest}（#106 付款核验域）/
 * {@code AiplatformProductionClientContractTest}（#107 生产承接域）/
 * {@code AiplatformProviderAccountClientContractTest}（#110 供应商账号域——spec #101 B 批）/
 * {@code AiplatformModelConfigClientContractTest}（#138 模型配置域——#137 阶段 1，整体替换
 * #111 B2 模型档位域 {@code /model-tiers} 旧路径六端点）/
 * {@code AiplatformResourceClientContractTest}（issue #128「资源面」——aiplatform #489
 * 资源大盘＋手动清扫）/
 * {@code AiplatformTimeBandRuleClientContractTest}（issue #130「时段规则」——aiplatform
 * #497 清单/开行/原子改窗/停用四端点，改窗回执 closed/opened 双段）复用；
 * 后续域 {@code *ContractTest} 沿用本脚手架扩展（各域 AppService 重载）。</p>
 *
 * @since 0.1.0
 */
final class AiplatformWireTestSupport {

    private AiplatformWireTestSupport() {
    }

    /**
     * 订单域版 {@link #accountAppServiceWithStubTransport}——{@code get}（清单/详情）走真实
     * {@link TypeReference} 反序列化，{@code download}（源码包）返回给定 {@link BinaryResponse}：
     * 二进制无反序列化路径，stub 只需保全字节与响应头。
     */
    static AiplatformOrderAppService orderAppServiceWithStubTransport(
            String envelopeBody, BinaryResponse downloadStub, String[] wireUrlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public BinaryResponse download(String url) {
                wireUrlSink[0] = url;
                return downloadStub;
            }
        };
        return new AiplatformOrderAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 订单域版 {@link #accountAppServiceWithErrorTransport}——{@code get}/{@code download}/
     * {@code post} 都始终抛 {@link OpenApiClientException}（框架对 ≥400 的行为复刻：download 的
     * 错误信封在 body 里、以 UTF-8 解码后入异常；写路径三操作的错误信封同读口）。
     */
    static AiplatformOrderAppService orderAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public BinaryResponse download(String url) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformOrderAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 订单域<strong>写路径</strong>版 {@link #orderAppServiceWithStubTransport}——报价/取消/
     * 重试归档走 {@code post}（前两者带命令体、重试归档 null body），按真实 {@code TypeReference}
     * 反序列化；post 额外把命令体按<strong>生产 mapper 口径</strong>序列化进 wireBodySink（出站
     * JSON 形状断言——OpenApiClient 序列化在其 sendWithBody 内部，传输替换于 post 方法边界会
     * 绕过它，故在 stub 里用对齐生产的 mapper 补打这一 seam；null body 原样记 null——钉死
     * 重试归档无请求体契约）。{@code get}/{@code download} 沿用读路径版语义（写测试不触达）。
     */
    static AiplatformOrderAppService orderWriteAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        // cartisan-web 生产 ObjectMapper 对 Long/long 注册 ToStringSerializer（JacksonConfiguration
        // serializerByType，与 BigDecimal WRITE_BIGDECIMAL_AS_PLAIN 同一全局配置）——报价命令体的
        // amount（Long 分）出站为 JSON string，断言须对齐生产口径，而非 Spring Boot 默认（JSON 数字）
        ObjectMapper commandBodyMapper = bootDefaultMapper().registerModule(new SimpleModule()
                .addSerializer(Long.class, ToStringSerializer.instance)
                .addSerializer(Long.TYPE, ToStringSerializer.instance));
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public BinaryResponse download(String url) {
                throw new UnsupportedOperationException("写路径契约测试不触达 download");
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : commandBodyMapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformOrderAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 项目域版 {@link #accountAppServiceWithStubTransport}——读口（清单/详情/对话史/PRD/版本
     * 列表/版本详情/文件树/文件内容）全走 {@code get}，按真实 {@link TypeReference} 反序列化
     * （文件包走 download 版重载）。
     */
    static AiplatformProjectAppService projectAppServiceWithStubTransport(String envelopeBody, String[] wireUrlSink) {
        return projectAppServiceWithStubTransport(envelopeBody, null, wireUrlSink);
    }

    /**
     * 项目域文件包版（订单域 {@link #orderAppServiceWithStubTransport} 同款，issue #71）——读口
     * 走真实 {@code TypeReference} 反序列化，{@code download}（文件包）返回给定
     * {@link BinaryResponse}：二进制无反序列化路径，stub 只需保全字节与响应头。
     */
    static AiplatformProjectAppService projectAppServiceWithStubTransport(
            String envelopeBody, BinaryResponse downloadStub, String[] wireUrlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public BinaryResponse download(String url) {
                wireUrlSink[0] = url;
                return downloadStub;
            }
        };
        return new AiplatformProjectAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 项目域「保持运行」开关写口版（#740/#741，issue #159）——读口 {@code get} 与写口
     * {@code put} 均按真实 {@link TypeReference} 反序列化；put 把命令体序列化进 wireBodySink
     * （出站 JSON 形状断言——同技能指派/智能体配置先例），wire URL 记入 wireUrlSink。
     */
    static AiplatformProjectAppService keepRunningProjectAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformProjectAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 项目域「保持运行」开关写口错误版（issue #159）——{@code put} 始终抛
     * {@link OpenApiClientException}（框架对 ≥400 的行为复刻：PRJ_109~112／PRJ_001 信封透传）。
     */
    static AiplatformProjectAppService keepRunningProjectAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformProjectAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 项目域版 {@link #accountAppServiceWithErrorTransport}——{@code get} 与 {@code download}
     * 都始终抛 {@link OpenApiClientException}（框架对 ≥400 的行为复刻：文件包的错误信封在
     * body 里、同读口）。
     */
    static AiplatformProjectAppService projectAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public BinaryResponse download(String url) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformProjectAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 沙箱域版 {@link #accountAppServiceWithStubTransport}——读口（清单/详情）走 {@code get}、
     * 四干预动作（唤醒/休眠/重建/封存）走 {@code post}（无请求体），均按真实 {@link TypeReference}
     * 反序列化；post 的 wire URL 记入 wireUrlSink 后复用同一 sink（读写同域断言各自调用）。
     */
    static AiplatformWorkspaceAppService workspaceAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformWorkspaceAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 沙箱域版 {@link #accountAppServiceWithErrorTransport}——{@code get} 与 {@code post} 都始终抛
     * {@link OpenApiClientException}（框架对 ≥400 的行为复刻：四动作的错误信封同读口）。
     */
    static AiplatformWorkspaceAppService workspaceAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformWorkspaceAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 一键回收版（issue #129，aiplatform #490——项目级/工作区级 reclaim 同形回执、均走
     * {@code post} 无请求体），按真实 {@link TypeReference} 反序列化；post 的 wireBodySink
     * 原样记 null（钉死回收无请求体契约——同沙箱动作/手动清扫先例）；返回项目域 AppService
     * （项目级 reclaim 经其出口）。
     */
    static AiplatformProjectAppService reclaimProjectAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformProjectAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 一键回收版（issue #129，aiplatform #490）——工作区级 reclaim 经沙箱域 AppService 出口；
     * 余同 {@link #reclaimProjectAppServiceWithStubTransport}。
     */
    static AiplatformWorkspaceAppService reclaimWorkspaceAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformWorkspaceAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 一键回收版 {@link #accountAppServiceWithErrorTransport}（issue #129）——{@code post} 始终抛
     * {@link OpenApiClientException}（框架对 ≥400 的行为复刻：项目不存在 404 PRJ_001、工作区
     * 不存在〔含畸形 id〕404 WSP_001、销毁自身失败 500——未成不留痕可重试）；经项目域 AppService
     * 出口。
     */
    static AiplatformProjectAppService reclaimProjectAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformProjectAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 一键回收版（issue #129）——工作区级 reclaim 错误信封经沙箱域 AppService 出口；
     * 余同 {@link #reclaimProjectAppServiceWithErrorTransport}。
     */
    static AiplatformWorkspaceAppService reclaimWorkspaceAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformWorkspaceAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 成本域版 {@link #accountAppServiceWithStubTransport}——四读口（总览/unpriced/项目成本清单/
     * 单项目下钻）全走 {@code get}，按真实 {@link TypeReference} 反序列化。
     */
    static AiplatformCostAppService costAppServiceWithStubTransport(String envelopeBody, String[] wireUrlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformCostAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 成本域版 {@link #accountAppServiceWithErrorTransport}——{@code get} 始终抛
     * {@link OpenApiClientException}（框架对 ≥400 的行为复刻）。
     */
    static AiplatformCostAppService costAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformCostAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 单价表域版 {@link #accountAppServiceWithStubTransport}——清单走 {@code get}、改价/停用走
     * {@code post}（改价带命令体、停用 null body），均按真实 {@link TypeReference} 反序列化；
     * post 额外把命令体按<strong>生产 mapper 口径</strong>序列化进 wireBodySink（出站 JSON 形状
     * 断言——OpenApiClient 序列化在其 sendWithBody 内部，传输替换于 post 方法边界会绕过它，
     * 故在 stub 里用对齐生产的 mapper 补打这一 seam；null body 原样记 null）。
     */
    static AiplatformPriceEntryAppService priceEntryAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        // cartisan-web 生产 ObjectMapper 启用 WRITE_BIGDECIMAL_AS_PLAIN（JacksonConfiguration：
        // BigDecimal 禁科学计数）——出站命令体序列化断言须对齐生产口径，而非 Spring Boot 默认
        ObjectMapper commandBodyMapper = bootDefaultMapper()
                .enable(JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN);
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : commandBodyMapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformPriceEntryAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 单价表域版 {@link #accountAppServiceWithErrorTransport}——{@code get} 与 {@code post} 都始终抛
     * {@link OpenApiClientException}（框架对 ≥400 的行为复刻：改价/停用的错误信封同读口）。
     */
    static AiplatformPriceEntryAppService priceEntryAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformPriceEntryAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 知识素材域版 {@link #accountAppServiceWithStubTransport}——清单/详情走 {@code get}、
     * 停用/启用走 {@code post}（null body）、删除走 {@code delete}（cartisan-boot#33，无 body
     * 参数——DELETE 动词唯一出口），均按真实 {@link TypeReference} 反序列化；post 额外把命令体
     * 序列化进 wireBodySink（null body 原样记 null——钉死两治理动作无请求体契约）。
     */
    static AiplatformMaterialAppService materialAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T delete(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformMaterialAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 知识素材域版 {@link #accountAppServiceWithErrorTransport}——{@code get}/{@code post}/
     * {@code delete} 都始终抛 {@link OpenApiClientException}（框架对 ≥400 的行为复刻：
     * 三治理动作与读口的错误信封同形）。
     */
    static AiplatformMaterialAppService materialAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T delete(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformMaterialAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 技能管理域版 {@link #accountAppServiceWithStubTransport}（#247 技能线 T1）——清单/详情
     * 两读口全走 {@code get}，按真实 {@code TypeReference} 反序列化。
     */
    static AiplatformSkillAppService skillAppServiceWithStubTransport(String envelopeBody, String[] wireUrlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformSkillAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 技能管理域版 {@link #accountAppServiceWithErrorTransport}——{@code get} 始终抛
     * {@link OpenApiClientException}（框架对 ≥400 的行为复刻：详情 404 SKL_001 与读口同形）。
     */
    static AiplatformSkillAppService skillAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformSkillAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 技能管理域<strong>写路径</strong>版（#248 技能线 T2，issue #81）——安装走 {@code post}
     * （带命令体）、停用/启用走 {@code post}（null body）、卸载走 {@code delete}（无 body 参数
     * ——DELETE 动词唯一出口），均按真实 {@code TypeReference} 反序列化；post 把命令体序列化进
     * wireBodySink（null body 原样记 null——钉死两启停动作无请求体契约）、delete 入口把
     * wireBodySink 记 null（DELETE 无 body——出站动词形状断言的对照面）。
     */
    static AiplatformSkillAppService skillWriteAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T delete(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                wireBodySink[0] = null;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformSkillAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 技能管理域<strong>卸载动词钉死</strong>版（issue #81 验收：DELETE 动词不可替代）——
     * {@code delete} 正常反序列化，{@code get}/{@code post} 直接抛 {@link AssertionError}
     * （Error 不经 {@code AiplatformClient} 的 OpenApiClientException catch，测试即失败）：
     * 卸载若误用 get/post 出站，本 stub 即刻失败钉死动词契约。
     */
    static AiplatformSkillAppService skillDeleteOnlyAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                throw new AssertionError("卸载必须走 DELETE 动词（openApiClient.delete），误用了 GET: " + url);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                throw new AssertionError("卸载必须走 DELETE 动词（openApiClient.delete），误用了 POST: " + url);
            }

            @Override
            public <T> T delete(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformSkillAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 技能管理域写路径版 {@link #skillAppServiceWithErrorTransport}——{@code get}/{@code post}/
     * {@code delete} 都始终抛 {@code OpenApiClientException}（框架对 ≥400 的行为复刻：安装
     * fail-fast 失败族 SKL_002–SKL_009 与读口错误信封同形）。
     */
    static AiplatformSkillAppService skillWriteAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T delete(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformSkillAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 技能管理域<strong>槽位指派</strong>版（#249 技能线 T3，issue #82）——读面走 {@code get}、
     * 整包替换写走 {@code put}（带命令体——{@code OpenApiClient.put} 与 {@code post} 同走
     * sendWithBody 序列化路径），均按真实 {@code TypeReference} 反序列化；put 把命令体序列化进
     * wireBodySink（出站 JSON 形状断言——序列化在 OpenApiClient 内部、方法边界替换传输会绕过
     * 它，故在 stub 里用对齐 mapper 口径补打这一 seam；skillIds 为 List&lt;String&gt;，无
     * Long/BigDecimal 特殊口径，boot 默认 mapper 即生产口径）。
     */
    static AiplatformSkillAppService skillAssignAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformSkillAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 技能管理域槽位指派版 {@link #skillAppServiceWithErrorTransport}——{@code get} 与
     * {@code put} 都始终抛 {@code OpenApiClientException}（框架对 ≥400 的行为复刻：未知槽位
     * SKL_010、内置柄不可指派 SKL_011、操作者缺头 SKL_009 与读口错误信封同形）。
     */
    static AiplatformSkillAppService skillAssignAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformSkillAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 技能管理域<strong>显式更新＋留痕读面</strong>版（#250 技能线 T4，issue #83）——更新写
     * 走 {@code post}（带命令体 {@code {sourcePackage}}）、留痕读面走 {@code get}，均按真实
     * {@code TypeReference} 反序列化；post 把命令体序列化进 wireBodySink（出站 JSON 形状断言
     * ——sourcePackage 为 String 无特殊口径，boot 默认 mapper 即生产口径），get 不触达
     * wireBodySink（留痕读面查询参数在 URL 上）。
     */
    static AiplatformSkillAppService skillUpdateAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformSkillAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 技能管理域显式更新版 {@link #skillAppServiceWithErrorTransport}——{@code post}（更新写）
     * 与 {@code get}（留痕读面）都始终抛 {@code OpenApiClientException}（框架对 ≥400 的行为
     * 复刻：更新失败族 SKL_004/005/007/009/012/013/014 与读口错误信封同形）。
     */
    static AiplatformSkillAppService skillUpdateAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformSkillAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 沉淀草稿「数据标注」域版的 get＋post 双口 stub 传输（issue #124，aiplatform #464；形制
     * 同技能域各版——原技能草稿面版随 #140 退役删除）——标注队列/详情两读口走 {@code get}、激活走
     * {@code post}（<strong>无命令体</strong>——null body 发空 body，同启停先例）、拒绝/改标签走
     * {@code post}（带单字段命令体 {@code {reason}}／{@code {kind}}），均按真实
     * {@code TypeReference} 反序列化；post 把命令体序列化进 wireBodySink（null body
     * 原样记 null——钉死激活无请求体契约）。
     */
    static AiplatformSedimentDraftAppService sedimentDraftAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformSedimentDraftAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 沉淀草稿「数据标注」域版的 get＋post 双口错误传输（issue #124）
     * ——{@code get} 与 {@code post} 都始终抛 {@code OpenApiClientException}（框架对 ≥400
     * 的行为复刻：KNW_006/008/009/010/011/012 错误族与读口错误信封同形）。
     */
    static AiplatformSedimentDraftAppService sedimentDraftAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformSedimentDraftAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 「资源面」版（issue #128，aiplatform #489——resources/overview 大盘读口走 {@code get}、
     * resources/sweep 手动清扫走 {@code post} 无请求体），均按真实 {@code TypeReference}
     * 反序列化；post 的 wireBodySink 原样记 null（钉死清扫无请求体契约——同重试归档先例）。
     */
    static AiplatformResourceAppService resourceAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformResourceAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 「资源面」版 {@link #accountAppServiceWithErrorTransport}——{@code get} 与 {@code post}
     * 都始终抛 {@link OpenApiClientException}（框架对 ≥400 的行为复刻：sweep 的 WSP_002
     * 与读口错误信封同形）。
     */
    static AiplatformResourceAppService resourceAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformResourceAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 「时段规则」域版（issue #130，aiplatform #497——清单读口走 {@code get} 分页信封、
     * 开行/改窗写口走 {@code post} 带命令体、停用写口走 {@code post} 无请求体），均按真实
     * {@code TypeReference} 反序列化；post 的 wireBodySink 原样记序列化后命令体（开行/改窗
     * 出站 JSON 形状断言）或 null（钉死停用无请求体契约——同沙箱动作/手动清扫先例）。
     */
    static AiplatformTimeBandRuleAppService timeBandRuleAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformTimeBandRuleAppService(
                new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 「时段规则」域版 {@link #accountAppServiceWithErrorTransport}——{@code get} 与
     * {@code post} 都始终抛 {@link OpenApiClientException}（框架对 ≥400 的行为复刻：
     * METER_013/014/015/016/008 错误信封与读口错误同形）。
     */
    static AiplatformTimeBandRuleAppService timeBandRuleAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformTimeBandRuleAppService(
                new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 智能体配置域版（#251 技能线 T5，issue #84；#366 边缘调用点收编 issue #112 B3；#714／
     * #669 内容安全审核开关＋生成上限，issue #155——edge 三端点同域复用）——两座读面/留痕
     * 读面/边缘读面/边缘留痕读面走 {@code get}、两座全量写/边缘配置写走 {@code put}（带
     * 命令体——两座 {@code {systemPrompt, modelConfigKey, webSearchEnabled, fetchUrlEnabled,
     * safetyCheckEnabled, roundsLimit, durationLimitMinutes, promptTokensLimit}}〔开关三件
     * 装箱 Boolean、生成上限三件 BigDecimal 与 provider 命令同型〕、边缘
     * {@code {modelConfigKey}} 单字段窄形不变；{@code OpenApiClient.put} 与 {@code post}
     * 同走 sendWithBody 序列化路径），均按真实 {@code TypeReference} 反序列化；put 把命令体
     * 序列化进 wireBodySink（出站 JSON 形状断言——字段 String/Boolean/BigDecimal，无 Long
     * 特殊口径，boot 默认 mapper 即生产口径；Boolean 装箱开关、可空 BigDecimal 与 null 出站
     * 在场——provider 缺省/清空回落语义的全局 Jackson 含 null 证据）。
     */
    static AiplatformAgentConfigAppService agentConfigAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformAgentConfigAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 智能体配置域版 {@link #accountAppServiceWithErrorTransport}——{@code get} 与
     * {@code put} 都始终抛 {@code OpenApiClientException}（框架对 ≥400 的行为复刻：
     * 未知键 PRJ_033/PRJ_064、操作者缺头 PRJ_034、档位键即时校验 PRJ_074/075 与读口
     * 错误信封同形）。
     */
    static AiplatformAgentConfigAppService agentConfigAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformAgentConfigAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 工具面域版（#252 技能线 T6，issue #85）——清单读面走 {@code get}、增强工具开关走
     * {@code put}（带命令体 {@code {enabled}}——{@code OpenApiClient.put} 与 {@code post}
     * 同走 sendWithBody 序列化路径），均按真实 {@code TypeReference} 反序列化；put 把命令体
     * 序列化进 wireBodySink（出站 JSON 形状断言——enabled 为 Boolean 装箱无 Long/BigDecimal
     * 特殊口径，boot 默认 mapper 即生产口径；null 出站在场——provider 缺目标态 PRJ_037 判定
     * 的全局 Jackson 含 null 证据）。
     */
    static AiplatformAgentToolAppService agentToolAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformAgentToolAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 工具面域版 {@link #accountAppServiceWithErrorTransport}——{@code get} 与
     * {@code put} 都始终抛 {@link OpenApiClientException}（框架对 ≥400 的行为复刻：
     * 未知名 PRJ_035、骨架锁死 PRJ_036、缺目标态 PRJ_037、操作者缺头 PRJ_034 与读口
     * 错误信封同形）。
     */
    static AiplatformAgentToolAppService agentToolAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformAgentToolAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 合同域版（issue #104，spec #102 A 批 A1）——清单/详情两读口走 {@code get}、创建重建走
     * {@code post}（<strong>无请求体</strong>——null body 发空 body，同重试归档先例），均按真实
     * {@code TypeReference} 反序列化；post 的 wire URL 记入 wireUrlSink 后复用同一 sink
     * （读写同域断言各自调用）。
     */
    static AiplatformContractAppService contractAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformContractAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 合同域版 {@link #accountAppServiceWithErrorTransport}——{@code get} 与 {@code post} 都始终抛
     * {@link OpenApiClientException}（框架对 ≥400 的行为复刻：ORD_020/021/024/025/026 与读口
     * 错误信封同形）。
     */
    static AiplatformContractAppService contractAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformContractAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 合同域<strong>写路径</strong>版（创建重建 issue #104＋六态推进写口 issue #105 A2）——
     * post 按真实 {@code TypeReference} 反序列化并把命令体记入 wireBodySink（创建重建
     * <strong>无请求体</strong>——null body 原样记 null，钉死只读路径参数的契约，同重试归档
     * 先例；六写口带命令体——String/Integer 字段无 Long/BigDecimal 特殊口径，boot 默认
     * mapper 即生产口径）；get 沿用读路径版语义（写测试不触达，但 stub 保完整形制）。
     */
    static AiplatformContractAppService contractWriteAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformContractAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 付款核验域版（issue #106，spec #102 A 批 A3）——{@code get}（计划详情）走真实
     * {@code TypeReference} 反序列化，{@code download}（凭证内容）返回给定 {@link BinaryResponse}
     * （二进制无反序列化路径，stub 只需保全字节与响应头——同订单域源码包版语义），
     * {@code post}（节点录入/核验/打回三写口）按真实 {@code TypeReference} 反序列化并把命令体按
     * <strong>生产 mapper 口径</strong>序列化进 wireBodySink（订单写路径版同款 seam——节点金额/
     * 实到金额为 Long 分，出站 JSON string，断言须对齐生产口径）。
     */
    static AiplatformPaymentAppService paymentAppServiceWithStubTransport(
            String envelopeBody, BinaryResponse downloadStub, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        // cartisan-web 生产 ObjectMapper 对 Long/long 注册 ToStringSerializer（JacksonConfiguration
        // serializerByType，与 BigDecimal WRITE_BIGDECIMAL_AS_PLAIN 同一全局配置）——付款命令体的
        // amount/actualAmount（Long 分）出站为 JSON string，对齐订单写路径版 commandBodyMapper
        ObjectMapper commandBodyMapper = bootDefaultMapper().registerModule(new SimpleModule()
                .addSerializer(Long.class, ToStringSerializer.instance)
                .addSerializer(Long.TYPE, ToStringSerializer.instance));
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public BinaryResponse download(String url) {
                wireUrlSink[0] = url;
                return downloadStub;
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : commandBodyMapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformPaymentAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 付款核验域版 {@link #accountAppServiceWithErrorTransport}——{@code get}/{@code download}/
     * {@code post} 都始终抛 {@link OpenApiClientException}（框架对 ≥400 的行为复刻：计划
     * ORD_036、节点 ORD_037、状态守卫 ORD_038、录入校验 ORD_039/041/042、凭证 ORD_045、
     * 重录窗口 ORD_044 与读口错误信封同形；download 的错误信封在 body 里）。
     */
    static AiplatformPaymentAppService paymentAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public BinaryResponse download(String url) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformPaymentAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 生产承接域版（issue #107，spec #102 A 批 A4）——{@code get}（承接详情）与 {@code post}
     * （信息更新/推进/需用户补充三写口）都按真实 {@code TypeReference} 反序列化，命令体按
     * 生产 mapper 口径序列化进 wireBodySink。命令字段全 String/LocalDateTime/boolean——
     * <strong>无 Long 金额特殊口径</strong>（区别于付款域版的 ToStringSerializer 注册），
     * boot 默认 mapper 即生产口径（合同写路径版同款）。
     */
    static AiplatformProductionAppService productionAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformProductionAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 生产承接域版 {@link #accountAppServiceWithErrorTransport}——{@code get}/{@code post}
     * 都始终抛 {@link OpenApiClientException}（框架对 ≥400 的行为复刻：无承接 PRJ_055、
     * 状态守卫 PRJ_056、依据 PRJ_057、超长 PRJ_058、操作者 PRJ_059、项目 PRJ_001 与读口
     * 错误信封同形）。
     */
    static AiplatformProductionAppService productionAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformProductionAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 供应商账号域版（issue #110 B1，spec #101 B 批）——四动词全形制：清单/单行/留痕读面走
     * {@code get}、创建走 {@code post}（带命令体）、远端清单拉取走 {@code post}
     * （<strong>无请求体</strong>——null body 原样记 null，钉死只读探测动作无请求体契约，
     * 同重试归档先例）、更新走 {@code put}（带命令体——{@code OpenApiClient.put} 与
     * {@code post} 同走 sendWithBody 序列化路径）、删除走 {@code delete}（无 body——
     * DELETE 动词唯一出口），均按真实 {@code TypeReference} 反序列化；post/put 把命令体
     * 序列化进 wireBodySink（出站 JSON 形状断言——字段全 String/Boolean，无 Long/
     * BigDecimal 特殊口径，boot 默认 mapper 即生产口径；缺省肢 null 出站在场＝保持现值
     * 语义的全局 Jackson 含 null 证据）。
     */
    static AiplatformProviderAccountAppService providerAccountAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T delete(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                wireBodySink[0] = null;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformProviderAccountAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 供应商账号域版 {@link #accountAppServiceWithErrorTransport}——{@code get}/{@code post}/
     * {@code put}/{@code delete} 都始终抛 {@link OpenApiClientException}（框架对 ≥400 的
     * 行为复刻：404 PRJ_065、409 PRJ_067/072、400 PRJ_069/034/076、502 PRJ_077 与读口
     * 错误信封同形）。
     */
    static AiplatformProviderAccountAppService providerAccountAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T delete(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformProviderAccountAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 模型配置域版（issue #138，#137 阶段 1——替换 #111 B2 模型档位域）——四动词全形制：
     * 清单/单行/留痕读面走 {@code get}、创建走 {@code post}（带命令体）、更新走 {@code put}
     * （带命令体——{@code OpenApiClient.put} 与 {@code post} 同走 sendWithBody 序列化路径）、
     * 删除走 {@code delete}（无 body——DELETE 动词唯一出口），均按真实 {@code TypeReference}
     * 反序列化；post/put 把命令体序列化进 wireBodySink（出站 JSON 形状断言——字段全
     * String/Boolean，无 Long/BigDecimal 特殊口径，boot 默认 mapper 即生产口径；displayName
     * null 出站在场＝终态清空回落语义键、enabled/thinkingEnabled null 出站在场＝保持现值
     * 语义的全局 Jackson 含 null 证据）。
     */
    static AiplatformModelConfigAppService modelConfigAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T delete(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                wireBodySink[0] = null;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformModelConfigAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 模型配置域版 {@link #accountAppServiceWithErrorTransport}——{@code get}/{@code post}/
     * {@code put}/{@code delete} 都始终抛 {@link OpenApiClientException}（框架对 ≥400 的
     * 行为复刻：404 PRJ_066、409 PRJ_068/073、400 PRJ_070/071/034 与读口错误信封同形）。
     */
    static AiplatformModelConfigAppService modelConfigAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T delete(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformModelConfigAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 候选队列版（issue #139，#137 阶段 2——模型配置子资源，镜像 provider #559）——四动词全形制：
     * 清单/留痕读面走 {@code get}、增走 {@code post}（带命令体）、改走 {@code put}（带命令体）、
     * 删走 {@code delete}（无 body），均按真实 {@code TypeReference} 反序列化；post/put 把命令体
     * 序列化进 wireBodySink（出站 JSON 形状断言——字段全 String/Integer/Boolean，无 Long/
     * BigDecimal 特殊口径，boot 默认 mapper 即生产口径；priority Integer 装箱 null 出站在场＝
     * 缺省追加队尾/原地、enabled Boolean 装箱 null 出站在场＝provider 缺省/保持现值的全局
     * Jackson 含 null 证据）。<strong>四端点回执同形＝整队列</strong>（删除口亦回 List——
     * 区别于模型配置删除口的 void），故 delete 分支同样按 envelope 反序列化。
     */
    static AiplatformModelConfigCandidateAppService candidateAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T delete(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                wireBodySink[0] = null;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformModelConfigCandidateAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 候选队列域版 {@link #accountAppServiceWithErrorTransport}——{@code get}/{@code post}/
     * {@code put}/{@code delete} 都始终抛 {@link OpenApiClientException}（框架对 ≥400 的
     * 行为复刻：404 PRJ_066/089、409 PRJ_091/092、400 PRJ_088/090/071/034 与读口错误信封同形）。
     */
    static AiplatformModelConfigCandidateAppService candidateAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T delete(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformModelConfigCandidateAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 账户运营版（issue #144，#137 阶段 7——镜像 provider #535，billing 五写口）——五口全走
     * {@code post}（四口带命令体、均按真实 {@link TypeReference} 反序列化）；post 把命令体按
     * <strong>生产 mapper 口径</strong>序列化进 wireBodySink（出站 JSON 形状断言——OpenApiClient
     * 序列化在其 sendWithBody 内部，传输替换于 post 方法边界会绕过它，故在 stub 里补打这一 seam）：
     * 账户/项目/金额 Long 出站为 JSON string（cartisan-web 对 Long/long 注册 ToStringSerializer，
     * 同订单 quote 的 amount）、{@code value} BigDecimal 明文小数（WRITE_BIGDECIMAL_AS_PLAIN）、
     * {@code receivedAt} Instant ISO-8601（UTC 带 Z）、null 肢照常序列化在场。
     */
    static AiplatformBillingAppService billingAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        ObjectMapper commandBodyMapper = bootDefaultMapper()
                .enable(JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN)
                .registerModule(new SimpleModule()
                        .addSerializer(Long.class, ToStringSerializer.instance)
                        .addSerializer(Long.TYPE, ToStringSerializer.instance));
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : commandBodyMapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformBillingAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 账户运营版 {@link #accountAppServiceWithErrorTransport}——{@code post} 始终抛
     * {@link OpenApiClientException}（框架对 ≥400 的行为复刻：BILL 域错误族
     * BILL_001~024→数字业务码 8001~8024，五写口错误信封同形）。
     */
    static AiplatformBillingAppService billingAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformBillingAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 余额与流水域读口版（issue #163——镜像 provider #750/#751）：余额池/流水/操作记录/计费参数/
     * 项目余额只读全走 {@code get}，按真实 {@link TypeReference} 反序列化。
     */
    static AiplatformBillingAppService billingReadAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformBillingAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 余额与流水域读口版错误传输——{@code get} 始终抛 {@link OpenApiClientException}（项目不存在
     * 或畸形 id 404 PRJ_001 等错误信封透传）。
     */
    static AiplatformBillingAppService billingReadAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformBillingAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 平台用户域读口版（issue #162——镜像 provider #745/#750/#751）：账号清单/详情、名下项目、
     * 流水清单、运营操作记录清单全走 {@code get}，按真实 {@link TypeReference} 反序列化。
     */
    static AiplatformUserAppService userAppServiceWithStubTransport(String envelopeBody, String[] wireUrlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        AiplatformClient client = new AiplatformClient(stubTransport, "http://stub-aiplatform");
        return new AiplatformUserAppService(client, new AiplatformProjectAppService(client));
    }

    /**
     * 平台用户域读口版错误传输——{@code get} 始终抛 {@link OpenApiClientException}（IDN_004 404
     * 等错误信封透传）。
     */
    static AiplatformUserAppService userAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        AiplatformClient client = new AiplatformClient(stubTransport, "http://stub-aiplatform");
        return new AiplatformUserAppService(client, new AiplatformProjectAppService(client));
    }

    /**
     * 飞轮域版（issue #145，#137 阶段 8——镜像 provider #643）{@link #accountAppServiceWithStubTransport}
     * ——飞轮三个数统计单读口走 {@code get}，按真实 {@link TypeReference} 反序列化。
     */
    static AiplatformFlywheelAppService flywheelAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformFlywheelAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 飞轮域版 {@link #accountAppServiceWithErrorTransport}——{@code get} 始终抛
     * {@link OpenApiClientException}（框架对 ≥400 的行为复刻：400 框架 field-error 信封）。
     */
    static AiplatformFlywheelAppService flywheelAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformFlywheelAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 知识观测域版（issue #145，#137 阶段 8——镜像 provider #639）
     * {@link #accountAppServiceWithStubTransport}——命中留痕清单与向量服务健康两读口全走
     * {@code get}，按真实 {@link TypeReference} 反序列化。
     */
    static AiplatformKnowledgeAppService knowledgeAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformKnowledgeAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 知识观测域版 {@link #accountAppServiceWithErrorTransport}——{@code get} 始终抛
     * {@link OpenApiClientException}（框架对 ≥400 的行为复刻：400 框架 field-error 信封）。
     */
    static AiplatformKnowledgeAppService knowledgeAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformKnowledgeAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 生成过程统计域版（issue #147——镜像 provider #677/#682/#683 run-records 面）
     * {@link #accountAppServiceWithStubTransport}——六读口全走 {@code get}，按真实
     * {@link TypeReference} 反序列化。
     */
    static AiplatformRunRecordAppService runRecordAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformRunRecordAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 生成过程统计域版 {@link #accountAppServiceWithErrorTransport}——{@code get} 始终抛
     * {@link OpenApiClientException}（框架对 ≥400 的行为复刻：400 框架 field-error 信封）。
     */
    static AiplatformRunRecordAppService runRecordAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformRunRecordAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 审核记录计数域版（issue #157，父 spec #149 阶段 8——镜像 provider #715）
     * {@link #accountAppServiceWithStubTransport}——单读口 {@code weekly-counts} 走 {@code get}，
     * 按真实 {@link TypeReference} 反序列化（type Integer/from/to Instant 查询参数出站）。
     */
    static AiplatformSafetyRecordAppService safetyRecordAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformSafetyRecordAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 审核记录计数域版 {@link #accountAppServiceWithErrorTransport}——{@code get} 始终抛
     * {@link OpenApiClientException}（框架对 ≥400 的行为复刻：400/404 框架信封）。
     */
    static AiplatformSafetyRecordAppService safetyRecordAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformSafetyRecordAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 能力配置域版（issue #152，父 spec #149 阶段 3——镜像 provider #708）——四动词全形制：
     * 清单/候选队列/留痕读面走 {@code get}、增走 {@code post}（带命令体）、改走 {@code put}
     * （带命令体）、删走 {@code delete}（无 body），均按真实 {@code TypeReference} 反序列化；
     * post/put 把命令体序列化进 wireBodySink（出站 JSON 形状断言——字段全 String/Integer/
     * Boolean，无 Long/BigDecimal 特殊口径，boot 默认 mapper 即生产口径；priority Integer
     * 装箱 null 出站在场＝缺省追加队尾/原地、enabled Boolean 装箱 null 出站在场＝provider
     * 缺省/保持现值的全局 Jackson 含 null 证据）。候选队列读面与增/改/删三写口回执同形＝整
     * 队列（删除口亦回 List——允许删空），故 delete 分支同样按 envelope 反序列化。
     */
    static AiplatformCapabilityConfigAppService capabilityConfigAppServiceWithStubTransport(
            String envelopeBody, String[] wireUrlSink, String[] wireBodySink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                try {
                    wireBodySink[0] = body == null ? null : mapper.writeValueAsString(body);
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T delete(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                wireBodySink[0] = null;
                try {
                    return mapper.readValue(envelopeBody, typeReference);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new AiplatformCapabilityConfigAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 能力配置域版 {@link #accountAppServiceWithErrorTransport}——{@code get}/{@code post}/
     * {@code put}/{@code delete} 都始终抛 {@link OpenApiClientException}（框架对 ≥400 的行为
     * 复刻：404 PRJ_095/097、400 PRJ_034/071/096/098、409 PRJ_099 与读口错误信封同形）。
     */
    static AiplatformCapabilityConfigAppService capabilityConfigAppServiceWithErrorTransport(
            int statusCode, String errorBody, String[] wireUrlSink) {
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, bootDefaultMapper()) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T post(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T put(String url, Object body, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }

            @Override
            public <T> T delete(String url, TypeReference<T> typeReference) {
                wireUrlSink[0] = url;
                throw new OpenApiClientException(statusCode, errorBody);
            }
        };
        return new AiplatformCapabilityConfigAppService(new AiplatformClient(stubTransport, "http://stub-aiplatform"));
    }

    /**
     * 工作台聚合域版 stub 传输（issue #166）：按 URL 片段路由到对应平台成功信封（真实
     * {@code TypeReference} 反序列化 + 真实七域 AppService 映射 + 真实工作台聚合），
     * {@code urlSink} 记录全部出站 URL（顺序即聚合顺序）；可选 {@code failingPath} 命中时
     * 按框架对 ≥400 的行为抛 {@link OpenApiClientException}（body 为平台错误信封原文——
     * 工作台降级路径的错误信封原样来源）。
     */
    static AiplatformWorkbenchAppService workbenchAppServiceWithStubTransport(
            Map<String, String> envelopeByPath, List<String> urlSink) {
        return workbenchAppServiceWithStubTransport(envelopeByPath, null, 0, null, urlSink);
    }

    static AiplatformWorkbenchAppService workbenchAppServiceWithStubTransport(
            Map<String, String> envelopeByPath, String failingPath, int errorStatus, String errorBody,
            List<String> urlSink) {
        ObjectMapper mapper = bootDefaultMapper();
        OpenApiClient stubTransport = new OpenApiClient(new CartisanOpenapiProperties(), null, mapper) {
            @Override
            public <T> T get(String url, TypeReference<T> typeReference) {
                urlSink.add(url);
                if (failingPath != null && url.contains(failingPath)) {
                    throw new OpenApiClientException(errorStatus, errorBody);
                }
                for (Map.Entry<String, String> entry : envelopeByPath.entrySet()) {
                    if (url.contains(entry.getKey())) {
                        try {
                            return mapper.readValue(entry.getValue(), typeReference);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    }
                }
                throw new IllegalStateException("工作台契约 stub 未配置该 URL：" + url);
            }
        };
        AiplatformClient client = new AiplatformClient(stubTransport, "http://stub-aiplatform");
        return new AiplatformWorkbenchAppService(
                new AiplatformPaymentAppService(client),
                new AiplatformSedimentDraftAppService(client),
                new AiplatformProviderAccountAppService(client),
                new AiplatformResourceAppService(client),
                new AiplatformProjectAppService(client),
                new AiplatformContractAppService(client),
                new AiplatformOrderAppService(client));
    }

    private static ObjectMapper bootDefaultMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);   // Spring Boot 默认
    }
}
