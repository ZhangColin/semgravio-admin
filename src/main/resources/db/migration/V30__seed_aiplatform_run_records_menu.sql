-- ============================================================================
-- V30: Seed menus —— AI 平台「生成过程统计」叶（issue #147 / aiplatform #677+#682+#683
--      run-records 面：按项目逐场记录／按日汇总／错误类别聚合／耗时结构聚合／
--      时长与费用分位数／失控苗头触发率）
-- ============================================================================
-- Purpose: 在「AI 平台」目录 (id=82) 下种入一叶子菜单——生成过程统计 (id=340,
--          sort=19)，承载 run-records 六读口 BFF 镜像的侧边栏导航：页内四视图
--          （错误类别→失控苗头→耗时结构→时长费用分位，呈现优先级随 #147 通报）＋
--          按日汇总概览；按项目逐场列表不单独成叶（项目维度下钻，入口位置归
--          admin-web 呈现自理）。纯读面，页内无写操作弹窗。
-- Context: Admin (sys_)
-- ============================================================================
-- Background (issue #147, GLOSSARY「生成过程统计」「错误类别」「失控苗头」「平台版本戳」词条):
--   aiplatform 生成稳定性票组（#668 及子票）后 run-records 面落地——#677 每场统计
--   记录与后台读面（按项目列出、按日期汇总）、#682 错误记录时分类＋多维度读面
--   （错误类别聚合＋耗时结构聚合＋stats 错误三键）、#683 平台版本戳＋分位数视图＋
--   苗头信号触发率＋首建/迭代分开（stats 两新键＋聚合读面 runType/version 筛选）。
--   admin 侧该面此前为空白（出站客户端无任一 run-records 调用），本票整面六口一次
--   接齐；六口同域同只读观测性质，一叶「生成过程统计」承载。
--
--   ID 分配沿用保留段（V29 已用 320/330）：id=340 生成过程统计 (menu, sort=19)。
--
--   route_path 取 elegant-router 正典推导 '/' + routeName.replaceAll('_','/')
--   = /aiplatform/run/records（同 aiplatform_price_entry → /aiplatform/price/entry 的 V21
--   先例：两段下划线推成嵌套路径，非手写扁平 kebab——深链 403 根因，
--   MenuSeedRoutePathCanonIntegrationTest 全链推导校验）。
--
--   icon=carbon:analytics（生成过程统计——多视图统计分析语义直配）——已对照 admin-web
--   实际依赖 @iconify/json 离线集（node require 核实 2026-12-09）carbon 集存在
--   （analytics=true）。先例预警同遵：勿以 iconify 线上 API 为准（V16 教训）。
--
--   权限码一枚（77→78——连字符子域、读面一码，照成本/资源面先例）：
--   admin:aiplatform:run-records:read（六读口共用一码——逐场下钻同域同码，先例＝
--   成本下钻同 cost:read）。权限码挂 @RequirePermission（运行期 RBAC 注解扫描注册），
--   无 role 种子行、零 Flyway 码表迁移。
--
--   SUPER_ADMIN 经框架 bypass 见全树，无需 role-menu 种子行。
--   幂等策略：INSERT ... ON CONFLICT (id) DO NOTHING（重复执行安全，#79 定稿）。
--   不写种子快照测试（V12 教训）；种子可见性（消费面行为）由
--   AiplatformMenuSeedVisibilityIntegrationTest 以 HTTP 外部行为钉住（十八叶
--   口径随本票更新）。
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1) 生成过程统计 menu（id=340）—— sort=19：run-records 六读口一页（错误类别聚合
--    〔行＝类别码总次数降序，每行总次数/涉及项目数/恢复次数/白烧时间近似/按项目
--    分布＋未归类排前文案前 10〕→失控苗头触发率〔重复提醒＞0／最长连错＞3／清单
--    单项卡住＞30 分钟三信号各携 triggered/runs/rate，分母 0＝null 不伪装 0〕→
--    耗时结构聚合〔四桶合计与占比＋命令按动作类型分布＋完成检查交回次数〕→时长
--    与费用分位数〔中位数＋90 分位最近秩法不取平均，费用按币种各算〕＋按日汇总
--    概览〔场数/各结束方式场数/总用时/总费用〕；聚合窗口缺省近 7 天闭区间、
--    runType 首建/迭代与 version 平台版本戳筛选、老档不进不伪装；按项目逐场
--    记录为项目维度下钻，入口归项目详情页）
-- ----------------------------------------------------------------------------
INSERT INTO sys_admin_menus (
    id, menu_name, route_name, route_path, component,
    icon, icon_type, i18n_key,
    parent_id, sort_order, menu_type, status, keep_alive,
    created_at, updated_at
) VALUES (
    340,
    '生成过程统计',
    'aiplatform_run_records',
    '/aiplatform/run/records',
    'view.aiplatform_run_records',
    'carbon:analytics',
    1,  -- iconify
    'route.aiplatform_run_records',
    82,
    19,
    2,  -- menu
    1,  -- active
    FALSE,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
) ON CONFLICT (id) DO NOTHING;
