package net.hwyz.iov.cloud.mkt.crm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotTemplateStatus;

import java.time.Instant;

/**
 * 试驾时段排班模板（门店级星期模板）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveSlotTemplate {

    private Long id;

    private String dealershipCode;

    /**
     * 星期：0=每天，1..7=周一..周日
     */
    private Integer weekday;

    private String templateName;

    private TestDriveSlotTemplateStatus status;

    private String remark;

    private Instant createdAt;

    private Instant updatedAt;
}
