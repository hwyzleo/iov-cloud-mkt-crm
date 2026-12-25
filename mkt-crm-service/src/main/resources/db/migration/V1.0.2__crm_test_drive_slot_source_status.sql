-- ============================================================
-- MKT-CRM 试驾时段配额扩展来源/状态/模板关联（MKT-CRM-DSN-CR-002 §3）
-- Flyway 版本：V1.0.2
-- 说明：
--   1) crm_test_drive_slot 新增 source（MANUAL/TEMPLATE）、status（ENABLED/CLOSED）、
--      template_id、rule_id；
--   2) 唯一键直接复用 V1.0.0 已创建的 uk_slot_unique
--      (dealership_code, test_drive_date, slot_code)，本版本不再重复创建同列唯一键，
--      幂等 INSERT ... ON DUPLICATE KEY UPDATE 继续由该唯一键保障；
--   3) 仅新增索引 idx_slot_template (template_id)；
--   4) 显式回填存量行 source='MANUAL'、status='ENABLED'：新增列先允许 NULL，
--      执行幂等回填语句后再收紧为 NOT NULL + 默认值，确保历史存量行一定被显式归一；
--   5) 不修改已发布的 V1.0.0。
-- ============================================================

SET NAMES utf8mb4;

ALTER TABLE `crm_test_drive_slot`
    ADD COLUMN `source` VARCHAR(16) DEFAULT NULL COMMENT '来源：MANUAL 手工/例外，TEMPLATE 模板生成' AFTER `version`,
    ADD COLUMN `status` VARCHAR(16) DEFAULT NULL COMMENT '状态：ENABLED 启用 / CLOSED 关闭' AFTER `source`,
    ADD COLUMN `template_id` BIGINT DEFAULT NULL COMMENT '来源模板主键（模板生成时记录）' AFTER `status`,
    ADD COLUMN `rule_id` BIGINT DEFAULT NULL COMMENT '来源规则主键（模板生成时记录）' AFTER `template_id`,
    ADD KEY `idx_slot_template` (`template_id`);

-- 显式幂等回填存量行：历史行在新增列后为 NULL，这里统一归一到受保护的 MANUAL + ENABLED；
-- 重复执行时仅命中异常空值/非法值行，保持迁移安全。
UPDATE `crm_test_drive_slot`
SET `source` = 'MANUAL',
    `status` = 'ENABLED'
WHERE `source` IS NULL
   OR `status` IS NULL
   OR `source` NOT IN ('MANUAL', 'TEMPLATE')
   OR `status` NOT IN ('ENABLED', 'CLOSED');

-- 回填完成后收紧列约束与默认值（后续新写入走默认 MANUAL/ENABLED）
ALTER TABLE `crm_test_drive_slot`
    MODIFY COLUMN `source` VARCHAR(16) NOT NULL DEFAULT 'MANUAL' COMMENT '来源：MANUAL 手工/例外，TEMPLATE 模板生成',
    MODIFY COLUMN `status` VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED 启用 / CLOSED 关闭';
