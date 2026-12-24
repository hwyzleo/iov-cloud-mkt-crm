package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.org.api.enums.DealershipServiceType;
import net.hwyz.iov.cloud.edd.org.api.vo.Dealership;
import net.hwyz.iov.cloud.edd.org.api.vo.DealershipExService;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmDealershipGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmDealershipRef;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 门店主数据网关实现（EDD-ORG Feign 只读）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CrmOrgDealershipGatewayImpl implements CrmDealershipGateway {

    private final CrmOrgDealershipClient dealershipClient;

    @Override
    public Optional<CrmDealershipRef> findDealership(String dealershipCode) {
        if (!StringUtils.hasText(dealershipCode)) {
            return Optional.empty();
        }
        String code = dealershipCode.trim();
        try {
            DealershipExService response = dealershipClient.getByCode(code);
            if (response == null || !StringUtils.hasText(response.getCode())) {
                return Optional.empty();
            }
            return Optional.of(CrmDealershipRef.builder()
                    .code(response.getCode())
                    .name(response.getName())
                    .address(response.getAddress())
                    .build());
        } catch (FeignException.NotFound exception) {
            return Optional.empty();
        } catch (RuntimeException exception) {
            log.error("门店主数据服务不可用: dealershipCode={}, cause={}", code, exception.getMessage());
            throw new CrmException(CrmErrorCode.CRM_TEMPORARILY_UNAVAILABLE,
                    "门店主数据服务暂不可用，请稍后重试");
        }
    }

    @Override
    public List<CrmDealershipRef> listDealerships(String serviceType, String provinceCode, String cityCode) {
        try {
            DealershipServiceType type = DealershipServiceType.valueOf(serviceType);
            List<Dealership> rows = dealershipClient.getDealershipList(type, provinceCode, cityCode,
                    null, null, null);
            if (rows == null) {
                log.error("门店主数据列表返回空（服务不可用）: serviceType={}", serviceType);
                throw new CrmException(CrmErrorCode.CRM_TEMPORARILY_UNAVAILABLE,
                        "门店主数据服务暂不可用，请稍后重试");
            }
            List<CrmDealershipRef> list = new ArrayList<>();
            for (Dealership row : rows) {
                if (row != null && StringUtils.hasText(row.getCode())) {
                    list.add(CrmDealershipRef.builder()
                            .code(row.getCode())
                            .name(row.getName())
                            .address(row.getAddress())
                            .build());
                }
            }
            return list;
        } catch (CrmException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            log.error("门店主数据列表调用失败: serviceType={}, cause={}", serviceType, exception.getMessage());
            throw new CrmException(CrmErrorCode.CRM_TEMPORARILY_UNAVAILABLE,
                    "门店主数据服务暂不可用，请稍后重试");
        }
    }
}
