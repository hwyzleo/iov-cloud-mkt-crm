package net.hwyz.iov.cloud.mkt.crm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 试驾时段批量预览响应。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmSlotGenerationPreviewView {

    private CrmSlotGenerationSummaryView summary;

    private List<CrmSlotGenerationItemView> items;

    private Boolean truncated;
}
