package edu.sst.volunteershifthub.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import edu.sst.volunteershifthub.validation.TrimmedSize;
import edu.sst.volunteershifthub.validation.ValidVolunteerShiftPatch;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

@ValidVolunteerShiftPatch
public class VolunteerShiftPatchRequest {

    @TrimmedSize(min = 2, max = 100, message = "must be between 2 and 100 characters after trimming")
    private String title;

    @TrimmedSize(min = 5, max = 1000, message = "must be between 5 and 1000 characters after trimming")
    private String description;

    @Size(max = 10, message = "must contain between 0 and 10 tags")
    private List<
            @NotNull(message = "must not contain null tags")
            @NotBlank(message = "must not contain blank tags")
            @TrimmedSize(min = 1, max = 40, message = "each tag must be between 1 and 40 characters after trimming")
            String> causeTags;

    @Positive(message = "must be a positive integer")
    private Long ownerId;

    private boolean titlePresent;
    private boolean descriptionPresent;
    private boolean causeTagsPresent;
    private boolean ownerIdPresent;

    @JsonCreator
    public VolunteerShiftPatchRequest() {}

    public VolunteerShiftPatchRequest(String title, String description, List<String> causeTags, Long ownerId) {
        this.title = title;
        this.titlePresent = title != null;
        this.description = description;
        this.descriptionPresent = description != null;
        this.causeTags = causeTags;
        this.causeTagsPresent = causeTags != null;
        this.ownerId = ownerId;
        this.ownerIdPresent = ownerId != null;
    }

    public String getTitle() {
        return title;
    }

    @JsonSetter(nulls = Nulls.SET)
    public void setTitle(String title) {
        this.title = title;
        this.titlePresent = true;
    }

    public String getDescription() {
        return description;
    }

    @JsonSetter(nulls = Nulls.SET)
    public void setDescription(String description) {
        this.description = description;
        this.descriptionPresent = true;
    }

    public List<String> getCauseTags() {
        return causeTags;
    }

    @JsonSetter(nulls = Nulls.SET)
    public void setCauseTags(List<String> causeTags) {
        this.causeTags = causeTags;
        this.causeTagsPresent = true;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    @JsonSetter(nulls = Nulls.SET)
    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdPresent = true;
    }

    @JsonIgnore
    public boolean isTitlePresent() {
        return titlePresent;
    }

    @JsonIgnore
    public boolean isDescriptionPresent() {
        return descriptionPresent;
    }

    @JsonIgnore
    public boolean isCauseTagsPresent() {
        return causeTagsPresent;
    }

    @JsonIgnore
    public boolean isOwnerIdPresent() {
        return ownerIdPresent;
    }
}
