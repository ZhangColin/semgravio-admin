-- ============================================================================
-- V32: Seed menus —— AI 平台「能力配置」叶（issue #152 / 父 spec #149 阶段 3；
--      aiplatform #708 capability-configs 新域：独立接口类能力候选队列六端点）
-- ============================================================================
-- Purpose: 在「AI 平台」目录 (id=82) 下种入一叶子菜单——能力配置 (id=350,
--          sort=20)，承载 /api/admin/aiplatform/capability-configs/** 六端点 BFF
--          镜像的侧边栏导航：能力配置清单（web_search 联网搜索／web_fetch 网页
--          抓取各一份候选队列）＋候选队列维护（增／改／删，回执＝整队列）＋
--          编排留痕读面。独立页面，菜单迁移只种 350（不碰 V31/V33）。
-- Context: Admin (sys_)
-- ============================================================================
-- Background (issue #152, spec #149 实施决策第 3 节 / GLOSSARY「能力配置」词条):
--   aiplatform #708 新增能力配置域：每项独立接口类能力一份全平台共用的候选队列，
--   北向逐字镜像 /api/backoffice/capability-configs/** 六端点。admin 侧为新域
--   （此前出站客户端无 capability-configs 调用），本票新增独立 controller／
--   AppService／出站客户端方法／wire DTO／北向响应。
--
--   端点计数：122→128（+6）；权限码 81→85（+4：capability-config:read/create/
--   update/delete——读三端点复用 read；新码走 @RequirePermission 注解扫描注册，
--   无码表迁移）；菜单叶 18→19（+1）；controller 23→24（+1）。
--
--   ID 分配沿用保留段（V29 已用 320/330、V30 用 340）：id=350 能力配置 (menu,
--   sort=20)。
--
--   route_path 取 elegant-router 正典推导 '/' + routeName.replaceAll('_','/')
--   = /aiplatform/capability/config（同 aiplatform_price_entry → /aiplatform/price/entry
--   的 V21 先例：两段下划线推成嵌套路径，非手写扁平 kebab——深链 403 根因，
--   MenuSeedRoutePathCanonIntegrationTest 全链推导校验）。
--
--   icon=carbon:connect（能力配置——连接/接入语义直配）——已对照 admin-web 实际
--   依赖 @iconify/json 离线集核实存在（2026-12-14 node require 核过，spec #149
--   记录）。先例预警同遵：勿以 iconify 线上 API 为准（V16 教训）。
--
--   权限码四枚（81→85）：admin:aiplatform:capability-config:read（清单／候选队列／
--   留痕三读端点共用一码）＋ create/update/delete 三写口各一码。权限码挂
--   @RequirePermission（运行期 RBAC 注解扫描注册），无 role 种子行、零 Flyway 码表迁移。
--
--   SUPER_ADMIN 经框架 bypass 见全树，无需 role-menu 种子行。
--   幂等策略：INSERT ... ON CONFLICT (id) DO NOTHING（重复执行安全，#79 定稿）。
--   不写种子快照测试（V12 教训）；种子可见性（消费面行为）由
--   AiplatformMenuSeedVisibilityIntegrationTest 以 HTTP 外部行为钉住（十九叶
--   口径随本票更新）。
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1) 能力配置 menu（id=350）—— sort=20：能力配置独立页（能力清单／候选队列
--    维护〔增/改序启停/删，回执＝整队列〕／编排留痕）
-- ----------------------------------------------------------------------------
INSERT INTO sys_admin_menus (
    id, menu_name, route_name, route_path, component,
    icon, icon_type, i18n_key,
    parent_id, sort_order, menu_type, status, keep_alive,
    created_at, updated_at
) VALUES (
    350,
    '能力配置',
    'aiplatform_capability_config',
    '/aiplatform/capability/config',
    'view.aiplatform_capability_config',
    'carbon:connect',
    1,  -- iconify
    'route.aiplatform_capability_config',
    82,
    20,
    2,  -- menu
    1,  -- active
    FALSE,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
) ON CONFLICT (id) DO NOTHING;
