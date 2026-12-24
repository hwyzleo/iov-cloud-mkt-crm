package net.hwyz.iov.cloud.mkt.crm.service.common.enums;

/**
 * 试驾预约单状态。
 * <p>
 * MKT-CRM-DSN-CR-001 §4：待确认 → 已确认 / 已取消；已确认 → 已完成 / 爽约 / 已取消；
 * 已完成 / 爽约 / 已取消为终态。
 *
 * @author hwyz_leo
 */
public enum TestDriveAppointmentStatus {

    /**
     * 待确认
     */
    PENDING_CONFIRM,

    /**
     * 已确认
     */
    CONFIRMED,

    /**
     * 已完成
     */
    COMPLETED,

    /**
     * 爽约
     */
    NO_SHOW,

    /**
     * 已取消
     */
    CANCELLED;

    /**
     * 是否为终态（不可再流转）
     *
     * @return 是否终态
     */
    public boolean terminal() {
        return this == COMPLETED || this == NO_SHOW || this == CANCELLED;
    }

    /**
     * 是否为进行中状态（占用时段配额，用于重复预约校验）
     *
     * @return 是否进行中
     */
    public boolean active() {
        return this == PENDING_CONFIRM || this == CONFIRMED;
    }
}
