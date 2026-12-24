package net.hwyz.iov.cloud.mkt.crm.service.adapter.task.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveReminderAppService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 试驾前提醒定时任务（US-006）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "crm.reminder.enabled", havingValue = "true", matchIfMissing = true)
public class CrmTestDriveReminderScheduler {

    private final CrmTestDriveReminderAppService reminderAppService;

    /**
     * 定时扫描到期提醒（单次失败不中断后续调度）
     */
    @Scheduled(fixedDelayString = "${crm.reminder.scan-interval-ms:60000}")
    public void remind() {
        try {
            int sent = reminderAppService.sendDueReminders();
            if (sent > 0) {
                log.info("试驾前提醒扫描完成: sent={}", sent);
            }
        } catch (Exception exception) {
            log.error("试驾前提醒扫描异常", exception);
        }
    }
}
