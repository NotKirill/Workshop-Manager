package notkirill.workshopmanager.modspace;

import java.util.*;
import java.util.function.Function;

public interface ModspaceAdapter {
    ModspaceType type();

    boolean isValidOriginalId(String originalId);

    <R> List<R> sync(Collection<String> originalIds, Function<SourceItem, R> store);

    List<String> getDependencies(String originalId);

    default Map<String, List<String>> getDependencies(Collection<String> originalIds) {
        Map<String, List<String>> result = new HashMap<>();
        originalIds.forEach(originalId -> result.put(originalId, getDependencies(originalId)));
        return result;
    }

    void deleteModspaceData(String originalId);

    default boolean supportsAuthorNames() {
        return false;
    }

    default Map<String, String> fetchAuthorNames(Collection<String> originalIds) {
        return Map.of();
    }

    default Optional<ModspaceDetails> details(String originalId) {
        return Optional.empty();
    }

    default boolean supportsGameNames() {
        return false;
    }

    default Optional<String> fetchGameName(String externalId) {
        return Optional.empty();
    }
}
