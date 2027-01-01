package edu.sst.volunteershifthub.dto;

import edu.sst.volunteershifthub.validation.TrimmedEmail;
import edu.sst.volunteershifthub.validation.TrimmedSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class OrganizerProfileReplaceRequest {

    @NotBlank(message = "must not be blank")
    @TrimmedSize(min = 2, max = 100, message = "must be between 2 and 100 characters after trimming")
    private String name;

    @NotBlank(message = "must not be blank")
    @TrimmedEmail(max = 254, message = "must be a valid email address of at most 254 characters")
    private String email;

    @NotBlank(message = "must not be blank")
    @TrimmedSize(min = 5, max = 1000, message = "must be between 5 and 1000 characters after trimming")
    private String mission;

    @NotNull(message = "must not be null")
    @Size(max = 10, message = "must contain between 0 and 10 tags")
    private List<
            @NotNull(message = "must not contain null tags")
            @NotBlank(message = "must not contain blank tags")
            @TrimmedSize(min = 1, max = 40, message = "each tag must be between 1 and 40 characters after trimming")
            String> causes;

    public OrganizerProfileReplaceRequest() {}

    public OrganizerProfileReplaceRequest(String name, String email, String mission, List<String> causes) {
        this.name = name;
        this.email = email;
        this.mission = mission;
        this.causes = causes;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMission() {
        return mission;
    }

    public void setMission(String mission) {
        this.mission = mission;
    }

    public List<String> getCauses() {
        return causes;
    }

    public void setCauses(List<String> causes) {
        this.causes = causes;
    }
}
