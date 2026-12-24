-- ============================================================
-- MKT-CRM 预约试驾建表（MKT-CRM-DSN-CR-001 §3）
-- Flyway 版本：V1.0.0
-- 说明：
--   1) 共 3 张表：试驾预约单、试驾车资源、试驾时段配额；
--   2) 时间列统一 DATETIME(3)，按 UTC 墙钟存储，禁止 NOW() 写入（服务端 UTC 时钟）；
--   3) appointment_no 唯一；时段配额以 (dealership_code, test_drive_date, slot_code) 唯一；
--   4) 列表查询全部走 SQL 物理分页，索引按「过滤列 + 排序列」组织；
--   5) 预约单状态机：PENDING_CONFIRM -> CONFIRMED / CANCELLED；
--      CONFIRMED -> COMPLETED / NO_SHOW / CANCELLED；
--      COMPLETED / NO_SHOW / CANCELLED 为终态；
--   6) reminder_sent：试驾前提醒发送标记（0/1），保证定时扫描幂等。
-- ============================================================

SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 试驾预约单
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `crm_test_drive_appointment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `appointment_no` VARCHAR(64) NOT NULL COMMENT '预约单号（业务标识，唯一）',
    `user_id` VARCHAR(64) NOT NULL COMMENT '用户标识（复用现有用户体系 userId）',
    `user_name` VARCHAR(64) NOT NULL COMMENT '预约人姓名',
    `phone` VARCHAR(32) NOT NULL COMMENT '联系手机号',
    `series_code` VARCHAR(64) NOT NULL COMMENT '意向车系 code（EDD-MDM）',
    `dealership_code` VARCHAR(64) NOT NULL COMMENT '门店 code（EDD-ORG）',
    `test_drive_date` DATE NOT NULL COMMENT '试驾日期',
    `slot_code` VARCHAR(32) NOT NULL COMMENT '试驾时段 code',
    `status` VARCHAR(24) NOT NULL COMMENT '状态：PENDING_CONFIRM/CONFIRMED/COMPLETED/NO_SHOW/CANCELLED',
    `sales_staff_id` VARCHAR(64) DEFAULT NULL COMMENT '销售顾问标识（确认时分配）',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
    `has_license` TINYINT NOT NULL DEFAULT 0 COMMENT '是否持有驾照：1 有 / 0 无',
    `origin_appointment_no` VARCHAR(64) DEFAULT NULL COMMENT '改期原预约单号',
    `cancel_reason` VARCHAR(255) DEFAULT NULL COMMENT '取消原因',
    `reminder_sent` TINYINT NOT NULL DEFAULT 0 COMMENT '试驾前提醒发送标记：1 已发送 / 0 未发送',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `created_at` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `updated_at` DATETIME(3) NOT NULL COMMENT '更新时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_appointment_no` (`appointment_no`),
    KEY `idx_appointment_user_time` (`user_id`, `created_at`),
    KEY `idx_appointment_mpt_filter` (`status`, `dealership_code`, `test_drive_date`),
    KEY `idx_appointment_duplicate` (`user_id`, `dealership_code`, `series_code`, `test_drive_date`, `slot_code`, `status`),
    KEY `idx_appointment_origin` (`origin_appointment_no`),
    KEY `idx_appointment_reminder` (`status`, `reminder_sent`, `test_drive_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试驾预约单表';

-- ------------------------------------------------------------
-- 试驾车资源（门店 × 车型，可选绑定 VIN；下线后拒绝新建该门店车型预约）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `crm_test_drive_vehicle` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `dealership_code` VARCHAR(64) NOT NULL COMMENT '门店 code（EDD-ORG）',
    `series_code` VARCHAR(64) NOT NULL COMMENT '车系 code（EDD-MDM）',
    `vin` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '试驾车 VIN（可选；空串表示未绑定）',
    `status` VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED 启用 / OFFLINE 下线',
    `created_at` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `updated_at` DATETIME(3) NOT NULL COMMENT '更新时间（UTC）',
    PRIMARY KEY (`id`),
    KEY `idx_vehicle_dealership_series_status` (`dealership_code`, `series_code`, `status`),
    KEY `idx_vehicle_vin` (`vin`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试驾车资源表';

-- ------------------------------------------------------------
-- 试驾时段配额（门店 × 日期 × 时段；原子 UPDATE 扣减/释放）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `crm_test_drive_slot` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `dealership_code` VARCHAR(64) NOT NULL COMMENT '门店 code（EDD-ORG）',
    `test_drive_date` DATE NOT NULL COMMENT '试驾日期',
    `slot_code` VARCHAR(32) NOT NULL COMMENT '时段 code',
    `start_time` TIME NOT NULL COMMENT '时段开始时间',
    `end_time` TIME NOT NULL COMMENT '时段结束时间',
    `quota` INT NOT NULL DEFAULT 0 COMMENT '配额上限',
    `booked_count` INT NOT NULL DEFAULT 0 COMMENT '已预约数量',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `created_at` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `updated_at` DATETIME(3) NOT NULL COMMENT '更新时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_slot_unique` (`dealership_code`, `test_drive_date`, `slot_code`),
    KEY `idx_slot_dealership_date` (`dealership_code`, `test_drive_date`, `start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试驾时段配额表';
