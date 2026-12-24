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

    private String dealershipCode;

    private LocalDate testDriveDate;

    private String slotCode;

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
