package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request;

import lombok.Data;

import java.time.LocalDate;

/**
 * 改期请求。
 *
 * @author hwyz_leo
 */
@Data
public class CrmTestDriveRescheduleRequest {

    private LocalDate testDriveDate;

    private String slotCode;

    private String remark;
}
