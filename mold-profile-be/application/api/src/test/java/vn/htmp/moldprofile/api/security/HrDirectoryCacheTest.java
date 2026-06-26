package vn.htmp.moldprofile.api.security;

import org.junit.jupiter.api.Test;
import vn.htmp.moldprofile.security.config.HrDirectoryCache;
import vn.htmp.moldprofile.security.port.HrDirectoryClient;
import vn.htmp.moldprofile.security.port.HrEmployee;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class HrDirectoryCacheTest {

    private static HrEmployee emp(String maNV) {
        return new HrEmployee(maNV, "Nguyễn Văn Hào", "", "Ban Giám đốc", "Công ty HTMP", "Giám đốc", "Bình thường");
    }

    @Test
    void cacheServesByMaNV_andKeepsOldOnError() {
        AtomicReference<List<HrEmployee>> data = new AtomicReference<>(List.of(emp("HP0001")));
        HrDirectoryClient stub = () -> {
            var d = data.get();
            if (d == null) {
                throw new RuntimeException("HR down");
            }
            return d;
        };

        HrDirectoryCache cache = new HrDirectoryCache(stub);
        cache.reload();
        assertThat(cache.findByMaNV("HP0001")).isPresent();
        assertThat(cache.all()).hasSize(1);

        // reload fails -> old snapshot kept
        data.set(null);
        cache.reload();
        assertThat(cache.findByMaNV("HP0001")).isPresent();
    }

    @Test
    void unknownMaNV_isEmpty() {
        HrDirectoryCache cache = new HrDirectoryCache(List::of);
        cache.reload();
        assertThat(cache.findByMaNV("NOPE")).isEmpty();
    }
}
