package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import net.hwyz.iov.cloud.framework.mysql.typehandler.UtcInstantTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 试驾时段配额持久化对象。
 *
 * @author hwyz_leo
 */
@Data
@TableName("crm_test_drive_slot")
public class CrmTestDriveSlotPo implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("dealership_code")
    private String dealershipCode;

    @TableField("test_drive_date")
    private LocalDate testDriveDate;

    @TableField("slot_code")
    private String slotCode;

    @TableField("start_time")
    private LocalTime startTime;

    @TableField("end_time")
    private LocalTime endTime;

    @TableField("quota")
    private Integer quota;

    @TableField("booked_count")
    private Integer bookedCount;

    @TableField("version")
    private Integer version;

    @TableField("source")
    private String source;

    @TableField("status")
    private String status;

    @TableField("template_id")
    private Long templateId;

    @TableField("rule_id")
    private Long ruleId;

    @TableField(value = "created_at", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant createdAt;

    @TableField(value = "updated_at", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant updatedAt;
}
