package net.hwyz.iov.cloud.mkt.crm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotRuleStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 试驾时段规则（模板下的时段配额定义）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveSlotRule {

    private Long id;

    private Long templateId;

    private String slotCode;

    private LocalTime startTime;

    private LocalTime endTime;

    private Integer quota;

    private LocalDate effectiveStartDate;

    private LocalDate effectiveEndDate;

    private TestDriveSlotRuleStatus status;

    private Instant createdAt;

    private Instant updatedAt;
}
