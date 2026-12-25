package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request;

import lombok.Data;

/**
 * 试驾时段模板配置请求。
 *
 * @author hwyz_leo
 */
@Data
public class CrmSlotTemplateRequest {

    private String dealershipCode;

    private Integer weekday;

    private String templateName;

    private String status;

    private String remark;
}
