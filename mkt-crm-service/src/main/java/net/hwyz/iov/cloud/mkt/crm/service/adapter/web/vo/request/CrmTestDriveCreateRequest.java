package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request;

import lombok.Data;

import java.time.LocalDate;

/**
 * 创建试驾预约请求。
 *
 * @author hwyz_leo
 */
@Data
public class CrmTestDriveCreateRequest {

    private String userName;

    private String phone;

    private String seriesCode;

    private String dealershipCode;

    private LocalDate testDriveDate;

    private String slotCode;

    private String remark;

    private Boolean hasLicense;
}
