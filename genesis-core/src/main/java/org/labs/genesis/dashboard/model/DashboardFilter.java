package org.labs.genesis.dashboard.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardLogicalOperator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.labs.genesis.dashboard.query.DashboardFilterValueType;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

@Getter
@Setter
@NoArgsConstructor
public class DashboardFilter implements DashboardFilterNode {
    private String columnName;
    private String operator;
    @JsonDeserialize(using = DashboardFilterValueDeserializer.class)
    private Object value;
    private DashboardLogicalOperator relationToPrevious = DashboardLogicalOperator.AND;
    private String selectionAlias;
    private String selectionSignature;
    private DashboardFilterScope scope = DashboardFilterScope.LEGACY_AUTO;
    @JsonIgnore
    private DashboardFilterValueType normalizedType;

    public DashboardFilter(
            String columnName,
            String operator,
            Object value,
            DashboardLogicalOperator relationToPrevious,
            String selectionAlias,
            String selectionSignature,
            DashboardFilterValueType normalizedType
    ) {
        this(columnName, operator, value, relationToPrevious, selectionAlias, selectionSignature,
                normalizedType, DashboardFilterScope.LEGACY_AUTO);
    }

    public DashboardFilter(
            String columnName,
            String operator,
            Object value,
            DashboardLogicalOperator relationToPrevious,
            String selectionAlias,
            String selectionSignature,
            DashboardFilterValueType normalizedType,
            DashboardFilterScope scope
    ) {
        this.columnName = columnName;
        this.operator = operator;
        this.value = value;
        this.relationToPrevious = relationToPrevious;
        this.selectionAlias = selectionAlias;
        this.selectionSignature = selectionSignature;
        this.normalizedType = normalizedType;
        this.scope = scope == null ? DashboardFilterScope.LEGACY_AUTO : scope;
    }

    public DashboardFilter(String columnName, String operator, Object value, DashboardLogicalOperator relationToPrevious) {
        this.columnName = columnName;
        this.operator = operator;
        this.value = value;
        this.relationToPrevious = relationToPrevious;
    }
}
