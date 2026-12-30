package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.DuplicateLendingDeskProfileEmailException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    public LendingDeskProfilePageResponse findAll(int page, int size) {
        return toPageResponse(ServiceChecks.fetchPage(page, size, repository::findAll));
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

        if (request.getContactEmail() != null) {
            String email = normalizeEmail(request.getContactEmail());
            requireEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.getDeskName() != null) {
            profile.setDeskName(request.getDeskName().trim());
        }
        if (request.getEquipmentSummary() != null) {
            profile.setEquipmentSummary(request.getEquipmentSummary().trim());
        }
        if (request.getCategories() != null) {
            profile.setCategories(trimAll(request.getCategories()));
        }
        return save(profile);
    }

    @Transactional(readOnly = true)
    public LendingDeskProfilePageResponse searchByTag(String tag, int page, int size) {
        String wanted = ServiceChecks.requireTag(tag);
        return toPageResponse(ServiceChecks.fetchPage(page, size,
                pageable -> repository.findDistinctByTag(wanted, pageable)));
    }

    private LendingDeskProfile getProfile(Long id) {
        ServiceChecks.requirePositive(id);
        return repository.findById(id).orElseThrow(() -> new LendingDeskProfileNotFoundException(id));
    }

    private void requireEmailAvailable(String email, Long currentId) {
        repository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateLendingDeskProfileEmailException();
                });
    }

    /** Flushes immediately so that two simultaneous requests for one email still get a 409. */
    private LendingDeskProfileResponse save(LendingDeskProfile profile) {
        try {
            return toResponse(repository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateLendingDeskProfileEmailException();
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static Set<String> trimAll(List<String> values) {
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

    private LendingDeskProfilePageResponse toPageResponse(Page<LendingDeskProfile> result) {
        boolean empty = result.getTotalElements() == 0;
        return new LendingDeskProfilePageResponse(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                empty || result.getNumber() == 0,
                empty || result.getNumber() >= result.getTotalPages() - 1);
    }
}
