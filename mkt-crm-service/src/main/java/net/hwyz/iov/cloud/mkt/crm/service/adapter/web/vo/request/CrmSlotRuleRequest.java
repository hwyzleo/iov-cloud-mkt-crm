package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request;

import lombok.Data;

import java.time.LocalDate;

/**
 * 试驾时段规则配置请求。
 *
 * @author hwyz_leo
 */
@Data
public class CrmSlotRuleRequest {

    private String slotCode;

    private String startTime;

    private String endTime;

    private Integer quota;

    private LocalDate effectiveStartDate;

    private LocalDate effectiveEndDate;

    private String status;
}
