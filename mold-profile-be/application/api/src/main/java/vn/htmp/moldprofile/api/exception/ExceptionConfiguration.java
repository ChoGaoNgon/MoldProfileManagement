package vn.htmp.moldprofile.api.exception;

import vn.htmp.moldprofile.framework.exception.handler.impl.BindExceptionHandler;
import vn.htmp.moldprofile.framework.exception.handler.IExceptionHandler;
import vn.htmp.moldprofile.framework.exception.handler.impl.MethodArgumentNotValidExceptionHandler;
import vn.htmp.moldprofile.framework.exception.handler.impl.NoDataFoundExceptionHandler;
import vn.htmp.moldprofile.framework.exception.handler.impl.ServiceExceptionHandler;
import vn.htmp.moldprofile.framework.exception.handler.impl.UnknownExceptionHandler;
import vn.htmp.moldprofile.framework.exception.type.NoDataFoundException;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;

@Configuration
public class ExceptionConfiguration {
    @Bean
    public IExceptionHandler<ServiceException> serviceExceptionHandler() {
        return new ServiceExceptionHandler();
    }

    @Bean
    public IExceptionHandler<BindException> bindExceptionHandler() {
        return new BindExceptionHandler();
    }

    @Bean
    public IExceptionHandler<MethodArgumentNotValidException> methodArgumentNotValidExceptionIExceptionHandler() {
        return new MethodArgumentNotValidExceptionHandler();
    }

    @Bean
    public IExceptionHandler<NoDataFoundException> noDataFoundExceptionIExceptionHandler() {
        return new NoDataFoundExceptionHandler();
    }

    @Bean
    public IExceptionHandler<Exception> unknownExceptionHandler() {
        return new UnknownExceptionHandler();
    }

}
