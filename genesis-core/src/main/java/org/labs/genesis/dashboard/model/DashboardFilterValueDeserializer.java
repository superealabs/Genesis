package org.labs.genesis.dashboard.model;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DashboardFilterValueDeserializer extends JsonDeserializer<Object> {

    @Override
    public Object deserialize(JsonParser parser, DeserializationContext context) throws IOException {

        return switch (parser.currentToken()) {
            case VALUE_NUMBER_FLOAT -> parser.getDecimalValue();
            case VALUE_NUMBER_INT -> parser.getNumberValue();
            case VALUE_STRING -> parser.getText();
            case VALUE_TRUE -> Boolean.TRUE;
            case VALUE_FALSE -> Boolean.FALSE;
            case VALUE_NULL -> null;
            case START_ARRAY -> readArray(parser, context);
            case START_OBJECT -> readObject(parser, context);
            default -> context.handleUnexpectedToken(Object.class, parser);
        };
    }

    private List<Object> readArray(JsonParser parser, DeserializationContext context) throws IOException {
        List<Object> values = new ArrayList<>();
        while (parser.nextToken() != JsonToken.END_ARRAY) {
            values.add(deserialize(parser, context));
        }
        return values;
    }

    private Map<String, Object> readObject(JsonParser parser, DeserializationContext context) throws IOException {

        Map<String, Object> values = new LinkedHashMap<>();

        while (parser.nextToken() != JsonToken.END_OBJECT) {
            String name = parser.currentName();
            parser.nextToken();
            values.put(name, deserialize(parser, context));
        }

        return values;
    }
}