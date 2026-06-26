package vn.htmp.moldprofile.framework.exception.handler.impl;

import vn.htmp.moldprofile.framework.exception.handler.IExceptionHandler;
import vn.htmp.moldprofile.framework.exception.model.ErrorResponse;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import lombok.extern.slf4j.Slf4j;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * Handling service exception
 */
@Slf4j
public class ServiceExceptionHandler implements IExceptionHandler<ServiceException> {

    @Override
    public ErrorResponse handle(ServiceException exception, HttpServletRequest req) {
        log.error(exception.getMessage(), exception);
        Map<String, Object> validationErrors = exception.getValidationErrors();
        return ErrorResponse.of(exception.getHttpStatus(), exception.getMessage(), exception.getErrorCodes(), validationErrors);
    }
}
