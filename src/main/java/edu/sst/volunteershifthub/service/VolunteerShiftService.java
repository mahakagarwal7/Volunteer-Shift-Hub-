package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPageResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;

public interface VolunteerShiftService {

    VolunteerShiftResponse create(VolunteerShiftCreateRequest request);

    VolunteerShiftPageResponse findAll(int page, int size);

    VolunteerShiftResponse findById(Long id);

    VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request);

    VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request);

    VolunteerShiftPageResponse searchByTag(String tag, int page, int size);

    VolunteerShiftPageResponse findByOwnerId(Long ownerId, int page, int size);
}
