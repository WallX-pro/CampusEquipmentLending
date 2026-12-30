package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** PUT body: the full editable state, with the same rules as create. */
public record LendingDeskProfileReplaceRequest(
        @NotBlank @Size(min = 2, max = 100) String deskName,
        @NotBlank @Email @Size(max = 254) String contactEmail,
        @NotBlank @Size(min = 5, max = 1000) String equipmentSummary,
        @NotNull @Size(max = 10) List<@NotNull @NotBlank @Size(max = 40) String> categories) {

    public LendingDeskProfileReplaceRequest {
        deskName = Text.strip(deskName);
        contactEmail = Text.strip(contactEmail);
        equipmentSummary = Text.strip(equipmentSummary);
        categories = Text.strip(categories);
    }
}
