package net.hwyz.iov.cloud.mkt.crm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotRule;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 试驾时段规则仓储（领域定义，基础设施实现）。
 *
 * @author hwyz_leo
 */
public interface CrmTestDriveSlotRuleRepository {

    /**
     * 新增规则
     *
     * @param rule 规则
     */
    void insert(CrmTestDriveSlotRule rule);

    /**
     * 更新规则
     *
     * @param rule 规则
     * @return 影响行数
     */
    int update(CrmTestDriveSlotRule rule);

    /**
     * 按主键查询
     *
     * @param id 主键
     * @return 规则
     */
    Optional<CrmTestDriveSlotRule> findById(Long id);

    /**
     * 按模板与时段编码查询（唯一键）
     *
     * @param templateId 模板主键
     * @param slotCode   时段编码
     * @return 规则
     */
    Optional<CrmTestDriveSlotRule> findByTemplateAndSlotCode(Long templateId, String slotCode);

    /**
     * 查询模板下全部规则（按开始时间、主键排序）
     *
     * @param templateId 模板主键
     * @return 规则列表
     */
    List<CrmTestDriveSlotRule> listByTemplateId(Long templateId);

    /**
     * 批量查询模板集合下的启用规则
     *
     * @param templateIds 模板主键集合
     * @return 启用规则列表
     */
    List<CrmTestDriveSlotRule> listEnabledByTemplateIds(Collection<Long> templateIds);

    /**
     * 统计模板下规则数量
     *
     * @param templateId 模板主键
     * @return 规则数量
     */
    long countByTemplateId(Long templateId);

    /**
     * 删除模板下全部规则
     *
     * @param templateId 模板主键
     * @return 影响行数
     */
    int deleteByTemplateId(Long templateId);

    /**
     * 删除规则
     *
     * @param id 主键
     * @return 影响行数
     */
    int deleteById(Long id);
}
