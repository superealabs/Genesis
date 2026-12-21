package connexion;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.labs.genesis.connexion.model.ColumnMetadata;

import java.sql.Types;

import static org.junit.jupiter.api.Assertions.*;

class ColumnMetadataJdbcTypeTest {

    @Test
    void jdbcTypesSurviveJsonRoundTripWithoutChangingCrudPropertyTypes() throws Exception {
        ColumnMetadata column = new ColumnMetadata();
        column.setName("clientId");
        column.setReferencedColumn("client_id");
        column.setType("java.lang.String");
        column.setJdbcDataType(Types.INTEGER);
        column.setJdbcTypeName("int4");

        ObjectMapper mapper = new ObjectMapper();
        ColumnMetadata restored = mapper.readValue(mapper.writeValueAsBytes(column), ColumnMetadata.class);

        assertEquals(Types.INTEGER, restored.getJdbcDataType());
        assertEquals("int4", restored.getJdbcTypeName());
        assertEquals("clientId", restored.getName());
        assertEquals("client_id", restored.getReferencedColumn());
        assertEquals("java.lang.String", restored.getType(),
                "The JDBC type must not overwrite the Java CRUD property type");
    }

    @Test
    void legacyMetadataWithoutJdbcTypeRemainsDeserializable() throws Exception {
        ColumnMetadata legacy = new ObjectMapper().readValue(
                "{\"name\":\"clientId\",\"type\":\"java.lang.Integer\",\"columnType\":\"INTEGER\"}",
                ColumnMetadata.class);

        assertEquals("clientId", legacy.getName());
        assertEquals("java.lang.Integer", legacy.getType());
        assertNull(legacy.getJdbcDataType());
        assertNull(legacy.getJdbcTypeName());
    }
}
