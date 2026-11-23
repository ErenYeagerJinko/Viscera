package com.viscera.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.viscera.api.dto.ContentUpdateDto;
import com.viscera.api.server.ApiServer;
import com.viscera.api.server.RestRoutes;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.orm.entity.ContentDefinitionEntity;
import com.viscera.service.AdminService;
import com.viscera.service.ProfileService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminControllerTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newHttpClient();
    private AdminService admin;
    private ProfileService profiles;
    private ApiServer server;
    private String base;

    @BeforeEach
    void start() throws Exception {
        admin = mock(AdminService.class);
        profiles = mock(ProfileService.class);
        when(admin.authenticate("admin", "secret")).thenReturn(true);
        ContentDefinitionEntity guard = mock(ContentDefinitionEntity.class);
        when(guard.getName()).thenReturn("GUARD");
        when(guard.getBaseHp()).thenReturn(30);
        when(guard.getCooldown()).thenReturn(5);
        when(guard.getAccuracy()).thenReturn(0.7);
        when(admin.getAllContent()).thenReturn(List.of(guard));
        server = new ApiServer(List.of(new AdminController(admin, profiles, new AdminTokens())));
        base = "http://127.0.0.1:" + server.start(0) + ApiServer.CONTEXT_PATH;
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    private HttpResponse<String> send(String method, String path, String body, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        if (token != null) {
            b.header(RestRoutes.AUTH_HEADER, RestRoutes.BEARER_PREFIX + token);
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String login() throws Exception {
        HttpResponse<String> r = send("POST", RestRoutes.ADMIN_LOGIN, "{\"username\":\"admin\",\"password\":\"secret\"}", null);
        assertEquals(200, r.statusCode());
        return mapper.readTree(r.body()).get("token").asText();
    }

    @Test
    void loginGivesAToken() throws Exception {
        String token = login();

        assertTrue(token.length() > 20);
    }

    @Test
    void wrongPasswordIs401() throws Exception {
        HttpResponse<String> r = send("POST", RestRoutes.ADMIN_LOGIN, "{\"username\":\"admin\",\"password\":\"nope\"}", null);

        assertEquals(401, r.statusCode());
        assertEquals("Wrong username or password.", mapper.readTree(r.body()).get("message").asText());
    }

    @Test
    void emptyLoginIs400WithoutCallingTheService() throws Exception {
        assertEquals(400, send("POST", RestRoutes.ADMIN_LOGIN, "{\"username\":\"\",\"password\":\"\"}", null).statusCode());
        verify(admin, never()).authenticate(anyString(), anyString());
    }

    @Test
    void everyAdminRouteNeedsAToken() throws Exception {
        assertEquals(401, send("GET", RestRoutes.ADMIN_CONTENT, null, null).statusCode());
        assertEquals(401, send("PUT", RestRoutes.ADMIN_CONTENT, "{\"name\":\"GUARD\"}", null).statusCode());
        assertEquals(401, send("DELETE", RestRoutes.path(RestRoutes.ADMIN_PROFILE, "p1"), null, null).statusCode());
        assertEquals(401, send("DELETE", RestRoutes.path(RestRoutes.ADMIN_RUN, "r1"), null, "made-up").statusCode());
        verify(profiles, never()).deleteProfile(any());
        verify(admin, never()).purgeInvalidScore(any());
    }

    @Test
    void contentIsSentAsPlainValuesNotDatabaseEntities() throws Exception {
        HttpResponse<String> r = send("GET", RestRoutes.ADMIN_CONTENT, null, login());

        JsonNode first = mapper.readTree(r.body()).get(0);
        assertEquals(200, r.statusCode());
        assertEquals("GUARD", first.get("name").asText());
        assertEquals(30, first.get("baseHp").asInt());
        assertFalse(first.has("contentId"), "only the editable values are sent");
    }

    @Test
    void contentUpdateReachesTheService() throws Exception {
        HttpResponse<String> r = send("PUT", RestRoutes.ADMIN_CONTENT,
                "{\"name\":\"GUARD\",\"baseHp\":35,\"cooldown\":5,\"accuracy\":0.7,\"cost\":0}", login());

        assertEquals(200, r.statusCode());
        ArgumentCaptor<ContentUpdateDto> saved = ArgumentCaptor.forClass(ContentUpdateDto.class);
        verify(admin).updateGameContent(saved.capture());
        assertEquals(35, saved.getValue().getBaseHp());
    }

    @Test
    void unknownContentIs404() throws Exception {
        doThrow(new ResourceNotFoundException("No content named DRAGON")).when(admin).updateGameContent(any());

        assertEquals(404, send("PUT", RestRoutes.ADMIN_CONTENT, "{\"name\":\"DRAGON\"}", login()).statusCode());
    }

    @Test
    void deleteProfileAndPurgeScore() throws Exception {
        String token = login();

        assertEquals(204, send("DELETE", RestRoutes.path(RestRoutes.ADMIN_PROFILE, "p1"), null, token).statusCode());
        assertEquals(204, send("DELETE", RestRoutes.path(RestRoutes.ADMIN_RUN, "r1"), null, token).statusCode());
        verify(profiles).deleteProfile("p1");
        verify(admin).purgeInvalidScore("r1");
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        String token = login();

        assertEquals(204, send("POST", RestRoutes.ADMIN_LOGOUT, null, token).statusCode());
        assertEquals(401, send("GET", RestRoutes.ADMIN_CONTENT, null, token).statusCode());
    }

    @Test
    void tokensExpire() throws Exception {
        Instant[] now = {Instant.parse("2026-11-23T12:00:00Z")};
        Clock clock = new Clock() {
            @Override
            public ZoneOffset getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return now[0];
            }
        };
        AdminTokens tokens = new AdminTokens(clock);
        String header = RestRoutes.BEARER_PREFIX + tokens.issue().getToken();

        tokens.check(header);
        now[0] = now[0].plus(AdminTokens.LIFETIME).plusSeconds(1);

        assertEquals("Your admin session has expired. Please log in again.",
                org.junit.jupiter.api.Assertions.assertThrows(com.viscera.exception.AuthenticationException.class,
                        () -> tokens.check(header)).getMessage());
    }

    @Test
    void passwordIsHiddenInLogs() {
        assertFalse(new com.viscera.api.dto.AdminLoginRequest("admin", "secret").toString().contains("secret"));
    }
}
