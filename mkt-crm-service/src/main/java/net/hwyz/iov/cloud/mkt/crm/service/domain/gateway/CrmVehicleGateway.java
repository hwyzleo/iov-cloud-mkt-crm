package net.hwyz.iov.cloud.mkt.crm.service.domain.gateway;

/**
 * 车辆主数据只读网关（EDD-VMD）。
 * <p>
 * 仅试驾车资源绑定 VIN 时校验 VIN 是否存在。
 *
 * @author hwyz_leo
 */
public interface CrmVehicleGateway {

    /**
     * 校验 VIN 是否存在
     *
     * @param vin 车架号
     * @return 存在返回 true（不存在返回 false）
     */
    boolean existsVin(String vin);
}
