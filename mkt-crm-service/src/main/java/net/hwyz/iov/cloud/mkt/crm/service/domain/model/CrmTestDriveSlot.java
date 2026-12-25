package net.hwyz.iov.cloud.mkt.crm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotSource;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 试驾时段配额。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveSlot {

    private Long id;

    private String dealershipCode;

    private LocalDate testDriveDate;

    private String slotCode;

    private LocalTime startTime;

    private LocalTime endTime;

    /**
     * 配额上限
     */
    private Integer quota;

    /**
     * 已预约数量
     */
    private Integer bookedCount;

    /**
     * 乐观锁版本号
     */
    private Integer version;

    /**
     * 来源：MANUAL 手工/例外，TEMPLATE 模板生成
     */
    private TestDriveSlotSource source;

    /**
     * 状态：ENABLED 启用，CLOSED 关闭
     */
    private TestDriveSlotStatus status;

    /**
     * 来源模板主键（模板生成时记录）
     */
    private Long templateId;

    /**
     * 来源规则主键（模板生成时记录）
     */
    private Long ruleId;

    private Instant createdAt;

    private Instant updatedAt;

    /**
     * 剩余可预约数量
     *
     * @return 剩余数量（不小于 0）
     */
    public int remaining() {
        int q = quota == null ? 0 : quota;
        int b = bookedCount == null ? 0 : bookedCount;
        return Math.max(0, q - b);
    }

    /**
     * 时段开始时间（日期 + 时间）
     *
     * @return 开始时刻
     */
    public java.time.LocalDateTime startDateTime() {
        return testDriveDate.atTime(startTime);
    }

    /**
     * 是否启用状态
     *
     * @return 是否启用
     */
    public boolean enabled() {
        return status == TestDriveSlotStatus.ENABLED;
    }

    /**
     * 是否手工来源（受保护不被自动生成覆盖）
     *
     * @return 是否手工来源
     */
    public boolean manualSource() {
        return source == TestDriveSlotSource.MANUAL;
    }
}
