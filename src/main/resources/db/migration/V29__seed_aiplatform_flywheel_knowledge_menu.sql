-- ============================================================================
-- V29: Seed menus —— AI 平台「飞轮三个数」＋「知识观测」两叶（issue #145 /
--      aiplatform #643 飞轮三个数＋#639 知识命中留痕与向量服务健康，#137 阶段 8）
-- ============================================================================
-- Purpose: 在「AI 平台」目录 (id=82) 下种入两叶子菜单——飞轮三个数 (id=320,
--          sort=17) 与知识观测 (id=330, sort=18)，承载飞轮三个数统计（按项目分页＋
--          有命中／无命中分组汇总）单读口与知识观测两读口（命中留痕清单＋向量服务
--          健康状态卡，合一页）BFF 镜像的侧边栏导航；纯读面，页内无写操作弹窗。
-- Context: Admin (sys_)
-- ============================================================================
-- Background (issue #145, GLOSSARY「飞轮三个数」「知识命中留痕」「向量服务健康」词条):
--   aiplatform #643（ADR-0058）落地飞轮三个数——每个项目一行：修改轮数／没做对
--   轮数／命中次数／最近命中时间／是否有命中，summary 给有命中／无命中两组项目数
--   与两组平均（全量项目口径，不随分页变化）；只看趋势、不打分不设目标。
--   aiplatform #639 落地知识观测两读口——命中留痕（每次主智能体开场检索一条：
--   项目／时间／命中条目／是否降级，「真没有」与「服务挂了」可区分）＋向量服务
--   健康探活（当次结果三件）。两读口同域同观测性质，合一页「知识观测」。
--
--   ID 分配沿用保留段（V15 已用：directory 82；leaves 160-210；V17/V18/V19 用
--   220/230/240；V20 用 250〔V28 已删〕；V22 用 260；V23 用 270/280；V24 用 290；
--   V25 用 300；V26 用 310）：id=320 飞轮三个数 (menu, sort=17)、
--   id=330 知识观测 (menu, sort=18)。V28 删除叶 250 后 id 不复用，新叶自 320 起号。
--
--   route_path 取 elegant-router 正典推导 '/' + routeName.replaceAll('_','/')
--   = /aiplatform/flywheel 与 /aiplatform/knowledge（V21 教训：手写扁平 kebab
--   会令深链 403，MenuSeedRoutePathCanonIntegrationTest 全链推导校验）。
--
--   icon=carbon:chart-line（飞轮三个数——趋势折线语义直配）与 carbon:radar
--   （知识观测——探活/命中观测语义直配）——已对照 admin-web 实际依赖
--   @iconify/json 离线集（node require 核实 2026-12-01）carbon 集存在
--   （chart-line=true、radar=true）。先例预警同遵：勿以 iconify 线上 API 为准
--   （V16 教训）。
--
--   权限码两枚（75→77——连字符子域、读面一码，照成本/资源面先例）：
--   admin:aiplatform:flywheel:read（飞轮三个数读口）/
--   admin:aiplatform:knowledge:read（命中留痕＋向量健康两读口共用一码——同域
--   同观测性质，「知识观测」一页的读面）。权限码挂 @RequirePermission（运行期
--   RBAC 注解扫描注册），无 role 种子行、零 Flyway 码表迁移。
--
--   SUPER_ADMIN 经框架 bypass 见全树，无需 role-menu 种子行。
--   幂等策略：INSERT ... ON CONFLICT (id) DO NOTHING（重复执行安全，#79 定稿）。
--   不写种子快照测试（V12 教训）；种子可见性（消费面行为）由
--   AiplatformMenuSeedVisibilityIntegrationTest 以 HTTP 外部行为钉住（十七叶
--   口径随本票更新）。
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1) 飞轮三个数 menu（id=320）—— sort=17：按项目分页的飞轮趋势工作面（修改轮数
--    ＝用户面版本 v2、v3……条数／没做对轮数——同一轮多条只算一轮／命中次数／最近
--    命中时间——从未命中 null／是否有命中——检索成功但 0 条与降级都算无命中；
--    summary 有命中／无命中两组项目数与两组平均——全量项目口径不随分页变化，
--    组内零项目平均值为 0；空数据返回零值不报错；行序服务端定死＝项目 id 倒序）
-- ----------------------------------------------------------------------------
INSERT INTO sys_admin_menus (
    id, menu_name, route_name, route_path, component,
    icon, icon_type, i18n_key,
    parent_id, sort_order, menu_type, status, keep_alive,
    created_at, updated_at
) VALUES (
    320,
    '飞轮三个数',
    'aiplatform_flywheel',
    '/aiplatform/flywheel',
    'view.aiplatform_flywheel',
    'carbon:chart-line',
    1,  -- iconify
    'route.aiplatform_flywheel',
    82,
    17,
    2,  -- menu
    1,  -- active
    FALSE,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
) ON CONFLICT (id) DO NOTHING;

-- ----------------------------------------------------------------------------
-- 2) 知识观测 menu（id=330）—— sort=18：命中留痕＋向量健康合一页（命中留痕清单
--    按项目/时间过滤分页——projectId 精确〔查无＝空清单 200〕＋from/to 检索时间
--    闭区间可缺省，行序服务端定死＝检索时间倒序；行五件＝项目／时间／命中条目
--    〔类别、来源项目展示名、标题、片段〕／是否降级——检索成功但 0 条也记
--    〔hits 空、degraded=false〕，降级行 degraded=true，「真没有」与「服务挂了」
--    可区分；向量服务健康状态卡＝当次探活三件 available/checkedAt/elapsedMs，
--    探活失败只报不可用不影响检索或入库）
-- ----------------------------------------------------------------------------
INSERT INTO sys_admin_menus (
    id, menu_name, route_name, route_path, component,
    icon, icon_type, i18n_key,
    parent_id, sort_order, menu_type, status, keep_alive,
    created_at, updated_at
) VALUES (
    330,
    '知识观测',
    'aiplatform_knowledge',
    '/aiplatform/knowledge',
    'view.aiplatform_knowledge',
    'carbon:radar',
    1,  -- iconify
    'route.aiplatform_knowledge',
    82,
    18,
    2,  -- menu
    1,  -- active
    FALSE,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
) ON CONFLICT (id) DO NOTHING;
