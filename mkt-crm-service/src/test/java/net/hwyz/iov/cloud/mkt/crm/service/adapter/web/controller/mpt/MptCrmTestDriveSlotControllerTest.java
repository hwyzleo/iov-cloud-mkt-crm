package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.controller.mpt;

import com.alibaba.fastjson2.JSON;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.framework.audit.annotation.Log;
import net.hwyz.iov.cloud.framework.audit.aspect.LogAspect;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.handler.CrmExceptionHandler;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmSlotOverrideRequest;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotBatchCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotOverrideCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotRollCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotRuleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotTemplateCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmDealershipView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationItemView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationPreviewView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationResultView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationSummaryView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotRuleView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotTemplateDetailView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotTemplateView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmVehicleSeriesView;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveMetaAppService;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveSlotGenerationAppService;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveSlotTemplateAppService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 试驾时段模板与自动生成管理后台 API 契约测试（MKT-CRM-DSN-CR-002）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("管理后台试驾时段模板/生成 - 契约")
class MptCrmTestDriveSlotControllerTest {

    private static final String BASE = "/api/mpt/crm/v1/test-drive";

    @Mock
    private CrmTestDriveSlotTemplateAppService templateAppService;
    @Mock
    private CrmTestDriveSlotGenerationAppService generationAppService;
    @Mock
    private CrmTestDriveMetaAppService metaAppService;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new MptCrmTestDriveSlotController(
                        templateAppService, generationAppService, metaAppService))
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
    @DisplayName("端点 1~5：模板列表/详情/新增/更新/删除（列表无 rules 字段）")
    void 模板端点契约() throws Exception {
        when(templateAppService.listTemplates(eq("D1"), eq(0), eq("ENABLED"), eq(0), eq(10)))
                .thenReturn(CrmPageView.<CrmSlotTemplateView>builder()
                        .items(List.of(CrmSlotTemplateView.builder()
                                .id(1L).dealershipCode("D1").weekday(0).templateName("每天模板")
                                .status("ENABLED").ruleCount(2L).build()))
                        .total(1L).page(0).size(10).build());
        mockMvc.perform(get(BASE + "/slot-templates").param("dealershipCode", "D1")
                        .param("weekday", "0").param("status", "ENABLED")
                        .param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].ruleCount").value(2))
                .andExpect(jsonPath("$.data.items[0].rules").doesNotExist());

        when(templateAppService.getTemplate(1L)).thenReturn(CrmSlotTemplateDetailView.builder()
                .id(1L).dealershipCode("D1").weekday(0).templateName("每天模板")
                .status("ENABLED").ruleCount(1L)
                .rules(List.of(CrmSlotRuleView.builder().id(2L).templateId(1L).slotCode("S1")
                        .startTime("09:00").endTime("10:00").quota(3).status("ENABLED").build()))
                .build());
        mockMvc.perform(get(BASE + "/slot-templates/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rules[0].slotCode").value("S1"))
                .andExpect(jsonPath("$.data.ruleCount").value(1));

        when(templateAppService.createTemplate(any())).thenReturn(CrmSlotTemplateView.builder()
                .id(1L).dealershipCode("D1").weekday(1).templateName("周一模板").status("ENABLED")
                .ruleCount(0L).build());
        mockMvc.perform(post(BASE + "/slot-templates").contentType("application/json")
                        .content("{\"dealershipCode\":\"D1\",\"weekday\":1,\"templateName\":\"周一模板\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ENABLED"));
        ArgumentCaptor<CrmSlotTemplateCmd> createCaptor = ArgumentCaptor.forClass(CrmSlotTemplateCmd.class);
        verify(templateAppService).createTemplate(createCaptor.capture());
        assertEquals("admin", createCaptor.getValue().getOperator());
        assertEquals(1, createCaptor.getValue().getWeekday());

        when(templateAppService.updateTemplate(any())).thenReturn(CrmSlotTemplateView.builder()
                .id(1L).dealershipCode("D1").weekday(1).templateName("周一改").status("DISABLED")
                .ruleCount(0L).build());
        mockMvc.perform(put(BASE + "/slot-templates/1").contentType("application/json")
                        .content("{\"dealershipCode\":\"D1\",\"weekday\":1,\"templateName\":\"周一改\",\"status\":\"DISABLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DISABLED"));

        mockMvc.perform(delete(BASE + "/slot-templates/1")).andExpect(status().isOk());
        verify(templateAppService).deleteTemplate(1L, "admin");
    }

    @Test
    @DisplayName("端点 6~8：规则新增/更新/删除及时间解析")
    void 规则端点契约() throws Exception {
        when(templateAppService.createRule(eq(1L), any())).thenReturn(CrmSlotRuleView.builder()
                .id(2L).templateId(1L).slotCode("S1").startTime("09:00").endTime("10:00")
                .quota(3).status("ENABLED").build());
        when(templateAppService.updateRule(any())).thenReturn(CrmSlotRuleView.builder()
                .id(2L).templateId(1L).slotCode("S1").startTime("09:30").endTime("10:30")
                .quota(5).status("DISABLED").build());
        mockMvc.perform(post(BASE + "/slot-templates/1/rules").contentType("application/json")
                        .content("{\"slotCode\":\"S1\",\"startTime\":\"09:00\",\"endTime\":\"10:00\","
                                + "\"quota\":3,\"effectiveStartDate\":\"2026-12-01\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.startTime").value("09:00"));
        ArgumentCaptor<CrmSlotRuleCmd> createCaptor = ArgumentCaptor.forClass(CrmSlotRuleCmd.class);
        verify(templateAppService).createRule(eq(1L), createCaptor.capture());
        assertEquals(LocalTime.of(9, 0), createCaptor.getValue().getStartTime());
        assertEquals(LocalDate.of(2026, 12, 1), createCaptor.getValue().getEffectiveStartDate());

        mockMvc.perform(put(BASE + "/slot-rules/2").contentType("application/json")
                        .content("{\"slotCode\":\"S1\",\"startTime\":\"09:30\",\"endTime\":\"10:30\",\"quota\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.quota").value(5));
        ArgumentCaptor<CrmSlotRuleCmd> updateCaptor = ArgumentCaptor.forClass(CrmSlotRuleCmd.class);
        verify(templateAppService).updateRule(updateCaptor.capture());
        assertEquals(2L, updateCaptor.getValue().getId());
        assertEquals("admin", updateCaptor.getValue().getOperator());

        mockMvc.perform(delete(BASE + "/slot-rules/2")).andExpect(status().isOk());
        verify(templateAppService).deleteRule(2L, "admin");
    }

    @Test
    @DisplayName("端点 9~12：批量预览/生成/滚动生成/例外覆盖")
    void 生成与覆盖端点契约() throws Exception {
        CrmSlotGenerationSummaryView summary = CrmSlotGenerationSummaryView.builder()
                .dealershipCount(1).dateCount(2).createCount(2).raiseQuotaCount(0)
                .keepCount(0).skipManualCount(0).noTemplateCount(0).build();
        CrmSlotGenerationItemView item = CrmSlotGenerationItemView.builder()
                .dealershipCode("D1").testDriveDate(LocalDate.of(2026, 12, 25))
                .slotCode("S1").startTime("09:00").endTime("10:00").action("CREATE")
                .targetQuota(3).bookedCount(0).templateId(1L).ruleId(2L).build();
        when(generationAppService.preview(any())).thenReturn(CrmSlotGenerationPreviewView.builder()
                .summary(summary).items(List.of(item)).truncated(false).build());
        mockMvc.perform(post(BASE + "/slots/batch/preview").contentType("application/json")
                        .content("{\"allDealerships\":false,\"dealershipCodes\":[\"D1\"],"
                                + "\"startDate\":\"2026-12-25\",\"endDate\":\"2026-12-26\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.createCount").value(2))
                .andExpect(jsonPath("$.data.summary.dateCount").value(2))
                .andExpect(jsonPath("$.data.items[0].action").value("CREATE"))
                .andExpect(jsonPath("$.data.truncated").value(false));
        ArgumentCaptor<CrmSlotBatchCmd> previewCaptor = ArgumentCaptor.forClass(CrmSlotBatchCmd.class);
        verify(generationAppService).preview(previewCaptor.capture());
        assertEquals(List.of("D1"), previewCaptor.getValue().getDealershipCodes());

        when(generationAppService.generate(any())).thenReturn(CrmSlotGenerationResultView.builder()
                .createdCount(2).raisedQuotaCount(0).keepCount(0).skipManualCount(0)
                .noTemplateCount(0).failedCount(0).items(List.of(item)).truncated(false).build());
        mockMvc.perform(post(BASE + "/slots/batch/generate").contentType("application/json")
                        .content("{\"allDealerships\":true,\"startDate\":\"2026-12-25\",\"endDate\":\"2026-12-26\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.createdCount").value(2))
                .andExpect(jsonPath("$.data.failedCount").value(0));
        ArgumentCaptor<CrmSlotBatchCmd> generateCaptor = ArgumentCaptor.forClass(CrmSlotBatchCmd.class);
        verify(generationAppService).generate(generateCaptor.capture());
        assertEquals("admin", generateCaptor.getValue().getOperator());
        assertEquals(true, generateCaptor.getValue().getAllDealerships());

        when(generationAppService.roll(any())).thenReturn(CrmSlotGenerationResultView.builder()
                .createdCount(1).raisedQuotaCount(0).keepCount(0).skipManualCount(0)
                .noTemplateCount(0).failedCount(0).items(List.of()).truncated(false).build());
        mockMvc.perform(post(BASE + "/slots/roll").contentType("application/json")
                        .content("{\"days\":7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.createdCount").value(1));
        ArgumentCaptor<CrmSlotRollCmd> rollCaptor = ArgumentCaptor.forClass(CrmSlotRollCmd.class);
        verify(generationAppService).roll(rollCaptor.capture());
        assertEquals(7, rollCaptor.getValue().getDays());
        assertEquals("admin", rollCaptor.getValue().getOperator());

        when(generationAppService.roll(any())).thenReturn(CrmSlotGenerationResultView.builder()
                .createdCount(0).raisedQuotaCount(0).keepCount(0).skipManualCount(0)
                .noTemplateCount(0).failedCount(0).items(List.of()).truncated(false).build());
        mockMvc.perform(post(BASE + "/slots/roll")).andExpect(status().isOk());
        ArgumentCaptor<CrmSlotRollCmd> defaultRollCaptor = ArgumentCaptor.forClass(CrmSlotRollCmd.class);
        verify(generationAppService, org.mockito.Mockito.times(2)).roll(defaultRollCaptor.capture());

        when(generationAppService.override(any())).thenReturn(CrmTestDriveSlotView.builder()
                .id(5L).dealershipCode("D1").testDriveDate(LocalDate.of(2026, 12, 25))
                .slotCode("S1").startTime("09:00").endTime("10:00").quota(3)
                .bookedCount(0).remainingCount(3).source("MANUAL").status("CLOSED")
                .templateId(null).ruleId(null).build());
        mockMvc.perform(post(BASE + "/slots/overrides").contentType("application/json")
                        .content("{\"dealershipCode\":\"D1\",\"testDriveDate\":\"2026-12-25\","
                                + "\"slotCode\":\"S1\",\"action\":\"CLOSE\",\"remark\":\"SENSITIVE_REMARK\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.source").value("MANUAL"))
                .andExpect(jsonPath("$.data.status").value("CLOSED"));
        ArgumentCaptor<CrmSlotOverrideCmd> overrideCaptor = ArgumentCaptor.forClass(CrmSlotOverrideCmd.class);
        verify(generationAppService).override(overrideCaptor.capture());
        assertEquals("CLOSE", overrideCaptor.getValue().getAction());
        assertEquals("admin", overrideCaptor.getValue().getOperator());
        Log overrideLog = Arrays.stream(MptCrmTestDriveSlotController.class.getDeclaredMethods())
                .filter(method -> method.getName().equals("overrideSlot"))
                .findFirst().orElseThrow().getAnnotation(Log.class);
        assertNotNull(overrideLog);
        assertTrue(Arrays.asList(overrideLog.excludeParamNames()).contains("remark"));
    }

    @Test
    @DisplayName("例外覆盖 remark 不进入审计载荷（复用 PropertyPreExcludeFilter）")
    void 覆盖备注审计载荷排除() {
        CrmSlotOverrideRequest request = new CrmSlotOverrideRequest();
        request.setDealershipCode("D1");
        request.setTestDriveDate(LocalDate.of(2026, 12, 25));
        request.setSlotCode("S1");
        request.setAction("CLOSE");
        request.setRemark("SENSITIVE_REMARK");
        String auditPayload = JSON.toJSONString(request,
                new LogAspect().excludePropertyPreFilter(new String[]{"remark"}));
        assertNotNull(auditPayload);
        assertTrue(auditPayload.contains("D1"));
        assertTrue(!auditPayload.contains("remark") && !auditPayload.contains("SENSITIVE_REMARK"));
    }

    @Test
    @DisplayName("端点 13：门店下拉；GET query / 写 manage 权限点；写端点具备 @Log")
    void 门店下拉与权限审计契约() throws Exception {
        when(metaAppService.listDealerships("S", "P1", "C1"))
                .thenReturn(List.of(CrmDealershipView.builder()
                        .code("D1").name("门店1").address("地址1").build()));
        mockMvc.perform(get(BASE + "/meta/dealerships").param("serviceType", "S")
                        .param("provinceCode", "P1").param("cityCode", "C1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("D1"));

        RequestMapping root = MptCrmTestDriveSlotController.class.getAnnotation(RequestMapping.class);
        assertEquals("/api/mpt/crm/v1/test-drive", root.value()[0]);

        int getCount = 0;
        int writeCount = 0;
        for (Method method : MptCrmTestDriveSlotController.class.getDeclaredMethods()) {
            if (method.isAnnotationPresent(GetMapping.class)) {
                getCount++;
                RequiresPermissions permissions = method.getAnnotation(RequiresPermissions.class);
                assertNotNull(permissions, method.getName());
                assertEquals("mkt:crm:query", permissions.value()[0], method.getName());
            }
            if (method.isAnnotationPresent(PostMapping.class) && !method.getName().equals("previewBatch")
                    || method.isAnnotationPresent(PutMapping.class)
                    || method.isAnnotationPresent(DeleteMapping.class)) {
                writeCount++;
                RequiresPermissions permissions = method.getAnnotation(RequiresPermissions.class);
                assertNotNull(permissions, method.getName());
                assertEquals("mkt:crm:manage", permissions.value()[0], method.getName());
                assertNotNull(method.getAnnotation(Log.class), method.getName());
            }
        }
        assertEquals(4, getCount);
        assertEquals(9, writeCount);
        assertTrue(MptCrmTestDriveSlotController.class.getDeclaredMethods().length >= 14);
    }

    @Test
    @DisplayName("端点 14：车系列表；可选 brandCode 透传；响应 {code,name}；权限 mkt:crm:query")
    void 车系元数据端点契约() throws Exception {
        when(metaAppService.listSeries("B1")).thenReturn(List.of(
                CrmVehicleSeriesView.builder().code("S1").name("车系1").build()));
        mockMvc.perform(get(BASE + "/meta/series").param("brandCode", "B1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("000000"))
                .andExpect(jsonPath("$.data[0].code").value("S1"))
                .andExpect(jsonPath("$.data[0].name").value("车系1"));
        verify(metaAppService).listSeries("B1");

        when(metaAppService.listSeries(null)).thenReturn(List.of());
        mockMvc.perform(get(BASE + "/meta/series"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("000000"))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
        verify(metaAppService).listSeries(null);
        verifyNoMoreInteractions(metaAppService);

        Method seriesMethod = MptCrmTestDriveSlotController.class.getDeclaredMethod("series", String.class);
        GetMapping getMapping = seriesMethod.getAnnotation(GetMapping.class);
        assertNotNull(getMapping);
        assertEquals("/meta/series", getMapping.value()[0]);
        RequiresPermissions permissions = seriesMethod.getAnnotation(RequiresPermissions.class);
        assertNotNull(permissions);
        assertEquals("mkt:crm:query", permissions.value()[0]);
    }
}
