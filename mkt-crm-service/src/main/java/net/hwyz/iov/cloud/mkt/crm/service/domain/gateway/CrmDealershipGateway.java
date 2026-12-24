package net.hwyz.iov.cloud.mkt.crm.service.domain.gateway;

import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmDealershipRef;

import java.util.List;
import java.util.Optional;

/**
 * 门店主数据只读网关（EDD-ORG）。
 *
 * @author hwyz_leo
 */
public interface CrmDealershipGateway {

    /**
     * 按门店 code 查询主数据
     *
     * @param dealershipCode 门店 code
     * @return 门店（不存在返回空）
     */
    Optional<CrmDealershipRef> findDealership(String dealershipCode);

    /**
     * 查询门店列表（透传服务类型等筛选）
     *
     * @param serviceType  服务类型（D 交付 / S 销售 / A 售后）
     * @param provinceCode 省 code（可空）
     * @param cityCode     市 code（可空）
     * @return 门店列表
     */
    List<CrmDealershipRef> listDealerships(String serviceType, String provinceCode, String cityCode);
}
