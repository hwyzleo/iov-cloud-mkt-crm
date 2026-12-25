package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

/**
 * 预约试驾配置。
 *
 * @author hwyz_leo
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "crm")
public class CrmProperties {

    /**
     * 默认页大小
     */
    private int pageSizeDefault = 10;

    /**
     * 最大页大小
     */
    private int pageSizeMax = 50;

    /**
     * 通知配置
     */
    private Notification notification = new Notification();

    /**
     * 试驾前提醒配置
     */
    private Reminder reminder = new Reminder();

    /**
     * 试驾时段自动生成配置
     */
    private SlotGeneration slotGeneration = new SlotGeneration();

    /**
     * 通知配置项
     */
    @Data
    public static class Notification {

        /**
         * 通知实现模式：umr（EDD-UMR 消息中心，默认）/ mock（本地日志）
         */
        private String mode = "umr";

        /**
         * 消息中心分类代码
         */
        private String categoryCode = "TEST_DRIVE";

        /**
         * 是否同时触发 APP 推送
         */
        private boolean pushEnabled = true;

        /**
         * 推送模板代码（type=MP）
         */
        private String pushTemplateCode = "MESSAGE_CENTER_NOTIFY";
    }

    /**
     * 试驾前提醒配置项
     */
    @Data
    public static class Reminder {

        /**
         * 是否启用定时提醒
         */
        private boolean enabled = true;

        /**
         * 扫描周期（毫秒）
         */
        private long scanIntervalMs = 60000L;

        /**
         * 提前提醒窗口（分钟，默认 24 小时）
         */
        private long leadMinutes = 1440L;
    }

    /**
     * 试驾时段自动生成配置项
     */
    @Data
    public static class SlotGeneration {

        /**
         * 是否启用时段自动生成（含每日滚动定时任务）
         */
        private boolean enabled = true;

        /**
         * 每日滚动生成 cron（默认 UTC 00:30 = 北京时间 08:30）
         */
        private String cron = "0 30 0 * * ?";

        /**
         * 滚动生成未来天数（窗口 [today+1, today+N]，不含今日）
         */
        private int rollingDays = 30;

        /**
         * 单次批量/滚动生成允许的最大日期范围天数
         */
        private int maxRangeDays = 90;

        /**
         * 预览/生成响应中明细最大返回条数
         */
        private int previewDetailLimit = 500;

        /**
         * 单次批量生成允许的最大门店数
         */
        private int maxDealerships = 200;
    }

    @PostConstruct
    public void clamp() {
        if (pageSizeDefault <= 0) {
            pageSizeDefault = 10;
        }
        if (pageSizeMax <= 0) {
            pageSizeMax = 50;
        }
        if (pageSizeDefault > pageSizeMax) {
            pageSizeDefault = pageSizeMax;
        }
        if (reminder.getScanIntervalMs() <= 0) {
            reminder.setScanIntervalMs(60000L);
        }
        if (reminder.getLeadMinutes() <= 0) {
            reminder.setLeadMinutes(1440L);
        }
        if (reminder.getLeadMinutes() > 7L * 24 * 60) {
            reminder.setLeadMinutes(7L * 24 * 60);
        }
        if (slotGeneration == null) {
            slotGeneration = new SlotGeneration();
        }
        if (slotGeneration.getCron() == null || slotGeneration.getCron().trim().isEmpty()) {
            slotGeneration.setCron("0 30 0 * * ?");
        }
        if (slotGeneration.getRollingDays() <= 0) {
            slotGeneration.setRollingDays(30);
        }
        if (slotGeneration.getMaxRangeDays() <= 0) {
            slotGeneration.setMaxRangeDays(90);
        }
        if (slotGeneration.getRollingDays() > slotGeneration.getMaxRangeDays()) {
            slotGeneration.setRollingDays(slotGeneration.getMaxRangeDays());
        }
        if (slotGeneration.getPreviewDetailLimit() <= 0) {
            slotGeneration.setPreviewDetailLimit(500);
        }
        if (slotGeneration.getMaxDealerships() <= 0) {
            slotGeneration.setMaxDealerships(200);
        }
    }
}
