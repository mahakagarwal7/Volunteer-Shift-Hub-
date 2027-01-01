package edu.sst.volunteershifthub.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import edu.sst.volunteershifthub.validation.TrimmedEmail;
import edu.sst.volunteershifthub.validation.TrimmedSize;
import edu.sst.volunteershifthub.validation.ValidOrganizerProfilePatch;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

@ValidOrganizerProfilePatch
public class OrganizerProfilePatchRequest {

    @TrimmedSize(min = 2, max = 100, message = "must be between 2 and 100 characters after trimming")
    private String name;

    @TrimmedEmail(max = 254, message = "must be a valid email address of at most 254 characters")
    private String email;

    @TrimmedSize(min = 5, max = 1000, message = "must be between 5 and 1000 characters after trimming")
    private String mission;

    @Size(max = 10, message = "must contain between 0 and 10 tags")
    private List<
            @NotNull(message = "must not contain null tags")
            @NotBlank(message = "must not contain blank tags")
            @TrimmedSize(min = 1, max = 40, message = "each tag must be between 1 and 40 characters after trimming")
            String> causes;

    private boolean namePresent;
    private boolean emailPresent;
    private boolean missionPresent;
    private boolean causesPresent;

    @JsonCreator
    public OrganizerProfilePatchRequest() {}

    public OrganizerProfilePatchRequest(String name, String email, String mission, List<String> causes) {
        this.name = name;
        this.namePresent = name != null;
        this.email = email;
        this.emailPresent = email != null;
        this.mission = mission;
        this.missionPresent = mission != null;
        this.causes = causes;
        this.causesPresent = causes != null;
    }

    public String getName() {
        return name;
    }

    @JsonSetter(nulls = Nulls.SET)
    public void setName(String name) {
        this.name = name;
        this.namePresent = true;
    }

    public String getEmail() {
        return email;
    }

    @JsonSetter(nulls = Nulls.SET)
    public void setEmail(String email) {
        this.email = email;
        this.emailPresent = true;
    }

    public String getMission() {
        return mission;
    }

    @JsonSetter(nulls = Nulls.SET)
    public void setMission(String mission) {
        this.mission = mission;
        this.missionPresent = true;
    }

    public List<String> getCauses() {
        return causes;
    }

    @JsonSetter(nulls = Nulls.SET)
    public void setCauses(List<String> causes) {
        this.causes = causes;
        this.causesPresent = true;
    }

    @JsonIgnore
    public boolean isNamePresent() {
        return namePresent;
    }

    @JsonIgnore
    public boolean isEmailPresent() {
        return emailPresent;
    }

    @JsonIgnore
    public boolean isMissionPresent() {
        return missionPresent;
    }

    @JsonIgnore
    public boolean isCausesPresent() {
        return causesPresent;
    }
}
