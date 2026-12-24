package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.converter;

import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveAppointmentStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveVehicleStatus;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointment;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveVehicle;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.po.CrmTestDriveAppointmentPo;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.po.CrmTestDriveSlotPo;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.po.CrmTestDriveVehiclePo;

/**
 * 预约试驾领域对象与持久化对象显式转换。
 *
 * @author hwyz_leo
 */
public final class CrmConverter {

    private CrmConverter() {
    }

    public static CrmTestDriveAppointmentPo fromDomain(CrmTestDriveAppointment domain) {
        CrmTestDriveAppointmentPo po = new CrmTestDriveAppointmentPo();
        po.setId(domain.getId());
        po.setAppointmentNo(domain.getAppointmentNo());
        po.setUserId(domain.getUserId());
        po.setUserName(domain.getUserName());
        po.setPhone(domain.getPhone());
        po.setSeriesCode(domain.getSeriesCode());
        po.setDealershipCode(domain.getDealershipCode());
        po.setTestDriveDate(domain.getTestDriveDate());
        po.setSlotCode(domain.getSlotCode());
        po.setStatus(domain.getStatus() == null ? null : domain.getStatus().name());
        po.setSalesStaffId(domain.getSalesStaffId());
        po.setRemark(domain.getRemark());
        po.setHasLicense(Boolean.TRUE.equals(domain.getHasLicense()) ? 1 : 0);
        po.setOriginAppointmentNo(domain.getOriginAppointmentNo());
        po.setCancelReason(domain.getCancelReason());
        po.setReminderSent(Boolean.TRUE.equals(domain.getReminderSent()) ? 1 : 0);
        po.setVersion(domain.getVersion() == null ? 0 : domain.getVersion());
        po.setCreatedAt(domain.getCreatedAt());
        po.setUpdatedAt(domain.getUpdatedAt());
        return po;
    }

    public static CrmTestDriveAppointment toDomain(CrmTestDriveAppointmentPo po) {
        return CrmTestDriveAppointment.builder()
                .id(po.getId())
                .appointmentNo(po.getAppointmentNo())
                .userId(po.getUserId())
                .userName(po.getUserName())
                .phone(po.getPhone())
                .seriesCode(po.getSeriesCode())
                .dealershipCode(po.getDealershipCode())
                .testDriveDate(po.getTestDriveDate())
                .slotCode(po.getSlotCode())
                .status(po.getStatus() == null ? null : TestDriveAppointmentStatus.valueOf(po.getStatus()))
                .salesStaffId(po.getSalesStaffId())
                .remark(po.getRemark())
                .hasLicense(po.getHasLicense() != null && po.getHasLicense() == 1)
                .originAppointmentNo(po.getOriginAppointmentNo())
                .cancelReason(po.getCancelReason())
                .reminderSent(po.getReminderSent() != null && po.getReminderSent() == 1)
                .version(po.getVersion() == null ? 0 : po.getVersion())
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .build();
    }

    public static CrmTestDriveVehiclePo fromDomain(CrmTestDriveVehicle domain) {
        CrmTestDriveVehiclePo po = new CrmTestDriveVehiclePo();
        po.setId(domain.getId());
        po.setDealershipCode(domain.getDealershipCode());
        po.setSeriesCode(domain.getSeriesCode());
        po.setVin(domain.getVin() == null ? "" : domain.getVin());
        po.setStatus(domain.getStatus() == null ? null : domain.getStatus().name());
        po.setCreatedAt(domain.getCreatedAt());
        po.setUpdatedAt(domain.getUpdatedAt());
        return po;
    }

    public static CrmTestDriveVehicle toDomain(CrmTestDriveVehiclePo po) {
        return CrmTestDriveVehicle.builder()
                .id(po.getId())
                .dealershipCode(po.getDealershipCode())
                .seriesCode(po.getSeriesCode())
                .vin(po.getVin() == null ? "" : po.getVin())
                .status(po.getStatus() == null ? null : TestDriveVehicleStatus.valueOf(po.getStatus()))
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .build();
    }

    public static CrmTestDriveSlotPo fromDomain(CrmTestDriveSlot domain) {
        CrmTestDriveSlotPo po = new CrmTestDriveSlotPo();
        po.setId(domain.getId());
        po.setDealershipCode(domain.getDealershipCode());
        po.setTestDriveDate(domain.getTestDriveDate());
        po.setSlotCode(domain.getSlotCode());
        po.setStartTime(domain.getStartTime());
        po.setEndTime(domain.getEndTime());
        po.setQuota(domain.getQuota());
        po.setBookedCount(domain.getBookedCount() == null ? 0 : domain.getBookedCount());
        po.setVersion(domain.getVersion() == null ? 0 : domain.getVersion());
        po.setCreatedAt(domain.getCreatedAt());
        po.setUpdatedAt(domain.getUpdatedAt());
        return po;
    }

    public static CrmTestDriveSlot toDomain(CrmTestDriveSlotPo po) {
        return CrmTestDriveSlot.builder()
                .id(po.getId())
                .dealershipCode(po.getDealershipCode())
                .testDriveDate(po.getTestDriveDate())
                .slotCode(po.getSlotCode())
                .startTime(po.getStartTime())
                .endTime(po.getEndTime())
                .quota(po.getQuota() == null ? 0 : po.getQuota())
                .bookedCount(po.getBookedCount() == null ? 0 : po.getBookedCount())
                .version(po.getVersion() == null ? 0 : po.getVersion())
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .build();
    }
}
