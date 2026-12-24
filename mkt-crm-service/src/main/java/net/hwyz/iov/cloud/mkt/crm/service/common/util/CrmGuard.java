package net.hwyz.iov.cloud.mkt.crm.service.common.util;

import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import org.springframework.util.StringUtils;

import java.time.LocalDate;

/**
 * 预约试驾应用层通用校验。
 *
 * @author hwyz_leo
 */
public final class CrmGuard {

    private CrmGuard() {
    }

    /**
     * 校验并返回管理端操作人
     *
     * @param operator 操作人
     * @return 去空白后的操作人
     */
    public static String requireOperator(String operator) {
        if (!StringUtils.hasText(operator)) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "无法从安全上下文识别操作人");
        }
        return operator.trim();
    }

    /**
     * 校验并返回登录用户标识
     *
     * @param userId 用户标识
     * @return 去空白后的用户标识
     */
    public static String requireUserId(String userId) {
        if (!StringUtils.hasText(userId)) {
            throw new CrmException(CrmErrorCode.CRM_UNAUTHENTICATED, "该操作需要登录");
        }
        return userId.trim();
    }

    /**
     * 校验必填文本与最大长度
     *
     * @param value     文本
     * @param field     字段名
     * @param maxLength 最大长度
     * @return 去空白后的文本
     */
    public static String requireText(String value, String field, int maxLength) {
        if (!StringUtils.hasText(value)) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, field + " 不能为空");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT,
                    field + " 长度不得超过 " + maxLength);
        }
        return trimmed;
    }

    /**
     * 校验可选文本长度
     *
     * @param value     文本
     * @param field     字段名
     * @param maxLength 最大长度
     * @return 去空白后的文本（空值返回 null）
     */
    public static String optionalText(String value, String field, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT,
                    field + " 长度不得超过 " + maxLength);
        }
        return trimmed;
    }

    /**
     * 校验手机号（本期表单必填）
     *
     * @param phone 手机号
     * @return 去空白后的手机号
     */
    public static String requirePhone(String phone) {
        return requireText(phone, "手机号", 32);
    }

    /**
     * 校验必填日期
     *
     * @param date  日期
     * @param field 字段名
     * @return 日期
     */
    public static LocalDate requireDate(LocalDate date, String field) {
        if (date == null) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, field + " 不能为空");
        }
        return date;
    }

    /**
     * 校验翻页参数（page 从 0 开始）
     *
     * @param page        页码
     * @param size        页大小
     * @param defaultSize 默认页大小
     * @param maxSize     最大页大小
     * @return 归一化后的 [page, size]
     */
    public static int[] requirePage(Integer page, Integer size, int defaultSize, int maxSize) {
        int normalizedPage = page == null ? 0 : page;
        if (normalizedPage < 0) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "page 不能为负数");
        }
        int normalizedSize = size == null ? defaultSize : size;
        if (normalizedSize <= 0 || normalizedSize > maxSize) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT,
                    "size 必须在 1 到 " + maxSize + " 之间");
        }
        return new int[]{normalizedPage, normalizedSize};
    }

    /**
     * 解析枚举（空值返回缺省值，非法值抛参数错误）
     *
     * @param raw          原始值
     * @param type         枚举类型
     * @param defaultValue 缺省值
     * @param field        字段名
     * @param <E>          枚举类型
     * @return 枚举
     */
    public static <E extends Enum<E>> E parseEnum(String raw, Class<E> type, E defaultValue, String field) {
        if (!StringUtils.hasText(raw)) {
            return defaultValue;
        }
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, field + " 取值不支持: " + raw);
        }
    }
}
