package com.monsite.monsite.Services;

import com.monsite.monsite.Dto.WebsiteCreateDto;
import com.monsite.monsite.Dto.WebsiteDto;
import com.monsite.monsite.Models.User;
import com.monsite.monsite.Models.Website;
import com.monsite.monsite.Repository.UserRepository;
import com.monsite.monsite.Repository.WebsiteRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class WebsiteServiceImpl implements WebsiteService {

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private WebsiteRepository websiteRepository;

  @Override
  public WebsiteDto addWebsite(WebsiteCreateDto dto, String username) {
    User user = userRepository.findByEmail(username)
      .orElseThrow(() -> new UsernameNotFoundException("Utilisateur non trouvé"));

    Website website = Website.builder()
      .user(user)
      .url(dto.getUrl())
      .name(dto.getName())
      .description(dto.getDescription())
      .createdAt(LocalDateTime.now())
      .build();

    Website saved = websiteRepository.save(website);
    return mapToDto(saved);
  }

  @Override
  public List<WebsiteDto> getWebsitesByUser(String username) {
    User user = userRepository.findByEmail(username)
      .orElseThrow(() -> new UsernameNotFoundException("Utilisateur non trouvé"));

    List<Website> websites = websiteRepository.findByUserId(user.getId());
    return websites.stream()
      .map(this::mapToDto)
      .collect(Collectors.toList());
  }

  // ✅ Correction ici : on utilise WebsiteCreateDto comme argument
  @Override
  public WebsiteDto updateWebsite(Long id, WebsiteCreateDto dto, String username) {
    Website website = websiteRepository.findById(id)
      .orElseThrow(() -> new RuntimeException("Site non trouvé"));

    if (!website.getUser().getEmail().equals(username)) {
      throw new RuntimeException("Accès refusé : vous n’êtes pas propriétaire de ce site");
    }

    website.setUrl(dto.getUrl());
    website.setName(dto.getName());
    website.setDescription(dto.getDescription());

    return mapToDto(websiteRepository.save(website));
  }

  @Override
  public void deleteWebsite(Long id, String username) {
    Website website = websiteRepository.findById(id)
      .orElseThrow(() -> new RuntimeException("Site non trouvé"));

    if (!website.getUser().getEmail().equals(username)) {
      throw new RuntimeException("Accès refusé : vous n’êtes pas propriétaire de ce site");
    }

    websiteRepository.delete(website);
  }

  private WebsiteDto mapToDto(Website website) {
    return WebsiteDto.builder()
      .id(website.getId())
      .url(website.getUrl())
      .name(website.getName())
      .description(website.getDescription())
      .createdAt(website.getCreatedAt())
      .userId(website.getUser().getId())
      .build();
  }
}
