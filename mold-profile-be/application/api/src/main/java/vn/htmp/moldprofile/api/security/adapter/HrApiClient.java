package vn.htmp.moldprofile.api.security.adapter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import vn.htmp.moldprofile.security.port.HrDirectoryClient;
import vn.htmp.moldprofile.security.port.HrEmployee;

import java.util.List;

/**
 * HR directory REST client. Fetches the full (flat) employee array from the HR API. The endpoint is
 * public (no auth header). Active by default; disable with {@code app.hr.enabled=false} (e.g. tests),
 * which swaps in {@link StubHrDirectoryClient}.
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.hr", name = "enabled", havingValue = "true", matchIfMissing = true)
public class HrApiClient implements HrDirectoryClient {

    private static final ParameterizedTypeReference<List<HrEmployee>> LIST_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;
    private final String url;

    public HrApiClient(@Value("${app.hr.url:http://10.0.9.254:3000/api/hralldata}") String url) {
        this.url = url;
        this.restClient = RestClient.create();
    }

    @Override
    public List<HrEmployee> fetchEmployees() {
        List<HrEmployee> employees = restClient.get().uri(url).retrieve().body(LIST_TYPE);
        return employees != null ? employees : List.of();
    }
}
