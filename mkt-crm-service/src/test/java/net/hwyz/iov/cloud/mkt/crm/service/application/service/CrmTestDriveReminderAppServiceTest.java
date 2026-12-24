package net.hwyz.iov.cloud.mkt.crm.service.application.service;

import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveAppointmentStatus;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmNotificationGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointment;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveAppointmentRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRepository;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.config.CrmProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmNotificationMessage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmDealershipGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmVehicleSeriesGateway;

/**
 * 试驾前提醒应用服务单元测试（US-006）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("预约试驾 - 试驾前提醒")
class CrmTestDriveReminderAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-24T02:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 24);

    @Mock
    private CrmTestDriveAppointmentRepository appointmentRepository;
    @Mock
    private CrmTestDriveSlotRepository slotRepository;
    @Mock
    private CrmNotificationGateway notificationGateway;
    @Mock
    private CrmVehicleSeriesGateway vehicleSeriesGateway;
    @Mock
    private CrmDealershipGateway dealershipGateway;

    private CrmTestDriveReminderAppService service;

    @BeforeEach
    void setUp() {
        service = new CrmTestDriveReminderAppService(appointmentRepository, slotRepository,
                notificationGateway,
                new CrmTestDriveViewResolver(vehicleSeriesGateway, dealershipGateway, slotRepository),
                new CrmProperties(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("窗口内已确认未提醒预约：CAS 置标记并发送提醒")
    void 发送到期提醒() {
        CrmTestDriveAppointment due = appointment("cta_1", false);
        when(appointmentRepository.findReminderCandidates(eq(TODAY), any(LocalDate.class)))
                .thenReturn(List.of(due));
        when(slotRepository.findBySlot("D_1", TODAY, "S1"))
                .thenReturn(Optional.of(slot(TODAY, LocalTime.of(5, 0))));
        when(appointmentRepository.markReminderSent(eq("cta_1"), eq(0), any())).thenReturn(1);
        assertEquals(1, service.sendDueReminders());
        verify(notificationGateway).send(argThat((CrmNotificationMessage m) ->
                m.getType() == CrmNotificationType.APPOINTMENT_REMINDER
                        && "13800000000".equals(m.getPhone())
                        && "u1".equals(m.getUserId())));
    }

    @Test
    @DisplayName("已提醒/窗口外/时段缺失/CAS 失败：跳过不发送")
    void 跳过不满足条件预约() {
        CrmTestDriveAppointment alreadySent = appointment("cta_sent", true);
        CrmTestDriveAppointment far = appointment("cta_far", false).toBuilder()
                .testDriveDate(LocalDate.of(2026, 12, 30)).build();
        CrmTestDriveAppointment missing = appointment("cta_noslot", false).toBuilder()
                .testDriveDate(LocalDate.of(2026, 12, 25)).build();
        CrmTestDriveAppointment casFail = appointment("cta_cas", false);
        when(appointmentRepository.findReminderCandidates(eq(TODAY), any(LocalDate.class)))
                .thenReturn(List.of(alreadySent, far, missing, casFail));
        when(slotRepository.findBySlot("D_1", LocalDate.of(2026, 12, 30), "S1"))
                .thenReturn(Optional.of(slot(LocalDate.of(2026, 12, 30), LocalTime.of(5, 0))));
        when(slotRepository.findBySlot("D_1", LocalDate.of(2026, 12, 25), "S1"))
                .thenReturn(Optional.empty());
        when(slotRepository.findBySlot("D_1", TODAY, "S1"))
                .thenReturn(Optional.of(slot(TODAY, LocalTime.of(5, 0))));
        when(appointmentRepository.markReminderSent(eq("cta_cas"), eq(0), any())).thenReturn(0);

        assertEquals(0, service.sendDueReminders());
        verify(notificationGateway, never()).send(any());
    }

    @Test
    @DisplayName("发送失败不抛异常（仅记录），已发送标记保留")
    void 发送失败不阻塞() {
        when(appointmentRepository.findReminderCandidates(eq(TODAY), any(LocalDate.class)))
                .thenReturn(List.of(appointment("cta_1", false)));
        when(slotRepository.findBySlot("D_1", TODAY, "S1"))
                .thenReturn(Optional.of(slot(TODAY, LocalTime.of(5, 0))));
        when(appointmentRepository.markReminderSent(eq("cta_1"), eq(0), any())).thenReturn(1);
        doThrow(new RuntimeException("sms down")).when(notificationGateway)
                .send(any());
        assertEquals(1, service.sendDueReminders());
    }

    private CrmTestDriveAppointment appointment(String no, boolean reminderSent) {
        return CrmTestDriveAppointment.builder()
                .appointmentNo(no).userId("u1").userName("张三").phone("13800000000")
                .seriesCode("CL_1").dealershipCode("D_1").testDriveDate(TODAY).slotCode("S1")
                .status(TestDriveAppointmentStatus.CONFIRMED).hasLicense(true)
                .reminderSent(reminderSent).version(0).createdAt(NOW).updatedAt(NOW).build();
    }

    private CrmTestDriveSlot slot(LocalDate date, LocalTime start) {
        return CrmTestDriveSlot.builder()
                .id(1L).dealershipCode("D_1").testDriveDate(date).slotCode("S1")
                .startTime(start).endTime(start.plusHours(1)).quota(2).bookedCount(1).version(0).build();
    }
}
