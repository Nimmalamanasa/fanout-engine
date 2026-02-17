package com.fanout.transformer;

import com.fanout.model.Record;

/**
 * Strategy interface for transforming records into different formats.
 * Supports extensibility requirement.
 */
public interface Transformer {
    /**
     * Transforms a record into a byte array in the target format.
     * @param record The record to transform
     * @return Transformed data as byte array
     */
    byte[] transform(Record record);

    /**
     * Returns the format name of this transformer.
     */
    String getFormat();
}
