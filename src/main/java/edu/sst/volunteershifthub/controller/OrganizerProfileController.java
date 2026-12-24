package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.service.OrganizerProfileService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/profiles")
public class OrganizerProfileController {

    private final OrganizerProfileService organizerProfileService;

    public OrganizerProfileController(OrganizerProfileService organizerProfileService) {
        this.organizerProfileService = organizerProfileService;
    }

    @PostMapping
    public ResponseEntity<OrganizerProfileResponse> create(@RequestBody OrganizerProfileCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(organizerProfileService.create(request));
    }

    @GetMapping
    public ResponseEntity<List<OrganizerProfileResponse>> findAll() {
        return ResponseEntity.ok(organizerProfileService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(organizerProfileService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> replace(
            @PathVariable Long id,
            @RequestBody OrganizerProfileReplaceRequest request
    ) {
        return ResponseEntity.ok(organizerProfileService.replace(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> patch(
            @PathVariable Long id,
            @RequestBody OrganizerProfilePatchRequest request
    ) {
        return ResponseEntity.ok(organizerProfileService.patch(id, request));
    }

    @GetMapping("/search")
    public ResponseEntity<List<OrganizerProfileResponse>> searchByTag(@RequestParam String tag) {
        return ResponseEntity.ok(organizerProfileService.searchByTag(tag));
    }
}
