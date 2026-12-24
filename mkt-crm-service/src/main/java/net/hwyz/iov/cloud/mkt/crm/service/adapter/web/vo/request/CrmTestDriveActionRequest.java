package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request;

import lombok.Data;

/**
 * 预约单动作请求（确认分配销售顾问 / 取消原因）。
 *
 * @author hwyz_leo
 */
@Data
public class CrmTestDriveActionRequest {

    private String salesStaffId;

    private String cancelReason;
}
