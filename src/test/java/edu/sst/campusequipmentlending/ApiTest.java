package edu.sst.campusequipmentlending;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class ApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EquipmentItemRepository items;

    @Autowired
    private LendingDeskProfileRepository profiles;

    @BeforeEach
    void clearDatabase() {
        items.deleteAll();
        profiles.deleteAll();
    }

    @Test
    void sampleWalkthrough() throws Exception {
        int ownerId = createProfile("media-desk@example.test");
        int itemId = createItem(ownerId);

        mvc.perform(get("/api/profiles/search").param("tag", "MeDiA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(ownerId));
        mvc.perform(get("/api/listings/search").param("tag", "CAMERA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(itemId));
        mvc.perform(get("/api/listings/by-owner/" + ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assetName").value("Camera CAM-014"))
                .andExpect(jsonPath("$[0].ownerId").value(ownerId));
    }

    @Test
    void listAndRetrieveReturnDtoFields() throws Exception {
        int ownerId = createProfile("media-desk@example.test");
        int itemId = createItem(ownerId);

        mvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].contactEmail").value("media-desk@example.test"));
        mvc.perform(get("/api/profiles/" + ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"))
                .andExpect(jsonPath("$.categories[0]").value("media"));
        mvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/listings/" + itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").value(ownerId))
                .andExpect(jsonPath("$.owner").doesNotExist());
    }

    @Test
    void putReplacesEveryEditableField() throws Exception {
        int ownerId = createProfile("media-desk@example.test");
        int itemId = createItem(ownerId);
        int otherOwnerId = createProfile("other@example.test");

        send(put("/api/profiles/" + ownerId), """
                {"deskName":"New Desk","contactEmail":"new@example.test",
                 "equipmentSummary":"Audio","categories":["audio"]}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ownerId))
                .andExpect(jsonPath("$.categories.length()").value(1))
                .andExpect(jsonPath("$.categories[0]").value("audio"));
        send(put("/api/listings/" + itemId), """
                {"assetName":"Recorder","description":"Audio recorder",
                 "categories":["audio"],"ownerId":%d}""".formatted(otherOwnerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(itemId))
                .andExpect(jsonPath("$.ownerId").value(otherOwnerId));
    }

    @Test
    void patchChangesOnlySuppliedFieldsAndIgnoresNull() throws Exception {
        int ownerId = createProfile("media-desk@example.test");
        int itemId = createItem(ownerId);

        send(patch("/api/profiles/" + ownerId), """
                {"deskName":"Renamed","equipmentSummary":null}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Renamed"))
                .andExpect(jsonPath("$.equipmentSummary").value("Camera and audio equipment"))
                .andExpect(jsonPath("$.contactEmail").value("media-desk@example.test"))
                .andExpect(jsonPath("$.categories[0]").value("media"));
        send(patch("/api/listings/" + itemId), """
                {"description":"Updated","assetName":null}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Updated"))
                .andExpect(jsonPath("$.assetName").value("Camera CAM-014"))
                .andExpect(jsonPath("$.categories[0]").value("camera"))
                .andExpect(jsonPath("$.ownerId").value(ownerId));
    }

    @Test
    void duplicateEmailIsConflictIgnoringCase() throws Exception {
        createProfile("media-desk@example.test");
        int secondId = createProfile("second@example.test");

        send(post("/api/profiles"), profileJson("MEDIA-DESK@example.test"))
                .andExpect(status().isConflict());
        send(put("/api/profiles/" + secondId), profileJson("media-desk@example.test"))
                .andExpect(status().isConflict());
        send(patch("/api/profiles/" + secondId), """
                {"contactEmail":"Media-Desk@example.test"}""")
                .andExpect(status().isConflict());
        // Keeping your own email is not a conflict
        send(put("/api/profiles/" + secondId), profileJson("second@example.test"))
                .andExpect(status().isOk());
    }

    @Test
    void invalidInputIsBadRequest() throws Exception {
        int ownerId = createProfile("media-desk@example.test");

        send(post("/api/profiles"), "{}").andExpect(status().isBadRequest());
        send(post("/api/profiles"), profileJson("not-an-email")).andExpect(status().isBadRequest());
        send(post("/api/profiles"), "{broken").andExpect(status().isBadRequest());
        send(put("/api/profiles/" + ownerId), """
                {"deskName":"Only a name"}""").andExpect(status().isBadRequest());
        send(patch("/api/profiles/" + ownerId), """
                {"deskName":"   "}""").andExpect(status().isBadRequest());
        send(patch("/api/profiles/" + ownerId), """
                {"categories":[]}""").andExpect(status().isBadRequest());
        send(post("/api/listings"), "{}").andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/search")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/search").param("tag", " ")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void missingRecordsAndOwnersAreNotFound() throws Exception {
        mvc.perform(get("/api/profiles/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/by-owner/999999")).andExpect(status().isNotFound());
        send(post("/api/listings"), itemJson(999999)).andExpect(status().isNotFound());
        send(put("/api/profiles/999999"), profileJson("x@example.test")).andExpect(status().isNotFound());
        send(patch("/api/listings/999999"), "{}").andExpect(status().isNotFound());
    }

    @Test
    void noMatchesGiveEmptyArraysAndPartialTagsDoNotMatch() throws Exception {
        int ownerId = createProfile("media-desk@example.test");

        mvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/listings/by-owner/" + ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/profiles/search").param("tag", "med"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void tagsDifferingOnlyInCaseReturnTheRecordOnce() throws Exception {
        int ownerId = createProfile("media-desk@example.test");
        send(patch("/api/profiles/" + ownerId), """
                {"categories":["media","Media"]}""").andExpect(status().isOk());

        mvc.perform(get("/api/profiles/search").param("tag", "media"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    private org.springframework.test.web.servlet.ResultActions send(
            MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private int createProfile(String email) throws Exception {
        String body = send(post("/api/profiles"), profileJson(email))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private int createItem(int ownerId) throws Exception {
        String body = send(post("/api/listings"), itemJson(ownerId))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private static String profileJson(String email) {
        return """
                {"deskName":"Media Lab Lending Desk","contactEmail":"%s",
                 "equipmentSummary":"Camera and audio equipment","categories":["media"]}""".formatted(email);
    }

    private static String itemJson(int ownerId) {
        return """
                {"assetName":"Camera CAM-014","description":"Mirrorless camera kit with battery and bag",
                 "categories":["camera"],"ownerId":%d}""".formatted(ownerId);
    }
}
