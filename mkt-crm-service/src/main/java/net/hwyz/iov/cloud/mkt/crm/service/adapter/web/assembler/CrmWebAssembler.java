package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.assembler;

import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveActionRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveCreateRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveRescheduleRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveSlotRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveVehicleRequest;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveActionCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveCreateCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveRescheduleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveSlotCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveVehicleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import org.springframework.util.StringUtils;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/**
 * Web 层显式转换（请求 VO → 应用命令）。
 *
 * @author hwyz_leo
 */
public final class CrmWebAssembler {

    private CrmWebAssembler() {
    }

    public static CrmTestDriveCreateCmd toCreateCmd(CrmTestDriveCreateRequest request, String userId) {
        return CrmTestDriveCreateCmd.builder()
                .userId(userId)
                .userName(request.getUserName())
                .phone(request.getPhone())
                .seriesCode(request.getSeriesCode())
                .dealershipCode(request.getDealershipCode())
                .testDriveDate(request.getTestDriveDate())
                .slotCode(request.getSlotCode())
                .remark(request.getRemark())
                .hasLicense(request.getHasLicense())
                .build();
    }

    public static CrmTestDriveRescheduleCmd toRescheduleCmd(String appointmentNo,
                                                              CrmTestDriveRescheduleRequest request,
                                                              String userId) {
        return CrmTestDriveRescheduleCmd.builder()
                .userId(userId)
                .appointmentNo(appointmentNo)
                .testDriveDate(request.getTestDriveDate())
                .slotCode(request.getSlotCode())
                .remark(request.getRemark())
                .dealershipCode(request.getDealershipCode())
                .seriesCode(request.getSeriesCode())
                .build();
    }

    public static CrmTestDriveActionCmd toActionCmd(String appointmentNo,
                                                      CrmTestDriveActionRequest request,
                                                      String operator) {
        CrmTestDriveActionRequest body = request == null ? new CrmTestDriveActionRequest() : request;
        return CrmTestDriveActionCmd.builder()
                .operator(operator)
                .appointmentNo(appointmentNo)
                .salesStaffId(body.getSalesStaffId())
                .cancelReason(body.getCancelReason())
                .build();
    }

    public static CrmTestDriveVehicleCmd toVehicleCmd(Long id, CrmTestDriveVehicleRequest request,
                                                       String operator) {
        return CrmTestDriveVehicleCmd.builder()
                .id(id)
                .operator(operator)
                .dealershipCode(request.getDealershipCode())
                .seriesCode(request.getSeriesCode())
                .vin(request.getVin())
                .status(request.getStatus())
                .build();
    }

    public static CrmTestDriveSlotCmd toSlotCmd(Long id, CrmTestDriveSlotRequest request, String operator) {
        return CrmTestDriveSlotCmd.builder()
                .id(id)
                .operator(operator)
                .dealershipCode(request.getDealershipCode())
                .testDriveDate(request.getTestDriveDate())
                .slotCode(request.getSlotCode())
                .startTime(parseTime(request.getStartTime(), "startTime"))
                .endTime(parseTime(request.getEndTime(), "endTime"))
                .quota(request.getQuota())
                .build();
    }

    private static LocalTime parseTime(String raw, String field) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        try {
            return LocalTime.parse(raw.trim());
        } catch (DateTimeParseException exception) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT,
                    field + " 时间格式不合法（需 HH:mm 或 HH:mm:ss）");
        }
    }
}
