package edu.sst.volunteershifthub;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.exception.BadRequestException;
import edu.sst.volunteershifthub.exception.ResourceNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import edu.sst.volunteershifthub.service.impl.VolunteerShiftServiceImpl;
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
    void createRejectsMissingOwnerIdOrUnknownOwner() {
        assertThrows(BadRequestException.class, () -> service.create(
                new VolunteerShiftCreateRequest("Title", "Desc", List.of("cleanup"), null)));

        when(organizerProfileRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.create(
                new VolunteerShiftCreateRequest("Title", "Desc", List.of("cleanup"), 99L)));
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
    void patchUpdatesOnlySuppliedFields() {
        VolunteerShiftPatchRequest req = new VolunteerShiftPatchRequest(
                "Updated title",
                null,
                null,
                null
        );
        when(volunteerShiftRepository.findById(10L)).thenReturn(Optional.of(shift));
        when(volunteerShiftRepository.save(any(VolunteerShift.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        VolunteerShiftResponse res = service.patch(10L, req);

        assertEquals(10L, res.getId());
        assertEquals("Updated title", res.getTitle());
        assertEquals("Saturday 09:00 at the east entrance", res.getDescription());
        assertEquals(List.of("cleanup"), res.getCauseTags());
        assertEquals(1L, res.getOwnerId());
    }

    @Test
    void findByOwnerIdChecksOwnerExistsFirst() {
        when(organizerProfileRepository.existsById(99L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> service.findByOwnerId(99L));

        when(organizerProfileRepository.existsById(1L)).thenReturn(true);
        when(volunteerShiftRepository.findByOwner_Id(1L)).thenReturn(List.of(shift));
        List<VolunteerShiftResponse> res = service.findByOwnerId(1L);
        assertEquals(1, res.size());
        assertEquals(10L, res.get(0).getId());
    }

    @Test
    void findByOwnerIdReturnsEmptyListForOwnerWithoutShifts() {
        when(organizerProfileRepository.existsById(2L)).thenReturn(true);
        when(volunteerShiftRepository.findByOwner_Id(2L)).thenReturn(List.of());

        List<VolunteerShiftResponse> res = service.findByOwnerId(2L);
        assertEquals(List.of(), res);
    }

    @Test
    void searchByTagTrimsAndDelegates() {
        when(volunteerShiftRepository.findDistinctByTag("ClEaNuP")).thenReturn(List.of(shift));

        List<VolunteerShiftResponse> res = service.searchByTag(" ClEaNuP ");

        assertEquals(1, res.size());
        assertEquals("Riverside sorting shift", res.get(0).getTitle());
        verify(volunteerShiftRepository).findDistinctByTag("ClEaNuP");
    }

    @Test
    void searchByTagRejectsBlank() {
        assertThrows(BadRequestException.class, () -> service.searchByTag(""));
    }
}
