package net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 改期命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveRescheduleCmd {

    private String userId;

    private String appointmentNo;

    private LocalDate testDriveDate;

    private String slotCode;

    private String remark;
}
