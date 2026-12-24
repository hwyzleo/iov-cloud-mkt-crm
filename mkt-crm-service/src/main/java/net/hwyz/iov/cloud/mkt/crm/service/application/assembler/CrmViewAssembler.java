package net.hwyz.iov.cloud.mkt.crm.service.application.assembler;

import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmDealershipView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveVehicleView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmVehicleSeriesView;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmDealershipRef;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointment;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveVehicle;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmVehicleSeriesRef;

/**
 * 应用层显式转换（领域模型 → 视图）。
 *
 * @author hwyz_leo
 */
public final class CrmViewAssembler {

    private CrmViewAssembler() {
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
                .startTime(domain.getStartTime() == null ? null : domain.getStartTime().toString())
                .endTime(domain.getEndTime() == null ? null : domain.getEndTime().toString())
                .quota(domain.getQuota())
                .bookedCount(domain.getBookedCount())
                .remainingCount(domain.remaining())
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
