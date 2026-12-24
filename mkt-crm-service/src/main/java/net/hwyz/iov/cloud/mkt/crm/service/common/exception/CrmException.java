package net.hwyz.iov.cloud.mkt.crm.service.common.exception;

import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import net.hwyz.iov.cloud.framework.common.exception.ErrorCode;

/**
 * 客户关系管理子域业务异常。
 *
 * @author hwyz_leo
 */
public class CrmException extends BusinessException {

    public CrmException(ErrorCode errorCode) {
        super(errorCode);
    }

    public CrmException(ErrorCode errorCode, String detail) {
        super(errorCode, detail);
    }

    public CrmException(ErrorCode errorCode, Throwable cause) {
        super(errorCode, cause);
    }

    public CrmException(ErrorCode errorCode, String detail, Throwable cause) {
        super(errorCode, detail);
        initCause(cause);
    }
}
