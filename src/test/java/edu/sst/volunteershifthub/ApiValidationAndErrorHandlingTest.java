package edu.sst.volunteershifthub;

import edu.sst.volunteershifthub.controller.OrganizerProfileController;
import edu.sst.volunteershifthub.controller.VolunteerShiftController;
import edu.sst.volunteershifthub.dto.OrganizerProfilePageResponse;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftPageResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.exception.DuplicateOrganizerProfileEmailException;
import edu.sst.volunteershifthub.exception.GlobalExceptionHandler;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;
import edu.sst.volunteershifthub.exception.VolunteerShiftNotFoundException;
import edu.sst.volunteershifthub.service.OrganizerProfileService;
import edu.sst.volunteershifthub.service.VolunteerShiftService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {OrganizerProfileController.class, VolunteerShiftController.class})
@Import(GlobalExceptionHandler.class)
class ApiValidationAndErrorHandlingTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrganizerProfileService organizerProfileService;

    @MockitoBean
    private VolunteerShiftService volunteerShiftService;

    @Test
    void createProfileRejectsInvalidBodyFieldsBeforeService() throws Exception {
        String body = """
                {
                  "name": "  A  ",
                  "email": "not-an-email",
                  "mission": "  hi  ",
                  "causes": ["   "]
                }
                """;
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors", hasKey("name")))
                .andExpect(jsonPath("$.errors", hasKey("email")))
                .andExpect(jsonPath("$.errors", hasKey("mission")))
                .andExpect(jsonPath("$.errors", hasKey("causes[0]")));

        verifyNoInteractions(organizerProfileService);
    }

    @Test
    void createProfileRejectsMissingCausesArrayAndMoreThanTenTags() throws Exception {
        String missingCauses = """
                {
                  "name": "River Org",
                  "email": "river@example.test",
                  "mission": "Organizes cleanups"
                }
                """;
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(missingCauses))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("causes")));

        String tooMany = """
                {
                  "name": "River Org",
                  "email": "river@example.test",
                  "mission": "Organizes cleanups",
                  "causes": ["t1","t2","t3","t4","t5","t6","t7","t8","t9","t10","t11"]
                }
                """;
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tooMany))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("causes")));

        verifyNoInteractions(organizerProfileService);
    }

    @Test
    void createProfileAllowsPaddedStringWithinTrimmedMaxLength() throws Exception {
        String paddedName = "  " + "A".repeat(100) + "  ";
        OrganizerProfileResponse response = new OrganizerProfileResponse(
                1L, "A".repeat(100), "river@example.test", "Organizes cleanups", List.of()
        );
        when(organizerProfileService.create(any())).thenReturn(response);

        String body = """
                {
                  "name": "%s",
                  "email": "  river@example.test  ",
                  "mission": "Organizes cleanups",
                  "causes": []
                }
                """.formatted(paddedName);

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void patchProfileRejectsExplicitNullsAndAllowsEmptyBody() throws Exception {
        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": null, \"email\": null, \"mission\": null, \"causes\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors", hasKey("name")))
                .andExpect(jsonPath("$.errors", hasKey("email")))
                .andExpect(jsonPath("$.errors", hasKey("mission")))
                .andExpect(jsonPath("$.errors", hasKey("causes")));

        verifyNoInteractions(organizerProfileService);

        OrganizerProfileResponse unchanged = new OrganizerProfileResponse(
                1L, "River Org", "river@example.test", "Organizes cleanups", List.of("cleanup")
        );
        when(organizerProfileService.patch(eq(1L), any())).thenReturn(unchanged);

        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void patchShiftRejectsExplicitNullsAndAllowsClearingTags() throws Exception {
        mockMvc.perform(patch("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": null, \"description\": null, \"causeTags\": null, \"ownerId\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("title")))
                .andExpect(jsonPath("$.errors", hasKey("description")))
                .andExpect(jsonPath("$.errors", hasKey("causeTags")))
                .andExpect(jsonPath("$.errors", hasKey("ownerId")));

        verifyNoInteractions(volunteerShiftService);

        VolunteerShiftResponse cleared = new VolunteerShiftResponse(
                1L, "Shift", "Meeting details", List.of(), 1L
        );
        when(volunteerShiftService.patch(eq(1L), any())).thenReturn(cleared);

        mockMvc.perform(patch("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"causeTags\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.causeTags").isEmpty());
    }

    @Test
    void replaceShiftRejectsNonPositiveOwnerIdAndMalformedTypes() throws Exception {
        mockMvc.perform(put("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Valid shift",
                                  "description": "Valid description",
                                  "causeTags": ["cleanup"],
                                  "ownerId": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("ownerId")));

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": \"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Valid shift",
                                  "description": "Valid description",
                                  "causeTags": ["cleanup"],
                                  "ownerId": 1.5
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Valid shift",
                                  "description": "Valid description",
                                  "causeTags": ["cleanup", null],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("causeTags[1]")));

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void validatesPathVariablesAndPagingAndTagQueryParams() throws Exception {
        mockMvc.perform(get("/api/profiles/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("id")));

        mockMvc.perform(get("/api/profiles/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("id")));

        mockMvc.perform(get("/api/profiles?page=-1&size=10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("page")));

        mockMvc.perform(get("/api/profiles?page=0&size=0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("size")));

        mockMvc.perform(get("/api/profiles?page=0&size=101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("size")));

        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("tag")));

        mockMvc.perform(get("/api/profiles/search").queryParam("tag", "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("tag")));

        mockMvc.perform(get("/api/listings/search?tag=" + "x".repeat(41)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("tag")));

        mockMvc.perform(get("/api/listings/by-owner/-5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("ownerId")));

        mockMvc.perform(get("/api/listings/by-owner/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("ownerId")));

        verifyNoInteractions(organizerProfileService, volunteerShiftService);
    }

    @Test
    void mapsDomainAndFrameworkErrorsAndSafeCatchAll500() throws Exception {
        when(organizerProfileService.findById(99L))
                .thenThrow(new OrganizerProfileNotFoundException("OrganizerProfile not found with id: 99"));
        mockMvc.perform(get("/api/profiles/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/profiles/99"))
                .andExpect(jsonPath("$.errors").isEmpty());

        when(volunteerShiftService.findById(99L))
                .thenThrow(new VolunteerShiftNotFoundException("VolunteerShift not found with id: 99"));
        mockMvc.perform(get("/api/listings/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        when(organizerProfileService.create(any()))
                .thenThrow(new DuplicateOrganizerProfileEmailException("Contact email is already in use: dup@example.test"));
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "River Org",
                                  "email": "dup@example.test",
                                  "mission": "Valid mission",
                                  "causes": []
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(delete("/api/profiles/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));

        when(organizerProfileService.findAll(0, 10))
                .thenThrow(new RuntimeException("sensitive db password leak"));
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message", is("Internal server error")))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void returnsPaginatedEnvelopeShapes() throws Exception {
        when(organizerProfileService.findAll(0, 10))
                .thenReturn(new OrganizerProfilePageResponse(List.of(), 0, 10, 0L, 0, true, true));
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        when(volunteerShiftService.findByOwnerId(1L, 0, 10))
                .thenReturn(new VolunteerShiftPageResponse(List.of(), 0, 10, 0L, 0, true, true));
        mockMvc.perform(get("/api/listings/by-owner/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }
}
