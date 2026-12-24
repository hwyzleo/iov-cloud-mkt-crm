package net.hwyz.iov.cloud.mkt.crm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointment;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointmentQuery;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 试驾预约单仓储（领域定义，基础设施实现）。
 *
 * @author hwyz_leo
 */
public interface CrmTestDriveAppointmentRepository {

    /**
     * 新增预约单
     *
     * @param appointment 预约单
     */
    void insert(CrmTestDriveAppointment appointment);

    /**
     * 按预约单号查询
     *
     * @param appointmentNo 预约单号
     * @return 预约单
     */
    Optional<CrmTestDriveAppointment> findByAppointmentNo(String appointmentNo);

    /**
     * 查询重复的进行中预约单（同一用户/门店/车系/日期/时段）
     *
     * @param userId              用户标识
     * @param dealershipCode      门店 code
     * @param seriesCode          车系 code
     * @param testDriveDate       试驾日期
     * @param slotCode            时段 code
     * @param excludeAppointmentNo 排除的预约单号（改期时排除原单，可空）
     * @return 已存在的进行中预约单
     */
    Optional<CrmTestDriveAppointment> findActiveDuplicate(String userId, String dealershipCode,
                                                          String seriesCode, LocalDate testDriveDate,
                                                          String slotCode, String excludeAppointmentNo);

    /**
     * 分页查询（SQL 物理分页）
     *
     * @param query 查询条件
     * @return 分页结果
     */
    CrmPage<CrmTestDriveAppointment> search(CrmTestDriveAppointmentQuery query);

    /**
     * 乐观锁更新预约单
     *
     * @param appointment     预约单（新值）
     * @param expectedVersion 期望版本号
     * @return 影响行数（0 表示并发冲突或状态已变化）
     */
    int updateWithVersion(CrmTestDriveAppointment appointment, int expectedVersion);

    /**
     * 查询待发送试驾前提醒的预约单（已确认且未提醒）
     *
     * @param fromDate 起始试驾日期
     * @param toDate   截止试驾日期
     * @return 预约单列表
     */
    List<CrmTestDriveAppointment> findReminderCandidates(LocalDate fromDate, LocalDate toDate);

    /**
     * 标记试驾前提醒已发送（先到先得，避免并发重复发送）
     *
     * @param appointmentNo   预约单号
     * @param expectedVersion 期望版本号
     * @param now             当前时间
     * @return 影响行数
     */
    int markReminderSent(String appointmentNo, int expectedVersion, Instant now);
}
