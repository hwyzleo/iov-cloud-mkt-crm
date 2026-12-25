-- ============================================================
-- MKT-CRM 试驾时段排班模板与时段规则建表（MKT-CRM-DSN-CR-002 §3）
-- Flyway 版本：V1.0.1
-- 说明：
--   1) 新增 2 张表：试驾时段模板、试驾时段规则；
--   2) 时间列统一 DATETIME(3)，按 UTC 墙钟存储，使用 UTC_TIMESTAMP(3)，禁止 NOW()；
--   3) weekday 统一整数 0..7（0=每天，1..7=周一..周日）；
--   4) 模板以 (dealership_code, weekday) 唯一；规则以 (template_id, slot_code) 唯一。
-- ============================================================

SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 试驾时段排班模板（门店级星期模板）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `crm_test_drive_slot_template` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `dealership_code` VARCHAR(64) NOT NULL COMMENT '门店 code（EDD-ORG）',
    `weekday` TINYINT NOT NULL COMMENT '星期：0=每天，1..7=周一..周日',
    `template_name` VARCHAR(128) NOT NULL COMMENT '模板名称',
    `status` VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED 启用 / DISABLED 停用',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
    `created_at` DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)) COMMENT '创建时间（UTC）',
    `updated_at` DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)) COMMENT '更新时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_template` (`dealership_code`, `weekday`),
    KEY `idx_template_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试驾时段排班模板表';

-- ------------------------------------------------------------
-- 试驾时段规则（模板下的时段配额规则）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `crm_test_drive_slot_rule` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `template_id` BIGINT NOT NULL COMMENT '模板主键',
    `slot_code` VARCHAR(32) NOT NULL COMMENT '时段 code',
    `start_time` TIME NOT NULL COMMENT '时段开始时间',
    `end_time` TIME NOT NULL COMMENT '时段结束时间',
    `quota` INT NOT NULL DEFAULT 0 COMMENT '配额上限',
    `effective_start_date` DATE DEFAULT NULL COMMENT '生效开始日期（可空）',
    `effective_end_date` DATE DEFAULT NULL COMMENT '生效结束日期（可空）',
    `status` VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED 启用 / DISABLED 停用',
    `created_at` DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)) COMMENT '创建时间（UTC）',
    `updated_at` DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)) COMMENT '更新时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_rule` (`template_id`, `slot_code`),
    KEY `idx_rule_template_status` (`template_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试驾时段规则表';
