package net.hwyz.iov.cloud.mkt.crm.service.adapter.task.scheduler;

import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationResultView;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveSlotGenerationAppService;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.config.CrmProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 试驾时段滚动生成定时任务单元测试（MKT-CRM-DSN-CR-002）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("试驾时段滚动生成 - 定时任务")
class CrmTestDriveSlotRollingSchedulerTest {

    @Mock
    private CrmTestDriveSlotGenerationAppService generationAppService;

    @Test
    @DisplayName("cron 显式 UTC 时区；条件开关 matchIfMissing=true")
    void 定时注解契约() throws Exception {
        ConditionalOnProperty conditional = CrmTestDriveSlotRollingScheduler.class
                .getAnnotation(ConditionalOnProperty.class);
        assertNotNull(conditional);
        assertEquals("crm.slot-generation.enabled", conditional.name()[0]);
        assertTrue(conditional.matchIfMissing());

        Method roll = CrmTestDriveSlotRollingScheduler.class.getMethod("roll");
        Scheduled scheduled = roll.getAnnotation(Scheduled.class);
        assertNotNull(scheduled);
        assertEquals("${crm.slot-generation.cron:0 30 0 * * ?}", scheduled.cron());
        assertEquals("UTC", scheduled.zone());
    }

    @Test
    @DisplayName("执行滚动生成并调用默认窗口服务；异常不向外抛出")
    void 执行滚动生成() {
        CrmTestDriveSlotRollingScheduler scheduler = new CrmTestDriveSlotRollingScheduler(generationAppService);
        when(generationAppService.rollDefault()).thenReturn(CrmSlotGenerationResultView.builder()
                .createdCount(1).raisedQuotaCount(0).keepCount(0).skipManualCount(0)
                .noTemplateCount(0).failedCount(0).items(java.util.List.of()).truncated(false).build());
        scheduler.roll();
        verify(generationAppService).rollDefault();

        when(generationAppService.rollDefault()).thenThrow(new RuntimeException("db down"));
        scheduler.roll();
    }

    @Test
    @DisplayName("配置：默认值与 YAML 调度线程池隔离配置")
    void 配置与调度线程隔离() throws Exception {
        CrmProperties properties = new CrmProperties();
        assertEquals(30, properties.getSlotGeneration().getRollingDays());
        assertEquals(90, properties.getSlotGeneration().getMaxRangeDays());
        assertEquals(500, properties.getSlotGeneration().getPreviewDetailLimit());
        assertEquals(200, properties.getSlotGeneration().getMaxDealerships());
        assertEquals("0 30 0 * * ?", properties.getSlotGeneration().getCron());
        assertTrue(properties.getSlotGeneration().isEnabled());

        Path mainYaml = Path.of("src/main/resources/application.yml");
        if (!Files.exists(mainYaml)) {
            mainYaml = Path.of("mkt-crm-service/src/main/resources/application.yml");
        }
        assertTrue(Files.exists(mainYaml));
        {
            String yaml = Files.readString(mainYaml, StandardCharsets.UTF_8);
            assertTrue(yaml.contains("size: ${CRM_SCHEDULING_POOL_SIZE:2}"));
            assertTrue(yaml.contains("slot-generation:"));
            assertTrue(yaml.contains("rolling-days: ${CRM_SLOT_GENERATION_ROLLING_DAYS:30}"));
            assertTrue(yaml.contains("max-range-days: ${CRM_SLOT_GENERATION_MAX_RANGE_DAYS:90}"));
            assertTrue(yaml.contains("max-dealerships: ${CRM_SLOT_GENERATION_MAX_DEALERSHIPS:200}"));
            assertTrue(yaml.contains("preview-detail-limit: ${CRM_SLOT_GENERATION_PREVIEW_DETAIL_LIMIT:500}"));
            assertTrue(yaml.contains("enabled: ${CRM_SLOT_GENERATION_ENABLED:true}"));
            assertTrue(yaml.contains("cron: '${CRM_SLOT_GENERATION_CRON:0 30 0 * * ?}'"));
        }
    }
}
