package net.hwyz.iov.cloud.mkt.crm.service.it;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusLanguageDriverAutoConfiguration;
import net.hwyz.iov.cloud.edd.mdm.api.vo.response.CarLineResponse;
import net.hwyz.iov.cloud.edd.org.api.vo.DealershipExService;
import net.hwyz.iov.cloud.edd.umr.api.service.MessageService;
import net.hwyz.iov.cloud.edd.vmd.api.vo.response.VehicleExResponse;
import net.hwyz.iov.cloud.framework.mysql.config.MyBatisMetaObjectHandler;
import net.hwyz.iov.cloud.framework.mysql.config.MyBatisPlusConfig;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotBatchCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotOverrideCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotRollCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotRuleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotTemplateCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveCreateCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveRescheduleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveSlotCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveVehicleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmMobileTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationItemView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationPreviewView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationResultView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotRuleView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotTemplateDetailView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotTemplateView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveAdminAppService;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveAppService;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveMetaAppService;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveSlotGenerationAppService;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveSlotTemplateAppService;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmNotificationGateway;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external.CrmMdmCarLineClient;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external.CrmOrgDealershipClient;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external.CrmVmdVehicleClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.JdbcTemplateAutoConfiguration;
import org.springframework.boot.autoconfigure.transaction.TransactionAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;

/**
 * 试驾时段排班模板与自动生成真实 MySQL 集成测试（MKT-CRM-DSN-CR-002）。
 * <p>
 * 执行方式：
 * <pre>
 * mvn test -Dit.mysql.password=&lt;password&gt; [-Dit.mysql.db=db_crm_cr002_it]
 * </pre>
 *
 * @author hwyz_leo
 */
@EnabledIfSystemProperty(named = "it.mysql.password", matches = ".+")
@SpringBootTest(classes = CrmSlotGenerationIT.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.cloud.nacos.config.enabled=false",
                "spring.cloud.nacos.discovery.enabled=false",
                "spring.datasource.url=jdbc:mysql://${it.mysql.host:127.0.0.1}:${it.mysql.port:3306}/${it.mysql.db:db_crm_it}"
                        + "?useUnicode=true&characterEncoding=utf8&allowMultiQueries=true"
                        + "&allowPublicKeyRetrieval=true&useSSL=false&connectionTimeZone=UTC"
                        + "&forceConnectionTimeZoneToSession=true&preserveInstants=true&createDatabaseIfNotExist=true",
                "spring.datasource.username=${it.mysql.username:root}",
                "spring.datasource.password=${it.mysql.password:}",
                "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
                "spring.flyway.enabled=true",
                "spring.flyway.locations=classpath:db/migration",
                "spring.flyway.baseline-on-migrate=true",
                "spring.flyway.baseline-version=0",
                "spring.flyway.validate-on-migrate=true",
                "iov.web.jackson.zone-id=UTC",
                "iov.mysql.mapper-validation.mode=fail",
                "mybatis-plus.mapper-locations=classpath*:mappers/*.xml",
                "crm.reminder.enabled=false",
                "crm.slot-generation.enabled=false"
        })
class CrmSlotGenerationIT {

    private static final String OPERATOR = "tester";
    private static final String DEALER = "D_SLOT1";
    private static final String DEALER_2 = "D_SLOT2";
    private static final String DEALER_3 = "D_SLOT3";
    private static final String SERIES = "CL_SLOT1";

    @Autowired
    private CrmTestDriveSlotTemplateAppService templateAppService;
    @Autowired
    private CrmTestDriveSlotGenerationAppService generationAppService;
    @Autowired
    private CrmTestDriveAdminAppService adminAppService;
    @Autowired
    private CrmTestDriveAppService appService;
    @Autowired
    private CrmTestDriveMetaAppService metaAppService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private CrmMdmCarLineClient carLineClient;
    @MockBean
    private CrmOrgDealershipClient dealershipClient;
    @MockBean
    private CrmVmdVehicleClient vehicleClient;
    @MockBean
    private CrmNotificationGateway notificationGateway;
    @MockBean
    private MessageService messageService;

    @BeforeEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM crm_test_drive_slot_rule");
        jdbcTemplate.update("DELETE FROM crm_test_drive_slot_template");
        jdbcTemplate.update("DELETE FROM crm_test_drive_slot");
        jdbcTemplate.update("DELETE FROM crm_test_drive_appointment");
        jdbcTemplate.update("DELETE FROM crm_test_drive_vehicle");
        lenient().when(dealershipClient.getByCode(DEALER)).thenReturn(DealershipExService.builder()
                .code(DEALER).name("时段门店1").address("地址1").build());
        lenient().when(dealershipClient.getByCode(DEALER_2)).thenReturn(DealershipExService.builder()
                .code(DEALER_2).name("时段门店2").address("地址2").build());
        lenient().when(dealershipClient.getByCode(DEALER_3)).thenReturn(DealershipExService.builder()
                .code(DEALER_3).name("时段门店3").address("地址3").build());
        lenient().when(carLineClient.getByCode(SERIES)).thenReturn(CarLineResponse.builder()
                .code(SERIES).name("时段车型").nameLocal("时段车系").build());
        lenient().when(vehicleClient.getByVin("VIN_SLOT")).thenReturn(VehicleExResponse.builder()
                .vin("VIN_SLOT").build());
    }

    @Test
    @DisplayName("CR-002 IT-01：模板与规则 CRUD、冲突与不存在错误码")
    void 模板与规则CRUD() {
        CrmSlotTemplateView template = templateAppService.createTemplate(templateCmd(DEALER, 1, "周一模板")
                .remark("初始备注").build());
        assertNotNull(template.getId());
        assertEquals(DEALER, template.getDealershipCode());
        assertEquals(1, template.getWeekday());
        assertEquals("ENABLED", template.getStatus());
        assertEquals(0L, template.getRuleCount());
        assertEquals("初始备注", template.getRemark());

        CrmPageView<CrmSlotTemplateView> page = templateAppService.listTemplates(DEALER, 1, "ENABLED", 0, 10);
        assertEquals(1L, page.getTotal());
        assertEquals(0L, page.getItems().get(0).getRuleCount());

        CrmException duplicateTemplate = assertThrows(CrmException.class,
                () -> templateAppService.createTemplate(templateCmd(DEALER, 1, "重复模板").build()));
        assertEquals(CrmErrorCode.CRM_SLOT_TEMPLATE_CONFLICT.getCode(),
                duplicateTemplate.getErrorCode().getCode());

        CrmException missingDealer = assertThrows(CrmException.class,
                () -> templateAppService.createTemplate(templateCmd("D_MISSING", 1, "缺门店").build()));
        assertEquals(CrmErrorCode.CRM_DEALERSHIP_NOT_FOUND.getCode(),
                missingDealer.getErrorCode().getCode());

        CrmSlotRuleView rule = templateAppService.createRule(template.getId(), ruleCmd("S1",
                LocalTime.of(9, 0), LocalTime.of(10, 0), 2).build());
        assertNotNull(rule.getId());
        assertEquals(template.getId(), rule.getTemplateId());
        assertEquals("09:00", rule.getStartTime());
        assertEquals("10:00", rule.getEndTime());
        assertEquals("ENABLED", rule.getStatus());

        CrmException duplicateRule = assertThrows(CrmException.class,
                () -> templateAppService.createRule(template.getId(), ruleCmd("S1",
                        LocalTime.of(10, 0), LocalTime.of(11, 0), 2).build()));
        assertEquals(CrmErrorCode.CRM_SLOT_TEMPLATE_CONFLICT.getCode(),
                duplicateRule.getErrorCode().getCode());

        CrmSlotTemplateDetailView detail = templateAppService.getTemplate(template.getId());
        assertEquals(1L, detail.getRuleCount());
        assertEquals(1, detail.getRules().size());
        assertEquals("S1", detail.getRules().get(0).getSlotCode());

        CrmSlotTemplateView updated = templateAppService.updateTemplate(templateCmd(DEALER, 1, "周一模板改")
                .id(template.getId()).operator(OPERATOR).status("DISABLED").build());
        assertEquals("DISABLED", updated.getStatus());
        assertEquals("周一模板改", updated.getTemplateName());
        assertEquals(1L, updated.getRuleCount());

        CrmSlotRuleView updatedRule = templateAppService.updateRule(ruleCmd("S1",
                LocalTime.of(9, 30), LocalTime.of(11, 0), 5)
                .id(rule.getId()).operator(OPERATOR)
                .effectiveStartDate(LocalDate.of(2026, 12, 1))
                .effectiveEndDate(LocalDate.of(2026, 12, 31)).build());
        assertEquals("09:30", updatedRule.getStartTime());
        assertEquals(5, updatedRule.getQuota());
        assertEquals(LocalDate.of(2026, 12, 31), updatedRule.getEffectiveEndDate());

        CrmSlotRuleView clearedRule = templateAppService.updateRule(ruleCmd("S1",
                LocalTime.of(9, 30), LocalTime.of(11, 0), 5)
                .id(rule.getId()).operator(OPERATOR)
                .effectiveStartDate(LocalDate.of(2026, 12, 1))
                .effectiveEndDate(null).build());
        assertNull(clearedRule.getEffectiveEndDate());

        templateAppService.deleteRule(rule.getId(), OPERATOR);
        assertEquals(0L, templateAppService.getTemplate(template.getId()).getRuleCount());

        templateAppService.deleteTemplate(template.getId(), OPERATOR);
        CrmException missingTemplate = assertThrows(CrmException.class,
                () -> templateAppService.getTemplate(template.getId()));
        assertEquals(CrmErrorCode.CRM_SLOT_TEMPLATE_NOT_FOUND.getCode(),
                missingTemplate.getErrorCode().getCode());
        CrmException ruleNotFound = assertThrows(CrmException.class,
                () -> templateAppService.updateRule(ruleCmd("S1", LocalTime.of(9, 0),
                        LocalTime.of(10, 0), 2).id(rule.getId()).operator(OPERATOR).build()));
        assertEquals(CrmErrorCode.CRM_SLOT_RULE_NOT_FOUND.getCode(),
                ruleNotFound.getErrorCode().getCode());
        CrmException createUnderMissing = assertThrows(CrmException.class,
                () -> templateAppService.createRule(template.getId(), ruleCmd("S1",
                        LocalTime.of(9, 0), LocalTime.of(10, 0), 2).build()));
        assertEquals(CrmErrorCode.CRM_SLOT_TEMPLATE_NOT_FOUND.getCode(),
                createUnderMissing.getErrorCode().getCode());
    }

    @Test
    @DisplayName("CR-002 IT-02：批量预览/生成动作、手工保护、调高与幂等")
    void 批量预览与生成动作幂等() {
        LocalDate date1 = LocalDate.now(ZoneOffset.UTC).plusDays(20);
        LocalDate date2 = date1.plusDays(1);
        CrmSlotTemplateView template = templateAppService.createTemplate(
                templateCmd(DEALER, 0, "每天模板").build());
        CrmSlotRuleView rule1 = templateAppService.createRule(template.getId(),
                ruleCmd("S1", LocalTime.of(9, 0), LocalTime.of(10, 0), 3).build());
        templateAppService.createRule(template.getId(),
                ruleCmd("S2", LocalTime.of(10, 0), LocalTime.of(11, 0), 2).build());
        // 已存在手工时段：生成必须跳过且不覆盖
        adminAppService.createSlot(CrmTestDriveSlotCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER).testDriveDate(date1).slotCode("S2")
                .startTime(LocalTime.of(10, 0)).endTime(LocalTime.of(11, 0)).quota(2).build());

        CrmSlotGenerationPreviewView preview = generationAppService.preview(batchCmd(DEALER, date1, date2));
        assertEquals(1, preview.getSummary().getDealershipCount());
        assertEquals(2, preview.getSummary().getDateCount());
        assertEquals(3, preview.getSummary().getCreateCount());
        assertEquals(0, preview.getSummary().getRaiseQuotaCount());
        assertEquals(0, preview.getSummary().getKeepCount());
        assertEquals(1, preview.getSummary().getSkipManualCount());
        assertEquals(0, preview.getSummary().getNoTemplateCount());
        assertFalse(preview.getTruncated());
        assertEquals(4, preview.getItems().size());
        assertEquals(1L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ?", DEALER));
        CrmSlotGenerationItemView createItem = preview.getItems().stream()
                .filter(i -> "S1".equals(i.getSlotCode())).findFirst().orElseThrow();
        assertEquals("CREATE", createItem.getAction());
        assertEquals(3, createItem.getTargetQuota());
        assertEquals(template.getId(), createItem.getTemplateId());
        assertEquals(rule1.getId(), createItem.getRuleId());
        CrmSlotGenerationItemView skipItem = preview.getItems().stream()
                .filter(i -> "S2".equals(i.getSlotCode()) && date1.equals(i.getTestDriveDate()))
                .findFirst().orElseThrow();
        assertEquals("SKIP_MANUAL", skipItem.getAction());
        assertEquals(2, skipItem.getCurrentQuota());

        CrmSlotGenerationResultView result = generationAppService.generate(batchCmd(DEALER, date1, date2));
        assertEquals(3, result.getCreatedCount());
        assertEquals(0, result.getRaisedQuotaCount());
        assertEquals(0, result.getKeepCount());
        assertEquals(1, result.getSkipManualCount());
        assertEquals(0, result.getNoTemplateCount());
        assertEquals(0, result.getFailedCount());
        assertFalse(result.getTruncated());
        assertEquals(4L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ?", DEALER));
        assertEquals(1L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ? "
                + "AND test_drive_date = ? AND slot_code = 'S2' AND source = 'MANUAL'", DEALER, date1));
        assertEquals(3L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ? "
                + "AND source = 'TEMPLATE' AND status = 'ENABLED' AND template_id = ? AND rule_id IS NOT NULL",
                DEALER, template.getId()));
        assertEquals("TEMPLATE", jdbcTemplate.queryForObject("SELECT source FROM crm_test_drive_slot "
                + "WHERE dealership_code = ? AND test_drive_date = ? AND slot_code = 'S1'",
                String.class, DEALER, date1));

        CrmSlotGenerationResultView repeated = generationAppService.generate(batchCmd(DEALER, date1, date2));
        assertEquals(0, repeated.getCreatedCount());
        assertEquals(3, repeated.getKeepCount());
        assertEquals(1, repeated.getSkipManualCount());
        assertEquals(4L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ?", DEALER));

        // 调高配额：booked_count=6，规则 quota=5 -> 目标 max(5,6)=6，不覆盖 booked_count
        jdbcTemplate.update("UPDATE crm_test_drive_slot SET booked_count = 6 "
                + "WHERE dealership_code = ? AND test_drive_date = ? AND slot_code = 'S1'", DEALER, date1);
        templateAppService.updateRule(ruleCmd("S1", LocalTime.of(9, 0), LocalTime.of(10, 0), 5)
                .id(rule1.getId()).operator(OPERATOR).build());
        CrmSlotGenerationPreviewView raisePreview = generationAppService.preview(batchCmd(DEALER, date1, date1));
        CrmSlotGenerationItemView raiseItem = raisePreview.getItems().stream()
                .filter(i -> "S1".equals(i.getSlotCode())).findFirst().orElseThrow();
        assertEquals("RAISE_QUOTA", raiseItem.getAction());
        assertEquals(3, raiseItem.getCurrentQuota());
        assertEquals(6, raiseItem.getTargetQuota());
        assertEquals(6, raiseItem.getBookedCount());
        assertEquals(1, raisePreview.getSummary().getRaiseQuotaCount());
        assertEquals(1, raisePreview.getSummary().getSkipManualCount());

        CrmSlotGenerationResultView raiseResult = generationAppService.generate(batchCmd(DEALER, date1, date1));
        assertEquals(1, raiseResult.getRaisedQuotaCount());
        assertEquals(0, raiseResult.getCreatedCount());
        assertEquals(0, raiseResult.getKeepCount());
        assertEquals(1, raiseResult.getSkipManualCount());
        assertEquals(6L, count("SELECT quota FROM crm_test_drive_slot WHERE dealership_code = ? "
                + "AND test_drive_date = ? AND slot_code = 'S1'", DEALER, date1));
        assertEquals(6L, count("SELECT booked_count FROM crm_test_drive_slot WHERE dealership_code = ? "
                + "AND test_drive_date = ? AND slot_code = 'S1'", DEALER, date1));
    }

    @Test
    @DisplayName("CR-002 IT-03：weekday 0/1..7 与规则生效日期范围")
    void weekday与生效日期() {
        LocalDate nextMonday = LocalDate.now(ZoneOffset.UTC).with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.MONDAY));
        LocalDate nextTuesday = nextMonday.plusDays(1);
        CrmSlotTemplateView monday = templateAppService.createTemplate(
                templateCmd(DEALER, 1, "周一模板").build());
        templateAppService.createRule(monday.getId(), ruleCmd("S1",
                LocalTime.of(9, 0), LocalTime.of(10, 0), 1).build());
        CrmSlotGenerationPreviewView preview = generationAppService.preview(
                batchCmd(DEALER, nextMonday, nextTuesday));
        assertEquals(1, preview.getSummary().getCreateCount());
        assertEquals(1, preview.getSummary().getNoTemplateCount());
        assertEquals(2, preview.getItems().size());
        assertEquals("CREATE", preview.getItems().get(0).getAction());
        assertEquals("NO_TEMPLATE", preview.getItems().get(1).getAction());

        CrmSlotTemplateView everyday = templateAppService.createTemplate(
                templateCmd(DEALER_2, 0, "每天模板").build());
        templateAppService.createRule(everyday.getId(), ruleCmd("S1",
                LocalTime.of(9, 0), LocalTime.of(10, 0), 1).build());
        CrmSlotGenerationPreviewView everyPreview = generationAppService.preview(
                batchCmd(DEALER_2, nextMonday, nextTuesday));
        assertEquals(2, everyPreview.getSummary().getCreateCount());
        assertEquals(0, everyPreview.getSummary().getNoTemplateCount());

        CrmSlotTemplateView rangeTemplate = templateAppService.createTemplate(
                templateCmd(DEALER_3, 0, "生效区间模板").build());
        templateAppService.createRule(rangeTemplate.getId(), ruleCmd("S1",
                LocalTime.of(9, 0), LocalTime.of(10, 0), 1)
                .effectiveStartDate(nextTuesday).effectiveEndDate(nextTuesday).build());
        CrmSlotGenerationPreviewView rangePreview = generationAppService.preview(
                batchCmd(DEALER_3, nextMonday, nextTuesday.plusDays(1)));
        assertEquals(1, rangePreview.getSummary().getCreateCount());
        assertEquals(2, rangePreview.getSummary().getNoTemplateCount());
        assertEquals("NO_TEMPLATE", rangePreview.getItems().get(0).getAction());
        assertEquals("CREATE", rangePreview.getItems().get(1).getAction());
        assertEquals("NO_TEMPLATE", rangePreview.getItems().get(2).getAction());
    }

    @Test
    @DisplayName("CR-002 IT-04：批量范围校验与 allDealerships 语义")
    void 批量范围校验与全部门店() {
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(25);
        CrmException empty = assertThrows(CrmException.class, () -> generationAppService.preview(
                CrmSlotBatchCmd.builder().operator(OPERATOR).allDealerships(false)
                        .dealershipCodes(List.of()).startDate(date).endDate(date).build()));
        assertEquals(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID.getCode(), empty.getErrorCode().getCode());

        CrmException reversed = assertThrows(CrmException.class, () -> generationAppService.preview(
                batchCmd(DEALER, date.plusDays(1), date)));
        assertEquals(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID.getCode(), reversed.getErrorCode().getCode());

        CrmException tooManyDays = assertThrows(CrmException.class, () -> generationAppService.preview(
                batchCmd(DEALER, date, date.plusDays(90))));
        assertEquals(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID.getCode(), tooManyDays.getErrorCode().getCode());

        List<String> tooManyDealers = new ArrayList<>();
        for (int i = 0; i < 201; i++) {
            tooManyDealers.add("D_" + i);
        }
        CrmException overDealers = assertThrows(CrmException.class, () -> generationAppService.preview(
                CrmSlotBatchCmd.builder().operator(OPERATOR).allDealerships(false)
                        .dealershipCodes(tooManyDealers).startDate(date).endDate(date).build()));
        assertEquals(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID.getCode(), overDealers.getErrorCode().getCode());

        templateAppService.createTemplate(templateCmd(DEALER, 0, "启用门店1模板").build());
        templateAppService.createTemplate(templateCmd(DEALER_2, 0, "启用门店2模板").build());
        CrmSlotTemplateView disabled = templateAppService.createTemplate(
                templateCmd(DEALER_3, 0, "停用门店3模板").build());
        templateAppService.updateTemplate(templateCmd(DEALER_3, 0, "停用门店3模板")
                .id(disabled.getId()).operator(OPERATOR).status("DISABLED").build());

        CrmSlotGenerationPreviewView all = generationAppService.preview(
                CrmSlotBatchCmd.builder().operator(OPERATOR).allDealerships(true)
                        .startDate(date).endDate(date).build());
        assertEquals(2, all.getSummary().getDealershipCount());
        assertEquals(2, all.getSummary().getNoTemplateCount());
        assertTrue(all.getItems().stream().allMatch(i -> "NO_TEMPLATE".equals(i.getAction())));
        assertTrue(all.getItems().stream().noneMatch(i -> DEALER_3.equals(i.getDealershipCode())));

        // explicit list includes DEALER_3 too
        CrmSlotGenerationPreviewView explicit = generationAppService.preview(
                CrmSlotBatchCmd.builder().operator(OPERATOR).allDealerships(false)
                        .dealershipCodes(List.of(DEALER_3)).startDate(date).endDate(date).build());
        assertEquals(1, explicit.getSummary().getDealershipCount());
        assertEquals(1, explicit.getSummary().getNoTemplateCount());
    }

    @Test
    @DisplayName("CR-002 IT-05：并发生成幂等且不覆盖 booked_count")
    void 并发生成幂等() throws Exception {
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(30);
        CrmSlotTemplateView template = templateAppService.createTemplate(
                templateCmd(DEALER, 0, "并发模板").build());
        templateAppService.createRule(template.getId(), ruleCmd("S1",
                LocalTime.of(9, 0), LocalTime.of(10, 0), 3).build());
        CrmSlotBatchCmd cmd = batchCmd(DEALER, date, date);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<CrmSlotGenerationResultView> f1 = pool.submit(() -> concurrentGenerate(cmd, ready, start));
            Future<CrmSlotGenerationResultView> f2 = pool.submit(() -> concurrentGenerate(cmd, ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            CrmSlotGenerationResultView r1 = f1.get(15, TimeUnit.SECONDS);
            CrmSlotGenerationResultView r2 = f2.get(15, TimeUnit.SECONDS);
            assertEquals(1, r1.getCreatedCount() + r2.getCreatedCount(),
                    "并发生成只能实际新增一条");
            assertEquals(1, r1.getKeepCount() + r2.getKeepCount(),
                    "另一并发请求应幂等记为保留");
            assertEquals(0, r1.getFailedCount() + r2.getFailedCount());
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ?", DEALER));
        assertEquals(3L, count("SELECT quota FROM crm_test_drive_slot WHERE dealership_code = ?", DEALER));
        assertEquals(0L, count("SELECT booked_count FROM crm_test_drive_slot WHERE dealership_code = ?", DEALER));

        jdbcTemplate.update("UPDATE crm_test_drive_slot SET booked_count = 2 WHERE dealership_code = ?", DEALER);
        CrmSlotGenerationResultView again = generationAppService.generate(cmd);
        assertEquals(0, again.getCreatedCount());
        assertEquals(1, again.getKeepCount());
        assertEquals(2L, count("SELECT booked_count FROM crm_test_drive_slot WHERE dealership_code = ?", DEALER));
    }

    @Test
    @DisplayName("CR-002 IT-06：例外覆盖 CLOSE/ENABLE/ADJUST_QUOTA/ADD_TEMP 与错误码")
    void 例外覆盖动作与错误() {
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(40);
        CrmTestDriveSlotView slot = adminAppService.createSlot(CrmTestDriveSlotCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER).testDriveDate(date).slotCode("S1")
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0)).quota(3).build());
        assertEquals("MANUAL", slot.getSource());
        assertEquals("ENABLED", slot.getStatus());

        CrmTestDriveSlotView closed = generationAppService.override(overrideCmd("S1", "CLOSE").build());
        assertEquals("CLOSED", closed.getStatus());
        assertEquals("MANUAL", closed.getSource());
        assertEquals(1L, count("SELECT version FROM crm_test_drive_slot WHERE id = ?", slot.getId()));
        CrmException closeAgain = assertThrows(CrmException.class,
                () -> generationAppService.override(overrideCmd("S1", "CLOSE").build()));
        assertEquals(CrmErrorCode.CRM_STATE_CONFLICT.getCode(), closeAgain.getErrorCode().getCode());

        CrmTestDriveSlotView enabled = generationAppService.override(overrideCmd("S1", "ENABLE").build());
        assertEquals("ENABLED", enabled.getStatus());
        assertEquals(2L, count("SELECT version FROM crm_test_drive_slot WHERE id = ?", slot.getId()));
        CrmException enableAgain = assertThrows(CrmException.class,
                () -> generationAppService.override(overrideCmd("S1", "ENABLE").build()));
        assertEquals(CrmErrorCode.CRM_STATE_CONFLICT.getCode(), enableAgain.getErrorCode().getCode());

        jdbcTemplate.update("UPDATE crm_test_drive_slot SET booked_count = 1 WHERE id = ?", slot.getId());
        CrmException closeBooked = assertThrows(CrmException.class,
                () -> generationAppService.override(overrideCmd("S1", "CLOSE").build()));
        assertEquals(CrmErrorCode.CRM_SLOT_CLOSE_CONFLICT.getCode(), closeBooked.getErrorCode().getCode());
        assertEquals("ENABLED", jdbcTemplate.queryForObject(
                "SELECT status FROM crm_test_drive_slot WHERE id = ?", String.class, slot.getId()));

        CrmException adjustBelow = assertThrows(CrmException.class,
                () -> generationAppService.override(overrideCmd("S1", "ADJUST_QUOTA").quota(0).build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), adjustBelow.getErrorCode().getCode());
        CrmTestDriveSlotView adjusted = generationAppService.override(
                overrideCmd("S1", "ADJUST_QUOTA").quota(2).build());
        assertEquals(2, adjusted.getQuota());
        assertEquals(1, adjusted.getBookedCount());
        assertEquals("MANUAL", adjusted.getSource());
        assertEquals("ENABLED", adjusted.getStatus());

        CrmException missingSlot = assertThrows(CrmException.class,
                () -> generationAppService.override(overrideCmd("S_MISSING", "CLOSE").build()));
        assertEquals(CrmErrorCode.CRM_SLOT_NOT_FOUND.getCode(), missingSlot.getErrorCode().getCode());

        CrmException missingDealer = assertThrows(CrmException.class,
                () -> generationAppService.override(overrideCmd("S1", "CLOSE")
                        .dealershipCode("D_MISSING").build()));
        assertEquals(CrmErrorCode.CRM_DEALERSHIP_NOT_FOUND.getCode(), missingDealer.getErrorCode().getCode());

        CrmException badAction = assertThrows(CrmException.class,
                () -> generationAppService.override(overrideCmd("S1", "BOGUS").build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), badAction.getErrorCode().getCode());

        CrmException longRemark = assertThrows(CrmException.class,
                () -> generationAppService.override(overrideCmd("T3", "ADD_TEMP")
                        .startTime(LocalTime.of(14, 0)).endTime(LocalTime.of(15, 0)).quota(2)
                        .remark("x".repeat(501)).build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), longRemark.getErrorCode().getCode());

        CrmTestDriveSlotView added = generationAppService.override(overrideCmd("T1", "ADD_TEMP")
                .startTime(LocalTime.of(14, 0)).endTime(LocalTime.of(15, 0)).quota(2)
                .remark("敏感覆盖备注").build());
        assertNotNull(added.getId());
        assertEquals("MANUAL", added.getSource());
        assertEquals("ENABLED", added.getStatus());
        assertNull(added.getTemplateId());
        assertNull(added.getRuleId());
        assertEquals("14:00", added.getStartTime());
        assertEquals(0L, count("SELECT COUNT(*) FROM information_schema.COLUMNS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'crm_test_drive_slot' "
                + "AND COLUMN_NAME = 'remark'"));
        CrmException duplicateAdd = assertThrows(CrmException.class,
                () -> generationAppService.override(overrideCmd("T1", "ADD_TEMP")
                        .startTime(LocalTime.of(14, 0)).endTime(LocalTime.of(15, 0)).quota(2).build()));
        assertEquals(CrmErrorCode.CRM_SLOT_CONFLICT.getCode(), duplicateAdd.getErrorCode().getCode());
        CrmException badTime = assertThrows(CrmException.class,
                () -> generationAppService.override(overrideCmd("T2", "ADD_TEMP")
                        .startTime(LocalTime.of(15, 0)).endTime(LocalTime.of(14, 0)).quota(2).build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), badTime.getErrorCode().getCode());
    }

    @Test
    @DisplayName("CR-002 IT-07：手机端 meta/slots 过滤 CLOSED/已开始；预约与改期状态/时间下限校验")
    void 手机端过滤与预约改期校验() {
        adminAppService.createVehicle(CrmTestDriveVehicleCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER).seriesCode(SERIES).build());
        LocalDate tomorrow = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        adminAppService.createSlot(CrmTestDriveSlotCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER).testDriveDate(tomorrow).slotCode("S1")
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0)).quota(2).build());
        adminAppService.createSlot(CrmTestDriveSlotCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER).testDriveDate(tomorrow).slotCode("S2")
                .startTime(LocalTime.of(10, 0)).endTime(LocalTime.of(11, 0)).quota(2).build());
        generationAppService.override(overrideCmd("S2", "CLOSE").testDriveDate(tomorrow).build());
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        adminAppService.createSlot(CrmTestDriveSlotCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER).testDriveDate(today).slotCode("S0")
                .startTime(LocalTime.of(0, 0)).endTime(LocalTime.of(0, 30)).quota(2).build());

        List<CrmMobileTestDriveSlotView> slots = metaAppService.listSlots(DEALER, tomorrow);
        assertEquals(1, slots.size());
        assertEquals("S1", slots.get(0).getSlotCode());
        assertTrue(metaAppService.listSlots(DEALER, today).isEmpty());

        CrmException closedBook = assertThrows(CrmException.class,
                () -> appService.create(createCmd("u1", tomorrow, "S2").build()));
        assertEquals(CrmErrorCode.CRM_SLOT_NOT_FOUND.getCode(), closedBook.getErrorCode().getCode());

        CrmException startedBook = assertThrows(CrmException.class,
                () -> appService.create(createCmd("u1", today, "S0").build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), startedBook.getErrorCode().getCode());

        CrmTestDriveAppointmentView original = appService.create(createCmd("u1", tomorrow, "S1").build());
        assertNotNull(original.getAppointmentNo());

        CrmException rescheduleClosed = assertThrows(CrmException.class,
                () -> appService.reschedule(CrmTestDriveRescheduleCmd.builder()
                        .userId("u1").appointmentNo(original.getAppointmentNo())
                        .testDriveDate(tomorrow).slotCode("S2").build()));
        assertEquals(CrmErrorCode.CRM_SLOT_NOT_FOUND.getCode(), rescheduleClosed.getErrorCode().getCode());

        CrmException rescheduleStarted = assertThrows(CrmException.class,
                () -> appService.reschedule(CrmTestDriveRescheduleCmd.builder()
                        .userId("u1").appointmentNo(original.getAppointmentNo())
                        .testDriveDate(today).slotCode("S0").build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), rescheduleStarted.getErrorCode().getCode());
    }

    @Test
    @DisplayName("CR-002 IT-08：updateSlot 不读写 status，仅配额/时间变化才置 source=MANUAL")
    void 更新时段来源与状态语义() {
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(41);
        CrmSlotTemplateView template = templateAppService.createTemplate(
                templateCmd(DEALER, 0, "编辑模板").build());
        templateAppService.createRule(template.getId(), ruleCmd("S1",
                LocalTime.of(9, 0), LocalTime.of(10, 0), 3).build());
        generationAppService.generate(batchCmd(DEALER, date, date));
        Long slotId = jdbcTemplate.queryForObject("SELECT id FROM crm_test_drive_slot "
                + "WHERE dealership_code = ? AND test_drive_date = ? AND slot_code = 'S1'",
                Long.class, DEALER, date);
        assertEquals("TEMPLATE", jdbcTemplate.queryForObject(
                "SELECT source FROM crm_test_drive_slot WHERE id = ?", String.class, slotId));

        CrmTestDriveSlotView unchanged = adminAppService.updateSlot(CrmTestDriveSlotCmd.builder()
                .id(slotId).operator(OPERATOR).dealershipCode(DEALER).testDriveDate(date).slotCode("S1")
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0)).quota(3).build());
        assertEquals("TEMPLATE", unchanged.getSource());
        assertEquals("TEMPLATE", jdbcTemplate.queryForObject(
                "SELECT source FROM crm_test_drive_slot WHERE id = ?", String.class, slotId));

        CrmTestDriveSlotView changed = adminAppService.updateSlot(CrmTestDriveSlotCmd.builder()
                .id(slotId).operator(OPERATOR).dealershipCode(DEALER).testDriveDate(date).slotCode("S1")
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0)).quota(5).build());
        assertEquals("MANUAL", changed.getSource());
        assertEquals("MANUAL", jdbcTemplate.queryForObject(
                "SELECT source FROM crm_test_drive_slot WHERE id = ?", String.class, slotId));

        CrmTestDriveSlotView closed = generationAppService.override(
                overrideCmd("S1", "CLOSE").testDriveDate(date).build());
        assertEquals("CLOSED", closed.getStatus());
        CrmTestDriveSlotView updatedClosed = adminAppService.updateSlot(CrmTestDriveSlotCmd.builder()
                .id(slotId).operator(OPERATOR).dealershipCode(DEALER).testDriveDate(date).slotCode("S1")
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0)).quota(6).build());
        assertEquals("CLOSED", updatedClosed.getStatus());
        assertEquals(6, updatedClosed.getQuota());
        assertEquals("CLOSED", jdbcTemplate.queryForObject(
                "SELECT status FROM crm_test_drive_slot WHERE id = ?", String.class, slotId));
    }

    @Test
    @DisplayName("CR-002 IT-09：滚动生成窗口 [today+1, today+N] 与天数校验")
    void 滚动生成窗口() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        CrmSlotTemplateView template = templateAppService.createTemplate(
                templateCmd(DEALER, 0, "滚动模板").build());
        templateAppService.createRule(template.getId(), ruleCmd("S1",
                LocalTime.of(9, 0), LocalTime.of(10, 0), 1).build());

        CrmSlotGenerationResultView result = generationAppService.roll(
                CrmSlotRollCmd.builder().operator(OPERATOR).days(3).build());
        assertEquals(3, result.getCreatedCount());
        assertEquals(3L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ?", DEALER));
        assertEquals(0L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ? "
                + "AND test_drive_date = ?", DEALER, today));
        assertEquals(1L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ? "
                + "AND test_drive_date = ?", DEALER, today.plusDays(1)));
        assertEquals(1L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ? "
                + "AND test_drive_date = ?", DEALER, today.plusDays(3)));
        assertEquals(0L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ? "
                + "AND test_drive_date = ?", DEALER, today.plusDays(4)));

        CrmException zeroDays = assertThrows(CrmException.class, () -> generationAppService.roll(
                CrmSlotRollCmd.builder().operator(OPERATOR).days(0).build()));
        assertEquals(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID.getCode(), zeroDays.getErrorCode().getCode());
        CrmException tooManyDays = assertThrows(CrmException.class, () -> generationAppService.roll(
                CrmSlotRollCmd.builder().operator(OPERATOR).days(91).build()));
        assertEquals(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID.getCode(),
                tooManyDays.getErrorCode().getCode());

        CrmSlotGenerationResultView defaultRoll = generationAppService.rollDefault();
        assertEquals(27, defaultRoll.getCreatedCount());
        assertEquals(3, defaultRoll.getKeepCount());
        assertEquals(30L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ? "
                + "AND test_drive_date BETWEEN ? AND ?", DEALER, today.plusDays(1), today.plusDays(30)));
    }

    @Test
    @DisplayName("CR-002 IT-10：迁移唯一键与索引存在，存量默认来源/状态正确")
    void 迁移结构检查() {
        assertEquals(1L, count("SELECT COUNT(DISTINCT INDEX_NAME) FROM information_schema.STATISTICS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'crm_test_drive_slot' "
                + "AND INDEX_NAME = 'uk_slot_unique'"));
        assertEquals(0L, count("SELECT COUNT(DISTINCT INDEX_NAME) FROM information_schema.STATISTICS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'crm_test_drive_slot' "
                + "AND INDEX_NAME = 'uk_slot'"));
        assertEquals(1L, count("SELECT COUNT(DISTINCT INDEX_NAME) FROM information_schema.STATISTICS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'crm_test_drive_slot' "
                + "AND INDEX_NAME = 'idx_slot_template'"));
        assertEquals(1L, count("SELECT COUNT(DISTINCT INDEX_NAME) FROM information_schema.STATISTICS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'crm_test_drive_slot_template' "
                + "AND INDEX_NAME = 'uk_template'"));
        assertEquals(1L, count("SELECT COUNT(DISTINCT INDEX_NAME) FROM information_schema.STATISTICS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'crm_test_drive_slot_rule' "
                + "AND INDEX_NAME = 'uk_rule'"));
    }

    @Test
    @DisplayName("CR-002 IT-11：单门店事务失败独立回滚并累计 failedCount，其它门店仍成功")
    void 单门店失败独立回滚() {
        String failDealer = "D_SLOT_FAIL";
        lenient().when(dealershipClient.getByCode(failDealer)).thenReturn(DealershipExService.builder()
                .code(failDealer).name("故障门店").address("故障地址").build());
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(50);
        CrmSlotTemplateView okTemplate = templateAppService.createTemplate(
                templateCmd(DEALER, 0, "正常门店模板").build());
        templateAppService.createRule(okTemplate.getId(), ruleCmd("S1",
                LocalTime.of(9, 0), LocalTime.of(10, 0), 2).build());
        CrmSlotTemplateView failTemplate = templateAppService.createTemplate(
                templateCmd(failDealer, 0, "故障门店模板").build());
        templateAppService.createRule(failTemplate.getId(), ruleCmd("S1",
                LocalTime.of(9, 0), LocalTime.of(10, 0), 2).build());
        jdbcTemplate.execute("DROP TRIGGER IF EXISTS trg_crm_slot_fail_it");
        jdbcTemplate.execute("CREATE TRIGGER trg_crm_slot_fail_it BEFORE INSERT ON crm_test_drive_slot "
                + "FOR EACH ROW BEGIN IF NEW.dealership_code = '" + failDealer
                + "' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'forced slot failure'; END IF; END");
        try {
            CrmSlotGenerationResultView result = generationAppService.generate(
                    CrmSlotBatchCmd.builder().operator(OPERATOR).allDealerships(false)
                            .dealershipCodes(List.of(DEALER, failDealer))
                            .startDate(date).endDate(date).build());
            assertEquals(1, result.getFailedCount());
            assertEquals(1, result.getCreatedCount());
            assertEquals(0, result.getKeepCount());
            assertEquals(1, result.getItems().size());
            assertEquals(DEALER, result.getItems().get(0).getDealershipCode());
            assertEquals("CREATE", result.getItems().get(0).getAction());
            assertEquals(1L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ?", DEALER));
            assertEquals(0L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ?",
                    failDealer));

            CrmSlotGenerationResultView rollResult = generationAppService.roll(
                    CrmSlotRollCmd.builder().operator(OPERATOR).days(1).build());
            assertEquals(1, rollResult.getFailedCount());
            assertEquals(1, rollResult.getCreatedCount());
            assertEquals(1, rollResult.getItems().size());
            assertEquals(DEALER, rollResult.getItems().get(0).getDealershipCode());
            assertEquals(2L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ?", DEALER));
            assertEquals(0L, count("SELECT COUNT(*) FROM crm_test_drive_slot WHERE dealership_code = ?",
                    failDealer));
        } finally {
            jdbcTemplate.execute("DROP TRIGGER IF EXISTS trg_crm_slot_fail_it");
        }
    }

    @Test
    @DisplayName("CR-002 IT-12：删除模板/规则校验操作人 103000")
    void 删除操作人校验() {
        CrmSlotTemplateView template = templateAppService.createTemplate(
                templateCmd(DEALER, 0, "删除操作人模板").build());
        CrmSlotRuleView rule = templateAppService.createRule(template.getId(), ruleCmd("S1",
                LocalTime.of(9, 0), LocalTime.of(10, 0), 1).build());
        CrmException deleteRuleNoOperator = assertThrows(CrmException.class,
                () -> templateAppService.deleteRule(rule.getId(), null));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(),
                deleteRuleNoOperator.getErrorCode().getCode());
        CrmException deleteTemplateNoOperator = assertThrows(CrmException.class,
                () -> templateAppService.deleteTemplate(template.getId(), " "));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(),
                deleteTemplateNoOperator.getErrorCode().getCode());
        assertEquals(1L, count("SELECT COUNT(*) FROM crm_test_drive_slot_template WHERE id = ?",
                template.getId()));
        assertEquals(1L, count("SELECT COUNT(*) FROM crm_test_drive_slot_rule WHERE id = ?", rule.getId()));
    }

    private CrmSlotGenerationResultView concurrentGenerate(CrmSlotBatchCmd cmd, CountDownLatch ready,
                                                            CountDownLatch start) throws Exception {
        ready.countDown();
        start.await(5, TimeUnit.SECONDS);
        return generationAppService.generate(cmd);
    }

    private CrmSlotTemplateCmd.CrmSlotTemplateCmdBuilder templateCmd(String dealer, int weekday, String name) {
        return CrmSlotTemplateCmd.builder().operator(OPERATOR).dealershipCode(dealer)
                .weekday(weekday).templateName(name);
    }

    private CrmSlotRuleCmd.CrmSlotRuleCmdBuilder ruleCmd(String slotCode, LocalTime start, LocalTime end,
                                                         int quota) {
        return CrmSlotRuleCmd.builder().operator(OPERATOR).slotCode(slotCode)
                .startTime(start).endTime(end).quota(quota);
    }

    private CrmSlotBatchCmd batchCmd(String dealer, LocalDate start, LocalDate end) {
        return CrmSlotBatchCmd.builder().operator(OPERATOR).allDealerships(false)
                .dealershipCodes(List.of(dealer)).startDate(start).endDate(end).build();
    }

    private CrmSlotOverrideCmd.CrmSlotOverrideCmdBuilder overrideCmd(String slotCode, String action) {
        return CrmSlotOverrideCmd.builder().operator(OPERATOR).dealershipCode(DEALER)
                .testDriveDate(LocalDate.now(ZoneOffset.UTC).plusDays(40)).slotCode(slotCode).action(action);
    }

    private CrmTestDriveCreateCmd.CrmTestDriveCreateCmdBuilder createCmd(String userId, LocalDate date,
                                                                         String slotCode) {
        return CrmTestDriveCreateCmd.builder()
                .userId(userId).userName("用户" + userId).phone("13800000000")
                .seriesCode(SERIES).dealershipCode(DEALER).testDriveDate(date).slotCode(slotCode)
                .remark("IT").hasLicense(true);
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    @SpringBootConfiguration
    @ImportAutoConfiguration({
            DataSourceAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class,
            JdbcTemplateAutoConfiguration.class,
            TransactionAutoConfiguration.class,
            MybatisPlusAutoConfiguration.class,
            MybatisPlusLanguageDriverAutoConfiguration.class,
            FlywayAutoConfiguration.class
    })
    @ComponentScan(basePackages = "net.hwyz.iov.cloud.mkt.crm.service",
            excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                    classes = net.hwyz.iov.cloud.mkt.crm.service.CrmApplication.class))
    @Import({MyBatisPlusConfig.class, MyBatisMetaObjectHandler.class})
    @MapperScan("net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.mapper")
    static class TestApplication {
    }
}
