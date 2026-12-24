package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveVehicleStatus;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveVehicle;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveVehicleQuery;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveVehicleRepository;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.converter.CrmConverter;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.mapper.CrmTestDriveVehicleMapper;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.po.CrmTestDriveVehiclePo;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 试驾车资源仓储实现（列表查询全部走 SQL 物理分页）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CrmTestDriveVehicleRepositoryImpl implements CrmTestDriveVehicleRepository {

    private final CrmTestDriveVehicleMapper vehicleMapper;

    @Override
    public void insert(CrmTestDriveVehicle vehicle) {
        CrmTestDriveVehiclePo po = CrmConverter.fromDomain(vehicle);
        vehicleMapper.insert(po);
        vehicle.setId(po.getId());
    }

    @Override
    public Optional<CrmTestDriveVehicle> findById(Long id) {
        return Optional.ofNullable(vehicleMapper.selectById(id)).map(CrmConverter::toDomain);
    }

    @Override
    public boolean existsEnabled(String dealershipCode, String seriesCode) {
        return vehicleMapper.selectCount(new QueryWrapper<CrmTestDriveVehiclePo>()
                .eq("dealership_code", dealershipCode)
                .eq("series_code", seriesCode)
                .eq("status", TestDriveVehicleStatus.ENABLED.name())) > 0;
    }

    @Override
    public int update(CrmTestDriveVehicle vehicle) {
        UpdateWrapper<CrmTestDriveVehiclePo> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", vehicle.getId())
                .set("dealership_code", vehicle.getDealershipCode())
                .set("series_code", vehicle.getSeriesCode())
                .set("vin", vehicle.getVin() == null ? "" : vehicle.getVin())
                .set("status", vehicle.getStatus() == null ? null : vehicle.getStatus().name())
                .set("updated_at", vehicle.getUpdatedAt());
        return vehicleMapper.update(null, wrapper);
    }

    @Override
    public int deleteById(Long id) {
        return vehicleMapper.deleteById(id);
    }

    @Override
    public CrmPage<CrmTestDriveVehicle> search(CrmTestDriveVehicleQuery query) {
        QueryWrapper<CrmTestDriveVehiclePo> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(query.getDealershipCode())) {
            wrapper.eq("dealership_code", query.getDealershipCode().trim());
        }
        if (StringUtils.hasText(query.getSeriesCode())) {
            wrapper.eq("series_code", query.getSeriesCode().trim());
        }
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus().name());
        }
        wrapper.orderByDesc("created_at").orderByDesc("id");
        Page<CrmTestDriveVehiclePo> result = vehicleMapper.selectPage(
                new Page<>(query.getPage() + 1L, query.getSize()), wrapper);
        return CrmPage.<CrmTestDriveVehicle>builder()
                .items(result.getRecords().stream().map(CrmConverter::toDomain).collect(Collectors.toList()))
                .total(result.getTotal())
                .page(query.getPage())
                .size(query.getSize())
                .build();
    }
}
