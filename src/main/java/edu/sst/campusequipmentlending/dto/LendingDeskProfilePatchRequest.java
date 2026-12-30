package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * PATCH body. A class rather than a record: a setter runs only when its property
 * is in the JSON, which tells an omitted field apart from an explicit null.
 */
@NoExplicitNulls
public class LendingDeskProfilePatchRequest implements PatchBody {

    @Size(min = 2, max = 100)
    private String deskName;

    @Email
    @Size(min = 1, max = 254)
    private String contactEmail;

    @Size(min = 5, max = 1000)
    private String equipmentSummary;

    @Size(max = 10)
    private List<@NotNull @NotBlank @Size(max = 40) String> categories;

    private final Set<String> explicitNulls = new LinkedHashSet<>();

    public String getDeskName() {
        return deskName;
    }

    public void setDeskName(String deskName) {
        remember("deskName", deskName);
        this.deskName = Text.strip(deskName);
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        remember("contactEmail", contactEmail);
        this.contactEmail = Text.strip(contactEmail);
    }

    public String getEquipmentSummary() {
        return equipmentSummary;
    }

    public void setEquipmentSummary(String equipmentSummary) {
        remember("equipmentSummary", equipmentSummary);
        this.equipmentSummary = Text.strip(equipmentSummary);
    }

    public List<String> getCategories() {
        return categories;
    }

    public void setCategories(List<String> categories) {
        remember("categories", categories);
        this.categories = Text.strip(categories);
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
