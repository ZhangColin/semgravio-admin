-- ============================================================================
-- V27: Rename menus & permissions —— 「模型档位」全链改名「模型配置」
--      (issue #138 / 父 spec #137 阶段 1；aiplatform #554 模型配置改名)
-- ============================================================================
-- Purpose: 两段 UPDATE（零 INSERT 零 DELETE——改名不改数）：
--          ① sys_admin_role_permissions：存量角色绑定的权限码值
--             admin:aiplatform:model-tier:{read,create,update,delete} → model-config:*（码按
--             字符串落库绑角色；@RequirePermission 改名后旧码不再被 PermissionScanner 扫描
--             注册，不 UPDATE 即孤儿化——持有旧码的角色对新端点一律 403）；permission_name
--             随行换词（模型档位→模型配置）。
--          ② sys_admin_menus：叶子 id=280「模型档位」(aiplatform_model_tier) → 「模型配置」
--             (aiplatform_model_config)，menu_name/route_name/route_path/component/i18n_key
--             五列一次改到位；**id 不变** → 既有 sys_admin_role_menus 角色勾选不悬空
--             （V5/V6「UPDATE in place 保分配连续性」先例）。
-- Context: Admin (sys_)
-- ============================================================================
-- Background (issue #138, GLOSSARY「模型配置语义键」词条——由「模型档位语义键」改写):
--   aiplatform #554 把模型档位域整体改名为模型配置：旧路径 /api/backoffice/model-tiers
--   六端点已拆，由 /model-configs 六个同形端点顶替（路径段与载荷字段 tierKey→configKey，
--   并随 #370 扩 thinkingEnabled 深度思考开关），旧名「模型档位」停用。admin BFF 镜像面
--   无兼容期一次性切换（#137 约定——demo 阶段口径）：Controller/AppService/Client/wire
--   DTO 全链换名，权限码 model-tier:* → model-config:*（留痕读面仍复用 read 不变），菜单叶
--   随路径改名。
--
--   计数不变：端点 103、码 70、叶 16（六端点同数替换、四码同数改名、叶 id 不变）——
--   AiplatformNorthboundSmokeIntegrationTest 端点/码清单精确相等断言换新路径/新码内容，
--   AiplatformMenuSeedVisibilityIntegrationTest 十六叶 route_name 换 aiplatform_model_config。
--
--   route_path 按 elegant-router 正典推导（V21 教训：'/' + routeName.replaceAll('_','/')）
--   ——aiplatform_model_config → /aiplatform/model/config；MenuSeedRoutePathCanonIntegrationTest
--   钉死。icon 沿用 carbon:layers（V23 已对照 admin-web 锁定 @iconify/json 离线集核实），
--   本票不动图标。
--
--   幂等策略：两段 UPDATE 均以旧值为 WHERE 条件——重复执行零行命中，天然幂等。
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1) 角色绑定权限码值：model-tier:* → model-config:*（码与显示名同步换词）
--    留痕读面复用 read 不变（仍一码挂三读端点），四码一对一映射、不增不减
-- ----------------------------------------------------------------------------
UPDATE sys_admin_role_permissions
SET permission_code = REPLACE(permission_code, 'admin:aiplatform:model-tier:', 'admin:aiplatform:model-config:'),
    permission_name = REPLACE(permission_name, '模型档位', '模型配置')
WHERE permission_code LIKE 'admin:aiplatform:model-tier:%';

-- ----------------------------------------------------------------------------
-- 2) 菜单叶 id=280：模型档位 → 模型配置（id 不变——角色勾选不悬空）
-- ----------------------------------------------------------------------------
UPDATE sys_admin_menus
SET menu_name = '模型配置',
    route_name = 'aiplatform_model_config',
    route_path = '/aiplatform/model/config',
    component = 'view.aiplatform_model_config',
    i18n_key = 'route.aiplatform_model_config',
    updated_at = CURRENT_TIMESTAMP
WHERE id = 280;
