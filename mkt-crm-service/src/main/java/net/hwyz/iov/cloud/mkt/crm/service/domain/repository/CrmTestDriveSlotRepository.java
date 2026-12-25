package net.hwyz.iov.cloud.mkt.crm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotQuery;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 试驾时段配额仓储（领域定义，基础设施实现）。
 *
 * @author hwyz_leo
 */
public interface CrmTestDriveSlotRepository {

    /**
     * 新增时段配额
     *
     * @param slot 时段配额
     */
    void insert(CrmTestDriveSlot slot);

    /**
     * 幂等新增（唯一键冲突时不覆盖既有行）
     *
     * @param slot 时段配额
     * @return 实际影响行数（1 新增，0 已存在）
     */
    int insertIfAbsent(CrmTestDriveSlot slot);

    /**
     * 按主键查询
     *
     * @param id 主键
     * @return 时段配额
     */
    Optional<CrmTestDriveSlot> findById(Long id);

    /**
     * 按门店/日期/时段查询
     *
     * @param dealershipCode 门店 code
     * @param testDriveDate  试驾日期
     * @param slotCode       时段 code
     * @return 时段配额
     */
    Optional<CrmTestDriveSlot> findBySlot(String dealershipCode, LocalDate testDriveDate, String slotCode);

    /**
     * 原子扣减配额（booked_count < quota 才成功）
     *
     * @param dealershipCode 门店 code
     * @param testDriveDate  试驾日期
     * @param slotCode       时段 code
     * @param now            当前时间
     * @return 影响行数（0 表示配额已满或时段不存在）
     */
    int tryBook(String dealershipCode, LocalDate testDriveDate, String slotCode, Instant now);

    /**
     * 原子释放配额（booked_count > 0 才减少）
     *
     * @param dealershipCode 门店 code
     * @param testDriveDate  试驾日期
     * @param slotCode       时段 code
     * @param now            当前时间
     * @return 影响行数
     */
    int release(String dealershipCode, LocalDate testDriveDate, String slotCode, Instant now);

    /**
     * 乐观锁更新时段配额（配置变更，仅置 source，不改写状态/已预约数）
     *
     * @param slot            时段配额（新值）
     * @param expectedVersion 期望版本号
     * @return 影响行数
     */
    int updateWithVersion(CrmTestDriveSlot slot, int expectedVersion);

    /**
     * 条件调高模板生成时段配额（仅 TEMPLATE+ENABLED 且当前 quota < 目标值）
     *
     * @param dealershipCode 门店 code
     * @param testDriveDate  试驾日期
     * @param slotCode       时段 code
     * @param targetQuota    目标配额（不低于 booked_count）
     * @param now            当前时间
     * @return 影响行数
     */
    int raiseQuotaIfTemplate(String dealershipCode, LocalDate testDriveDate, String slotCode,
                             int targetQuota, Instant now);

    /**
     * 条件关闭时段（ENABLED + booked_count=0 + 乐观锁）
     *
     * @param id              主键
     * @param expectedVersion 期望版本号
     * @param now             当前时间
     * @return 影响行数
     */
    int closeIfEnabledNoBooking(Long id, int expectedVersion, Instant now);

    /**
     * 条件启用时段（CLOSED + 乐观锁）
     *
     * @param id              主键
     * @param expectedVersion 期望版本号
     * @param now             当前时间
     * @return 影响行数
     */
    int enableIfClosed(Long id, int expectedVersion, Instant now);

    /**
     * 条件调整配额并置手工来源（乐观锁，配额不低于 booked_count）
     *
     * @param id              主键
     * @param quota           目标配额
     * @param expectedVersion 期望版本号
     * @param now             当前时间
     * @return 影响行数
     */
    int adjustQuotaWithVersion(Long id, int quota, int expectedVersion, Instant now);

    /**
     * 删除时段配额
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
    CrmPage<CrmTestDriveSlot> search(CrmTestDriveSlotQuery query);

    /**
     * 查询某门店某日期的全部时段（按开始时间排序）
     *
     * @param dealershipCode 门店 code
     * @param testDriveDate  试驾日期
     * @return 时段列表
     */
    List<CrmTestDriveSlot> listByDealershipAndDate(String dealershipCode, LocalDate testDriveDate);

    /**
     * 查询某门店某日期启用状态的时段（按开始时间排序）
     *
     * @param dealershipCode 门店 code
     * @param testDriveDate  试驾日期
     * @return 启用时段列表
     */
    List<CrmTestDriveSlot> listEnabledByDealershipAndDate(String dealershipCode, LocalDate testDriveDate);

    /**
     * 批量查询门店集合在日期范围内的既有配额（生成使用）
     *
     * @param dealershipCodes 门店 code 集合
     * @param startDate       开始日期（含）
     * @param endDate         结束日期（含）
     * @return 既有配额列表
     */
    List<CrmTestDriveSlot> listByDealershipsAndDateRange(Collection<String> dealershipCodes,
                                                          LocalDate startDate, LocalDate endDate);
}
