package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external;

import feign.FeignException;
import net.hwyz.iov.cloud.edd.mdm.api.vo.response.CarLinePageResponse;
import net.hwyz.iov.cloud.edd.mdm.api.vo.response.CarLineResponse;
import net.hwyz.iov.cloud.edd.org.api.enums.DealershipServiceType;
import net.hwyz.iov.cloud.edd.org.api.vo.Dealership;
import net.hwyz.iov.cloud.edd.org.api.vo.DealershipExService;
import net.hwyz.iov.cloud.edd.vmd.api.vo.response.VehicleExResponse;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmDealershipRef;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmVehicleSeriesRef;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmNotificationMessage;

/**
 * 主数据 Gateway 与 Mock 短信网关单元测试。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("预约试驾 - 外部网关")
class CrmExternalGatewayTest {

    @Mock
    private CrmMdmCarLineClient carLineClient;
    @Mock
    private CrmOrgDealershipClient dealershipClient;
    @Mock
    private CrmVmdVehicleClient vehicleClient;

    @Test
    @DisplayName("车系查询：命中映射；404/车系不存在返回空；其它异常 103013")
    void 车系网关() {
        CrmMdmVehicleSeriesGatewayImpl gateway = new CrmMdmVehicleSeriesGatewayImpl(carLineClient);
        when(carLineClient.getByCode("CL_1")).thenReturn(CarLineResponse.builder()
                .code("CL_1").name("Name").nameLocal("中文名").build());
        Optional<CrmVehicleSeriesRef> found = gateway.findSeries("CL_1");
        assertTrue(found.isPresent());
        assertEquals("中文名", found.get().getName());

        FeignException.NotFound notFound = mock(FeignException.NotFound.class);
        when(carLineClient.getByCode("CL_404")).thenThrow(notFound);
        assertTrue(gateway.findSeries("CL_404").isEmpty());

        FeignException serverError = mock(FeignException.class);
        when(serverError.contentUTF8()).thenReturn("{\"message\":\"车系不存在\"}");
        when(carLineClient.getByCode("CL_NONE")).thenThrow(serverError);
        assertTrue(gateway.findSeries("CL_NONE").isEmpty());

        FeignException unavailable = mock(FeignException.class);
        when(unavailable.status()).thenReturn(503);
        when(unavailable.contentUTF8()).thenReturn("gateway down");
        when(carLineClient.getByCode("CL_DOWN")).thenThrow(unavailable);
        CrmException ex = assertThrows(CrmException.class, () -> gateway.findSeries("CL_DOWN"));
        assertEquals(CrmErrorCode.CRM_TEMPORARILY_UNAVAILABLE.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("车系列表：映射有效车系；上游异常 103013")
    void 车系列表() {
        CrmMdmVehicleSeriesGatewayImpl gateway = new CrmMdmVehicleSeriesGatewayImpl(carLineClient);
        when(carLineClient.listAll(1, 100, "B1", false)).thenReturn(CarLinePageResponse.builder()
                .total(1L).rows(List.of(CarLineResponse.builder().code("CL_1").name("车型1").build())).build());
        List<CrmVehicleSeriesRef> list = gateway.listSeries("B1");
        assertEquals(1, list.size());
        assertEquals("CL_1", list.get(0).getCode());

        FeignException unavailable = mock(FeignException.class);
        when(unavailable.getMessage()).thenReturn("timeout");
        when(carLineClient.listAll(1, 100, "B2", false)).thenThrow(unavailable);
        CrmException ex = assertThrows(CrmException.class, () -> gateway.listSeries("B2"));
        assertEquals(CrmErrorCode.CRM_TEMPORARILY_UNAVAILABLE.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("门店查询：命中映射；空返回空；上游不可用 103013")
    void 门店网关() {
        CrmOrgDealershipGatewayImpl gateway = new CrmOrgDealershipGatewayImpl(dealershipClient);
        when(dealershipClient.getByCode("D_1")).thenReturn(DealershipExService.builder()
                .code("D_1").name("门店1").address("地址").build());
        Optional<CrmDealershipRef> found = gateway.findDealership("D_1");
        assertTrue(found.isPresent());
        assertEquals("门店1", found.get().getName());

        when(dealershipClient.getByCode("D_404")).thenReturn(null);
        assertTrue(gateway.findDealership("D_404").isEmpty());

        FeignException.NotFound notFound = mock(FeignException.NotFound.class);
        when(dealershipClient.getByCode("D_GONE")).thenThrow(notFound);
        assertTrue(gateway.findDealership("D_GONE").isEmpty());

        FeignException down = mock(FeignException.class);
        when(down.getMessage()).thenReturn("down");
        when(dealershipClient.getByCode("D_DOWN")).thenThrow(down);
        CrmException ex = assertThrows(CrmException.class, () -> gateway.findDealership("D_DOWN"));
        assertEquals(CrmErrorCode.CRM_TEMPORARILY_UNAVAILABLE.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("门店列表：映射；null 或异常按 103013")
    void 门店列表() {
        CrmOrgDealershipGatewayImpl gateway = new CrmOrgDealershipGatewayImpl(dealershipClient);
        when(dealershipClient.getDealershipList(eq(DealershipServiceType.S), eq("P1"), eq("C1"),
                eq(null), eq(null), eq(null)))
                .thenReturn(List.of(Dealership.builder().code("D_1").name("门店1").build()));
        List<CrmDealershipRef> list = gateway.listDealerships("S", "P1", "C1");
        assertEquals(1, list.size());

        when(dealershipClient.getDealershipList(eq(DealershipServiceType.S), eq(null), eq(null),
                eq(null), eq(null), eq(null))).thenReturn(null);
        CrmException ex = assertThrows(CrmException.class,
                () -> gateway.listDealerships("S", null, null));
        assertEquals(CrmErrorCode.CRM_TEMPORARILY_UNAVAILABLE.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("VIN 校验：存在 true；404/null false；异常 103013")
    void VIN网关() {
        CrmVmdVehicleGatewayImpl gateway = new CrmVmdVehicleGatewayImpl(vehicleClient);
        when(vehicleClient.getByVin("VIN1")).thenReturn(VehicleExResponse.builder().vin("VIN1").build());
        assertTrue(gateway.existsVin("VIN1"));

        when(vehicleClient.getByVin("VIN404")).thenReturn(null);
        assertFalse(gateway.existsVin("VIN404"));

        FeignException.NotFound notFound = mock(FeignException.NotFound.class);
        when(vehicleClient.getByVin("VINGONE")).thenThrow(notFound);
        assertFalse(gateway.existsVin("VINGONE"));

        FeignException down = mock(FeignException.class);
        when(down.getMessage()).thenReturn("down");
        when(vehicleClient.getByVin("VINDOWN")).thenThrow(down);
        CrmException ex = assertThrows(CrmException.class, () -> gateway.existsVin("VINDOWN"));
        assertEquals(CrmErrorCode.CRM_TEMPORARILY_UNAVAILABLE.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    @DisplayName("Mock 短信网关不抛异常")
    void Mock短信网关() {
        MockSmsNotificationGateway gateway = new MockSmsNotificationGateway();
        assertDoesNotThrow(() -> gateway.send(CrmNotificationMessage.builder()
                .type(CrmNotificationType.APPOINTMENT_SUBMITTED)
                .userId("u1").phone("13800000000").content("测试通知").build()));
    }
}
