package vn.htmp.moldprofile.entity.generator;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import lombok.Data;
import lombok.ToString;

@Data
@ToString
public class Repair implements Serializable {
    private Long id;

    private Long moldId;

    private Long defectCategoryId;

    private String issue;

    private String cause;

    private String solution;

    private String plan;

    private String status;

    private Short canRun;

    private Date reportedDate;

    private Date startDate;

    private Date endDate;

    private String trialResult;

    private String createdBy;

    private Date createdAt;

    private String updatedBy;

    private Date updatedAt;

    private Short delFlag;

    private static final long serialVersionUID = 1L;

    public enum Column {
        id("id", "id", "BIGINT", false),
        moldId("mold_id", "moldId", "BIGINT", false),
        defectCategoryId("defect_category_id", "defectCategoryId", "BIGINT", false),
        issue("issue", "issue", "VARCHAR", false),
        cause("cause", "cause", "VARCHAR", false),
        solution("solution", "solution", "VARCHAR", false),
        plan("plan", "plan", "VARCHAR", false),
        status("status", "status", "VARCHAR", false),
        canRun("can_run", "canRun", "SMALLINT", false),
        reportedDate("reported_date", "reportedDate", "DATE", false),
        startDate("start_date", "startDate", "DATE", false),
        endDate("end_date", "endDate", "DATE", false),
        trialResult("trial_result", "trialResult", "VARCHAR", false),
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