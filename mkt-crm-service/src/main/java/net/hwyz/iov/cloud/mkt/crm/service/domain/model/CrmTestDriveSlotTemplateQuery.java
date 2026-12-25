package net.hwyz.iov.cloud.mkt.crm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotTemplateStatus;

/**
 * 试驾时段模板查询条件（物理分页）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveSlotTemplateQuery {

    private String dealershipCode;

    private Integer weekday;

    private TestDriveSlotTemplateStatus status;

    private int page;

    private int size;
}
