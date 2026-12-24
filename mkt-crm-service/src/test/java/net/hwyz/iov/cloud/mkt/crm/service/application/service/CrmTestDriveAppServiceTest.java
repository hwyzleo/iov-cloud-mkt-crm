package net.hwyz.iov.cloud.mkt.crm.service.application.service;

import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveCreateCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveRescheduleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveAppointmentStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmDealershipGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmNotificationGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmVehicleSeriesGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmDealershipRef;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointment;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointmentQuery;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmVehicleSeriesRef;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveAppointmentRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveVehicleRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.service.CrmTestDrivePolicy;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.config.CrmProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

/**
 * 手机端预约试驾应用服务单元测试（US-001 / US-002 / US-003 / US-006）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("预约试驾 - 手机端应用服务")
class CrmTestDriveAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-24T02:00:00Z");
    private static final LocalDate DATE = LocalDate.of(2026, 12, 25);

    @Mock
    private CrmTestDriveAppointmentRepository appointmentRepository;
    @Mock
    private CrmTestDriveVehicleRepository vehicleRepository;
    @Mock
    private CrmTestDriveSlotRepository slotRepository;
    @Mock
    private CrmVehicleSeriesGateway vehicleSeriesGateway;
    @Mock
    private CrmDealershipGateway dealershipGateway;
    @Mock
    private CrmNotificationGateway notificationGateway;

    private CrmTestDriveAppService service;

    @BeforeEach
    void setUp() {
        CrmProperties properties = new CrmProperties();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new CrmTestDriveAppService(appointmentRepository, vehicleRepository, slotRepository,
                vehicleSeriesGateway, dealershipGateway, notificationGateway,
                new CrmTestDriveViewResolver(vehicleSeriesGateway, dealershipGateway, slotRepository),
                new CrmTestDrivePolicy(), properties, clock);
    }

    @Test
    @DisplayName("提交预约成功：校验主数据与资源、扣减配额、创建待确认预约单并通知")
    void 提交预约成功() {
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.of(
                CrmVehicleSeriesRef.builder().code("CL_1").name("车型1").build()));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.of(
                CrmDealershipRef.builder().code("D_1").name("门店1").build()));
        when(vehicleRepository.existsEnabled("D_1", "CL_1")).thenReturn(true);
        when(slotRepository.findBySlot("D_1", DATE, "S1")).thenReturn(Optional.of(slot(DATE, LocalTime.of(10, 0))));
        when(appointmentRepository.findActiveDuplicate("u1", "D_1", "CL_1", DATE, "S1", null))
                .thenReturn(Optional.empty());
        when(slotRepository.tryBook(eq("D_1"), eq(DATE), eq("S1"), any())).thenReturn(1);

        CrmTestDriveAppointmentView view = service.create(CrmTestDriveCreateCmd.builder()
                .userId("u1").userName("张三").phone("13800000000")
                .seriesCode("CL_1").dealershipCode("D_1").testDriveDate(DATE).slotCode("S1")
                .remark("希望试驾").hasLicense(true).build());

        assertEquals("PENDING_CONFIRM", view.getStatus());
        assertNotNull(view.getAppointmentNo());
        assertEquals("13800000000", view.getPhone());
        assertTrue(view.getAppointmentNo().startsWith("cta_"));
        ArgumentCaptor<CrmTestDriveAppointment> captor = ArgumentCaptor.forClass(CrmTestDriveAppointment.class);
        verify(appointmentRepository).insert(captor.capture());
        assertEquals(TestDriveAppointmentStatus.PENDING_CONFIRM, captor.getValue().getStatus());
        assertEquals(0, captor.getValue().getVersion());
        assertEquals(false, captor.getValue().getOriginAppointmentNo() != null);
        verify(slotRepository).tryBook(eq("D_1"), eq(DATE), eq("S1"), any());
        verify(notificationGateway).send(argThat((CrmNotificationMessage m) ->
                m.getType() == CrmNotificationType.APPOINTMENT_SUBMITTED
                        && "13800000000".equals(m.getPhone())
                        && "u1".equals(m.getUserId())
                        && m.getAppointmentNo() != null));
    }

    @Test
    @DisplayName("提交预约：手机号必填（未传返回 103000）")
    void 提交预约手机号必填() {
        CrmException ex = assertThrows(CrmException.class, () -> service.create(createCmd().phone(" ").build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), ex.getErrorCode().getCode());
        verify(appointmentRepository, never()).insert(any());
    }

    @Test
    @DisplayName("提交预约：车系不存在 103005")
    void 车系不存在() {
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.empty());
        CrmException ex = assertThrows(CrmException.class, () -> service.create(createCmd().build()));
        assertEquals(CrmErrorCode.CRM_SERIES_NOT_FOUND.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("提交预约：门店不存在 103006")
    void 门店不存在() {
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.of(series()));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.empty());
        CrmException ex = assertThrows(CrmException.class, () -> service.create(createCmd().build()));
        assertEquals(CrmErrorCode.CRM_DEALERSHIP_NOT_FOUND.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("提交预约：试驾车资源未启用 103007")
    void 资源未启用() {
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.of(series()));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.of(dealership()));
        when(vehicleRepository.existsEnabled("D_1", "CL_1")).thenReturn(false);
        CrmException ex = assertThrows(CrmException.class, () -> service.create(createCmd().build()));
        assertEquals(CrmErrorCode.CRM_TEST_DRIVE_VEHICLE_UNAVAILABLE.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("提交预约：时段配额不存在 103012")
    void 时段不存在() {
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.of(series()));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.of(dealership()));
        when(vehicleRepository.existsEnabled("D_1", "CL_1")).thenReturn(true);
        when(slotRepository.findBySlot("D_1", DATE, "S1")).thenReturn(Optional.empty());
        CrmException ex = assertThrows(CrmException.class, () -> service.create(createCmd().build()));
        assertEquals(CrmErrorCode.CRM_SLOT_NOT_FOUND.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("提交预约：重复预约返回已存在预约单号 103008")
    void 重复预约() {
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.of(series()));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.of(dealership()));
        when(vehicleRepository.existsEnabled("D_1", "CL_1")).thenReturn(true);
        when(slotRepository.findBySlot("D_1", DATE, "S1")).thenReturn(Optional.of(slot(DATE, LocalTime.of(10, 0))));
        when(appointmentRepository.findActiveDuplicate("u1", "D_1", "CL_1", DATE, "S1", null))
                .thenReturn(Optional.of(CrmTestDriveAppointment.builder().appointmentNo("cta_exist").build()));
        CrmException ex = assertThrows(CrmException.class, () -> service.create(createCmd().build()));
        assertEquals(CrmErrorCode.CRM_DUPLICATE_APPOINTMENT.getCode(), ex.getErrorCode().getCode());
        assertTrue(ex.getMessage().contains("cta_exist"));
        verify(slotRepository, never()).tryBook(anyString(), any(), anyString(), any());
    }

    @Test
    @DisplayName("提交预约：配额已满 103004，不创建预约单")
    void 配额已满() {
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.of(series()));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.of(dealership()));
        when(vehicleRepository.existsEnabled("D_1", "CL_1")).thenReturn(true);
        when(slotRepository.findBySlot("D_1", DATE, "S1")).thenReturn(Optional.of(slot(DATE, LocalTime.of(10, 0))));
        when(appointmentRepository.findActiveDuplicate("u1", "D_1", "CL_1", DATE, "S1", null))
                .thenReturn(Optional.empty());
        when(slotRepository.tryBook(eq("D_1"), eq(DATE), eq("S1"), any())).thenReturn(0);
        CrmException ex = assertThrows(CrmException.class, () -> service.create(createCmd().build()));
        assertEquals(CrmErrorCode.CRM_SLOT_FULL.getCode(), ex.getErrorCode().getCode());
        verify(appointmentRepository, never()).insert(any());
        verify(notificationGateway, never()).send(any());
    }

    @Test
    @DisplayName("提交预约：通知失败不阻塞主流程")
    void 通知失败不阻塞() {
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.of(series()));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.of(dealership()));
        when(vehicleRepository.existsEnabled("D_1", "CL_1")).thenReturn(true);
        when(slotRepository.findBySlot("D_1", DATE, "S1")).thenReturn(Optional.of(slot(DATE, LocalTime.of(10, 0))));
        when(appointmentRepository.findActiveDuplicate("u1", "D_1", "CL_1", DATE, "S1", null))
                .thenReturn(Optional.empty());
        when(slotRepository.tryBook(eq("D_1"), eq(DATE), eq("S1"), any())).thenReturn(1);
        doThrow(new RuntimeException("sms down")).when(notificationGateway)
                .send(any());
        CrmTestDriveAppointmentView view = service.create(createCmd().build());
        assertEquals("PENDING_CONFIRM", view.getStatus());
        verify(appointmentRepository).insert(any());
    }

    @Test
    @DisplayName("我的预约：仅查本人、物理分页并倒序")
    void 我的预约() {
        CrmTestDriveAppointment appointment = CrmTestDriveAppointment.builder()
                .appointmentNo("cta_1").userId("u1").status(TestDriveAppointmentStatus.PENDING_CONFIRM)
                .testDriveDate(DATE).slotCode("S1").build();
        when(appointmentRepository.search(any())).thenReturn(CrmPage.<CrmTestDriveAppointment>builder()
                .items(List.of(appointment)).total(1).page(0).size(10).build());
        CrmPageView<CrmTestDriveAppointmentView> page = service.listMine("u1", 0, 10);
        assertEquals(1, page.getItems().size());
        ArgumentCaptor<CrmTestDriveAppointmentQuery> captor =
                ArgumentCaptor.forClass(CrmTestDriveAppointmentQuery.class);
        verify(appointmentRepository).search(captor.capture());
        assertEquals("u1", captor.getValue().getUserId());
        assertEquals(0, captor.getValue().getPage());
        assertEquals(10, captor.getValue().getSize());
    }

    @Test
    @DisplayName("我的预约：未登录 103003；分页越界 103000")
    void 我的预约参数校验() {
        CrmException unauthenticated = assertThrows(CrmException.class,
                () -> service.listMine(null, 0, 10));
        assertEquals(CrmErrorCode.CRM_UNAUTHENTICATED.getCode(), unauthenticated.getErrorCode().getCode());
        CrmException badSize = assertThrows(CrmException.class,
                () -> service.listMine("u1", 0, 999));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), badSize.getErrorCode().getCode());
    }

    @Test
    @DisplayName("预约详情：不存在 103001，非本人 103002")
    void 详情权限() {
        when(appointmentRepository.findByAppointmentNo("cta_x")).thenReturn(Optional.empty());
        CrmException notFound = assertThrows(CrmException.class,
                () -> service.detail("u1", "cta_x"));
        assertEquals(CrmErrorCode.CRM_APPOINTMENT_NOT_FOUND.getCode(), notFound.getErrorCode().getCode());

        when(appointmentRepository.findByAppointmentNo("cta_1")).thenReturn(Optional.of(
                CrmTestDriveAppointment.builder().appointmentNo("cta_1").userId("u2").build()));
        CrmException forbidden = assertThrows(CrmException.class,
                () -> service.detail("u1", "cta_1"));
        assertEquals(CrmErrorCode.CRM_NO_PERMISSION.getCode(), forbidden.getErrorCode().getCode());
    }

    @Test
    @DisplayName("取消预约：≥2 小时成功并释放配额")
    void 取消预约成功() {
        CrmTestDriveAppointment appointment = appointment(TestDriveAppointmentStatus.PENDING_CONFIRM);
        when(appointmentRepository.findByAppointmentNo("cta_1")).thenReturn(Optional.of(appointment));
        when(slotRepository.findBySlot("D_1", DATE, "S1"))
                .thenReturn(Optional.of(slot(DATE, LocalTime.of(5, 0))));
        when(appointmentRepository.updateWithVersion(any(), eq(0))).thenReturn(1);
        CrmTestDriveAppointmentView view = service.cancel("u1", "cta_1", "行程冲突");
        assertEquals("CANCELLED", view.getStatus());
        assertEquals("行程冲突", view.getCancelReason());
        verify(slotRepository).release(eq("D_1"), eq(DATE), eq("S1"), any());
    }

    @Test
    @DisplayName("取消预约：距开始 <2 小时拒绝 103010")
    void 取消预约不足两小时() {
        CrmTestDriveAppointment appointment = appointment(TestDriveAppointmentStatus.CONFIRMED);
        when(appointmentRepository.findByAppointmentNo("cta_1")).thenReturn(Optional.of(appointment));
        when(slotRepository.findBySlot("D_1", DATE, "S1"))
                .thenReturn(Optional.of(slot(LocalDate.of(2026, 12, 24), LocalTime.of(3, 30))));
        CrmException ex = assertThrows(CrmException.class,
                () -> service.cancel("u1", "cta_1", null));
        assertEquals(CrmErrorCode.CRM_CANCEL_RESCHEDULE_TOO_LATE.getCode(), ex.getErrorCode().getCode());
        verify(slotRepository, never()).release(anyString(), any(), anyString(), any());
    }

    @Test
    @DisplayName("取消预约：终态拒绝 103011")
    void 取消预约终态() {
        CrmTestDriveAppointment appointment = appointment(TestDriveAppointmentStatus.COMPLETED);
        when(appointmentRepository.findByAppointmentNo("cta_1")).thenReturn(Optional.of(appointment));
        when(slotRepository.findBySlot("D_1", DATE, "S1"))
                .thenReturn(Optional.of(slot(DATE, LocalTime.of(5, 0))));
        CrmException ex = assertThrows(CrmException.class,
                () -> service.cancel("u1", "cta_1", null));
        assertEquals(CrmErrorCode.CRM_APPOINTMENT_TERMINAL.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("改期成功：取消原单释放配额 + 新单记录原单号")
    void 改期成功() {
        CrmTestDriveAppointment original = appointment(TestDriveAppointmentStatus.CONFIRMED);
        LocalDate newDate = LocalDate.of(2026, 12, 26);
        when(appointmentRepository.findByAppointmentNo("cta_1")).thenReturn(Optional.of(original));
        when(slotRepository.findBySlot("D_1", DATE, "S1"))
                .thenReturn(Optional.of(slot(DATE, LocalTime.of(5, 0))));
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.of(series()));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.of(dealership()));
        when(vehicleRepository.existsEnabled("D_1", "CL_1")).thenReturn(true);
        when(slotRepository.findBySlot("D_1", newDate, "S2"))
                .thenReturn(Optional.of(slot(newDate, LocalTime.of(14, 0))));
        when(appointmentRepository.findActiveDuplicate("u1", "D_1", "CL_1", newDate, "S2", "cta_1"))
                .thenReturn(Optional.empty());
        when(appointmentRepository.updateWithVersion(any(), eq(0))).thenReturn(1);
        when(slotRepository.tryBook(eq("D_1"), eq(newDate), eq("S2"), any())).thenReturn(1);

        CrmTestDriveAppointmentView view = service.reschedule(CrmTestDriveRescheduleCmd.builder()
                .userId("u1").appointmentNo("cta_1").testDriveDate(newDate).slotCode("S2")
                .remark("改期备注").build());

        assertEquals(newDate, view.getTestDriveDate());
        assertEquals("S2", view.getSlotCode());
        assertEquals("D_1", view.getDealershipCode());
        assertEquals("CL_1", view.getSeriesCode());
        assertEquals("cta_1", view.getOriginAppointmentNo());
        assertEquals("PENDING_CONFIRM", view.getStatus());
        assertTrue(view.getAppointmentNo().startsWith("cta_"));
        verify(slotRepository).release(eq("D_1"), eq(DATE), eq("S1"), any());
        verify(slotRepository).tryBook(eq("D_1"), eq(newDate), eq("S2"), any());
        verify(appointmentRepository).insert(any());
        verify(notificationGateway).send(argThat((CrmNotificationMessage m) ->
                m.getType() == CrmNotificationType.APPOINTMENT_SUBMITTED
                        && "13800000000".equals(m.getPhone())
                        && "D_1".equals(m.getDealershipCode())));
    }

    @Test
    @DisplayName("改期：可更换门店/车系，按目标门店车系校验主数据、资源、配额与重复预约")
    void 改期可更换门店与车系() {
        CrmTestDriveAppointment original = appointment(TestDriveAppointmentStatus.CONFIRMED);
        LocalDate newDate = LocalDate.of(2026, 12, 27);
        when(appointmentRepository.findByAppointmentNo("cta_1")).thenReturn(Optional.of(original));
        when(slotRepository.findBySlot("D_1", DATE, "S1"))
                .thenReturn(Optional.of(slot(DATE, LocalTime.of(5, 0))));
        when(vehicleSeriesGateway.findSeries("CL_2")).thenReturn(Optional.of(
                CrmVehicleSeriesRef.builder().code("CL_2").name("车型2").build()));
        when(dealershipGateway.findDealership("D_2")).thenReturn(Optional.of(
                CrmDealershipRef.builder().code("D_2").name("门店2").build()));
        when(vehicleRepository.existsEnabled("D_2", "CL_2")).thenReturn(true);
        when(slotRepository.findBySlot("D_2", newDate, "S9"))
                .thenReturn(Optional.of(slot(newDate, LocalTime.of(14, 0))));
        when(appointmentRepository.findActiveDuplicate("u1", "D_2", "CL_2", newDate, "S9", "cta_1"))
                .thenReturn(Optional.empty());
        when(appointmentRepository.updateWithVersion(any(), eq(0))).thenReturn(1);
        when(slotRepository.tryBook(eq("D_2"), eq(newDate), eq("S9"), any())).thenReturn(1);

        CrmTestDriveAppointmentView view = service.reschedule(CrmTestDriveRescheduleCmd.builder()
                .userId("u1").appointmentNo("cta_1").testDriveDate(newDate).slotCode("S9")
                .dealershipCode(" D_2 ").seriesCode(" CL_2 ").remark("换店换车型").build());

        assertEquals("D_2", view.getDealershipCode());
        assertEquals("CL_2", view.getSeriesCode());
        assertEquals(newDate, view.getTestDriveDate());
        assertEquals("S9", view.getSlotCode());
        assertEquals("cta_1", view.getOriginAppointmentNo());
        verify(slotRepository).release(eq("D_1"), eq(DATE), eq("S1"), any());
        verify(slotRepository).tryBook(eq("D_2"), eq(newDate), eq("S9"), any());
        verify(appointmentRepository).insert(any());
        verify(notificationGateway).send(argThat((CrmNotificationMessage m) ->
                m.getType() == CrmNotificationType.APPOINTMENT_SUBMITTED
                        && "D_2".equals(m.getDealershipCode())
                        && "CL_2".equals(m.getSeriesCode())));
    }

    @Test
    @DisplayName("改期：更换到未启用试驾车资源的门店/车系拒绝 103007")
    void 改期更换门店车系资源未启用() {
        CrmTestDriveAppointment original = appointment(TestDriveAppointmentStatus.CONFIRMED);
        LocalDate newDate = LocalDate.of(2026, 12, 27);
        when(appointmentRepository.findByAppointmentNo("cta_1")).thenReturn(Optional.of(original));
        when(slotRepository.findBySlot("D_1", DATE, "S1"))
                .thenReturn(Optional.of(slot(DATE, LocalTime.of(5, 0))));
        when(vehicleSeriesGateway.findSeries("CL_2")).thenReturn(Optional.of(
                CrmVehicleSeriesRef.builder().code("CL_2").name("车型2").build()));
        when(dealershipGateway.findDealership("D_2")).thenReturn(Optional.of(
                CrmDealershipRef.builder().code("D_2").name("门店2").build()));
        when(vehicleRepository.existsEnabled("D_2", "CL_2")).thenReturn(false);

        CrmException ex = assertThrows(CrmException.class, () -> service.reschedule(
                CrmTestDriveRescheduleCmd.builder().userId("u1").appointmentNo("cta_1")
                        .testDriveDate(newDate).slotCode("S9")
                        .dealershipCode("D_2").seriesCode("CL_2").build()));
        assertEquals(CrmErrorCode.CRM_TEST_DRIVE_VEHICLE_UNAVAILABLE.getCode(),
                ex.getErrorCode().getCode());
        verify(slotRepository, never()).tryBook(anyString(), any(), anyString(), any());
    }

    @Test
    @DisplayName("改期：新时段已满 103004")
    void 改期新时段已满() {
        CrmTestDriveAppointment original = appointment(TestDriveAppointmentStatus.CONFIRMED);
        LocalDate newDate = LocalDate.of(2026, 12, 26);
        when(appointmentRepository.findByAppointmentNo("cta_1")).thenReturn(Optional.of(original));
        when(slotRepository.findBySlot("D_1", DATE, "S1"))
                .thenReturn(Optional.of(slot(DATE, LocalTime.of(5, 0))));
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.of(series()));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.of(dealership()));
        when(vehicleRepository.existsEnabled("D_1", "CL_1")).thenReturn(true);
        when(slotRepository.findBySlot("D_1", newDate, "S2"))
                .thenReturn(Optional.of(slot(newDate, LocalTime.of(14, 0))));
        when(appointmentRepository.findActiveDuplicate("u1", "D_1", "CL_1", newDate, "S2", "cta_1"))
                .thenReturn(Optional.empty());
        when(appointmentRepository.updateWithVersion(any(), eq(0))).thenReturn(1);
        when(slotRepository.tryBook(eq("D_1"), eq(newDate), eq("S2"), any())).thenReturn(0);

        CrmException ex = assertThrows(CrmException.class, () -> service.reschedule(
                CrmTestDriveRescheduleCmd.builder().userId("u1").appointmentNo("cta_1")
                        .testDriveDate(newDate).slotCode("S2").build()));
        assertEquals(CrmErrorCode.CRM_SLOT_FULL.getCode(), ex.getErrorCode().getCode());
        verify(appointmentRepository, never()).insert(any());
    }

    @Test
    @DisplayName("改期：新时段重复预约返回已存在单号 103008")
    void 改期重复预约() {
        CrmTestDriveAppointment original = appointment(TestDriveAppointmentStatus.CONFIRMED);
        LocalDate newDate = LocalDate.of(2026, 12, 26);
        when(appointmentRepository.findByAppointmentNo("cta_1")).thenReturn(Optional.of(original));
        when(slotRepository.findBySlot("D_1", DATE, "S1"))
                .thenReturn(Optional.of(slot(DATE, LocalTime.of(5, 0))));
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.of(series()));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.of(dealership()));
        when(vehicleRepository.existsEnabled("D_1", "CL_1")).thenReturn(true);
        when(slotRepository.findBySlot("D_1", newDate, "S2"))
                .thenReturn(Optional.of(slot(newDate, LocalTime.of(14, 0))));
        when(appointmentRepository.findActiveDuplicate("u1", "D_1", "CL_1", newDate, "S2", "cta_1"))
                .thenReturn(Optional.of(CrmTestDriveAppointment.builder().appointmentNo("cta_other").build()));
        CrmException ex = assertThrows(CrmException.class, () -> service.reschedule(
                CrmTestDriveRescheduleCmd.builder().userId("u1").appointmentNo("cta_1")
                        .testDriveDate(newDate).slotCode("S2").build()));
        assertEquals(CrmErrorCode.CRM_DUPLICATE_APPOINTMENT.getCode(), ex.getErrorCode().getCode());
        assertTrue(ex.getMessage().contains("cta_other"));
    }

    @Test
    @DisplayName("预约单视图转换：附件字段映射完整")
    void 视图字段映射() {
        CrmTestDriveAppointment appointment = appointment(TestDriveAppointmentStatus.CONFIRMED)
                .toBuilder().salesStaffId("staff_1").remark("备注").cancelReason(null).build();
        when(appointmentRepository.findByAppointmentNo("cta_1")).thenReturn(Optional.of(appointment));
        CrmTestDriveAppointmentView view = service.detail("u1", "cta_1");
        assertEquals("staff_1", view.getSalesStaffId());
        assertEquals("备注", view.getRemark());
        assertEquals(Boolean.TRUE, view.getHasLicense());
        assertNull(view.getCancelReason());
    }

    private CrmTestDriveCreateCmd.CrmTestDriveCreateCmdBuilder createCmd() {
        return CrmTestDriveCreateCmd.builder()
                .userId("u1").userName("张三").phone("13800000000")
                .seriesCode("CL_1").dealershipCode("D_1").testDriveDate(DATE).slotCode("S1")
                .remark("希望试驾").hasLicense(true);
    }

    private CrmTestDriveAppointment appointment(TestDriveAppointmentStatus status) {
        return CrmTestDriveAppointment.builder()
                .appointmentNo("cta_1").userId("u1").userName("张三").phone("13800000000")
                .seriesCode("CL_1").dealershipCode("D_1").testDriveDate(DATE).slotCode("S1")
                .status(status).hasLicense(true).reminderSent(false).version(0)
                .createdAt(NOW).updatedAt(NOW).build();
    }

    private CrmTestDriveSlot slot(LocalDate date, LocalTime start) {
        return CrmTestDriveSlot.builder()
                .id(1L).dealershipCode("D_1").testDriveDate(date).slotCode("S1")
                .startTime(start).endTime(start.plusHours(1)).quota(2).bookedCount(0).version(0).build();
    }

    private CrmVehicleSeriesRef series() {
        return CrmVehicleSeriesRef.builder().code("CL_1").name("车型1").build();
    }

    private CrmDealershipRef dealership() {
        return CrmDealershipRef.builder().code("D_1").name("门店1").build();
    }
}
