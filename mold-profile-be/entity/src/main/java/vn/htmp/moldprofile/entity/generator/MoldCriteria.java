package vn.htmp.moldprofile.entity.generator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

public class MoldCriteria {
    protected String orderByClause;

    protected boolean distinct;

    protected List<Criteria> oredCriteria;

    public MoldCriteria() {
        oredCriteria = new ArrayList<Criteria>();
    }

    public void setOrderByClause(String orderByClause) {
        this.orderByClause = orderByClause;
    }

    public String getOrderByClause() {
        return orderByClause;
    }

    public void setDistinct(boolean distinct) {
        this.distinct = distinct;
    }

    public boolean isDistinct() {
        return distinct;
    }

    public List<Criteria> getOredCriteria() {
        return oredCriteria;
    }

    public void or(Criteria criteria) {
        oredCriteria.add(criteria);
    }

    public Criteria or() {
        Criteria criteria = createCriteriaInternal();
        oredCriteria.add(criteria);
        return criteria;
    }

    public MoldCriteria orderBy(String orderByClause) {
        this.setOrderByClause(orderByClause);
        return this;
    }

    public MoldCriteria orderBy(String ... orderByClauses) {
        StringBuffer sb = new StringBuffer();
        for (int i = 0; i < orderByClauses.length; i++) {
            sb.append(orderByClauses[i]);
            if (i < orderByClauses.length - 1) {
                sb.append(" , ");
            }
        }
        this.setOrderByClause(sb.toString());
        return this;
    }

    public Criteria createCriteria() {
        Criteria criteria = createCriteriaInternal();
        if (oredCriteria.size() == 0) {
            oredCriteria.add(criteria);
        }
        return criteria;
    }

    protected Criteria createCriteriaInternal() {
        Criteria criteria = new Criteria(this);
        return criteria;
    }

    public void clear() {
        oredCriteria.clear();
        orderByClause = null;
        distinct = false;
    }

    public static Criteria newAndCreateCriteria() {
        MoldCriteria example = new MoldCriteria();
        return example.createCriteria();
    }

    public MoldCriteria when(boolean condition, IExampleWhen then) {
        if (condition) {
            then.example(this);
        }
        return this;
    }

    public MoldCriteria when(boolean condition, IExampleWhen then, IExampleWhen otherwise) {
        if (condition) {
            then.example(this);
        } else {
            otherwise.example(this);
        }
        return this;
    }

    protected abstract static class GeneratedCriteria {
        protected List<Criterion> criteria;

        protected GeneratedCriteria() {
            super();
            criteria = new ArrayList<Criterion>();
        }

        public boolean isValid() {
            return criteria.size() > 0;
        }

        public List<Criterion> getAllCriteria() {
            return criteria;
        }

        public List<Criterion> getCriteria() {
            return criteria;
        }

        protected void addCriterion(String condition) {
            if (condition == null) {
                throw new RuntimeException("Value for condition cannot be null");
            }
            criteria.add(new Criterion(condition));
        }

        protected void addCriterion(String condition, Object value, String property) {
            if (value == null) {
                throw new RuntimeException("Value for " + property + " cannot be null");
            }
            criteria.add(new Criterion(condition, value));
        }

        protected void addCriterion(String condition, Object value1, Object value2, String property) {
            if (value1 == null || value2 == null) {
                throw new RuntimeException("Between values for " + property + " cannot be null");
            }
            criteria.add(new Criterion(condition, value1, value2));
        }

        protected void addCriterionForJDBCDate(String condition, Date value, String property) {
            if (value == null) {
                throw new RuntimeException("Value for " + property + " cannot be null");
            }
            addCriterion(condition, new java.sql.Date(value.getTime()), property);
        }

        protected void addCriterionForJDBCDate(String condition, List<Date> values, String property) {
            if (values == null || values.size() == 0) {
                throw new RuntimeException("Value list for " + property + " cannot be null or empty");
            }
            List<java.sql.Date> dateList = new ArrayList<java.sql.Date>();
            Iterator<Date> iter = values.iterator();
            while (iter.hasNext()) {
                dateList.add(new java.sql.Date(iter.next().getTime()));
            }
            addCriterion(condition, dateList, property);
        }

        protected void addCriterionForJDBCDate(String condition, Date value1, Date value2, String property) {
            if (value1 == null || value2 == null) {
                throw new RuntimeException("Between values for " + property + " cannot be null");
            }
            addCriterion(condition, new java.sql.Date(value1.getTime()), new java.sql.Date(value2.getTime()), property);
        }

        public Criteria andMoldIdIsNull() {
            addCriterion("mold_id is null");
            return (Criteria) this;
        }

        public Criteria andMoldIdIsNotNull() {
            addCriterion("mold_id is not null");
            return (Criteria) this;
        }

        public Criteria andMoldIdEqualTo(Long value) {
            addCriterion("mold_id =", value, "moldId");
            return (Criteria) this;
        }

        public Criteria andMoldIdEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_id = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldIdNotEqualTo(Long value) {
            addCriterion("mold_id <>", value, "moldId");
            return (Criteria) this;
        }

        public Criteria andMoldIdNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_id <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldIdGreaterThan(Long value) {
            addCriterion("mold_id >", value, "moldId");
            return (Criteria) this;
        }

        public Criteria andMoldIdGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_id > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldIdGreaterThanOrEqualTo(Long value) {
            addCriterion("mold_id >=", value, "moldId");
            return (Criteria) this;
        }

        public Criteria andMoldIdGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_id >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldIdLessThan(Long value) {
            addCriterion("mold_id <", value, "moldId");
            return (Criteria) this;
        }

        public Criteria andMoldIdLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_id < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldIdLessThanOrEqualTo(Long value) {
            addCriterion("mold_id <=", value, "moldId");
            return (Criteria) this;
        }

        public Criteria andMoldIdLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_id <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldIdIn(List<Long> values) {
            addCriterion("mold_id in", values, "moldId");
            return (Criteria) this;
        }

        public Criteria andMoldIdNotIn(List<Long> values) {
            addCriterion("mold_id not in", values, "moldId");
            return (Criteria) this;
        }

        public Criteria andMoldIdBetween(Long value1, Long value2) {
            addCriterion("mold_id between", value1, value2, "moldId");
            return (Criteria) this;
        }

        public Criteria andMoldIdNotBetween(Long value1, Long value2) {
            addCriterion("mold_id not between", value1, value2, "moldId");
            return (Criteria) this;
        }

        public Criteria andCodeIsNull() {
            addCriterion("code is null");
            return (Criteria) this;
        }

        public Criteria andCodeIsNotNull() {
            addCriterion("code is not null");
            return (Criteria) this;
        }

        public Criteria andCodeEqualTo(String value) {
            addCriterion("code =", value, "code");
            return (Criteria) this;
        }

        public Criteria andCodeEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("code = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCodeNotEqualTo(String value) {
            addCriterion("code <>", value, "code");
            return (Criteria) this;
        }

        public Criteria andCodeNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("code <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCodeGreaterThan(String value) {
            addCriterion("code >", value, "code");
            return (Criteria) this;
        }

        public Criteria andCodeGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("code > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCodeGreaterThanOrEqualTo(String value) {
            addCriterion("code >=", value, "code");
            return (Criteria) this;
        }

        public Criteria andCodeGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("code >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCodeLessThan(String value) {
            addCriterion("code <", value, "code");
            return (Criteria) this;
        }

        public Criteria andCodeLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("code < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCodeLessThanOrEqualTo(String value) {
            addCriterion("code <=", value, "code");
            return (Criteria) this;
        }

        public Criteria andCodeLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("code <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCodeLike(String value) {
            addCriterion("code like", value, "code");
            return (Criteria) this;
        }

        public Criteria andCodeNotLike(String value) {
            addCriterion("code not like", value, "code");
            return (Criteria) this;
        }

        public Criteria andCodeIn(List<String> values) {
            addCriterion("code in", values, "code");
            return (Criteria) this;
        }

        public Criteria andCodeNotIn(List<String> values) {
            addCriterion("code not in", values, "code");
            return (Criteria) this;
        }

        public Criteria andCodeBetween(String value1, String value2) {
            addCriterion("code between", value1, value2, "code");
            return (Criteria) this;
        }

        public Criteria andCodeNotBetween(String value1, String value2) {
            addCriterion("code not between", value1, value2, "code");
            return (Criteria) this;
        }

        public Criteria andNameIsNull() {
            addCriterion("name is null");
            return (Criteria) this;
        }

        public Criteria andNameIsNotNull() {
            addCriterion("name is not null");
            return (Criteria) this;
        }

        public Criteria andNameEqualTo(String value) {
            addCriterion("name =", value, "name");
            return (Criteria) this;
        }

        public Criteria andNameEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("name = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andNameNotEqualTo(String value) {
            addCriterion("name <>", value, "name");
            return (Criteria) this;
        }

        public Criteria andNameNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("name <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andNameGreaterThan(String value) {
            addCriterion("name >", value, "name");
            return (Criteria) this;
        }

        public Criteria andNameGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("name > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andNameGreaterThanOrEqualTo(String value) {
            addCriterion("name >=", value, "name");
            return (Criteria) this;
        }

        public Criteria andNameGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("name >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andNameLessThan(String value) {
            addCriterion("name <", value, "name");
            return (Criteria) this;
        }

        public Criteria andNameLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("name < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andNameLessThanOrEqualTo(String value) {
            addCriterion("name <=", value, "name");
            return (Criteria) this;
        }

        public Criteria andNameLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("name <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andNameLike(String value) {
            addCriterion("name like", value, "name");
            return (Criteria) this;
        }

        public Criteria andNameNotLike(String value) {
            addCriterion("name not like", value, "name");
            return (Criteria) this;
        }

        public Criteria andNameIn(List<String> values) {
            addCriterion("name in", values, "name");
            return (Criteria) this;
        }

        public Criteria andNameNotIn(List<String> values) {
            addCriterion("name not in", values, "name");
            return (Criteria) this;
        }

        public Criteria andNameBetween(String value1, String value2) {
            addCriterion("name between", value1, value2, "name");
            return (Criteria) this;
        }

        public Criteria andNameNotBetween(String value1, String value2) {
            addCriterion("name not between", value1, value2, "name");
            return (Criteria) this;
        }

        public Criteria andCustomerIsNull() {
            addCriterion("customer is null");
            return (Criteria) this;
        }

        public Criteria andCustomerIsNotNull() {
            addCriterion("customer is not null");
            return (Criteria) this;
        }

        public Criteria andCustomerEqualTo(String value) {
            addCriterion("customer =", value, "customer");
            return (Criteria) this;
        }

        public Criteria andCustomerEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("customer = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCustomerNotEqualTo(String value) {
            addCriterion("customer <>", value, "customer");
            return (Criteria) this;
        }

        public Criteria andCustomerNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("customer <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCustomerGreaterThan(String value) {
            addCriterion("customer >", value, "customer");
            return (Criteria) this;
        }

        public Criteria andCustomerGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("customer > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCustomerGreaterThanOrEqualTo(String value) {
            addCriterion("customer >=", value, "customer");
            return (Criteria) this;
        }

        public Criteria andCustomerGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("customer >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCustomerLessThan(String value) {
            addCriterion("customer <", value, "customer");
            return (Criteria) this;
        }

        public Criteria andCustomerLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("customer < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCustomerLessThanOrEqualTo(String value) {
            addCriterion("customer <=", value, "customer");
            return (Criteria) this;
        }

        public Criteria andCustomerLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("customer <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCustomerLike(String value) {
            addCriterion("customer like", value, "customer");
            return (Criteria) this;
        }

        public Criteria andCustomerNotLike(String value) {
            addCriterion("customer not like", value, "customer");
            return (Criteria) this;
        }

        public Criteria andCustomerIn(List<String> values) {
            addCriterion("customer in", values, "customer");
            return (Criteria) this;
        }

        public Criteria andCustomerNotIn(List<String> values) {
            addCriterion("customer not in", values, "customer");
            return (Criteria) this;
        }

        public Criteria andCustomerBetween(String value1, String value2) {
            addCriterion("customer between", value1, value2, "customer");
            return (Criteria) this;
        }

        public Criteria andCustomerNotBetween(String value1, String value2) {
            addCriterion("customer not between", value1, value2, "customer");
            return (Criteria) this;
        }

        public Criteria andModelIsNull() {
            addCriterion("model is null");
            return (Criteria) this;
        }

        public Criteria andModelIsNotNull() {
            addCriterion("model is not null");
            return (Criteria) this;
        }

        public Criteria andModelEqualTo(String value) {
            addCriterion("model =", value, "model");
            return (Criteria) this;
        }

        public Criteria andModelEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("model = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andModelNotEqualTo(String value) {
            addCriterion("model <>", value, "model");
            return (Criteria) this;
        }

        public Criteria andModelNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("model <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andModelGreaterThan(String value) {
            addCriterion("model >", value, "model");
            return (Criteria) this;
        }

        public Criteria andModelGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("model > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andModelGreaterThanOrEqualTo(String value) {
            addCriterion("model >=", value, "model");
            return (Criteria) this;
        }

        public Criteria andModelGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("model >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andModelLessThan(String value) {
            addCriterion("model <", value, "model");
            return (Criteria) this;
        }

        public Criteria andModelLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("model < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andModelLessThanOrEqualTo(String value) {
            addCriterion("model <=", value, "model");
            return (Criteria) this;
        }

        public Criteria andModelLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("model <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andModelLike(String value) {
            addCriterion("model like", value, "model");
            return (Criteria) this;
        }

        public Criteria andModelNotLike(String value) {
            addCriterion("model not like", value, "model");
            return (Criteria) this;
        }

        public Criteria andModelIn(List<String> values) {
            addCriterion("model in", values, "model");
            return (Criteria) this;
        }

        public Criteria andModelNotIn(List<String> values) {
            addCriterion("model not in", values, "model");
            return (Criteria) this;
        }

        public Criteria andModelBetween(String value1, String value2) {
            addCriterion("model between", value1, value2, "model");
            return (Criteria) this;
        }

        public Criteria andModelNotBetween(String value1, String value2) {
            addCriterion("model not between", value1, value2, "model");
            return (Criteria) this;
        }

        public Criteria andHiCodeIsNull() {
            addCriterion("hi_code is null");
            return (Criteria) this;
        }

        public Criteria andHiCodeIsNotNull() {
            addCriterion("hi_code is not null");
            return (Criteria) this;
        }

        public Criteria andHiCodeEqualTo(String value) {
            addCriterion("hi_code =", value, "hiCode");
            return (Criteria) this;
        }

        public Criteria andHiCodeEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hi_code = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHiCodeNotEqualTo(String value) {
            addCriterion("hi_code <>", value, "hiCode");
            return (Criteria) this;
        }

        public Criteria andHiCodeNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hi_code <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHiCodeGreaterThan(String value) {
            addCriterion("hi_code >", value, "hiCode");
            return (Criteria) this;
        }

        public Criteria andHiCodeGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hi_code > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHiCodeGreaterThanOrEqualTo(String value) {
            addCriterion("hi_code >=", value, "hiCode");
            return (Criteria) this;
        }

        public Criteria andHiCodeGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hi_code >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHiCodeLessThan(String value) {
            addCriterion("hi_code <", value, "hiCode");
            return (Criteria) this;
        }

        public Criteria andHiCodeLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hi_code < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHiCodeLessThanOrEqualTo(String value) {
            addCriterion("hi_code <=", value, "hiCode");
            return (Criteria) this;
        }

        public Criteria andHiCodeLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hi_code <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHiCodeLike(String value) {
            addCriterion("hi_code like", value, "hiCode");
            return (Criteria) this;
        }

        public Criteria andHiCodeNotLike(String value) {
            addCriterion("hi_code not like", value, "hiCode");
            return (Criteria) this;
        }

        public Criteria andHiCodeIn(List<String> values) {
            addCriterion("hi_code in", values, "hiCode");
            return (Criteria) this;
        }

        public Criteria andHiCodeNotIn(List<String> values) {
            addCriterion("hi_code not in", values, "hiCode");
            return (Criteria) this;
        }

        public Criteria andHiCodeBetween(String value1, String value2) {
            addCriterion("hi_code between", value1, value2, "hiCode");
            return (Criteria) this;
        }

        public Criteria andHiCodeNotBetween(String value1, String value2) {
            addCriterion("hi_code not between", value1, value2, "hiCode");
            return (Criteria) this;
        }

        public Criteria andDieNoIsNull() {
            addCriterion("die_no is null");
            return (Criteria) this;
        }

        public Criteria andDieNoIsNotNull() {
            addCriterion("die_no is not null");
            return (Criteria) this;
        }

        public Criteria andDieNoEqualTo(String value) {
            addCriterion("die_no =", value, "dieNo");
            return (Criteria) this;
        }

        public Criteria andDieNoEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("die_no = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDieNoNotEqualTo(String value) {
            addCriterion("die_no <>", value, "dieNo");
            return (Criteria) this;
        }

        public Criteria andDieNoNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("die_no <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDieNoGreaterThan(String value) {
            addCriterion("die_no >", value, "dieNo");
            return (Criteria) this;
        }

        public Criteria andDieNoGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("die_no > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDieNoGreaterThanOrEqualTo(String value) {
            addCriterion("die_no >=", value, "dieNo");
            return (Criteria) this;
        }

        public Criteria andDieNoGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("die_no >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDieNoLessThan(String value) {
            addCriterion("die_no <", value, "dieNo");
            return (Criteria) this;
        }

        public Criteria andDieNoLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("die_no < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDieNoLessThanOrEqualTo(String value) {
            addCriterion("die_no <=", value, "dieNo");
            return (Criteria) this;
        }

        public Criteria andDieNoLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("die_no <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDieNoLike(String value) {
            addCriterion("die_no like", value, "dieNo");
            return (Criteria) this;
        }

        public Criteria andDieNoNotLike(String value) {
            addCriterion("die_no not like", value, "dieNo");
            return (Criteria) this;
        }

        public Criteria andDieNoIn(List<String> values) {
            addCriterion("die_no in", values, "dieNo");
            return (Criteria) this;
        }

        public Criteria andDieNoNotIn(List<String> values) {
            addCriterion("die_no not in", values, "dieNo");
            return (Criteria) this;
        }

        public Criteria andDieNoBetween(String value1, String value2) {
            addCriterion("die_no between", value1, value2, "dieNo");
            return (Criteria) this;
        }

        public Criteria andDieNoNotBetween(String value1, String value2) {
            addCriterion("die_no not between", value1, value2, "dieNo");
            return (Criteria) this;
        }

        public Criteria andTypeIsNull() {
            addCriterion("type is null");
            return (Criteria) this;
        }

        public Criteria andTypeIsNotNull() {
            addCriterion("type is not null");
            return (Criteria) this;
        }

        public Criteria andTypeEqualTo(String value) {
            addCriterion("type =", value, "type");
            return (Criteria) this;
        }

        public Criteria andTypeEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("type = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andTypeNotEqualTo(String value) {
            addCriterion("type <>", value, "type");
            return (Criteria) this;
        }

        public Criteria andTypeNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("type <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andTypeGreaterThan(String value) {
            addCriterion("type >", value, "type");
            return (Criteria) this;
        }

        public Criteria andTypeGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("type > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andTypeGreaterThanOrEqualTo(String value) {
            addCriterion("type >=", value, "type");
            return (Criteria) this;
        }

        public Criteria andTypeGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("type >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andTypeLessThan(String value) {
            addCriterion("type <", value, "type");
            return (Criteria) this;
        }

        public Criteria andTypeLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("type < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andTypeLessThanOrEqualTo(String value) {
            addCriterion("type <=", value, "type");
            return (Criteria) this;
        }

        public Criteria andTypeLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("type <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andTypeLike(String value) {
            addCriterion("type like", value, "type");
            return (Criteria) this;
        }

        public Criteria andTypeNotLike(String value) {
            addCriterion("type not like", value, "type");
            return (Criteria) this;
        }

        public Criteria andTypeIn(List<String> values) {
            addCriterion("type in", values, "type");
            return (Criteria) this;
        }

        public Criteria andTypeNotIn(List<String> values) {
            addCriterion("type not in", values, "type");
            return (Criteria) this;
        }

        public Criteria andTypeBetween(String value1, String value2) {
            addCriterion("type between", value1, value2, "type");
            return (Criteria) this;
        }

        public Criteria andTypeNotBetween(String value1, String value2) {
            addCriterion("type not between", value1, value2, "type");
            return (Criteria) this;
        }

        public Criteria andCavityIsNull() {
            addCriterion("cavity is null");
            return (Criteria) this;
        }

        public Criteria andCavityIsNotNull() {
            addCriterion("cavity is not null");
            return (Criteria) this;
        }

        public Criteria andCavityEqualTo(Integer value) {
            addCriterion("cavity =", value, "cavity");
            return (Criteria) this;
        }

        public Criteria andCavityEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("cavity = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCavityNotEqualTo(Integer value) {
            addCriterion("cavity <>", value, "cavity");
            return (Criteria) this;
        }

        public Criteria andCavityNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("cavity <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCavityGreaterThan(Integer value) {
            addCriterion("cavity >", value, "cavity");
            return (Criteria) this;
        }

        public Criteria andCavityGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("cavity > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCavityGreaterThanOrEqualTo(Integer value) {
            addCriterion("cavity >=", value, "cavity");
            return (Criteria) this;
        }

        public Criteria andCavityGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("cavity >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCavityLessThan(Integer value) {
            addCriterion("cavity <", value, "cavity");
            return (Criteria) this;
        }

        public Criteria andCavityLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("cavity < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCavityLessThanOrEqualTo(Integer value) {
            addCriterion("cavity <=", value, "cavity");
            return (Criteria) this;
        }

        public Criteria andCavityLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("cavity <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCavityIn(List<Integer> values) {
            addCriterion("cavity in", values, "cavity");
            return (Criteria) this;
        }

        public Criteria andCavityNotIn(List<Integer> values) {
            addCriterion("cavity not in", values, "cavity");
            return (Criteria) this;
        }

        public Criteria andCavityBetween(Integer value1, Integer value2) {
            addCriterion("cavity between", value1, value2, "cavity");
            return (Criteria) this;
        }

        public Criteria andCavityNotBetween(Integer value1, Integer value2) {
            addCriterion("cavity not between", value1, value2, "cavity");
            return (Criteria) this;
        }

        public Criteria andGateTypeIsNull() {
            addCriterion("gate_type is null");
            return (Criteria) this;
        }

        public Criteria andGateTypeIsNotNull() {
            addCriterion("gate_type is not null");
            return (Criteria) this;
        }

        public Criteria andGateTypeEqualTo(String value) {
            addCriterion("gate_type =", value, "gateType");
            return (Criteria) this;
        }

        public Criteria andGateTypeEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("gate_type = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andGateTypeNotEqualTo(String value) {
            addCriterion("gate_type <>", value, "gateType");
            return (Criteria) this;
        }

        public Criteria andGateTypeNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("gate_type <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andGateTypeGreaterThan(String value) {
            addCriterion("gate_type >", value, "gateType");
            return (Criteria) this;
        }

        public Criteria andGateTypeGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("gate_type > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andGateTypeGreaterThanOrEqualTo(String value) {
            addCriterion("gate_type >=", value, "gateType");
            return (Criteria) this;
        }

        public Criteria andGateTypeGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("gate_type >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andGateTypeLessThan(String value) {
            addCriterion("gate_type <", value, "gateType");
            return (Criteria) this;
        }

        public Criteria andGateTypeLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("gate_type < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andGateTypeLessThanOrEqualTo(String value) {
            addCriterion("gate_type <=", value, "gateType");
            return (Criteria) this;
        }

        public Criteria andGateTypeLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("gate_type <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andGateTypeLike(String value) {
            addCriterion("gate_type like", value, "gateType");
            return (Criteria) this;
        }

        public Criteria andGateTypeNotLike(String value) {
            addCriterion("gate_type not like", value, "gateType");
            return (Criteria) this;
        }

        public Criteria andGateTypeIn(List<String> values) {
            addCriterion("gate_type in", values, "gateType");
            return (Criteria) this;
        }

        public Criteria andGateTypeNotIn(List<String> values) {
            addCriterion("gate_type not in", values, "gateType");
            return (Criteria) this;
        }

        public Criteria andGateTypeBetween(String value1, String value2) {
            addCriterion("gate_type between", value1, value2, "gateType");
            return (Criteria) this;
        }

        public Criteria andGateTypeNotBetween(String value1, String value2) {
            addCriterion("gate_type not between", value1, value2, "gateType");
            return (Criteria) this;
        }

        public Criteria andHotRunnerIsNull() {
            addCriterion("hot_runner is null");
            return (Criteria) this;
        }

        public Criteria andHotRunnerIsNotNull() {
            addCriterion("hot_runner is not null");
            return (Criteria) this;
        }

        public Criteria andHotRunnerEqualTo(Integer value) {
            addCriterion("hot_runner =", value, "hotRunner");
            return (Criteria) this;
        }

        public Criteria andHotRunnerEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hot_runner = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHotRunnerNotEqualTo(Integer value) {
            addCriterion("hot_runner <>", value, "hotRunner");
            return (Criteria) this;
        }

        public Criteria andHotRunnerNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hot_runner <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHotRunnerGreaterThan(Integer value) {
            addCriterion("hot_runner >", value, "hotRunner");
            return (Criteria) this;
        }

        public Criteria andHotRunnerGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hot_runner > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHotRunnerGreaterThanOrEqualTo(Integer value) {
            addCriterion("hot_runner >=", value, "hotRunner");
            return (Criteria) this;
        }

        public Criteria andHotRunnerGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hot_runner >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHotRunnerLessThan(Integer value) {
            addCriterion("hot_runner <", value, "hotRunner");
            return (Criteria) this;
        }

        public Criteria andHotRunnerLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hot_runner < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHotRunnerLessThanOrEqualTo(Integer value) {
            addCriterion("hot_runner <=", value, "hotRunner");
            return (Criteria) this;
        }

        public Criteria andHotRunnerLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hot_runner <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHotRunnerIn(List<Integer> values) {
            addCriterion("hot_runner in", values, "hotRunner");
            return (Criteria) this;
        }

        public Criteria andHotRunnerNotIn(List<Integer> values) {
            addCriterion("hot_runner not in", values, "hotRunner");
            return (Criteria) this;
        }

        public Criteria andHotRunnerBetween(Integer value1, Integer value2) {
            addCriterion("hot_runner between", value1, value2, "hotRunner");
            return (Criteria) this;
        }

        public Criteria andHotRunnerNotBetween(Integer value1, Integer value2) {
            addCriterion("hot_runner not between", value1, value2, "hotRunner");
            return (Criteria) this;
        }

        public Criteria andWaterScrewIsNull() {
            addCriterion("water_screw is null");
            return (Criteria) this;
        }

        public Criteria andWaterScrewIsNotNull() {
            addCriterion("water_screw is not null");
            return (Criteria) this;
        }

        public Criteria andWaterScrewEqualTo(String value) {
            addCriterion("water_screw =", value, "waterScrew");
            return (Criteria) this;
        }

        public Criteria andWaterScrewEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("water_screw = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWaterScrewNotEqualTo(String value) {
            addCriterion("water_screw <>", value, "waterScrew");
            return (Criteria) this;
        }

        public Criteria andWaterScrewNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("water_screw <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWaterScrewGreaterThan(String value) {
            addCriterion("water_screw >", value, "waterScrew");
            return (Criteria) this;
        }

        public Criteria andWaterScrewGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("water_screw > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWaterScrewGreaterThanOrEqualTo(String value) {
            addCriterion("water_screw >=", value, "waterScrew");
            return (Criteria) this;
        }

        public Criteria andWaterScrewGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("water_screw >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWaterScrewLessThan(String value) {
            addCriterion("water_screw <", value, "waterScrew");
            return (Criteria) this;
        }

        public Criteria andWaterScrewLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("water_screw < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWaterScrewLessThanOrEqualTo(String value) {
            addCriterion("water_screw <=", value, "waterScrew");
            return (Criteria) this;
        }

        public Criteria andWaterScrewLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("water_screw <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWaterScrewLike(String value) {
            addCriterion("water_screw like", value, "waterScrew");
            return (Criteria) this;
        }

        public Criteria andWaterScrewNotLike(String value) {
            addCriterion("water_screw not like", value, "waterScrew");
            return (Criteria) this;
        }

        public Criteria andWaterScrewIn(List<String> values) {
            addCriterion("water_screw in", values, "waterScrew");
            return (Criteria) this;
        }

        public Criteria andWaterScrewNotIn(List<String> values) {
            addCriterion("water_screw not in", values, "waterScrew");
            return (Criteria) this;
        }

        public Criteria andWaterScrewBetween(String value1, String value2) {
            addCriterion("water_screw between", value1, value2, "waterScrew");
            return (Criteria) this;
        }

        public Criteria andWaterScrewNotBetween(String value1, String value2) {
            addCriterion("water_screw not between", value1, value2, "waterScrew");
            return (Criteria) this;
        }

        public Criteria andOilValveIsNull() {
            addCriterion("oil_valve is null");
            return (Criteria) this;
        }

        public Criteria andOilValveIsNotNull() {
            addCriterion("oil_valve is not null");
            return (Criteria) this;
        }

        public Criteria andOilValveEqualTo(Integer value) {
            addCriterion("oil_valve =", value, "oilValve");
            return (Criteria) this;
        }

        public Criteria andOilValveEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("oil_valve = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andOilValveNotEqualTo(Integer value) {
            addCriterion("oil_valve <>", value, "oilValve");
            return (Criteria) this;
        }

        public Criteria andOilValveNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("oil_valve <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andOilValveGreaterThan(Integer value) {
            addCriterion("oil_valve >", value, "oilValve");
            return (Criteria) this;
        }

        public Criteria andOilValveGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("oil_valve > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andOilValveGreaterThanOrEqualTo(Integer value) {
            addCriterion("oil_valve >=", value, "oilValve");
            return (Criteria) this;
        }

        public Criteria andOilValveGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("oil_valve >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andOilValveLessThan(Integer value) {
            addCriterion("oil_valve <", value, "oilValve");
            return (Criteria) this;
        }

        public Criteria andOilValveLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("oil_valve < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andOilValveLessThanOrEqualTo(Integer value) {
            addCriterion("oil_valve <=", value, "oilValve");
            return (Criteria) this;
        }

        public Criteria andOilValveLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("oil_valve <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andOilValveIn(List<Integer> values) {
            addCriterion("oil_valve in", values, "oilValve");
            return (Criteria) this;
        }

        public Criteria andOilValveNotIn(List<Integer> values) {
            addCriterion("oil_valve not in", values, "oilValve");
            return (Criteria) this;
        }

        public Criteria andOilValveBetween(Integer value1, Integer value2) {
            addCriterion("oil_valve between", value1, value2, "oilValve");
            return (Criteria) this;
        }

        public Criteria andOilValveNotBetween(Integer value1, Integer value2) {
            addCriterion("oil_valve not between", value1, value2, "oilValve");
            return (Criteria) this;
        }

        public Criteria andWeightIsNull() {
            addCriterion("weight is null");
            return (Criteria) this;
        }

        public Criteria andWeightIsNotNull() {
            addCriterion("weight is not null");
            return (Criteria) this;
        }

        public Criteria andWeightEqualTo(BigDecimal value) {
            addCriterion("weight =", value, "weight");
            return (Criteria) this;
        }

        public Criteria andWeightEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("weight = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWeightNotEqualTo(BigDecimal value) {
            addCriterion("weight <>", value, "weight");
            return (Criteria) this;
        }

        public Criteria andWeightNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("weight <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWeightGreaterThan(BigDecimal value) {
            addCriterion("weight >", value, "weight");
            return (Criteria) this;
        }

        public Criteria andWeightGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("weight > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWeightGreaterThanOrEqualTo(BigDecimal value) {
            addCriterion("weight >=", value, "weight");
            return (Criteria) this;
        }

        public Criteria andWeightGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("weight >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWeightLessThan(BigDecimal value) {
            addCriterion("weight <", value, "weight");
            return (Criteria) this;
        }

        public Criteria andWeightLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("weight < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWeightLessThanOrEqualTo(BigDecimal value) {
            addCriterion("weight <=", value, "weight");
            return (Criteria) this;
        }

        public Criteria andWeightLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("weight <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWeightIn(List<BigDecimal> values) {
            addCriterion("weight in", values, "weight");
            return (Criteria) this;
        }

        public Criteria andWeightNotIn(List<BigDecimal> values) {
            addCriterion("weight not in", values, "weight");
            return (Criteria) this;
        }

        public Criteria andWeightBetween(BigDecimal value1, BigDecimal value2) {
            addCriterion("weight between", value1, value2, "weight");
            return (Criteria) this;
        }

        public Criteria andWeightNotBetween(BigDecimal value1, BigDecimal value2) {
            addCriterion("weight not between", value1, value2, "weight");
            return (Criteria) this;
        }

        public Criteria andSprueDiaIsNull() {
            addCriterion("sprue_dia is null");
            return (Criteria) this;
        }

        public Criteria andSprueDiaIsNotNull() {
            addCriterion("sprue_dia is not null");
            return (Criteria) this;
        }

        public Criteria andSprueDiaEqualTo(String value) {
            addCriterion("sprue_dia =", value, "sprueDia");
            return (Criteria) this;
        }

        public Criteria andSprueDiaEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("sprue_dia = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSprueDiaNotEqualTo(String value) {
            addCriterion("sprue_dia <>", value, "sprueDia");
            return (Criteria) this;
        }

        public Criteria andSprueDiaNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("sprue_dia <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSprueDiaGreaterThan(String value) {
            addCriterion("sprue_dia >", value, "sprueDia");
            return (Criteria) this;
        }

        public Criteria andSprueDiaGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("sprue_dia > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSprueDiaGreaterThanOrEqualTo(String value) {
            addCriterion("sprue_dia >=", value, "sprueDia");
            return (Criteria) this;
        }

        public Criteria andSprueDiaGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("sprue_dia >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSprueDiaLessThan(String value) {
            addCriterion("sprue_dia <", value, "sprueDia");
            return (Criteria) this;
        }

        public Criteria andSprueDiaLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("sprue_dia < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSprueDiaLessThanOrEqualTo(String value) {
            addCriterion("sprue_dia <=", value, "sprueDia");
            return (Criteria) this;
        }

        public Criteria andSprueDiaLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("sprue_dia <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSprueDiaLike(String value) {
            addCriterion("sprue_dia like", value, "sprueDia");
            return (Criteria) this;
        }

        public Criteria andSprueDiaNotLike(String value) {
            addCriterion("sprue_dia not like", value, "sprueDia");
            return (Criteria) this;
        }

        public Criteria andSprueDiaIn(List<String> values) {
            addCriterion("sprue_dia in", values, "sprueDia");
            return (Criteria) this;
        }

        public Criteria andSprueDiaNotIn(List<String> values) {
            addCriterion("sprue_dia not in", values, "sprueDia");
            return (Criteria) this;
        }

        public Criteria andSprueDiaBetween(String value1, String value2) {
            addCriterion("sprue_dia between", value1, value2, "sprueDia");
            return (Criteria) this;
        }

        public Criteria andSprueDiaNotBetween(String value1, String value2) {
            addCriterion("sprue_dia not between", value1, value2, "sprueDia");
            return (Criteria) this;
        }

        public Criteria andLocatingRingIsNull() {
            addCriterion("locating_ring is null");
            return (Criteria) this;
        }

        public Criteria andLocatingRingIsNotNull() {
            addCriterion("locating_ring is not null");
            return (Criteria) this;
        }

        public Criteria andLocatingRingEqualTo(Integer value) {
            addCriterion("locating_ring =", value, "locatingRing");
            return (Criteria) this;
        }

        public Criteria andLocatingRingEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("locating_ring = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLocatingRingNotEqualTo(Integer value) {
            addCriterion("locating_ring <>", value, "locatingRing");
            return (Criteria) this;
        }

        public Criteria andLocatingRingNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("locating_ring <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLocatingRingGreaterThan(Integer value) {
            addCriterion("locating_ring >", value, "locatingRing");
            return (Criteria) this;
        }

        public Criteria andLocatingRingGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("locating_ring > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLocatingRingGreaterThanOrEqualTo(Integer value) {
            addCriterion("locating_ring >=", value, "locatingRing");
            return (Criteria) this;
        }

        public Criteria andLocatingRingGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("locating_ring >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLocatingRingLessThan(Integer value) {
            addCriterion("locating_ring <", value, "locatingRing");
            return (Criteria) this;
        }

        public Criteria andLocatingRingLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("locating_ring < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLocatingRingLessThanOrEqualTo(Integer value) {
            addCriterion("locating_ring <=", value, "locatingRing");
            return (Criteria) this;
        }

        public Criteria andLocatingRingLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("locating_ring <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLocatingRingIn(List<Integer> values) {
            addCriterion("locating_ring in", values, "locatingRing");
            return (Criteria) this;
        }

        public Criteria andLocatingRingNotIn(List<Integer> values) {
            addCriterion("locating_ring not in", values, "locatingRing");
            return (Criteria) this;
        }

        public Criteria andLocatingRingBetween(Integer value1, Integer value2) {
            addCriterion("locating_ring between", value1, value2, "locatingRing");
            return (Criteria) this;
        }

        public Criteria andLocatingRingNotBetween(Integer value1, Integer value2) {
            addCriterion("locating_ring not between", value1, value2, "locatingRing");
            return (Criteria) this;
        }

        public Criteria andSizeIsNull() {
            addCriterion("size is null");
            return (Criteria) this;
        }

        public Criteria andSizeIsNotNull() {
            addCriterion("size is not null");
            return (Criteria) this;
        }

        public Criteria andSizeEqualTo(String value) {
            addCriterion("size =", value, "size");
            return (Criteria) this;
        }

        public Criteria andSizeEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("size = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSizeNotEqualTo(String value) {
            addCriterion("size <>", value, "size");
            return (Criteria) this;
        }

        public Criteria andSizeNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("size <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSizeGreaterThan(String value) {
            addCriterion("size >", value, "size");
            return (Criteria) this;
        }

        public Criteria andSizeGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("size > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSizeGreaterThanOrEqualTo(String value) {
            addCriterion("size >=", value, "size");
            return (Criteria) this;
        }

        public Criteria andSizeGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("size >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSizeLessThan(String value) {
            addCriterion("size <", value, "size");
            return (Criteria) this;
        }

        public Criteria andSizeLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("size < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSizeLessThanOrEqualTo(String value) {
            addCriterion("size <=", value, "size");
            return (Criteria) this;
        }

        public Criteria andSizeLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("size <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSizeLike(String value) {
            addCriterion("size like", value, "size");
            return (Criteria) this;
        }

        public Criteria andSizeNotLike(String value) {
            addCriterion("size not like", value, "size");
            return (Criteria) this;
        }

        public Criteria andSizeIn(List<String> values) {
            addCriterion("size in", values, "size");
            return (Criteria) this;
        }

        public Criteria andSizeNotIn(List<String> values) {
            addCriterion("size not in", values, "size");
            return (Criteria) this;
        }

        public Criteria andSizeBetween(String value1, String value2) {
            addCriterion("size between", value1, value2, "size");
            return (Criteria) this;
        }

        public Criteria andSizeNotBetween(String value1, String value2) {
            addCriterion("size not between", value1, value2, "size");
            return (Criteria) this;
        }

        public Criteria andSurfaceIsNull() {
            addCriterion("surface is null");
            return (Criteria) this;
        }

        public Criteria andSurfaceIsNotNull() {
            addCriterion("surface is not null");
            return (Criteria) this;
        }

        public Criteria andSurfaceEqualTo(String value) {
            addCriterion("surface =", value, "surface");
            return (Criteria) this;
        }

        public Criteria andSurfaceEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("surface = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSurfaceNotEqualTo(String value) {
            addCriterion("surface <>", value, "surface");
            return (Criteria) this;
        }

        public Criteria andSurfaceNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("surface <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSurfaceGreaterThan(String value) {
            addCriterion("surface >", value, "surface");
            return (Criteria) this;
        }

        public Criteria andSurfaceGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("surface > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSurfaceGreaterThanOrEqualTo(String value) {
            addCriterion("surface >=", value, "surface");
            return (Criteria) this;
        }

        public Criteria andSurfaceGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("surface >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSurfaceLessThan(String value) {
            addCriterion("surface <", value, "surface");
            return (Criteria) this;
        }

        public Criteria andSurfaceLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("surface < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSurfaceLessThanOrEqualTo(String value) {
            addCriterion("surface <=", value, "surface");
            return (Criteria) this;
        }

        public Criteria andSurfaceLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("surface <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSurfaceLike(String value) {
            addCriterion("surface like", value, "surface");
            return (Criteria) this;
        }

        public Criteria andSurfaceNotLike(String value) {
            addCriterion("surface not like", value, "surface");
            return (Criteria) this;
        }

        public Criteria andSurfaceIn(List<String> values) {
            addCriterion("surface in", values, "surface");
            return (Criteria) this;
        }

        public Criteria andSurfaceNotIn(List<String> values) {
            addCriterion("surface not in", values, "surface");
            return (Criteria) this;
        }

        public Criteria andSurfaceBetween(String value1, String value2) {
            addCriterion("surface between", value1, value2, "surface");
            return (Criteria) this;
        }

        public Criteria andSurfaceNotBetween(String value1, String value2) {
            addCriterion("surface not between", value1, value2, "surface");
            return (Criteria) this;
        }

        public Criteria andInsertSetsIsNull() {
            addCriterion("insert_sets is null");
            return (Criteria) this;
        }

        public Criteria andInsertSetsIsNotNull() {
            addCriterion("insert_sets is not null");
            return (Criteria) this;
        }

        public Criteria andInsertSetsEqualTo(Integer value) {
            addCriterion("insert_sets =", value, "insertSets");
            return (Criteria) this;
        }

        public Criteria andInsertSetsEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("insert_sets = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andInsertSetsNotEqualTo(Integer value) {
            addCriterion("insert_sets <>", value, "insertSets");
            return (Criteria) this;
        }

        public Criteria andInsertSetsNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("insert_sets <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andInsertSetsGreaterThan(Integer value) {
            addCriterion("insert_sets >", value, "insertSets");
            return (Criteria) this;
        }

        public Criteria andInsertSetsGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("insert_sets > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andInsertSetsGreaterThanOrEqualTo(Integer value) {
            addCriterion("insert_sets >=", value, "insertSets");
            return (Criteria) this;
        }

        public Criteria andInsertSetsGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("insert_sets >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andInsertSetsLessThan(Integer value) {
            addCriterion("insert_sets <", value, "insertSets");
            return (Criteria) this;
        }

        public Criteria andInsertSetsLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("insert_sets < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andInsertSetsLessThanOrEqualTo(Integer value) {
            addCriterion("insert_sets <=", value, "insertSets");
            return (Criteria) this;
        }

        public Criteria andInsertSetsLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("insert_sets <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andInsertSetsIn(List<Integer> values) {
            addCriterion("insert_sets in", values, "insertSets");
            return (Criteria) this;
        }

        public Criteria andInsertSetsNotIn(List<Integer> values) {
            addCriterion("insert_sets not in", values, "insertSets");
            return (Criteria) this;
        }

        public Criteria andInsertSetsBetween(Integer value1, Integer value2) {
            addCriterion("insert_sets between", value1, value2, "insertSets");
            return (Criteria) this;
        }

        public Criteria andInsertSetsNotBetween(Integer value1, Integer value2) {
            addCriterion("insert_sets not between", value1, value2, "insertSets");
            return (Criteria) this;
        }

        public Criteria andLiftersIsNull() {
            addCriterion("lifters is null");
            return (Criteria) this;
        }

        public Criteria andLiftersIsNotNull() {
            addCriterion("lifters is not null");
            return (Criteria) this;
        }

        public Criteria andLiftersEqualTo(Integer value) {
            addCriterion("lifters =", value, "lifters");
            return (Criteria) this;
        }

        public Criteria andLiftersEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("lifters = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLiftersNotEqualTo(Integer value) {
            addCriterion("lifters <>", value, "lifters");
            return (Criteria) this;
        }

        public Criteria andLiftersNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("lifters <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLiftersGreaterThan(Integer value) {
            addCriterion("lifters >", value, "lifters");
            return (Criteria) this;
        }

        public Criteria andLiftersGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("lifters > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLiftersGreaterThanOrEqualTo(Integer value) {
            addCriterion("lifters >=", value, "lifters");
            return (Criteria) this;
        }

        public Criteria andLiftersGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("lifters >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLiftersLessThan(Integer value) {
            addCriterion("lifters <", value, "lifters");
            return (Criteria) this;
        }

        public Criteria andLiftersLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("lifters < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLiftersLessThanOrEqualTo(Integer value) {
            addCriterion("lifters <=", value, "lifters");
            return (Criteria) this;
        }

        public Criteria andLiftersLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("lifters <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLiftersIn(List<Integer> values) {
            addCriterion("lifters in", values, "lifters");
            return (Criteria) this;
        }

        public Criteria andLiftersNotIn(List<Integer> values) {
            addCriterion("lifters not in", values, "lifters");
            return (Criteria) this;
        }

        public Criteria andLiftersBetween(Integer value1, Integer value2) {
            addCriterion("lifters between", value1, value2, "lifters");
            return (Criteria) this;
        }

        public Criteria andLiftersNotBetween(Integer value1, Integer value2) {
            addCriterion("lifters not between", value1, value2, "lifters");
            return (Criteria) this;
        }

        public Criteria andSlidersIsNull() {
            addCriterion("sliders is null");
            return (Criteria) this;
        }

        public Criteria andSlidersIsNotNull() {
            addCriterion("sliders is not null");
            return (Criteria) this;
        }

        public Criteria andSlidersEqualTo(Integer value) {
            addCriterion("sliders =", value, "sliders");
            return (Criteria) this;
        }

        public Criteria andSlidersEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("sliders = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSlidersNotEqualTo(Integer value) {
            addCriterion("sliders <>", value, "sliders");
            return (Criteria) this;
        }

        public Criteria andSlidersNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("sliders <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSlidersGreaterThan(Integer value) {
            addCriterion("sliders >", value, "sliders");
            return (Criteria) this;
        }

        public Criteria andSlidersGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("sliders > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSlidersGreaterThanOrEqualTo(Integer value) {
            addCriterion("sliders >=", value, "sliders");
            return (Criteria) this;
        }

        public Criteria andSlidersGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("sliders >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSlidersLessThan(Integer value) {
            addCriterion("sliders <", value, "sliders");
            return (Criteria) this;
        }

        public Criteria andSlidersLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("sliders < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSlidersLessThanOrEqualTo(Integer value) {
            addCriterion("sliders <=", value, "sliders");
            return (Criteria) this;
        }

        public Criteria andSlidersLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("sliders <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSlidersIn(List<Integer> values) {
            addCriterion("sliders in", values, "sliders");
            return (Criteria) this;
        }

        public Criteria andSlidersNotIn(List<Integer> values) {
            addCriterion("sliders not in", values, "sliders");
            return (Criteria) this;
        }

        public Criteria andSlidersBetween(Integer value1, Integer value2) {
            addCriterion("sliders between", value1, value2, "sliders");
            return (Criteria) this;
        }

        public Criteria andSlidersNotBetween(Integer value1, Integer value2) {
            addCriterion("sliders not between", value1, value2, "sliders");
            return (Criteria) this;
        }

        public Criteria andDatePinsIsNull() {
            addCriterion("date_pins is null");
            return (Criteria) this;
        }

        public Criteria andDatePinsIsNotNull() {
            addCriterion("date_pins is not null");
            return (Criteria) this;
        }

        public Criteria andDatePinsEqualTo(Integer value) {
            addCriterion("date_pins =", value, "datePins");
            return (Criteria) this;
        }

        public Criteria andDatePinsEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_pins = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDatePinsNotEqualTo(Integer value) {
            addCriterion("date_pins <>", value, "datePins");
            return (Criteria) this;
        }

        public Criteria andDatePinsNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_pins <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDatePinsGreaterThan(Integer value) {
            addCriterion("date_pins >", value, "datePins");
            return (Criteria) this;
        }

        public Criteria andDatePinsGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_pins > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDatePinsGreaterThanOrEqualTo(Integer value) {
            addCriterion("date_pins >=", value, "datePins");
            return (Criteria) this;
        }

        public Criteria andDatePinsGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_pins >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDatePinsLessThan(Integer value) {
            addCriterion("date_pins <", value, "datePins");
            return (Criteria) this;
        }

        public Criteria andDatePinsLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_pins < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDatePinsLessThanOrEqualTo(Integer value) {
            addCriterion("date_pins <=", value, "datePins");
            return (Criteria) this;
        }

        public Criteria andDatePinsLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_pins <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDatePinsIn(List<Integer> values) {
            addCriterion("date_pins in", values, "datePins");
            return (Criteria) this;
        }

        public Criteria andDatePinsNotIn(List<Integer> values) {
            addCriterion("date_pins not in", values, "datePins");
            return (Criteria) this;
        }

        public Criteria andDatePinsBetween(Integer value1, Integer value2) {
            addCriterion("date_pins between", value1, value2, "datePins");
            return (Criteria) this;
        }

        public Criteria andDatePinsNotBetween(Integer value1, Integer value2) {
            addCriterion("date_pins not between", value1, value2, "datePins");
            return (Criteria) this;
        }

        public Criteria andConnectorsIsNull() {
            addCriterion("connectors is null");
            return (Criteria) this;
        }

        public Criteria andConnectorsIsNotNull() {
            addCriterion("connectors is not null");
            return (Criteria) this;
        }

        public Criteria andConnectorsEqualTo(Integer value) {
            addCriterion("connectors =", value, "connectors");
            return (Criteria) this;
        }

        public Criteria andConnectorsEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("connectors = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andConnectorsNotEqualTo(Integer value) {
            addCriterion("connectors <>", value, "connectors");
            return (Criteria) this;
        }

        public Criteria andConnectorsNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("connectors <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andConnectorsGreaterThan(Integer value) {
            addCriterion("connectors >", value, "connectors");
            return (Criteria) this;
        }

        public Criteria andConnectorsGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("connectors > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andConnectorsGreaterThanOrEqualTo(Integer value) {
            addCriterion("connectors >=", value, "connectors");
            return (Criteria) this;
        }

        public Criteria andConnectorsGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("connectors >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andConnectorsLessThan(Integer value) {
            addCriterion("connectors <", value, "connectors");
            return (Criteria) this;
        }

        public Criteria andConnectorsLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("connectors < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andConnectorsLessThanOrEqualTo(Integer value) {
            addCriterion("connectors <=", value, "connectors");
            return (Criteria) this;
        }

        public Criteria andConnectorsLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("connectors <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andConnectorsIn(List<Integer> values) {
            addCriterion("connectors in", values, "connectors");
            return (Criteria) this;
        }

        public Criteria andConnectorsNotIn(List<Integer> values) {
            addCriterion("connectors not in", values, "connectors");
            return (Criteria) this;
        }

        public Criteria andConnectorsBetween(Integer value1, Integer value2) {
            addCriterion("connectors between", value1, value2, "connectors");
            return (Criteria) this;
        }

        public Criteria andConnectorsNotBetween(Integer value1, Integer value2) {
            addCriterion("connectors not between", value1, value2, "connectors");
            return (Criteria) this;
        }

        public Criteria andGasCoilsIsNull() {
            addCriterion("gas_coils is null");
            return (Criteria) this;
        }

        public Criteria andGasCoilsIsNotNull() {
            addCriterion("gas_coils is not null");
            return (Criteria) this;
        }

        public Criteria andGasCoilsEqualTo(Integer value) {
            addCriterion("gas_coils =", value, "gasCoils");
            return (Criteria) this;
        }

        public Criteria andGasCoilsEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("gas_coils = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andGasCoilsNotEqualTo(Integer value) {
            addCriterion("gas_coils <>", value, "gasCoils");
            return (Criteria) this;
        }

        public Criteria andGasCoilsNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("gas_coils <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andGasCoilsGreaterThan(Integer value) {
            addCriterion("gas_coils >", value, "gasCoils");
            return (Criteria) this;
        }

        public Criteria andGasCoilsGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("gas_coils > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andGasCoilsGreaterThanOrEqualTo(Integer value) {
            addCriterion("gas_coils >=", value, "gasCoils");
            return (Criteria) this;
        }

        public Criteria andGasCoilsGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("gas_coils >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andGasCoilsLessThan(Integer value) {
            addCriterion("gas_coils <", value, "gasCoils");
            return (Criteria) this;
        }

        public Criteria andGasCoilsLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("gas_coils < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andGasCoilsLessThanOrEqualTo(Integer value) {
            addCriterion("gas_coils <=", value, "gasCoils");
            return (Criteria) this;
        }

        public Criteria andGasCoilsLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("gas_coils <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andGasCoilsIn(List<Integer> values) {
            addCriterion("gas_coils in", values, "gasCoils");
            return (Criteria) this;
        }

        public Criteria andGasCoilsNotIn(List<Integer> values) {
            addCriterion("gas_coils not in", values, "gasCoils");
            return (Criteria) this;
        }

        public Criteria andGasCoilsBetween(Integer value1, Integer value2) {
            addCriterion("gas_coils between", value1, value2, "gasCoils");
            return (Criteria) this;
        }

        public Criteria andGasCoilsNotBetween(Integer value1, Integer value2) {
            addCriterion("gas_coils not between", value1, value2, "gasCoils");
            return (Criteria) this;
        }

        public Criteria andDateYearIsNull() {
            addCriterion("date_year is null");
            return (Criteria) this;
        }

        public Criteria andDateYearIsNotNull() {
            addCriterion("date_year is not null");
            return (Criteria) this;
        }

        public Criteria andDateYearEqualTo(Integer value) {
            addCriterion("date_year =", value, "dateYear");
            return (Criteria) this;
        }

        public Criteria andDateYearEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_year = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateYearNotEqualTo(Integer value) {
            addCriterion("date_year <>", value, "dateYear");
            return (Criteria) this;
        }

        public Criteria andDateYearNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_year <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateYearGreaterThan(Integer value) {
            addCriterion("date_year >", value, "dateYear");
            return (Criteria) this;
        }

        public Criteria andDateYearGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_year > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateYearGreaterThanOrEqualTo(Integer value) {
            addCriterion("date_year >=", value, "dateYear");
            return (Criteria) this;
        }

        public Criteria andDateYearGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_year >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateYearLessThan(Integer value) {
            addCriterion("date_year <", value, "dateYear");
            return (Criteria) this;
        }

        public Criteria andDateYearLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_year < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateYearLessThanOrEqualTo(Integer value) {
            addCriterion("date_year <=", value, "dateYear");
            return (Criteria) this;
        }

        public Criteria andDateYearLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_year <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateYearIn(List<Integer> values) {
            addCriterion("date_year in", values, "dateYear");
            return (Criteria) this;
        }

        public Criteria andDateYearNotIn(List<Integer> values) {
            addCriterion("date_year not in", values, "dateYear");
            return (Criteria) this;
        }

        public Criteria andDateYearBetween(Integer value1, Integer value2) {
            addCriterion("date_year between", value1, value2, "dateYear");
            return (Criteria) this;
        }

        public Criteria andDateYearNotBetween(Integer value1, Integer value2) {
            addCriterion("date_year not between", value1, value2, "dateYear");
            return (Criteria) this;
        }

        public Criteria andDateMonthIsNull() {
            addCriterion("date_month is null");
            return (Criteria) this;
        }

        public Criteria andDateMonthIsNotNull() {
            addCriterion("date_month is not null");
            return (Criteria) this;
        }

        public Criteria andDateMonthEqualTo(Integer value) {
            addCriterion("date_month =", value, "dateMonth");
            return (Criteria) this;
        }

        public Criteria andDateMonthEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_month = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateMonthNotEqualTo(Integer value) {
            addCriterion("date_month <>", value, "dateMonth");
            return (Criteria) this;
        }

        public Criteria andDateMonthNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_month <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateMonthGreaterThan(Integer value) {
            addCriterion("date_month >", value, "dateMonth");
            return (Criteria) this;
        }

        public Criteria andDateMonthGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_month > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateMonthGreaterThanOrEqualTo(Integer value) {
            addCriterion("date_month >=", value, "dateMonth");
            return (Criteria) this;
        }

        public Criteria andDateMonthGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_month >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateMonthLessThan(Integer value) {
            addCriterion("date_month <", value, "dateMonth");
            return (Criteria) this;
        }

        public Criteria andDateMonthLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_month < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateMonthLessThanOrEqualTo(Integer value) {
            addCriterion("date_month <=", value, "dateMonth");
            return (Criteria) this;
        }

        public Criteria andDateMonthLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_month <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateMonthIn(List<Integer> values) {
            addCriterion("date_month in", values, "dateMonth");
            return (Criteria) this;
        }

        public Criteria andDateMonthNotIn(List<Integer> values) {
            addCriterion("date_month not in", values, "dateMonth");
            return (Criteria) this;
        }

        public Criteria andDateMonthBetween(Integer value1, Integer value2) {
            addCriterion("date_month between", value1, value2, "dateMonth");
            return (Criteria) this;
        }

        public Criteria andDateMonthNotBetween(Integer value1, Integer value2) {
            addCriterion("date_month not between", value1, value2, "dateMonth");
            return (Criteria) this;
        }

        public Criteria andDateDayIsNull() {
            addCriterion("date_day is null");
            return (Criteria) this;
        }

        public Criteria andDateDayIsNotNull() {
            addCriterion("date_day is not null");
            return (Criteria) this;
        }

        public Criteria andDateDayEqualTo(Integer value) {
            addCriterion("date_day =", value, "dateDay");
            return (Criteria) this;
        }

        public Criteria andDateDayEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_day = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateDayNotEqualTo(Integer value) {
            addCriterion("date_day <>", value, "dateDay");
            return (Criteria) this;
        }

        public Criteria andDateDayNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_day <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateDayGreaterThan(Integer value) {
            addCriterion("date_day >", value, "dateDay");
            return (Criteria) this;
        }

        public Criteria andDateDayGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_day > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateDayGreaterThanOrEqualTo(Integer value) {
            addCriterion("date_day >=", value, "dateDay");
            return (Criteria) this;
        }

        public Criteria andDateDayGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_day >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateDayLessThan(Integer value) {
            addCriterion("date_day <", value, "dateDay");
            return (Criteria) this;
        }

        public Criteria andDateDayLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_day < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateDayLessThanOrEqualTo(Integer value) {
            addCriterion("date_day <=", value, "dateDay");
            return (Criteria) this;
        }

        public Criteria andDateDayLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("date_day <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDateDayIn(List<Integer> values) {
            addCriterion("date_day in", values, "dateDay");
            return (Criteria) this;
        }

        public Criteria andDateDayNotIn(List<Integer> values) {
            addCriterion("date_day not in", values, "dateDay");
            return (Criteria) this;
        }

        public Criteria andDateDayBetween(Integer value1, Integer value2) {
            addCriterion("date_day between", value1, value2, "dateDay");
            return (Criteria) this;
        }

        public Criteria andDateDayNotBetween(Integer value1, Integer value2) {
            addCriterion("date_day not between", value1, value2, "dateDay");
            return (Criteria) this;
        }

        public Criteria andMoldTempIsNull() {
            addCriterion("mold_temp is null");
            return (Criteria) this;
        }

        public Criteria andMoldTempIsNotNull() {
            addCriterion("mold_temp is not null");
            return (Criteria) this;
        }

        public Criteria andMoldTempEqualTo(String value) {
            addCriterion("mold_temp =", value, "moldTemp");
            return (Criteria) this;
        }

        public Criteria andMoldTempEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_temp = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldTempNotEqualTo(String value) {
            addCriterion("mold_temp <>", value, "moldTemp");
            return (Criteria) this;
        }

        public Criteria andMoldTempNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_temp <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldTempGreaterThan(String value) {
            addCriterion("mold_temp >", value, "moldTemp");
            return (Criteria) this;
        }

        public Criteria andMoldTempGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_temp > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldTempGreaterThanOrEqualTo(String value) {
            addCriterion("mold_temp >=", value, "moldTemp");
            return (Criteria) this;
        }

        public Criteria andMoldTempGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_temp >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldTempLessThan(String value) {
            addCriterion("mold_temp <", value, "moldTemp");
            return (Criteria) this;
        }

        public Criteria andMoldTempLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_temp < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldTempLessThanOrEqualTo(String value) {
            addCriterion("mold_temp <=", value, "moldTemp");
            return (Criteria) this;
        }

        public Criteria andMoldTempLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_temp <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldTempLike(String value) {
            addCriterion("mold_temp like", value, "moldTemp");
            return (Criteria) this;
        }

        public Criteria andMoldTempNotLike(String value) {
            addCriterion("mold_temp not like", value, "moldTemp");
            return (Criteria) this;
        }

        public Criteria andMoldTempIn(List<String> values) {
            addCriterion("mold_temp in", values, "moldTemp");
            return (Criteria) this;
        }

        public Criteria andMoldTempNotIn(List<String> values) {
            addCriterion("mold_temp not in", values, "moldTemp");
            return (Criteria) this;
        }

        public Criteria andMoldTempBetween(String value1, String value2) {
            addCriterion("mold_temp between", value1, value2, "moldTemp");
            return (Criteria) this;
        }

        public Criteria andMoldTempNotBetween(String value1, String value2) {
            addCriterion("mold_temp not between", value1, value2, "moldTemp");
            return (Criteria) this;
        }

        public Criteria andPlasticColorIsNull() {
            addCriterion("plastic_color is null");
            return (Criteria) this;
        }

        public Criteria andPlasticColorIsNotNull() {
            addCriterion("plastic_color is not null");
            return (Criteria) this;
        }

        public Criteria andPlasticColorEqualTo(String value) {
            addCriterion("plastic_color =", value, "plasticColor");
            return (Criteria) this;
        }

        public Criteria andPlasticColorEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("plastic_color = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andPlasticColorNotEqualTo(String value) {
            addCriterion("plastic_color <>", value, "plasticColor");
            return (Criteria) this;
        }

        public Criteria andPlasticColorNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("plastic_color <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andPlasticColorGreaterThan(String value) {
            addCriterion("plastic_color >", value, "plasticColor");
            return (Criteria) this;
        }

        public Criteria andPlasticColorGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("plastic_color > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andPlasticColorGreaterThanOrEqualTo(String value) {
            addCriterion("plastic_color >=", value, "plasticColor");
            return (Criteria) this;
        }

        public Criteria andPlasticColorGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("plastic_color >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andPlasticColorLessThan(String value) {
            addCriterion("plastic_color <", value, "plasticColor");
            return (Criteria) this;
        }

        public Criteria andPlasticColorLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("plastic_color < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andPlasticColorLessThanOrEqualTo(String value) {
            addCriterion("plastic_color <=", value, "plasticColor");
            return (Criteria) this;
        }

        public Criteria andPlasticColorLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("plastic_color <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andPlasticColorLike(String value) {
            addCriterion("plastic_color like", value, "plasticColor");
            return (Criteria) this;
        }

        public Criteria andPlasticColorNotLike(String value) {
            addCriterion("plastic_color not like", value, "plasticColor");
            return (Criteria) this;
        }

        public Criteria andPlasticColorIn(List<String> values) {
            addCriterion("plastic_color in", values, "plasticColor");
            return (Criteria) this;
        }

        public Criteria andPlasticColorNotIn(List<String> values) {
            addCriterion("plastic_color not in", values, "plasticColor");
            return (Criteria) this;
        }

        public Criteria andPlasticColorBetween(String value1, String value2) {
            addCriterion("plastic_color between", value1, value2, "plasticColor");
            return (Criteria) this;
        }

        public Criteria andPlasticColorNotBetween(String value1, String value2) {
            addCriterion("plastic_color not between", value1, value2, "plasticColor");
            return (Criteria) this;
        }

        public Criteria andPlasticPropIsNull() {
            addCriterion("plastic_prop is null");
            return (Criteria) this;
        }

        public Criteria andPlasticPropIsNotNull() {
            addCriterion("plastic_prop is not null");
            return (Criteria) this;
        }

        public Criteria andPlasticPropEqualTo(String value) {
            addCriterion("plastic_prop =", value, "plasticProp");
            return (Criteria) this;
        }

        public Criteria andPlasticPropEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("plastic_prop = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andPlasticPropNotEqualTo(String value) {
            addCriterion("plastic_prop <>", value, "plasticProp");
            return (Criteria) this;
        }

        public Criteria andPlasticPropNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("plastic_prop <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andPlasticPropGreaterThan(String value) {
            addCriterion("plastic_prop >", value, "plasticProp");
            return (Criteria) this;
        }

        public Criteria andPlasticPropGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("plastic_prop > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andPlasticPropGreaterThanOrEqualTo(String value) {
            addCriterion("plastic_prop >=", value, "plasticProp");
            return (Criteria) this;
        }

        public Criteria andPlasticPropGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("plastic_prop >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andPlasticPropLessThan(String value) {
            addCriterion("plastic_prop <", value, "plasticProp");
            return (Criteria) this;
        }

        public Criteria andPlasticPropLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("plastic_prop < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andPlasticPropLessThanOrEqualTo(String value) {
            addCriterion("plastic_prop <=", value, "plasticProp");
            return (Criteria) this;
        }

        public Criteria andPlasticPropLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("plastic_prop <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andPlasticPropLike(String value) {
            addCriterion("plastic_prop like", value, "plasticProp");
            return (Criteria) this;
        }

        public Criteria andPlasticPropNotLike(String value) {
            addCriterion("plastic_prop not like", value, "plasticProp");
            return (Criteria) this;
        }

        public Criteria andPlasticPropIn(List<String> values) {
            addCriterion("plastic_prop in", values, "plasticProp");
            return (Criteria) this;
        }

        public Criteria andPlasticPropNotIn(List<String> values) {
            addCriterion("plastic_prop not in", values, "plasticProp");
            return (Criteria) this;
        }

        public Criteria andPlasticPropBetween(String value1, String value2) {
            addCriterion("plastic_prop between", value1, value2, "plasticProp");
            return (Criteria) this;
        }

        public Criteria andPlasticPropNotBetween(String value1, String value2) {
            addCriterion("plastic_prop not between", value1, value2, "plasticProp");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialIsNull() {
            addCriterion("core_material is null");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialIsNotNull() {
            addCriterion("core_material is not null");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialEqualTo(String value) {
            addCriterion("core_material =", value, "coreMaterial");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("core_material = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCoreMaterialNotEqualTo(String value) {
            addCriterion("core_material <>", value, "coreMaterial");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("core_material <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCoreMaterialGreaterThan(String value) {
            addCriterion("core_material >", value, "coreMaterial");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("core_material > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCoreMaterialGreaterThanOrEqualTo(String value) {
            addCriterion("core_material >=", value, "coreMaterial");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("core_material >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCoreMaterialLessThan(String value) {
            addCriterion("core_material <", value, "coreMaterial");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("core_material < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCoreMaterialLessThanOrEqualTo(String value) {
            addCriterion("core_material <=", value, "coreMaterial");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("core_material <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCoreMaterialLike(String value) {
            addCriterion("core_material like", value, "coreMaterial");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialNotLike(String value) {
            addCriterion("core_material not like", value, "coreMaterial");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialIn(List<String> values) {
            addCriterion("core_material in", values, "coreMaterial");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialNotIn(List<String> values) {
            addCriterion("core_material not in", values, "coreMaterial");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialBetween(String value1, String value2) {
            addCriterion("core_material between", value1, value2, "coreMaterial");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialNotBetween(String value1, String value2) {
            addCriterion("core_material not between", value1, value2, "coreMaterial");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteIsNull() {
            addCriterion("special_note is null");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteIsNotNull() {
            addCriterion("special_note is not null");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteEqualTo(String value) {
            addCriterion("special_note =", value, "specialNote");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("special_note = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSpecialNoteNotEqualTo(String value) {
            addCriterion("special_note <>", value, "specialNote");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("special_note <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSpecialNoteGreaterThan(String value) {
            addCriterion("special_note >", value, "specialNote");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("special_note > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSpecialNoteGreaterThanOrEqualTo(String value) {
            addCriterion("special_note >=", value, "specialNote");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("special_note >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSpecialNoteLessThan(String value) {
            addCriterion("special_note <", value, "specialNote");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("special_note < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSpecialNoteLessThanOrEqualTo(String value) {
            addCriterion("special_note <=", value, "specialNote");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("special_note <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andSpecialNoteLike(String value) {
            addCriterion("special_note like", value, "specialNote");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteNotLike(String value) {
            addCriterion("special_note not like", value, "specialNote");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteIn(List<String> values) {
            addCriterion("special_note in", values, "specialNote");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteNotIn(List<String> values) {
            addCriterion("special_note not in", values, "specialNote");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteBetween(String value1, String value2) {
            addCriterion("special_note between", value1, value2, "specialNote");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteNotBetween(String value1, String value2) {
            addCriterion("special_note not between", value1, value2, "specialNote");
            return (Criteria) this;
        }

        public Criteria andReceiveDateIsNull() {
            addCriterion("receive_date is null");
            return (Criteria) this;
        }

        public Criteria andReceiveDateIsNotNull() {
            addCriterion("receive_date is not null");
            return (Criteria) this;
        }

        public Criteria andReceiveDateEqualTo(Date value) {
            addCriterionForJDBCDate("receive_date =", value, "receiveDate");
            return (Criteria) this;
        }

        public Criteria andReceiveDateEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("receive_date = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andReceiveDateNotEqualTo(Date value) {
            addCriterionForJDBCDate("receive_date <>", value, "receiveDate");
            return (Criteria) this;
        }

        public Criteria andReceiveDateNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("receive_date <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andReceiveDateGreaterThan(Date value) {
            addCriterionForJDBCDate("receive_date >", value, "receiveDate");
            return (Criteria) this;
        }

        public Criteria andReceiveDateGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("receive_date > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andReceiveDateGreaterThanOrEqualTo(Date value) {
            addCriterionForJDBCDate("receive_date >=", value, "receiveDate");
            return (Criteria) this;
        }

        public Criteria andReceiveDateGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("receive_date >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andReceiveDateLessThan(Date value) {
            addCriterionForJDBCDate("receive_date <", value, "receiveDate");
            return (Criteria) this;
        }

        public Criteria andReceiveDateLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("receive_date < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andReceiveDateLessThanOrEqualTo(Date value) {
            addCriterionForJDBCDate("receive_date <=", value, "receiveDate");
            return (Criteria) this;
        }

        public Criteria andReceiveDateLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("receive_date <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andReceiveDateIn(List<Date> values) {
            addCriterionForJDBCDate("receive_date in", values, "receiveDate");
            return (Criteria) this;
        }

        public Criteria andReceiveDateNotIn(List<Date> values) {
            addCriterionForJDBCDate("receive_date not in", values, "receiveDate");
            return (Criteria) this;
        }

        public Criteria andReceiveDateBetween(Date value1, Date value2) {
            addCriterionForJDBCDate("receive_date between", value1, value2, "receiveDate");
            return (Criteria) this;
        }

        public Criteria andReceiveDateNotBetween(Date value1, Date value2) {
            addCriterionForJDBCDate("receive_date not between", value1, value2, "receiveDate");
            return (Criteria) this;
        }

        public Criteria andHskClassIsNull() {
            addCriterion("hsk_class is null");
            return (Criteria) this;
        }

        public Criteria andHskClassIsNotNull() {
            addCriterion("hsk_class is not null");
            return (Criteria) this;
        }

        public Criteria andHskClassEqualTo(String value) {
            addCriterion("hsk_class =", value, "hskClass");
            return (Criteria) this;
        }

        public Criteria andHskClassEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hsk_class = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHskClassNotEqualTo(String value) {
            addCriterion("hsk_class <>", value, "hskClass");
            return (Criteria) this;
        }

        public Criteria andHskClassNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hsk_class <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHskClassGreaterThan(String value) {
            addCriterion("hsk_class >", value, "hskClass");
            return (Criteria) this;
        }

        public Criteria andHskClassGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hsk_class > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHskClassGreaterThanOrEqualTo(String value) {
            addCriterion("hsk_class >=", value, "hskClass");
            return (Criteria) this;
        }

        public Criteria andHskClassGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hsk_class >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHskClassLessThan(String value) {
            addCriterion("hsk_class <", value, "hskClass");
            return (Criteria) this;
        }

        public Criteria andHskClassLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hsk_class < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHskClassLessThanOrEqualTo(String value) {
            addCriterion("hsk_class <=", value, "hskClass");
            return (Criteria) this;
        }

        public Criteria andHskClassLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hsk_class <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHskClassLike(String value) {
            addCriterion("hsk_class like", value, "hskClass");
            return (Criteria) this;
        }

        public Criteria andHskClassNotLike(String value) {
            addCriterion("hsk_class not like", value, "hskClass");
            return (Criteria) this;
        }

        public Criteria andHskClassIn(List<String> values) {
            addCriterion("hsk_class in", values, "hskClass");
            return (Criteria) this;
        }

        public Criteria andHskClassNotIn(List<String> values) {
            addCriterion("hsk_class not in", values, "hskClass");
            return (Criteria) this;
        }

        public Criteria andHskClassBetween(String value1, String value2) {
            addCriterion("hsk_class between", value1, value2, "hskClass");
            return (Criteria) this;
        }

        public Criteria andHskClassNotBetween(String value1, String value2) {
            addCriterion("hsk_class not between", value1, value2, "hskClass");
            return (Criteria) this;
        }

        public Criteria andHskPosIsNull() {
            addCriterion("hsk_pos is null");
            return (Criteria) this;
        }

        public Criteria andHskPosIsNotNull() {
            addCriterion("hsk_pos is not null");
            return (Criteria) this;
        }

        public Criteria andHskPosEqualTo(String value) {
            addCriterion("hsk_pos =", value, "hskPos");
            return (Criteria) this;
        }

        public Criteria andHskPosEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hsk_pos = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHskPosNotEqualTo(String value) {
            addCriterion("hsk_pos <>", value, "hskPos");
            return (Criteria) this;
        }

        public Criteria andHskPosNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hsk_pos <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHskPosGreaterThan(String value) {
            addCriterion("hsk_pos >", value, "hskPos");
            return (Criteria) this;
        }

        public Criteria andHskPosGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hsk_pos > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHskPosGreaterThanOrEqualTo(String value) {
            addCriterion("hsk_pos >=", value, "hskPos");
            return (Criteria) this;
        }

        public Criteria andHskPosGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hsk_pos >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHskPosLessThan(String value) {
            addCriterion("hsk_pos <", value, "hskPos");
            return (Criteria) this;
        }

        public Criteria andHskPosLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hsk_pos < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHskPosLessThanOrEqualTo(String value) {
            addCriterion("hsk_pos <=", value, "hskPos");
            return (Criteria) this;
        }

        public Criteria andHskPosLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("hsk_pos <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andHskPosLike(String value) {
            addCriterion("hsk_pos like", value, "hskPos");
            return (Criteria) this;
        }

        public Criteria andHskPosNotLike(String value) {
            addCriterion("hsk_pos not like", value, "hskPos");
            return (Criteria) this;
        }

        public Criteria andHskPosIn(List<String> values) {
            addCriterion("hsk_pos in", values, "hskPos");
            return (Criteria) this;
        }

        public Criteria andHskPosNotIn(List<String> values) {
            addCriterion("hsk_pos not in", values, "hskPos");
            return (Criteria) this;
        }

        public Criteria andHskPosBetween(String value1, String value2) {
            addCriterion("hsk_pos between", value1, value2, "hskPos");
            return (Criteria) this;
        }

        public Criteria andHskPosNotBetween(String value1, String value2) {
            addCriterion("hsk_pos not between", value1, value2, "hskPos");
            return (Criteria) this;
        }

        public Criteria andMoldPosIsNull() {
            addCriterion("mold_pos is null");
            return (Criteria) this;
        }

        public Criteria andMoldPosIsNotNull() {
            addCriterion("mold_pos is not null");
            return (Criteria) this;
        }

        public Criteria andMoldPosEqualTo(String value) {
            addCriterion("mold_pos =", value, "moldPos");
            return (Criteria) this;
        }

        public Criteria andMoldPosEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_pos = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldPosNotEqualTo(String value) {
            addCriterion("mold_pos <>", value, "moldPos");
            return (Criteria) this;
        }

        public Criteria andMoldPosNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_pos <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldPosGreaterThan(String value) {
            addCriterion("mold_pos >", value, "moldPos");
            return (Criteria) this;
        }

        public Criteria andMoldPosGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_pos > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldPosGreaterThanOrEqualTo(String value) {
            addCriterion("mold_pos >=", value, "moldPos");
            return (Criteria) this;
        }

        public Criteria andMoldPosGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_pos >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldPosLessThan(String value) {
            addCriterion("mold_pos <", value, "moldPos");
            return (Criteria) this;
        }

        public Criteria andMoldPosLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_pos < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldPosLessThanOrEqualTo(String value) {
            addCriterion("mold_pos <=", value, "moldPos");
            return (Criteria) this;
        }

        public Criteria andMoldPosLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("mold_pos <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMoldPosLike(String value) {
            addCriterion("mold_pos like", value, "moldPos");
            return (Criteria) this;
        }

        public Criteria andMoldPosNotLike(String value) {
            addCriterion("mold_pos not like", value, "moldPos");
            return (Criteria) this;
        }

        public Criteria andMoldPosIn(List<String> values) {
            addCriterion("mold_pos in", values, "moldPos");
            return (Criteria) this;
        }

        public Criteria andMoldPosNotIn(List<String> values) {
            addCriterion("mold_pos not in", values, "moldPos");
            return (Criteria) this;
        }

        public Criteria andMoldPosBetween(String value1, String value2) {
            addCriterion("mold_pos between", value1, value2, "moldPos");
            return (Criteria) this;
        }

        public Criteria andMoldPosNotBetween(String value1, String value2) {
            addCriterion("mold_pos not between", value1, value2, "moldPos");
            return (Criteria) this;
        }

        public Criteria andConditionIsNull() {
            addCriterion("condition is null");
            return (Criteria) this;
        }

        public Criteria andConditionIsNotNull() {
            addCriterion("condition is not null");
            return (Criteria) this;
        }

        public Criteria andConditionEqualTo(String value) {
            addCriterion("condition =", value, "condition");
            return (Criteria) this;
        }

        public Criteria andConditionEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("condition = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andConditionNotEqualTo(String value) {
            addCriterion("condition <>", value, "condition");
            return (Criteria) this;
        }

        public Criteria andConditionNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("condition <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andConditionGreaterThan(String value) {
            addCriterion("condition >", value, "condition");
            return (Criteria) this;
        }

        public Criteria andConditionGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("condition > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andConditionGreaterThanOrEqualTo(String value) {
            addCriterion("condition >=", value, "condition");
            return (Criteria) this;
        }

        public Criteria andConditionGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("condition >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andConditionLessThan(String value) {
            addCriterion("condition <", value, "condition");
            return (Criteria) this;
        }

        public Criteria andConditionLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("condition < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andConditionLessThanOrEqualTo(String value) {
            addCriterion("condition <=", value, "condition");
            return (Criteria) this;
        }

        public Criteria andConditionLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("condition <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andConditionLike(String value) {
            addCriterion("condition like", value, "condition");
            return (Criteria) this;
        }

        public Criteria andConditionNotLike(String value) {
            addCriterion("condition not like", value, "condition");
            return (Criteria) this;
        }

        public Criteria andConditionIn(List<String> values) {
            addCriterion("condition in", values, "condition");
            return (Criteria) this;
        }

        public Criteria andConditionNotIn(List<String> values) {
            addCriterion("condition not in", values, "condition");
            return (Criteria) this;
        }

        public Criteria andConditionBetween(String value1, String value2) {
            addCriterion("condition between", value1, value2, "condition");
            return (Criteria) this;
        }

        public Criteria andConditionNotBetween(String value1, String value2) {
            addCriterion("condition not between", value1, value2, "condition");
            return (Criteria) this;
        }

        public Criteria andStatusIsNull() {
            addCriterion("status is null");
            return (Criteria) this;
        }

        public Criteria andStatusIsNotNull() {
            addCriterion("status is not null");
            return (Criteria) this;
        }

        public Criteria andStatusEqualTo(String value) {
            addCriterion("status =", value, "status");
            return (Criteria) this;
        }

        public Criteria andStatusEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("status = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andStatusNotEqualTo(String value) {
            addCriterion("status <>", value, "status");
            return (Criteria) this;
        }

        public Criteria andStatusNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("status <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andStatusGreaterThan(String value) {
            addCriterion("status >", value, "status");
            return (Criteria) this;
        }

        public Criteria andStatusGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("status > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andStatusGreaterThanOrEqualTo(String value) {
            addCriterion("status >=", value, "status");
            return (Criteria) this;
        }

        public Criteria andStatusGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("status >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andStatusLessThan(String value) {
            addCriterion("status <", value, "status");
            return (Criteria) this;
        }

        public Criteria andStatusLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("status < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andStatusLessThanOrEqualTo(String value) {
            addCriterion("status <=", value, "status");
            return (Criteria) this;
        }

        public Criteria andStatusLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("status <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andStatusLike(String value) {
            addCriterion("status like", value, "status");
            return (Criteria) this;
        }

        public Criteria andStatusNotLike(String value) {
            addCriterion("status not like", value, "status");
            return (Criteria) this;
        }

        public Criteria andStatusIn(List<String> values) {
            addCriterion("status in", values, "status");
            return (Criteria) this;
        }

        public Criteria andStatusNotIn(List<String> values) {
            addCriterion("status not in", values, "status");
            return (Criteria) this;
        }

        public Criteria andStatusBetween(String value1, String value2) {
            addCriterion("status between", value1, value2, "status");
            return (Criteria) this;
        }

        public Criteria andStatusNotBetween(String value1, String value2) {
            addCriterion("status not between", value1, value2, "status");
            return (Criteria) this;
        }

        public Criteria andStageIsNull() {
            addCriterion("stage is null");
            return (Criteria) this;
        }

        public Criteria andStageIsNotNull() {
            addCriterion("stage is not null");
            return (Criteria) this;
        }

        public Criteria andStageEqualTo(String value) {
            addCriterion("stage =", value, "stage");
            return (Criteria) this;
        }

        public Criteria andStageEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("stage = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andStageNotEqualTo(String value) {
            addCriterion("stage <>", value, "stage");
            return (Criteria) this;
        }

        public Criteria andStageNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("stage <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andStageGreaterThan(String value) {
            addCriterion("stage >", value, "stage");
            return (Criteria) this;
        }

        public Criteria andStageGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("stage > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andStageGreaterThanOrEqualTo(String value) {
            addCriterion("stage >=", value, "stage");
            return (Criteria) this;
        }

        public Criteria andStageGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("stage >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andStageLessThan(String value) {
            addCriterion("stage <", value, "stage");
            return (Criteria) this;
        }

        public Criteria andStageLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("stage < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andStageLessThanOrEqualTo(String value) {
            addCriterion("stage <=", value, "stage");
            return (Criteria) this;
        }

        public Criteria andStageLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("stage <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andStageLike(String value) {
            addCriterion("stage like", value, "stage");
            return (Criteria) this;
        }

        public Criteria andStageNotLike(String value) {
            addCriterion("stage not like", value, "stage");
            return (Criteria) this;
        }

        public Criteria andStageIn(List<String> values) {
            addCriterion("stage in", values, "stage");
            return (Criteria) this;
        }

        public Criteria andStageNotIn(List<String> values) {
            addCriterion("stage not in", values, "stage");
            return (Criteria) this;
        }

        public Criteria andStageBetween(String value1, String value2) {
            addCriterion("stage between", value1, value2, "stage");
            return (Criteria) this;
        }

        public Criteria andStageNotBetween(String value1, String value2) {
            addCriterion("stage not between", value1, value2, "stage");
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsIsNull() {
            addCriterion("warranty_shots is null");
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsIsNotNull() {
            addCriterion("warranty_shots is not null");
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsEqualTo(Long value) {
            addCriterion("warranty_shots =", value, "warrantyShots");
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("warranty_shots = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsNotEqualTo(Long value) {
            addCriterion("warranty_shots <>", value, "warrantyShots");
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("warranty_shots <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsGreaterThan(Long value) {
            addCriterion("warranty_shots >", value, "warrantyShots");
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("warranty_shots > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsGreaterThanOrEqualTo(Long value) {
            addCriterion("warranty_shots >=", value, "warrantyShots");
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("warranty_shots >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsLessThan(Long value) {
            addCriterion("warranty_shots <", value, "warrantyShots");
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("warranty_shots < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsLessThanOrEqualTo(Long value) {
            addCriterion("warranty_shots <=", value, "warrantyShots");
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("warranty_shots <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsIn(List<Long> values) {
            addCriterion("warranty_shots in", values, "warrantyShots");
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsNotIn(List<Long> values) {
            addCriterion("warranty_shots not in", values, "warrantyShots");
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsBetween(Long value1, Long value2) {
            addCriterion("warranty_shots between", value1, value2, "warrantyShots");
            return (Criteria) this;
        }

        public Criteria andWarrantyShotsNotBetween(Long value1, Long value2) {
            addCriterion("warranty_shots not between", value1, value2, "warrantyShots");
            return (Criteria) this;
        }

        public Criteria andTotalShotsIsNull() {
            addCriterion("total_shots is null");
            return (Criteria) this;
        }

        public Criteria andTotalShotsIsNotNull() {
            addCriterion("total_shots is not null");
            return (Criteria) this;
        }

        public Criteria andTotalShotsEqualTo(Long value) {
            addCriterion("total_shots =", value, "totalShots");
            return (Criteria) this;
        }

        public Criteria andTotalShotsEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("total_shots = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andTotalShotsNotEqualTo(Long value) {
            addCriterion("total_shots <>", value, "totalShots");
            return (Criteria) this;
        }

        public Criteria andTotalShotsNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("total_shots <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andTotalShotsGreaterThan(Long value) {
            addCriterion("total_shots >", value, "totalShots");
            return (Criteria) this;
        }

        public Criteria andTotalShotsGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("total_shots > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andTotalShotsGreaterThanOrEqualTo(Long value) {
            addCriterion("total_shots >=", value, "totalShots");
            return (Criteria) this;
        }

        public Criteria andTotalShotsGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("total_shots >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andTotalShotsLessThan(Long value) {
            addCriterion("total_shots <", value, "totalShots");
            return (Criteria) this;
        }

        public Criteria andTotalShotsLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("total_shots < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andTotalShotsLessThanOrEqualTo(Long value) {
            addCriterion("total_shots <=", value, "totalShots");
            return (Criteria) this;
        }

        public Criteria andTotalShotsLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("total_shots <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andTotalShotsIn(List<Long> values) {
            addCriterion("total_shots in", values, "totalShots");
            return (Criteria) this;
        }

        public Criteria andTotalShotsNotIn(List<Long> values) {
            addCriterion("total_shots not in", values, "totalShots");
            return (Criteria) this;
        }

        public Criteria andTotalShotsBetween(Long value1, Long value2) {
            addCriterion("total_shots between", value1, value2, "totalShots");
            return (Criteria) this;
        }

        public Criteria andTotalShotsNotBetween(Long value1, Long value2) {
            addCriterion("total_shots not between", value1, value2, "totalShots");
            return (Criteria) this;
        }

        public Criteria andLastProdDateIsNull() {
            addCriterion("last_prod_date is null");
            return (Criteria) this;
        }

        public Criteria andLastProdDateIsNotNull() {
            addCriterion("last_prod_date is not null");
            return (Criteria) this;
        }

        public Criteria andLastProdDateEqualTo(Date value) {
            addCriterionForJDBCDate("last_prod_date =", value, "lastProdDate");
            return (Criteria) this;
        }

        public Criteria andLastProdDateEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("last_prod_date = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLastProdDateNotEqualTo(Date value) {
            addCriterionForJDBCDate("last_prod_date <>", value, "lastProdDate");
            return (Criteria) this;
        }

        public Criteria andLastProdDateNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("last_prod_date <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLastProdDateGreaterThan(Date value) {
            addCriterionForJDBCDate("last_prod_date >", value, "lastProdDate");
            return (Criteria) this;
        }

        public Criteria andLastProdDateGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("last_prod_date > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLastProdDateGreaterThanOrEqualTo(Date value) {
            addCriterionForJDBCDate("last_prod_date >=", value, "lastProdDate");
            return (Criteria) this;
        }

        public Criteria andLastProdDateGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("last_prod_date >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLastProdDateLessThan(Date value) {
            addCriterionForJDBCDate("last_prod_date <", value, "lastProdDate");
            return (Criteria) this;
        }

        public Criteria andLastProdDateLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("last_prod_date < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLastProdDateLessThanOrEqualTo(Date value) {
            addCriterionForJDBCDate("last_prod_date <=", value, "lastProdDate");
            return (Criteria) this;
        }

        public Criteria andLastProdDateLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("last_prod_date <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLastProdDateIn(List<Date> values) {
            addCriterionForJDBCDate("last_prod_date in", values, "lastProdDate");
            return (Criteria) this;
        }

        public Criteria andLastProdDateNotIn(List<Date> values) {
            addCriterionForJDBCDate("last_prod_date not in", values, "lastProdDate");
            return (Criteria) this;
        }

        public Criteria andLastProdDateBetween(Date value1, Date value2) {
            addCriterionForJDBCDate("last_prod_date between", value1, value2, "lastProdDate");
            return (Criteria) this;
        }

        public Criteria andLastProdDateNotBetween(Date value1, Date value2) {
            addCriterionForJDBCDate("last_prod_date not between", value1, value2, "lastProdDate");
            return (Criteria) this;
        }

        public Criteria andLastMaintDateIsNull() {
            addCriterion("last_maint_date is null");
            return (Criteria) this;
        }

        public Criteria andLastMaintDateIsNotNull() {
            addCriterion("last_maint_date is not null");
            return (Criteria) this;
        }

        public Criteria andLastMaintDateEqualTo(Date value) {
            addCriterionForJDBCDate("last_maint_date =", value, "lastMaintDate");
            return (Criteria) this;
        }

        public Criteria andLastMaintDateEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("last_maint_date = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLastMaintDateNotEqualTo(Date value) {
            addCriterionForJDBCDate("last_maint_date <>", value, "lastMaintDate");
            return (Criteria) this;
        }

        public Criteria andLastMaintDateNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("last_maint_date <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLastMaintDateGreaterThan(Date value) {
            addCriterionForJDBCDate("last_maint_date >", value, "lastMaintDate");
            return (Criteria) this;
        }

        public Criteria andLastMaintDateGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("last_maint_date > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLastMaintDateGreaterThanOrEqualTo(Date value) {
            addCriterionForJDBCDate("last_maint_date >=", value, "lastMaintDate");
            return (Criteria) this;
        }

        public Criteria andLastMaintDateGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("last_maint_date >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLastMaintDateLessThan(Date value) {
            addCriterionForJDBCDate("last_maint_date <", value, "lastMaintDate");
            return (Criteria) this;
        }

        public Criteria andLastMaintDateLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("last_maint_date < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLastMaintDateLessThanOrEqualTo(Date value) {
            addCriterionForJDBCDate("last_maint_date <=", value, "lastMaintDate");
            return (Criteria) this;
        }

        public Criteria andLastMaintDateLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("last_maint_date <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andLastMaintDateIn(List<Date> values) {
            addCriterionForJDBCDate("last_maint_date in", values, "lastMaintDate");
            return (Criteria) this;
        }

        public Criteria andLastMaintDateNotIn(List<Date> values) {
            addCriterionForJDBCDate("last_maint_date not in", values, "lastMaintDate");
            return (Criteria) this;
        }

        public Criteria andLastMaintDateBetween(Date value1, Date value2) {
            addCriterionForJDBCDate("last_maint_date between", value1, value2, "lastMaintDate");
            return (Criteria) this;
        }

        public Criteria andLastMaintDateNotBetween(Date value1, Date value2) {
            addCriterionForJDBCDate("last_maint_date not between", value1, value2, "lastMaintDate");
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintIsNull() {
            addCriterion("shots_at_last_maint is null");
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintIsNotNull() {
            addCriterion("shots_at_last_maint is not null");
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintEqualTo(Long value) {
            addCriterion("shots_at_last_maint =", value, "shotsAtLastMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("shots_at_last_maint = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintNotEqualTo(Long value) {
            addCriterion("shots_at_last_maint <>", value, "shotsAtLastMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("shots_at_last_maint <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintGreaterThan(Long value) {
            addCriterion("shots_at_last_maint >", value, "shotsAtLastMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("shots_at_last_maint > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintGreaterThanOrEqualTo(Long value) {
            addCriterion("shots_at_last_maint >=", value, "shotsAtLastMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("shots_at_last_maint >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintLessThan(Long value) {
            addCriterion("shots_at_last_maint <", value, "shotsAtLastMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("shots_at_last_maint < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintLessThanOrEqualTo(Long value) {
            addCriterion("shots_at_last_maint <=", value, "shotsAtLastMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("shots_at_last_maint <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintIn(List<Long> values) {
            addCriterion("shots_at_last_maint in", values, "shotsAtLastMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintNotIn(List<Long> values) {
            addCriterion("shots_at_last_maint not in", values, "shotsAtLastMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintBetween(Long value1, Long value2) {
            addCriterion("shots_at_last_maint between", value1, value2, "shotsAtLastMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAtLastMaintNotBetween(Long value1, Long value2) {
            addCriterion("shots_at_last_maint not between", value1, value2, "shotsAtLastMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintIsNull() {
            addCriterion("shots_after_maint is null");
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintIsNotNull() {
            addCriterion("shots_after_maint is not null");
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintEqualTo(Long value) {
            addCriterion("shots_after_maint =", value, "shotsAfterMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("shots_after_maint = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintNotEqualTo(Long value) {
            addCriterion("shots_after_maint <>", value, "shotsAfterMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("shots_after_maint <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintGreaterThan(Long value) {
            addCriterion("shots_after_maint >", value, "shotsAfterMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("shots_after_maint > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintGreaterThanOrEqualTo(Long value) {
            addCriterion("shots_after_maint >=", value, "shotsAfterMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("shots_after_maint >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintLessThan(Long value) {
            addCriterion("shots_after_maint <", value, "shotsAfterMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("shots_after_maint < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintLessThanOrEqualTo(Long value) {
            addCriterion("shots_after_maint <=", value, "shotsAfterMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("shots_after_maint <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintIn(List<Long> values) {
            addCriterion("shots_after_maint in", values, "shotsAfterMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintNotIn(List<Long> values) {
            addCriterion("shots_after_maint not in", values, "shotsAfterMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintBetween(Long value1, Long value2) {
            addCriterion("shots_after_maint between", value1, value2, "shotsAfterMaint");
            return (Criteria) this;
        }

        public Criteria andShotsAfterMaintNotBetween(Long value1, Long value2) {
            addCriterion("shots_after_maint not between", value1, value2, "shotsAfterMaint");
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdIsNull() {
            addCriterion("maint_shot_threshold is null");
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdIsNotNull() {
            addCriterion("maint_shot_threshold is not null");
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdEqualTo(Long value) {
            addCriterion("maint_shot_threshold =", value, "maintShotThreshold");
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("maint_shot_threshold = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdNotEqualTo(Long value) {
            addCriterion("maint_shot_threshold <>", value, "maintShotThreshold");
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("maint_shot_threshold <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdGreaterThan(Long value) {
            addCriterion("maint_shot_threshold >", value, "maintShotThreshold");
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("maint_shot_threshold > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdGreaterThanOrEqualTo(Long value) {
            addCriterion("maint_shot_threshold >=", value, "maintShotThreshold");
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("maint_shot_threshold >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdLessThan(Long value) {
            addCriterion("maint_shot_threshold <", value, "maintShotThreshold");
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("maint_shot_threshold < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdLessThanOrEqualTo(Long value) {
            addCriterion("maint_shot_threshold <=", value, "maintShotThreshold");
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("maint_shot_threshold <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdIn(List<Long> values) {
            addCriterion("maint_shot_threshold in", values, "maintShotThreshold");
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdNotIn(List<Long> values) {
            addCriterion("maint_shot_threshold not in", values, "maintShotThreshold");
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdBetween(Long value1, Long value2) {
            addCriterion("maint_shot_threshold between", value1, value2, "maintShotThreshold");
            return (Criteria) this;
        }

        public Criteria andMaintShotThresholdNotBetween(Long value1, Long value2) {
            addCriterion("maint_shot_threshold not between", value1, value2, "maintShotThreshold");
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysIsNull() {
            addCriterion("max_maint_days is null");
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysIsNotNull() {
            addCriterion("max_maint_days is not null");
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysEqualTo(Integer value) {
            addCriterion("max_maint_days =", value, "maxMaintDays");
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("max_maint_days = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysNotEqualTo(Integer value) {
            addCriterion("max_maint_days <>", value, "maxMaintDays");
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("max_maint_days <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysGreaterThan(Integer value) {
            addCriterion("max_maint_days >", value, "maxMaintDays");
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("max_maint_days > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysGreaterThanOrEqualTo(Integer value) {
            addCriterion("max_maint_days >=", value, "maxMaintDays");
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("max_maint_days >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysLessThan(Integer value) {
            addCriterion("max_maint_days <", value, "maxMaintDays");
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("max_maint_days < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysLessThanOrEqualTo(Integer value) {
            addCriterion("max_maint_days <=", value, "maxMaintDays");
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("max_maint_days <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysIn(List<Integer> values) {
            addCriterion("max_maint_days in", values, "maxMaintDays");
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysNotIn(List<Integer> values) {
            addCriterion("max_maint_days not in", values, "maxMaintDays");
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysBetween(Integer value1, Integer value2) {
            addCriterion("max_maint_days between", value1, value2, "maxMaintDays");
            return (Criteria) this;
        }

        public Criteria andMaxMaintDaysNotBetween(Integer value1, Integer value2) {
            addCriterion("max_maint_days not between", value1, value2, "maxMaintDays");
            return (Criteria) this;
        }

        public Criteria andMaintNoteIsNull() {
            addCriterion("maint_note is null");
            return (Criteria) this;
        }

        public Criteria andMaintNoteIsNotNull() {
            addCriterion("maint_note is not null");
            return (Criteria) this;
        }

        public Criteria andMaintNoteEqualTo(String value) {
            addCriterion("maint_note =", value, "maintNote");
            return (Criteria) this;
        }

        public Criteria andMaintNoteEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("maint_note = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaintNoteNotEqualTo(String value) {
            addCriterion("maint_note <>", value, "maintNote");
            return (Criteria) this;
        }

        public Criteria andMaintNoteNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("maint_note <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaintNoteGreaterThan(String value) {
            addCriterion("maint_note >", value, "maintNote");
            return (Criteria) this;
        }

        public Criteria andMaintNoteGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("maint_note > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaintNoteGreaterThanOrEqualTo(String value) {
            addCriterion("maint_note >=", value, "maintNote");
            return (Criteria) this;
        }

        public Criteria andMaintNoteGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("maint_note >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaintNoteLessThan(String value) {
            addCriterion("maint_note <", value, "maintNote");
            return (Criteria) this;
        }

        public Criteria andMaintNoteLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("maint_note < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaintNoteLessThanOrEqualTo(String value) {
            addCriterion("maint_note <=", value, "maintNote");
            return (Criteria) this;
        }

        public Criteria andMaintNoteLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("maint_note <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andMaintNoteLike(String value) {
            addCriterion("maint_note like", value, "maintNote");
            return (Criteria) this;
        }

        public Criteria andMaintNoteNotLike(String value) {
            addCriterion("maint_note not like", value, "maintNote");
            return (Criteria) this;
        }

        public Criteria andMaintNoteIn(List<String> values) {
            addCriterion("maint_note in", values, "maintNote");
            return (Criteria) this;
        }

        public Criteria andMaintNoteNotIn(List<String> values) {
            addCriterion("maint_note not in", values, "maintNote");
            return (Criteria) this;
        }

        public Criteria andMaintNoteBetween(String value1, String value2) {
            addCriterion("maint_note between", value1, value2, "maintNote");
            return (Criteria) this;
        }

        public Criteria andMaintNoteNotBetween(String value1, String value2) {
            addCriterion("maint_note not between", value1, value2, "maintNote");
            return (Criteria) this;
        }

        public Criteria andNoteIsNull() {
            addCriterion("note is null");
            return (Criteria) this;
        }

        public Criteria andNoteIsNotNull() {
            addCriterion("note is not null");
            return (Criteria) this;
        }

        public Criteria andNoteEqualTo(String value) {
            addCriterion("note =", value, "note");
            return (Criteria) this;
        }

        public Criteria andNoteEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("note = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andNoteNotEqualTo(String value) {
            addCriterion("note <>", value, "note");
            return (Criteria) this;
        }

        public Criteria andNoteNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("note <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andNoteGreaterThan(String value) {
            addCriterion("note >", value, "note");
            return (Criteria) this;
        }

        public Criteria andNoteGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("note > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andNoteGreaterThanOrEqualTo(String value) {
            addCriterion("note >=", value, "note");
            return (Criteria) this;
        }

        public Criteria andNoteGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("note >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andNoteLessThan(String value) {
            addCriterion("note <", value, "note");
            return (Criteria) this;
        }

        public Criteria andNoteLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("note < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andNoteLessThanOrEqualTo(String value) {
            addCriterion("note <=", value, "note");
            return (Criteria) this;
        }

        public Criteria andNoteLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("note <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andNoteLike(String value) {
            addCriterion("note like", value, "note");
            return (Criteria) this;
        }

        public Criteria andNoteNotLike(String value) {
            addCriterion("note not like", value, "note");
            return (Criteria) this;
        }

        public Criteria andNoteIn(List<String> values) {
            addCriterion("note in", values, "note");
            return (Criteria) this;
        }

        public Criteria andNoteNotIn(List<String> values) {
            addCriterion("note not in", values, "note");
            return (Criteria) this;
        }

        public Criteria andNoteBetween(String value1, String value2) {
            addCriterion("note between", value1, value2, "note");
            return (Criteria) this;
        }

        public Criteria andNoteNotBetween(String value1, String value2) {
            addCriterion("note not between", value1, value2, "note");
            return (Criteria) this;
        }

        public Criteria andCreatedByIsNull() {
            addCriterion("created_by is null");
            return (Criteria) this;
        }

        public Criteria andCreatedByIsNotNull() {
            addCriterion("created_by is not null");
            return (Criteria) this;
        }

        public Criteria andCreatedByEqualTo(String value) {
            addCriterion("created_by =", value, "createdBy");
            return (Criteria) this;
        }

        public Criteria andCreatedByEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("created_by = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCreatedByNotEqualTo(String value) {
            addCriterion("created_by <>", value, "createdBy");
            return (Criteria) this;
        }

        public Criteria andCreatedByNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("created_by <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCreatedByGreaterThan(String value) {
            addCriterion("created_by >", value, "createdBy");
            return (Criteria) this;
        }

        public Criteria andCreatedByGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("created_by > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCreatedByGreaterThanOrEqualTo(String value) {
            addCriterion("created_by >=", value, "createdBy");
            return (Criteria) this;
        }

        public Criteria andCreatedByGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("created_by >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCreatedByLessThan(String value) {
            addCriterion("created_by <", value, "createdBy");
            return (Criteria) this;
        }

        public Criteria andCreatedByLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("created_by < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCreatedByLessThanOrEqualTo(String value) {
            addCriterion("created_by <=", value, "createdBy");
            return (Criteria) this;
        }

        public Criteria andCreatedByLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("created_by <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCreatedByLike(String value) {
            addCriterion("created_by like", value, "createdBy");
            return (Criteria) this;
        }

        public Criteria andCreatedByNotLike(String value) {
            addCriterion("created_by not like", value, "createdBy");
            return (Criteria) this;
        }

        public Criteria andCreatedByIn(List<String> values) {
            addCriterion("created_by in", values, "createdBy");
            return (Criteria) this;
        }

        public Criteria andCreatedByNotIn(List<String> values) {
            addCriterion("created_by not in", values, "createdBy");
            return (Criteria) this;
        }

        public Criteria andCreatedByBetween(String value1, String value2) {
            addCriterion("created_by between", value1, value2, "createdBy");
            return (Criteria) this;
        }

        public Criteria andCreatedByNotBetween(String value1, String value2) {
            addCriterion("created_by not between", value1, value2, "createdBy");
            return (Criteria) this;
        }

        public Criteria andCreatedAtIsNull() {
            addCriterion("created_at is null");
            return (Criteria) this;
        }

        public Criteria andCreatedAtIsNotNull() {
            addCriterion("created_at is not null");
            return (Criteria) this;
        }

        public Criteria andCreatedAtEqualTo(Date value) {
            addCriterion("created_at =", value, "createdAt");
            return (Criteria) this;
        }

        public Criteria andCreatedAtEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("created_at = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCreatedAtNotEqualTo(Date value) {
            addCriterion("created_at <>", value, "createdAt");
            return (Criteria) this;
        }

        public Criteria andCreatedAtNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("created_at <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCreatedAtGreaterThan(Date value) {
            addCriterion("created_at >", value, "createdAt");
            return (Criteria) this;
        }

        public Criteria andCreatedAtGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("created_at > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCreatedAtGreaterThanOrEqualTo(Date value) {
            addCriterion("created_at >=", value, "createdAt");
            return (Criteria) this;
        }

        public Criteria andCreatedAtGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("created_at >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCreatedAtLessThan(Date value) {
            addCriterion("created_at <", value, "createdAt");
            return (Criteria) this;
        }

        public Criteria andCreatedAtLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("created_at < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCreatedAtLessThanOrEqualTo(Date value) {
            addCriterion("created_at <=", value, "createdAt");
            return (Criteria) this;
        }

        public Criteria andCreatedAtLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("created_at <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andCreatedAtIn(List<Date> values) {
            addCriterion("created_at in", values, "createdAt");
            return (Criteria) this;
        }

        public Criteria andCreatedAtNotIn(List<Date> values) {
            addCriterion("created_at not in", values, "createdAt");
            return (Criteria) this;
        }

        public Criteria andCreatedAtBetween(Date value1, Date value2) {
            addCriterion("created_at between", value1, value2, "createdAt");
            return (Criteria) this;
        }

        public Criteria andCreatedAtNotBetween(Date value1, Date value2) {
            addCriterion("created_at not between", value1, value2, "createdAt");
            return (Criteria) this;
        }

        public Criteria andUpdatedByIsNull() {
            addCriterion("updated_by is null");
            return (Criteria) this;
        }

        public Criteria andUpdatedByIsNotNull() {
            addCriterion("updated_by is not null");
            return (Criteria) this;
        }

        public Criteria andUpdatedByEqualTo(String value) {
            addCriterion("updated_by =", value, "updatedBy");
            return (Criteria) this;
        }

        public Criteria andUpdatedByEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("updated_by = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andUpdatedByNotEqualTo(String value) {
            addCriterion("updated_by <>", value, "updatedBy");
            return (Criteria) this;
        }

        public Criteria andUpdatedByNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("updated_by <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andUpdatedByGreaterThan(String value) {
            addCriterion("updated_by >", value, "updatedBy");
            return (Criteria) this;
        }

        public Criteria andUpdatedByGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("updated_by > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andUpdatedByGreaterThanOrEqualTo(String value) {
            addCriterion("updated_by >=", value, "updatedBy");
            return (Criteria) this;
        }

        public Criteria andUpdatedByGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("updated_by >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andUpdatedByLessThan(String value) {
            addCriterion("updated_by <", value, "updatedBy");
            return (Criteria) this;
        }

        public Criteria andUpdatedByLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("updated_by < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andUpdatedByLessThanOrEqualTo(String value) {
            addCriterion("updated_by <=", value, "updatedBy");
            return (Criteria) this;
        }

        public Criteria andUpdatedByLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("updated_by <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andUpdatedByLike(String value) {
            addCriterion("updated_by like", value, "updatedBy");
            return (Criteria) this;
        }

        public Criteria andUpdatedByNotLike(String value) {
            addCriterion("updated_by not like", value, "updatedBy");
            return (Criteria) this;
        }

        public Criteria andUpdatedByIn(List<String> values) {
            addCriterion("updated_by in", values, "updatedBy");
            return (Criteria) this;
        }

        public Criteria andUpdatedByNotIn(List<String> values) {
            addCriterion("updated_by not in", values, "updatedBy");
            return (Criteria) this;
        }

        public Criteria andUpdatedByBetween(String value1, String value2) {
            addCriterion("updated_by between", value1, value2, "updatedBy");
            return (Criteria) this;
        }

        public Criteria andUpdatedByNotBetween(String value1, String value2) {
            addCriterion("updated_by not between", value1, value2, "updatedBy");
            return (Criteria) this;
        }

        public Criteria andUpdatedAtIsNull() {
            addCriterion("updated_at is null");
            return (Criteria) this;
        }

        public Criteria andUpdatedAtIsNotNull() {
            addCriterion("updated_at is not null");
            return (Criteria) this;
        }

        public Criteria andUpdatedAtEqualTo(Date value) {
            addCriterion("updated_at =", value, "updatedAt");
            return (Criteria) this;
        }

        public Criteria andUpdatedAtEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("updated_at = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andUpdatedAtNotEqualTo(Date value) {
            addCriterion("updated_at <>", value, "updatedAt");
            return (Criteria) this;
        }

        public Criteria andUpdatedAtNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("updated_at <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andUpdatedAtGreaterThan(Date value) {
            addCriterion("updated_at >", value, "updatedAt");
            return (Criteria) this;
        }

        public Criteria andUpdatedAtGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("updated_at > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andUpdatedAtGreaterThanOrEqualTo(Date value) {
            addCriterion("updated_at >=", value, "updatedAt");
            return (Criteria) this;
        }

        public Criteria andUpdatedAtGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("updated_at >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andUpdatedAtLessThan(Date value) {
            addCriterion("updated_at <", value, "updatedAt");
            return (Criteria) this;
        }

        public Criteria andUpdatedAtLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("updated_at < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andUpdatedAtLessThanOrEqualTo(Date value) {
            addCriterion("updated_at <=", value, "updatedAt");
            return (Criteria) this;
        }

        public Criteria andUpdatedAtLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("updated_at <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andUpdatedAtIn(List<Date> values) {
            addCriterion("updated_at in", values, "updatedAt");
            return (Criteria) this;
        }

        public Criteria andUpdatedAtNotIn(List<Date> values) {
            addCriterion("updated_at not in", values, "updatedAt");
            return (Criteria) this;
        }

        public Criteria andUpdatedAtBetween(Date value1, Date value2) {
            addCriterion("updated_at between", value1, value2, "updatedAt");
            return (Criteria) this;
        }

        public Criteria andUpdatedAtNotBetween(Date value1, Date value2) {
            addCriterion("updated_at not between", value1, value2, "updatedAt");
            return (Criteria) this;
        }

        public Criteria andDelFlagIsNull() {
            addCriterion("del_flag is null");
            return (Criteria) this;
        }

        public Criteria andDelFlagIsNotNull() {
            addCriterion("del_flag is not null");
            return (Criteria) this;
        }

        public Criteria andDelFlagEqualTo(Short value) {
            addCriterion("del_flag =", value, "delFlag");
            return (Criteria) this;
        }

        public Criteria andDelFlagEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("del_flag = ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDelFlagNotEqualTo(Short value) {
            addCriterion("del_flag <>", value, "delFlag");
            return (Criteria) this;
        }

        public Criteria andDelFlagNotEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("del_flag <> ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDelFlagGreaterThan(Short value) {
            addCriterion("del_flag >", value, "delFlag");
            return (Criteria) this;
        }

        public Criteria andDelFlagGreaterThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("del_flag > ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDelFlagGreaterThanOrEqualTo(Short value) {
            addCriterion("del_flag >=", value, "delFlag");
            return (Criteria) this;
        }

        public Criteria andDelFlagGreaterThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("del_flag >= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDelFlagLessThan(Short value) {
            addCriterion("del_flag <", value, "delFlag");
            return (Criteria) this;
        }

        public Criteria andDelFlagLessThanColumn(Mold.Column column) {
            addCriterion(new StringBuilder("del_flag < ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDelFlagLessThanOrEqualTo(Short value) {
            addCriterion("del_flag <=", value, "delFlag");
            return (Criteria) this;
        }

        public Criteria andDelFlagLessThanOrEqualToColumn(Mold.Column column) {
            addCriterion(new StringBuilder("del_flag <= ").append(column.getEscapedColumnName()).toString());
            return (Criteria) this;
        }

        public Criteria andDelFlagIn(List<Short> values) {
            addCriterion("del_flag in", values, "delFlag");
            return (Criteria) this;
        }

        public Criteria andDelFlagNotIn(List<Short> values) {
            addCriterion("del_flag not in", values, "delFlag");
            return (Criteria) this;
        }

        public Criteria andDelFlagBetween(Short value1, Short value2) {
            addCriterion("del_flag between", value1, value2, "delFlag");
            return (Criteria) this;
        }

        public Criteria andDelFlagNotBetween(Short value1, Short value2) {
            addCriterion("del_flag not between", value1, value2, "delFlag");
            return (Criteria) this;
        }

        public Criteria andCodeLikeInsensitive(String value) {
            addCriterion("upper(code) like", value.toUpperCase(), "code");
            return (Criteria) this;
        }

        public Criteria andNameLikeInsensitive(String value) {
            addCriterion("upper(name) like", value.toUpperCase(), "name");
            return (Criteria) this;
        }

        public Criteria andCustomerLikeInsensitive(String value) {
            addCriterion("upper(customer) like", value.toUpperCase(), "customer");
            return (Criteria) this;
        }

        public Criteria andModelLikeInsensitive(String value) {
            addCriterion("upper(model) like", value.toUpperCase(), "model");
            return (Criteria) this;
        }

        public Criteria andHiCodeLikeInsensitive(String value) {
            addCriterion("upper(hi_code) like", value.toUpperCase(), "hiCode");
            return (Criteria) this;
        }

        public Criteria andDieNoLikeInsensitive(String value) {
            addCriterion("upper(die_no) like", value.toUpperCase(), "dieNo");
            return (Criteria) this;
        }

        public Criteria andTypeLikeInsensitive(String value) {
            addCriterion("upper(type) like", value.toUpperCase(), "type");
            return (Criteria) this;
        }

        public Criteria andGateTypeLikeInsensitive(String value) {
            addCriterion("upper(gate_type) like", value.toUpperCase(), "gateType");
            return (Criteria) this;
        }

        public Criteria andWaterScrewLikeInsensitive(String value) {
            addCriterion("upper(water_screw) like", value.toUpperCase(), "waterScrew");
            return (Criteria) this;
        }

        public Criteria andSprueDiaLikeInsensitive(String value) {
            addCriterion("upper(sprue_dia) like", value.toUpperCase(), "sprueDia");
            return (Criteria) this;
        }

        public Criteria andSizeLikeInsensitive(String value) {
            addCriterion("upper(size) like", value.toUpperCase(), "size");
            return (Criteria) this;
        }

        public Criteria andSurfaceLikeInsensitive(String value) {
            addCriterion("upper(surface) like", value.toUpperCase(), "surface");
            return (Criteria) this;
        }

        public Criteria andMoldTempLikeInsensitive(String value) {
            addCriterion("upper(mold_temp) like", value.toUpperCase(), "moldTemp");
            return (Criteria) this;
        }

        public Criteria andPlasticColorLikeInsensitive(String value) {
            addCriterion("upper(plastic_color) like", value.toUpperCase(), "plasticColor");
            return (Criteria) this;
        }

        public Criteria andPlasticPropLikeInsensitive(String value) {
            addCriterion("upper(plastic_prop) like", value.toUpperCase(), "plasticProp");
            return (Criteria) this;
        }

        public Criteria andCoreMaterialLikeInsensitive(String value) {
            addCriterion("upper(core_material) like", value.toUpperCase(), "coreMaterial");
            return (Criteria) this;
        }

        public Criteria andSpecialNoteLikeInsensitive(String value) {
            addCriterion("upper(special_note) like", value.toUpperCase(), "specialNote");
            return (Criteria) this;
        }

        public Criteria andHskClassLikeInsensitive(String value) {
            addCriterion("upper(hsk_class) like", value.toUpperCase(), "hskClass");
            return (Criteria) this;
        }

        public Criteria andHskPosLikeInsensitive(String value) {
            addCriterion("upper(hsk_pos) like", value.toUpperCase(), "hskPos");
            return (Criteria) this;
        }

        public Criteria andMoldPosLikeInsensitive(String value) {
            addCriterion("upper(mold_pos) like", value.toUpperCase(), "moldPos");
            return (Criteria) this;
        }

        public Criteria andConditionLikeInsensitive(String value) {
            addCriterion("upper(condition) like", value.toUpperCase(), "condition");
            return (Criteria) this;
        }

        public Criteria andStatusLikeInsensitive(String value) {
            addCriterion("upper(status) like", value.toUpperCase(), "status");
            return (Criteria) this;
        }

        public Criteria andStageLikeInsensitive(String value) {
            addCriterion("upper(stage) like", value.toUpperCase(), "stage");
            return (Criteria) this;
        }

        public Criteria andMaintNoteLikeInsensitive(String value) {
            addCriterion("upper(maint_note) like", value.toUpperCase(), "maintNote");
            return (Criteria) this;
        }

        public Criteria andNoteLikeInsensitive(String value) {
            addCriterion("upper(note) like", value.toUpperCase(), "note");
            return (Criteria) this;
        }

        public Criteria andCreatedByLikeInsensitive(String value) {
            addCriterion("upper(created_by) like", value.toUpperCase(), "createdBy");
            return (Criteria) this;
        }

        public Criteria andUpdatedByLikeInsensitive(String value) {
            addCriterion("upper(updated_by) like", value.toUpperCase(), "updatedBy");
            return (Criteria) this;
        }

        public Criteria addConditionSql(String conditionSql) {
            addCriterion(conditionSql);
            return (Criteria) this;
        }
    }

    public static class Criteria extends GeneratedCriteria {
        private MoldCriteria example;

        protected Criteria(MoldCriteria example) {
            super();
            this.example = example;
        }

        public MoldCriteria example() {
            return this.example;
        }

        @Deprecated
        public Criteria andIf(boolean ifAdd, ICriteriaAdd add) {
            if (ifAdd) {
                add.add(this);
            }
            return this;
        }

        public Criteria when(boolean condition, ICriteriaWhen then) {
            if (condition) {
                then.criteria(this);
            }
            return this;
        }

        public Criteria when(boolean condition, ICriteriaWhen then, ICriteriaWhen otherwise) {
            if (condition) {
                then.criteria(this);
            } else {
                otherwise.criteria(this);
            }
            return this;
        }

        @Deprecated
        public interface ICriteriaAdd {
            Criteria add(Criteria add);
        }
    }

    public static class Criterion {
        private String condition;

        private Object value;

        private Object secondValue;

        private boolean noValue;

        private boolean singleValue;

        private boolean betweenValue;

        private boolean listValue;

        private String typeHandler;

        public String getCondition() {
            return condition;
        }

        public Object getValue() {
            return value;
        }

        public Object getSecondValue() {
            return secondValue;
        }

        public boolean isNoValue() {
            return noValue;
        }

        public boolean isSingleValue() {
            return singleValue;
        }

        public boolean isBetweenValue() {
            return betweenValue;
        }

        public boolean isListValue() {
            return listValue;
        }

        public String getTypeHandler() {
            return typeHandler;
        }

        protected Criterion(String condition) {
            super();
            this.condition = condition;
            this.typeHandler = null;
            this.noValue = true;
        }

        protected Criterion(String condition, Object value, String typeHandler) {
            super();
            this.condition = condition;
            this.value = value;
            this.typeHandler = typeHandler;
            if (value instanceof List<?>) {
                this.listValue = true;
            } else {
                this.singleValue = true;
            }
        }

        protected Criterion(String condition, Object value) {
            this(condition, value, null);
        }

        protected Criterion(String condition, Object value, Object secondValue, String typeHandler) {
            super();
            this.condition = condition;
            this.value = value;
            this.secondValue = secondValue;
            this.typeHandler = typeHandler;
            this.betweenValue = true;
        }

        protected Criterion(String condition, Object value, Object secondValue) {
            this(condition, value, secondValue, null);
        }
    }

    public interface ICriteriaWhen {
        void criteria(Criteria criteria);
    }

    public interface IExampleWhen {
        void example(vn.htmp.moldprofile.entity.generator.MoldCriteria example);
    }
}