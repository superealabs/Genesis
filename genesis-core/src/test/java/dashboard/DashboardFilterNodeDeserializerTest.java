package dashboard;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.labs.genesis.dashboard.model.DashboardFilter;
import org.labs.genesis.dashboard.model.DashboardFilterGroup;
import org.labs.genesis.dashboard.model.DashboardFilterNode;
import org.labs.genesis.dashboard.model.DashboardFilterScope;
import org.labs.genesis.dashboard.model.DashboardVisualization;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardLogicalOperator;
import org.labs.utils.FileUtils;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DashboardFilterNodeDeserializerTest {
    private static final String DASHBOARD_JSON = """
            {
              "type":"TABLE",
              "queryOptions":{
                "filters":[
                  {
                    "columnName":"vente.label",
                    "operator":"=",
                    "value":"001",
                    "relationToPrevious":"OR",
                    "selectionAlias":"saleLabel"
                  },
                  {
                    "operator":"OR",
                    "relationToPrevious":"AND",
                    "children":[
                      {
                        "columnName":"vente.active",
                        "operator":"=",
                        "value":true,
                        "relationToPrevious":"OR"
                      },
                      {
                        "operator":"AND",
                        "relationToPrevious":"OR",
                        "children":[
                          {
                            "columnName":"vente.label",
                            "operator":"is",
                            "value":null,
                            "relationToPrevious":"OR"
                          },
                          {
                            "operator":"OR",
                            "relationToPrevious":"AND",
                            "children":[
                              {
                                "columnName":"vente.amount",
                                "operator":"in",
                                "value":[
                                  0.123456789012345678901234567890,
                                  0.987654321098765432109876543210
                                ],
                                "relationToPrevious":"AND"
                              },
                              {
                                "columnName":"vente.amount",
                                "operator":"between",
                                "value":[
                                  0.123456789012345678901234567890,
                                  0.987654321098765432109876543210
                                ],
                                "relationToPrevious":"OR"
                              }
                            ]
                          }
                        ]
                      }
                    ]
                  }
                ]
              }
            }
            """;

    @TempDir
    Path temporaryDirectory;

    @Test
    void standardObjectMapperDeserializesSimpleAndNestedFilterNodesWithoutTypeMetadata() throws Exception {
        DashboardVisualization dashboard = new ObjectMapper().readValue(DASHBOARD_JSON, DashboardVisualization.class);

        assertDashboardFilters(dashboard);
    }

    @Test
    void fileUtilsDeserializesSimpleAndNestedFilterNodesWithoutTypeMetadata() throws Exception {
        Path configPath = temporaryDirectory.resolve("dashboard.json");
        Files.writeString(configPath, DASHBOARD_JSON);

        DashboardVisualization dashboard = FileUtils.fromJson(DashboardVisualization.class, configPath.toString());

        assertDashboardFilters(dashboard);
    }

    @Test
    void rejectsAmbiguousAndInvalidFilterNodeStructures() {
        ObjectMapper mapper = new ObjectMapper();
        assertThrows(JsonMappingException.class, () -> mapper.readValue("""
                {"queryOptions":{"filters":[
                  {"columnName":"vente.id","children":[],"value":1}
                ]}}
                """, DashboardVisualization.class));
        assertThrows(JsonMappingException.class, () -> mapper.readValue("""
                {"queryOptions":{"filters":[
                  {"children":{"columnName":"vente.id"}}
                ]}}
                """, DashboardVisualization.class));
        assertThrows(JsonMappingException.class, () -> mapper.readValue("""
                {"queryOptions":{"filters":[
                  {"operator":"AND","relationToPrevious":"OR"}
                ]}}
                """, DashboardVisualization.class));
    }

    @Test
    void missingScopeRemainsLegacyAndExplicitScopeRoundTrips() throws Exception {
      ObjectMapper mapper = new ObjectMapper();
      DashboardFilter legacy = mapper.readValue(
          "{\"columnName\":\"vente.amount\",\"operator\":\">=\",\"value\":5}",
          DashboardFilter.class);
      assertEquals(DashboardFilterScope.LEGACY_AUTO, legacy.getScope());

      legacy.setScope(DashboardFilterScope.AGGREGATE);
      legacy.setSelectionAlias("sumAmount");
      legacy.setSelectionSignature("amount|SUM|vente.amount");
      DashboardFilter restored = mapper.readValue(mapper.writeValueAsString(legacy), DashboardFilter.class);
      assertEquals(DashboardFilterScope.AGGREGATE, restored.getScope());
      assertEquals("sumAmount", restored.getSelectionAlias());
      assertEquals("amount|SUM|vente.amount", restored.getSelectionSignature());
    }

    private static void assertDashboardFilters(DashboardVisualization dashboard) {
        List<DashboardFilterNode> rootNodes = dashboard.getQueryOptions().getFilters();
        assertEquals(2, rootNodes.size());

        DashboardFilter label = assertInstanceOf(DashboardFilter.class, rootNodes.get(0));
        assertEquals("vente.label", label.getColumnName());
        assertEquals("001", label.getValue());
        assertEquals("saleLabel", label.getSelectionAlias());
        assertEquals(DashboardLogicalOperator.OR, label.getRelationToPrevious());

        DashboardFilterGroup outer = assertInstanceOf(DashboardFilterGroup.class, rootNodes.get(1));
        assertEquals(DashboardLogicalOperator.OR, outer.getOperator());
        assertEquals(DashboardLogicalOperator.AND, outer.getRelationToPrevious());
        assertEquals(2, outer.getChildren().size());

        DashboardFilter truthy = assertInstanceOf(DashboardFilter.class, outer.getChildren().get(0));
        assertEquals(Boolean.TRUE, truthy.getValue());
        assertEquals(DashboardLogicalOperator.OR, truthy.getRelationToPrevious());

        DashboardFilterGroup middle = assertInstanceOf(DashboardFilterGroup.class, outer.getChildren().get(1));
        assertEquals(DashboardLogicalOperator.AND, middle.getOperator());
        assertEquals(DashboardLogicalOperator.OR, middle.getRelationToPrevious());
        assertEquals(2, middle.getChildren().size());

        DashboardFilter nullFilter = assertInstanceOf(DashboardFilter.class, middle.getChildren().get(0));
        assertNull(nullFilter.getValue());
        assertEquals(DashboardLogicalOperator.OR, nullFilter.getRelationToPrevious());

        DashboardFilterGroup inner = assertInstanceOf(DashboardFilterGroup.class, middle.getChildren().get(1));
        assertEquals(DashboardLogicalOperator.OR, inner.getOperator());
        assertEquals(DashboardLogicalOperator.AND, inner.getRelationToPrevious());

        DashboardFilter in = assertInstanceOf(DashboardFilter.class, inner.getChildren().get(0));
        assertEquals("in", in.getOperator());
        assertEquals(List.of(
                new BigDecimal("0.123456789012345678901234567890"),
                new BigDecimal("0.987654321098765432109876543210")), in.getValue());

        DashboardFilter between = assertInstanceOf(DashboardFilter.class, inner.getChildren().get(1));
        assertEquals("between", between.getOperator());
        assertEquals(List.of(
                new BigDecimal("0.123456789012345678901234567890"),
                new BigDecimal("0.987654321098765432109876543210")), between.getValue());
        assertEquals(DashboardLogicalOperator.OR, between.getRelationToPrevious());
    }
}
