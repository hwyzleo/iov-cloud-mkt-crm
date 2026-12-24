package net.hwyz.iov.cloud.mkt.crm.service.application.service;

import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveActionCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveSlotCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveVehicleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveVehicleView;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveAppointmentStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveVehicleStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmNotificationGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmVehicleGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointment;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointmentQuery;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveVehicle;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmNotificationMessage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmDealershipGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmVehicleSeriesGateway;

/**
 * 管理后台预约试驾应用服务单元测试（US-004 / US-005 / US-006）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("预约试驾 - 管理后台应用服务")
class CrmTestDriveAdminAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-24T02:00:00Z");
    private static final LocalDate DATE = LocalDate.of(2026, 12, 25);

    @Mock
    private CrmTestDriveAppointmentRepository appointmentRepository;
    @Mock
    private CrmTestDriveVehicleRepository vehicleRepository;
    @Mock
    private CrmTestDriveSlotRepository slotRepository;
    @Mock
    private CrmVehicleGateway vehicleGateway;
    @Mock
    private CrmNotificationGateway notificationGateway;
    @Mock
    private CrmVehicleSeriesGateway vehicleSeriesGateway;
    @Mock
    private CrmDealershipGateway dealershipGateway;

    private CrmTestDriveAdminAppService service;

    @BeforeEach
    void setUp() {
        service = new CrmTestDriveAdminAppService(appointmentRepository, vehicleRepository, slotRepository,
                vehicleGateway, notificationGateway,
                new CrmTestDriveViewResolver(vehicleSeriesGateway, dealershipGateway, slotRepository),
                new CrmTestDrivePolicy(), new CrmProperties(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("确认预约：待确认→已确认并分配销售顾问、发送通知")
    void 确认预约() {
        when(appointmentRepository.findByAppointmentNo("cta_1"))
                .thenReturn(Optional.of(appointment(TestDriveAppointmentStatus.PENDING_CONFIRM)));
        when(appointmentRepository.updateWithVersion(any(), eq(0))).thenReturn(1);
        CrmTestDriveAppointmentView view = service.confirm(CrmTestDriveActionCmd.builder()
                .operator("admin").appointmentNo("cta_1").salesStaffId("staff_1").build());
        assertEquals("CONFIRMED", view.getStatus());
        assertEquals("staff_1", view.getSalesStaffId());
        verify(notificationGateway).send(argThat((CrmNotificationMessage m) ->
                m.getType() == CrmNotificationType.APPOINTMENT_CONFIRMED
                        && "13800000000".equals(m.getPhone())
                        && "u1".equals(m.getUserId())));
    }

    @Test
    @DisplayName("确认预约：非待确认状态拒绝 103009")
    void 确认预约非法流转() {
        when(appointmentRepository.findByAppointmentNo("cta_1"))
                .thenReturn(Optional.of(appointment(TestDriveAppointmentStatus.CONFIRMED)));
        CrmException ex = assertThrows(CrmException.class, () -> service.confirm(action("cta_1")));
        assertEquals(CrmErrorCode.CRM_STATE_CONFLICT.getCode(), ex.getErrorCode().getCode());
        verify(appointmentRepository, never()).updateWithVersion(any(), anyInt());
    }

    @Test
    @DisplayName("完成/爽约：已确认→已完成 / 爽约")
    void 完成与爽约() {
        when(appointmentRepository.findByAppointmentNo("cta_1"))
                .thenReturn(Optional.of(appointment(TestDriveAppointmentStatus.CONFIRMED)));
        when(appointmentRepository.updateWithVersion(any(), eq(0))).thenReturn(1);
        assertEquals("COMPLETED", service.complete(action("cta_1")).getStatus());
        assertEquals("NO_SHOW", service.noShow(action("cta_1")).getStatus());
    }

    @Test
    @DisplayName("完成：待确认状态拒绝 103009")
    void 完成非法流转() {
        when(appointmentRepository.findByAppointmentNo("cta_1"))
                .thenReturn(Optional.of(appointment(TestDriveAppointmentStatus.PENDING_CONFIRM)));
        CrmException ex = assertThrows(CrmException.class, () -> service.complete(action("cta_1")));
        assertEquals(CrmErrorCode.CRM_STATE_CONFLICT.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("后台取消：释放配额；终态拒绝 103009")
    void 后台取消() {
        when(appointmentRepository.findByAppointmentNo("cta_1"))
                .thenReturn(Optional.of(appointment(TestDriveAppointmentStatus.CONFIRMED)));
        when(appointmentRepository.updateWithVersion(any(), eq(0))).thenReturn(1);
        when(slotRepository.release(eq("D_1"), eq(DATE), eq("S1"), any())).thenReturn(1);
        CrmTestDriveAppointmentView view = service.cancel(CrmTestDriveActionCmd.builder()
                .operator("admin").appointmentNo("cta_1").cancelReason("门店闭店").build());
        assertEquals("CANCELLED", view.getStatus());
        assertEquals("门店闭店", view.getCancelReason());
        verify(slotRepository).release(eq("D_1"), eq(DATE), eq("S1"), any());

        when(appointmentRepository.findByAppointmentNo("cta_2"))
                .thenReturn(Optional.of(appointment(TestDriveAppointmentStatus.COMPLETED).toBuilder()
                        .appointmentNo("cta_2").build()));
        CrmException ex = assertThrows(CrmException.class, () -> service.cancel(action("cta_2")));
        assertEquals(CrmErrorCode.CRM_STATE_CONFLICT.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("预约列表：状态/门店/日期筛选 + 物理分页")
    void 预约列表筛选() {
        when(appointmentRepository.search(any())).thenReturn(CrmPage.<CrmTestDriveAppointment>builder()
                .items(List.of(appointment(TestDriveAppointmentStatus.PENDING_CONFIRM)))
                .total(1).page(0).size(10).build());
        CrmPageView<CrmTestDriveAppointmentView> page = service.searchAppointments(
                "pending_confirm", "D_1", DATE, 0, 10);
        assertEquals(1, page.getItems().size());
        ArgumentCaptor<CrmTestDriveAppointmentQuery> captor =
                ArgumentCaptor.forClass(CrmTestDriveAppointmentQuery.class);
        verify(appointmentRepository).search(captor.capture());
        assertEquals(TestDriveAppointmentStatus.PENDING_CONFIRM, captor.getValue().getStatus());
        assertEquals("D_1", captor.getValue().getDealershipCode());
        assertEquals(DATE, captor.getValue().getTestDriveDate());
    }

    @Test
    @DisplayName("新增试驾车资源：绑定 VIN 时校验 EDD-VMD；不存在 103014")
    void 新增试驾车资源VIN校验() {
        when(vehicleGateway.existsVin("VIN1")).thenReturn(true);
        CrmTestDriveVehicleView view = service.createVehicle(CrmTestDriveVehicleCmd.builder()
                .operator("admin").dealershipCode("D_1").seriesCode("CL_1").vin("VIN1").build());
        assertEquals("ENABLED", view.getStatus());
        ArgumentCaptor<CrmTestDriveVehicle> captor = ArgumentCaptor.forClass(CrmTestDriveVehicle.class);
        verify(vehicleRepository).insert(captor.capture());
        assertEquals("VIN1", captor.getValue().getVin());

        when(vehicleGateway.existsVin("VIN_BAD")).thenReturn(false);
        CrmException ex = assertThrows(CrmException.class, () -> service.createVehicle(
                CrmTestDriveVehicleCmd.builder().operator("admin").dealershipCode("D_1")
                        .seriesCode("CL_1").vin("VIN_BAD").build()));
        assertEquals(CrmErrorCode.CRM_VIN_NOT_FOUND.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("新增试驾车资源：不传 VIN 合法（空串落库）")
    void 新增试驾车资源无VIN() {
        service.createVehicle(CrmTestDriveVehicleCmd.builder()
                .operator("admin").dealershipCode("D_1").seriesCode("CL_1").build());
        ArgumentCaptor<CrmTestDriveVehicle> captor = ArgumentCaptor.forClass(CrmTestDriveVehicle.class);
        verify(vehicleRepository).insert(captor.capture());
        assertEquals("", captor.getValue().getVin());
        verify(vehicleGateway, never()).existsVin(anyString());
    }

    @Test
    @DisplayName("更新试驾车资源：下线生效；不存在 103016")
    void 更新试驾车资源() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(CrmTestDriveVehicle.builder()
                .id(1L).dealershipCode("D_1").seriesCode("CL_1").vin("").status(TestDriveVehicleStatus.ENABLED)
                .createdAt(NOW).updatedAt(NOW).build()));
        CrmTestDriveVehicleView view = service.updateVehicle(CrmTestDriveVehicleCmd.builder()
                .id(1L).operator("admin").dealershipCode("D_1").seriesCode("CL_1").status("OFFLINE").build());
        assertEquals("OFFLINE", view.getStatus());
        verify(vehicleRepository).update(any());

        when(vehicleRepository.findById(99L)).thenReturn(Optional.empty());
        CrmException ex = assertThrows(CrmException.class, () -> service.deleteVehicle(99L));
        assertEquals(CrmErrorCode.CRM_TEST_DRIVE_VEHICLE_NOT_FOUND.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("新增时段配额：非法时间/配额 103000，重复配置 103017")
    void 新增时段校验() {
        CrmException badTime = assertThrows(CrmException.class, () -> service.createSlot(
                slotCmd(null).startTime(LocalTime.of(10, 0)).endTime(LocalTime.of(9, 0)).build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), badTime.getErrorCode().getCode());

        CrmException badQuota = assertThrows(CrmException.class, () -> service.createSlot(
                slotCmd(null).quota(0).build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), badQuota.getErrorCode().getCode());

        when(slotRepository.findBySlot("D_1", DATE, "S1")).thenReturn(Optional.of(slot(1L, 0, 0)));
        CrmException conflict = assertThrows(CrmException.class, () -> service.createSlot(slotCmd(null).build()));
        assertEquals(CrmErrorCode.CRM_SLOT_CONFLICT.getCode(), conflict.getErrorCode().getCode());
    }

    @Test
    @DisplayName("新增时段配额成功")
    void 新增时段成功() {
        when(slotRepository.findBySlot("D_1", DATE, "S1")).thenReturn(Optional.empty());
        CrmTestDriveSlotView view = service.createSlot(slotCmd(null).build());
        assertEquals("10:00", view.getStartTime());
        assertEquals(0, view.getBookedCount());
        assertEquals(2, view.getRemainingCount());
        verify(slotRepository).insert(any());
    }

    @Test
    @DisplayName("更新时段配额：配额低于已预约 103000；有预约改编码 103009；乐观锁冲突 103009")
    void 更新时段约束() {
        when(slotRepository.findById(1L)).thenReturn(Optional.of(slot(1L, 2, 2)));
        CrmException belowBooked = assertThrows(CrmException.class,
                () -> service.updateSlot(slotCmd(1L).quota(1).build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), belowBooked.getErrorCode().getCode());

        CrmException keyChanged = assertThrows(CrmException.class,
                () -> service.updateSlot(slotCmd(1L).slotCode("S2").build()));
        assertEquals(CrmErrorCode.CRM_STATE_CONFLICT.getCode(), keyChanged.getErrorCode().getCode());

        when(slotRepository.findById(1L)).thenReturn(Optional.of(slot(1L, 2, 0)));
        when(slotRepository.findBySlot("D_1", DATE, "S1")).thenReturn(Optional.of(slot(1L, 2, 0)));
        when(slotRepository.updateWithVersion(any(), eq(0))).thenReturn(0);
        CrmException conflict = assertThrows(CrmException.class,
                () -> service.updateSlot(slotCmd(1L).quota(5).build()));
        assertEquals(CrmErrorCode.CRM_STATE_CONFLICT.getCode(), conflict.getErrorCode().getCode());
    }

    @Test
    @DisplayName("更新时段配额成功")
    void 更新时段成功() {
        when(slotRepository.findById(1L)).thenReturn(Optional.of(slot(1L, 2, 0)));
        when(slotRepository.findBySlot("D_1", DATE, "S1")).thenReturn(Optional.of(slot(1L, 2, 0)));
        when(slotRepository.updateWithVersion(any(), eq(0))).thenReturn(1);
        CrmTestDriveSlotView view = service.updateSlot(slotCmd(1L).quota(5).build());
        assertEquals(5, view.getQuota());
        assertEquals(5, view.getRemainingCount());
    }

    @Test
    @DisplayName("删除时段配额：已有预约拒绝 103009；无预约成功")
    void 删除时段() {
        when(slotRepository.findById(1L)).thenReturn(Optional.of(slot(1L, 2, 1)));
        CrmException ex = assertThrows(CrmException.class, () -> service.deleteSlot(1L));
        assertEquals(CrmErrorCode.CRM_STATE_CONFLICT.getCode(), ex.getErrorCode().getCode());
        verify(slotRepository, never()).deleteById(any());

        when(slotRepository.findById(2L)).thenReturn(Optional.of(slot(2L, 2, 0)));
        service.deleteSlot(2L);
        verify(slotRepository).deleteById(2L);
    }

    @Test
    @DisplayName("时段列表/详情：不存在 103012")
    void 时段查询() {
        when(slotRepository.findById(9L)).thenReturn(Optional.empty());
        CrmException ex = assertThrows(CrmException.class, () -> service.getSlot(9L));
        assertEquals(CrmErrorCode.CRM_SLOT_NOT_FOUND.getCode(), ex.getErrorCode().getCode());
        when(slotRepository.search(any())).thenReturn(CrmPage.<CrmTestDriveSlot>builder()
                .items(List.of()).total(0).page(0).size(10).build());
        assertTrue(service.listSlots(null, null, 0, 10).getItems().isEmpty());
    }

    private CrmTestDriveActionCmd action(String appointmentNo) {
        return CrmTestDriveActionCmd.builder().operator("admin").appointmentNo(appointmentNo).build();
    }

    private CrmTestDriveAppointment appointment(TestDriveAppointmentStatus status) {
        return CrmTestDriveAppointment.builder()
                .appointmentNo("cta_1").userId("u1").userName("张三").phone("13800000000")
                .seriesCode("CL_1").dealershipCode("D_1").testDriveDate(DATE).slotCode("S1")
                .status(status).hasLicense(true).reminderSent(false).version(0)
                .createdAt(NOW).updatedAt(NOW).build();
    }

    private CrmTestDriveSlot slot(Long id, int quota, int booked) {
        return CrmTestDriveSlot.builder()
                .id(id).dealershipCode("D_1").testDriveDate(DATE).slotCode("S1")
                .startTime(LocalTime.of(10, 0)).endTime(LocalTime.of(11, 0))
                .quota(quota).bookedCount(booked).version(0).createdAt(NOW).updatedAt(NOW).build();
    }

    private CrmTestDriveSlotCmd.CrmTestDriveSlotCmdBuilder slotCmd(Long id) {
        return CrmTestDriveSlotCmd.builder()
                .id(id).operator("admin").dealershipCode("D_1").testDriveDate(DATE).slotCode("S1")
                .startTime(LocalTime.of(10, 0)).endTime(LocalTime.of(11, 0)).quota(2);
    }
}
