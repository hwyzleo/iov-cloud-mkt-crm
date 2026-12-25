package net.hwyz.iov.cloud.mkt.crm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.crm.service.application.assembler.CrmViewAssembler;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotBatchCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotOverrideCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotRollCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationItemView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationPreviewView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationResultView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationSummaryView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotAction;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotGenerationAction;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotSource;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.common.util.CrmGuard;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmDealershipGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotRule;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotTemplate;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRuleRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotTemplateRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.service.CrmTestDriveSlotGenerationPolicy;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.config.CrmProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 试驾时段自动生成应用服务（MKT-CRM-DSN-CR-002 / US-008 / US-009 / US-010）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CrmTestDriveSlotGenerationAppService {

    private final CrmTestDriveSlotTemplateRepository templateRepository;
    private final CrmTestDriveSlotRuleRepository ruleRepository;
    private final CrmTestDriveSlotRepository slotRepository;
    private final CrmDealershipGateway dealershipGateway;
    private final CrmTestDriveSlotGenerationPolicy policy;
    private final CrmProperties properties;
    private final Clock crmClock;
    private final TransactionTemplate transactionTemplate;

    // ------------------------------------------------------------------
    // 批量预览 / 批量生成
    // ------------------------------------------------------------------

    /**
     * 批量预览（不写数据）
     *
     * @param cmd 批量命令
     * @return 预览统计与明细
     */
    public CrmSlotGenerationPreviewView preview(CrmSlotBatchCmd cmd) {
        BatchScope scope = resolveBatchScope(cmd);
        List<PlanEntry> plan = buildPlan(scope);
        int create = 0;
        int raise = 0;
        int keep = 0;
        int skipManual = 0;
        int noTemplate = 0;
        int limit = detailLimit();
        List<CrmSlotGenerationItemView> items = new ArrayList<>();
        boolean truncated = false;
        for (PlanEntry entry : plan) {
            switch (entry.action) {
                case CREATE -> create++;
                case RAISE_QUOTA -> raise++;
                case KEEP -> keep++;
                case SKIP_MANUAL -> skipManual++;
                case NO_TEMPLATE -> noTemplate++;
                default -> {
                }
            }
            if (items.size() < limit) {
                items.add(toItem(entry, entry.action));
            } else {
                truncated = true;
            }
        }
        return CrmSlotGenerationPreviewView.builder()
                .summary(CrmSlotGenerationSummaryView.builder()
                        .dealershipCount(scope.dealershipCodes.size())
                        .dateCount(scope.dateCount)
                        .createCount(create)
                        .raiseQuotaCount(raise)
                        .keepCount(keep)
                        .skipManualCount(skipManual)
                        .noTemplateCount(noTemplate)
                        .build())
                .items(items)
                .truncated(truncated)
                .build();
    }

    /**
     * 批量生成（幂等，统计按实际影响行数累计）
     *
     * @param cmd 批量命令
     * @return 生成统计与明细
     */
    public CrmSlotGenerationResultView generate(CrmSlotBatchCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        BatchScope scope = resolveBatchScope(cmd);
        return executePlan(scope, buildPlan(scope));
    }

    // ------------------------------------------------------------------
    // 滚动生成
    // ------------------------------------------------------------------

    /**
     * 手工触发滚动生成（窗口 [today+1, today+days]，days 缺省取配置 rolling-days）
     *
     * @param cmd 滚动命令
     * @return 生成统计与明细
     */
    public CrmSlotGenerationResultView roll(CrmSlotRollCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        return rollInternal(cmd.getDays());
    }

    /**
     * 定时任务触发滚动生成（缺省 rolling-days，不校验操作人）
     *
     * @return 生成统计与明细
     */
    public CrmSlotGenerationResultView rollDefault() {
        return rollInternal(null);
    }

    private CrmSlotGenerationResultView rollInternal(Integer requestedDays) {
        int days = requestedDays == null
                ? properties.getSlotGeneration().getRollingDays() : requestedDays;
        if (days <= 0 || days > properties.getSlotGeneration().getMaxRangeDays()) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID,
                    "滚动生成天数非法: " + days + "（需在 1 到 "
                            + properties.getSlotGeneration().getMaxRangeDays() + " 之间）");
        }
        LocalDate today = LocalDate.now(crmClock);
        LocalDate start = today.plusDays(1);
        LocalDate end = today.plusDays(days);
        List<String> dealershipCodes = templateRepository.listEnabledDealershipCodes();
        BatchScope scope = new BatchScope(dealershipCodes, start, end, days);
        return executePlan(scope, buildPlan(scope));
    }

    // ------------------------------------------------------------------
    // 例外覆盖
    // ------------------------------------------------------------------

    /**
     * 单日单门店例外覆盖（CLOSE / ADJUST_QUOTA / ADD_TEMP / ENABLE）
     *
     * @param cmd 覆盖命令
     * @return 覆盖后的时段配额视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmTestDriveSlotView override(CrmSlotOverrideCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        String dealershipCode = CrmGuard.requireText(cmd.getDealershipCode(), "门店", 64);
        LocalDate testDriveDate = CrmGuard.requireDate(cmd.getTestDriveDate(), "试驾日期");
        String slotCode = CrmGuard.requireText(cmd.getSlotCode(), "时段编码", 32);
        TestDriveSlotAction action = parseAction(cmd.getAction());
        // remark 仅接收并校验长度，显式丢弃：不落库、不写入任何日志/审计（@Log 已 excludeParamNames=remark）
        CrmGuard.optionalText(cmd.getRemark(), "备注", 500);
        dealershipGateway.findDealership(dealershipCode)
                .orElseThrow(() -> new CrmException(CrmErrorCode.CRM_DEALERSHIP_NOT_FOUND,
                        "门店不存在或不可用: " + dealershipCode));
        CrmTestDriveSlot existing = slotRepository.findBySlot(dealershipCode, testDriveDate, slotCode)
                .orElse(null);
        Instant now = Instant.now(crmClock);
        return switch (action) {
            case CLOSE -> overrideClose(existing, now);
            case ENABLE -> overrideEnable(existing, now);
            case ADJUST_QUOTA -> overrideAdjustQuota(existing, cmd.getQuota(), now);
            case ADD_TEMP -> overrideAddTemp(dealershipCode, testDriveDate, slotCode, existing,
                    cmd.getStartTime(), cmd.getEndTime(), cmd.getQuota(), now);
        };
    }

    private CrmTestDriveSlotView overrideClose(CrmTestDriveSlot existing, Instant now) {
        if (existing == null) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_NOT_FOUND, "试驾时段配额不存在");
        }
        if (existing.getStatus() != TestDriveSlotStatus.ENABLED) {
            throw new CrmException(CrmErrorCode.CRM_STATE_CONFLICT,
                    "当前状态不允许关闭: " + existing.getStatus());
        }
        int booked = existing.getBookedCount() == null ? 0 : existing.getBookedCount();
        if (booked > 0) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_CLOSE_CONFLICT,
                    "时段已有预约，不允许关闭: bookedCount=" + booked);
        }
        int expectedVersion = existing.getVersion() == null ? 0 : existing.getVersion();
        int rows = slotRepository.closeIfEnabledNoBooking(existing.getId(), expectedVersion, now);
        if (rows == 0) {
            CrmTestDriveSlot latest = slotRepository.findById(existing.getId()).orElse(existing);
            if (latest.getBookedCount() != null && latest.getBookedCount() > 0) {
                throw new CrmException(CrmErrorCode.CRM_SLOT_CLOSE_CONFLICT,
                        "时段已有预约，不允许关闭");
            }
            throw new CrmException(CrmErrorCode.CRM_STATE_CONFLICT, "时段状态或版本已变更，请刷新后重试");
        }
        CrmTestDriveSlot updated = existing.toBuilder()
                .status(TestDriveSlotStatus.CLOSED)
                .source(TestDriveSlotSource.MANUAL)
                .version(expectedVersion + 1)
                .updatedAt(now)
                .build();
        return CrmViewAssembler.toView(updated);
    }

    private CrmTestDriveSlotView overrideEnable(CrmTestDriveSlot existing, Instant now) {
        if (existing == null) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_NOT_FOUND, "试驾时段配额不存在");
        }
        if (existing.getStatus() != TestDriveSlotStatus.CLOSED) {
            throw new CrmException(CrmErrorCode.CRM_STATE_CONFLICT,
                    "当前状态不允许启用: " + existing.getStatus());
        }
        int expectedVersion = existing.getVersion() == null ? 0 : existing.getVersion();
        int rows = slotRepository.enableIfClosed(existing.getId(), expectedVersion, now);
        if (rows == 0) {
            throw new CrmException(CrmErrorCode.CRM_STATE_CONFLICT, "时段状态或版本已变更，请刷新后重试");
        }
        CrmTestDriveSlot updated = existing.toBuilder()
                .status(TestDriveSlotStatus.ENABLED)
                .source(TestDriveSlotSource.MANUAL)
                .version(expectedVersion + 1)
                .updatedAt(now)
                .build();
        return CrmViewAssembler.toView(updated);
    }

    private CrmTestDriveSlotView overrideAdjustQuota(CrmTestDriveSlot existing, Integer quota, Instant now) {
        if (quota == null || quota <= 0) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "配额必须大于 0");
        }
        if (existing == null) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_NOT_FOUND, "试驾时段配额不存在");
        }
        int booked = existing.getBookedCount() == null ? 0 : existing.getBookedCount();
        if (quota < booked) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT,
                    "配额不能低于已预约数量: " + booked);
        }
        int expectedVersion = existing.getVersion() == null ? 0 : existing.getVersion();
        int rows = slotRepository.adjustQuotaWithVersion(existing.getId(), quota, expectedVersion, now);
        if (rows == 0) {
            throw new CrmException(CrmErrorCode.CRM_STATE_CONFLICT, "时段配额已被修改，请刷新后重试");
        }
        CrmTestDriveSlot updated = existing.toBuilder()
                .quota(quota)
                .source(TestDriveSlotSource.MANUAL)
                .version(expectedVersion + 1)
                .updatedAt(now)
                .build();
        return CrmViewAssembler.toView(updated);
    }

    private CrmTestDriveSlotView overrideAddTemp(String dealershipCode, LocalDate testDriveDate,
                                                  String slotCode, CrmTestDriveSlot existing,
                                                  java.time.LocalTime startTime, java.time.LocalTime endTime,
                                                  Integer quota, Instant now) {
        if (startTime == null || endTime == null) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "时段开始/结束时间不能为空");
        }
        if (!startTime.isBefore(endTime)) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "时段开始时间必须早于结束时间");
        }
        if (quota == null || quota <= 0) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "配额必须大于 0");
        }
        if (existing != null) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_CONFLICT,
                    "该门店日期时段配额已存在: " + dealershipCode + "/" + testDriveDate + "/" + slotCode);
        }
        CrmTestDriveSlot created = CrmTestDriveSlot.builder()
                .dealershipCode(dealershipCode)
                .testDriveDate(testDriveDate)
                .slotCode(slotCode)
                .startTime(startTime)
                .endTime(endTime)
                .quota(quota)
                .bookedCount(0)
                .version(0)
                .source(TestDriveSlotSource.MANUAL)
                .status(TestDriveSlotStatus.ENABLED)
                .templateId(null)
                .ruleId(null)
                .createdAt(now)
                .updatedAt(now)
                .build();
        int rows = slotRepository.insertIfAbsent(created);
        if (rows == 0) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_CONFLICT,
                    "该门店日期时段配额已存在: " + dealershipCode + "/" + testDriveDate + "/" + slotCode);
        }
        return CrmViewAssembler.toView(created);
    }

    private TestDriveSlotAction parseAction(String raw) {
        String value = CrmGuard.requireText(raw, "action", 32);
        try {
            return TestDriveSlotAction.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "action 取值不支持: " + raw);
        }
    }

    // ------------------------------------------------------------------
    // 生成计划与执行
    // ------------------------------------------------------------------

    private BatchScope resolveBatchScope(CrmSlotBatchCmd cmd) {
        boolean allDealerships = Boolean.TRUE.equals(cmd.getAllDealerships());
        List<String> dealershipCodes;
        if (allDealerships) {
            dealershipCodes = templateRepository.listEnabledDealershipCodes();
        } else {
            Set<String> normalized = new LinkedHashSet<>();
            if (cmd.getDealershipCodes() != null) {
                for (String code : cmd.getDealershipCodes()) {
                    if (StringUtils.hasText(code)) {
                        normalized.add(code.trim());
                    }
                }
            }
            dealershipCodes = new ArrayList<>(normalized);
        }
        if (dealershipCodes.isEmpty()) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID, "所选门店不能为空");
        }
        int maxDealerships = properties.getSlotGeneration().getMaxDealerships();
        if (dealershipCodes.size() > maxDealerships) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID,
                    "门店数量超过上限: " + maxDealerships);
        }
        LocalDate startDate = cmd.getStartDate();
        LocalDate endDate = cmd.getEndDate();
        if (startDate == null || endDate == null) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID, "日期范围不能为空");
        }
        if (startDate.isAfter(endDate)) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID,
                    "开始日期不能晚于结束日期");
        }
        long dateCount = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        int maxRangeDays = properties.getSlotGeneration().getMaxRangeDays();
        if (dateCount > maxRangeDays) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_BATCH_RANGE_INVALID,
                    "日期范围超过上限: " + maxRangeDays + " 天");
        }
        return new BatchScope(dealershipCodes, startDate, endDate, (int) dateCount);
    }

    private List<PlanEntry> buildPlan(BatchScope scope) {
        List<CrmTestDriveSlotTemplate> templates = scope.dealershipCodes.isEmpty()
                ? List.of() : templateRepository.listEnabledByDealershipCodes(scope.dealershipCodes);
        Map<String, List<CrmTestDriveSlotTemplate>> templatesByDealer = templates.stream()
                .collect(Collectors.groupingBy(CrmTestDriveSlotTemplate::getDealershipCode,
                        LinkedHashMap::new, Collectors.toList()));
        List<Long> templateIds = templates.stream().map(CrmTestDriveSlotTemplate::getId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toList());
        List<CrmTestDriveSlotRule> rules = templateIds.isEmpty()
                ? List.of() : ruleRepository.listEnabledByTemplateIds(templateIds);
        Map<Long, List<CrmTestDriveSlotRule>> rulesByTemplate = rules.stream()
                .collect(Collectors.groupingBy(CrmTestDriveSlotRule::getTemplateId,
                        LinkedHashMap::new, Collectors.toList()));
        List<CrmTestDriveSlot> existingSlots = scope.dealershipCodes.isEmpty()
                ? List.of() : slotRepository.listByDealershipsAndDateRange(
                scope.dealershipCodes, scope.startDate, scope.endDate);
        Map<String, CrmTestDriveSlot> existingByKey = new HashMap<>();
        for (CrmTestDriveSlot slot : existingSlots) {
            existingByKey.put(slotKey(slot.getDealershipCode(), slot.getTestDriveDate(), slot.getSlotCode()), slot);
        }

        List<PlanEntry> plan = new ArrayList<>();
        for (String dealershipCode : scope.dealershipCodes) {
            List<CrmTestDriveSlotTemplate> dealerTemplates =
                    templatesByDealer.getOrDefault(dealershipCode, List.of());
            for (LocalDate date = scope.startDate; !date.isAfter(scope.endDate); date = date.plusDays(1)) {
                LocalDate currentDate = date;
                CrmTestDriveSlotTemplate selected = selectTemplate(dealerTemplates, currentDate);
                if (selected == null) {
                    plan.add(new PlanEntry(dealershipCode, currentDate, null, null,
                            TestDriveSlotGenerationAction.NO_TEMPLATE, null, null, null, null));
                    continue;
                }
                List<CrmTestDriveSlotRule> applicableRules = rulesByTemplate
                        .getOrDefault(selected.getId(), List.of()).stream()
                        .filter(rule -> policy.ruleApplies(rule, currentDate))
                        .collect(Collectors.toList());
                if (applicableRules.isEmpty()) {
                    plan.add(new PlanEntry(dealershipCode, currentDate, null, null,
                            TestDriveSlotGenerationAction.NO_TEMPLATE, null, null, null, selected.getId()));
                    continue;
                }
                for (CrmTestDriveSlotRule rule : applicableRules) {
                    String key = slotKey(dealershipCode, currentDate, rule.getSlotCode());
                    CrmTestDriveSlot existing = existingByKey.get(key);
                    TestDriveSlotGenerationAction action = policy.decide(existing, rule);
                    int targetQuota = policy.targetQuota(rule, existing);
                    plan.add(new PlanEntry(dealershipCode, currentDate, rule, existing,
                            action, existing == null ? null : existing.getQuota(),
                            targetQuota,
                            existing == null ? 0 : (existing.getBookedCount() == null
                                    ? 0 : existing.getBookedCount()),
                            selected.getId()));
                }
            }
        }
        return plan;
    }

    private CrmTestDriveSlotTemplate selectTemplate(List<CrmTestDriveSlotTemplate> templates, LocalDate date) {
        CrmTestDriveSlotTemplate fallback = null;
        for (CrmTestDriveSlotTemplate template : templates) {
            if (!policy.templateApplies(template, date)) {
                continue;
            }
            if (template.getWeekday() != null && template.getWeekday() != 0) {
                return template;
            }
            if (fallback == null) {
                fallback = template;
            }
        }
        return fallback;
    }

    private CrmSlotGenerationResultView executePlan(BatchScope scope, List<PlanEntry> plan) {
        int created = 0;
        int raised = 0;
        int keep = 0;
        int skipManual = 0;
        int noTemplate = 0;
        int failed = 0;
        int limit = detailLimit();
        List<CrmSlotGenerationItemView> items = new ArrayList<>();
        boolean truncated = false;
        Instant now = Instant.now(crmClock);
        Map<String, List<PlanEntry>> planByDealership = new LinkedHashMap<>();
        for (PlanEntry entry : plan) {
            planByDealership.computeIfAbsent(entry.dealershipCode, key -> new ArrayList<>()).add(entry);
        }
        for (Map.Entry<String, List<PlanEntry>> dealershipPlan : planByDealership.entrySet()) {
            try {
                // 按门店独立事务：单门店失败仅回滚该门店，并累计 failedCount，不影响其它门店
                DealershipOutcome outcome = transactionTemplate.execute(status ->
                        executeDealershipPlan(dealershipPlan.getValue(), now));
                if (outcome == null) {
                    failed++;
                    continue;
                }
                created += outcome.created;
                raised += outcome.raised;
                keep += outcome.keep;
                skipManual += outcome.skipManual;
                noTemplate += outcome.noTemplate;
                for (CrmSlotGenerationItemView item : outcome.items) {
                    if (items.size() < limit) {
                        items.add(item);
                    } else {
                        truncated = true;
                    }
                }
            } catch (RuntimeException exception) {
                failed++;
                log.warn("试驾时段生成门店失败，已仅回滚该门店事务: dealershipCode={}, cause={}",
                        dealershipPlan.getKey(), exception.getMessage());
            }
        }
        return CrmSlotGenerationResultView.builder()
                .createdCount(created)
                .raisedQuotaCount(raised)
                .keepCount(keep)
                .skipManualCount(skipManual)
                .noTemplateCount(noTemplate)
                .failedCount(failed)
                .items(items)
                .truncated(truncated)
                .build();
    }

    private DealershipOutcome executeDealershipPlan(List<PlanEntry> entries, Instant now) {
        int created = 0;
        int raised = 0;
        int keep = 0;
        int skipManual = 0;
        int noTemplate = 0;
        List<CrmSlotGenerationItemView> items = new ArrayList<>();
        for (PlanEntry entry : entries) {
            TestDriveSlotGenerationAction actualAction = entry.action;
            if (entry.action == TestDriveSlotGenerationAction.NO_TEMPLATE) {
                noTemplate++;
            } else if (entry.action == TestDriveSlotGenerationAction.SKIP_MANUAL) {
                skipManual++;
            } else if (entry.action == TestDriveSlotGenerationAction.KEEP) {
                keep++;
            } else if (entry.action == TestDriveSlotGenerationAction.CREATE) {
                CrmTestDriveSlotRule rule = entry.rule;
                CrmTestDriveSlot newSlot = CrmTestDriveSlot.builder()
                        .dealershipCode(entry.dealershipCode)
                        .testDriveDate(entry.testDriveDate)
                        .slotCode(rule.getSlotCode())
                        .startTime(rule.getStartTime())
                        .endTime(rule.getEndTime())
                        .quota(entry.targetQuota == null ? rule.getQuota() : entry.targetQuota)
                        .bookedCount(0)
                        .version(0)
                        .source(TestDriveSlotSource.TEMPLATE)
                        .status(TestDriveSlotStatus.ENABLED)
                        .templateId(entry.templateId)
                        .ruleId(rule.getId())
                        .createdAt(now)
                        .updatedAt(now)
                        .build();
                int rows = slotRepository.insertIfAbsent(newSlot);
                if (rows > 0) {
                    created++;
                } else {
                    keep++;
                    actualAction = TestDriveSlotGenerationAction.KEEP;
                }
            } else if (entry.action == TestDriveSlotGenerationAction.RAISE_QUOTA) {
                int targetQuota = entry.targetQuota == null ? 0 : entry.targetQuota;
                int rows = slotRepository.raiseQuotaIfTemplate(entry.dealershipCode, entry.testDriveDate,
                        entry.rule.getSlotCode(), targetQuota, now);
                if (rows > 0) {
                    raised++;
                } else {
                    keep++;
                    actualAction = TestDriveSlotGenerationAction.KEEP;
                }
            }
            items.add(toItem(entry, actualAction));
        }
        return new DealershipOutcome(created, raised, keep, skipManual, noTemplate, items);
    }

    private CrmSlotGenerationItemView toItem(PlanEntry entry, TestDriveSlotGenerationAction action) {
        CrmTestDriveSlotRule rule = entry.rule;
        return CrmSlotGenerationItemView.builder()
                .dealershipCode(entry.dealershipCode)
                .testDriveDate(entry.testDriveDate)
                .slotCode(rule == null ? null : rule.getSlotCode())
                .startTime(rule == null ? null : CrmViewAssembler.formatTime(rule.getStartTime()))
                .endTime(rule == null ? null : CrmViewAssembler.formatTime(rule.getEndTime()))
                .action(action == null ? null : action.name())
                .currentQuota(entry.currentQuota)
                .targetQuota(entry.targetQuota)
                .bookedCount(entry.bookedCount)
                .templateId(entry.templateId)
                .ruleId(rule == null ? null : rule.getId())
                .build();
    }

    private int detailLimit() {
        int limit = properties.getSlotGeneration().getPreviewDetailLimit();
        return limit <= 0 ? 500 : limit;
    }

    private String slotKey(String dealershipCode, LocalDate date, String slotCode) {
        return dealershipCode + "|" + date + "|" + slotCode;
    }

    private static final class DealershipOutcome {
        private final int created;
        private final int raised;
        private final int keep;
        private final int skipManual;
        private final int noTemplate;
        private final List<CrmSlotGenerationItemView> items;

        private DealershipOutcome(int created, int raised, int keep, int skipManual,
                                  int noTemplate, List<CrmSlotGenerationItemView> items) {
            this.created = created;
            this.raised = raised;
            this.keep = keep;
            this.skipManual = skipManual;
            this.noTemplate = noTemplate;
            this.items = items;
        }
    }

    private static final class BatchScope {
        private final List<String> dealershipCodes;
        private final LocalDate startDate;
        private final LocalDate endDate;
        private final int dateCount;

        private BatchScope(List<String> dealershipCodes, LocalDate startDate, LocalDate endDate, int dateCount) {
            this.dealershipCodes = dealershipCodes;
            this.startDate = startDate;
            this.endDate = endDate;
            this.dateCount = dateCount;
        }
    }

    private static final class PlanEntry {
        private final String dealershipCode;
        private final LocalDate testDriveDate;
        private final CrmTestDriveSlotRule rule;
        private final CrmTestDriveSlot existing;
        private final TestDriveSlotGenerationAction action;
        private final Integer currentQuota;
        private final Integer targetQuota;
        private final Integer bookedCount;
        private final Long templateId;

        private PlanEntry(String dealershipCode, LocalDate testDriveDate, CrmTestDriveSlotRule rule,
                          CrmTestDriveSlot existing, TestDriveSlotGenerationAction action,
                          Integer currentQuota, Integer targetQuota, Integer bookedCount, Long templateId) {
            this.dealershipCode = dealershipCode;
            this.testDriveDate = testDriveDate;
            this.rule = rule;
            this.existing = existing;
            this.action = action;
            this.currentQuota = currentQuota;
            this.targetQuota = targetQuota;
            this.bookedCount = bookedCount;
            this.templateId = templateId;
        }
    }
}
