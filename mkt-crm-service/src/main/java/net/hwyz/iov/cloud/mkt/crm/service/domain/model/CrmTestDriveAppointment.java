package net.hwyz.iov.cloud.mkt.crm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveAppointmentStatus;

import java.time.Instant;
import java.time.LocalDate;

/**
 * 试驾预约单。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveAppointment {

    private Long id;

    /**
     * 预约单号（业务标识，唯一）
     */
    private String appointmentNo;

    private String userId;

    private String userName;

    private String phone;

    private String seriesCode;

    private String dealershipCode;

    private LocalDate testDriveDate;

    private String slotCode;

    private TestDriveAppointmentStatus status;

    /**
     * 销售顾问标识（确认时分配）
     */
    private String salesStaffId;

    private String remark;

    private Boolean hasLicense;

    /**
     * 改期原预约单号
     */
    private String originAppointmentNo;

    private String cancelReason;

    /**
     * 试驾前提醒发送标记
     */
    private Boolean reminderSent;

    /**
     * 乐观锁版本号
     */
    private Integer version;

    private Instant createdAt;

    private Instant updatedAt;
}
