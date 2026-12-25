package net.hwyz.iov.cloud.mkt.crm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 试驾时段批量/滚动生成响应（统计按实际影响行数累计）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmSlotGenerationResultView {

    private Integer createdCount;

    private Integer raisedQuotaCount;

    private Integer keepCount;

    private Integer skipManualCount;

    private Integer noTemplateCount;

    private Integer failedCount;

    private List<CrmSlotGenerationItemView> items;

    private Boolean truncated;
}
