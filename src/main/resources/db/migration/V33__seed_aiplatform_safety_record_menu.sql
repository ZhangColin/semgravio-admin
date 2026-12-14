-- ============================================================================
-- V33: Seed menus —— AI 平台「审核计数」叶（issue #157 / 父 spec #149 阶段 8；
--      aiplatform #715 safety-records/weekly-counts 单读口）
-- ============================================================================
-- Purpose: 在「AI 平台」目录 (id=82) 下种入一叶子菜单——审核计数 (id=360,
--          sort=21)，承载 /api/admin/aiplatform/safety-records/weekly-counts 单读口
--          BFF 镜像的侧边栏导航：四类审核记录按周一起始 UTC 周与类型计数（按周
--          倒序、同周按类型升序；无数据空数组）。独立页面，菜单迁移只种 360
--          （不碰 V31/V32）。
-- Context: Admin (sys_)
-- ============================================================================
-- Background (issue #157, spec #149 实施决策第 8 节 / GLOSSARY「审核记录计数」词条):
--   aiplatform #715 新增审核记录计数读口：GET /api/backoffice/safety-records/
--   weekly-counts，查询参数 type/from/to 均可缺省。admin 侧为新域（此前出站
--   客户端无 safety-records 调用），本票新增独立 controller／AppService／出站
--   客户端方法／wire DTO／北向响应。
--
--   端点计数：129→130（+1）；权限码 85→86（+1：safety-record:read——一读口一码，
--   新码走 @RequirePermission 注解扫描注册，无码表迁移）；菜单叶 19→20（+1）；
--   controller 24→25（+1）。
--
--   ID 分配沿用保留段（V29 已用 320/330、V30 用 340、V32 用 350）：id=360
--   审核计数 (menu, sort=21)。
--
--   route_path 取 elegant-router 正典推导 '/' + routeName.replaceAll('_','/')
--   = /aiplatform/safety/record（MenuSeedRoutePathCanonIntegrationTest 全链推导校验）。
--
--   icon=carbon:security（审核——安全语义直配）——已对照 admin-web 实际依赖
--   @iconify/json 离线集核实存在（2026-12-14 node require 核过，spec #149 记录）。
--   先例预警同遵：勿以 iconify 线上 API 为准（V16 教训）。
--
--   权限码一枚（85→86）：admin:aiplatform:safety-record:read——权限码挂
--   @RequirePermission（运行期 RBAC 注解扫描注册），无 role 种子行、零 Flyway
--   码表迁移。
--
--   SUPER_ADMIN 经框架 bypass 见全树，无需 role-menu 种子行。
--   幂等策略：INSERT ... ON CONFLICT (id) DO NOTHING（重复执行安全，#79 定稿）。
--   不写种子快照测试（V12 教训）；种子可见性（消费面行为）由
--   AiplatformMenuSeedVisibilityIntegrationTest 以 HTTP 外部行为钉住（二十叶
--   口径随本票更新）。
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1) 审核计数 menu（id=360）—— sort=21：审核计数独立页（四类审核记录按
--    UTC 周与类型聚合计数：type/weekStart/count；无数据空数组）
-- ----------------------------------------------------------------------------
INSERT INTO sys_admin_menus (
    id, menu_name, route_name, route_path, component,
    icon, icon_type, i18n_key,
    parent_id, sort_order, menu_type, status, keep_alive,
    created_at, updated_at
) VALUES (
    360,
    '审核计数',
    'aiplatform_safety_record',
    '/aiplatform/safety/record',
    'view.aiplatform_safety_record',
    'carbon:security',
    1,  -- iconify
    'route.aiplatform_safety_record',
    82,
    21,
    2,  -- menu
    1,  -- active
    FALSE,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
) ON CONFLICT (id) DO NOTHING;
