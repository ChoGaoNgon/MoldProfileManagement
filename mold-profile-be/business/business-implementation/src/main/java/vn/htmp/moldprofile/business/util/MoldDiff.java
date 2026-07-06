package vn.htmp.moldprofile.business.util;

import vn.htmp.moldprofile.entity.generator.Mold;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/** Tính snapshot / diff các field nghiệp vụ của Mold (loại field vòng đời + audit). */
public final class MoldDiff {

    /** field -> getter. Bám tập field NMD/bảo trì (§8.1/§8.2) trừ stage/total_shots/shots* + last*Date. */
    public static final Map<String, Function<Mold, Object>> TRACKED = new LinkedHashMap<>();
    static {
        TRACKED.put("code", Mold::getCode);
        TRACKED.put("name", Mold::getName);
        TRACKED.put("customer", Mold::getCustomer);
        TRACKED.put("model", Mold::getModel);
        TRACKED.put("hiCode", Mold::getHiCode);
        TRACKED.put("dieNo", Mold::getDieNo);
        TRACKED.put("type", Mold::getType);
        TRACKED.put("cavity", Mold::getCavity);
        TRACKED.put("gateType", Mold::getGateType);
        TRACKED.put("hotRunner", Mold::getHotRunner);
        TRACKED.put("waterScrew", Mold::getWaterScrew);
        TRACKED.put("oilValve", Mold::getOilValve);
        TRACKED.put("weight", Mold::getWeight);
        TRACKED.put("sprueDia", Mold::getSprueDia);
        TRACKED.put("locatingRing", Mold::getLocatingRing);
        TRACKED.put("size", Mold::getSize);
        TRACKED.put("surface", Mold::getSurface);
        TRACKED.put("insertSets", Mold::getInsertSets);
        TRACKED.put("lifters", Mold::getLifters);
        TRACKED.put("sliders", Mold::getSliders);
        TRACKED.put("datePins", Mold::getDatePins);
        TRACKED.put("connectors", Mold::getConnectors);
        TRACKED.put("gasCoils", Mold::getGasCoils);
        TRACKED.put("dateYear", Mold::getDateYear);
        TRACKED.put("dateMonth", Mold::getDateMonth);
        TRACKED.put("dateDay", Mold::getDateDay);
        TRACKED.put("moldTemp", Mold::getMoldTemp);
        TRACKED.put("plasticColor", Mold::getPlasticColor);
        TRACKED.put("plasticProp", Mold::getPlasticProp);
        TRACKED.put("coreMaterial", Mold::getCoreMaterial);
        TRACKED.put("specialNote", Mold::getSpecialNote);
        TRACKED.put("receiveDate", Mold::getReceiveDate);
        TRACKED.put("hskClass", Mold::getHskClass);
        TRACKED.put("hskPos", Mold::getHskPos);
        TRACKED.put("moldPos", Mold::getMoldPos);
        TRACKED.put("condition", Mold::getCondition);
        TRACKED.put("status", Mold::getStatus);
        TRACKED.put("runnerType", Mold::getRunnerType);
        TRACKED.put("warrantyShots", Mold::getWarrantyShots);
        TRACKED.put("maintShotThreshold", Mold::getMaintShotThreshold);
        TRACKED.put("maxMaintDays", Mold::getMaxMaintDays);
        TRACKED.put("maintNote", Mold::getMaintNote);
        TRACKED.put("note", Mold::getNote);
    }

    private MoldDiff() {}

    public static Map<String, Object> snapshot(Mold m) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (var e : TRACKED.entrySet()) {
            Object v = e.getValue().apply(m);
            if (v != null) out.put(e.getKey(), normalize(v));
        }
        return out;
    }

    public static Map<String, Map<String, Object>> changes(Mold before, Mold after) {
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        for (var e : TRACKED.entrySet()) {
            Object a = normalize(e.getValue().apply(before));
            Object b = normalize(e.getValue().apply(after));
            // So sánh trên giá trị đã chuẩn hóa: field DATE (vd receiveDate) so theo ngày-thuần,
            // tránh chênh giờ/timezone báo "thay đổi" giả.
            if (!Objects.equals(a, b)) {
                Map<String, Object> fromTo = new LinkedHashMap<>();
                fromTo.put("from", a);
                fromTo.put("to", b);
                out.put(e.getKey(), fromTo);
            }
        }
        return out;
    }

    /**
     * Chuẩn hóa giá trị trước khi lưu/so sánh trong nhật ký.
     * Cột DATE (vd receiveDate) lưu kiểu {@link Date} → đổi sang chuỗi ngày-thuần {@code yyyy-MM-dd}
     * theo timezone JVM, để JSON nhật ký chỉ chứa ngày (không kèm giờ/phút/giây) và hiển thị đúng vậy.
     */
    private static Object normalize(Object v) {
        if (v instanceof Date d) {
            LocalDate ld = Instant.ofEpochMilli(d.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
            return ld.toString(); // ISO-8601: yyyy-MM-dd
        }
        return v;
    }
}
