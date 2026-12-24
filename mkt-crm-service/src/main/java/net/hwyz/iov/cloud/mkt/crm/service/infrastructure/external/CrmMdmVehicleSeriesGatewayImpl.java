package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.api.vo.response.CarLinePageResponse;
import net.hwyz.iov.cloud.edd.mdm.api.vo.response.CarLineResponse;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmVehicleSeriesGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmVehicleSeriesRef;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 车系主数据网关实现（EDD-MDM Feign 只读）。
 * <p>
 * 主数据不可用时拒绝而非返回部分数据（103013）；车系确实不存在时返回空。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CrmMdmVehicleSeriesGatewayImpl implements CrmVehicleSeriesGateway {

    private static final String NOT_FOUND_MARK = "车系不存在";

    private final CrmMdmCarLineClient carLineClient;

    @Override
    public Optional<CrmVehicleSeriesRef> findSeries(String seriesCode) {
        if (!StringUtils.hasText(seriesCode)) {
            return Optional.empty();
        }
        String code = seriesCode.trim();
        try {
            CarLineResponse response = carLineClient.getByCode(code);
            if (response == null || !StringUtils.hasText(response.getCode())) {
                return Optional.empty();
            }
            return Optional.of(toRef(response));
        } catch (FeignException.NotFound exception) {
            return Optional.empty();
        } catch (FeignException exception) {
            // EDD-MDM 对不存在的数据返回运行时异常（HTTP 500），按响应体区分「不存在」与「不可用」
            if (exception.contentUTF8() != null && exception.contentUTF8().contains(NOT_FOUND_MARK)) {
                return Optional.empty();
            }
            log.error("车系主数据服务不可用: seriesCode={}, status={}, cause={}",
                    code, exception.status(), exception.getMessage());
            throw new CrmException(CrmErrorCode.CRM_TEMPORARILY_UNAVAILABLE,
                    "车系主数据服务暂不可用，请稍后重试");
        } catch (RuntimeException exception) {
            log.error("车系主数据服务调用失败: seriesCode={}, cause={}", code, exception.getMessage());
            throw new CrmException(CrmErrorCode.CRM_TEMPORARILY_UNAVAILABLE,
                    "车系主数据服务暂不可用，请稍后重试");
        }
    }

    @Override
    public List<CrmVehicleSeriesRef> listSeries(String brandCode) {
        try {
            CarLinePageResponse response = carLineClient.listAll(1, 100, brandCode, false);
            if (response == null || response.getRows() == null) {
                return List.of();
            }
            List<CrmVehicleSeriesRef> list = new ArrayList<>();
            for (CarLineResponse row : response.getRows()) {
                if (row != null && StringUtils.hasText(row.getCode())) {
                    list.add(toRef(row));
                }
            }
            return list;
        } catch (RuntimeException exception) {
            log.error("车系主数据列表调用失败: brandCode={}, cause={}", brandCode, exception.getMessage());
            throw new CrmException(CrmErrorCode.CRM_TEMPORARILY_UNAVAILABLE,
                    "车系主数据服务暂不可用，请稍后重试");
        }
    }

    private CrmVehicleSeriesRef toRef(CarLineResponse response) {
        String name = StringUtils.hasText(response.getNameLocal())
                ? response.getNameLocal() : response.getName();
        return CrmVehicleSeriesRef.builder()
                .code(response.getCode())
                .name(name)
                .build();
    }
}
