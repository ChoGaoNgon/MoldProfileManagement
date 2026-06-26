package vn.htmp.moldprofile.persistence.dao.codien;

import java.util.List;

/**
 * Read-only access to the external codien permission DB (MySQL). Bound to the dedicated
 * {@code codienSqlSessionFactory}, NOT the primary PostgreSQL factory, and never touched by the
 * AuditInterceptor. Only present when {@code app.codien.enabled=true}.
 */
public interface CodienPermissionMapper {

    /** @return count (0/1) of employees with this numeric uid. */
    int existsEmployee(long uid);

    /**
     * @return one count per UNION branch (role grant minus deny, and direct grant); the user has
     *         MOLD_PROFILE if any branch is &gt; 0. Returns a list because the UNION may yield two rows.
     */
    List<Integer> hasMoldProfile(long uid);
}
