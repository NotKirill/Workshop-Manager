package notkirill.workshopmanager.item.personal;

import notkirill.workshopmanager.exception.NotFoundException;
import notkirill.workshopmanager.modspace.ModspaceType;
import notkirill.workshopmanager.user.UserService;
import notkirill.workshopmanager.user.permission.PermissionEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PersonalItemService {
    private final ItemMetadataPersonalRepository repository;
    private final UserService userService;

    @Autowired
    public PersonalItemService(ItemMetadataPersonalRepository repository, UserService userService) {
        this.repository = repository;
        this.userService = userService;
    }

    public ItemMetadataPersonal requireOwned(long userId, long personalId) {
        return repository.findByIdAndUserId(personalId, userId)
                .orElseThrow(() -> new NotFoundException("ITEM_NOT_FOUND", "Item not found"));
    }

    public List<ItemMetadataPersonal> requireOwnedAll(long userId, Collection<Long> personalIds) {
        HashSet<Long> unique = new HashSet<>(personalIds);
        List<ItemMetadataPersonal> found = repository.findByUserIdAndIdIn(userId, unique);
        if (found.size() != unique.size()) {
            throw new NotFoundException("ITEM_NOT_FOUND", "One or more items were not found");
        }
        return found;
    }

    public void requireOwnsAll(long userId, Collection<Long> personalIds) {
        HashSet<Long> unique = new HashSet<>(personalIds);
        if (repository.countByUserIdAndIdIn(userId, unique) != unique.size()) {
            throw new NotFoundException("ITEM_NOT_FOUND", "One or more items were not found");
        }
    }

    public Optional<ItemMetadataPersonal> findOwned(long userId, long personalId) {
        return repository.findByIdAndUserId(personalId, userId);
    }

    public List<ItemMetadataPersonal> findOwnedAll(long userId, Collection<Long> personalIds) {
        return repository.findByUserIdAndIdIn(userId, personalIds);
    }

    public Optional<ItemMetadataPersonal> findOfInternal(long userId, long internalId) {
        return repository.findByInternalMetadataIdAndUserId(internalId, userId);
    }

    public List<ItemMetadataPersonal> findOfInternals(long userId, Collection<Long> internalIds) {
        return repository.findByUserIdAndInternalMetadataIdIn(userId, internalIds);
    }

    public List<ItemMetadataPersonal> findAllOfUser(long userId) {
        return repository.findByUserId(userId);
    }

    public Page<ItemMetadataPersonal> search(Specification<ItemMetadataPersonal> specification, Pageable pageable) {
        return repository.findAll(specification, pageable);
    }

    public long countAll() {
        return repository.count();
    }

    public long countExternalRegisteredSince(long userId, OffsetDateTime since) {
        return repository.countRegisteredSince(userId, since, ModspaceType.LOCAL);
    }

    public long countOfUser(long userId) {
        return repository.countByUserId(userId);
    }

    public Map<Long, Long> countPerUser() {
        return repository.countPerUser().stream()
                .collect(Collectors.toMap(UserItemCount::userId, UserItemCount::itemCount));
    }

    public boolean isReferenced(long internalId) {
        return repository.existsByInternalMetadataId(internalId);
    }

    public boolean hasAutoBackupUsers(long internalId) {
        List<Long> userIds = repository.findAutoBackupUserIds(internalId);
        return !userIds.isEmpty() && userService.anyHasPermission(userIds, PermissionEnum.CONTENT_IMPORT);
    }

    public List<Long> findKeeperIds(long internalId) {
        return repository.findKeeperIds(internalId);
    }

    public boolean hasKeepers(long internalId) {
        return repository.existsByInternalMetadataIdAndKeepBackupsTrue(internalId);
    }

    public List<Long> findKeptOf(long userId) {
        return repository.findKeptInternalIdsOf(userId);
    }

    public Map<Long, List<Long>> findKeptPerUser() {
        return repository.findByKeepBackupsTrue().stream()
                .collect(Collectors.groupingBy(
                        ItemMetadataPersonal::getUserId,
                        Collectors.mapping(
                                ItemMetadataPersonal::getInternalMetadataId,
                                Collectors.toList()
                        )
                ));
    }

    public Set<Long> findKept(Collection<Long> internalIds) {
        return internalIds.isEmpty() ? Set.of() : new HashSet<>(repository.findKeptInternalIds(internalIds));
    }

    public Map<Long, ItemUserCounts> countUsersAndKeepers(Collection<Long> internalIds) {
        if (internalIds.isEmpty()) {
            return Map.of();
        }
        return repository.countUsersAndKeepers(internalIds).stream()
                .collect(Collectors.toMap(ItemUserCounts::internalId, Function.identity()));
    }

    public int disableAutoBackup(long internalId) {
        return repository.disableAutoBackup(internalId);
    }

    public boolean isOnlyUser(long internalId) {
        return repository.countByInternalMetadataId(internalId) <= 1;
    }

    public ItemMetadataPersonal save(ItemMetadataPersonal personal) {
        return repository.save(personal);
    }

    public void saveAll(Collection<ItemMetadataPersonal> personals) {
        repository.saveAll(personals);
    }

    public void deleteAll(Collection<ItemMetadataPersonal> personals) {
        repository.deleteAll(personals);
    }

    public void trackDependencies(Collection<Long> personalIds) {
        repository.trackDependencies(personalIds);
    }

    public void requestDependencyReview(long internalId) {
        repository.requestDependencyReview(internalId);
    }
}
