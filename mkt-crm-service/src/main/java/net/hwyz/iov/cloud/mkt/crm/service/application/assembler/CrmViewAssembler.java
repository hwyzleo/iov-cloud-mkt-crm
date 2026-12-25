package net.hwyz.iov.cloud.mkt.crm.service.application.assembler;

import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmDealershipView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmMobileTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotRuleView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotTemplateDetailView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotTemplateView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveVehicleView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmVehicleSeriesView;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotSource;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotStatus;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmDealershipRef;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointment;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotRule;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotTemplate;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveVehicle;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmVehicleSeriesRef;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 应用层显式转换（领域模型 → 视图）。
 *
 * @author hwyz_leo
 */
public final class CrmViewAssembler {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private CrmViewAssembler() {
    }

    public static String formatTime(LocalTime time) {
        return time == null ? null : time.format(HH_MM);
    }

    public static CrmTestDriveAppointmentView toView(CrmTestDriveAppointment domain) {
        return toView(domain, domain == null ? null : domain.getDealershipCode(),
                domain == null ? null : domain.getSeriesCode(),
                domain == null ? null : domain.getSlotCode());
    }

    public static CrmTestDriveAppointmentView toView(CrmTestDriveAppointment domain,
                                                     String dealershipName, String seriesName, String slotTime) {
        if (domain == null) {
            return null;
        }
        return CrmTestDriveAppointmentView.builder()
                .appointmentNo(domain.getAppointmentNo())
                .userId(domain.getUserId())
                .userName(domain.getUserName())
                .phone(domain.getPhone())
                .seriesCode(domain.getSeriesCode())
                .seriesName(seriesName)
                .dealershipCode(domain.getDealershipCode())
                .dealershipName(dealershipName)
                .testDriveDate(domain.getTestDriveDate())
                .slotCode(domain.getSlotCode())
                .slotTime(slotTime)
                .status(domain.getStatus() == null ? null : domain.getStatus().name())
                .salesStaffId(domain.getSalesStaffId())
                .remark(domain.getRemark())
                .hasLicense(domain.getHasLicense())
                .originAppointmentNo(domain.getOriginAppointmentNo())
                .cancelReason(domain.getCancelReason())
                .reminderSent(domain.getReminderSent())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .build();
    }

    public static CrmTestDriveVehicleView toView(CrmTestDriveVehicle domain) {
        if (domain == null) {
            return null;
        }
        return CrmTestDriveVehicleView.builder()
                .id(domain.getId())
                .dealershipCode(domain.getDealershipCode())
                .seriesCode(domain.getSeriesCode())
                .vin(domain.getVin())
                .status(domain.getStatus() == null ? null : domain.getStatus().name())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .build();
    }

    public static CrmTestDriveSlotView toView(CrmTestDriveSlot domain) {
        if (domain == null) {
            return null;
        }
        return CrmTestDriveSlotView.builder()
                .id(domain.getId())
                .dealershipCode(domain.getDealershipCode())
                .testDriveDate(domain.getTestDriveDate())
                .slotCode(domain.getSlotCode())
                .startTime(formatTime(domain.getStartTime()))
                .endTime(formatTime(domain.getEndTime()))
                .quota(domain.getQuota())
                .bookedCount(domain.getBookedCount())
                .remainingCount(domain.remaining())
                .source(domain.getSource() == null
                        ? TestDriveSlotSource.MANUAL.name() : domain.getSource().name())
                .status(domain.getStatus() == null
                        ? TestDriveSlotStatus.ENABLED.name() : domain.getStatus().name())
                .templateId(domain.getTemplateId())
                .ruleId(domain.getRuleId())
                .build();
    }

    public static CrmMobileTestDriveSlotView toMobileView(CrmTestDriveSlot domain) {
        if (domain == null) {
            return null;
        }
        return CrmMobileTestDriveSlotView.builder()
                .id(domain.getId())
                .dealershipCode(domain.getDealershipCode())
                .testDriveDate(domain.getTestDriveDate())
                .slotCode(domain.getSlotCode())
                .startTime(formatTime(domain.getStartTime()))
                .endTime(formatTime(domain.getEndTime()))
                .quota(domain.getQuota())
                .bookedCount(domain.getBookedCount())
                .remainingCount(domain.remaining())
                .build();
    }

    public static CrmSlotTemplateView toView(CrmTestDriveSlotTemplate domain, long ruleCount) {
        if (domain == null) {
            return null;
        }
        return CrmSlotTemplateView.builder()
                .id(domain.getId())
                .dealershipCode(domain.getDealershipCode())
                .weekday(domain.getWeekday())
                .templateName(domain.getTemplateName())
                .status(domain.getStatus() == null ? null : domain.getStatus().name())
                .remark(domain.getRemark())
                .ruleCount(ruleCount)
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .build();
    }

    public static CrmSlotTemplateDetailView toDetailView(CrmTestDriveSlotTemplate domain,
                                                         List<CrmTestDriveSlotRule> rules) {
        if (domain == null) {
            return null;
        }
        List<CrmSlotRuleView> ruleViews = rules == null ? List.of()
                : rules.stream().map(CrmViewAssembler::toView).collect(Collectors.toList());
        return CrmSlotTemplateDetailView.builder()
                .id(domain.getId())
                .dealershipCode(domain.getDealershipCode())
                .weekday(domain.getWeekday())
                .templateName(domain.getTemplateName())
                .status(domain.getStatus() == null ? null : domain.getStatus().name())
                .remark(domain.getRemark())
                .ruleCount((long) ruleViews.size())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .rules(ruleViews)
                .build();
    }

    public static CrmSlotRuleView toView(CrmTestDriveSlotRule domain) {
        if (domain == null) {
            return null;
        }
        return CrmSlotRuleView.builder()
                .id(domain.getId())
                .templateId(domain.getTemplateId())
                .slotCode(domain.getSlotCode())
                .startTime(formatTime(domain.getStartTime()))
                .endTime(formatTime(domain.getEndTime()))
                .quota(domain.getQuota())
                .effectiveStartDate(domain.getEffectiveStartDate())
                .effectiveEndDate(domain.getEffectiveEndDate())
                .status(domain.getStatus() == null ? null : domain.getStatus().name())
                .build();
    }

    public static CrmDealershipView toView(CrmDealershipRef domain) {
        if (domain == null) {
            return null;
        }
        return CrmDealershipView.builder()
                .code(domain.getCode())
                .name(domain.getName())
                .address(domain.getAddress())
                .build();
    }

    public static CrmVehicleSeriesView toView(CrmVehicleSeriesRef domain) {
        if (domain == null) {
            return null;
        }
        return CrmVehicleSeriesView.builder()
                .code(domain.getCode())
                .name(domain.getName())
                .build();
    }
}
