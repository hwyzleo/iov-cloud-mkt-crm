package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.LocalDate;

/**
 * 试驾时段配额配置请求。
 *
 * @author hwyz_leo
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CrmTestDriveSlotRequest {

    private String dealershipCode;

    private LocalDate testDriveDate;

    private String slotCode;

    private String startTime;

    private String endTime;

    private Integer quota;
}
