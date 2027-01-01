package edu.sst.volunteershifthub.service.impl;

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
import edu.sst.volunteershifthub.service.OrganizerProfileService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class OrganizerProfileServiceImpl implements OrganizerProfileService {

    private final OrganizerProfileRepository organizerProfileRepository;

    public OrganizerProfileServiceImpl(OrganizerProfileRepository organizerProfileRepository) {
        this.organizerProfileRepository = organizerProfileRepository;
    }

    @Override
    @Transactional
    public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }
        String name = ValidationUtils.requireTrimmedLength(
                request.getName(), "name", ValidationUtils.MIN_NAME_LENGTH, ValidationUtils.MAX_NAME_LENGTH
        );
        String email = ValidationUtils.requireValidEmail(request.getEmail());
        String mission = ValidationUtils.requireTrimmedLength(
                request.getMission(), "mission",
                ValidationUtils.MIN_DESCRIPTION_LENGTH, ValidationUtils.MAX_DESCRIPTION_LENGTH
        );
        List<String> causes = ValidationUtils.normalizeTags(request.getCauses(), "causes");

        ensureEmailAvailable(email, null);

        OrganizerProfile profile = new OrganizerProfile();
        profile.setName(name);
        profile.setEmail(email);
        profile.setMission(mission);
        profile.setCauses(causes);

        return toResponse(saveHandlingConflict(profile, email));
    }

    @Override
    @Transactional(readOnly = true)
    public OrganizerProfilePageResponse findAll(int page, int size) {
        Pageable pageable = ValidationUtils.buildPageable(page, size);
        return toPageResponse(organizerProfileRepository.findAll(pageable));
    }

    @Override
    @Transactional(readOnly = true)
    public OrganizerProfileResponse findById(Long id) {
        ValidationUtils.requirePositiveId(id, "id");
        return toResponse(findEntityById(id));
    }

    @Override
    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        ValidationUtils.requirePositiveId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }
        OrganizerProfile existing = findEntityById(id);

        String name = ValidationUtils.requireTrimmedLength(
                request.getName(), "name", ValidationUtils.MIN_NAME_LENGTH, ValidationUtils.MAX_NAME_LENGTH
        );
        String email = ValidationUtils.requireValidEmail(request.getEmail());
        String mission = ValidationUtils.requireTrimmedLength(
                request.getMission(), "mission",
                ValidationUtils.MIN_DESCRIPTION_LENGTH, ValidationUtils.MAX_DESCRIPTION_LENGTH
        );
        List<String> causes = ValidationUtils.normalizeTags(request.getCauses(), "causes");

        ensureEmailAvailable(email, existing.getId());

        existing.setName(name);
        existing.setEmail(email);
        existing.setMission(mission);
        existing.getCauses().clear();
        existing.getCauses().addAll(causes);

        return toResponse(saveHandlingConflict(existing, email));
    }

    @Override
    @Transactional
    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        ValidationUtils.requirePositiveId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }
        OrganizerProfile existing = findEntityById(id);

        String newName = null;
        if (request.isNamePresent()) {
            newName = ValidationUtils.requireTrimmedLength(
                    request.getName(), "name", ValidationUtils.MIN_NAME_LENGTH, ValidationUtils.MAX_NAME_LENGTH
            );
        }
        String newEmail = null;
        if (request.isEmailPresent()) {
            newEmail = ValidationUtils.requireValidEmail(request.getEmail());
            ensureEmailAvailable(newEmail, existing.getId());
        }
        String newMission = null;
        if (request.isMissionPresent()) {
            newMission = ValidationUtils.requireTrimmedLength(
                    request.getMission(), "mission",
                    ValidationUtils.MIN_DESCRIPTION_LENGTH, ValidationUtils.MAX_DESCRIPTION_LENGTH
            );
        }
        List<String> newCauses = null;
        if (request.isCausesPresent()) {
            newCauses = ValidationUtils.normalizeTags(request.getCauses(), "causes");
        }

        if (newName != null) {
            existing.setName(newName);
        }
        String emailForError = existing.getEmail();
        if (newEmail != null) {
            existing.setEmail(newEmail);
            emailForError = newEmail;
        }
        if (newMission != null) {
            existing.setMission(newMission);
        }
        if (newCauses != null) {
            existing.getCauses().clear();
            existing.getCauses().addAll(newCauses);
        }

        return toResponse(saveHandlingConflict(existing, emailForError));
    }

    @Override
    @Transactional(readOnly = true)
    public OrganizerProfilePageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = ValidationUtils.requireTrimmedLength(
                tag, "tag", ValidationUtils.MIN_TAG_LENGTH, ValidationUtils.MAX_TAG_LENGTH
        );
        Pageable pageable = ValidationUtils.buildPageable(page, size);
        return toPageResponse(organizerProfileRepository.findDistinctByTag(normalizedTag, pageable));
    }

    private OrganizerProfile findEntityById(Long id) {
        return organizerProfileRepository.findById(id)
                .orElseThrow(() -> new OrganizerProfileNotFoundException(
                        "OrganizerProfile not found with id: " + id
                ));
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        organizerProfileRepository.findByEmailIgnoreCase(email).ifPresent(found -> {
            if (currentId == null || !found.getId().equals(currentId)) {
                throw new DuplicateOrganizerProfileEmailException(
                        "Contact email is already in use: " + email
                );
            }
        });
    }

    private OrganizerProfile saveHandlingConflict(OrganizerProfile profile, String email) {
        try {
            return organizerProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateOrganizerProfileEmailException(
                    "Contact email is already in use: " + email
            );
        }
    }

    private OrganizerProfileResponse toResponse(OrganizerProfile profile) {
        return new OrganizerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getMission(),
                new ArrayList<>(profile.getCauses())
        );
    }

    private OrganizerProfilePageResponse toPageResponse(Page<OrganizerProfile> pageResult) {
        List<OrganizerProfileResponse> content = pageResult.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean noMatches = pageResult.getTotalElements() == 0;
        return new OrganizerProfilePageResponse(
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
