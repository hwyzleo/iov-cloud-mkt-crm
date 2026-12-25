# MKT-CRM 数据库版本管理说明

## Flyway 版本化策略

本项目使用 Flyway 管理 `db_crm` 中的表结构与初始化数据，配置见 `bootstrap.yml`。

- 迁移脚本目录：`mkt-crm-service/src/main/resources/db/migration/`
- 版本记录表：`db_crm.flyway_schema_history`
- `validate-on-migrate: true`：已应用迁移的版本号与校验和必须与本地脚本一致，**不得修改或重命名已发布的迁移文件**

## 版本号规则

采用三段式语义化版本号：`V{主版本}.{次版本}.{补丁版本}__{描述}.sql`。

| 版本 | 说明 |
| --- | --- |
| V1.0.0 | 预约试驾建表：试驾预约单、试驾车资源、试驾时段配额 3 张表（MKT-CRM-DSN-CR-001） |
| V1.0.1 | 试驾时段排班模板与时段规则：新增 `crm_test_drive_slot_template`、`crm_test_drive_slot_rule` 2 张表（MKT-CRM-DSN-CR-002） |
| V1.0.2 | 试驾时段配额扩展：`crm_test_drive_slot` 新增 `source`/`status`/`template_id`/`rule_id`、索引 `idx_slot_template`（复用 V1.0.0 的 `uk_slot_unique` 唯一键，不重复建唯一键），并显式回填存量 `source='MANUAL'`/`status='ENABLED'`（MKT-CRM-DSN-CR-002） |

## 注意事项

- 时间列统一为 `DATETIME(3)`，按 UTC 墙钟写入，脚本内使用 `UTC_TIMESTAMP(3)`，不要使用 `NOW()`。
- `crm_test_drive_appointment.appointment_no` 唯一；`crm_test_drive_slot` 以 `(dealership_code, test_drive_date, slot_code)` 唯一（V1.0.0 已建 `uk_slot_unique`，V1.0.2 复用该唯一键；幂等 `INSERT ... ON DUPLICATE KEY UPDATE` 依赖它）。
- `crm_test_drive_slot_template` 以 `(dealership_code, weekday)` 唯一；`crm_test_drive_slot_rule` 以 `(template_id, slot_code)` 唯一。
- 列表查询必须在 SQL 层分页（MyBatis-Plus `Page`），禁止内存分页。
