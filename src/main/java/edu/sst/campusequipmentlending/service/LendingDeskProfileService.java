package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class LendingDeskProfileService {

    private final LendingDeskProfileRepository repository;

    public LendingDeskProfileService(LendingDeskProfileRepository repository) {
        this.repository = repository;
    }

    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        String email = normalizeEmail(request.contactEmail());
        requireEmailAvailable(email, null);

        LendingDeskProfile profile = new LendingDeskProfile();
        profile.setDeskName(request.deskName().trim());
        profile.setEmail(email);
        profile.setEquipmentSummary(request.equipmentSummary().trim());
        profile.setCategories(trimAll(request.categories()));
        return save(profile);
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public LendingDeskProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile profile = getProfile(id);
        String email = normalizeEmail(request.contactEmail());
        requireEmailAvailable(email, id);

        profile.setDeskName(request.deskName().trim());
        profile.setEmail(email);
        profile.setEquipmentSummary(request.equipmentSummary().trim());
        profile.setCategories(trimAll(request.categories()));
        return save(profile);
    }

    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = getProfile(id);

        if (request.contactEmail() != null) {
            String email = normalizeEmail(request.contactEmail());
            requireEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.deskName() != null) {
            profile.setDeskName(request.deskName().trim());
        }
        if (request.equipmentSummary() != null) {
            profile.setEquipmentSummary(request.equipmentSummary().trim());
        }
        if (request.categories() != null) {
            profile.setCategories(trimAll(request.categories()));
        }
        return save(profile);
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> searchByTag(String tag) {
        if (tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return repository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    private LendingDeskProfile getProfile(Long id) {
        return repository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
    }

    private void requireEmailAvailable(String email, Long currentId) {
        repository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw emailConflict();
                });
    }

    /** Flushes immediately so that two simultaneous requests for one email still get a 409. */
    private LendingDeskProfileResponse save(LendingDeskProfile profile) {
        try {
            return toResponse(repository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException ex) {
            throw emailConflict();
        }
    }

    private static ResponseStatusException emailConflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already in use");
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static Set<String> trimAll(Set<String> values) {
        return values.stream().map(String::trim).collect(Collectors.toSet());
    }

    private LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
        return new LendingDeskProfileResponse(
                profile.getId(),
                profile.getDeskName(),
                profile.getEmail(),
                profile.getEquipmentSummary(),
                new TreeSet<>(profile.getCategories()));
    }
}
