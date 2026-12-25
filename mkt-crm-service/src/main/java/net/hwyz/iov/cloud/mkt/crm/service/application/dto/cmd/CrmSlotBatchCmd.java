package net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * 试驾时段批量预览/生成命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmSlotBatchCmd {

    private String operator;

    private Boolean allDealerships;

    private List<String> dealershipCodes;

    private LocalDate startDate;

    private LocalDate endDate;
}
