package net.hwyz.iov.cloud.mkt.crm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 试驾时段模板视图（列表/创建/更新，不含规则明细）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmSlotTemplateView {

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
}
