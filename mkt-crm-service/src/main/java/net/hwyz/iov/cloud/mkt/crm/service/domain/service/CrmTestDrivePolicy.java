package net.hwyz.iov.cloud.mkt.crm.service.domain.service;

import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveAppointmentStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 预约试驾领域规则：状态迁移白名单、自助取消/改期时间窗口。
 *
 * @author hwyz_leo
 */
public class CrmTestDrivePolicy {

    /**
     * 允许自助取消/改期的最小提前时长（小时）
     */
    public static final long SELF_SERVICE_MIN_ADVANCE_HOURS = 2L;

    private static final Map<TestDriveAppointmentStatus, Set<TestDriveAppointmentStatus>> TRANSITIONS =
            new EnumMap<>(TestDriveAppointmentStatus.class);

    static {
        TRANSITIONS.put(TestDriveAppointmentStatus.PENDING_CONFIRM,
                EnumSet.of(TestDriveAppointmentStatus.CONFIRMED, TestDriveAppointmentStatus.CANCELLED));
        TRANSITIONS.put(TestDriveAppointmentStatus.CONFIRMED,
                EnumSet.of(TestDriveAppointmentStatus.COMPLETED, TestDriveAppointmentStatus.NO_SHOW,
                        TestDriveAppointmentStatus.CANCELLED));
        TRANSITIONS.put(TestDriveAppointmentStatus.COMPLETED, EnumSet.noneOf(TestDriveAppointmentStatus.class));
        TRANSITIONS.put(TestDriveAppointmentStatus.NO_SHOW, EnumSet.noneOf(TestDriveAppointmentStatus.class));
        TRANSITIONS.put(TestDriveAppointmentStatus.CANCELLED, EnumSet.noneOf(TestDriveAppointmentStatus.class));
    }

    /**
     * 校验状态迁移是否合法（非法抛 103009）
     *
     * @param from 当前状态
     * @param to   目标状态
     */
    public void requireTransition(TestDriveAppointmentStatus from, TestDriveAppointmentStatus to) {
        if (from == null || to == null || !TRANSITIONS.getOrDefault(from,
                EnumSet.noneOf(TestDriveAppointmentStatus.class)).contains(to)) {
            throw new CrmException(CrmErrorCode.CRM_STATE_CONFLICT,
                    "不允许的状态流转: " + from + " -> " + to);
        }
    }

    /**
     * 校验预约允许自助取消/改期（终态拒绝 103011；距开始不足 2 小时拒绝 103010）
     *
     * @param status  当前状态
     * @param slotStart 时段开始时刻
     * @param now     当前时刻
     */
    public void requireSelfServiceAllowed(TestDriveAppointmentStatus status, LocalDateTime slotStart,
                                          LocalDateTime now) {
        if (status == null || status.terminal()) {
            throw new CrmException(CrmErrorCode.CRM_APPOINTMENT_TERMINAL,
                    "预约已处于终态，无法取消或改期");
        }
        if (slotStart == null) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_NOT_FOUND, "试驾时段配额不存在");
        }
        if (slotStart.isBefore(now)) {
            throw new CrmException(CrmErrorCode.CRM_CANCEL_RESCHEDULE_TOO_LATE,
                    "试驾已开始或已结束，请联系门店处理");
        }
        if (Duration.between(now, slotStart).toMinutes() < SELF_SERVICE_MIN_ADVANCE_HOURS * 60L) {
            throw new CrmException(CrmErrorCode.CRM_CANCEL_RESCHEDULE_TOO_LATE,
                    "距离试驾开始不足2小时，请联系门店处理");
        }
    }
}
