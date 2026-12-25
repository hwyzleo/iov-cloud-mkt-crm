package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.assembler;

import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveActionRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveCreateRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveRescheduleRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveSlotRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveVehicleRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmSlotBatchRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmSlotOverrideRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmSlotRollRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmSlotRuleRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmSlotTemplateRequest;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveActionCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveCreateCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveRescheduleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveSlotCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveVehicleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotBatchCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotOverrideCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotRollCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotRuleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmSlotTemplateCmd;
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

    public static CrmSlotTemplateCmd toSlotTemplateCmd(Long id, CrmSlotTemplateRequest request, String operator) {
        CrmSlotTemplateRequest body = request == null ? new CrmSlotTemplateRequest() : request;
        return CrmSlotTemplateCmd.builder()
                .id(id)
                .operator(operator)
                .dealershipCode(body.getDealershipCode())
                .weekday(body.getWeekday())
                .templateName(body.getTemplateName())
                .status(body.getStatus())
                .remark(body.getRemark())
                .build();
    }

    public static CrmSlotRuleCmd toSlotRuleCmd(Long id, CrmSlotRuleRequest request, String operator) {
        CrmSlotRuleRequest body = request == null ? new CrmSlotRuleRequest() : request;
        return CrmSlotRuleCmd.builder()
                .id(id)
                .operator(operator)
                .slotCode(body.getSlotCode())
                .startTime(parseTime(body.getStartTime(), "startTime"))
                .endTime(parseTime(body.getEndTime(), "endTime"))
                .quota(body.getQuota())
                .effectiveStartDate(body.getEffectiveStartDate())
                .effectiveEndDate(body.getEffectiveEndDate())
                .status(body.getStatus())
                .build();
    }

    public static CrmSlotBatchCmd toSlotBatchCmd(CrmSlotBatchRequest request, String operator) {
        CrmSlotBatchRequest body = request == null ? new CrmSlotBatchRequest() : request;
        return CrmSlotBatchCmd.builder()
                .operator(operator)
                .allDealerships(body.getAllDealerships())
                .dealershipCodes(body.getDealershipCodes())
                .startDate(body.getStartDate())
                .endDate(body.getEndDate())
                .build();
    }

    public static CrmSlotRollCmd toSlotRollCmd(CrmSlotRollRequest request, String operator) {
        CrmSlotRollRequest body = request == null ? new CrmSlotRollRequest() : request;
        return CrmSlotRollCmd.builder()
                .operator(operator)
                .days(body.getDays())
                .build();
    }

    public static CrmSlotOverrideCmd toSlotOverrideCmd(CrmSlotOverrideRequest request, String operator) {
        CrmSlotOverrideRequest body = request == null ? new CrmSlotOverrideRequest() : request;
        return CrmSlotOverrideCmd.builder()
                .operator(operator)
                .dealershipCode(body.getDealershipCode())
                .testDriveDate(body.getTestDriveDate())
                .slotCode(body.getSlotCode())
                .action(body.getAction())
                .startTime(parseTime(body.getStartTime(), "startTime"))
                .endTime(parseTime(body.getEndTime(), "endTime"))
                .quota(body.getQuota())
                .remark(body.getRemark())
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
