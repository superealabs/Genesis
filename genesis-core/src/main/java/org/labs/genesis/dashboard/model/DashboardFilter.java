package org.labs.genesis.dashboard.model;

import lombok.AllArgsConstructor;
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
@AllArgsConstructor
public class DashboardFilter implements DashboardFilterNode {
    private String columnName;
    private String operator;
    @JsonDeserialize(using = DashboardFilterValueDeserializer.class)
    private Object value;
    private DashboardLogicalOperator relationToPrevious = DashboardLogicalOperator.AND;
    private String selectionAlias;
    private String selectionSignature;
    @JsonIgnore
    private DashboardFilterValueType normalizedType;
    public DashboardFilter(String columnName, String operator, Object value, DashboardLogicalOperator relationToPrevious) {
        this.columnName = columnName;
        this.operator = operator;
        this.value = value;
        this.relationToPrevious = relationToPrevious;
    }
}
