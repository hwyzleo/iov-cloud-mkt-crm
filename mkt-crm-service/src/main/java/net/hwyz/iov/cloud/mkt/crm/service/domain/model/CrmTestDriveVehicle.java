package net.hwyz.iov.cloud.mkt.crm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveVehicleStatus;

import java.time.Instant;

/**
 * 试驾车资源（门店 × 车型，可选绑定 VIN）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveVehicle {

    private Long id;

    private String dealershipCode;

    private String seriesCode;

    /**
     * 试驾车 VIN（可选；空串表示未绑定）
     */
    private String vin;

    private TestDriveVehicleStatus status;

    private Instant createdAt;

    private Instant updatedAt;

    /**
     * 是否启用
     *
     * @return 是否启用
     */
    public boolean enabled() {
        return status == TestDriveVehicleStatus.ENABLED;
    }
}
