package org.labs.genesis.dashboard.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

@Getter
@Setter
@NoArgsConstructor
public class DashboardQueryOptions {
    private Integer limit;
    private List<DashboardSort> sorts = new ArrayList<>();
    @JsonDeserialize(contentUsing = DashboardFilterNodeDeserializer.class)
    private List<DashboardFilterNode> filters = new ArrayList<>();
}