package net.hwyz.iov.cloud.mkt.crm.service.application.service;

import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmDealershipGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmVehicleSeriesGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmDealershipRef;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmNotificationMessage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointment;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmVehicleSeriesRef;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 预约单视图/通知展示信息解析单元测试。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("预约试驾 - 名称与时段展示解析")
class CrmTestDriveViewResolverTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 25);

    @Mock
    private CrmVehicleSeriesGateway seriesGateway;
    @Mock
    private CrmDealershipGateway dealershipGateway;
    @Mock
    private CrmTestDriveSlotRepository slotRepository;

    private CrmTestDriveViewResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new CrmTestDriveViewResolver(seriesGateway, dealershipGateway, slotRepository);
    }

    @Test
    @DisplayName("视图回显门店/车系名称与时段展示")
    void 视图回显名称() {
        when(seriesGateway.findSeries("CL_1")).thenReturn(Optional.of(
                CrmVehicleSeriesRef.builder().code("CL_1").name("星越L").build()));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.of(
                CrmDealershipRef.builder().code("D_1").name("广州体验中心").build()));
        when(slotRepository.findBySlot("D_1", DATE, "AM")).thenReturn(Optional.of(
                CrmTestDriveSlot.builder().startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 30)).build()));

        CrmTestDriveAppointmentView view = resolver.toView(appointment("cta_1"));

        assertEquals("广州体验中心", view.getDealershipName());
        assertEquals("星越L", view.getSeriesName());
        assertEquals("09:00-10:30", view.getSlotTime());
    }

    @Test
    @DisplayName("主数据/时段缺失或不可用时回退编码，不抛异常")
    void 回退编码() {
        when(seriesGateway.findSeries("CL_1")).thenThrow(new RuntimeException("mdm down"));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.empty());
        when(slotRepository.findBySlot("D_1", DATE, "AM")).thenReturn(Optional.empty());

        CrmTestDriveAppointmentView view = resolver.toView(appointment("cta_1"));

        assertEquals("D_1", view.getDealershipName());
        assertEquals("CL_1", view.getSeriesName());
        assertEquals("AM", view.getSlotTime());
    }

    @Test
    @DisplayName("通知消息带名称/时段，供 UMR 模板渲染")
    void 通知消息带名称() {
        when(seriesGateway.findSeries("CL_1")).thenReturn(Optional.of(
                CrmVehicleSeriesRef.builder().code("CL_1").name("星越L").build()));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.of(
                CrmDealershipRef.builder().code("D_1").name("广州体验中心").build()));
        when(slotRepository.findBySlot("D_1", DATE, "AM")).thenReturn(Optional.of(
                CrmTestDriveSlot.builder().startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 30)).build()));

        CrmNotificationMessage message = resolver.toNotification(
                CrmNotificationType.APPOINTMENT_SUBMITTED, appointment("cta_1"), "文案");

        assertEquals("广州体验中心", message.getDealershipName());
        assertEquals("星越L", message.getSeriesName());
        assertEquals("09:00-10:30", message.getSlotTime());
        assertEquals("cta_1", message.getAppointmentNo());
    }

    @Test
    @DisplayName("分页视图按去重编码批量解析，避免重复查询")
    void 分页批量解析() {
        when(seriesGateway.findSeries("CL_1")).thenReturn(Optional.of(
                CrmVehicleSeriesRef.builder().code("CL_1").name("星越L").build()));
        when(dealershipGateway.findDealership("D_1")).thenReturn(Optional.of(
                CrmDealershipRef.builder().code("D_1").name("广州体验中心").build()));
        when(slotRepository.findBySlot("D_1", DATE, "AM")).thenReturn(Optional.of(
                CrmTestDriveSlot.builder().startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 30)).build()));
        CrmPage<CrmTestDriveAppointment> page = CrmPage.<CrmTestDriveAppointment>builder()
                .items(List.of(appointment("cta_1"), appointment("cta_2")))
                .total(2).page(0).size(10).build();

        CrmPageView<CrmTestDriveAppointmentView> result = resolver.toPage(page);

        assertEquals(2, result.getItems().size());
        assertEquals("广州体验中心", result.getItems().get(0).getDealershipName());
        assertEquals("星越L", result.getItems().get(1).getSeriesName());
        verify(seriesGateway, times(1)).findSeries("CL_1");
        verify(dealershipGateway, times(1)).findDealership("D_1");
        verify(slotRepository, times(1)).findBySlot("D_1", DATE, "AM");
    }

    private CrmTestDriveAppointment appointment(String no) {
        return CrmTestDriveAppointment.builder()
                .appointmentNo(no).userId("u1").userName("张三").phone("13800000000")
                .seriesCode("CL_1").dealershipCode("D_1").testDriveDate(DATE).slotCode("AM")
                .build();
    }
}
