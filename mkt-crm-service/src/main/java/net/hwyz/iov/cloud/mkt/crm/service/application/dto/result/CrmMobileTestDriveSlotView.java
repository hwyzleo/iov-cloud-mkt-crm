package net.hwyz.iov.cloud.mkt.crm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 手机端试驾时段配额视图（不含来源/状态/模板等内部字段）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmMobileTestDriveSlotView {

    private Long id;

    private String dealershipCode;

    private LocalDate testDriveDate;

    private String slotCode;

    private String startTime;

    private String endTime;

    private Integer quota;

    private Integer bookedCount;

    private Integer remainingCount;
}
