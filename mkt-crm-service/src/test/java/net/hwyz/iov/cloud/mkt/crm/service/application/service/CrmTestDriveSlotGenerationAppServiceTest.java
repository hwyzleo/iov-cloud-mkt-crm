package net.hwyz.iov.cloud.mkt.crm.service.application.service;

import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotBatchCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotOverrideCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotRollCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationPreviewView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotRuleStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotSource;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotTemplateStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmDealershipGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmDealershipRef;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotRule;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotTemplate;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRuleRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotTemplateRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.service.CrmTestDriveSlotGenerationPolicy;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.config.CrmProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionTemplate;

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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 试驾时段自动生成应用服务单元测试（MKT-CRM-DSN-CR-002）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("试驾时段自动生成 - 应用服务")
class CrmTestDriveSlotGenerationAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-24T02:00:00Z");
    private static final LocalDate DATE = LocalDate.of(2026, 12, 25);

    @Mock
    private CrmTestDriveSlotTemplateRepository templateRepository;
    @Mock
    private CrmTestDriveSlotRuleRepository ruleRepository;
    @Mock
    private CrmTestDriveSlotRepository slotRepository;
    @Mock
    private CrmDealershipGateway dealershipGateway;
    @Mock
    private TransactionTemplate transactionTemplate;

    private CrmProperties properties;
    private CrmTestDriveSlotGenerationAppService service;

    @BeforeEach
    void setUp() {
        properties = new CrmProperties();
        service = new CrmTestDriveSlotGenerationAppService(templateRepository, ruleRepository,
                slotRepository, dealershipGateway, new CrmTestDriveSlotGenerationPolicy(),
                properties, Clock.fixed(NOW, ZoneOffset.UTC), transactionTemplate);
    }

    @Test
    @DisplayName("预览：allDealerships 取启用模板门店集合、汇总统计并截断明细（不写数据）")
    void 预览截断与全部门店() {
        properties.getSlotGeneration().setPreviewDetailLimit(2);
        when(templateRepository.listEnabledDealershipCodes()).thenReturn(List.of("D1"));
        when(templateRepository.listEnabledByDealershipCodes(List.of("D1")))
                .thenReturn(List.of(template(1L, "D1", 0)));
        when(ruleRepository.listEnabledByTemplateIds(List.of(1L)))
                .thenReturn(List.of(rule(2L, 1L, "S1", 3)));
        when(slotRepository.listByDealershipsAndDateRange(List.of("D1"), DATE, DATE.plusDays(2)))
                .thenReturn(List.of());

        CrmSlotGenerationPreviewView preview = service.preview(CrmSlotBatchCmd.builder()
                .allDealerships(true).startDate(DATE).endDate(DATE.plusDays(2)).build());
        assertEquals(1, preview.getSummary().getDealershipCount());
        assertEquals(3, preview.getSummary().getDateCount());
        assertEquals(3, preview.getSummary().getCreateCount());
        assertEquals(0, preview.getSummary().getRaiseQuotaCount());
        assertEquals(0, preview.getSummary().getKeepCount());
        assertEquals(0, preview.getSummary().getSkipManualCount());
        assertEquals(0, preview.getSummary().getNoTemplateCount());
        assertEquals(2, preview.getItems().size());
        assertTrue(preview.getTruncated());
        assertEquals("CREATE", preview.getItems().get(0).getAction());
        assertEquals(3, preview.getItems().get(0).getTargetQuota());
        verify(slotRepository, never()).insertIfAbsent(any());
        verify(slotRepository, never()).raiseQuotaIfTemplate(anyString(), any(), anyString(), anyInt(), any());
    }

    @Test
    @DisplayName("批量参数校验：门店为空/超限、日期倒置/超上限均为 103021")
    void 批量范围校验() {
        assertCode(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID, () -> service.preview(
                CrmSlotBatchCmd.builder().allDealerships(false).dealershipCodes(List.of())
                        .startDate(DATE).endDate(DATE).build()));
        assertCode(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID, () -> service.preview(
                CrmSlotBatchCmd.builder().allDealerships(false).dealershipCodes(List.of("D1"))
                        .startDate(DATE.plusDays(1)).endDate(DATE).build()));
        assertCode(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID, () -> service.preview(
                CrmSlotBatchCmd.builder().allDealerships(false).dealershipCodes(List.of("D1"))
                        .startDate(DATE).endDate(DATE.plusDays(90)).build()));
        properties.getSlotGeneration().setMaxDealerships(1);
        assertCode(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID, () -> service.preview(
                CrmSlotBatchCmd.builder().allDealerships(false).dealershipCodes(List.of("D1", "D2"))
                        .startDate(DATE).endDate(DATE).build()));
    }

    @Test
    @DisplayName("滚动生成天数非法 103021；窗口 [today+1, today+N]")
    void 滚动窗口与校验() {
        assertCode(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID, () -> service.roll(
                CrmSlotRollCmd.builder().operator("admin").days(0).build()));
        assertCode(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID, () -> service.roll(
                CrmSlotRollCmd.builder().operator("admin").days(91).build()));

        when(templateRepository.listEnabledDealershipCodes()).thenReturn(List.of());
        // 无启用模板时滚动生成返回零统计（窗口 [today+1, today+N]）
        var result = service.roll(CrmSlotRollCmd.builder().operator("admin").days(3).build());
        assertEquals(0, result.getCreatedCount());
        assertEquals(0, result.getKeepCount());
        assertEquals(0, result.getFailedCount());
        assertTrue(result.getItems().isEmpty());
    }

    @Test
    @DisplayName("例外覆盖：门店不存在 103006、CLOSE 状态/预约冲突、ENABLE 状态冲突")
    void 覆盖关闭与启用校验() {
        when(dealershipGateway.findDealership("D1"))
                .thenReturn(Optional.of(CrmDealershipRef.builder().code("D1").name("门店").build()));
        when(dealershipGateway.findDealership("D_MISSING")).thenReturn(Optional.empty());
        assertCode(CrmErrorCode.CRM_DEALERSHIP_NOT_FOUND,
                () -> service.override(override("D_MISSING", "S1", "CLOSE").build()));

        when(slotRepository.findBySlot("D1", DATE, "S1")).thenReturn(Optional.empty());
        assertCode(CrmErrorCode.CRM_SLOT_NOT_FOUND, () -> service.override(override("D1", "S1", "CLOSE").build()));

        CrmTestDriveSlot enabled = slot(1L, TestDriveSlotStatus.ENABLED, 3, 0, 0);
        when(slotRepository.findBySlot("D1", DATE, "S1")).thenReturn(Optional.of(enabled));
        assertCode(CrmErrorCode.CRM_STATE_CONFLICT, () -> service.override(
                override("D1", "S1", "CLOSE").build()));
        CrmTestDriveSlot booked = slot(2L, TestDriveSlotStatus.ENABLED, 3, 1, 0);
        when(slotRepository.findBySlot("D1", DATE, "S2")).thenReturn(Optional.of(booked));
        assertCode(CrmErrorCode.CRM_SLOT_CLOSE_CONFLICT, () -> service.override(
                override("D1", "S2", "CLOSE").build()));

        when(slotRepository.closeIfEnabledNoBooking(1L, 0, NOW)).thenReturn(1);
        CrmTestDriveSlotView closed = service.override(override("D1", "S1", "CLOSE").build());
        assertEquals("CLOSED", closed.getStatus());
        assertEquals("MANUAL", closed.getSource());

        when(slotRepository.findBySlot("D1", DATE, "S1"))
                .thenReturn(Optional.of(slot(1L, TestDriveSlotStatus.CLOSED, 3, 0, 1)));
        assertCode(CrmErrorCode.CRM_STATE_CONFLICT, () -> service.override(
                override("D1", "S1", "CLOSE").build()));
        when(slotRepository.findBySlot("D1", DATE, "S2"))
                .thenReturn(Optional.of(slot(2L, TestDriveSlotStatus.ENABLED, 3, 0, 0)));
        assertCode(CrmErrorCode.CRM_STATE_CONFLICT, () -> service.override(
                override("D1", "S2", "ENABLE").build()));
        when(slotRepository.findBySlot("D1", DATE, "S2"))
                .thenReturn(Optional.of(slot(2L, TestDriveSlotStatus.CLOSED, 3, 0, 1)));
        when(slotRepository.enableIfClosed(2L, 1, NOW)).thenReturn(0);
        assertCode(CrmErrorCode.CRM_STATE_CONFLICT, () -> service.override(
                override("D1", "S2", "ENABLE").build()));
        when(slotRepository.enableIfClosed(2L, 1, NOW)).thenReturn(1);
        CrmTestDriveSlotView enabledView = service.override(override("D1", "S2", "ENABLE").build());
        assertEquals("ENABLED", enabledView.getStatus());
        assertEquals("MANUAL", enabledView.getSource());
    }

    @Test
    @DisplayName("例外覆盖：ADJUST_QUOTA 配额下限/乐观锁、ADD_TEMP 时间配额与重复")
    void 覆盖调整配额与新增临时时段() {
        when(dealershipGateway.findDealership("D1"))
                .thenReturn(Optional.of(CrmDealershipRef.builder().code("D1").name("门店").build()));
        CrmTestDriveSlot booked = slot(1L, TestDriveSlotStatus.ENABLED, 3, 2, 0);
        when(slotRepository.findBySlot("D1", DATE, "S1")).thenReturn(Optional.of(booked));
        assertCode(CrmErrorCode.CRM_INVALID_ARGUMENT, () -> service.override(
                override("D1", "S1", "ADJUST_QUOTA").quota(1).build()));
        assertCode(CrmErrorCode.CRM_INVALID_ARGUMENT, () -> service.override(
                override("D1", "S1", "ADJUST_QUOTA").quota(0).build()));
        when(slotRepository.adjustQuotaWithVersion(1L, 4, 0, NOW)).thenReturn(1);
        CrmTestDriveSlotView adjusted = service.override(
                override("D1", "S1", "ADJUST_QUOTA").quota(4).build());
        assertEquals(4, adjusted.getQuota());
        assertEquals("MANUAL", adjusted.getSource());
        assertEquals("ENABLED", adjusted.getStatus());

        when(slotRepository.adjustQuotaWithVersion(1L, 5, 0, NOW)).thenReturn(0);
        assertCode(CrmErrorCode.CRM_STATE_CONFLICT, () -> service.override(
                override("D1", "S1", "ADJUST_QUOTA").quota(5).build()));

        when(slotRepository.findBySlot("D1", DATE, "T1"))
                .thenReturn(Optional.of(slot(9L, TestDriveSlotStatus.ENABLED, 2, 0, 0)));
        assertCode(CrmErrorCode.CRM_SLOT_CONFLICT, () -> service.override(
                override("D1", "T1", "ADD_TEMP").startTime(LocalTime.of(14, 0))
                        .endTime(LocalTime.of(15, 0)).quota(2).build()));
        assertCode(CrmErrorCode.CRM_INVALID_ARGUMENT, () -> service.override(
                override("D1", "T2", "ADD_TEMP").startTime(LocalTime.of(15, 0))
                        .endTime(LocalTime.of(14, 0)).quota(2).build()));

        when(slotRepository.findBySlot("D1", DATE, "T2")).thenReturn(Optional.empty());
        when(slotRepository.insertIfAbsent(any())).thenReturn(0);
        assertCode(CrmErrorCode.CRM_SLOT_CONFLICT, () -> service.override(
                override("D1", "T2", "ADD_TEMP").startTime(LocalTime.of(14, 0))
                        .endTime(LocalTime.of(15, 0)).quota(2).build()));

        when(slotRepository.insertIfAbsent(any())).thenAnswer(invocation -> {
            CrmTestDriveSlot slot = invocation.getArgument(0);
            slot.setId(88L);
            return 1;
        });
        assertCode(CrmErrorCode.CRM_INVALID_ARGUMENT, () -> service.override(
                override("D1", "T3", "ADD_TEMP").startTime(LocalTime.of(14, 0))
                        .endTime(LocalTime.of(15, 0)).quota(2).remark("x".repeat(501)).build()));

        CrmTestDriveSlotView added = service.override(
                override("D1", "T2", "ADD_TEMP").startTime(LocalTime.of(14, 0))
                        .endTime(LocalTime.of(15, 0)).quota(2).remark("SENSITIVE_REMARK").build());
        assertNotNull(added.getId());
        assertEquals("MANUAL", added.getSource());
        assertEquals("ENABLED", added.getStatus());
        assertNull(added.getTemplateId());
        assertNull(added.getRuleId());
        ArgumentCaptor<CrmTestDriveSlot> captor = ArgumentCaptor.forClass(CrmTestDriveSlot.class);
        verify(slotRepository, org.mockito.Mockito.atLeastOnce()).insertIfAbsent(captor.capture());
        CrmTestDriveSlot last = captor.getValue();
        assertEquals(TestDriveSlotSource.MANUAL, last.getSource());
        assertEquals(TestDriveSlotStatus.ENABLED, last.getStatus());
    }

    private void assertCode(CrmErrorCode expected, Runnable action) {
        CrmException exception = assertThrows(CrmException.class, action::run);
        assertEquals(expected.getCode(), exception.getErrorCode().getCode());
    }

    private CrmSlotOverrideCmd.CrmSlotOverrideCmdBuilder override(String dealer, String slotCode, String action) {
        return CrmSlotOverrideCmd.builder().operator("admin").dealershipCode(dealer)
                .testDriveDate(DATE).slotCode(slotCode).action(action);
    }

    private CrmTestDriveSlotTemplate template(Long id, String dealer, int weekday) {
        return CrmTestDriveSlotTemplate.builder()
                .id(id).dealershipCode(dealer).weekday(weekday).templateName("模板")
                .status(TestDriveSlotTemplateStatus.ENABLED).build();
    }

    private CrmTestDriveSlotRule rule(Long id, Long templateId, String slotCode, int quota) {
        return CrmTestDriveSlotRule.builder()
                .id(id).templateId(templateId).slotCode(slotCode)
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0)).quota(quota)
                .status(TestDriveSlotRuleStatus.ENABLED).build();
    }

    private CrmTestDriveSlot slot(Long id, TestDriveSlotStatus status, int quota, int booked, int version) {
        return CrmTestDriveSlot.builder()
                .id(id).dealershipCode("D1").testDriveDate(DATE).slotCode("S1")
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0))
                .quota(quota).bookedCount(booked).version(version)
                .source(TestDriveSlotSource.TEMPLATE).status(status).build();
    }
}
