package vn.htmp.moldprofile.batch.job.core;

import vn.htmp.moldprofile.batch.job.type.JobID;
import org.springframework.stereotype.Component;

import java.lang.annotation.*;

@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Component
public @interface Job {
	JobID value();
}
