package edu.sst.volunteershifthub;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPageResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;
import edu.sst.volunteershifthub.exception.VolunteerShiftNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import edu.sst.volunteershifthub.service.impl.VolunteerShiftServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
class VolunteerShiftServiceImplTest {

    @Mock
    private VolunteerShiftRepository volunteerShiftRepository;

    @Mock
    private OrganizerProfileRepository organizerProfileRepository;

    @InjectMocks
    private VolunteerShiftServiceImpl service;

    private OrganizerProfile owner;
    private OrganizerProfile otherOwner;
    private VolunteerShift shift;

    @BeforeEach
    void setUp() {
        owner = new OrganizerProfile();
        owner.setId(1L);
        owner.setName("River Cleanup Collective");

        otherOwner = new OrganizerProfile();
        otherOwner.setId(2L);
        otherOwner.setName("Park Friends");

        shift = new VolunteerShift();
        shift.setId(10L);
        shift.setTitle("Riverside sorting shift");
        shift.setDescription("Saturday 09:00 at the east entrance");
        shift.setCauseTags(new ArrayList<>(List.of("cleanup")));
        shift.setOwner(owner);
    }

    @Test
    void createLinksExistingOwnerAndReturnsDto() {
        VolunteerShiftCreateRequest req = new VolunteerShiftCreateRequest(
                "  Riverside sorting shift ",
                " Saturday 09:00 at the east entrance ",
                List.of("cleanup", "Cleanup", "river"),
                1L
        );
        when(organizerProfileRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(volunteerShiftRepository.save(any(VolunteerShift.class)))
                .thenAnswer(inv -> {
                    VolunteerShift saved = inv.getArgument(0);
                    saved.setId(10L);
                    return saved;
                });

        VolunteerShiftResponse res = service.create(req);

        assertEquals(10L, res.getId());
        assertEquals("Riverside sorting shift", res.getTitle());
        assertEquals("Saturday 09:00 at the east entrance", res.getDescription());
        assertEquals(List.of("cleanup", "river"), res.getCauseTags());
        assertEquals(1L, res.getOwnerId());
    }

    @Test
    void createRejectsInvalidOrUnknownOwnerId() {
        assertThrows(InvalidRequestException.class, () -> service.create(
                new VolunteerShiftCreateRequest("Title", "Valid description", List.of("cleanup"), null)));
        assertThrows(InvalidRequestException.class, () -> service.create(
                new VolunteerShiftCreateRequest("Title", "Valid description", List.of("cleanup"), 0L)));

        when(organizerProfileRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(OrganizerProfileNotFoundException.class, () -> service.create(
                new VolunteerShiftCreateRequest("Title", "Valid description", List.of("cleanup"), 99L)));
    }

    @Test
    void findAllReturnsPaginatedResultsSortedByIdAsc() {
        Pageable expectedPageable = PageRequest.of(1, 1, Sort.by(Sort.Direction.ASC, "id"));
        when(volunteerShiftRepository.findAll(expectedPageable))
                .thenReturn(new PageImpl<>(List.of(shift), expectedPageable, 2));

        VolunteerShiftPageResponse res = service.findAll(1, 1);

        assertEquals(1, res.getContent().size());
        assertEquals(1, res.getPage());
        assertEquals(1, res.getSize());
        assertEquals(2L, res.getTotalElements());
        assertEquals(2, res.getTotalPages());
        assertFalse(res.getFirst());
        assertTrue(res.getLast());
    }

    @Test
    void findByIdThrowsSpecificNotFound() {
        when(volunteerShiftRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(VolunteerShiftNotFoundException.class, () -> service.findById(999L));
    }

    @Test
    void replacePreservesIdAndCanReassignOwner() {
        VolunteerShiftReplaceRequest req = new VolunteerShiftReplaceRequest(
                "Morning Park Cleanup",
                "Sunday 08:30 at north gate",
                List.of("parks", "cleanup"),
                2L
        );
        when(volunteerShiftRepository.findById(10L)).thenReturn(Optional.of(shift));
        when(organizerProfileRepository.findById(2L)).thenReturn(Optional.of(otherOwner));
        when(volunteerShiftRepository.save(any(VolunteerShift.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        VolunteerShiftResponse res = service.replace(10L, req);

        assertEquals(10L, res.getId());
        assertEquals("Morning Park Cleanup", res.getTitle());
        assertEquals("Sunday 08:30 at north gate", res.getDescription());
        assertEquals(List.of("parks", "cleanup"), res.getCauseTags());
        assertEquals(2L, res.getOwnerId());
    }

    @Test
    void patchUpdatesOnlyPresentFieldsAndRejectsExplicitNull() {
        VolunteerShiftPatchRequest req = new VolunteerShiftPatchRequest();
        req.setTitle("Updated title");
        when(volunteerShiftRepository.findById(10L)).thenReturn(Optional.of(shift));
        when(volunteerShiftRepository.save(any(VolunteerShift.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        VolunteerShiftResponse res = service.patch(10L, req);

        assertEquals(10L, res.getId());
        assertEquals("Updated title", res.getTitle());
        assertEquals("Saturday 09:00 at the east entrance", res.getDescription());
        assertEquals(List.of("cleanup"), res.getCauseTags());
        assertEquals(1L, res.getOwnerId());

        VolunteerShiftPatchRequest nullOwner = new VolunteerShiftPatchRequest();
        nullOwner.setOwnerId(null);
        assertThrows(InvalidRequestException.class, () -> service.patch(10L, nullOwner));
    }

    @Test
    void findByOwnerIdChecksOwnerExistsFirstAndPaginates() {
        Pageable expectedPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));
        when(organizerProfileRepository.existsById(99L)).thenReturn(false);
        assertThrows(OrganizerProfileNotFoundException.class, () -> service.findByOwnerId(99L, 0, 10));

        when(organizerProfileRepository.existsById(1L)).thenReturn(true);
        when(volunteerShiftRepository.findByOwner_Id(1L, expectedPageable))
                .thenReturn(new PageImpl<>(List.of(shift), expectedPageable, 1));
        VolunteerShiftPageResponse res = service.findByOwnerId(1L, 0, 10);
        assertEquals(1, res.getContent().size());
        assertEquals(10L, res.getContent().get(0).getId());
        assertEquals(1L, res.getTotalElements());
    }

    @Test
    void findByOwnerIdReturnsEmptyPageForOwnerWithoutShifts() {
        Pageable expectedPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));
        when(organizerProfileRepository.existsById(2L)).thenReturn(true);
        when(volunteerShiftRepository.findByOwner_Id(2L, expectedPageable))
                .thenReturn(Page.empty(expectedPageable));

        VolunteerShiftPageResponse res = service.findByOwnerId(2L, 0, 10);
        assertEquals(List.of(), res.getContent());
        assertEquals(0L, res.getTotalElements());
        assertEquals(0, res.getTotalPages());
        assertTrue(res.getFirst());
        assertTrue(res.getLast());
    }

    @Test
    void searchByTagTrimsAndDelegatesWithPagination() {
        Pageable expectedPageable = PageRequest.of(0, 5, Sort.by(Sort.Direction.ASC, "id"));
        when(volunteerShiftRepository.findDistinctByTag(eq("ClEaNuP"), eq(expectedPageable)))
                .thenReturn(new PageImpl<>(List.of(shift), expectedPageable, 1));

        VolunteerShiftPageResponse res = service.searchByTag(" ClEaNuP ", 0, 5);

        assertEquals(1, res.getContent().size());
        assertEquals("Riverside sorting shift", res.getContent().get(0).getTitle());
        verify(volunteerShiftRepository).findDistinctByTag("ClEaNuP", expectedPageable);
    }

    @Test
    void searchByTagRejectsBlankAndTooLong() {
        assertThrows(InvalidRequestException.class, () -> service.searchByTag("", 0, 10));
        assertThrows(InvalidRequestException.class, () -> service.searchByTag("z".repeat(41), 0, 10));
    }
}
