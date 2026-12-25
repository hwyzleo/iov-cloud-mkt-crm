package net.hwyz.iov.cloud.mkt.crm.service.domain.service;

import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotGenerationAction;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotRuleStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotSource;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotTemplateStatus;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotRule;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotTemplate;

import java.time.LocalDate;

/**
 * 试驾时段排班模板自动生成领域规则（MKT-CRM-DSN-CR-002）。
 * <p>
 * 规则：仅启用模板与启用规则参与生成；weekday 0=每天，1..7=周一..周日（UTC 业务日历）；
 * 规则生效日期范围不满足则跳过；已有 MANUAL 来源受保护；已有 TEMPLATE 来源仅在不低于
 * booked_count 的前提下补缺或调高，不覆盖 booked_count。
 *
 * @author hwyz_leo
 */
public class CrmTestDriveSlotGenerationPolicy {

    /**
     * 校验 weekday 合法（0..7）
     *
     * @param weekday 星期
     * @return 是否合法
     */
    public boolean validWeekday(Integer weekday) {
        return weekday != null && weekday >= 0 && weekday <= 7;
    }

    /**
     * 模板是否参与指定日期生成（启用 + weekday 匹配）
     *
     * @param template 模板
     * @param date     日期
     * @return 是否适用
     */
    public boolean templateApplies(CrmTestDriveSlotTemplate template, LocalDate date) {
        if (template == null || date == null) {
            return false;
        }
        if (template.getStatus() != TestDriveSlotTemplateStatus.ENABLED) {
            return false;
        }
        Integer weekday = template.getWeekday();
        if (!validWeekday(weekday)) {
            return false;
        }
        return weekday == 0 || weekday == date.getDayOfWeek().getValue();
    }

    /**
     * 规则是否参与指定日期生成（启用 + 生效日期范围包含日期）
     *
     * @param rule 规则
     * @param date 日期
     * @return 是否适用
     */
    public boolean ruleApplies(CrmTestDriveSlotRule rule, LocalDate date) {
        if (rule == null || date == null) {
            return false;
        }
        if (rule.getStatus() != TestDriveSlotRuleStatus.ENABLED) {
            return false;
        }
        if (rule.getEffectiveStartDate() != null && rule.getEffectiveStartDate().isAfter(date)) {
            return false;
        }
        return rule.getEffectiveEndDate() == null || !rule.getEffectiveEndDate().isBefore(date);
    }

    /**
     * 计算目标配额（规则配额与已预约数量取较大值，调高时不低于 booked_count）
     *
     * @param rule     规则
     * @param existing 既有配额（可空）
     * @return 目标配额
     */
    public int targetQuota(CrmTestDriveSlotRule rule, CrmTestDriveSlot existing) {
        int ruleQuota = rule == null || rule.getQuota() == null ? 0 : rule.getQuota();
        int booked = existing == null || existing.getBookedCount() == null ? 0 : existing.getBookedCount();
        return Math.max(ruleQuota, booked);
    }

    /**
     * 判定目标时段动作
     *
     * @param existing 既有配额（可空）
     * @param rule     规则
     * @return 动作
     */
    public TestDriveSlotGenerationAction decide(CrmTestDriveSlot existing, CrmTestDriveSlotRule rule) {
        if (existing == null) {
            return TestDriveSlotGenerationAction.CREATE;
        }
        if (existing.getSource() == TestDriveSlotSource.MANUAL) {
            return TestDriveSlotGenerationAction.SKIP_MANUAL;
        }
        int currentQuota = existing.getQuota() == null ? 0 : existing.getQuota();
        int target = targetQuota(rule, existing);
        return currentQuota < target ? TestDriveSlotGenerationAction.RAISE_QUOTA : TestDriveSlotGenerationAction.KEEP;
    }
}
