package edu.sst.volunteershifthub.dto;

import edu.sst.volunteershifthub.validation.TrimmedSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public class VolunteerShiftReplaceRequest {

    @NotBlank(message = "must not be blank")
    @TrimmedSize(min = 2, max = 100, message = "must be between 2 and 100 characters after trimming")
    private String title;

    @NotBlank(message = "must not be blank")
    @TrimmedSize(min = 5, max = 1000, message = "must be between 5 and 1000 characters after trimming")
    private String description;

    @NotNull(message = "must not be null")
    @Size(max = 10, message = "must contain between 0 and 10 tags")
    private List<
            @NotNull(message = "must not contain null tags")
            @NotBlank(message = "must not contain blank tags")
            @TrimmedSize(min = 1, max = 40, message = "each tag must be between 1 and 40 characters after trimming")
            String> causeTags;

    @NotNull(message = "must not be null")
    @Positive(message = "must be a positive integer")
    private Long ownerId;

    public VolunteerShiftReplaceRequest() {}

    public VolunteerShiftReplaceRequest(String title, String description, List<String> causeTags, Long ownerId) {
        this.title = title;
        this.description = description;
        this.causeTags = causeTags;
        this.ownerId = ownerId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getCauseTags() {
        return causeTags;
    }

    public void setCauseTags(List<String> causeTags) {
        this.causeTags = causeTags;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
