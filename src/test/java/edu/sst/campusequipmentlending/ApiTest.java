package edu.sst.campusequipmentlending;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
@Import(ApiTest.FailingController.class)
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
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(ownerId));
        mvc.perform(get("/api/listings/search").param("tag", "CAMERA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(itemId));
        mvc.perform(get("/api/listings/by-owner/" + ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].assetName").value("Camera CAM-014"))
                .andExpect(jsonPath("$.content[0].ownerId").value(ownerId));
    }

    @Test
    void listAndRetrieveReturnDtoFields() throws Exception {
        int ownerId = createProfile("media-desk@example.test");
        int itemId = createItem(ownerId);

        mvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].contactEmail").value("media-desk@example.test"));
        mvc.perform(get("/api/profiles/" + ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"))
                .andExpect(jsonPath("$.categories[0]").value("media"));
        mvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));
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
    void patchChangesOnlySuppliedFields() throws Exception {
        int ownerId = createProfile("media-desk@example.test");
        int itemId = createItem(ownerId);

        send(patch("/api/profiles/" + ownerId), """
                {"deskName":"Renamed"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Renamed"))
                .andExpect(jsonPath("$.equipmentSummary").value("Camera and audio equipment"))
                .andExpect(jsonPath("$.contactEmail").value("media-desk@example.test"))
                .andExpect(jsonPath("$.categories[0]").value("media"));
        send(patch("/api/listings/" + itemId), """
                {"description":"Updated"}""")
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
    void noMatchesGiveEmptyPagesAndPartialTagsDoNotMatch() throws Exception {
        int ownerId = createProfile("media-desk@example.test");

        mvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
        mvc.perform(get("/api/listings/by-owner/" + ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
        mvc.perform(get("/api/profiles/search").param("tag", "med"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void tagsDifferingOnlyInCaseReturnTheRecordOnce() throws Exception {
        int ownerId = createProfile("media-desk@example.test");
        send(patch("/api/profiles/" + ownerId), """
                {"categories":["media","Media"]}""").andExpect(status().isOk());

        mvc.perform(get("/api/profiles/search").param("tag", "media"))
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    @Test
    void patchRejectsExplicitNullAndChangesNothing() throws Exception {
        int ownerId = createProfile("media-desk@example.test");
        int itemId = createItem(ownerId);

        send(patch("/api/profiles/" + ownerId), """
                {"deskName":"Renamed","equipmentSummary":null}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.equipmentSummary").value("must not be null"));
        for (String field : new String[] {"assetName", "description", "categories", "ownerId"}) {
            send(patch("/api/listings/" + itemId), "{\"" + field + "\":null}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors." + field).value("must not be null"));
        }
        mvc.perform(get("/api/profiles/" + ownerId))
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"));
    }

    @Test
    void emptyPatchIsNoOpAndEmptyArrayClearsTags() throws Exception {
        int ownerId = createProfile("media-desk@example.test");

        send(patch("/api/profiles/" + ownerId), "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories.length()").value(1));
        send(patch("/api/profiles/" + ownerId), """
                {"categories":[]}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories.length()").value(0))
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"));
    }

    @Test
    void fieldRulesApplyAfterTrimming() throws Exception {
        int ownerId = createProfile("media-desk@example.test");
        String path = "/api/profiles/" + ownerId;

        send(patch(path), """
                {"deskName":" a "}""").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.deskName").exists());
        send(patch(path), """
                {"equipmentSummary":"  abcd  "}""").andExpect(status().isBadRequest());
        send(patch(path), """
                {"contactEmail":""}""").andExpect(status().isBadRequest());
        send(patch(path), """
                {"categories":["ok","  "]}""").andExpect(status().isBadRequest());
        send(patch(path), """
                {"categories":[null]}""").andExpect(status().isBadRequest());
        send(patch(path), "{\"categories\":[\"" + "x".repeat(41) + "\"]}").andExpect(status().isBadRequest());
        send(patch(path), "{\"categories\":[" + "\"a\",".repeat(10) + "\"a\"]}")
                .andExpect(status().isBadRequest());
        send(patch(path), """
                {"deskName":"  ab  "}""").andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("ab"));
    }

    @Test
    void paginationIsSortedAndReportsTotals() throws Exception {
        int ownerId = createProfile("media-desk@example.test");
        int first = createItem(ownerId);
        createItem(ownerId);
        int third = createItem(ownerId);

        for (String url : new String[] {"/api/listings", "/api/listings/search?tag=Camera",
                "/api/listings/by-owner/" + ownerId}) {
            String join = url.contains("?") ? "&" : "?";
            mvc.perform(get(url + join + "size=2"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].id").value(first))
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.totalElements").value(3))
                    .andExpect(jsonPath("$.totalPages").value(2))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(false));
            mvc.perform(get(url + join + "size=2&page=1"))
                    .andExpect(jsonPath("$.content[0].id").value(third))
                    .andExpect(jsonPath("$.last").value(true));
            mvc.perform(get(url + join + "size=2&page=9"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(0))
                    .andExpect(jsonPath("$.totalElements").value(3));
        }
        mvc.perform(get("/api/profiles?page=2147483647&size=100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/profiles/search?tag=nothing&page=3"))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void invalidIdsAndPagingAreBadRequests() throws Exception {
        for (String url : new String[] {"/api/profiles/0", "/api/listings/-1", "/api/listings/by-owner/0",
                "/api/profiles?page=-1", "/api/listings?size=0", "/api/listings?size=101",
                "/api/profiles?page=abc", "/api/profiles/search?tag=" + "x".repeat(41)}) {
            mvc.perform(get(url))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.errors").isNotEmpty());
        }
        send(put("/api/profiles/0"), profileJson("x@example.test")).andExpect(status().isBadRequest());
        send(put("/api/profiles/1"), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.deskName").exists());
        send(post("/api/listings"), itemJson(1).replace("\"ownerId\":1", "\"ownerId\":1.5"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void errorBodyHasTheRequiredShape() throws Exception {
        mvc.perform(get("/api/profiles/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/profiles/999999"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void frameworkStatusesArePreserved() throws Exception {
        mvc.perform(delete("/api/profiles/1")).andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/api/profiles").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(get("/api/unknown")).andExpect(status().isNotFound());
    }

    @Test
    void unexpectedErrorsGiveASafe500() throws Exception {
        mvc.perform(get("/test/failure"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void databaseEnforcesUniqueEmail() throws Exception {
        createProfile("media-desk@example.test");
        LendingDeskProfile copy = new LendingDeskProfile();
        copy.setDeskName("Copy");
        copy.setEmail("media-desk@example.test");
        copy.setEquipmentSummary("Duplicate");

        assertThrows(DataIntegrityViolationException.class, () -> profiles.saveAndFlush(copy));
    }

    /** Test-only endpoint that simulates an unexpected failure. */
    @RestController
    static class FailingController {

        @GetMapping("/test/failure")
        String fail() {
            throw new IllegalStateException("secret detail");
        }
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
