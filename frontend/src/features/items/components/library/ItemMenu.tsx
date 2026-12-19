import {IconButton, Menu, Portal} from "@chakra-ui/react";
import {useState} from "react";
import {Link as RouterLink} from "react-router";
import {FiChevronRight, FiExternalLink, FiFolder, FiMoreVertical, FiPlus, FiTag} from "react-icons/fi";
import {useOrganizers} from "@/features/organization/queries.ts";
import type {OrganizerKind} from "@/features/organization/types.ts";
import {NewOrganizerDialog} from "@/features/organization/components/NewOrganizerDialog.tsx";
import {UNKNOWN_GAME_ID} from "@/features/games/queries.ts";
import {useSetItemOrganizers} from "@/features/items/mutations.ts";
import type {ItemSummary} from "@/features/items/types.ts";
import {usePermissions} from "@/features/auth/queries.ts";

const OrganizerSubmenu = ({item, kind, enabled, onNew}: {
    item: ItemSummary;
    kind: OrganizerKind;
    enabled: boolean;
    onNew: () => void;
}) => {
    const {data: organizers} = useOrganizers(kind, item.game.id, enabled);
    const save = useSetItemOrganizers(item.id, kind);
    const [draft, setDraft] = useState<Set<number> | null>(null);
    const current = draft ?? new Set((kind === "tags" ? item.tags : item.groups).map(c => c.id));
    const toggle = (id: number) => {
        const next = new Set(current);
        if (next.has(id)) next.delete(id); else next.add(id);
        setDraft(next);
        save.mutate([...next], {onError: () => setDraft(null)});
    };
    return (
        <Menu.Root positioning={{placement: "right-start", gutter: 2}}>
            <Menu.TriggerItem>
                {kind === "tags" ? <FiTag/> : <FiFolder/>} {kind === "tags" ? "Tags" : "Groups"}
                <FiChevronRight style={{marginLeft: "auto"}}/>
            </Menu.TriggerItem>
            <Portal>
                <Menu.Positioner>
                    <Menu.Content maxH="320px" overflowY="auto">
                        {organizers?.map(organizer => (
                            <Menu.CheckboxItem key={organizer.id} value={String(organizer.id)}
                                               checked={current.has(organizer.id)} closeOnSelect={false}
                                               onCheckedChange={() => toggle(organizer.id)}>
                                {organizer.name}
                                <Menu.ItemIndicator/>
                            </Menu.CheckboxItem>
                        ))}
                        {organizers?.length === 0 && (
                            <Menu.Item value="none" disabled>No {kind} yet</Menu.Item>
                        )}
                        <Menu.Separator/>
                        <Menu.Item value="new" onClick={onNew}>
                            <FiPlus/> New {kind === "tags" ? "tag" : "group"}…
                        </Menu.Item>
                    </Menu.Content>
                </Menu.Positioner>
            </Portal>
        </Menu.Root>
    );
};

export const ItemMenu = ({item}: { item: ItemSummary }) => {
    const [mounted, setMounted] = useState(false);
    const [open, setOpen] = useState(false);
    const [creating, setCreating] = useState<OrganizerKind | null>(null);
    const canWrite = usePermissions()("ITEMS_WRITE");
    const organizable = canWrite && item.game.id !== UNKNOWN_GAME_ID;
    if (!mounted) {
        return (
            <IconButton aria-label="Item actions" size="xs" variant="ghost" onClick={() => {
                setMounted(true);
                setOpen(true);
            }}>
                <FiMoreVertical/>
            </IconButton>
        );
    }
    return (
        <>
            <Menu.Root open={open} onOpenChange={details => setOpen(details.open)} lazyMount unmountOnExit
                       positioning={{placement: "bottom-end"}}>
                <Menu.Trigger asChild>
                    <IconButton aria-label="Item actions" size="xs" variant="ghost">
                        <FiMoreVertical/>
                    </IconButton>
                </Menu.Trigger>
                <Portal>
                    <Menu.Positioner>
                        <Menu.Content>
                            <Menu.Item value="open" asChild>
                                <RouterLink to={`/items/${item.id}`}><FiExternalLink/> Open</RouterLink>
                            </Menu.Item>
                            {organizable && (
                                <>
                                    <OrganizerSubmenu item={item} kind="groups" enabled={open}
                                                       onNew={() => setCreating("groups")}/>
                                    <OrganizerSubmenu item={item} kind="tags" enabled={open}
                                                       onNew={() => setCreating("tags")}/>
                                </>
                            )}
                        </Menu.Content>
                    </Menu.Positioner>
                </Portal>
            </Menu.Root>
            {creating && (
                <NewOrganizerDialog open onOpenChange={value => !value && setCreating(null)} kind={creating}
                                     gameId={item.game.id} gameName={item.game.name} itemIds={[item.id]}/>
            )}
        </>
    );
};

export default ItemMenu;
