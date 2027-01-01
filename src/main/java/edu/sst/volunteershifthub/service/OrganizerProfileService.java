package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePageResponse;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;

public interface OrganizerProfileService {

    OrganizerProfileResponse create(OrganizerProfileCreateRequest request);

    OrganizerProfilePageResponse findAll(int page, int size);

    OrganizerProfileResponse findById(Long id);

    OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request);

    OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request);

    OrganizerProfilePageResponse searchByTag(String tag, int page, int size);
}
