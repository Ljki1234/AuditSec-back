package com.monsite.monsite.Services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class GeoLocationService {

    private final RestTemplate restTemplate = new RestTemplate();

    public Map<String, String> getLocationInfo(String ipAddress) {
        Map<String, String> locationInfo = new HashMap<>();
        locationInfo.put("countryCode", "Unknown");
        locationInfo.put("city", "Unknown");

        try {
            // For production, you should use a proper geolocation service
            // This is a simple example using ip-api.com (free tier)
            // You might want to use services like MaxMind, IP2Location, or similar
            
            if (isPrivateIp(ipAddress)) {
                locationInfo.put("countryCode", "Local");
                locationInfo.put("city", "Local Network");
                return locationInfo;
            }

            // Example API call (you'll need to replace with your preferred service)
            // String url = "http://ip-api.com/json/" + ipAddress;
            // Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            
            // For now, we'll use a mock implementation
            // In production, uncomment the above lines and handle the response properly
            
            // Mock implementation for development
            if (ipAddress != null && !ipAddress.isEmpty()) {
                // Simple hash-based mock for demonstration
                int hash = ipAddress.hashCode();
                String[] countries = {"US", "CA", "GB", "DE", "FR", "JP", "AU", "BR", "IN", "CN"};
                String[] cities = {"New York", "Toronto", "London", "Berlin", "Paris", "Tokyo", "Sydney", "São Paulo", "Mumbai", "Beijing"};
                
                int index = Math.abs(hash) % countries.length;
                locationInfo.put("countryCode", countries[index]);
                locationInfo.put("city", cities[index]);
            }

        } catch (Exception e) {
            log.warn("Failed to get location info for IP: {}", ipAddress, e);
        }

        return locationInfo;
    }

    private boolean isPrivateIp(String ipAddress) {
        if (ipAddress == null || ipAddress.isEmpty()) {
            return true;
        }

        // Check for localhost
        if (ipAddress.equals("127.0.0.1") || ipAddress.equals("localhost")) {
            return true;
        }

        // Check for private IP ranges
        if (ipAddress.startsWith("192.168.") || 
            ipAddress.startsWith("10.") || 
            ipAddress.startsWith("172.")) {
            return true;
        }

        return false;
    }
}
