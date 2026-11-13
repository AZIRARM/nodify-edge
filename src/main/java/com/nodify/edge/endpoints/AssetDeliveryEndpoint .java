package com.nodify.edge.endpoints;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.HandlerMapping;

import com.nodify.edge.handlers.AssetAccessTrackingHandler;
import com.nodify.edge.models.AssetAccessEvent;
import com.nodify.edge.repositories.AssetCacheRepository;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/assets")
@RequiredArgsConstructor
public class AssetDeliveryEndpoint {

    private final AssetCacheRepository assetCacheRepository;
    private final AssetAccessTrackingHandler trackingHandler;

    @GetMapping("/{versionCode}/**")
    public ResponseEntity<byte[]> getAsset(
            @PathVariable String versionCode,
            HttpServletRequest request) {

        String restOfThePath = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String prefix = "/assets/" + versionCode + "/";
        String relativePath = restOfThePath.startsWith(prefix) ? restOfThePath.substring(prefix.length()) : "";

        var assetOpt = assetCacheRepository.findByVersionCodeAndRelativePath(versionCode, relativePath);
        if (assetOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        var asset = assetOpt.get();

        AssetAccessEvent event = new AssetAccessEvent(
                versionCode,
                relativePath,
                asset.getContent() != null ? asset.getContent().length : 0,
                request.getHeader("Referer"),
                request.getRemoteAddr()
        );
        trackingHandler.track(event, request.getHeader("User-Agent"));

        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, asset.getContentType())
                .body(asset.getContent());
    }
}