-- ============================================================================
-- V31: Rename menus & permissions —— 「模型供应商」全链改名「供应商账号」
--      (issue #150 / 父 spec #149 阶段 1；aiplatform #724 供应商账号改名)
-- ============================================================================
-- Purpose: 两段 UPDATE（零 INSERT 零 DELETE——改名不改数）：
--          ① sys_admin_role_permissions：存量角色绑定的权限码值
--             admin:aiplatform:model-provider:{read,create,update,delete} → provider-account:*（码按
--             字符串落库绑角色；@RequirePermission 改名后旧码不再被 PermissionScanner 扫描
--             注册，不 UPDATE 即孤儿化——持有旧码的角色对新端点一律 403）；permission_name
--             随行换词（模型供应商→供应商账号）。
--          ② sys_admin_menus：叶子 id=270「模型供应商」(aiplatform_model_provider) → 「供应商账号」
--             (aiplatform_provider_account)，menu_name/route_name/route_path/component/i18n_key
--             五列一次改到位；**id 不变** → 既有 sys_admin_role_menus 角色勾选不悬空
--             （V5/V6「UPDATE in place 保分配连续性」先例）。icon 沿用 carbon:gateway 不动。
-- Context: Admin (sys_)
-- ============================================================================
-- Background (issue #150, spec #149 实施决策第 1 节):
--   aiplatform #724 把模型供应商域整体改名为供应商账号：出站路径
--   /api/backoffice/model-providers → /api/backoffice/provider-accounts（七处同形），北向路径
--   /api/admin/aiplatform/model-providers/** → /api/admin/aiplatform/provider-accounts/**；
--   路径变量与字段名仍为 providerKey（平台未改名）。admin BFF 镜像面无兼容期一次性切换
--   （#137 约定——demo 阶段口径）：Controller/AppService/Client/wire DTO 全链换名，
--   权限码 model-provider:* → provider-account:*，菜单叶随路径改名。
--
--   计数不变：端点 116、码 78、叶 18、controller 23（七端点同数替换、四码同数改名、
--   叶 id 不变）。
--
--   route_path 按 elegant-router 正典推导（V21 教训：'/' + routeName.replaceAll('_','/')
--   ——aiplatform_provider_account → /aiplatform/provider/account；
--   MenuSeedRoutePathCanonIntegrationTest 钉死。icon 沿用 carbon:gateway（V23 已对照
--   admin-web 锁定 @iconify/json 离线集核实），本票不动图标。
--
--   幂等策略：两段 UPDATE 均以旧值为 WHERE 条件——重复执行零行命中，天然幂等。
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1) 角色绑定权限码值：model-provider:* → provider-account:*（码与显示名同步换词）
--    四码一对一映射、不增不减
-- ----------------------------------------------------------------------------
UPDATE sys_admin_role_permissions
SET permission_code = REPLACE(permission_code, 'admin:aiplatform:model-provider:', 'admin:aiplatform:provider-account:'),
    permission_name = REPLACE(permission_name, '模型供应商', '供应商账号')
WHERE permission_code LIKE 'admin:aiplatform:model-provider:%';

-- ----------------------------------------------------------------------------
-- 2) 菜单叶 id=270：模型供应商 → 供应商账号（id 不变——角色勾选不悬空）
-- ----------------------------------------------------------------------------
UPDATE sys_admin_menus
SET menu_name = '供应商账号',
    route_name = 'aiplatform_provider_account',
    route_path = '/aiplatform/provider/account',
    component = 'view.aiplatform_provider_account',
    i18n_key = 'route.aiplatform_provider_account',
    updated_at = CURRENT_TIMESTAMP
WHERE id = 270;
