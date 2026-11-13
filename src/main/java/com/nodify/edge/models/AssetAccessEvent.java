package com.nodify.edge.models;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AssetAccessEvent {
    private final String versionCode;
    private final String assetPath;
    private final long fileSize;
    private final String referer;
    private final String clientIp;
}