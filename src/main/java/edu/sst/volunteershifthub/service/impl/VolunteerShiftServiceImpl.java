package edu.sst.volunteershifthub.service.impl;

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
import edu.sst.volunteershifthub.service.VolunteerShiftService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class VolunteerShiftServiceImpl implements VolunteerShiftService {

    private final VolunteerShiftRepository volunteerShiftRepository;
    private final OrganizerProfileRepository organizerProfileRepository;

    public VolunteerShiftServiceImpl(
            VolunteerShiftRepository volunteerShiftRepository,
            OrganizerProfileRepository organizerProfileRepository
    ) {
        this.volunteerShiftRepository = volunteerShiftRepository;
        this.organizerProfileRepository = organizerProfileRepository;
    }

    @Override
    @Transactional
    public VolunteerShiftResponse create(VolunteerShiftCreateRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body must not be null");
        }
        String title = ValidationUtils.requireNonBlank(request.getTitle(), "title", 255);
        String description = ValidationUtils.requireNonBlank(request.getDescription(), "description", 1000);
        List<String> causeTags = ValidationUtils.normalizeTags(request.getCauseTags(), "causeTags");
        OrganizerProfile owner = requireOwner(request.getOwnerId());

        VolunteerShift shift = new VolunteerShift();
        shift.setTitle(title);
        shift.setDescription(description);
        shift.setCauseTags(causeTags);
        shift.setOwner(owner);

        return toResponse(volunteerShiftRepository.save(shift));
    }

    @Override
    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> findAll() {
        return volunteerShiftRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public VolunteerShiftResponse findById(Long id) {
        return toResponse(findEntityById(id));
    }

    @Override
    @Transactional
    public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body must not be null");
        }
        VolunteerShift existing = findEntityById(id);

        String title = ValidationUtils.requireNonBlank(request.getTitle(), "title", 255);
        String description = ValidationUtils.requireNonBlank(request.getDescription(), "description", 1000);
        List<String> causeTags = ValidationUtils.normalizeTags(request.getCauseTags(), "causeTags");
        OrganizerProfile owner = requireOwner(request.getOwnerId());

        existing.setTitle(title);
        existing.setDescription(description);
        existing.getCauseTags().clear();
        existing.getCauseTags().addAll(causeTags);
        existing.setOwner(owner);

        return toResponse(volunteerShiftRepository.save(existing));
    }

    @Override
    @Transactional
    public VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body must not be null");
        }
        VolunteerShift existing = findEntityById(id);

        if (request.getTitle() != null) {
            existing.setTitle(ValidationUtils.requireNonBlank(request.getTitle(), "title", 255));
        }
        if (request.getDescription() != null) {
            existing.setDescription(ValidationUtils.requireNonBlank(request.getDescription(), "description", 1000));
        }
        if (request.getCauseTags() != null) {
            List<String> causeTags = ValidationUtils.normalizeTags(request.getCauseTags(), "causeTags");
            existing.getCauseTags().clear();
            existing.getCauseTags().addAll(causeTags);
        }
        if (request.getOwnerId() != null) {
            existing.setOwner(findOwnerById(request.getOwnerId()));
        }

        return toResponse(volunteerShiftRepository.save(existing));
    }

    @Override
    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> searchByTag(String tag) {
        String normalizedTag = ValidationUtils.requireNonBlank(tag, "tag", 255);
        return volunteerShiftRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> findByOwnerId(Long ownerId) {
        if (!organizerProfileRepository.existsById(ownerId)) {
            throw new ResourceNotFoundException("OrganizerProfile not found with id: " + ownerId);
        }
        return volunteerShiftRepository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private VolunteerShift findEntityById(Long id) {
        return volunteerShiftRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VolunteerShift not found with id: " + id));
    }

    private OrganizerProfile requireOwner(Long ownerId) {
        if (ownerId == null) {
            throw new BadRequestException("ownerId must not be null");
        }
        return findOwnerById(ownerId);
    }

    private OrganizerProfile findOwnerById(Long ownerId) {
        return organizerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("OrganizerProfile not found with id: " + ownerId));
    }

    private VolunteerShiftResponse toResponse(VolunteerShift shift) {
        return new VolunteerShiftResponse(
                shift.getId(),
                shift.getTitle(),
                shift.getDescription(),
                new ArrayList<>(shift.getCauseTags()),
                shift.getOwner().getId()
        );
    }
}
