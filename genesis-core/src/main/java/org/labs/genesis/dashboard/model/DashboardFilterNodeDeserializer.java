package org.labs.genesis.dashboard.model;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public final class DashboardFilterNodeDeserializer
        extends JsonDeserializer<DashboardFilterNode> {

    @Override
    public DashboardFilterNode deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        Object rawValue = new DashboardFilterValueDeserializer().deserialize(parser, context);

        if (!(rawValue instanceof Map<?, ?> node)) {
            throw JsonMappingException.from(parser, "Invalid dashboard filter node");
        }

        if (!(parser.getCodec() instanceof ObjectMapper mapper)) {
            throw JsonMappingException.from(parser, "Missing dashboard JSON mapper");
        }

        boolean group = node.containsKey("children");

        boolean filter = node.containsKey("columnName")
                        || node.containsKey("selectionAlias")
                        || node.containsKey("value");

        if (group && filter) {
            throw JsonMappingException.from(parser, "Ambiguous dashboard filter node");
        }

        if (group) {

            if (!(node.get("children") instanceof List<?>)) {
                throw JsonMappingException.from(parser, "Invalid dashboard filter group children");
            }

            return mapper.convertValue(node, DashboardFilterGroup.class);
        }

        if (filter) {
            return mapper.convertValue(node, DashboardFilter.class);
        }

        throw JsonMappingException.from(parser, "Unknown dashboard filter node structure");
    }
}