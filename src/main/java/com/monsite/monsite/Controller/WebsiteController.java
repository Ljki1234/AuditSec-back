package com.monsite.monsite.Controller;

import com.monsite.monsite.Dto.WebsiteCreateDto;
import com.monsite.monsite.Dto.WebsiteDto;
import com.monsite.monsite.Services.WebsiteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/websites")
@RequiredArgsConstructor
public class WebsiteController {

  private final WebsiteService websiteService;

  // ➕ Ajouter un nouveau site
  @PostMapping
  public ResponseEntity<WebsiteDto> addWebsite(
    @Valid @RequestBody WebsiteCreateDto dto,
    Authentication authentication) {
    System.out.println("Username authentifié : " + authentication.getName());
    WebsiteDto website = websiteService.addWebsite(dto, authentication.getName());
    return ResponseEntity.ok(website);
  }


  // 📃 Afficher tous les sites de l’utilisateur
  @GetMapping
  public ResponseEntity<List<WebsiteDto>> getUserWebsites(Authentication authentication) {
    String username = authentication.getName();
    return ResponseEntity.ok(websiteService.getWebsitesByUser(username));
  }

  // ✏️ Modifier un site
  @PutMapping("/{id}")
  public ResponseEntity<WebsiteDto> updateWebsite(
    @PathVariable Long id,
    @Valid @RequestBody WebsiteCreateDto dto,
    Authentication authentication) {
    String username = authentication.getName();
    return ResponseEntity.ok(websiteService.updateWebsite(id, dto, username));
  }

  // ❌ Supprimer un site
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteWebsite(
    @PathVariable Long id,
    Authentication authentication) {
    String username = authentication.getName();
    websiteService.deleteWebsite(id, username);
    return ResponseEntity.noContent().build();
  }
}
