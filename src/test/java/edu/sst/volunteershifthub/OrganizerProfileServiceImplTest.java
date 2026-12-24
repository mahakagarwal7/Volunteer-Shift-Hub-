package edu.sst.volunteershifthub;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.exception.BadRequestException;
import edu.sst.volunteershifthub.exception.DuplicateResourceException;
import edu.sst.volunteershifthub.exception.ResourceNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.service.impl.OrganizerProfileServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganizerProfileServiceImplTest {

    @Mock
    private OrganizerProfileRepository organizerProfileRepository;

    @InjectMocks
    private OrganizerProfileServiceImpl service;

    private OrganizerProfile sample;

    @BeforeEach
    void setUp() {
        sample = new OrganizerProfile();
        sample.setId(1L);
        sample.setName("River Cleanup Collective");
        sample.setEmail("river-team@example.test");
        sample.setMission("Organizes riverside cleanups");
        sample.setCauses(new ArrayList<>(List.of("environment")));
    }

    @Test
    void createNormalizesFieldsAndReturnsResponse() {
        OrganizerProfileCreateRequest req = new OrganizerProfileCreateRequest(
                "  River Cleanup Collective  ",
                "  river-team@example.test ",
                " Organizes riverside cleanups ",
                List.of(" environment ", "Environment", "community")
        );
        when(organizerProfileRepository.findByEmailIgnoreCase("river-team@example.test"))
                .thenReturn(Optional.empty());
        when(organizerProfileRepository.saveAndFlush(any(OrganizerProfile.class)))
                .thenAnswer(inv -> {
                    OrganizerProfile saved = inv.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        OrganizerProfileResponse res = service.create(req);

        assertEquals(1L, res.getId());
        assertEquals("River Cleanup Collective", res.getName());
        assertEquals("river-team@example.test", res.getEmail());
        assertEquals("Organizes riverside cleanups", res.getMission());
        assertEquals(List.of("environment", "community"), res.getCauses());
    }

    @Test
    void createRejectsDuplicateEmailCaseInsensitively() {
        OrganizerProfileCreateRequest req = new OrganizerProfileCreateRequest(
                "Other Org",
                "RIVER-TEAM@example.test",
                "Some mission",
                List.of("environment")
        );
        when(organizerProfileRepository.findByEmailIgnoreCase("RIVER-TEAM@example.test"))
                .thenReturn(Optional.of(sample));

        assertThrows(DuplicateResourceException.class, () -> service.create(req));
    }

    @Test
    void createRejectsInvalidInput() {
        assertThrows(BadRequestException.class, () -> service.create(
                new OrganizerProfileCreateRequest(" ", "a@b.test", "Mission", List.of("env"))));
        assertThrows(BadRequestException.class, () -> service.create(
                new OrganizerProfileCreateRequest("Org", "not-an-email", "Mission", List.of("env"))));
        assertThrows(BadRequestException.class, () -> service.create(
                new OrganizerProfileCreateRequest("Org", "a@b.test", "", List.of("env"))));
        assertThrows(BadRequestException.class, () -> service.create(
                new OrganizerProfileCreateRequest("Org", "a@b.test", "Mission", List.of("  "))));
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(organizerProfileRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.findById(99L));
    }

    @Test
    void replacePreservesIdAndAllowsSameRecordEmail() {
        OrganizerProfileReplaceRequest req = new OrganizerProfileReplaceRequest(
                "River Collective Updated",
                "RIVER-TEAM@example.test",
                "Updated mission",
                List.of("water", "ecology")
        );
        when(organizerProfileRepository.findById(1L)).thenReturn(Optional.of(sample));
        when(organizerProfileRepository.findByEmailIgnoreCase("RIVER-TEAM@example.test"))
                .thenReturn(Optional.of(sample));
        when(organizerProfileRepository.saveAndFlush(any(OrganizerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        OrganizerProfileResponse res = service.replace(1L, req);

        assertEquals(1L, res.getId());
        assertEquals("River Collective Updated", res.getName());
        assertEquals("RIVER-TEAM@example.test", res.getEmail());
        assertEquals("Updated mission", res.getMission());
        assertEquals(List.of("water", "ecology"), res.getCauses());
    }

    @Test
    void replaceRejectsConflictingEmailFromAnotherProfile() {
        OrganizerProfile other = new OrganizerProfile();
        other.setId(2L);
        other.setEmail("taken@example.test");

        OrganizerProfileReplaceRequest req = new OrganizerProfileReplaceRequest(
                "Name",
                "taken@example.test",
                "Mission",
                List.of("env")
        );
        when(organizerProfileRepository.findById(1L)).thenReturn(Optional.of(sample));
        when(organizerProfileRepository.findByEmailIgnoreCase("taken@example.test"))
                .thenReturn(Optional.of(other));

        assertThrows(DuplicateResourceException.class, () -> service.replace(1L, req));
    }

    @Test
    void patchUpdatesOnlyNonNullFieldsAndPreservesRest() {
        OrganizerProfilePatchRequest req = new OrganizerProfilePatchRequest(
                null,
                null,
                "Updated mission only",
                null
        );
        when(organizerProfileRepository.findById(1L)).thenReturn(Optional.of(sample));
        when(organizerProfileRepository.saveAndFlush(any(OrganizerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        OrganizerProfileResponse res = service.patch(1L, req);

        assertEquals(1L, res.getId());
        assertEquals("River Cleanup Collective", res.getName());
        assertEquals("river-team@example.test", res.getEmail());
        assertEquals("Updated mission only", res.getMission());
        assertEquals(List.of("environment"), res.getCauses());
    }

    @Test
    void patchEmptyListClearsCauses() {
        OrganizerProfilePatchRequest req = new OrganizerProfilePatchRequest(null, null, null, List.of());
        when(organizerProfileRepository.findById(1L)).thenReturn(Optional.of(sample));
        when(organizerProfileRepository.saveAndFlush(any(OrganizerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        OrganizerProfileResponse res = service.patch(1L, req);

        assertEquals(List.of(), res.getCauses());
        assertEquals("River Cleanup Collective", res.getName());
    }

    @Test
    void searchByTagTrimsAndDelegates() {
        when(organizerProfileRepository.findDistinctByTag("EnViRoNmEnT")).thenReturn(List.of(sample));

        List<OrganizerProfileResponse> res = service.searchByTag("  EnViRoNmEnT ");

        assertEquals(1, res.size());
        assertEquals("River Cleanup Collective", res.get(0).getName());
        verify(organizerProfileRepository).findDistinctByTag("EnViRoNmEnT");
    }

    @Test
    void searchByTagRejectsBlank() {
        assertThrows(BadRequestException.class, () -> service.searchByTag("   "));
    }
}
