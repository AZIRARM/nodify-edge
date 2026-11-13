package com.nodify.edge.models;

import java.io.Serializable;

import lombok.Data;

@Data
public class ContentFile implements Serializable, Cloneable {

    private String name;

    private String type;

    private String data;

    private int size;

    public ContentFile clone() throws CloneNotSupportedException {
        return (ContentFile) super.clone();
    }
}
