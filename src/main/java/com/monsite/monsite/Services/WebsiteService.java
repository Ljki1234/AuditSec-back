package com.monsite.monsite.Services;

import com.monsite.monsite.Dto.WebsiteCreateDto;
import com.monsite.monsite.Dto.WebsiteDto;

import java.util.List;

public interface WebsiteService {
  WebsiteDto addWebsite(WebsiteCreateDto dto, String username);
  List<WebsiteDto> getWebsitesByUser(String username);
  WebsiteDto updateWebsite(Long id, WebsiteCreateDto dto, String username);
  void deleteWebsite(Long id, String username);
}

