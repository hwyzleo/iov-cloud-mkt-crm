package net.hwyz.iov.cloud.mkt.crm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveAppointmentStatus;

import java.time.LocalDate;

/**
 * 预约单查询条件（物理分页）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveAppointmentQuery {

    private String userId;

    private TestDriveAppointmentStatus status;

    private String dealershipCode;

    private LocalDate testDriveDate;

    private int page;

    private int size;
}
