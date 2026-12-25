package net.hwyz.iov.cloud.mkt.crm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 试驾时段生成预览/生成明细项。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmSlotGenerationItemView {

    private String dealershipCode;

    private LocalDate testDriveDate;

    private String slotCode;

    private String startTime;

    private String endTime;

    private String action;

    private Integer currentQuota;

    private Integer targetQuota;

    private Integer bookedCount;

    private Long templateId;

    private Long ruleId;
}
