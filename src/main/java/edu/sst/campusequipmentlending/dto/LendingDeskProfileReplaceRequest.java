package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** PUT body: the full editable state, so every field is required. */
public record LendingDeskProfileReplaceRequest(
        @NotBlank @Size(max = 100) String deskName,
        @NotBlank @Email @Size(max = 254) String contactEmail,
        @NotBlank @Size(max = 1000) String equipmentSummary,
        @NotEmpty Set<@NotBlank @Size(max = 50) String> categories) {
}
