package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** PATCH body. Omitted fields stay unchanged; an explicit null is rejected. */
@NoExplicitNulls
public class EquipmentItemPatchRequest implements PatchBody {

    @Size(min = 2, max = 100)
    private String assetName;

    @Size(min = 5, max = 1000)
    private String description;

    @Size(max = 10)
    private List<@NotNull @NotBlank @Size(max = 40) String> categories;

    @Positive
    private Long ownerId;

    private final Set<String> explicitNulls = new LinkedHashSet<>();

    public String getAssetName() {
        return assetName;
    }

    public void setAssetName(String assetName) {
        remember("assetName", assetName);
        this.assetName = Text.strip(assetName);
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        remember("description", description);
        this.description = Text.strip(description);
    }

    public List<String> getCategories() {
        return categories;
    }

    public void setCategories(List<String> categories) {
        remember("categories", categories);
        this.categories = Text.strip(categories);
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        remember("ownerId", ownerId);
        this.ownerId = ownerId;
    }

    @Override
    public Set<String> explicitNulls() {
        return explicitNulls;
    }

    private void remember(String field, Object value) {
        if (value == null) {
            explicitNulls.add(field);
        }
    }
}
