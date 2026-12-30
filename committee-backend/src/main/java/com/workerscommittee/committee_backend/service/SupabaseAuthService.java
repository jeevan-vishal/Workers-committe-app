package com.workerscommittee.committee_backend.service;

import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SupabaseAuthService {

    private static final Logger log = LoggerFactory.getLogger(SupabaseAuthService.class);
    private static final long CACHE_TTL_MS = 60_000L;

    public record MemberPrincipal(String employeeId, String role) {}

    private record CacheEntry(MemberPrincipal principal, long expiresAt) {}

    private final String supabaseUrl;
    private final String anonKey;
    private final String serviceKey;
    private final MemberAccountSyncService memberAccountSyncService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestClient restClient;
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public SupabaseAuthService(
            @Value("${supabase.url:}") String supabaseUrl,
            @Value("${supabase.anon-key:}") String anonKey,
            @Value("${supabase.service-key:}") String serviceKey,
            MemberAccountSyncService memberAccountSyncService
    ) {
        this.supabaseUrl = supabaseUrl == null ? "" : supabaseUrl.replaceAll("/+$", "");
        this.anonKey = anonKey == null ? "" : anonKey.trim();
        this.serviceKey = serviceKey == null ? "" : serviceKey.trim();
        this.memberAccountSyncService = memberAccountSyncService;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(8000);
        this.restClient = RestClient.builder()
                .baseUrl(this.supabaseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public boolean isEnabled() {
        return !supabaseUrl.isBlank() && !anonKey.isBlank();
    }

    public Optional<MemberPrincipal> authenticate(String token) {
        if (!isEnabled() || token == null || token.isBlank()) {
            return Optional.empty();
        }

        long now = System.currentTimeMillis();
        CacheEntry cached = cache.get(token);
        if (cached != null) {
            if (cached.expiresAt() > now) {
                return Optional.of(cached.principal());
            }
            cache.remove(token);
        }

        try {
            Map<String, Object> authUser = fetchAuthUser(token);
            if (authUser == null || authUser.get("id") == null) {
                return Optional.empty();
            }

            String userId = authUser.get("id").toString();
            String email = authUser.get("email") == null ? null : authUser.get("email").toString();

            Map<String, Object> memberRow = fetchMemberRow(userId, token);
            if (memberRow == null) {
                memberRow = createMemberRow(userId, email, authUser, token);
            }
            if (memberRow == null) {
                return Optional.empty();
            }

            var member = memberAccountSyncService.syncFromSupabase(memberRow, email);
            if (!member.isActive()) {
                return Optional.empty();
            }

            MemberPrincipal principal = new MemberPrincipal(member.getEmployeeId(), member.getRole().name());
            cache.put(token, new CacheEntry(principal, now + CACHE_TTL_MS));
            pruneExpired(now);
            return Optional.of(principal);
        } catch (RestClientException | IllegalArgumentException e) {
            log.warn("Supabase token verification failed: {}", e.getMessage());
            return Optional.empty();
        } catch (Exception e) {
            log.error("Unexpected error verifying Supabase token", e);
            return Optional.empty();
        }
    }

    private Map<String, Object> fetchAuthUser(String token) {
        String body = restClient.get()
                .uri("/auth/v1/user")
                .header("apikey", anonKey)
                .header("Authorization", "Bearer " + token)
                .retrieve()
                .body(String.class);
        return parseMap(body);
    }

    private Map<String, Object> fetchMemberRow(String userId, String token) {
        String readKey = serviceKey.isBlank() ? anonKey : serviceKey;
        String readBearer = serviceKey.isBlank() ? token : serviceKey;
        String body = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/rest/v1/members")
                        .queryParam("id", "eq." + userId)
                        .queryParam("select", "employee_id,full_name,department,email,role,committee_role,is_active")
                        .build())
                .header("apikey", readKey)
                .header("Authorization", "Bearer " + readBearer)
                .retrieve()
                .body(String.class);

        List<Map<String, Object>> rows = parseList(body);
        return rows == null || rows.isEmpty() ? null : rows.get(0);
    }

    private Map<String, Object> createMemberRow(String userId, String email, Map<String, Object> authUser, String token) {
        Map<String, Object> metadata = new HashMap<>();
        Object rawMeta = authUser.get("user_metadata");
        if (rawMeta instanceof Map<?, ?> meta) {
            meta.forEach((k, v) -> metadata.put(String.valueOf(k), v));
        }
        String fullName = metadata.get("full_name") != null ? metadata.get("full_name").toString() : null;
        if (fullName == null || fullName.isBlank()) {
            fullName = email != null && email.contains("@") ? email.substring(0, email.indexOf('@')) : "Member";
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("id", userId);
        payload.put("employee_id", "EMP-" + userId.substring(0, 8).toUpperCase());
        payload.put("full_name", fullName);
        payload.put("email", email);
        payload.put("role", "MEMBER");
        payload.put("is_active", true);

        try {
            String body = restClient.post()
                    .uri("/rest/v1/members")
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer " + token)
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .body(payload)
                    .retrieve()
                    .body(String.class);
            List<Map<String, Object>> rows = parseList(body);
            return rows == null || rows.isEmpty() ? null : rows.get(0);
        } catch (RestClientException e) {
            log.warn("Could not create public.members row for Supabase user {}: {}", userId, e.getMessage());
            return fetchMemberRow(userId, token);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> parseList(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, List.class);
        } catch (Exception e) {
            return null;
        }
    }

    private void pruneExpired(long now) {
        if (cache.size() > 1000) {
            cache.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= now);
        }
    }
}
