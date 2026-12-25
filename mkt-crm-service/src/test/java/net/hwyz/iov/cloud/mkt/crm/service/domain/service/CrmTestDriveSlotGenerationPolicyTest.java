package net.hwyz.iov.cloud.mkt.crm.service.domain.service;

import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotGenerationAction;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotRuleStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotSource;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotTemplateStatus;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotRule;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotTemplate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 试驾时段自动生成领域策略单元测试（MKT-CRM-DSN-CR-002）。
 */
@DisplayName("试驾时段自动生成 - 领域策略")
class CrmTestDriveSlotGenerationPolicyTest {

    private final CrmTestDriveSlotGenerationPolicy policy = new CrmTestDriveSlotGenerationPolicy();

    @Test
    @DisplayName("weekday：0 匹配每天，1..7 匹配周一至周日")
    void weekday匹配() {
        // 2026-12-25 是周五（5）
        LocalDate friday = LocalDate.of(2026, 12, 25);
        assertTrue(policy.templateApplies(template(0, TestDriveSlotTemplateStatus.ENABLED), friday));
        assertTrue(policy.templateApplies(template(5, TestDriveSlotTemplateStatus.ENABLED), friday));
        assertFalse(policy.templateApplies(template(4, TestDriveSlotTemplateStatus.ENABLED), friday));
        assertFalse(policy.templateApplies(template(0, TestDriveSlotTemplateStatus.DISABLED), friday));
        assertFalse(policy.validWeekday(null));
        assertFalse(policy.validWeekday(-1));
        assertFalse(policy.validWeekday(8));
        assertTrue(policy.validWeekday(7));
    }

    @Test
    @DisplayName("规则生效日期范围与启用状态")
    void 规则生效日期() {
        LocalDate date = LocalDate.of(2026, 12, 25);
        CrmTestDriveSlotRule rule = rule(3, null, null);
        assertTrue(policy.ruleApplies(rule, date));
        assertTrue(policy.ruleApplies(rule.toBuilder().effectiveStartDate(date).build(), date));
        assertTrue(policy.ruleApplies(rule.toBuilder().effectiveEndDate(date).build(), date));
        assertFalse(policy.ruleApplies(rule.toBuilder().effectiveStartDate(date.plusDays(1)).build(), date));
        assertFalse(policy.ruleApplies(rule.toBuilder().effectiveEndDate(date.minusDays(1)).build(), date));
        assertFalse(policy.ruleApplies(
                rule.toBuilder().status(TestDriveSlotRuleStatus.DISABLED).build(), date));
    }

    @Test
    @DisplayName("动作判定：CREATE/RAISE_QUOTA/KEEP/SKIP_MANUAL")
    void 动作判定() {
        LocalDate date = LocalDate.of(2026, 12, 25);
        CrmTestDriveSlotRule rule = rule(3, null, null);
        assertEquals(TestDriveSlotGenerationAction.CREATE, policy.decide(null, rule));
        assertEquals(TestDriveSlotGenerationAction.SKIP_MANUAL,
                policy.decide(existing(TestDriveSlotSource.MANUAL, 1, 0, date), rule));
        assertEquals(TestDriveSlotGenerationAction.RAISE_QUOTA,
                policy.decide(existing(TestDriveSlotSource.TEMPLATE, 2, 1, date), rule));
        assertEquals(TestDriveSlotGenerationAction.KEEP,
                policy.decide(existing(TestDriveSlotSource.TEMPLATE, 3, 1, date), rule));
        assertEquals(TestDriveSlotGenerationAction.KEEP,
                policy.decide(existing(TestDriveSlotSource.TEMPLATE, 4, 1, date), rule));
    }

    @Test
    @DisplayName("目标配额不低于 booked_count（规则配额低于已预约数时取已预约数）")
    void 目标配额不低于已预约数() {
        LocalDate date = LocalDate.of(2026, 12, 25);
        CrmTestDriveSlotRule rule = rule(3, null, null);
        CrmTestDriveSlot existing = existing(TestDriveSlotSource.TEMPLATE, 2, 5, date);
        assertEquals(5, policy.targetQuota(rule, existing));
        assertEquals(TestDriveSlotGenerationAction.RAISE_QUOTA, policy.decide(existing, rule));

        CrmTestDriveSlot existingAtBooked = existing(TestDriveSlotSource.TEMPLATE, 5, 5, date);
        assertEquals(5, policy.targetQuota(rule, existingAtBooked));
        assertEquals(TestDriveSlotGenerationAction.KEEP, policy.decide(existingAtBooked, rule));
        assertEquals(3, policy.targetQuota(rule, null));
    }

    private CrmTestDriveSlotTemplate template(int weekday, TestDriveSlotTemplateStatus status) {
        return CrmTestDriveSlotTemplate.builder()
                .id(1L).dealershipCode("D1").weekday(weekday).templateName("模板").status(status).build();
    }

    private CrmTestDriveSlotRule rule(int quota, LocalDate start, LocalDate end) {
        return CrmTestDriveSlotRule.builder()
                .id(1L).templateId(1L).slotCode("S1")
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0))
                .quota(quota).effectiveStartDate(start).effectiveEndDate(end)
                .status(TestDriveSlotRuleStatus.ENABLED).build();
    }

    private CrmTestDriveSlot existing(TestDriveSlotSource source, int quota, int booked, LocalDate date) {
        return CrmTestDriveSlot.builder()
                .id(1L).dealershipCode("D1").testDriveDate(date).slotCode("S1")
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0))
                .quota(quota).bookedCount(booked).version(0)
                .source(source).status(TestDriveSlotStatus.ENABLED).build();
    }
}
