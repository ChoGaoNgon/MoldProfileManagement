package vn.htmp.moldprofile.entity.generator;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import lombok.Data;
import lombok.ToString;

@Data
@ToString
public class Mold implements Serializable {
    private Long moldId;

    private String code;

    private String name;

    private String customer;

    private String model;

    private String hiCode;

    private String dieNo;

    private String type;

    private Integer cavity;

    private String gateType;

    private Integer hotRunner;

    private String waterScrew;

    private Integer oilValve;

    private BigDecimal weight;

    private String sprueDia;

    private Integer locatingRing;

    private String size;

    private String surface;

    private Integer insertSets;

    private Integer lifters;

    private Integer sliders;

    private Integer datePins;

    private Integer connectors;

    private Integer gasCoils;

    private Integer dateYear;

    private Integer dateMonth;

    private Integer dateDay;

    private String moldTemp;

    private String plasticColor;

    private String plasticProp;

    private String coreMaterial;

    private String specialNote;

    private Date receiveDate;

    private Date planInspectDate;

    private Date planMpDate;

    private String hskClass;

    private String hskPos;

    private String moldPos;

    private String condition;

    private String status;

    private String runnerType;

    private String stage;

    private Long warrantyShots;

    private Long totalShots;

    private Date lastProdDate;

    private Date lastMaintDate;

    private Long shotsAtLastMaint;

    private Long shotsAfterMaint;

    private Long maintShotThreshold;

    private Integer maxMaintDays;

    private String maintNote;

    private String note;

    private String createdBy;

    private Date createdAt;

    private String updatedBy;

    private Date updatedAt;

    private Short delFlag;

    private static final long serialVersionUID = 1L;

    public enum Column {
        moldId("mold_id", "moldId", "BIGINT", false),
        code("code", "code", "VARCHAR", false),
        name("name", "name", "VARCHAR", false),
        customer("customer", "customer", "VARCHAR", false),
        model("model", "model", "VARCHAR", false),
        hiCode("hi_code", "hiCode", "VARCHAR", false),
        dieNo("die_no", "dieNo", "VARCHAR", false),
        type("type", "type", "VARCHAR", false),
        cavity("cavity", "cavity", "INTEGER", false),
        gateType("gate_type", "gateType", "VARCHAR", false),
        hotRunner("hot_runner", "hotRunner", "INTEGER", false),
        waterScrew("water_screw", "waterScrew", "VARCHAR", false),
        oilValve("oil_valve", "oilValve", "INTEGER", false),
        weight("weight", "weight", "NUMERIC", false),
        sprueDia("sprue_dia", "sprueDia", "VARCHAR", false),
        locatingRing("locating_ring", "locatingRing", "INTEGER", false),
        size("size", "size", "VARCHAR", false),
        surface("surface", "surface", "VARCHAR", false),
        insertSets("insert_sets", "insertSets", "INTEGER", false),
        lifters("lifters", "lifters", "INTEGER", false),
        sliders("sliders", "sliders", "INTEGER", false),
        datePins("date_pins", "datePins", "INTEGER", false),
        connectors("connectors", "connectors", "INTEGER", false),
        gasCoils("gas_coils", "gasCoils", "INTEGER", false),
        dateYear("date_year", "dateYear", "INTEGER", false),
        dateMonth("date_month", "dateMonth", "INTEGER", false),
        dateDay("date_day", "dateDay", "INTEGER", false),
        moldTemp("mold_temp", "moldTemp", "VARCHAR", false),
        plasticColor("plastic_color", "plasticColor", "VARCHAR", false),
        plasticProp("plastic_prop", "plasticProp", "VARCHAR", false),
        coreMaterial("core_material", "coreMaterial", "VARCHAR", false),
        specialNote("special_note", "specialNote", "VARCHAR", false),
        receiveDate("receive_date", "receiveDate", "DATE", false),
        planInspectDate("plan_inspect_date", "planInspectDate", "DATE", false),
        planMpDate("plan_mp_date", "planMpDate", "DATE", false),
        hskClass("hsk_class", "hskClass", "VARCHAR", false),
        hskPos("hsk_pos", "hskPos", "VARCHAR", false),
        moldPos("mold_pos", "moldPos", "VARCHAR", false),
        condition("condition", "condition", "VARCHAR", false),
        status("status", "status", "VARCHAR", false),
        runnerType("runner_type", "runnerType", "VARCHAR", false),
        stage("stage", "stage", "VARCHAR", false),
        warrantyShots("warranty_shots", "warrantyShots", "BIGINT", false),
        totalShots("total_shots", "totalShots", "BIGINT", false),
        lastProdDate("last_prod_date", "lastProdDate", "DATE", false),
        lastMaintDate("last_maint_date", "lastMaintDate", "DATE", false),
        shotsAtLastMaint("shots_at_last_maint", "shotsAtLastMaint", "BIGINT", false),
        shotsAfterMaint("shots_after_maint", "shotsAfterMaint", "BIGINT", false),
        maintShotThreshold("maint_shot_threshold", "maintShotThreshold", "BIGINT", false),
        maxMaintDays("max_maint_days", "maxMaintDays", "INTEGER", false),
        maintNote("maint_note", "maintNote", "VARCHAR", false),
        note("note", "note", "VARCHAR", false),
        createdBy("created_by", "createdBy", "VARCHAR", false),
        createdAt("created_at", "createdAt", "TIMESTAMP", false),
        updatedBy("updated_by", "updatedBy", "VARCHAR", false),
        updatedAt("updated_at", "updatedAt", "TIMESTAMP", false),
        delFlag("del_flag", "delFlag", "SMALLINT", false);

        private static final String BEGINNING_DELIMITER = "\"";

        private static final String ENDING_DELIMITER = "\"";

        private final String column;

        private final boolean isColumnNameDelimited;

        private final String javaProperty;

        private final String jdbcType;

        public String value() {
            return this.column;
        }

        public String getValue() {
            return this.column;
        }

        public String getJavaProperty() {
            return this.javaProperty;
        }

        public String getJdbcType() {
            return this.jdbcType;
        }

        Column(String column, String javaProperty, String jdbcType, boolean isColumnNameDelimited) {
            this.column = column;
            this.javaProperty = javaProperty;
            this.jdbcType = jdbcType;
            this.isColumnNameDelimited = isColumnNameDelimited;
        }

        public String desc() {
            return this.getEscapedColumnName() + " DESC";
        }

        public String asc() {
            return this.getEscapedColumnName() + " ASC";
        }

        public static Column[] excludes(Column ... excludes) {
            ArrayList<Column> columns = new ArrayList<>(Arrays.asList(Column.values()));
            if (excludes != null && excludes.length > 0) {
                columns.removeAll(new ArrayList<>(Arrays.asList(excludes)));
            }
            return columns.toArray(new Column[]{});
        }

        public static Column[] all() {
            return Column.values();
        }

        public String getEscapedColumnName() {
            if (this.isColumnNameDelimited) {
                return new StringBuilder().append(BEGINNING_DELIMITER).append(this.column).append(ENDING_DELIMITER).toString();
            } else {
                return this.column;
            }
        }

        public String getAliasedEscapedColumnName() {
            return this.getEscapedColumnName();
        }
    }
}