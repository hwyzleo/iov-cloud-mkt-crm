package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external;

import net.hwyz.iov.cloud.edd.mdm.api.vo.response.CarLinePageResponse;
import net.hwyz.iov.cloud.edd.mdm.api.vo.response.CarLineResponse;
import net.hwyz.iov.cloud.framework.common.constant.ServiceNameConstants;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * EDD-MDM 车系主数据只读客户端（本地 thin client，保留 404/503 原始语义）。
 * <p>
 * 不复用 edd-mdm-api 的 {@code CarLineService}：其 FallbackFactory 把「车系不存在」与
 * 「主数据服务不可用」都折叠为 null，调用方无法区分 404 与 503。
 *
 * @author hwyz_leo
 */
@FeignClient(name = ServiceNameConstants.EDD_MDM, contextId = "crmMdmCarLineClient",
        path = "/api/service/carLine/v1")
public interface CrmMdmCarLineClient {

    /**
     * 按车系 code 查询车系主数据
     *
     * @param code 车系 code
     * @return 车系
     */
    @GetMapping("/{code}")
    CarLineResponse getByCode(@PathVariable("code") String code);

    /**
     * 车系全量快照（分页）
     *
     * @param page            页码（从 1 开始）
     * @param size            每页大小
     * @param brandCode       品牌 code（可空）
     * @param includeInactive 是否包含失效记录
     * @return 车系分页
     */
    @GetMapping("/listAll")
    CarLinePageResponse listAll(@RequestParam("page") Integer page,
                                @RequestParam("size") Integer size,
                                @RequestParam(value = "brandCode", required = false) String brandCode,
                                @RequestParam(value = "includeInactive", required = false) Boolean includeInactive);
}
