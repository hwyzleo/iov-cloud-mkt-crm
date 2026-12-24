package net.hwyz.iov.cloud.mkt.crm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

/**
 * 试驾预约单视图。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveAppointmentView {

    private String appointmentNo;

    private String userId;

    private String userName;

    private String phone;

    private String seriesCode;

    /**
     * 车系名称（主数据回显，主数据不可用时回车系编码）
     */
    private String seriesName;

    private String dealershipCode;

    /**
     * 门店名称（主数据回显，主数据不可用时回退门店编码）
     */
    private String dealershipName;

    private LocalDate testDriveDate;

    private String slotCode;

    /**
     * 时段展示（如 09:00-10:00，时段缺失时回退时段编码）
     */
    private String slotTime;

    private String status;

    private String salesStaffId;

    private String remark;

    private Boolean hasLicense;

    private String originAppointmentNo;

    private String cancelReason;

    private Boolean reminderSent;

    private Instant createdAt;

    private Instant updatedAt;
}
