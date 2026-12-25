package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.po.CrmTestDriveSlotPo;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.Instant;
import java.time.LocalDate;

/**
 * 试驾时段配额 Mapper。
 *
 * @author hwyz_leo
 */
@Mapper
public interface CrmTestDriveSlotMapper extends BaseMapper<CrmTestDriveSlotPo> {

    /**
     * 幂等新增（唯一键冲突时不覆盖既有行，不吞其它错误）
     *
     * @param po 持久化对象
     * @return 影响行数（1 新增，0 已存在）
     */
    @Insert("INSERT INTO crm_test_drive_slot "
            + "(dealership_code, test_drive_date, slot_code, start_time, end_time, quota, booked_count, "
            + "version, source, status, template_id, rule_id, created_at, updated_at) "
            + "VALUES (#{dealershipCode}, #{testDriveDate}, #{slotCode}, #{startTime}, #{endTime}, #{quota}, "
            + "#{bookedCount}, #{version}, #{source}, #{status}, #{templateId,jdbcType=BIGINT}, #{ruleId,jdbcType=BIGINT}, "
            + "#{createdAt,jdbcType=TIMESTAMP,typeHandler=net.hwyz.iov.cloud.framework.mysql.typehandler.UtcInstantTypeHandler}, "
            + "#{updatedAt,jdbcType=TIMESTAMP,typeHandler=net.hwyz.iov.cloud.framework.mysql.typehandler.UtcInstantTypeHandler}) "
            + "ON DUPLICATE KEY UPDATE id = id")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertIfAbsent(CrmTestDriveSlotPo po);

    /**
     * 条件调高模板生成时段配额（不低于 booked_count，不修改 booked_count）
     *
     * @param dealershipCode 门店 code
     * @param testDriveDate  试驾日期
     * @param slotCode       时段 code
     * @param targetQuota    目标配额
     * @param now            当前时间
     * @return 影响行数
     */
    @Update("UPDATE crm_test_drive_slot "
            + "SET quota = GREATEST(quota, #{targetQuota}, booked_count), "
            + "version = version + 1, "
            + "updated_at = #{now,jdbcType=TIMESTAMP,typeHandler=net.hwyz.iov.cloud.framework.mysql.typehandler.UtcInstantTypeHandler} "
            + "WHERE dealership_code = #{dealershipCode} "
            + "AND test_drive_date = #{testDriveDate} "
            + "AND slot_code = #{slotCode} "
            + "AND source = 'TEMPLATE' "
            + "AND status = 'ENABLED' "
            + "AND quota < #{targetQuota}")
    int raiseQuotaIfTemplate(@Param("dealershipCode") String dealershipCode,
                             @Param("testDriveDate") LocalDate testDriveDate,
                             @Param("slotCode") String slotCode,
                             @Param("targetQuota") int targetQuota,
                             @Param("now") Instant now);

    /**
     * 条件关闭时段（当前 ENABLED 且无预约且版本匹配）
     *
     * @param id              主键
     * @param expectedVersion 期望版本号
     * @param now             当前时间
     * @return 影响行数
     */
    @Update("UPDATE crm_test_drive_slot "
            + "SET status = 'CLOSED', source = 'MANUAL', version = version + 1, "
            + "updated_at = #{now,jdbcType=TIMESTAMP,typeHandler=net.hwyz.iov.cloud.framework.mysql.typehandler.UtcInstantTypeHandler} "
            + "WHERE id = #{id} AND status = 'ENABLED' AND booked_count = 0 AND version = #{expectedVersion}")
    int closeIfEnabledNoBooking(@Param("id") Long id,
                                @Param("expectedVersion") int expectedVersion,
                                @Param("now") Instant now);

    /**
     * 条件启用时段（当前 CLOSED 且版本匹配）
     *
     * @param id              主键
     * @param expectedVersion 期望版本号
     * @param now             当前时间
     * @return 影响行数
     */
    @Update("UPDATE crm_test_drive_slot "
            + "SET status = 'ENABLED', source = 'MANUAL', version = version + 1, "
            + "updated_at = #{now,jdbcType=TIMESTAMP,typeHandler=net.hwyz.iov.cloud.framework.mysql.typehandler.UtcInstantTypeHandler} "
            + "WHERE id = #{id} AND status = 'CLOSED' AND version = #{expectedVersion}")
    int enableIfClosed(@Param("id") Long id,
                       @Param("expectedVersion") int expectedVersion,
                       @Param("now") Instant now);

    /**
     * 条件调整配额并置手工来源（版本匹配且配额不低于已预约数）
     *
     * @param id              主键
     * @param quota           目标配额
     * @param expectedVersion 期望版本号
     * @param now             当前时间
     * @return 影响行数
     */
    @Update("UPDATE crm_test_drive_slot "
            + "SET quota = #{quota}, source = 'MANUAL', version = version + 1, "
            + "updated_at = #{now,jdbcType=TIMESTAMP,typeHandler=net.hwyz.iov.cloud.framework.mysql.typehandler.UtcInstantTypeHandler} "
            + "WHERE id = #{id} AND version = #{expectedVersion} AND booked_count <= #{quota}")
    int adjustQuotaWithVersion(@Param("id") Long id,
                               @Param("quota") int quota,
                               @Param("expectedVersion") int expectedVersion,
                               @Param("now") Instant now);
}
