-- ============================================================
-- MKT-CRM 试驾时段配额扩展来源/状态/模板关联（MKT-CRM-DSN-CR-002 §3）
-- Flyway 版本：V1.0.2
-- 说明：
--   1) crm_test_drive_slot 新增 source（MANUAL/TEMPLATE）、status（ENABLED/CLOSED）、
--      template_id、rule_id；
--   2) 新增唯一键 uk_slot (dealership_code, test_drive_date, slot_code) 与索引 idx_slot_template；
--   3) 显式回填存量行 source='MANUAL'、status='ENABLED'（存量未来行受保护，不被自动生成覆盖）；
--   4) 不修改已发布的 V1.0.0。
-- ============================================================

SET NAMES utf8mb4;

ALTER TABLE `crm_test_drive_slot`
    ADD COLUMN `source` VARCHAR(16) NOT NULL DEFAULT 'MANUAL' COMMENT '来源：MANUAL 手工/例外，TEMPLATE 模板生成' AFTER `version`,
    ADD COLUMN `status` VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED 启用 / CLOSED 关闭' AFTER `source`,
    ADD COLUMN `template_id` BIGINT DEFAULT NULL COMMENT '来源模板主键（模板生成时记录）' AFTER `status`,
    ADD COLUMN `rule_id` BIGINT DEFAULT NULL COMMENT '来源规则主键（模板生成时记录）' AFTER `template_id`,
    ADD UNIQUE KEY `uk_slot` (`dealership_code`, `test_drive_date`, `slot_code`),
    ADD KEY `idx_slot_template` (`template_id`);

-- 显式回填存量行（迁移安全：列已有默认值，历史存量一律标记手工来源且启用）
UPDATE `crm_test_drive_slot`
SET `source` = 'MANUAL',
    `status` = 'ENABLED'
WHERE `source` IS NULL
   OR `status` IS NULL
   OR `source` <> 'MANUAL'
   OR `status` <> 'ENABLED';
