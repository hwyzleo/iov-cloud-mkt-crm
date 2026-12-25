package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.handler;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.common.exception.ErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 预约试驾异常处理器。
 * <p>
 * 参数错误 400、未登录 401、无权限 403、资源不存在 404、
 * 状态/配额冲突 409、主数据服务不可用 503。
 *
 * @author hwyz_leo
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class CrmExceptionHandler {

    /**
     * 业务异常
     *
     * @param exception 业务异常
     * @param response  HTTP 响应（写入 no-store）
     * @return 统一错误包装
     */
    @ExceptionHandler(CrmException.class)
    public ResponseEntity<ApiResponse<Void>> handleCrmException(CrmException exception,
                                                                HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        ErrorCode errorCode = exception.getErrorCode();
        log.warn("预约试驾业务异常: code={}, message={}", errorCode.getCode(), exception.getMessage());
        return ResponseEntity.status(statusOf(errorCode))
                .body(ApiResponse.fail(errorCode, exception.getMessage()));
    }

    /**
     * 请求体字段校验失败
     *
     * @param exception 校验异常
     * @return 400
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public ResponseEntity<ApiResponse<Void>> handleValidation(BindException exception) {
        String detail = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("请求参数校验失败");
        return badRequest(detail);
    }

    /**
     * 缺少必填请求参数
     *
     * @param exception 缺参异常
     * @return 400
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParameter(
            MissingServletRequestParameterException exception) {
        return badRequest("缺少必填参数: " + exception.getParameterName());
    }

    /**
     * 参数类型不匹配
     *
     * @param exception 类型异常
     * @return 400
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return badRequest("参数类型不合法: " + exception.getName());
    }

    /**
     * 请求体不可解析
     *
     * @param exception 解析异常
     * @return 400
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadable(HttpMessageNotReadableException exception) {
        log.warn("预约试驾请求体解析失败: {}", exception.getMessage());
        return badRequest("请求体格式不合法");
    }

    private ResponseEntity<ApiResponse<Void>> badRequest(String detail) {
        log.warn("预约试驾请求参数错误: {}", detail);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.fail(CrmErrorCode.CRM_INVALID_ARGUMENT, detail));
    }

    private HttpStatus statusOf(ErrorCode errorCode) {
        String code = errorCode.getCode();
        if (CrmErrorCode.CRM_UNAUTHENTICATED.getCode().equals(code)) {
            return HttpStatus.UNAUTHORIZED;
        }
        if (CrmErrorCode.CRM_NO_PERMISSION.getCode().equals(code)) {
            return HttpStatus.FORBIDDEN;
        }
        if (CrmErrorCode.CRM_APPOINTMENT_NOT_FOUND.getCode().equals(code)
                || CrmErrorCode.CRM_SERIES_NOT_FOUND.getCode().equals(code)
                || CrmErrorCode.CRM_DEALERSHIP_NOT_FOUND.getCode().equals(code)
                || CrmErrorCode.CRM_SLOT_NOT_FOUND.getCode().equals(code)
                || CrmErrorCode.CRM_TEST_DRIVE_VEHICLE_NOT_FOUND.getCode().equals(code)
                || CrmErrorCode.CRM_SLOT_TEMPLATE_NOT_FOUND.getCode().equals(code)
                || CrmErrorCode.CRM_SLOT_RULE_NOT_FOUND.getCode().equals(code)) {
            return HttpStatus.NOT_FOUND;
        }
        if (CrmErrorCode.CRM_SLOT_FULL.getCode().equals(code)
                || CrmErrorCode.CRM_DUPLICATE_APPOINTMENT.getCode().equals(code)
                || CrmErrorCode.CRM_STATE_CONFLICT.getCode().equals(code)
                || CrmErrorCode.CRM_CANCEL_RESCHEDULE_TOO_LATE.getCode().equals(code)
                || CrmErrorCode.CRM_APPOINTMENT_TERMINAL.getCode().equals(code)
                || CrmErrorCode.CRM_SLOT_CONFLICT.getCode().equals(code)
                || CrmErrorCode.CRM_SLOT_TEMPLATE_CONFLICT.getCode().equals(code)
                || CrmErrorCode.CRM_SLOT_CLOSE_CONFLICT.getCode().equals(code)) {
            return HttpStatus.CONFLICT;
        }
        if (CrmErrorCode.CRM_TEMPORARILY_UNAVAILABLE.getCode().equals(code)) {
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        return HttpStatus.BAD_REQUEST;
    }
}
