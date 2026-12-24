package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request;

import lombok.Data;

/**
 * 试驾车资源配置请求。
 *
 * @author hwyz_leo
 */
@Data
public class CrmTestDriveVehicleRequest {

    private String dealershipCode;

    private String seriesCode;

    private String vin;

    private String status;
}
