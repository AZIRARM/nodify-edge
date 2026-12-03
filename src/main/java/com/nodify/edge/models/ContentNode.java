package com.nodify.edge.models;

import java.io.Serializable;
import java.util.UUID;

import lombok.Data;

@Data
public class ContentNode implements Serializable, Cloneable {

    private UUID id;

    private String code;

    private String environmentCode;

    private String language;

    private ContentTypeEnum type;

    private String title;
    private String description;

    private String content;

    private String payload;

    private ContentFile file;

    private Long creationDate;
    private Long modificationDate;
    private String modifiedBy;

    private String version;

    public ContentNode clone() throws CloneNotSupportedException {
        return (ContentNode) super.clone();
    }
}