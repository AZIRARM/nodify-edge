package com.nodify.edge.endpoints;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.nodify.edge.handlers.AssetSyncHandler;
import com.nodify.edge.models.AppVersion;
import com.nodify.edge.repositories.AppVersionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Controller
@RequestMapping("/admin/versions")
@RequiredArgsConstructor
public class AdminVersionEndpoint {

    private final AppVersionRepository versionRepository;
    private final AssetSyncHandler assetSyncService;

    @GetMapping
    public String listVersions(Model model) {
        model.addAttribute("versions", versionRepository.findAll());
        model.addAttribute("newVersion", new AppVersion());
        return "versions/list";
    }

    @PostMapping("/save")
    public String saveVersion(@ModelAttribute AppVersion version) {
        version.setStatus("ACTIVE");
        assetSyncService.saveAndSyncVersion(version);
        return "redirect:/admin/versions";
    }

    @PostMapping("/update")
    public String updateVersion(@ModelAttribute AppVersion version) {
        AppVersion existing = versionRepository.findById(version.getId()).orElseThrow();
        existing.setVersionCode(version.getVersionCode());
        existing.setCssNodeCode(version.getCssNodeCode());
        existing.setJsNodeCode(version.getJsNodeCode());
        existing.setFragmentsNodeCode(version.getFragmentsNodeCode());
        existing.setPluginsNodeCode(version.getPluginsNodeCode());
        existing.setImagesNodeCode(version.getImagesNodeCode());
        existing.setIconsNodeCode(version.getIconsNodeCode());
        versionRepository.save(existing);
        assetSyncService.downloadAndCacheAssets(existing);
        return "redirect:/admin/versions";
    }

    @PostMapping("/{id}/publish")
    public String publishVersion(@PathVariable Long id) {
        AppVersion version = versionRepository.findById(id).orElseThrow();
        version.setStatus("ACTIVE");
        versionRepository.save(version);
        return "redirect:/admin/versions";
    }

    @GetMapping("/duplicate-version")
    public String duplicateVersionGet(
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "newCode", required = false) String newCode) {
        log.info("GET duplication : code={} newCode={}", code, newCode);
        return executeDuplicate(code, newCode);
    }

    @PostMapping("/duplicate-version")
    public String duplicateVersionPost(
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "newCode", required = false) String newCode) {
        log.info("POST duplication : code={} newCode={}", code, newCode);
        return executeDuplicate(code, newCode);
    }

    private String executeDuplicate(String code, String newCode) {
        if (code == null || code.isBlank() || newCode == null || newCode.isBlank()) {
            log.warn("Paramètres manquants : code={} newCode={}", code, newCode);
            return "redirect:/admin/versions";
        }
        try {
            assetSyncService.duplicateVersion(code, newCode);
        } catch (Exception e) {
            log.error("Échec duplication {} -> {} : {}", code, newCode, e.getMessage(), e);
        }
        return "redirect:/admin/versions";
    }

    @PostMapping("/{id}/sync")
    public String forceSync(@PathVariable Long id) {
        AppVersion version = versionRepository.findById(id).orElseThrow();
        assetSyncService.downloadAndCacheAssets(version);
        return "redirect:/admin/versions";
    }
}