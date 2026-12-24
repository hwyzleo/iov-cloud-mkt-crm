package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external;

import net.hwyz.iov.cloud.edd.org.api.enums.DealershipServiceType;
import net.hwyz.iov.cloud.edd.org.api.vo.Dealership;
import net.hwyz.iov.cloud.edd.org.api.vo.DealershipExService;
import net.hwyz.iov.cloud.framework.common.constant.ServiceNameConstants;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * EDD-ORG 门店主数据只读客户端（本地 thin client，保留 404/503 原始语义）。
 *
 * @author hwyz_leo
 */
@FeignClient(name = ServiceNameConstants.EDD_ORG, contextId = "crmOrgDealershipClient",
        path = "/service/dealership")
public interface CrmOrgDealershipClient {

    /**
     * 按门店 code 查询门店
     *
     * @param dealershipCode 门店 code
     * @return 门店
     */
    @GetMapping("/{dealershipCode}")
    DealershipExService getByCode(@PathVariable("dealershipCode") String dealershipCode);

    /**
     * 门店列表查询
     *
     * @param serviceType  服务类型
     * @param provinceCode 省 code
     * @param cityCode     市 code
     * @param countyCode   区县 code
     * @param requestLon   请求经度
     * @param requestLat   请求纬度
     * @return 门店列表
     */
    @GetMapping("/list")
    List<Dealership> getDealershipList(@RequestParam("serviceType") DealershipServiceType serviceType,
                                       @RequestParam(value = "provinceCode", required = false) String provinceCode,
                                       @RequestParam(value = "cityCode", required = false) String cityCode,
                                       @RequestParam(value = "countyCode", required = false) String countyCode,
                                       @RequestParam(value = "requestLon", required = false) String requestLon,
                                       @RequestParam(value = "requestLat", required = false) String requestLat);
}
