package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPageResponse;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.EquipmentItemNotFoundException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EquipmentItemService {

    private final EquipmentItemRepository repository;
    private final LendingDeskProfileRepository profileRepository;

    public EquipmentItemService(EquipmentItemRepository repository,
                                LendingDeskProfileRepository profileRepository) {
        this.repository = repository;
        this.profileRepository = profileRepository;
    }

    public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
        LendingDeskProfile owner = getOwner(request.ownerId());

        EquipmentItem item = new EquipmentItem();
        item.setAssetName(request.assetName().trim());
        item.setDescription(request.description().trim());
        item.setCategories(trimAll(request.categories()));
        item.setOwner(owner);
        return toResponse(repository.save(item));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse findAll(int page, int size) {
        return toPageResponse(ServiceChecks.fetchPage(page, size, repository::findAll));
    }

    @Transactional(readOnly = true)
    public EquipmentItemResponse findById(Long id) {
        return toResponse(getItem(id));
    }

    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem item = getItem(id);
        LendingDeskProfile owner = getOwner(request.ownerId());

        item.setAssetName(request.assetName().trim());
        item.setDescription(request.description().trim());
        item.setCategories(trimAll(request.categories()));
        item.setOwner(owner);
        return toResponse(repository.save(item));
    }

    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem item = getItem(id);

        if (request.getOwnerId() != null) {
            item.setOwner(getOwner(request.getOwnerId()));
        }
        if (request.getAssetName() != null) {
            item.setAssetName(request.getAssetName().trim());
        }
        if (request.getDescription() != null) {
            item.setDescription(request.getDescription().trim());
        }
        if (request.getCategories() != null) {
            item.setCategories(trimAll(request.getCategories()));
        }
        return toResponse(repository.save(item));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse searchByTag(String tag, int page, int size) {
        String wanted = ServiceChecks.requireTag(tag);
        return toPageResponse(ServiceChecks.fetchPage(page, size,
                pageable -> repository.findDistinctByTag(wanted, pageable)));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse findByOwnerId(Long ownerId, int page, int size) {
        getOwner(ownerId);
        return toPageResponse(ServiceChecks.fetchPage(page, size,
                pageable -> repository.findByOwner_Id(ownerId, pageable)));
    }

    private EquipmentItem getItem(Long id) {
        ServiceChecks.requirePositive(id);
        return repository.findById(id).orElseThrow(() -> new EquipmentItemNotFoundException(id));
    }

    private LendingDeskProfile getOwner(Long ownerId) {
        ServiceChecks.requirePositive(ownerId);
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException(ownerId));
    }

    private static Set<String> trimAll(List<String> values) {
        return values.stream().map(String::trim).collect(Collectors.toSet());
    }

    private EquipmentItemResponse toResponse(EquipmentItem item) {
        return new EquipmentItemResponse(
                item.getId(),
                item.getAssetName(),
                item.getDescription(),
                new TreeSet<>(item.getCategories()),
                item.getOwner().getId());
    }

    private EquipmentItemPageResponse toPageResponse(Page<EquipmentItem> result) {
        boolean empty = result.getTotalElements() == 0;
        return new EquipmentItemPageResponse(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                empty || result.getNumber() == 0,
                empty || result.getNumber() >= result.getTotalPages() - 1);
    }
}
