package vn.htmp.moldprofile.api.exception;

import jakarta.servlet.http.HttpServletRequest;
import vn.htmp.moldprofile.framework.exception.DefaultRestExceptionControllerAdvice;
import vn.htmp.moldprofile.framework.exception.handler.IExceptionHandler;
import vn.htmp.moldprofile.framework.exception.model.ErrorCode;
import vn.htmp.moldprofile.framework.exception.model.ErrorResponse;
import vn.htmp.moldprofile.framework.exception.type.NoDataFoundException;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.List;

@ControllerAdvice
public class ExceptionControllerAdvice extends DefaultRestExceptionControllerAdvice {

    public ExceptionControllerAdvice(IExceptionHandler<ServiceException> serviceExceptionHandler,
                                     IExceptionHandler<BindException> bindExceptionHandler,
                                     IExceptionHandler<MethodArgumentNotValidException> methodArgumentNotValidExceptionIExceptionHandler,
                                     IExceptionHandler<Exception> unknownExceptionHandler,
                                     IExceptionHandler<NoDataFoundException> noDataFoundExceptionIExceptionHandler) {
        super(serviceExceptionHandler,
                bindExceptionHandler,
                methodArgumentNotValidExceptionIExceptionHandler,
                unknownExceptionHandler,
                noDataFoundExceptionIExceptionHandler);
    }

    /**
     * Method-security ({@code @PreAuthorize}) denials throw {@link AccessDeniedException} from inside the
     * controller invocation, so they are resolved by MVC here — not by the security filter chain's
     * AccessDeniedHandler. Map them to a 403 with the project's error envelope; without this they would
     * fall through to the inherited {@code Exception.class} handler and surface as 500.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest req) {
        ErrorResponse body = ErrorResponse.of(HttpStatus.FORBIDDEN, "Forbidden",
                List.of(ErrorCode.EACCES.getErrorCode()));
        return new ResponseEntity<>(body, HttpStatus.FORBIDDEN);
    }

    /**
     * A missing/invalid portal cookie at {@code /auth/session} surfaces as an {@link AuthenticationException}
     * (AuthenticationCredentialsNotFoundException) thrown from the controller, so it reaches MVC here rather
     * than the security entry point. Map it to 401.
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex, HttpServletRequest req) {
        ErrorResponse body = ErrorResponse.of(HttpStatus.UNAUTHORIZED, "Unauthorized",
                List.of(ErrorCode.EUNAUTHORIZED.getErrorCode()));
        return new ResponseEntity<>(body, HttpStatus.UNAUTHORIZED);
    }
}
