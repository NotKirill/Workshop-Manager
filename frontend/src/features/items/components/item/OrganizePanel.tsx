import {Badge, Box, Button, Checkbox, HStack, Input, Popover, Portal, Stack, Text, Wrap} from "@chakra-ui/react";
import {useState} from "react";
import {FiEdit2} from "react-icons/fi";
import {useRateItem, useSetItemOrganizers} from "@/features/items/mutations.ts";
import {useOrganizers} from "@/features/organization/queries.ts";
import {useCreateOrganizer} from "@/features/organization/mutations.ts";
import type {OrganizerKind} from "@/features/organization/types.ts";
import {RatingStars} from "@/features/shared/RatingStars.tsx";
import {usePermissions} from "@/features/auth/queries.ts";
import {UNKNOWN_GAME_ID} from "@/features/games/queries.ts";
import type {NamedRef} from "@/lib/apiTypes.ts";
import type {TagColor} from "@/lib/tagColors.ts";
import {TagBadge} from "@/features/organization/components/TagBadge.tsx";
import type {ItemDetail} from "@/features/items/types.ts";

const OrganizerEditor = ({item, kind, current}: {
    item: ItemDetail;
    kind: OrganizerKind;
    current: (NamedRef & { color?: TagColor })[];
}) => {
    const canWrite = usePermissions()("ITEMS_WRITE");
    const [open, setOpen] = useState(false);
    const [draft, setDraft] = useState<Set<number>>(() => new Set());
    const [newName, setNewName] = useState("");
    const label = kind === "tags" ? "tag" : "group";
    const {data: available} = useOrganizers(kind, item.game.id, open);
    const currentIds = new Set(current.map(c => c.id));
    const changed = draft.size !== currentIds.size || [...draft].some(id => !currentIds.has(id));

    const save = useSetItemOrganizers(item.id, kind);
    const create = useCreateOrganizer(kind);

    const changeOpen = (next: boolean) => {
        if (next) {
            setDraft(new Set(currentIds));
            setNewName("");
        }
        setOpen(next);
    };

    const toggle = (id: number) => setDraft(previous => {
        const next = new Set(previous);
        if (next.has(id)) next.delete(id); else next.add(id);
        return next;
    });

    const submitNew = () => create.mutate({name: newName.trim(), gameId: item.game.id}, {
        onSuccess: created => {
            setNewName("");
            setDraft(previous => new Set(previous).add(created.id));
        },
    });

    return (
        <HStack align="start" gap="2" wrap="wrap">
            {current.length === 0 && <Text textStyle="hint">No {label}s</Text>}
            {current.map(c => (
                kind === "tags"
                    ? <TagBadge key={c.id} name={c.name} tagColor={c.color}/>
                    : <Badge key={c.id} colorPalette="cyan" variant="surface">{c.name}</Badge>
            ))}
            {canWrite && <Popover.Root open={open} onOpenChange={event => changeOpen(event.open)}
                                       positioning={{placement: "bottom-start"}}>
                <Popover.Trigger asChild>
                    <Button size="2xs" variant="ghost"><FiEdit2/> Edit</Button>
                </Popover.Trigger>
                <Portal>
                    <Popover.Positioner>
                        <Popover.Content w="64">
                            <Popover.Body>
                                <Stack gap="2">
                                    <Text fontSize="xs" color="fg.muted">{label}s of {item.game.name}</Text>
                                    <Stack gap="1" maxH="48" overflowY="auto" p="1" mx="-1">
                                        {available?.length === 0 && <Text textStyle="hint">No {label}s yet</Text>}
                                        {available?.map(c => (
                                            <Checkbox.Root key={c.id} size="sm" checked={draft.has(c.id)}
                                                           onCheckedChange={() => toggle(c.id)}>
                                                <Checkbox.HiddenInput/>
                                                <Checkbox.Control/>
                                                <Checkbox.Label>{c.name}</Checkbox.Label>
                                            </Checkbox.Root>
                                        ))}
                                    </Stack>
                                    <HStack>
                                        <Input size="xs" placeholder={`New ${label}`} value={newName}
                                               onChange={event => setNewName(event.target.value)}
                                               onKeyDown={event => {
                                                   if (event.key === "Enter" && newName.trim()) submitNew();
                                               }}/>
                                        <Button size="xs" variant="outline" disabled={!newName.trim()}
                                                loading={create.isPending} onClick={submitNew}>Add</Button>
                                    </HStack>
                                    <HStack justify="flex-end" pt="1" borderTopWidth="1px">
                                        <Button size="xs" variant="ghost" onClick={() => changeOpen(false)}>
                                            Cancel
                                        </Button>
                                        <Button size="xs" colorPalette="brand" disabled={!changed}
                                                loading={save.isPending}
                                                onClick={() => save.mutate([...draft],
                                                    {onSuccess: () => setOpen(false)})}>
                                            Save
                                        </Button>
                                    </HStack>
                                </Stack>
                            </Popover.Body>
                        </Popover.Content>
                    </Popover.Positioner>
                </Portal>
            </Popover.Root>}
        </HStack>
    );
};

export const OrganizePanel = ({item}: { item: ItemDetail }) => {
    const canWrite = usePermissions()("ITEMS_WRITE");
    const rate = useRateItem(item.id);
    return (
        <Stack gap="3">
            <Box>
                <Text textStyle="sectionTitle" mb="1">Your rating</Text>
                <RatingStars value={item.rating} size={18}
                             onChange={canWrite ? score => rate.mutate(score) : undefined}/>
            </Box>
            {item.game.id === UNKNOWN_GAME_ID ? (
                <Text textStyle="hint">
                    Tags and groups belong to a game, so they become available once this item's game is known.
                </Text>
            ) : (
                <>
                    <Box>
                        <Text textStyle="sectionTitle" mb="1">Tags</Text>
                        <OrganizerEditor item={item} kind="tags" current={item.tags}/>
                    </Box>
                    <Box>
                        <Text textStyle="sectionTitle" mb="1">Groups</Text>
                        <OrganizerEditor item={item} kind="groups" current={item.groups}/>
                    </Box>
                </>
            )}
            {item.source_details && item.source_details.tags.length > 0 && (
                <Box>
                    <Text textStyle="sectionTitle" mb="1">Steam tags</Text>
                    <Wrap gap="1">
                        {item.source_details.tags.map(tag => <Badge key={tag} variant="outline">{tag}</Badge>)}
                    </Wrap>
                </Box>
            )}
        </Stack>
    );
};

export default OrganizePanel;
