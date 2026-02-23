package com.rahul.gamex.util;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

public class Json {

    public static final ObjectMapper mapper = new ObjectMapper();

    public static ObjectNode create() {
        return mapper.createObjectNode();
    }

    public static JsonNode parse(String json) {
        try {
            return mapper.readTree(json);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}