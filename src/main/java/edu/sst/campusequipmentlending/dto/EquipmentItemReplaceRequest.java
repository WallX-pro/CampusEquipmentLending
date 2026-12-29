package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** PUT body: the full editable state, so every field is required. */
public record EquipmentItemReplaceRequest(
        @NotBlank @Size(max = 100) String assetName,
        @NotBlank @Size(max = 1000) String description,
        @NotEmpty Set<@NotBlank @Size(max = 50) String> categories,
        @NotNull @Positive Long ownerId) {
}
