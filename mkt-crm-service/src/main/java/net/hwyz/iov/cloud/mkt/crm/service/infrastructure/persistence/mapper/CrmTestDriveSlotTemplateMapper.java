package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.po.CrmTestDriveSlotTemplatePo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 试驾时段排班模板 Mapper。
 *
 * @author hwyz_leo
 */
@Mapper
public interface CrmTestDriveSlotTemplateMapper extends BaseMapper<CrmTestDriveSlotTemplatePo> {

    /**
     * 查询存在启用模板的门店 code（去重排序）
     *
     * @return 门店 code 列表
     */
    @Select("SELECT DISTINCT dealership_code FROM crm_test_drive_slot_template "
            + "WHERE status = 'ENABLED' ORDER BY dealership_code")
    List<String> selectEnabledDealershipCodes();
}
