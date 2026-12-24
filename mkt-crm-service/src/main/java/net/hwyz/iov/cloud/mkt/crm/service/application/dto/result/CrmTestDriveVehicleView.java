package net.hwyz.iov.cloud.mkt.crm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 试驾车资源视图。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveVehicleView {

    private Long id;

    private String dealershipCode;

    private String seriesCode;

    private String vin;

    private String status;

    private Instant createdAt;

    private Instant updatedAt;
}
