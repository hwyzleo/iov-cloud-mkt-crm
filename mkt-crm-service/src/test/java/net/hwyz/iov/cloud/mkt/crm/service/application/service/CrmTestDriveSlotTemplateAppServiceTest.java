package net.hwyz.iov.cloud.mkt.crm.service.application.service;

import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotRuleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotTemplateCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotRuleView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotTemplateDetailView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotTemplateView;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotRuleStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotTemplateStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmDealershipGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmDealershipRef;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotRule;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotTemplate;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotTemplateQuery;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRuleRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotTemplateRepository;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 试驾时段模板与规则应用服务单元测试（MKT-CRM-DSN-CR-002）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("试驾时段模板 - 应用服务")
class CrmTestDriveSlotTemplateAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-24T02:00:00Z");

    @Mock
    private CrmTestDriveSlotTemplateRepository templateRepository;
    @Mock
    private CrmTestDriveSlotRuleRepository ruleRepository;
    @Mock
    private CrmDealershipGateway dealershipGateway;

    private CrmTestDriveSlotTemplateAppService service;

    @BeforeEach
    void setUp() {
        service = new CrmTestDriveSlotTemplateAppService(templateRepository, ruleRepository,
                dealershipGateway, new CrmProperties(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("新增模板：参数/门店/冲突校验与成功")
    void 新增模板校验() {
        CrmException badWeekday = assertThrows(CrmException.class, () -> service.createTemplate(
                templateCmd().weekday(8).build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), badWeekday.getErrorCode().getCode());
        CrmException longName = assertThrows(CrmException.class, () -> service.createTemplate(
                templateCmd().templateName("n".repeat(129)).build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), longName.getErrorCode().getCode());
        CrmException longRemark = assertThrows(CrmException.class, () -> service.createTemplate(
                templateCmd().remark("r".repeat(501)).build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), longRemark.getErrorCode().getCode());

        when(dealershipGateway.findDealership("D1")).thenReturn(Optional.empty());
        CrmException missingDealer = assertThrows(CrmException.class,
                () -> service.createTemplate(templateCmd().build()));
        assertEquals(CrmErrorCode.CRM_DEALERSHIP_NOT_FOUND.getCode(), missingDealer.getErrorCode().getCode());

        when(dealershipGateway.findDealership("D1")).thenReturn(Optional.of(dealership()));
        when(templateRepository.findByDealershipAndWeekday("D1", 1))
                .thenReturn(Optional.of(CrmTestDriveSlotTemplate.builder().id(9L).build()));
        CrmException conflict = assertThrows(CrmException.class,
                () -> service.createTemplate(templateCmd().build()));
        assertEquals(CrmErrorCode.CRM_SLOT_TEMPLATE_CONFLICT.getCode(), conflict.getErrorCode().getCode());
        verify(templateRepository, never()).insert(any());

        when(templateRepository.findByDealershipAndWeekday("D1", 1)).thenReturn(Optional.empty());
        CrmSlotTemplateView view = service.createTemplate(templateCmd().build());
        assertEquals("ENABLED", view.getStatus());
        assertEquals(0L, view.getRuleCount());
        assertEquals("备注", view.getRemark());
        ArgumentCaptor<CrmTestDriveSlotTemplate> captor = ArgumentCaptor.forClass(CrmTestDriveSlotTemplate.class);
        verify(templateRepository).insert(captor.capture());
        assertEquals(TestDriveSlotTemplateStatus.ENABLED, captor.getValue().getStatus());
        assertEquals(NOW, captor.getValue().getCreatedAt());
    }

    @Test
    @DisplayName("列表/详情：规则数量与规则明细，模板不存在 103018")
    void 列表与详情() {
        CrmTestDriveSlotTemplate template = CrmTestDriveSlotTemplate.builder()
                .id(1L).dealershipCode("D1").weekday(0).templateName("每天").status(TestDriveSlotTemplateStatus.ENABLED)
                .createdAt(NOW).updatedAt(NOW).build();
        when(templateRepository.search(any())).thenReturn(CrmPage.<CrmTestDriveSlotTemplate>builder()
                .items(List.of(template)).total(1).page(0).size(10).build());
        when(ruleRepository.countByTemplateId(1L)).thenReturn(2L);
        CrmPageView<CrmSlotTemplateView> page = service.listTemplates("D1", null, "ENABLED", 0, 10);
        assertEquals(1L, page.getTotal());
        assertEquals(2L, page.getItems().get(0).getRuleCount());

        CrmTestDriveSlotRule rule = CrmTestDriveSlotRule.builder()
                .id(2L).templateId(1L).slotCode("S1")
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0)).quota(3)
                .status(TestDriveSlotRuleStatus.ENABLED).build();
        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
        when(ruleRepository.listByTemplateId(1L)).thenReturn(List.of(rule));
        CrmSlotTemplateDetailView detail = service.getTemplate(1L);
        assertEquals(1L, detail.getRuleCount());
        assertEquals("09:00", detail.getRules().get(0).getStartTime());

        when(templateRepository.findById(99L)).thenReturn(Optional.empty());
        CrmException notFound = assertThrows(CrmException.class, () -> service.getTemplate(99L));
        assertEquals(CrmErrorCode.CRM_SLOT_TEMPLATE_NOT_FOUND.getCode(), notFound.getErrorCode().getCode());
    }

    @Test
    @DisplayName("规则 CRUD：模板不存在 103018、规则重复 103019、规则不存在 103020、日期非法 103000")
    void 规则校验() {
        when(templateRepository.findById(1L)).thenReturn(Optional.empty());
        CrmException missingTemplate = assertThrows(CrmException.class,
                () -> service.createRule(1L, ruleCmd().build()));
        assertEquals(CrmErrorCode.CRM_SLOT_TEMPLATE_NOT_FOUND.getCode(),
                missingTemplate.getErrorCode().getCode());

        when(templateRepository.findById(1L)).thenReturn(Optional.of(CrmTestDriveSlotTemplate.builder()
                .id(1L).dealershipCode("D1").weekday(1).templateName("模板")
                .status(TestDriveSlotTemplateStatus.ENABLED).build()));
        CrmException badDates = assertThrows(CrmException.class, () -> service.createRule(1L,
                ruleCmd().effectiveStartDate(LocalDate.of(2026, 12, 31))
                        .effectiveEndDate(LocalDate.of(2026, 12, 1)).build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), badDates.getErrorCode().getCode());
        CrmException badQuota = assertThrows(CrmException.class,
                () -> service.createRule(1L, ruleCmd().quota(0).build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), badQuota.getErrorCode().getCode());

        when(ruleRepository.findByTemplateAndSlotCode(1L, "S1"))
                .thenReturn(Optional.of(CrmTestDriveSlotRule.builder().id(5L).build()));
        CrmException conflict = assertThrows(CrmException.class,
                () -> service.createRule(1L, ruleCmd().build()));
        assertEquals(CrmErrorCode.CRM_SLOT_TEMPLATE_CONFLICT.getCode(), conflict.getErrorCode().getCode());

        when(ruleRepository.findById(99L)).thenReturn(Optional.empty());
        CrmException missingRule = assertThrows(CrmException.class,
                () -> service.updateRule(ruleCmd().id(99L).build()));
        assertEquals(CrmErrorCode.CRM_SLOT_RULE_NOT_FOUND.getCode(), missingRule.getErrorCode().getCode());
        CrmException deleteMissing = assertThrows(CrmException.class,
                () -> service.deleteRule(99L, "admin"));
        assertEquals(CrmErrorCode.CRM_SLOT_RULE_NOT_FOUND.getCode(),
                deleteMissing.getErrorCode().getCode());
    }

    @Test
    @DisplayName("新增/更新/删除规则成功，删除模板级联删除规则并保留外部时段行")
    void 规则与模板写操作() {
        CrmTestDriveSlotTemplate template = CrmTestDriveSlotTemplate.builder()
                .id(1L).dealershipCode("D1").weekday(1).templateName("模板")
                .status(TestDriveSlotTemplateStatus.ENABLED).createdAt(NOW).updatedAt(NOW).build();
        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
        when(ruleRepository.findByTemplateAndSlotCode(1L, "S1")).thenReturn(Optional.empty());
        CrmSlotRuleView created = service.createRule(1L, ruleCmd()
                .effectiveStartDate(LocalDate.of(2026, 12, 1))
                .effectiveEndDate(LocalDate.of(2026, 12, 31)).build());
        assertEquals("S1", created.getSlotCode());
        assertEquals("09:00", created.getStartTime());
        assertEquals("10:00", created.getEndTime());
        assertEquals(TestDriveSlotRuleStatus.ENABLED, TestDriveSlotRuleStatus.valueOf(created.getStatus()));
        verify(ruleRepository).insert(any());

        CrmTestDriveSlotRule existing = CrmTestDriveSlotRule.builder()
                .id(2L).templateId(1L).slotCode("S1")
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0)).quota(2)
                .status(TestDriveSlotRuleStatus.ENABLED).createdAt(NOW).updatedAt(NOW).build();
        when(ruleRepository.findById(2L)).thenReturn(Optional.of(existing));
        when(ruleRepository.findByTemplateAndSlotCode(1L, "S2")).thenReturn(Optional.empty());
        CrmSlotRuleView updated = service.updateRule(ruleCmd().id(2L).slotCode("S2").quota(5).build());
        assertEquals("S2", updated.getSlotCode());
        assertEquals(5, updated.getQuota());
        verify(ruleRepository).update(any());

        CrmException deleteRuleNoOperator = assertThrows(CrmException.class,
                () -> service.deleteRule(2L, null));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(),
                deleteRuleNoOperator.getErrorCode().getCode());
        service.deleteRule(2L, "admin");
        verify(ruleRepository).deleteById(2L);

        CrmException deleteTemplateNoOperator = assertThrows(CrmException.class,
                () -> service.deleteTemplate(1L, ""));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(),
                deleteTemplateNoOperator.getErrorCode().getCode());
        service.deleteTemplate(1L, "admin");
        verify(ruleRepository).deleteByTemplateId(1L);
        verify(templateRepository).deleteById(1L);
    }

    private CrmSlotTemplateCmd.CrmSlotTemplateCmdBuilder templateCmd() {
        return CrmSlotTemplateCmd.builder().operator("admin").dealershipCode("D1")
                .weekday(1).templateName("周一模板").remark("备注");
    }

    private CrmSlotRuleCmd.CrmSlotRuleCmdBuilder ruleCmd() {
        return CrmSlotRuleCmd.builder().operator("admin").slotCode("S1")
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0)).quota(2);
    }

    private CrmDealershipRef dealership() {
        return CrmDealershipRef.builder().code("D1").name("门店1").build();
    }
}
