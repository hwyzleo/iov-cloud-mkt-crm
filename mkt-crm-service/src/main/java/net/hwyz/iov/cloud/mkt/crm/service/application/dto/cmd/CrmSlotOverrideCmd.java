package net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 试驾时段例外覆盖命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmSlotOverrideCmd {

    private String operator;

    private String dealershipCode;

    private LocalDate testDriveDate;

    private String slotCode;

    private String action;

    private LocalTime startTime;

    private LocalTime endTime;

    private Integer quota;

    private String remark;
}
