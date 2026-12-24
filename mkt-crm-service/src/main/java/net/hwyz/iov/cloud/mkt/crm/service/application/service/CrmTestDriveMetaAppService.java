package net.hwyz.iov.cloud.mkt.crm.service.application.service;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.application.assembler.CrmViewAssembler;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmDealershipView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmVehicleSeriesView;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.common.util.CrmGuard;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmDealershipGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmVehicleSeriesGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 手机端预约试驾元数据查询（US-001 / US-005 / CR-001 §5 /meta）。
 *
 * @author hwyz_leo
 */
@Service
@RequiredArgsConstructor
public class CrmTestDriveMetaAppService {

    private static final Set<String> DEALERSHIP_SERVICE_TYPES = Set.of("D", "S", "A");
    private static final String DEFAULT_SERVICE_TYPE = "S";

    private final CrmDealershipGateway dealershipGateway;
    private final CrmVehicleSeriesGateway vehicleSeriesGateway;
    private final CrmTestDriveSlotRepository slotRepository;

    /**
     * 门店列表（透传 EDD-ORG 主数据）
     *
     * @param serviceType  服务类型（可空，默认 S 销售）
     * @param provinceCode 省 code（可空）
     * @param cityCode     市 code（可空）
     * @return 门店列表
     */
    public List<CrmDealershipView> listDealerships(String serviceType, String provinceCode, String cityCode) {
        String normalizedType = StringUtils.hasText(serviceType)
                ? serviceType.trim().toUpperCase() : DEFAULT_SERVICE_TYPE;
        if (!DEALERSHIP_SERVICE_TYPES.contains(normalizedType)) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT,
                    "serviceType 取值不支持: " + serviceType);
        }
        String province = CrmGuard.optionalText(provinceCode, "省编码", 32);
        String city = CrmGuard.optionalText(cityCode, "市编码", 32);
        return dealershipGateway.listDealerships(normalizedType, province, city).stream()
                .map(CrmViewAssembler::toView)
                .collect(Collectors.toList());
    }

    /**
     * 车系列表（透传 EDD-MDM 主数据）
     *
     * @param brandCode 品牌 code（可空）
     * @return 车系列表
     */
    public List<CrmVehicleSeriesView> listSeries(String brandCode) {
        String brand = CrmGuard.optionalText(brandCode, "品牌编码", 64);
        return vehicleSeriesGateway.listSeries(brand).stream()
                .map(CrmViewAssembler::toView)
                .collect(Collectors.toList());
    }

    /**
     * 某门店某日期可用时段（配额 + 剩余数量）
     *
     * @param dealershipCode 门店 code
     * @param testDriveDate  试驾日期
     * @return 时段列表
     */
    public List<CrmTestDriveSlotView> listSlots(String dealershipCode, LocalDate testDriveDate) {
        String dealer = CrmGuard.requireText(dealershipCode, "门店", 64);
        LocalDate date = CrmGuard.requireDate(testDriveDate, "试驾日期");
        List<CrmTestDriveSlot> slots = slotRepository.listByDealershipAndDate(dealer, date);
        return slots.stream()
                .map(CrmViewAssembler::toView)
                .collect(Collectors.toList());
    }
}
