package com.fanout.transformer;

import com.fanout.model.Record;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test that verifies JSON transformation produces correct format.
 */
class TransformerTest {

    @Test
    void testJsonTransformation() {
        // Setup
        JsonTransformer transformer = new JsonTransformer();
        Record testRecord = new Record("123", "hello-world");

        // Transform
        byte[] result = transformer.transform(testRecord);
        String json = new String(result);

        // Verify JSON contains expected fields
        assertTrue(json.contains("\"id\""), "JSON should contain id field");
        assertTrue(json.contains("\"123\""), "JSON should contain id value");
        assertTrue(json.contains("\"data\""), "JSON should contain data field");
        assertTrue(json.contains("\"hello-world\""), "JSON should contain data value");
        assertTrue(json.contains("\"attemptCount\""), "JSON should contain attemptCount field");
        assertTrue(json.contains("\"timestamp\""), "JSON should contain timestamp field");
    }

    @Test
    void testJsonTransformationWithRetry() {
        // Setup
        JsonTransformer transformer = new JsonTransformer();
        Record original = new Record("456", "test-data");
        Record retried = original.withIncrementedAttempt();

        // Transform
        byte[] result = transformer.transform(retried);
        String json = new String(result);

        // Verify attempt counter incremented by checking the field exists
        assertTrue(json.contains("\"attemptCount\""), "JSON should contain attemptCount field");
        // Original record starts at 0, so incremented should be 1
        assertEquals(1, retried.getAttemptCount(), "Retried record should have attemptCount of 1");
    }

    @Test
    void testTransformationNotNull() {
        // Setup
        JsonTransformer transformer = new JsonTransformer();
        Record testRecord = new Record("789", "data");

        // Transform
        byte[] result = transformer.transform(testRecord);

        // Verify
        assertNotNull(result, "Transformation result should not be null");
        assertTrue(result.length > 0, "Transformation result should not be empty");
    }
}
