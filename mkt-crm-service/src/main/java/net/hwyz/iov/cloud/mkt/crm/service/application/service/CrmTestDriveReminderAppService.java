package net.hwyz.iov.cloud.mkt.crm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmNotificationGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmNotificationMessage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointment;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveAppointmentRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRepository;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.config.CrmProperties;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 试驾前提醒应用服务（US-006）。
 * <p>
 * 扫描「已确认 + 未提醒 + 时段开始时间在提前窗口内」的预约，先以 CAS 置 reminder_sent 再发送，
 * 避免并发/重入重复提醒；通知失败仅记录，不阻塞。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CrmTestDriveReminderAppService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CrmTestDriveAppointmentRepository appointmentRepository;
    private final CrmTestDriveSlotRepository slotRepository;
    private final CrmNotificationGateway notificationGateway;
    private final CrmTestDriveViewResolver viewResolver;
    private final CrmProperties properties;
    private final Clock crmClock;

    /**
     * 发送到期的试驾前提醒
     *
     * @return 本次成功标记并尝试发送的数量
     */
    public int sendDueReminders() {
        LocalDateTime now = LocalDateTime.now(crmClock);
        LocalDateTime windowEnd = now.plusMinutes(properties.getReminder().getLeadMinutes());
        List<CrmTestDriveAppointment> candidates = appointmentRepository.findReminderCandidates(
                now.toLocalDate(), windowEnd.toLocalDate());
        int sent = 0;
        for (CrmTestDriveAppointment appointment : candidates) {
            if (Boolean.TRUE.equals(appointment.getReminderSent())) {
                continue;
            }
            CrmTestDriveSlot slot = slotRepository.findBySlot(appointment.getDealershipCode(),
                    appointment.getTestDriveDate(), appointment.getSlotCode()).orElse(null);
            if (slot == null) {
                log.warn("试驾前提醒跳过：时段配额不存在, appointmentNo={}", appointment.getAppointmentNo());
                continue;
            }
            LocalDateTime slotStart = slot.startDateTime();
            if (slotStart.isBefore(now) || slotStart.isAfter(windowEnd)) {
                continue;
            }
            int expectedVersion = appointment.getVersion() == null ? 0 : appointment.getVersion();
            Instant nowInstant = Instant.now(crmClock);
            if (appointmentRepository.markReminderSent(appointment.getAppointmentNo(),
                    expectedVersion, nowInstant) == 0) {
                continue;
            }
            sent++;
            try {
                notificationGateway.send(viewResolver.toNotification(CrmNotificationType.APPOINTMENT_REMINDER,
                        appointment, "提醒：您预约的试驾（单号：" + appointment.getAppointmentNo() + "）将于 "
                                + slotStart.format(TIME_FORMAT) + " 开始，请准时到店。"));
            } catch (RuntimeException exception) {
                log.warn("试驾前提醒发送失败（不阻塞）: appointmentNo={}, cause={}",
                        appointment.getAppointmentNo(), exception.getMessage());
            }
        }
        return sent;
    }
}
