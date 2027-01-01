package edu.sst.volunteershifthub.service.impl;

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
import edu.sst.volunteershifthub.service.VolunteerShiftService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
            throw new InvalidRequestException("Request body must not be null");
        }
        String title = ValidationUtils.requireTrimmedLength(
                request.getTitle(), "title", ValidationUtils.MIN_NAME_LENGTH, ValidationUtils.MAX_NAME_LENGTH
        );
        String description = ValidationUtils.requireTrimmedLength(
                request.getDescription(), "description",
                ValidationUtils.MIN_DESCRIPTION_LENGTH, ValidationUtils.MAX_DESCRIPTION_LENGTH
        );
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
    public VolunteerShiftPageResponse findAll(int page, int size) {
        Pageable pageable = ValidationUtils.buildPageable(page, size);
        return toPageResponse(volunteerShiftRepository.findAll(pageable));
    }

    @Override
    @Transactional(readOnly = true)
    public VolunteerShiftResponse findById(Long id) {
        ValidationUtils.requirePositiveId(id, "id");
        return toResponse(findEntityById(id));
    }

    @Override
    @Transactional
    public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
        ValidationUtils.requirePositiveId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }
        VolunteerShift existing = findEntityById(id);

        String title = ValidationUtils.requireTrimmedLength(
                request.getTitle(), "title", ValidationUtils.MIN_NAME_LENGTH, ValidationUtils.MAX_NAME_LENGTH
        );
        String description = ValidationUtils.requireTrimmedLength(
                request.getDescription(), "description",
                ValidationUtils.MIN_DESCRIPTION_LENGTH, ValidationUtils.MAX_DESCRIPTION_LENGTH
        );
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
        ValidationUtils.requirePositiveId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }
        VolunteerShift existing = findEntityById(id);

        String newTitle = null;
        if (request.isTitlePresent()) {
            newTitle = ValidationUtils.requireTrimmedLength(
                    request.getTitle(), "title", ValidationUtils.MIN_NAME_LENGTH, ValidationUtils.MAX_NAME_LENGTH
            );
        }
        String newDescription = null;
        if (request.isDescriptionPresent()) {
            newDescription = ValidationUtils.requireTrimmedLength(
                    request.getDescription(), "description",
                    ValidationUtils.MIN_DESCRIPTION_LENGTH, ValidationUtils.MAX_DESCRIPTION_LENGTH
            );
        }
        List<String> newCauseTags = null;
        if (request.isCauseTagsPresent()) {
            newCauseTags = ValidationUtils.normalizeTags(request.getCauseTags(), "causeTags");
        }
        OrganizerProfile newOwner = null;
        if (request.isOwnerIdPresent()) {
            newOwner = requireOwner(request.getOwnerId());
        }

        if (newTitle != null) {
            existing.setTitle(newTitle);
        }
        if (newDescription != null) {
            existing.setDescription(newDescription);
        }
        if (newCauseTags != null) {
            existing.getCauseTags().clear();
            existing.getCauseTags().addAll(newCauseTags);
        }
        if (newOwner != null) {
            existing.setOwner(newOwner);
        }

        return toResponse(volunteerShiftRepository.save(existing));
    }

    @Override
    @Transactional(readOnly = true)
    public VolunteerShiftPageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = ValidationUtils.requireTrimmedLength(
                tag, "tag", ValidationUtils.MIN_TAG_LENGTH, ValidationUtils.MAX_TAG_LENGTH
        );
        Pageable pageable = ValidationUtils.buildPageable(page, size);
        return toPageResponse(volunteerShiftRepository.findDistinctByTag(normalizedTag, pageable));
    }

    @Override
    @Transactional(readOnly = true)
    public VolunteerShiftPageResponse findByOwnerId(Long ownerId, int page, int size) {
        ValidationUtils.requirePositiveId(ownerId, "ownerId");
        Pageable pageable = ValidationUtils.buildPageable(page, size);
        if (!organizerProfileRepository.existsById(ownerId)) {
            throw new OrganizerProfileNotFoundException("OrganizerProfile not found with id: " + ownerId);
        }
        return toPageResponse(volunteerShiftRepository.findByOwner_Id(ownerId, pageable));
    }

    private VolunteerShift findEntityById(Long id) {
        return volunteerShiftRepository.findById(id)
                .orElseThrow(() -> new VolunteerShiftNotFoundException("VolunteerShift not found with id: " + id));
    }

    private OrganizerProfile requireOwner(Long ownerId) {
        ValidationUtils.requirePositiveId(ownerId, "ownerId");
        return organizerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new OrganizerProfileNotFoundException(
                        "OrganizerProfile not found with id: " + ownerId
                ));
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

    private VolunteerShiftPageResponse toPageResponse(Page<VolunteerShift> pageResult) {
        List<VolunteerShiftResponse> content = pageResult.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean noMatches = pageResult.getTotalElements() == 0;
        return new VolunteerShiftPageResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                noMatches || pageResult.isFirst(),
                noMatches || pageResult.isLast()
        );
    }
}
