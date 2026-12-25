package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotTemplate;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotTemplateQuery;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotTemplateRepository;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.converter.CrmConverter;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.mapper.CrmTestDriveSlotTemplateMapper;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.po.CrmTestDriveSlotTemplatePo;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 试驾时段排班模板仓储实现（列表查询走 SQL 物理分页）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CrmTestDriveSlotTemplateRepositoryImpl implements CrmTestDriveSlotTemplateRepository {

    private final CrmTestDriveSlotTemplateMapper templateMapper;

    @Override
    public void insert(CrmTestDriveSlotTemplate template) {
        CrmTestDriveSlotTemplatePo po = CrmConverter.fromDomain(template);
        templateMapper.insert(po);
        template.setId(po.getId());
    }

    @Override
    public int update(CrmTestDriveSlotTemplate template) {
        UpdateWrapper<CrmTestDriveSlotTemplatePo> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", template.getId())
                .set("dealership_code", template.getDealershipCode())
                .set("weekday", template.getWeekday())
                .set("template_name", template.getTemplateName())
                .set("status", template.getStatus() == null ? null : template.getStatus().name())
                .set("remark", template.getRemark())
                .set("updated_at", template.getUpdatedAt());
        return templateMapper.update(null, wrapper);
    }

    @Override
    public Optional<CrmTestDriveSlotTemplate> findById(Long id) {
        return Optional.ofNullable(templateMapper.selectById(id)).map(CrmConverter::toDomain);
    }

    @Override
    public Optional<CrmTestDriveSlotTemplate> findByDealershipAndWeekday(String dealershipCode,
                                                                          Integer weekday) {
        return Optional.ofNullable(templateMapper.selectOne(new QueryWrapper<CrmTestDriveSlotTemplatePo>()
                        .eq("dealership_code", dealershipCode)
                        .eq("weekday", weekday)))
                .map(CrmConverter::toDomain);
    }

    @Override
    public int deleteById(Long id) {
        return templateMapper.deleteById(id);
    }

    @Override
    public CrmPage<CrmTestDriveSlotTemplate> search(CrmTestDriveSlotTemplateQuery query) {
        QueryWrapper<CrmTestDriveSlotTemplatePo> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(query.getDealershipCode())) {
            wrapper.eq("dealership_code", query.getDealershipCode().trim());
        }
        if (query.getWeekday() != null) {
            wrapper.eq("weekday", query.getWeekday());
        }
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus().name());
        }
        wrapper.orderByDesc("id");
        Page<CrmTestDriveSlotTemplatePo> result = templateMapper.selectPage(
                new Page<>(query.getPage() + 1L, query.getSize()), wrapper);
        return CrmPage.<CrmTestDriveSlotTemplate>builder()
                .items(result.getRecords().stream().map(CrmConverter::toDomain).collect(Collectors.toList()))
                .total(result.getTotal())
                .page(query.getPage())
                .size(query.getSize())
                .build();
    }

    @Override
    public List<String> listEnabledDealershipCodes() {
        return templateMapper.selectEnabledDealershipCodes();
    }

    @Override
    public List<CrmTestDriveSlotTemplate> listEnabledByDealershipCodes(Collection<String> dealershipCodes) {
        if (dealershipCodes == null || dealershipCodes.isEmpty()) {
            return List.of();
        }
        QueryWrapper<CrmTestDriveSlotTemplatePo> wrapper = new QueryWrapper<>();
        wrapper.eq("status", "ENABLED")
                .in("dealership_code", dealershipCodes)
                .orderByAsc("dealership_code")
                .orderByAsc("weekday")
                .orderByAsc("id");
        return templateMapper.selectList(wrapper).stream()
                .map(CrmConverter::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<CrmTestDriveSlotTemplate> listEnabledByDealership(String dealershipCode) {
        if (!StringUtils.hasText(dealershipCode)) {
            return List.of();
        }
        QueryWrapper<CrmTestDriveSlotTemplatePo> wrapper = new QueryWrapper<>();
        wrapper.eq("status", "ENABLED")
                .eq("dealership_code", dealershipCode.trim())
                .orderByAsc("weekday")
                .orderByAsc("id");
        return templateMapper.selectList(wrapper).stream()
                .map(CrmConverter::toDomain)
                .collect(Collectors.toList());
    }
}
