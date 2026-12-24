package net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 预约单状态动作命令（确认/完成/爽约/取消）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveActionCmd {

    private String operator;

    private String appointmentNo;

    private String salesStaffId;

    private String cancelReason;
}
