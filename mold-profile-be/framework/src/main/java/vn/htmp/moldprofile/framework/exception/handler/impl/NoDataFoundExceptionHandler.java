package vn.htmp.moldprofile.framework.exception.handler.impl;

import vn.htmp.moldprofile.framework.exception.handler.IExceptionHandler;
import vn.htmp.moldprofile.framework.exception.model.BasicErrorResponse;
import vn.htmp.moldprofile.framework.exception.model.ErrorResponse;
import vn.htmp.moldprofile.framework.component.MessageService;
import vn.htmp.moldprofile.framework.exception.type.NoDataFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Handling No data found exception
 */
@Slf4j
public class NoDataFoundExceptionHandler implements IExceptionHandler<NoDataFoundException> {

    @Autowired
    private MessageService messageService;

    @Override
    public BasicErrorResponse handle(NoDataFoundException exception, HttpServletRequest req) {
        log.error(exception.getMessage(), exception);
        return ErrorResponse.of("No data found!", exception.getErrorCodes());
    }
}
