package notkirill.workshopmanager.item.organization.web;

import notkirill.workshopmanager.item.organization.group.GroupService;
import notkirill.workshopmanager.item.organization.group.UserGroup;
import notkirill.workshopmanager.item.organization.tag.TagService;
import notkirill.workshopmanager.item.organization.tag.UserTag;
import notkirill.workshopmanager.item.web.dto.NamedRef;
import notkirill.workshopmanager.item.web.dto.TagRef;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

@Component
public class CollectionMapper {
    private static final Comparator<NamedRef> BY_NAME = Comparator.comparing(
            NamedRef::name,
            String.CASE_INSENSITIVE_ORDER
    );

    public CollectionResponse toResponse(TagService.CountedTag counted) {
        return toResponse(counted.tag(), counted.itemCount());
    }

    public CollectionResponse toResponse(UserTag tag, long itemCount) {
        return new CollectionResponse(tag.getId(), tag.getDisplayName(), tag.getGameId(), itemCount, tag.getColor());
    }

    public CollectionResponse toResponse(GroupService.CountedGroup counted) {
        return toResponse(counted.group(), counted.itemCount());
    }

    public CollectionResponse toResponse(UserGroup group, long itemCount) {
        return new CollectionResponse(group.getId(), group.getName(), group.getGameId(), itemCount, null);
    }

    public List<TagRef> tagRefs(Collection<UserTag> tags) {
        return tags.stream()
                .sorted(Comparator.comparing(UserTag::getDisplayName, String.CASE_INSENSITIVE_ORDER))
                .map(tag -> new TagRef(tag.getId(), tag.getDisplayName(), tag.getColor()))
                .toList();
    }

    public List<NamedRef> groupRefs(Collection<UserGroup> groups) {
        return groups.stream().map(group -> new NamedRef(group.getId(), group.getName())).sorted(BY_NAME).toList();
    }
}
