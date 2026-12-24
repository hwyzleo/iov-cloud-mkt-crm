package net.hwyz.iov.cloud.mkt.crm.service.domain.gateway;

import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmVehicleSeriesRef;

import java.util.List;
import java.util.Optional;

/**
 * 车系主数据只读网关（EDD-MDM）。
 *
 * @author hwyz_leo
 */
public interface CrmVehicleSeriesGateway {

    /**
     * 按车系 code 查询主数据
     *
     * @param seriesCode 车系 code
     * @return 车系（不存在返回空）
     */
    Optional<CrmVehicleSeriesRef> findSeries(String seriesCode);

    /**
     * 查询车系列表（仅有效车系）
     *
     * @param brandCode 品牌 code（可空）
     * @return 车系列表
     */
    List<CrmVehicleSeriesRef> listSeries(String brandCode);
}
