package net.hwyz.iov.cloud.mkt.crm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotTemplate;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotTemplateQuery;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 试驾时段排班模板仓储（领域定义，基础设施实现）。
 *
 * @author hwyz_leo
 */
public interface CrmTestDriveSlotTemplateRepository {

    /**
     * 新增模板
     *
     * @param template 模板
     */
    void insert(CrmTestDriveSlotTemplate template);

    /**
     * 更新模板
     *
     * @param template 模板
     * @return 影响行数
     */
    int update(CrmTestDriveSlotTemplate template);

    /**
     * 按主键查询
     *
     * @param id 主键
     * @return 模板
     */
    Optional<CrmTestDriveSlotTemplate> findById(Long id);

    /**
     * 按门店与星期查询（唯一键）
     *
     * @param dealershipCode 门店 code
     * @param weekday        星期 0..7
     * @return 模板
     */
    Optional<CrmTestDriveSlotTemplate> findByDealershipAndWeekday(String dealershipCode, Integer weekday);

    /**
     * 删除模板
     *
     * @param id 主键
     * @return 影响行数
     */
    int deleteById(Long id);

    /**
     * 分页查询（SQL 物理分页）
     *
     * @param query 查询条件
     * @return 分页结果
     */
    CrmPage<CrmTestDriveSlotTemplate> search(CrmTestDriveSlotTemplateQuery query);

    /**
     * 存在启用模板的门店 code 集合（去重，按 code 排序）
     *
     * @return 门店 code 列表
     */
    List<String> listEnabledDealershipCodes();

    /**
     * 按门店集合查询启用模板（批量加载，生成使用）
     *
     * @param dealershipCodes 门店 code 集合
     * @return 启用模板列表
     */
    List<CrmTestDriveSlotTemplate> listEnabledByDealershipCodes(Collection<String> dealershipCodes);

    /**
     * 按门店集合查询启用模板（兼容单门店与日期无关场景）
     *
     * @param dealershipCode 门店 code
     * @return 启用模板列表
     */
    List<CrmTestDriveSlotTemplate> listEnabledByDealership(String dealershipCode);

    /**
     * 查询某门店指定日期可用的启用模板（weekday=0 或与日期匹配）
     *
     * @param dealershipCode 门店 code
     * @param date           日期（UTC 业务日历）
     * @return 启用模板列表
     */
    default List<CrmTestDriveSlotTemplate> listEnabledApplicable(String dealershipCode, LocalDate date) {
        int dayOfWeek = date.getDayOfWeek().getValue();
        return listEnabledByDealership(dealershipCode).stream()
                .filter(template -> template.getStatus() == net.hwyz.iov.cloud.mkt.crm.service.common.enums
                        .TestDriveSlotTemplateStatus.ENABLED)
                .filter(template -> template.getWeekday() != null
                        && (template.getWeekday() == 0 || template.getWeekday() == dayOfWeek))
                .toList();
    }
}
