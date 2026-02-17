package com.fanout.transformer;

import com.fanout.model.Record;

import java.nio.charset.StandardCharsets;

/**
 * Transforms records into JSON format.
 */
public class JsonTransformer implements Transformer {
    @Override
    public byte[] transform(Record record) {
        String json = String.format(
            "{\"id\":\"%s\",\"data\":\"%s\",\"timestamp\":%d,\"attemptCount\":%d}",
            escapeJson(record.getId()),
            escapeJson(record.getData()),
            record.getTimestamp(),
            record.getAttemptCount()
        );
        return json.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public String getFormat() {
        return "JSON";
    }

    private String escapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }
}
