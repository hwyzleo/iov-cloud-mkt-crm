package net.hwyz.iov.cloud.mkt.crm.service.adapter.task.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationResultView;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveSlotGenerationAppService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 试驾时段自动滚动生成定时任务（MKT-CRM-DSN-CR-002 / US-008）。
 * <p>
 * 每日 UTC 00:30（北京时间 08:30）滚动生成窗口 [today+1, today+N] 的时段配额；
 * 与试驾前提醒任务通过调度线程池（spring.task.scheduling.pool.size >= 2）隔离执行。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "crm.slot-generation.enabled", matchIfMissing = true)
public class CrmTestDriveSlotRollingScheduler {

    private final CrmTestDriveSlotGenerationAppService generationAppService;

    /**
     * 定时滚动生成（单次失败不中断后续调度）
     */
    @Scheduled(cron = "${crm.slot-generation.cron:0 30 0 * * ?}", zone = "UTC")
    public void roll() {
        try {
            CrmSlotGenerationResultView result = generationAppService.rollDefault();
            log.info("试驾时段滚动生成完成: created={}, raised={}, keep={}, skipManual={}, noTemplate={}",
                    result.getCreatedCount(), result.getRaisedQuotaCount(), result.getKeepCount(),
                    result.getSkipManualCount(), result.getNoTemplateCount());
        } catch (Exception exception) {
            log.error("试驾时段滚动生成异常", exception);
        }
    }
}
