-- ============================================================================
-- V28: Retire skill-draft face —— 删 skill-draft 三码存量角色绑定行＋删草稿审核叶 250
--      (issue #140 / 父 spec #137 阶段 3 退场包；aiplatform #638 技能草稿与晋升退役)
-- ============================================================================
-- Purpose: 两段 DELETE（零 UPDATE 零 INSERT——与 V27 改名迁移「改名不改数」相对，本票是减法）：
--          ① sys_admin_role_permissions：DELETE permission_code IN
--             (admin:aiplatform:skill-draft:read / :promote / :reject)。三码随技能草稿面四端点
--             （drafts 清单/详情/promote/reject）拆除而不再被 PermissionScanner 扫描注册——
--             码按字符串落库绑角色，不 DELETE 即孤儿化（角色汇总里挂永远匹配不到任何端点的
--             死码；/auth/current 仍会把它下发成"权限"）。V20 明示「无 role 种子行」，存量绑定
--             行只能来自运营手工授权——必须清。
--          ② sys_admin_menus：DELETE id=250「草稿审核」(aiplatform_skill_draft，V20 种入)。
--             sys_admin_role_menus.menu_id 外键 ON DELETE CASCADE（V3 fk_sys_admin_role_menus_menu_id）
--             ——运营手工勾过该叶的角色菜单行自动级联消亡，无需手工 DELETE（V12 先例）。
--             **id 250 保留不复用**（种子 ID 为迁移契约确定性常量——同破窗 ID=1 先例；后续新叶
--             从 320 起号）。
-- Context: Admin (sys_)
-- ============================================================================
-- Background (issue #140, GLOSSARY「技能草稿」「指派预检」「草稿审核」词条随票删除):
--   aiplatform #638 把技能草稿与晋升整条退役，admin BFF 镜像面无兼容期一次性切换（#137 约定——
--   demo 阶段口径）：技能草稿面四端点全链拆除（Controller/AppService/Client/wire＋命令 DTO）、
--   skill-draft 三码删除、菜单叶 250 DELETE。同票另拆指派预检端点（原复用 skill:assign，零码
--   变动——本迁移不动 assign 码）与设计资产包取件端点（原复用 order:read，零码变动）。
--   计数：端点 108→102、码 73→70、叶 16→15。
--
--   AiplatformMenuSeedVisibilityIntegrationTest 十五叶清单/70 码清单与本迁移同步；
--   V28SkillDraftRetirementMigrationIntegrationTest 钉死「存量绑定行物理删除＋对照码不波及＋
--   叶勾选 FK 级联」三面（既有自动化在 V28 之前库里无三码行无 250 勾选——两段 DELETE 命中 0 行，
--   逻辑未被钉住，照 V27 迁移测试先例补上）。
--
--   幂等策略：两段 DELETE 均以精确值为 WHERE——重复执行零行命中，天然幂等。
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1) 角色绑定权限码：skill-draft 三码存量行 DELETE（物理删除——码随端点退场，不改名）
--    指派预检原复用 skill:assign 不在本段：指派 PUT 在、码留专用
-- ----------------------------------------------------------------------------
DELETE FROM sys_admin_role_permissions
WHERE permission_code IN (
    'admin:aiplatform:skill-draft:read',
    'admin:aiplatform:skill-draft:promote',
    'admin:aiplatform:skill-draft:reject');

-- ----------------------------------------------------------------------------
-- 2) 菜单叶 id=250 草稿审核 DELETE（role_menus 经 FK ON DELETE CASCADE 级联；id 不复用）
--    route_name 兜底 OR 条件照 V12 先例——覆盖任何路径插入的同名悬空记录
-- ----------------------------------------------------------------------------
DELETE FROM sys_admin_menus
WHERE id = 250 OR route_name = 'aiplatform_skill_draft';
