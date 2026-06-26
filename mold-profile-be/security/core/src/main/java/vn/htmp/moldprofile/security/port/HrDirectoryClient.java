package vn.htmp.moldprofile.security.port;

import java.util.List;

/** Fetches the full employee directory from the HR system. */
@FunctionalInterface
public interface HrDirectoryClient {
    List<HrEmployee> fetchEmployees();
}
