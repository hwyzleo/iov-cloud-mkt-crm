package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotRule;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRuleRepository;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.converter.CrmConverter;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.mapper.CrmTestDriveSlotRuleMapper;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.po.CrmTestDriveSlotRulePo;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 试驾时段规则仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CrmTestDriveSlotRuleRepositoryImpl implements CrmTestDriveSlotRuleRepository {

    private final CrmTestDriveSlotRuleMapper ruleMapper;

    @Override
    public void insert(CrmTestDriveSlotRule rule) {
        CrmTestDriveSlotRulePo po = CrmConverter.fromDomain(rule);
        ruleMapper.insert(po);
        rule.setId(po.getId());
    }

    @Override
    public int update(CrmTestDriveSlotRule rule) {
        UpdateWrapper<CrmTestDriveSlotRulePo> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", rule.getId())
                .set("slot_code", rule.getSlotCode())
                .set("start_time", rule.getStartTime())
                .set("end_time", rule.getEndTime())
                .set("quota", rule.getQuota())
                .set("effective_start_date", rule.getEffectiveStartDate())
                .set("effective_end_date", rule.getEffectiveEndDate())
                .set("status", rule.getStatus() == null ? null : rule.getStatus().name())
                .set("updated_at", rule.getUpdatedAt());
        return ruleMapper.update(null, wrapper);
    }

    @Override
    public Optional<CrmTestDriveSlotRule> findById(Long id) {
        return Optional.ofNullable(ruleMapper.selectById(id)).map(CrmConverter::toDomain);
    }

    @Override
    public Optional<CrmTestDriveSlotRule> findByTemplateAndSlotCode(Long templateId, String slotCode) {
        return Optional.ofNullable(ruleMapper.selectOne(new QueryWrapper<CrmTestDriveSlotRulePo>()
                        .eq("template_id", templateId)
                        .eq("slot_code", slotCode)))
                .map(CrmConverter::toDomain);
    }

    @Override
    public List<CrmTestDriveSlotRule> listByTemplateId(Long templateId) {
        QueryWrapper<CrmTestDriveSlotRulePo> wrapper = new QueryWrapper<>();
        wrapper.eq("template_id", templateId)
                .orderByAsc("start_time")
                .orderByAsc("slot_code")
                .orderByAsc("id");
        return ruleMapper.selectList(wrapper).stream()
                .map(CrmConverter::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<CrmTestDriveSlotRule> listEnabledByTemplateIds(Collection<Long> templateIds) {
        if (templateIds == null || templateIds.isEmpty()) {
            return List.of();
        }
        QueryWrapper<CrmTestDriveSlotRulePo> wrapper = new QueryWrapper<>();
        wrapper.eq("status", "ENABLED")
                .in("template_id", templateIds)
                .orderByAsc("template_id")
                .orderByAsc("start_time")
                .orderByAsc("slot_code")
                .orderByAsc("id");
        return ruleMapper.selectList(wrapper).stream()
                .map(CrmConverter::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long countByTemplateId(Long templateId) {
        Long count = ruleMapper.selectCount(new QueryWrapper<CrmTestDriveSlotRulePo>()
                .eq("template_id", templateId));
        return count == null ? 0L : count;
    }

    @Override
    public int deleteByTemplateId(Long templateId) {
        return ruleMapper.delete(new QueryWrapper<CrmTestDriveSlotRulePo>()
                .eq("template_id", templateId));
    }

    @Override
    public int deleteById(Long id) {
        return ruleMapper.deleteById(id);
    }
}
