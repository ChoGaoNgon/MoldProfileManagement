package vn.htmp.moldprofile.security.port;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One employee record from the HR directory REST API. Field names follow the HR payload
 * ({@code MaNV}, {@code HoVaTen}, ...) mapped via {@link JsonProperty}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record HrEmployee(
        @JsonProperty("MaNV") String maNV,
        @JsonProperty("HoVaTen") String hoVaTen,
        @JsonProperty("Email") String email,
        @JsonProperty("BoPhan") String boPhan,
        @JsonProperty("PhongBan") String phongBan,
        @JsonProperty("ChucDanh") String chucDanh,
        @JsonProperty("TrangThai") String trangThai) {
}
