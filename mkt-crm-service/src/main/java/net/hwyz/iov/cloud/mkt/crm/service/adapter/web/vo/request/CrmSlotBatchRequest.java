package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 试驾时段批量预览/生成请求。
 *
 * @author hwyz_leo
 */
@Data
public class CrmSlotBatchRequest {

    private Boolean allDealerships;

    private List<String> dealershipCodes;

    private LocalDate startDate;

    private LocalDate endDate;
}
