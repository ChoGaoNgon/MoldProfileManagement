package vn.htmp.moldprofile.api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables {@link org.springframework.scheduling.annotation.Scheduled} support
 * for the api app (e.g. {@code RoutePermissionPolicyImpl.refresh()}).
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {}
