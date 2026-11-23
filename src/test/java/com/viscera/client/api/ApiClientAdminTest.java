package com.viscera.client.api;

import com.viscera.api.controller.AdminController;
import com.viscera.api.controller.AdminTokens;
import com.viscera.api.dto.ContentUpdateDto;
import com.viscera.api.server.ApiServer;
import com.viscera.orm.entity.ContentDefinitionEntity;
import com.viscera.service.AdminService;
import com.viscera.service.ProfileService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The real client logging in and using the admin routes on a real server. */
class ApiClientAdminTest {

    private AdminService admin;
    private ProfileService profiles;
    private ApiServer server;
    private ApiClient api;

    @BeforeEach
    void start() throws Exception {
        admin = mock(AdminService.class);
        profiles = mock(ProfileService.class);
        when(admin.authenticate("admin", "admin")).thenReturn(true);
        ContentDefinitionEntity bat = mock(ContentDefinitionEntity.class);
        when(bat.getName()).thenReturn("BAT");
        when(bat.getBaseHp()).thenReturn(18);
        when(admin.getAllContent()).thenReturn(List.of(bat));
        server = new ApiServer(List.of(new AdminController(admin, profiles, new AdminTokens())));
        api = new ApiClient("http://127.0.0.1:" + server.start(0) + ApiServer.CONTEXT_PATH, Runnable::run);
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    private static int status(ExecutionException e) {
        return ((ApiException) ApiExceptionHandler.unwrap(e)).statusCode();
    }

    @Test
    void tokenIsSentAfterLoginAndDroppedAfterLogout() throws Exception {
        ExecutionException before = assertThrows(ExecutionException.class,
                () -> api.getContent().get(10, TimeUnit.SECONDS));
        assertEquals(401, status(before));

        api.adminLogin("admin", "admin").get(10, TimeUnit.SECONDS);
        List<ContentUpdateDto> content = api.getContent().get(10, TimeUnit.SECONDS);
        assertEquals("BAT", content.get(0).getName());
        assertEquals(18, content.get(0).getBaseHp());

        api.adminLogout().get(10, TimeUnit.SECONDS);
        ExecutionException after = assertThrows(ExecutionException.class,
                () -> api.getContent().get(10, TimeUnit.SECONDS));
        assertEquals(401, status(after));
    }

    @Test
    void wrongPasswordGivesTheServerMessage() {
        ExecutionException e = assertThrows(ExecutionException.class,
                () -> api.adminLogin("admin", "nope").get(10, TimeUnit.SECONDS));

        assertEquals("Wrong username or password.", ApiExceptionHandler.friendlyMessage(e));
    }

    @Test
    void updateAndDeletesReachTheServices() throws Exception {
        api.adminLogin("admin", "admin").get(10, TimeUnit.SECONDS);

        api.updateContent(new ContentUpdateDto("BAT", 20, 5, 0.8, 0)).get(10, TimeUnit.SECONDS);
        api.adminDeleteProfile("p1").get(10, TimeUnit.SECONDS);
        api.adminDeleteRun("r1").get(10, TimeUnit.SECONDS);

        verify(admin).updateGameContent(any());
        verify(profiles).deleteProfile("p1");
        verify(admin).purgeInvalidScore("r1");
    }
}
