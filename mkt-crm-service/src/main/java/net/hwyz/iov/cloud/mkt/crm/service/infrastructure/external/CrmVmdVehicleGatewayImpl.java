package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.vmd.api.vo.response.VehicleExResponse;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmVehicleGateway;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 车辆主数据网关实现（EDD-VMD Feign 只读）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CrmVmdVehicleGatewayImpl implements CrmVehicleGateway {

    private final CrmVmdVehicleClient vehicleClient;

    @Override
    public boolean existsVin(String vin) {
        if (!StringUtils.hasText(vin)) {
            return false;
        }
        String normalized = vin.trim();
        try {
            VehicleExResponse response = vehicleClient.getByVin(normalized);
            return response != null && StringUtils.hasText(response.getVin());
        } catch (FeignException.NotFound exception) {
            return false;
        } catch (RuntimeException exception) {
            log.error("车辆主数据服务不可用: vin={}, cause={}", normalized, exception.getMessage());
            throw new CrmException(CrmErrorCode.CRM_TEMPORARILY_UNAVAILABLE,
                    "车辆主数据服务暂不可用，请稍后重试");
        }
    }
}
