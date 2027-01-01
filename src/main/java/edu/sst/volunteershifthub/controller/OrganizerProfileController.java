package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePageResponse;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.service.OrganizerProfileService;
import edu.sst.volunteershifthub.validation.TrimmedSize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profiles")
@Validated
public class OrganizerProfileController {

    private final OrganizerProfileService organizerProfileService;

    public OrganizerProfileController(OrganizerProfileService organizerProfileService) {
        this.organizerProfileService = organizerProfileService;
    }

    @PostMapping
    public ResponseEntity<OrganizerProfileResponse> create(
            @Valid @RequestBody OrganizerProfileCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(organizerProfileService.create(request));
    }

    @GetMapping
    public ResponseEntity<OrganizerProfilePageResponse> findAll(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "must be greater than or equal to 0") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "must be at least 1")
            @Max(value = 100, message = "must be at most 100") int size
    ) {
        return ResponseEntity.ok(organizerProfileService.findAll(page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> findById(
            @PathVariable @Positive(message = "must be a positive integer") Long id
    ) {
        return ResponseEntity.ok(organizerProfileService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> replace(
            @PathVariable @Positive(message = "must be a positive integer") Long id,
            @Valid @RequestBody OrganizerProfileReplaceRequest request
    ) {
        return ResponseEntity.ok(organizerProfileService.replace(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> patch(
            @PathVariable @Positive(message = "must be a positive integer") Long id,
            @Valid @RequestBody OrganizerProfilePatchRequest request
    ) {
        return ResponseEntity.ok(organizerProfileService.patch(id, request));
    }

    @GetMapping("/search")
    public ResponseEntity<OrganizerProfilePageResponse> searchByTag(
            @RequestParam
            @NotBlank(message = "must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "must be between 1 and 40 characters after trimming")
            String tag,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "must be greater than or equal to 0") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "must be at least 1")
            @Max(value = 100, message = "must be at most 100") int size
    ) {
        return ResponseEntity.ok(organizerProfileService.searchByTag(tag, page, size));
    }
}
