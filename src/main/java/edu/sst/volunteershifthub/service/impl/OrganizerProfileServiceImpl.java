package edu.sst.volunteershifthub.service.impl;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.exception.BadRequestException;
import edu.sst.volunteershifthub.exception.DuplicateResourceException;
import edu.sst.volunteershifthub.exception.ResourceNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.service.OrganizerProfileService;
import org.springframework.dao.DataIntegrityViolationException;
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
            throw new BadRequestException("Request body must not be null");
        }
        String name = ValidationUtils.requireNonBlank(request.getName(), "name", 255);
        String email = ValidationUtils.requireValidEmail(request.getEmail());
        String mission = ValidationUtils.requireNonBlank(request.getMission(), "mission", 1000);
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
    public List<OrganizerProfileResponse> findAll() {
        return organizerProfileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OrganizerProfileResponse findById(Long id) {
        return toResponse(findEntityById(id));
    }

    @Override
    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body must not be null");
        }
        OrganizerProfile existing = findEntityById(id);

        String name = ValidationUtils.requireNonBlank(request.getName(), "name", 255);
        String email = ValidationUtils.requireValidEmail(request.getEmail());
        String mission = ValidationUtils.requireNonBlank(request.getMission(), "mission", 1000);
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
        if (request == null) {
            throw new BadRequestException("Request body must not be null");
        }
        OrganizerProfile existing = findEntityById(id);

        if (request.getName() != null) {
            existing.setName(ValidationUtils.requireNonBlank(request.getName(), "name", 255));
        }
        String emailForError = existing.getEmail();
        if (request.getEmail() != null) {
            String email = ValidationUtils.requireValidEmail(request.getEmail());
            ensureEmailAvailable(email, existing.getId());
            existing.setEmail(email);
            emailForError = email;
        }
        if (request.getMission() != null) {
            existing.setMission(ValidationUtils.requireNonBlank(request.getMission(), "mission", 1000));
        }
        if (request.getCauses() != null) {
            List<String> causes = ValidationUtils.normalizeTags(request.getCauses(), "causes");
            existing.getCauses().clear();
            existing.getCauses().addAll(causes);
        }

        return toResponse(saveHandlingConflict(existing, emailForError));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> searchByTag(String tag) {
        String normalizedTag = ValidationUtils.requireNonBlank(tag, "tag", 255);
        return organizerProfileRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    private OrganizerProfile findEntityById(Long id) {
        return organizerProfileRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("OrganizerProfile not found with id: " + id));
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        organizerProfileRepository.findByEmailIgnoreCase(email).ifPresent(found -> {
            if (currentId == null || !found.getId().equals(currentId)) {
                throw new DuplicateResourceException("Contact email is already in use: " + email);
            }
        });
    }

    private OrganizerProfile saveHandlingConflict(OrganizerProfile profile, String email) {
        try {
            return organizerProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateResourceException("Contact email is already in use: " + email);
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
}
