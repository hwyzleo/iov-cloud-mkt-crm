package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.controller.mobile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.handler.CrmExceptionHandler;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveCreateCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveRescheduleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmMobileTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveAppService;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveMetaAppService;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 手机端预约试驾 API 契约测试（US-001 / US-002 / US-003）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("手机端预约试驾 - 契约")
class MobileCrmTestDriveControllerTest {

    private static final String BASE = "/api/mobile/crm/v1/test-drive";

    @Mock
    private CrmTestDriveAppService appService;
    @Mock
    private CrmTestDriveMetaAppService metaAppService;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new MobileCrmTestDriveController(appService, metaAppService))
                .setControllerAdvice(new CrmExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
        SecurityContextHolder.setUserId("u1");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.setLocalMap(null);
    }

    @Test
    @DisplayName("创建预约：身份取安全上下文并返回预约视图")
    void 创建预约() throws Exception {
        when(appService.create(any())).thenReturn(CrmTestDriveAppointmentView.builder()
                .appointmentNo("cta_1").userId("u1").status("PENDING_CONFIRM").build());
        mockMvc.perform(post(BASE + "/appointments").contentType("application/json")
                        .content("{\"userName\":\"张三\",\"phone\":\"13800000000\",\"seriesCode\":\"CL_1\","
                                + "\"dealershipCode\":\"D_1\",\"testDriveDate\":\"2026-12-25\","
                                + "\"slotCode\":\"S1\",\"hasLicense\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("000000"))
                .andExpect(jsonPath("$.data.appointmentNo").value("cta_1"));
        ArgumentCaptor<CrmTestDriveCreateCmd> captor = ArgumentCaptor.forClass(CrmTestDriveCreateCmd.class);
        verify(appService).create(captor.capture());
        assertEquals("u1", captor.getValue().getUserId());
        assertEquals(LocalDate.of(2026, 12, 25), captor.getValue().getTestDriveDate());
    }

    @Test
    @DisplayName("我的预约：分页参数透传")
    void 我的预约() throws Exception {
        when(appService.listMine("u1", 0, 10)).thenReturn(CrmPageView.<CrmTestDriveAppointmentView>builder()
                .items(List.of()).total(0).page(0).size(10).build());
        mockMvc.perform(get(BASE + "/appointments").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
    }

    @Test
    @DisplayName("我的预约：未登录 401")
    void 未登录() throws Exception {
        SecurityContextHolder.setLocalMap(null);
        when(appService.listMine(any(), any(), any()))
                .thenThrow(new CrmException(CrmErrorCode.CRM_UNAUTHENTICATED));
        mockMvc.perform(get(BASE + "/appointments"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("103003"));
    }

    @Test
    @DisplayName("预约详情：不存在 404，错误码 103001")
    void 预约详情不存在() throws Exception {
        when(appService.detail("u1", "cta_x"))
                .thenThrow(new CrmException(CrmErrorCode.CRM_APPOINTMENT_NOT_FOUND, "预约单不存在: cta_x"));
        mockMvc.perform(get(BASE + "/appointments/cta_x"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("103001"));
    }

    @Test
    @DisplayName("取消预约：取消原因透传")
    void 取消预约() throws Exception {
        when(appService.cancel("u1", "cta_1", "行程冲突")).thenReturn(
                CrmTestDriveAppointmentView.builder().appointmentNo("cta_1").status("CANCELLED").build());
        mockMvc.perform(post(BASE + "/appointments/cta_1/action/cancel").contentType("application/json")
                        .content("{\"cancelReason\":\"行程冲突\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }

    @Test
    @DisplayName("改期：路径单号与请求体透传")
    void 改期() throws Exception {
        when(appService.reschedule(any())).thenReturn(CrmTestDriveAppointmentView.builder()
                .appointmentNo("cta_2").originAppointmentNo("cta_1").status("PENDING_CONFIRM").build());
        mockMvc.perform(post(BASE + "/appointments/cta_1/action/reschedule").contentType("application/json")
                        .content("{\"testDriveDate\":\"2026-12-26\",\"slotCode\":\"S2\","
                                + "\"dealershipCode\":\"D_2\",\"seriesCode\":\"CL_2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.originAppointmentNo").value("cta_1"));
        ArgumentCaptor<CrmTestDriveRescheduleCmd> captor = ArgumentCaptor.forClass(CrmTestDriveRescheduleCmd.class);
        verify(appService).reschedule(captor.capture());
        assertEquals("cta_1", captor.getValue().getAppointmentNo());
        assertEquals("u1", captor.getValue().getUserId());
        assertEquals("D_2", captor.getValue().getDealershipCode());
        assertEquals("CL_2", captor.getValue().getSeriesCode());
    }

    @Test
    @DisplayName("元数据：门店/车系/可用时段")
    void 元数据查询() throws Exception {
        when(metaAppService.listSlots(eq("D_1"), eq(LocalDate.of(2026, 12, 25))))
                .thenReturn(List.of(CrmMobileTestDriveSlotView.builder()
                        .id(1L).slotCode("S1").startTime("10:00").endTime("11:00")
                        .quota(3).bookedCount(1).remainingCount(2).build()));
        mockMvc.perform(get(BASE + "/meta/slots")
                        .param("dealershipCode", "D_1").param("testDriveDate", "2026-12-25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].remainingCount").value(2))
                .andExpect(jsonPath("$.data[0].source").doesNotExist())
                .andExpect(jsonPath("$.data[0].status").doesNotExist())
                .andExpect(jsonPath("$.data[0].templateId").doesNotExist())
                .andExpect(jsonPath("$.data[0].ruleId").doesNotExist());
        mockMvc.perform(get(BASE + "/meta/dealerships"))
                .andExpect(status().isOk());
        mockMvc.perform(get(BASE + "/meta/series"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("缺少必填查询参数：400 + 103000")
    void 缺参() throws Exception {
        mockMvc.perform(get(BASE + "/meta/slots").param("dealershipCode", "D_1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("103000"));
    }
}
