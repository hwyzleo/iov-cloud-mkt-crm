package net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 试驾时段模板配置命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmSlotTemplateCmd {

    private Long id;

    private String operator;

    private String dealershipCode;

    private Integer weekday;

    private String templateName;

    private String status;

    private String remark;
}
