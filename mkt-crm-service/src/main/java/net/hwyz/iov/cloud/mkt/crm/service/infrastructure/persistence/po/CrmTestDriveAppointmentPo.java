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

/**
 * 试驾预约单持久化对象。
 *
 * @author hwyz_leo
 */
@Data
@TableName("crm_test_drive_appointment")
public class CrmTestDriveAppointmentPo implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("appointment_no")
    private String appointmentNo;

    @TableField("user_id")
    private String userId;

    @TableField("user_name")
    private String userName;

    @TableField("phone")
    private String phone;

    @TableField("series_code")
    private String seriesCode;

    @TableField("dealership_code")
    private String dealershipCode;

    @TableField("test_drive_date")
    private LocalDate testDriveDate;

    @TableField("slot_code")
    private String slotCode;

    @TableField("status")
    private String status;

    @TableField("sales_staff_id")
    private String salesStaffId;

    @TableField("remark")
    private String remark;

    @TableField("has_license")
    private Integer hasLicense;

    @TableField("origin_appointment_no")
    private String originAppointmentNo;

    @TableField("cancel_reason")
    private String cancelReason;

    @TableField("reminder_sent")
    private Integer reminderSent;

    @TableField("version")
    private Integer version;

    @TableField(value = "created_at", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant createdAt;

    @TableField(value = "updated_at", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant updatedAt;
}
