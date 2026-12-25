package net.hwyz.iov.cloud.mkt.crm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 试驾时段配额视图。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmTestDriveSlotView {

    private Long id;

    private String dealershipCode;

    private LocalDate testDriveDate;

    private String slotCode;

    private String startTime;

    private String endTime;

    private Integer quota;

    private Integer bookedCount;

    private Integer remainingCount;

    /**
     * 来源：MANUAL 手工/例外，TEMPLATE 模板生成
     */
    private String source;

    /**
     * 状态：ENABLED 启用，CLOSED 关闭
     */
    private String status;

    /**
     * 来源模板主键
     */
    private Long templateId;

    /**
     * 来源规则主键
     */
    private Long ruleId;
}
