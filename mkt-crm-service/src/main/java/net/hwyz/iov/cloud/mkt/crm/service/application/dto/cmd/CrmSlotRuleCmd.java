package net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 试驾时段规则配置命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmSlotRuleCmd {

    private Long id;

    private String operator;

    private String slotCode;

    private LocalTime startTime;

    private LocalTime endTime;

    private Integer quota;

    private LocalDate effectiveStartDate;

    private LocalDate effectiveEndDate;

    private String status;
}
