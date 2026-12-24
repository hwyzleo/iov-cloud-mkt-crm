package net.hwyz.iov.cloud.mkt.crm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 门店主数据只读引用（EDD-ORG）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmDealershipRef {

    private String code;

    private String name;

    private String address;
}
