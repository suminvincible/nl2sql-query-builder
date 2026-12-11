package com.query_builder.metadata.entity;

import lombok.Data;

@Data
public class ColumnMetadata {


    private String name;
    private String dataType;
    private boolean nullable;
    private String defaultValue;
    private String description;
    private String extra;
    private int ordinalPosition;


}
