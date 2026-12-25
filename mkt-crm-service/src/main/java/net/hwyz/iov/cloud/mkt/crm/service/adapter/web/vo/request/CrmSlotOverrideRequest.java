package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request;

import lombok.Data;

import java.time.LocalDate;

/**
 * 试驾时段例外覆盖请求。
 *
 * @author hwyz_leo
 */
@Data
public class CrmSlotOverrideRequest {

    private String dealershipCode;

    private LocalDate testDriveDate;

    private String slotCode;

    private String action;

    private String startTime;

    private String endTime;

    private Integer quota;

    private String remark;
}
