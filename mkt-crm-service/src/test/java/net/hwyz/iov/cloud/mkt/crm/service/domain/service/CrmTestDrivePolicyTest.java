package net.hwyz.iov.cloud.mkt.crm.service.domain.service;

import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveAppointmentStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 预约试驾领域规则测试。
 */
@DisplayName("预约试驾 - 领域规则")
class CrmTestDrivePolicyTest {

    private final CrmTestDrivePolicy policy = new CrmTestDrivePolicy();

    @Test
    @DisplayName("状态迁移白名单：合法流转通过，非法流转抛 103009")
    void 状态迁移白名单() {
        assertDoesNotThrow(() -> policy.requireTransition(
                TestDriveAppointmentStatus.PENDING_CONFIRM, TestDriveAppointmentStatus.CONFIRMED));
        assertDoesNotThrow(() -> policy.requireTransition(
                TestDriveAppointmentStatus.PENDING_CONFIRM, TestDriveAppointmentStatus.CANCELLED));
        assertDoesNotThrow(() -> policy.requireTransition(
                TestDriveAppointmentStatus.CONFIRMED, TestDriveAppointmentStatus.COMPLETED));
        assertDoesNotThrow(() -> policy.requireTransition(
                TestDriveAppointmentStatus.CONFIRMED, TestDriveAppointmentStatus.NO_SHOW));
        assertDoesNotThrow(() -> policy.requireTransition(
                TestDriveAppointmentStatus.CONFIRMED, TestDriveAppointmentStatus.CANCELLED));

        assertConflict(TestDriveAppointmentStatus.PENDING_CONFIRM, TestDriveAppointmentStatus.COMPLETED);
        assertConflict(TestDriveAppointmentStatus.PENDING_CONFIRM, TestDriveAppointmentStatus.NO_SHOW);
        assertConflict(TestDriveAppointmentStatus.COMPLETED, TestDriveAppointmentStatus.CANCELLED);
        assertConflict(TestDriveAppointmentStatus.CANCELLED, TestDriveAppointmentStatus.CONFIRMED);
        assertConflict(TestDriveAppointmentStatus.NO_SHOW, TestDriveAppointmentStatus.CONFIRMED);
    }

    @Test
    @DisplayName("自助取消/改期：终态抛 103011")
    void 终态禁止自助操作() {
        LocalDateTime slotStart = LocalDateTime.of(2026, 12, 24, 10, 0);
        LocalDateTime now = LocalDateTime.of(2026, 12, 24, 8, 0);
        for (TestDriveAppointmentStatus status : new TestDriveAppointmentStatus[]{
                TestDriveAppointmentStatus.COMPLETED,
                TestDriveAppointmentStatus.NO_SHOW,
                TestDriveAppointmentStatus.CANCELLED}) {
            CrmException ex = assertThrows(CrmException.class,
                    () -> policy.requireSelfServiceAllowed(status, slotStart, now));
            assertEquals(CrmErrorCode.CRM_APPOINTMENT_TERMINAL.getCode(), ex.getErrorCode().getCode());
        }
    }

    @Test
    @DisplayName("自助取消/改期：提前 ≥2 小时允许，恰好 2 小时允许，<2 小时拒绝 103010")
    void 两小时时间窗边界() {
        LocalDateTime slotStart = LocalDateTime.of(2026, 12, 24, 10, 0);
        // 恰好 2 小时
        assertDoesNotThrow(() -> policy.requireSelfServiceAllowed(
                TestDriveAppointmentStatus.CONFIRMED, slotStart, slotStart.minusHours(2)));
        // 3 小时
        assertDoesNotThrow(() -> policy.requireSelfServiceAllowed(
                TestDriveAppointmentStatus.PENDING_CONFIRM, slotStart, slotStart.minusHours(3)));

        CrmException late = assertThrows(CrmException.class,
                () -> policy.requireSelfServiceAllowed(TestDriveAppointmentStatus.CONFIRMED,
                        slotStart, slotStart.minusMinutes(119)));
        assertEquals(CrmErrorCode.CRM_CANCEL_RESCHEDULE_TOO_LATE.getCode(), late.getErrorCode().getCode());

        CrmException started = assertThrows(CrmException.class,
                () -> policy.requireSelfServiceAllowed(TestDriveAppointmentStatus.CONFIRMED,
                        slotStart, slotStart.plusMinutes(1)));
        assertEquals(CrmErrorCode.CRM_CANCEL_RESCHEDULE_TOO_LATE.getCode(), started.getErrorCode().getCode());
    }

    @Test
    @DisplayName("时段缺失时按 103012 拒绝")
    void 时段缺失() {
        CrmException ex = assertThrows(CrmException.class,
                () -> policy.requireSelfServiceAllowed(TestDriveAppointmentStatus.CONFIRMED,
                        null, LocalDateTime.of(2026, 12, 24, 8, 0)));
        assertEquals(CrmErrorCode.CRM_SLOT_NOT_FOUND.getCode(), ex.getErrorCode().getCode());
    }

    private void assertConflict(TestDriveAppointmentStatus from, TestDriveAppointmentStatus to) {
        CrmException ex = assertThrows(CrmException.class, () -> policy.requireTransition(from, to));
        assertEquals(CrmErrorCode.CRM_STATE_CONFLICT.getCode(), ex.getErrorCode().getCode());
    }
}
