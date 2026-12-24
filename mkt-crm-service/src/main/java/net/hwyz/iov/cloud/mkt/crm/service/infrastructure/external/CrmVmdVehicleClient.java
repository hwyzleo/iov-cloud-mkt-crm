package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external;

import net.hwyz.iov.cloud.edd.vmd.api.vo.response.VehicleExResponse;
import net.hwyz.iov.cloud.framework.common.constant.ServiceNameConstants;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * EDD-VMD 车辆主数据只读客户端（本地 thin client，保留 404/503 原始语义）。
 *
 * @author hwyz_leo
 */
@FeignClient(name = ServiceNameConstants.EDD_VMD, contextId = "crmVmdVehicleClient",
        path = "/api/service/vehicle/v1")
public interface CrmVmdVehicleClient {

    /**
     * 按 VIN 查询车辆
     *
     * @param vin 车架号
     * @return 车辆
     */
    @GetMapping("/{vin}")
    VehicleExResponse getByVin(@PathVariable("vin") String vin);
}
