package vn.htmp.moldprofile.api.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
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
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.List;

@Slf4j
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
     * Multipart upload vượt giới hạn {@code spring.servlet.multipart.max-file-size} /
     * {@code max-request-size} → Spring ném {@link MaxUploadSizeExceededException} trước khi
     * vào controller. Map sang 413 để FE nhận được lỗi có cấu trúc thay vì 500.
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSize(MaxUploadSizeExceededException ex,
                                                              HttpServletRequest req) {
        log.warn("MaxUploadSizeExceeded uri={} msg={}", req.getRequestURI(), ex.getMessage());
        ErrorResponse body = ErrorResponse.of(HttpStatus.PAYLOAD_TOO_LARGE, "File vượt giới hạn kích thước cho phép",
                List.of(ErrorCode.EFBIG.getErrorCode()));
        return new ResponseEntity<>(body, HttpStatus.PAYLOAD_TOO_LARGE);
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
