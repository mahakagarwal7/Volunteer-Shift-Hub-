package edu.sst.volunteershifthub;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePageResponse;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.exception.DuplicateOrganizerProfileEmailException;
import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.service.impl.OrganizerProfileServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

        assertThrows(DuplicateOrganizerProfileEmailException.class, () -> service.create(req));
    }

    @Test
    void createTranslatesDataIntegrityViolationToDuplicateEmailException() {
        OrganizerProfileCreateRequest req = new OrganizerProfileCreateRequest(
                "Other Org",
                "race@example.test",
                "Some valid mission",
                List.of("environment")
        );
        when(organizerProfileRepository.findByEmailIgnoreCase("race@example.test"))
                .thenReturn(Optional.empty());
        when(organizerProfileRepository.saveAndFlush(any(OrganizerProfile.class)))
                .thenThrow(new DataIntegrityViolationException("unique constraint"));

        assertThrows(DuplicateOrganizerProfileEmailException.class, () -> service.create(req));
    }

    @Test
    void createRejectsInvalidInput() {
        assertThrows(InvalidRequestException.class, () -> service.create(
                new OrganizerProfileCreateRequest(" ", "a@b.test", "Mission", List.of("env"))));
        assertThrows(InvalidRequestException.class, () -> service.create(
                new OrganizerProfileCreateRequest(" A ", "a@b.test", "Mission", List.of("env"))));
        assertThrows(InvalidRequestException.class, () -> service.create(
                new OrganizerProfileCreateRequest("Org", "not-an-email", "Mission", List.of("env"))));
        assertThrows(InvalidRequestException.class, () -> service.create(
                new OrganizerProfileCreateRequest("Org", "a@b.test", "abcd", List.of("env"))));
        assertThrows(InvalidRequestException.class, () -> service.create(
                new OrganizerProfileCreateRequest("Org", "a@b.test", "Mission", null)));
        assertThrows(InvalidRequestException.class, () -> service.create(
                new OrganizerProfileCreateRequest("Org", "a@b.test", "Mission", List.of("  "))));
        assertThrows(InvalidRequestException.class, () -> service.create(
                new OrganizerProfileCreateRequest("Org", "a@b.test", "Mission", List.of("x".repeat(41)))));
        assertThrows(InvalidRequestException.class, () -> service.create(
                new OrganizerProfileCreateRequest("Org", "a@b.test", "Mission",
                        List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11"))));
    }

    @Test
    void findAllReturnsPaginatedSortedByIdAsc() {
        Pageable expectedPageable = PageRequest.of(0, 2, Sort.by(Sort.Direction.ASC, "id"));
        Page<OrganizerProfile> page = new PageImpl<>(List.of(sample), expectedPageable, 3);
        when(organizerProfileRepository.findAll(expectedPageable)).thenReturn(page);

        OrganizerProfilePageResponse res = service.findAll(0, 2);

        assertEquals(1, res.getContent().size());
        assertEquals(0, res.getPage());
        assertEquals(2, res.getSize());
        assertEquals(3L, res.getTotalElements());
        assertEquals(2, res.getTotalPages());
        assertTrue(res.getFirst());
        assertFalse(res.getLast());
    }

    @Test
    void findAllHandlesEmptyMatchesWithFirstAndLastTrue() {
        Pageable expectedPageable = PageRequest.of(2, 10, Sort.by(Sort.Direction.ASC, "id"));
        when(organizerProfileRepository.findAll(expectedPageable)).thenReturn(Page.empty(expectedPageable));

        OrganizerProfilePageResponse res = service.findAll(2, 10);

        assertEquals(List.of(), res.getContent());
        assertEquals(2, res.getPage());
        assertEquals(10, res.getSize());
        assertEquals(0L, res.getTotalElements());
        assertEquals(0, res.getTotalPages());
        assertTrue(res.getFirst());
        assertTrue(res.getLast());
    }

    @Test
    void findAllRejectsInvalidPaging() {
        assertThrows(InvalidRequestException.class, () -> service.findAll(-1, 10));
        assertThrows(InvalidRequestException.class, () -> service.findAll(0, 0));
        assertThrows(InvalidRequestException.class, () -> service.findAll(0, 101));
    }

    @Test
    void findByIdThrowsWhenMissingOrInvalid() {
        assertThrows(InvalidRequestException.class, () -> service.findById(0L));
        when(organizerProfileRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(OrganizerProfileNotFoundException.class, () -> service.findById(99L));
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

        assertThrows(DuplicateOrganizerProfileEmailException.class, () -> service.replace(1L, req));
    }

    @Test
    void patchUpdatesOnlyPresentFieldsAndAllowsEmptyNoOp() {
        OrganizerProfilePatchRequest req = new OrganizerProfilePatchRequest();
        req.setMission("Updated mission only");

        when(organizerProfileRepository.findById(1L)).thenReturn(Optional.of(sample));
        when(organizerProfileRepository.saveAndFlush(any(OrganizerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        OrganizerProfileResponse res = service.patch(1L, req);
        assertEquals("River Cleanup Collective", res.getName());
        assertEquals("river-team@example.test", res.getEmail());
        assertEquals("Updated mission only", res.getMission());
        assertEquals(List.of("environment"), res.getCauses());

        OrganizerProfilePatchRequest noOp = new OrganizerProfilePatchRequest();
        OrganizerProfileResponse noOpRes = service.patch(1L, noOp);
        assertEquals("River Cleanup Collective", noOpRes.getName());
    }

    @Test
    void patchRejectsExplicitNullOnRequiredFields() {
        when(organizerProfileRepository.findById(1L)).thenReturn(Optional.of(sample));

        OrganizerProfilePatchRequest nullName = new OrganizerProfilePatchRequest();
        nullName.setName(null);
        assertThrows(InvalidRequestException.class, () -> service.patch(1L, nullName));

        OrganizerProfilePatchRequest nullCauses = new OrganizerProfilePatchRequest();
        nullCauses.setCauses(null);
        assertThrows(InvalidRequestException.class, () -> service.patch(1L, nullCauses));
    }

    @Test
    void patchEmptyListClearsCauses() {
        OrganizerProfilePatchRequest req = new OrganizerProfilePatchRequest();
        req.setCauses(List.of());
        when(organizerProfileRepository.findById(1L)).thenReturn(Optional.of(sample));
        when(organizerProfileRepository.saveAndFlush(any(OrganizerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        OrganizerProfileResponse res = service.patch(1L, req);

        assertEquals(List.of(), res.getCauses());
        assertEquals("River Cleanup Collective", res.getName());
    }

    @Test
    void searchByTagTrimsAndDelegatesWithPagination() {
        Pageable expectedPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));
        when(organizerProfileRepository.findDistinctByTag(eq("EnViRoNmEnT"), eq(expectedPageable)))
                .thenReturn(new PageImpl<>(List.of(sample), expectedPageable, 1));

        OrganizerProfilePageResponse res = service.searchByTag("  EnViRoNmEnT ", 0, 10);

        assertEquals(1, res.getContent().size());
        assertEquals("River Cleanup Collective", res.getContent().get(0).getName());
        assertEquals(1L, res.getTotalElements());
        verify(organizerProfileRepository).findDistinctByTag("EnViRoNmEnT", expectedPageable);
    }

    @Test
    void searchByTagRejectsBlankAndTooLong() {
        assertThrows(InvalidRequestException.class, () -> service.searchByTag("   ", 0, 10));
        assertThrows(InvalidRequestException.class, () -> service.searchByTag("a".repeat(41), 0, 10));
    }
}
