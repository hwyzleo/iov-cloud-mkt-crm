package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.controller.mpt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.handler.CrmExceptionHandler;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveActionCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveSlotCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveVehicleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveVehicleView;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveAdminAppService;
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
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 管理后台预约试驾 API 契约测试（US-004 / US-005）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("管理后台预约试驾 - 契约")
class MptCrmTestDriveControllerTest {

    private static final String BASE = "/api/mpt/crm/v1/test-drive";

    @Mock
    private CrmTestDriveAdminAppService adminAppService;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new MptCrmTestDriveController(adminAppService))
                .setControllerAdvice(new CrmExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
        SecurityContextHolder.setUserId("1");
        SecurityContextHolder.setUserName("admin");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.setLocalMap(null);
    }

    @Test
    @DisplayName("预约列表：筛选参数透传")
    void 预约列表() throws Exception {
        when(adminAppService.searchAppointments(eq("PENDING_CONFIRM"), eq("D_1"),
                eq(LocalDate.of(2026, 12, 25)), eq(0), eq(10)))
                .thenReturn(CrmPageView.<CrmTestDriveAppointmentView>builder()
                        .items(List.of()).total(0).page(0).size(10).build());
        mockMvc.perform(get(BASE + "/appointments")
                        .param("status", "PENDING_CONFIRM").param("dealershipCode", "D_1")
                        .param("testDriveDate", "2026-12-25").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
    }

    @Test
    @DisplayName("确认预约：操作人取安全上下文")
    void 确认预约() throws Exception {
        when(adminAppService.confirm(any())).thenReturn(CrmTestDriveAppointmentView.builder()
                .appointmentNo("cta_1").status("CONFIRMED").salesStaffId("staff_1").build());
        mockMvc.perform(post(BASE + "/appointments/cta_1/action/confirm")
                        .contentType("application/json").content("{\"salesStaffId\":\"staff_1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));
        ArgumentCaptor<CrmTestDriveActionCmd> captor = ArgumentCaptor.forClass(CrmTestDriveActionCmd.class);
        verify(adminAppService).confirm(captor.capture());
        assertEquals("admin", captor.getValue().getOperator());
        assertEquals("cta_1", captor.getValue().getAppointmentNo());
        assertEquals("staff_1", captor.getValue().getSalesStaffId());
    }

    @Test
    @DisplayName("完成/爽约/取消动作路由可达且透传操作人")
    void 动作路由() throws Exception {
        when(adminAppService.complete(any())).thenReturn(CrmTestDriveAppointmentView.builder()
                .appointmentNo("cta_1").status("COMPLETED").build());
        when(adminAppService.noShow(any())).thenReturn(CrmTestDriveAppointmentView.builder()
                .appointmentNo("cta_1").status("NO_SHOW").build());
        when(adminAppService.cancel(any())).thenReturn(CrmTestDriveAppointmentView.builder()
                .appointmentNo("cta_1").status("CANCELLED").build());
        mockMvc.perform(post(BASE + "/appointments/cta_1/action/complete"))
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
        mockMvc.perform(post(BASE + "/appointments/cta_1/action/no-show"))
                .andExpect(jsonPath("$.data.status").value("NO_SHOW"));
        mockMvc.perform(post(BASE + "/appointments/cta_1/action/cancel")
                        .contentType("application/json").content("{\"cancelReason\":\"后台取消\"}"))
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }

    @Test
    @DisplayName("非法状态流转：409 + 103009")
    void 非法流转() throws Exception {
        when(adminAppService.complete(any()))
                .thenThrow(new CrmException(CrmErrorCode.CRM_STATE_CONFLICT, "不允许的状态流转"));
        mockMvc.perform(post(BASE + "/appointments/cta_1/action/complete"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("103009"));
    }

    @Test
    @DisplayName("试驾车资源 CRUD 路由")
    void 试驾车资源路由() throws Exception {
        when(adminAppService.getVehicle(1L)).thenReturn(CrmTestDriveVehicleView.builder()
                .id(1L).dealershipCode("D_1").seriesCode("CL_1").status("ENABLED").build());
        when(adminAppService.createVehicle(any())).thenReturn(CrmTestDriveVehicleView.builder()
                .id(1L).dealershipCode("D_1").seriesCode("CL_1").status("ENABLED").build());
        when(adminAppService.updateVehicle(any())).thenReturn(CrmTestDriveVehicleView.builder()
                .id(1L).dealershipCode("D_1").seriesCode("CL_1").status("OFFLINE").build());

        mockMvc.perform(get(BASE + "/vehicles").param("dealershipCode", "D_1")
                        .param("seriesCode", "CL_1").param("status", "ENABLED"))
                .andExpect(status().isOk());
        mockMvc.perform(get(BASE + "/vehicles/1")).andExpect(jsonPath("$.data.id").value(1));
        mockMvc.perform(post(BASE + "/vehicles").contentType("application/json")
                        .content("{\"dealershipCode\":\"D_1\",\"seriesCode\":\"CL_1\",\"status\":\"ENABLED\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(put(BASE + "/vehicles/1").contentType("application/json")
                        .content("{\"dealershipCode\":\"D_1\",\"seriesCode\":\"CL_1\",\"status\":\"OFFLINE\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(delete(BASE + "/vehicles/1")).andExpect(status().isOk());

        ArgumentCaptor<CrmTestDriveVehicleCmd> captor = ArgumentCaptor.forClass(CrmTestDriveVehicleCmd.class);
        verify(adminAppService).updateVehicle(captor.capture());
        assertEquals(1L, captor.getValue().getId());
        assertEquals("admin", captor.getValue().getOperator());
    }

    @Test
    @DisplayName("时段配额 CRUD 路由")
    void 时段配额路由() throws Exception {
        when(adminAppService.getSlot(1L)).thenReturn(CrmTestDriveSlotView.builder()
                .id(1L).dealershipCode("D_1").slotCode("S1").quota(2).bookedCount(0).remainingCount(2).build());
        when(adminAppService.createSlot(any())).thenReturn(CrmTestDriveSlotView.builder()
                .id(1L).dealershipCode("D_1").slotCode("S1").startTime("10:00").endTime("11:00").build());
        when(adminAppService.updateSlot(any())).thenReturn(CrmTestDriveSlotView.builder()
                .id(1L).dealershipCode("D_1").slotCode("S1").quota(3).build());

        mockMvc.perform(get(BASE + "/slots").param("dealershipCode", "D_1")
                        .param("testDriveDate", "2026-12-25"))
                .andExpect(status().isOk());
        mockMvc.perform(get(BASE + "/slots/1")).andExpect(jsonPath("$.data.remainingCount").value(2));
        mockMvc.perform(post(BASE + "/slots").contentType("application/json")
                        .content("{\"dealershipCode\":\"D_1\",\"testDriveDate\":\"2026-12-25\","
                                + "\"slotCode\":\"S1\",\"startTime\":\"10:00\",\"endTime\":\"11:00\",\"quota\":2}"))
                .andExpect(status().isOk());
        mockMvc.perform(put(BASE + "/slots/1").contentType("application/json")
                        .content("{\"dealershipCode\":\"D_1\",\"testDriveDate\":\"2026-12-25\","
                                + "\"slotCode\":\"S1\",\"startTime\":\"10:00\",\"endTime\":\"11:00\",\"quota\":3}"))
                .andExpect(status().isOk());
        mockMvc.perform(delete(BASE + "/slots/1")).andExpect(status().isOk());

        ArgumentCaptor<CrmTestDriveSlotCmd> captor = ArgumentCaptor.forClass(CrmTestDriveSlotCmd.class);
        verify(adminAppService).createSlot(captor.capture());
        assertEquals(LocalTime.of(10, 0), captor.getValue().getStartTime());
        assertEquals(LocalTime.of(11, 0), captor.getValue().getEndTime());
        assertEquals("admin", captor.getValue().getOperator());
    }

    @Test
    @DisplayName("更新时段配额请求无 status 字段：请求体携带 status 也按忽略处理")
    void 更新时段忽略status字段() throws Exception {
        when(adminAppService.updateSlot(any())).thenReturn(CrmTestDriveSlotView.builder()
                .id(1L).dealershipCode("D_1").slotCode("S1").quota(3)
                .source("MANUAL").status("ENABLED").build());
        mockMvc.perform(put(BASE + "/slots/1").contentType("application/json")
                        .content("{\"dealershipCode\":\"D_1\",\"testDriveDate\":\"2026-12-25\","
                                + "\"slotCode\":\"S1\",\"startTime\":\"10:00\",\"endTime\":\"11:00\","
                                + "\"quota\":3,\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ENABLED"));
    }

    @Test
    @DisplayName("时段请求时间格式非法：400 + 103000")
    void 时段时间格式非法() throws Exception {
        mockMvc.perform(post(BASE + "/slots").contentType("application/json")
                        .content("{\"dealershipCode\":\"D_1\",\"testDriveDate\":\"2026-12-25\","
                                + "\"slotCode\":\"S1\",\"startTime\":\"25:99\",\"endTime\":\"11:00\",\"quota\":2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("103000"));
    }
}
