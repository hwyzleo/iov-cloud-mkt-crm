package net.hwyz.iov.cloud.mkt.crm.service.common.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.hwyz.iov.cloud.framework.common.exception.ErrorCode;

/**
 * MKT-CRM 客户关系管理子域错误码（CRM 103000 错误码段）。
 * <p>
 * 段范围 103000～103999，已确认与 mkt 其它子域（104xxx/105xxx/106xxx/107xxx）不冲突。
 *
 * @author hwyz_leo
 */
@Getter
@AllArgsConstructor
public enum CrmErrorCode implements ErrorCode {

    /**
     * 参数、分页、日期、时段或配额配置非法
     */
    CRM_INVALID_ARGUMENT("103000", "参数校验失败"),

    /**
     * 预约单不存在
     */
    CRM_APPOINTMENT_NOT_FOUND("103001", "预约单不存在"),

    /**
     * 非本人或越权操作
     */
    CRM_NO_PERMISSION("103002", "无权限执行该操作"),

    /**
     * 缺少登录身份
     */
    CRM_UNAUTHENTICATED("103003", "请先登录"),

    /**
     * 时段配额已约满
     */
    CRM_SLOT_FULL("103004", "时段已约满"),

    /**
     * 车系主数据不存在
     */
    CRM_SERIES_NOT_FOUND("103005", "车系不存在"),

    /**
     * 门店主数据不存在或不可用
     */
    CRM_DEALERSHIP_NOT_FOUND("103006", "门店不存在或不可用"),

    /**
     * 试驾车资源未启用（门店×车型无启用资源，或资源已下线）
     */
    CRM_TEST_DRIVE_VEHICLE_UNAVAILABLE("103007", "该门店车型试驾车资源未启用"),

    /**
     * 重复预约（同一门店/车系/日期/时段已存在进行中预约单）
     */
    CRM_DUPLICATE_APPOINTMENT("103008", "已存在预约单"),

    /**
     * 状态机不允许该迁移或并发修改
     */
    CRM_STATE_CONFLICT("103009", "当前状态不允许该操作"),

    /**
     * 距离试驾开始不足 2 小时，禁止自助取消/改期
     */
    CRM_CANCEL_RESCHEDULE_TOO_LATE("103010", "距离试驾开始不足2小时，请联系门店处理"),

    /**
     * 预约已处于终态，禁止取消/改期
     */
    CRM_APPOINTMENT_TERMINAL("103011", "预约已处于终态，无法取消或改期"),

    /**
     * 时段配额不存在
     */
    CRM_SLOT_NOT_FOUND("103012", "试驾时段配额不存在"),

    /**
     * 主数据或上游服务暂不可用
     */
    CRM_TEMPORARILY_UNAVAILABLE("103013", "主数据服务暂不可用，请稍后重试"),

    /**
     * 试驾车 VIN 主数据校验失败
     */
    CRM_VIN_NOT_FOUND("103014", "车辆 VIN 主数据不存在"),

    /**
     * 试驾车资源不存在
     */
    CRM_TEST_DRIVE_VEHICLE_NOT_FOUND("103016", "试驾车资源不存在"),

    /**
     * 时段配额配置已存在（同门店同日期同时段）
     */
    CRM_SLOT_CONFLICT("103017", "该门店日期时段配额已存在"),

    /**
     * 试驾时段排班模板不存在
     */
    CRM_SLOT_TEMPLATE_NOT_FOUND("103018", "时段模板不存在"),

    /**
     * 该门店该星期模板已存在或同模板时段编码重复
     */
    CRM_SLOT_TEMPLATE_CONFLICT("103019", "该门店该星期模板已存在 / 同模板时段编码重复"),

    /**
     * 试驾时段规则不存在
     */
    CRM_SLOT_RULE_NOT_FOUND("103020", "时段规则不存在"),

    /**
     * 批量生成日期范围非法/超上限或门店数超限
     */
    CRM_SLOT_BATCH_RANGE_INVALID("103021", "批量生成日期范围非法/超上限或门店数超限"),

    /**
     * 时段已有预约不允许关闭
     */
    CRM_SLOT_CLOSE_CONFLICT("103022", "时段已有预约不允许关闭");

    private final String code;
    private final String message;
}
