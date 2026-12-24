package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotQuery;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRepository;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.converter.CrmConverter;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.mapper.CrmTestDriveSlotMapper;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.po.CrmTestDriveSlotPo;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 试驾时段配额仓储实现（列表查询全部走 SQL 物理分页）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CrmTestDriveSlotRepositoryImpl implements CrmTestDriveSlotRepository {

    private final CrmTestDriveSlotMapper slotMapper;

    @Override
    public void insert(CrmTestDriveSlot slot) {
        CrmTestDriveSlotPo po = CrmConverter.fromDomain(slot);
        slotMapper.insert(po);
        slot.setId(po.getId());
    }

    @Override
    public Optional<CrmTestDriveSlot> findById(Long id) {
        return Optional.ofNullable(slotMapper.selectById(id)).map(CrmConverter::toDomain);
    }

    @Override
    public Optional<CrmTestDriveSlot> findBySlot(String dealershipCode, LocalDate testDriveDate, String slotCode) {
        return Optional.ofNullable(slotMapper.selectOne(new QueryWrapper<CrmTestDriveSlotPo>()
                        .eq("dealership_code", dealershipCode)
                        .eq("test_drive_date", testDriveDate)
                        .eq("slot_code", slotCode)))
                .map(CrmConverter::toDomain);
    }

    @Override
    public int tryBook(String dealershipCode, LocalDate testDriveDate, String slotCode, Instant now) {
        UpdateWrapper<CrmTestDriveSlotPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("dealership_code", dealershipCode)
                .eq("test_drive_date", testDriveDate)
                .eq("slot_code", slotCode)
                .apply("booked_count < quota")
                .setSql("booked_count = booked_count + 1, version = version + 1")
                .set("updated_at", now);
        return slotMapper.update(null, wrapper);
    }

    @Override
    public int release(String dealershipCode, LocalDate testDriveDate, String slotCode, Instant now) {
        UpdateWrapper<CrmTestDriveSlotPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("dealership_code", dealershipCode)
                .eq("test_drive_date", testDriveDate)
                .eq("slot_code", slotCode)
                .apply("booked_count > 0")
                .setSql("booked_count = booked_count - 1, version = version + 1")
                .set("updated_at", now);
        return slotMapper.update(null, wrapper);
    }

    @Override
    public int updateWithVersion(CrmTestDriveSlot slot, int expectedVersion) {
        UpdateWrapper<CrmTestDriveSlotPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", slot.getId())
                .eq("version", expectedVersion)
                .set("dealership_code", slot.getDealershipCode())
                .set("test_drive_date", slot.getTestDriveDate())
                .set("slot_code", slot.getSlotCode())
                .set("start_time", slot.getStartTime())
                .set("end_time", slot.getEndTime())
                .set("quota", slot.getQuota())
                .set("updated_at", slot.getUpdatedAt())
                .set("version", expectedVersion + 1);
        return slotMapper.update(null, wrapper);
    }

    @Override
    public int deleteById(Long id) {
        return slotMapper.deleteById(id);
    }

    @Override
    public CrmPage<CrmTestDriveSlot> search(CrmTestDriveSlotQuery query) {
        QueryWrapper<CrmTestDriveSlotPo> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(query.getDealershipCode())) {
            wrapper.eq("dealership_code", query.getDealershipCode().trim());
        }
        if (query.getTestDriveDate() != null) {
            wrapper.eq("test_drive_date", query.getTestDriveDate());
        }
        wrapper.orderByDesc("test_drive_date").orderByAsc("start_time").orderByAsc("id");
        Page<CrmTestDriveSlotPo> result = slotMapper.selectPage(
                new Page<>(query.getPage() + 1L, query.getSize()), wrapper);
        return CrmPage.<CrmTestDriveSlot>builder()
                .items(result.getRecords().stream().map(CrmConverter::toDomain).collect(Collectors.toList()))
                .total(result.getTotal())
                .page(query.getPage())
                .size(query.getSize())
                .build();
    }

    @Override
    public List<CrmTestDriveSlot> listByDealershipAndDate(String dealershipCode, LocalDate testDriveDate) {
        QueryWrapper<CrmTestDriveSlotPo> wrapper = new QueryWrapper<>();
        wrapper.eq("dealership_code", dealershipCode)
                .eq("test_drive_date", testDriveDate)
                .orderByAsc("start_time")
                .orderByAsc("slot_code");
        return slotMapper.selectList(wrapper).stream()
                .map(CrmConverter::toDomain)
                .collect(Collectors.toList());
    }
}
