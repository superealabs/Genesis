package dashboard;

import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.labs.genesis.dashboard.model.DashboardDataSource;
import org.labs.genesis.dashboard.query.*;
import org.labs.genesis.forms.renderer.provider.JooqDashboardQueryRenderer;

import java.sql.Connection;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.mockito.MockMakers;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

class JooqCompositeJoinTest {
    @ParameterizedTest
    @ValueSource(ints = {2, 3})
    void andsEveryCompositeCondition(int size) {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        DashboardQuerySelection selection = new DashboardQuerySelection();
        selection.setColumnName("vente.montant");
        plan.getSelections().add(selection);
        DashboardJoin join = new DashboardJoin();
        join.setTable("client");
        join.setType(DashboardJoinType.LEFT);
        join.getConditions().add(new DashboardJoinCondition("vente", "client_id", "client", "id"));
        join.getConditions().add(new DashboardJoinCondition("vente", "site", "client", "site"));
        if (size == 3) join.getConditions().add(new DashboardJoinCondition("vente", "tenant_id", "client", "tenant_id"));
        plan.getJoins().add(join);
        String sql = new JooqDashboardQueryRenderer(mock(Connection.class, withSettings().mockMaker(MockMakers.PROXY)), DSL.using(SQLDialect.POSTGRES))
                .render(plan).getSQL().replace("\"", "").replace("(", "").replace(")", "")
                .replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        assertEquals("select vente.montant from vente left outer join client on vente.client_id = client.id and vente.site = client.site"
                + (size == 3 ? " and vente.tenant_id = client.tenant_id" : ""), sql);
    }
}
