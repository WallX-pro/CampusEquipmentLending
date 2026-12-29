package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** PATCH body: a field that is omitted or null is left unchanged. */
public record LendingDeskProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 100) String deskName,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Email @Size(max = 254) String contactEmail,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 1000) String equipmentSummary,
        @Size(min = 1) Set<@NotBlank @Size(max = 50) String> categories) {
}
