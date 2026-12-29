-- ============================================================================
-- V34: Rebuild AI 平台 menu tree + permission system + role templates (issue #161)
-- ============================================================================
-- Purpose: 统一后台 BFF 的「AI 平台」导航与权限底座重建（父 spec #160 第 3/4/5/9 节）：
--          ① 首页（id=50）改「工作台」：workbench / /workbench / layout.base$view.workbench /
--             route.workbench（登录即可见，无管理权限码）；原 home 路由退役。
--          ② 「AI 平台」目录（id=82）下新建 5 个二级目录（id=370-374）与 2 个新叶子
--             （id=380 用户 / id=381 余额与流水）；既有 17 个叶子保持 route_name / route_path /
--             component / i18n_key 不变，仅改 parent_id 与 sort_order（5 目录下共 19 叶）。
--          ③ 退役三叶：id=230 指派配置、id=310 时段规则、id=320 飞轮三个数（能力保留为页签），
--             DELETE 菜单并清理 sys_admin_role_menus 绑定行；id 不复用（V28 先例）。
--          ④ 权限码统一为 46 个新码（域级 read/write 两档 + 敏感动作独立码，前缀
--             admin:aiplatform:）；清理 sys_admin_role_permissions 中不在 46 码集合内的旧
--             admin:aiplatform:% 绑定行（字符串相同者如 order:read 保留——新码同名）。
--          ⑤ 幂等种入 5 个模板角色（运营/财务/内容审核/配置管理员/只读，id=101-105）并绑定
--             对应菜单叶与权限码；SUPER_ADMIN（id=1）、破窗号、StpInterface 行为不动。
--          ⑥ 其他四个域（应用管理/支付管理/账号管理/系统管理）的菜单与权限绑定一律不动。
--
-- Context: Admin (sys_)；菜单模型照 Soybean（ADR-0004）；route_path 取 elegant-router 正典
--   推导 '/' + routeName.replaceAll('_','/')（MenuSeedRoutePathCanonIntegrationTest 守护）。
--   新目录/新叶 icon 已对照 admin-web 锁定的 @iconify/json@2.2.472 离线 carbon 集核实存在。
--
-- 幂等策略：INSERT ... ON CONFLICT (id) DO NOTHING；UPDATE 以 id 定位重复执行值不变；
--   DELETE 以精确 id/route_name 与 NOT IN 集合定位（重复执行零行命中）；角色绑定以
--   NOT EXISTS (role_id, menu_id / permission_code) 防重，确定性 id 前缀 701-705 / 711-715。
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1) 首页（id=50）→ 工作台（route_name / route_path / component / i18n_key；不挂管理权限码）
-- ----------------------------------------------------------------------------
UPDATE sys_admin_menus
SET menu_name = '工作台',
    route_name = 'workbench',
    route_path = '/workbench',
    component = 'layout.base$view.workbench',
    i18n_key = 'route.workbench',
    parent_id = NULL,
    sort_order = 1,
    status = 1,
    updated_at = CURRENT_TIMESTAMP
WHERE id = 50;

-- ----------------------------------------------------------------------------
-- 2) 「AI 平台」目录（id=82）下新建 5 个二级目录（id=370-374）
-- ----------------------------------------------------------------------------
INSERT INTO sys_admin_menus (
    id, menu_name, route_name, route_path, component,
    icon, icon_type, i18n_key,
    parent_id, sort_order, menu_type, status, keep_alive,
    created_at, updated_at
) VALUES
(370, '业务运营', 'aiplatform_operation', '/aiplatform/operation', 'layout.base',
 'carbon:operation', 1, 'route.aiplatform_operation', 82, 1, 1, 1, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(371, '资金与成本', 'aiplatform_finance', '/aiplatform/finance', 'layout.base',
 'carbon:finance', 1, 'route.aiplatform_finance', 82, 2, 1, 1, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(372, '内容与知识', 'aiplatform_content', '/aiplatform/content', 'layout.base',
 'carbon:document-view', 1, 'route.aiplatform_content', 82, 3, 1, 1, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(373, '平台配置', 'aiplatform_config', '/aiplatform/config', 'layout.base',
 'carbon:settings', 1, 'route.aiplatform_config', 82, 4, 1, 1, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(374, '观测与治理', 'aiplatform_observability', '/aiplatform/observability', 'layout.base',
 'carbon:ai-observability', 1, 'route.aiplatform_observability', 82, 5, 1, 1, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO NOTHING;

-- ----------------------------------------------------------------------------
-- 3) 新建 2 个叶子：id=380 用户（业务运营）、id=381 余额与流水（资金与成本）
-- ----------------------------------------------------------------------------
INSERT INTO sys_admin_menus (
    id, menu_name, route_name, route_path, component,
    icon, icon_type, i18n_key,
    parent_id, sort_order, menu_type, status, keep_alive,
    created_at, updated_at
) VALUES
(380, '用户', 'aiplatform_user', '/aiplatform/user', 'view.aiplatform_user',
 'carbon:user-profile', 1, 'route.aiplatform_user', 370, 1, 2, 1, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(381, '余额与流水', 'aiplatform_billing', '/aiplatform/billing', 'view.aiplatform_billing',
 'carbon:wallet', 1, 'route.aiplatform_billing', 371, 1, 2, 1, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO NOTHING;

-- ----------------------------------------------------------------------------
-- 4) 既有 17 叶改挂新目录并重排 sort_order（route_name/route_path/component/i18n_key 不动）
-- ----------------------------------------------------------------------------
-- 业务运营（370）：项目(170) 沙箱(180) 订单(160) 合同(260) — 用户(380) sort=1 已种
UPDATE sys_admin_menus SET parent_id = 370, sort_order = 2, updated_at = CURRENT_TIMESTAMP WHERE id = 170;
UPDATE sys_admin_menus SET parent_id = 370, sort_order = 3, updated_at = CURRENT_TIMESTAMP WHERE id = 180;
UPDATE sys_admin_menus SET parent_id = 370, sort_order = 4, updated_at = CURRENT_TIMESTAMP WHERE id = 160;
UPDATE sys_admin_menus SET parent_id = 370, sort_order = 5, updated_at = CURRENT_TIMESTAMP WHERE id = 260;

-- 资金与成本（371）：成本中心(190) 单价表(200) — 余额与流水(381) sort=1 已种
UPDATE sys_admin_menus SET parent_id = 371, sort_order = 2, updated_at = CURRENT_TIMESTAMP WHERE id = 190;
UPDATE sys_admin_menus SET parent_id = 371, sort_order = 3, updated_at = CURRENT_TIMESTAMP WHERE id = 200;

-- 内容与知识（372）：知识素材(210) 数据标注(290) 知识观测(330)
UPDATE sys_admin_menus SET parent_id = 372, sort_order = 1, updated_at = CURRENT_TIMESTAMP WHERE id = 210;
UPDATE sys_admin_menus SET parent_id = 372, sort_order = 2, updated_at = CURRENT_TIMESTAMP WHERE id = 290;
UPDATE sys_admin_menus SET parent_id = 372, sort_order = 3, updated_at = CURRENT_TIMESTAMP WHERE id = 330;

-- 平台配置（373）：供应商账号(270) 模型配置(280) 能力配置(350) 技能管理(220) 智能体配置(240)
UPDATE sys_admin_menus SET parent_id = 373, sort_order = 1, updated_at = CURRENT_TIMESTAMP WHERE id = 270;
UPDATE sys_admin_menus SET parent_id = 373, sort_order = 2, updated_at = CURRENT_TIMESTAMP WHERE id = 280;
UPDATE sys_admin_menus SET parent_id = 373, sort_order = 3, updated_at = CURRENT_TIMESTAMP WHERE id = 350;
UPDATE sys_admin_menus SET parent_id = 373, sort_order = 4, updated_at = CURRENT_TIMESTAMP WHERE id = 220;
UPDATE sys_admin_menus SET parent_id = 373, sort_order = 5, updated_at = CURRENT_TIMESTAMP WHERE id = 240;

-- 观测与治理（374）：生成过程统计(340) 审核计数(360) 资源面(300)
UPDATE sys_admin_menus SET parent_id = 374, sort_order = 1, updated_at = CURRENT_TIMESTAMP WHERE id = 340;
UPDATE sys_admin_menus SET parent_id = 374, sort_order = 2, updated_at = CURRENT_TIMESTAMP WHERE id = 360;
UPDATE sys_admin_menus SET parent_id = 374, sort_order = 3, updated_at = CURRENT_TIMESTAMP WHERE id = 300;

-- ----------------------------------------------------------------------------
-- 5) 退役三叶：230 指派配置、310 时段规则、320 飞轮三个数（能力保留为页签）
--    先清角色菜单绑定行（FK 亦会 CASCADE，显式清照 spec 字面）；id 保留不复用
-- ----------------------------------------------------------------------------
DELETE FROM sys_admin_role_menus WHERE menu_id IN (230, 310, 320);

DELETE FROM sys_admin_menus
WHERE id IN (230, 310, 320)
   OR route_name IN ('aiplatform_skill_assignment', 'aiplatform_time_band_rule', 'aiplatform_flywheel');

-- ----------------------------------------------------------------------------
-- 6) 清理旧权限码绑定行：46 新码集合之外的 admin:aiplatform:% 绑定一律物理删除
--    （新码与旧码同名字符串者——如 order:read、payment:read、project:reclaim——保留；
--     仅删退场旧码：order:quote/scope/cancel/retry-archive、material:disable/enable/delete、
--     skill:install/assign/update/...、contract:advance/fail/sign/record/create、
--     payment:update-plan/reject、production:update/advance/supplement、
--     provider-account:create/update/delete/balance-*、model-config:create/update/delete、
--     candidate:*、capability-config:create/update/delete、sediment-draft:activate/reject/relabel、
--     project:keep-running、time-band-rule:*、flywheel:read、agent-config:update、
--     agent-tool:*、account:read 等）
-- ----------------------------------------------------------------------------
DELETE FROM sys_admin_role_permissions
WHERE permission_code LIKE 'admin:aiplatform:%'
  AND permission_code NOT IN (
    'admin:aiplatform:user:read',
    'admin:aiplatform:project:read',
    'admin:aiplatform:project:write',
    'admin:aiplatform:project:reclaim',
    'admin:aiplatform:workspace:read',
    'admin:aiplatform:workspace:write',
    'admin:aiplatform:workspace:reclaim',
    'admin:aiplatform:order:read',
    'admin:aiplatform:order:write',
    'admin:aiplatform:contract:read',
    'admin:aiplatform:contract:write',
    'admin:aiplatform:contract:withdraw',
    'admin:aiplatform:contract:void',
    'admin:aiplatform:payment:read',
    'admin:aiplatform:payment:write',
    'admin:aiplatform:payment:verify',
    'admin:aiplatform:production:read',
    'admin:aiplatform:production:write',
    'admin:aiplatform:billing:read',
    'admin:aiplatform:billing:grant',
    'admin:aiplatform:billing:manual-topup',
    'admin:aiplatform:billing:adjust',
    'admin:aiplatform:billing:deduction-source',
    'admin:aiplatform:billing:param',
    'admin:aiplatform:cost:read',
    'admin:aiplatform:price-entry:read',
    'admin:aiplatform:price-entry:write',
    'admin:aiplatform:material:read',
    'admin:aiplatform:material:write',
    'admin:aiplatform:sediment-draft:read',
    'admin:aiplatform:sediment-draft:write',
    'admin:aiplatform:knowledge:read',
    'admin:aiplatform:provider-account:read',
    'admin:aiplatform:provider-account:write',
    'admin:aiplatform:model-config:read',
    'admin:aiplatform:model-config:write',
    'admin:aiplatform:capability-config:read',
    'admin:aiplatform:capability-config:write',
    'admin:aiplatform:skill:read',
    'admin:aiplatform:skill:write',
    'admin:aiplatform:agent-config:read',
    'admin:aiplatform:agent-config:write',
    'admin:aiplatform:run-records:read',
    'admin:aiplatform:safety-record:read',
    'admin:aiplatform:resource:read',
    'admin:aiplatform:resource:sweep');

-- ----------------------------------------------------------------------------
-- 7) 幂等种入 5 个模板角色（id=101-105；SUPER_ADMIN id=1 不动）
-- ----------------------------------------------------------------------------
INSERT INTO sys_admin_roles (
    id, name, code, description, sort_order, status, home,
    created_at, updated_at
) VALUES
(101, '运营', 'AIPLATFORM_OPERATION', 'AI 平台运营模板：业务运营主流程＋内容与观测读面', 11, 1, 'workbench', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(102, '财务', 'AIPLATFORM_FINANCE', 'AI 平台财务模板：余额与流水＋动账＋成本＋单价表＋付款核验', 12, 1, 'workbench', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(103, '内容审核', 'AIPLATFORM_CONTENT_AUDIT', 'AI 平台内容审核模板：知识素材＋数据标注读写、知识观测读', 13, 1, 'workbench', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(104, '配置管理员', 'AIPLATFORM_CONFIG_ADMIN', 'AI 平台配置管理员模板：供应商账号/模型配置/能力配置/技能/智能体配置/单价表读写', 14, 1, 'workbench', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(105, '只读', 'AIPLATFORM_READONLY', 'AI 平台只读模板：全部读码＋全部 19 叶菜单', 15, 1, 'workbench', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT DO NOTHING;

-- ----------------------------------------------------------------------------
-- 8) 模板角色菜单绑定（工作台 50 ＋叶子 id——目录经 MenuTreeAssembler 祖先补全出现）
-- ----------------------------------------------------------------------------
-- 运营（AIPLATFORM_OPERATION）菜单 11 个（工作台 + 10 叶）
INSERT INTO sys_admin_role_menus (id, role_id, menu_id, created_at)
SELECT 701000000 + m.id, r.id, m.id, CURRENT_TIMESTAMP
FROM sys_admin_roles r
JOIN sys_admin_menus m ON m.id IN (50, 380, 170, 180, 160, 260, 210, 290, 330, 340, 360)
WHERE r.code = 'AIPLATFORM_OPERATION'
  AND NOT EXISTS (
      SELECT 1 FROM sys_admin_role_menus rm
      WHERE rm.role_id = r.id AND rm.menu_id = m.id)
ON CONFLICT (id) DO NOTHING;

-- 财务（AIPLATFORM_FINANCE）菜单 8 个（工作台 + 7 叶）
INSERT INTO sys_admin_role_menus (id, role_id, menu_id, created_at)
SELECT 702000000 + m.id, r.id, m.id, CURRENT_TIMESTAMP
FROM sys_admin_roles r
JOIN sys_admin_menus m ON m.id IN (50, 380, 170, 160, 260, 381, 190, 200)
WHERE r.code = 'AIPLATFORM_FINANCE'
  AND NOT EXISTS (
      SELECT 1 FROM sys_admin_role_menus rm
      WHERE rm.role_id = r.id AND rm.menu_id = m.id)
ON CONFLICT (id) DO NOTHING;

-- 内容审核（AIPLATFORM_CONTENT_AUDIT）菜单 4 个（工作台 + 3 叶）
INSERT INTO sys_admin_role_menus (id, role_id, menu_id, created_at)
SELECT 703000000 + m.id, r.id, m.id, CURRENT_TIMESTAMP
FROM sys_admin_roles r
JOIN sys_admin_menus m ON m.id IN (50, 210, 290, 330)
WHERE r.code = 'AIPLATFORM_CONTENT_AUDIT'
  AND NOT EXISTS (
      SELECT 1 FROM sys_admin_role_menus rm
      WHERE rm.role_id = r.id AND rm.menu_id = m.id)
ON CONFLICT (id) DO NOTHING;

-- 配置管理员（AIPLATFORM_CONFIG_ADMIN）菜单 7 个（工作台 + 6 叶）
INSERT INTO sys_admin_role_menus (id, role_id, menu_id, created_at)
SELECT 704000000 + m.id, r.id, m.id, CURRENT_TIMESTAMP
FROM sys_admin_roles r
JOIN sys_admin_menus m ON m.id IN (50, 200, 270, 280, 350, 220, 240)
WHERE r.code = 'AIPLATFORM_CONFIG_ADMIN'
  AND NOT EXISTS (
      SELECT 1 FROM sys_admin_role_menus rm
      WHERE rm.role_id = r.id AND rm.menu_id = m.id)
ON CONFLICT (id) DO NOTHING;

-- 只读（AIPLATFORM_READONLY）菜单 20 个（工作台 + 19 叶）
INSERT INTO sys_admin_role_menus (id, role_id, menu_id, created_at)
SELECT 705000000 + m.id, r.id, m.id, CURRENT_TIMESTAMP
FROM sys_admin_roles r
JOIN sys_admin_menus m ON m.id IN (50, 160, 170, 180, 190, 200, 210, 220, 240, 260, 270, 280, 290, 300, 330, 340, 350, 360, 380, 381)
WHERE r.code = 'AIPLATFORM_READONLY'
  AND NOT EXISTS (
      SELECT 1 FROM sys_admin_role_menus rm
      WHERE rm.role_id = r.id AND rm.menu_id = m.id)
ON CONFLICT (id) DO NOTHING;

-- ----------------------------------------------------------------------------
-- 9) 模板角色权限码绑定（46 码体系；permission_name 与 @RequirePermission 显示名一致）
-- ----------------------------------------------------------------------------
-- 运营（AIPLATFORM_OPERATION）权限码 19 个
INSERT INTO sys_admin_role_permissions (id, role_id, permission_code, permission_name, created_at)
SELECT 711000000 + ROW_NUMBER() OVER (ORDER BY p.code), r.id, p.code, p.name, CURRENT_TIMESTAMP
FROM sys_admin_roles r
CROSS JOIN (VALUES
    ('admin:aiplatform:user:read', 'AI 平台 / 平台用户查看'),
    ('admin:aiplatform:project:read', 'AI 平台 / 项目查看'),
    ('admin:aiplatform:project:write', 'AI 平台 / 项目维护'),
    ('admin:aiplatform:workspace:read', 'AI 平台 / 沙箱查看'),
    ('admin:aiplatform:workspace:write', 'AI 平台 / 沙箱维护'),
    ('admin:aiplatform:order:read', 'AI 平台 / 订单查看'),
    ('admin:aiplatform:order:write', 'AI 平台 / 订单维护'),
    ('admin:aiplatform:contract:read', 'AI 平台 / 合同查看'),
    ('admin:aiplatform:contract:write', 'AI 平台 / 合同维护'),
    ('admin:aiplatform:production:read', 'AI 平台 / 生产承接查看'),
    ('admin:aiplatform:production:write', 'AI 平台 / 生产承接维护'),
    ('admin:aiplatform:material:read', 'AI 平台 / 知识素材查看'),
    ('admin:aiplatform:material:write', 'AI 平台 / 知识素材维护'),
    ('admin:aiplatform:sediment-draft:read', 'AI 平台 / 数据标注查看'),
    ('admin:aiplatform:sediment-draft:write', 'AI 平台 / 数据标注维护'),
    ('admin:aiplatform:payment:read', 'AI 平台 / 付款核验查看'),
    ('admin:aiplatform:knowledge:read', 'AI 平台 / 知识观测查看'),
    ('admin:aiplatform:run-records:read', 'AI 平台 / 生成过程统计查看'),
    ('admin:aiplatform:safety-record:read', 'AI 平台 / 审核记录计数查看')
) AS p(code, name)
WHERE r.code = 'AIPLATFORM_OPERATION'
  AND NOT EXISTS (
      SELECT 1 FROM sys_admin_role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_code = p.code)
ON CONFLICT (id) DO NOTHING;

-- 财务（AIPLATFORM_FINANCE）权限码 16 个
INSERT INTO sys_admin_role_permissions (id, role_id, permission_code, permission_name, created_at)
SELECT 712000000 + ROW_NUMBER() OVER (ORDER BY p.code), r.id, p.code, p.name, CURRENT_TIMESTAMP
FROM sys_admin_roles r
CROSS JOIN (VALUES
    ('admin:aiplatform:billing:read', 'AI 平台 / 余额与流水查看'),
    ('admin:aiplatform:billing:grant', 'AI 平台 / 账户赠送'),
    ('admin:aiplatform:billing:manual-topup', 'AI 平台 / 手动充值录入'),
    ('admin:aiplatform:billing:adjust', 'AI 平台 / 余额调整'),
    ('admin:aiplatform:billing:deduction-source', 'AI 平台 / 扣减源调整'),
    ('admin:aiplatform:billing:param', 'AI 平台 / 计费运营参数调整'),
    ('admin:aiplatform:cost:read', 'AI 平台 / 成本查看'),
    ('admin:aiplatform:price-entry:read', 'AI 平台 / 单价表查看'),
    ('admin:aiplatform:price-entry:write', 'AI 平台 / 单价表维护'),
    ('admin:aiplatform:payment:read', 'AI 平台 / 付款核验查看'),
    ('admin:aiplatform:payment:write', 'AI 平台 / 付款核验维护'),
    ('admin:aiplatform:payment:verify', 'AI 平台 / 付款到账核验'),
    ('admin:aiplatform:contract:read', 'AI 平台 / 合同查看'),
    ('admin:aiplatform:order:read', 'AI 平台 / 订单查看'),
    ('admin:aiplatform:project:read', 'AI 平台 / 项目查看'),
    ('admin:aiplatform:user:read', 'AI 平台 / 平台用户查看')
) AS p(code, name)
WHERE r.code = 'AIPLATFORM_FINANCE'
  AND NOT EXISTS (
      SELECT 1 FROM sys_admin_role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_code = p.code)
ON CONFLICT (id) DO NOTHING;

-- 内容审核（AIPLATFORM_CONTENT_AUDIT）权限码 5 个
INSERT INTO sys_admin_role_permissions (id, role_id, permission_code, permission_name, created_at)
SELECT 713000000 + ROW_NUMBER() OVER (ORDER BY p.code), r.id, p.code, p.name, CURRENT_TIMESTAMP
FROM sys_admin_roles r
CROSS JOIN (VALUES
    ('admin:aiplatform:material:read', 'AI 平台 / 知识素材查看'),
    ('admin:aiplatform:material:write', 'AI 平台 / 知识素材维护'),
    ('admin:aiplatform:sediment-draft:read', 'AI 平台 / 数据标注查看'),
    ('admin:aiplatform:sediment-draft:write', 'AI 平台 / 数据标注维护'),
    ('admin:aiplatform:knowledge:read', 'AI 平台 / 知识观测查看')
) AS p(code, name)
WHERE r.code = 'AIPLATFORM_CONTENT_AUDIT'
  AND NOT EXISTS (
      SELECT 1 FROM sys_admin_role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_code = p.code)
ON CONFLICT (id) DO NOTHING;

-- 配置管理员（AIPLATFORM_CONFIG_ADMIN）权限码 12 个
INSERT INTO sys_admin_role_permissions (id, role_id, permission_code, permission_name, created_at)
SELECT 714000000 + ROW_NUMBER() OVER (ORDER BY p.code), r.id, p.code, p.name, CURRENT_TIMESTAMP
FROM sys_admin_roles r
CROSS JOIN (VALUES
    ('admin:aiplatform:provider-account:read', 'AI 平台 / 供应商账号查看'),
    ('admin:aiplatform:provider-account:write', 'AI 平台 / 供应商账号维护'),
    ('admin:aiplatform:model-config:read', 'AI 平台 / 模型配置查看'),
    ('admin:aiplatform:model-config:write', 'AI 平台 / 模型配置维护'),
    ('admin:aiplatform:capability-config:read', 'AI 平台 / 能力配置查看'),
    ('admin:aiplatform:capability-config:write', 'AI 平台 / 能力配置维护'),
    ('admin:aiplatform:skill:read', 'AI 平台 / 技能管理查看'),
    ('admin:aiplatform:skill:write', 'AI 平台 / 技能管理维护'),
    ('admin:aiplatform:agent-config:read', 'AI 平台 / 智能体配置查看'),
    ('admin:aiplatform:agent-config:write', 'AI 平台 / 智能体配置维护'),
    ('admin:aiplatform:price-entry:read', 'AI 平台 / 单价表查看'),
    ('admin:aiplatform:price-entry:write', 'AI 平台 / 单价表维护')
) AS p(code, name)
WHERE r.code = 'AIPLATFORM_CONFIG_ADMIN'
  AND NOT EXISTS (
      SELECT 1 FROM sys_admin_role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_code = p.code)
ON CONFLICT (id) DO NOTHING;

-- 只读（AIPLATFORM_READONLY）权限码 21 个
INSERT INTO sys_admin_role_permissions (id, role_id, permission_code, permission_name, created_at)
SELECT 715000000 + ROW_NUMBER() OVER (ORDER BY p.code), r.id, p.code, p.name, CURRENT_TIMESTAMP
FROM sys_admin_roles r
CROSS JOIN (VALUES
    ('admin:aiplatform:user:read', 'AI 平台 / 平台用户查看'),
    ('admin:aiplatform:project:read', 'AI 平台 / 项目查看'),
    ('admin:aiplatform:workspace:read', 'AI 平台 / 沙箱查看'),
    ('admin:aiplatform:order:read', 'AI 平台 / 订单查看'),
    ('admin:aiplatform:contract:read', 'AI 平台 / 合同查看'),
    ('admin:aiplatform:payment:read', 'AI 平台 / 付款核验查看'),
    ('admin:aiplatform:production:read', 'AI 平台 / 生产承接查看'),
    ('admin:aiplatform:billing:read', 'AI 平台 / 余额与流水查看'),
    ('admin:aiplatform:cost:read', 'AI 平台 / 成本查看'),
    ('admin:aiplatform:price-entry:read', 'AI 平台 / 单价表查看'),
    ('admin:aiplatform:material:read', 'AI 平台 / 知识素材查看'),
    ('admin:aiplatform:sediment-draft:read', 'AI 平台 / 数据标注查看'),
    ('admin:aiplatform:knowledge:read', 'AI 平台 / 知识观测查看'),
    ('admin:aiplatform:provider-account:read', 'AI 平台 / 供应商账号查看'),
    ('admin:aiplatform:model-config:read', 'AI 平台 / 模型配置查看'),
    ('admin:aiplatform:capability-config:read', 'AI 平台 / 能力配置查看'),
    ('admin:aiplatform:skill:read', 'AI 平台 / 技能管理查看'),
    ('admin:aiplatform:agent-config:read', 'AI 平台 / 智能体配置查看'),
    ('admin:aiplatform:run-records:read', 'AI 平台 / 生成过程统计查看'),
    ('admin:aiplatform:safety-record:read', 'AI 平台 / 审核记录计数查看'),
    ('admin:aiplatform:resource:read', 'AI 平台 / 资源大盘查看')
) AS p(code, name)
WHERE r.code = 'AIPLATFORM_READONLY'
  AND NOT EXISTS (
      SELECT 1 FROM sys_admin_role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_code = p.code)
ON CONFLICT (id) DO NOTHING;
