package net.hwyz.iov.cloud.mkt.crm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

/**
 * 试驾时段模板详情视图（含规则列表）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmSlotTemplateDetailView {

    private Long id;

    private String dealershipCode;

    /**
     * 星期：0=每天，1..7=周一..周日
     */
    private Integer weekday;

    private String templateName;

    private String status;

    private String remark;

    private Long ruleCount;

    private Instant createdAt;

    private Instant updatedAt;

    private List<CrmSlotRuleView> rules;
}
