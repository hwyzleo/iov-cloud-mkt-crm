package net.hwyz.iov.cloud.mkt.crm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车系主数据视图。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmVehicleSeriesView {

    private String code;

    private String name;
}
