package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external;

import net.hwyz.iov.cloud.edd.umr.api.service.MessageService;
import net.hwyz.iov.cloud.edd.umr.api.vo.request.MessageSendRequest;
import net.hwyz.iov.cloud.edd.umr.api.vo.result.MessageSendResponse;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmNotificationMessage;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.config.CrmProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * EDD-UMR 消息中心通知网关单元测试（US-006）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("预约试驾 - UMR 通知网关")
class UmrMessageCenterNotificationGatewayTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 25);

    @Mock
    private MessageService messageService;

    private CrmProperties properties;
    private UmrMessageCenterNotificationGateway gateway;

    @BeforeEach
    void setUp() {
        properties = new CrmProperties();
        gateway = new UmrMessageCenterNotificationGateway(messageService, properties);
        org.mockito.Mockito.lenient().when(messageService.send(any())).thenReturn(MessageSendResponse.builder()
                .acceptedCount(1).skippedCount(0).build());
    }

    @Test
    @DisplayName("提交成功通知：映射分类/模板/参数/幂等键，默认开启 APP 推送")
    void 发送提交成功通知() {
        gateway.send(message(CrmNotificationType.APPOINTMENT_SUBMITTED, "cta_1"));
        ArgumentCaptor<MessageSendRequest> captor = ArgumentCaptor.forClass(MessageSendRequest.class);
        verify(messageService).send(captor.capture());
        MessageSendRequest request = captor.getValue();
        assertEquals("TEST_DRIVE", request.getCategoryCode());
        assertEquals("CRM_TEST_DRIVE_SUBMITTED", request.getTemplateCode());
        assertEquals(List.of("u1"), request.getAccountIds());
        assertEquals("cta_1", request.getParams().get("appointmentNo"));
        assertEquals("门店1", request.getParams().get("dealershipName"));
        assertEquals("车系1", request.getParams().get("seriesName"));
        assertEquals("2026-12-25", request.getParams().get("testDriveDate"));
        assertEquals("09:00-10:00", request.getParams().get("slotTime"));
        assertEquals("CRM:APPOINTMENT_SUBMITTED:cta_1", request.getBizKey());
        assertEquals(Boolean.TRUE, request.getPush().getEnabled());
        assertEquals("MESSAGE_CENTER_NOTIFY", request.getPush().getTemplateCode());
    }

    @Test
    @DisplayName("通知类型模板映射：已确认 / 试驾前提醒")
    void 映射模板类型() {
        gateway.send(message(CrmNotificationType.APPOINTMENT_CONFIRMED, "cta_2"));
        gateway.send(message(CrmNotificationType.APPOINTMENT_REMINDER, "cta_3"));
        ArgumentCaptor<MessageSendRequest> captor = ArgumentCaptor.forClass(MessageSendRequest.class);
        verify(messageService, org.mockito.Mockito.times(2)).send(captor.capture());
        assertEquals("CRM_TEST_DRIVE_CONFIRMED", captor.getAllValues().get(0).getTemplateCode());
        assertEquals("CRM:APPOINTMENT_CONFIRMED:cta_2", captor.getAllValues().get(0).getBizKey());
        assertEquals("CRM_TEST_DRIVE_REMINDER", captor.getAllValues().get(1).getTemplateCode());
        assertEquals("CRM:APPOINTMENT_REMINDER:cta_3", captor.getAllValues().get(1).getBizKey());
    }

    @Test
    @DisplayName("关闭推送配置：不传 push，仅发站内信")
    void 关闭推送() {
        properties.getNotification().setPushEnabled(false);
        gateway.send(message(CrmNotificationType.APPOINTMENT_SUBMITTED, "cta_1"));
        ArgumentCaptor<MessageSendRequest> captor = ArgumentCaptor.forClass(MessageSendRequest.class);
        verify(messageService).send(captor.capture());
        assertNull(captor.getValue().getPush());
    }

    @Test
    @DisplayName("缺少 userId 或 appointmentNo：跳过不调用 UMR")
    void 缺少必要字段跳过() {
        gateway.send(CrmNotificationMessage.builder()
                .type(CrmNotificationType.APPOINTMENT_SUBMITTED)
                .appointmentNo("cta_1").build());
        gateway.send(CrmNotificationMessage.builder()
                .type(CrmNotificationType.APPOINTMENT_SUBMITTED)
                .userId("u1").build());
        verify(messageService, never()).send(any());
    }

    @Test
    @DisplayName("UMR 返回空响应不抛异常；UMR 异常向上抛出由调用方降级记录")
    void 响应与异常处理() {
        when(messageService.send(any())).thenReturn(null);
        assertDoesNotThrow(() -> gateway.send(message(CrmNotificationType.APPOINTMENT_SUBMITTED, "cta_1")));
        when(messageService.send(any())).thenThrow(new RuntimeException("umr down"));
        assertThrows(RuntimeException.class, () -> gateway.send(
                message(CrmNotificationType.APPOINTMENT_SUBMITTED, "cta_1")));
    }

    private CrmNotificationMessage message(CrmNotificationType type, String appointmentNo) {
        return CrmNotificationMessage.builder()
                .type(type).userId("u1").phone("13800000000")
                .appointmentNo(appointmentNo).dealershipCode("D_1").dealershipName("门店1")
                .seriesCode("CL_1").seriesName("车系1")
                .testDriveDate(DATE).slotCode("AM").slotTime("09:00-10:00").content("文案").build();
    }
}
