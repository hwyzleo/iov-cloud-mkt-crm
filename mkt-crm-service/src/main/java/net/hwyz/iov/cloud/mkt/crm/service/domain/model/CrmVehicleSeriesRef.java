package net.hwyz.iov.cloud.mkt.crm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车系主数据只读引用（EDD-MDM）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmVehicleSeriesRef {

    private String code;

    private String name;
}
