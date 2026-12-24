package net.hwyz.iov.cloud.mkt.crm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveVehicleStatus;

/**
 * 试驾车资源查询条件（物理分页）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveVehicleQuery {

    private String dealershipCode;

    private String seriesCode;

    private TestDriveVehicleStatus status;

    private int page;

    private int size;
}
