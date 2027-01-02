package connexion;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.labs.genesis.connexion.model.ForeignKeyMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.*;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ForeignKeyMetadataTest {
    private static final TableReference SALE = new TableReference("issue_1", "public", "vente");
    private static final TableReference CLIENT = new TableReference("issue_1", "public", "client");

    private Row row(String name, int sequence, String column) {
        return new Row(name, "client_pkey", SALE, CLIENT,
                new ColumnPair(sequence, column, "id_" + sequence));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void groupsNamedConstraintsAndOrdersByKeySequence(int size) throws Exception {
        List<Row> rows = new ArrayList<>();
        for (int i = 1; i <= size; i++) rows.add(row("fk_client", i, "client_" + i));
        Collections.reverse(rows);
        var keys = ForeignKeyMetadata.group(rows);
        assertEquals(1, keys.size());
        assertEquals("fk_client", keys.getFirst().name());
        assertEquals(SALE, keys.getFirst().foreignTable());
        assertEquals(CLIENT, keys.getFirst().primaryTable());
        for (int i = 1; i <= size; i++) {
            assertEquals(new ColumnPair(i, "client_" + i, "id_" + i), keys.getFirst().columns().get(i - 1));
        }
    }

    @Test
    void keepsInterleavedConstraintsToTheSameTableSeparate() throws Exception {
        var keys = ForeignKeyMetadata.group(List.of(row("billing", 2, "billing_site"),
                row("shipping", 1, "shipping_id"), row("billing", 1, "billing_id"),
                row("shipping", 2, "shipping_site")));
        assertEquals(2, keys.size());
        assertEquals(List.of("billing_id", "billing_site"), keys.get(0).columns().stream().map(ColumnPair::foreignColumn).toList());
        assertEquals(List.of("shipping_id", "shipping_site"), keys.get(1).columns().stream().map(ColumnPair::foreignColumn).toList());
    }

    @ParameterizedTest
    @ValueSource(strings = {"schema", "catalog"})
    void sameConstraintNameInDifferentNamespacesIsNotMerged(String namespace) throws Exception {
        TableReference other = new TableReference(namespace.equals("catalog") ? "other_db" : "issue_1",
                namespace.equals("schema") ? "other_schema" : "public", "vente");
        var keys = ForeignKeyMetadata.group(List.of(row("fk_client", 1, "client_id"),
                new Row("fk_client", "client_pkey", other, CLIENT, new ColumnPair(1, "client_id", "id_1"))));
        assertEquals(2, keys.size());
        assertEquals(other, keys.get(1).foreignTable());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void acceptsUnambiguousAnonymousConstraint(int size) throws Exception {
        List<Row> rows = new ArrayList<>();
        for (int i = size; i > 0; i--) rows.add(row(null, i, "client_" + i));
        var keys = ForeignKeyMetadata.group(rows);
        assertEquals(1, keys.size());
        assertNull(keys.getFirst().name());
        assertEquals(size, keys.getFirst().columns().size());
        assertEquals(1, keys.getFirst().columns().getFirst().keySequence());
    }

    @Test
    void keepsMultipleAnonymousSimpleForeignKeysSeparate() throws Exception {
        var keys = ForeignKeyMetadata.group(List.of(row(null, 1, "billing_id"), row(null, 1, "shipping_id")));
        assertEquals(2, keys.size());
        assertEquals(List.of(new ColumnPair(1, "billing_id", "id_1")), keys.get(0).columns());
        assertEquals(List.of(new ColumnPair(1, "shipping_id", "id_1")), keys.get(1).columns());
    }

    @Test
    void explicitlyRejectsIndistinguishableAnonymousCompositeConstraints() {
        SQLException error = assertThrows(SQLException.class, () -> ForeignKeyMetadata.group(List.of(
                row(null, 1, "billing_id"), row(null, 1, "shipping_id"),
                row(null, 2, "shipping_site"), row(null, 2, "billing_site"))));
        assertTrue(error.getMessage().contains("Ambiguous or invalid foreign key"));
    }

    @Test
    void rejectsAnonymousSimpleAndCompositeMixture() {
        assertThrows(SQLException.class, () -> ForeignKeyMetadata.group(List.of(
                row(null, 1, "billing_id"), row(null, 1, "shipping_id"), row(null, 2, "shipping_site"))));
    }

    @Test
    void rejectsMissingKeySequence() {
        assertThrows(SQLException.class, () -> ForeignKeyMetadata.group(List.of(row("fk", 1, "id"), row("fk", 3, "site"))));
    }

    @Test
    void readsJdbcIdentifiersAndNormalizesBlankConstraintName() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.getString("FK_NAME")).thenReturn(" ");
        when(rs.getString("PK_NAME")).thenReturn("client_pkey");
        when(rs.getString("FKTABLE_CAT")).thenReturn("issue_1");
        when(rs.getString("FKTABLE_SCHEM")).thenReturn("public");
        when(rs.getString("FKTABLE_NAME")).thenReturn("vente");
        when(rs.getString("PKTABLE_CAT")).thenReturn("issue_1");
        when(rs.getString("PKTABLE_SCHEM")).thenReturn("other_schema");
        when(rs.getString("PKTABLE_NAME")).thenReturn("client");
        when(rs.getInt("KEY_SEQ")).thenReturn(2);
        when(rs.getString("FKCOLUMN_NAME")).thenReturn("client_site");
        when(rs.getString("PKCOLUMN_NAME")).thenReturn("site_id");
        assertEquals(new Row(null, "client_pkey", SALE,
                new TableReference("issue_1", "other_schema", "client"),
                new ColumnPair(2, "client_site", "site_id")), Row.from(rs));
    }
}
