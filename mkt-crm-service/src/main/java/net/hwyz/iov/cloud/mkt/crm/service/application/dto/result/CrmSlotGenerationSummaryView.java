package net.hwyz.iov.cloud.mkt.crm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 试驾时段批量预览汇总。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmSlotGenerationSummaryView {

    private Integer dealershipCount;

    private Integer dateCount;

    private Integer createCount;

    private Integer raiseQuotaCount;

    private Integer keepCount;

    private Integer skipManualCount;

    private Integer noTemplateCount;
}
