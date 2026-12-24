package net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 创建试驾预约命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveCreateCmd {

    private String userId;

    private String userName;

    private String phone;

    private String seriesCode;

    private String dealershipCode;

    private LocalDate testDriveDate;

    private String slotCode;

    private String remark;

    private Boolean hasLicense;
}
