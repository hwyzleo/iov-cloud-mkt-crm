package net.hwyz.iov.cloud.mkt.crm.service.application.service;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.application.assembler.CrmViewAssembler;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotRuleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotTemplateCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotRuleView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotTemplateDetailView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotTemplateView;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotRuleStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotTemplateStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.common.util.CrmGuard;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmDealershipGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotRule;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotTemplate;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotTemplateQuery;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRuleRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotTemplateRepository;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.config.CrmProperties;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * 试驾时段排班模板与规则应用服务（MKT-CRM-DSN-CR-002 / US-007）。
 *
 * @author hwyz_leo
 */
@Service
@RequiredArgsConstructor
public class CrmTestDriveSlotTemplateAppService {

    private final CrmTestDriveSlotTemplateRepository templateRepository;
    private final CrmTestDriveSlotRuleRepository ruleRepository;
    private final CrmDealershipGateway dealershipGateway;
    private final CrmProperties properties;
    private final Clock crmClock;

    // ------------------------------------------------------------------
    // 模板
    // ------------------------------------------------------------------

    /**
     * 模板分页列表
     *
     * @param dealershipCode 门店 code（可空）
     * @param weekday        星期 0..7（可空）
     * @param status         状态 ENABLED/DISABLED（可空）
     * @param page           页码（从 0 开始）
     * @param size           页大小
     * @return 分页视图（含规则数量，不含规则明细）
     */
    public CrmPageView<CrmSlotTemplateView> listTemplates(String dealershipCode, Integer weekday,
                                                           String status, Integer page, Integer size) {
        int[] paging = CrmGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        if (weekday != null && (weekday < 0 || weekday > 7)) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "weekday 必须在 0 到 7 之间");
        }
        CrmTestDriveSlotTemplateQuery query = CrmTestDriveSlotTemplateQuery.builder()
                .dealershipCode(CrmGuard.optionalText(dealershipCode, "门店", 64))
                .weekday(weekday)
                .status(CrmGuard.parseEnum(status, TestDriveSlotTemplateStatus.class, null, "status"))
                .page(paging[0])
                .size(paging[1])
                .build();
        CrmPage<CrmTestDriveSlotTemplate> result = templateRepository.search(query);
        return CrmPageView.of(result.getItems(), result.getTotal(), result.getPage(), result.getSize(),
                template -> CrmViewAssembler.toView(template, ruleRepository.countByTemplateId(template.getId())));
    }

    /**
     * 模板详情（含规则列表）
     *
     * @param id 主键
     * @return 详情视图
     */
    public CrmSlotTemplateDetailView getTemplate(Long id) {
        CrmTestDriveSlotTemplate template = requireTemplate(id);
        List<CrmTestDriveSlotRule> rules = ruleRepository.listByTemplateId(template.getId());
        return CrmViewAssembler.toDetailView(template, rules);
    }

    /**
     * 新增模板
     *
     * @param cmd 配置命令
     * @return 模板视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmSlotTemplateView createTemplate(CrmSlotTemplateCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        String dealershipCode = CrmGuard.requireText(cmd.getDealershipCode(), "门店", 64);
        Integer weekday = requireWeekday(cmd.getWeekday());
        String templateName = CrmGuard.requireText(cmd.getTemplateName(), "模板名称", 128);
        String remark = CrmGuard.optionalText(cmd.getRemark(), "备注", 500);
        TestDriveSlotTemplateStatus status = CrmGuard.parseEnum(cmd.getStatus(),
                TestDriveSlotTemplateStatus.class, TestDriveSlotTemplateStatus.ENABLED, "status");
        requireDealership(dealershipCode);
        templateRepository.findByDealershipAndWeekday(dealershipCode, weekday)
                .ifPresent(existing -> {
                    throw new CrmException(CrmErrorCode.CRM_SLOT_TEMPLATE_CONFLICT,
                            "该门店该星期模板已存在: " + dealershipCode + "/" + weekday);
                });
        Instant now = Instant.now(crmClock);
        CrmTestDriveSlotTemplate template = CrmTestDriveSlotTemplate.builder()
                .dealershipCode(dealershipCode)
                .weekday(weekday)
                .templateName(templateName)
                .status(status)
                .remark(remark)
                .createdAt(now)
                .updatedAt(now)
                .build();
        try {
            templateRepository.insert(template);
        } catch (DuplicateKeyException exception) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_TEMPLATE_CONFLICT,
                    "该门店该星期模板已存在: " + dealershipCode + "/" + weekday, exception);
        }
        return CrmViewAssembler.toView(template, 0L);
    }

    /**
     * 更新模板
     *
     * @param cmd 配置命令
     * @return 模板视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmSlotTemplateView updateTemplate(CrmSlotTemplateCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        CrmTestDriveSlotTemplate existing = requireTemplate(cmd.getId());
        String dealershipCode = CrmGuard.requireText(cmd.getDealershipCode(), "门店", 64);
        Integer weekday = requireWeekday(cmd.getWeekday());
        String templateName = CrmGuard.requireText(cmd.getTemplateName(), "模板名称", 128);
        String remark = CrmGuard.optionalText(cmd.getRemark(), "备注", 500);
        TestDriveSlotTemplateStatus status = CrmGuard.parseEnum(cmd.getStatus(),
                TestDriveSlotTemplateStatus.class, existing.getStatus(), "status");
        requireDealership(dealershipCode);
        templateRepository.findByDealershipAndWeekday(dealershipCode, weekday)
                .filter(other -> !other.getId().equals(existing.getId()))
                .ifPresent(other -> {
                    throw new CrmException(CrmErrorCode.CRM_SLOT_TEMPLATE_CONFLICT,
                            "该门店该星期模板已存在: " + dealershipCode + "/" + weekday);
                });
        Instant now = Instant.now(crmClock);
        CrmTestDriveSlotTemplate updated = existing.toBuilder()
                .dealershipCode(dealershipCode)
                .weekday(weekday)
                .templateName(templateName)
                .status(status)
                .remark(remark)
                .updatedAt(now)
                .build();
        try {
            templateRepository.update(updated);
        } catch (DuplicateKeyException exception) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_TEMPLATE_CONFLICT,
                    "该门店该星期模板已存在: " + dealershipCode + "/" + weekday, exception);
        }
        return CrmViewAssembler.toView(updated, ruleRepository.countByTemplateId(updated.getId()));
    }

    /**
     * 删除模板（同时删除规则，已生成时段行保留）
     *
     * @param id       主键
     * @param operator 操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteTemplate(Long id, String operator) {
        CrmGuard.requireOperator(operator);
        CrmTestDriveSlotTemplate existing = requireTemplate(id);
        ruleRepository.deleteByTemplateId(existing.getId());
        templateRepository.deleteById(existing.getId());
    }

    // ------------------------------------------------------------------
    // 规则
    // ------------------------------------------------------------------

    /**
     * 新增规则
     *
     * @param templateId 模板主键
     * @param cmd        配置命令
     * @return 规则视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmSlotRuleView createRule(Long templateId, CrmSlotRuleCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        CrmTestDriveSlotTemplate template = requireTemplate(templateId);
        String slotCode = CrmGuard.requireText(cmd.getSlotCode(), "时段编码", 32);
        validateRuleTimeQuotaDates(cmd);
        TestDriveSlotRuleStatus status = CrmGuard.parseEnum(cmd.getStatus(),
                TestDriveSlotRuleStatus.class, TestDriveSlotRuleStatus.ENABLED, "status");
        ruleRepository.findByTemplateAndSlotCode(template.getId(), slotCode)
                .ifPresent(existing -> {
                    throw new CrmException(CrmErrorCode.CRM_SLOT_TEMPLATE_CONFLICT,
                            "同模板时段编码重复: " + slotCode);
                });
        Instant now = Instant.now(crmClock);
        CrmTestDriveSlotRule rule = CrmTestDriveSlotRule.builder()
                .templateId(template.getId())
                .slotCode(slotCode)
                .startTime(cmd.getStartTime())
                .endTime(cmd.getEndTime())
                .quota(cmd.getQuota())
                .effectiveStartDate(cmd.getEffectiveStartDate())
                .effectiveEndDate(cmd.getEffectiveEndDate())
                .status(status)
                .createdAt(now)
                .updatedAt(now)
                .build();
        try {
            ruleRepository.insert(rule);
        } catch (DuplicateKeyException exception) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_TEMPLATE_CONFLICT,
                    "同模板时段编码重复: " + slotCode, exception);
        }
        return CrmViewAssembler.toView(rule);
    }

    /**
     * 更新规则
     *
     * @param cmd 配置命令
     * @return 规则视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmSlotRuleView updateRule(CrmSlotRuleCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        CrmTestDriveSlotRule existing = requireRule(cmd.getId());
        String slotCode = CrmGuard.requireText(cmd.getSlotCode(), "时段编码", 32);
        validateRuleTimeQuotaDates(cmd);
        TestDriveSlotRuleStatus status = CrmGuard.parseEnum(cmd.getStatus(),
                TestDriveSlotRuleStatus.class, existing.getStatus(), "status");
        ruleRepository.findByTemplateAndSlotCode(existing.getTemplateId(), slotCode)
                .filter(other -> !other.getId().equals(existing.getId()))
                .ifPresent(other -> {
                    throw new CrmException(CrmErrorCode.CRM_SLOT_TEMPLATE_CONFLICT,
                            "同模板时段编码重复: " + slotCode);
                });
        Instant now = Instant.now(crmClock);
        CrmTestDriveSlotRule updated = existing.toBuilder()
                .slotCode(slotCode)
                .startTime(cmd.getStartTime())
                .endTime(cmd.getEndTime())
                .quota(cmd.getQuota())
                .effectiveStartDate(cmd.getEffectiveStartDate())
                .effectiveEndDate(cmd.getEffectiveEndDate())
                .status(status)
                .updatedAt(now)
                .build();
        try {
            ruleRepository.update(updated);
        } catch (DuplicateKeyException exception) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_TEMPLATE_CONFLICT,
                    "同模板时段编码重复: " + slotCode, exception);
        }
        return CrmViewAssembler.toView(updated);
    }

    /**
     * 删除规则（已生成时段行保留）
     *
     * @param id       主键
     * @param operator 操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteRule(Long id, String operator) {
        CrmGuard.requireOperator(operator);
        CrmTestDriveSlotRule existing = requireRule(id);
        ruleRepository.deleteById(existing.getId());
    }

    // ------------------------------------------------------------------
    // 内部辅助
    // ------------------------------------------------------------------

    private CrmTestDriveSlotTemplate requireTemplate(Long id) {
        if (id == null) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_TEMPLATE_NOT_FOUND, "时段模板不存在");
        }
        return templateRepository.findById(id)
                .orElseThrow(() -> new CrmException(CrmErrorCode.CRM_SLOT_TEMPLATE_NOT_FOUND,
                        "时段模板不存在: " + id));
    }

    private CrmTestDriveSlotRule requireRule(Long id) {
        if (id == null) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_RULE_NOT_FOUND, "时段规则不存在");
        }
        return ruleRepository.findById(id)
                .orElseThrow(() -> new CrmException(CrmErrorCode.CRM_SLOT_RULE_NOT_FOUND,
                        "时段规则不存在: " + id));
    }

    private void requireDealership(String dealershipCode) {
        dealershipGateway.findDealership(dealershipCode)
                .orElseThrow(() -> new CrmException(CrmErrorCode.CRM_DEALERSHIP_NOT_FOUND,
                        "门店不存在或不可用: " + dealershipCode));
    }

    private Integer requireWeekday(Integer weekday) {
        if (weekday == null || weekday < 0 || weekday > 7) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "weekday 必须在 0 到 7 之间");
        }
        return weekday;
    }

    private void validateRuleTimeQuotaDates(CrmSlotRuleCmd cmd) {
        if (cmd.getStartTime() == null || cmd.getEndTime() == null) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "时段开始/结束时间不能为空");
        }
        if (!cmd.getStartTime().isBefore(cmd.getEndTime())) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "时段开始时间必须早于结束时间");
        }
        if (cmd.getQuota() == null || cmd.getQuota() <= 0) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "配额必须大于 0");
        }
        if (cmd.getEffectiveStartDate() != null && cmd.getEffectiveEndDate() != null
                && cmd.getEffectiveStartDate().isAfter(cmd.getEffectiveEndDate())) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "生效开始日期不能晚于生效结束日期");
        }
    }
}
