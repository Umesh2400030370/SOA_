package com.emergency.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class UpdateStatusRequest {

    @JsonProperty("active")
    private Boolean active;

    public UpdateStatusRequest() {
    }

    public UpdateStatusRequest(Boolean active) {
        this.active = active;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    @JsonProperty("isActive")
    public Boolean getIsActive() {
        return active;
    }

    public void setIsActive(Boolean active) {
        this.active = active;
    }
}
