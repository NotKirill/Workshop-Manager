import {Box, Button, Collapsible, HStack, IconButton, Input, Menu, Portal, Separator, Stack, Text, Wrap} from "@chakra-ui/react";
import {useDroppable} from "@dnd-kit/core";
import {type ReactNode, useRef, useState} from "react";
import {FiChevronDown, FiChevronRight, FiFolder, FiGrid, FiHelpCircle, FiInbox, FiMoreHorizontal, FiPlus} from "react-icons/fi";
import {useAllGroups, useCollections} from "@/features/collections/queries.ts";
import {useCreateCollection, useDeleteCollection, useRenameCollection} from "@/features/collections/mutations.ts";
import type {Collection} from "@/features/collections/types.ts";
import {UNKNOWN_GAME_ID, useGames} from "@/features/games/queries.ts";
import type {Game} from "@/features/games/types.ts";
import {usePermissions} from "@/features/auth/queries.ts";
import {ConfirmDialog} from "@/features/shared/ConfirmDialog.tsx";
import {TagBadge} from "@/features/collections/components/TagBadge.tsx";
import {type LibraryScope, allItemsScope, sameScope} from "@/features/items/components/library/libraryQuery.ts";
import {quoteSearchValue} from "@/lib/search.ts";

const EXPANDED_KEY = "library.expandedGames";

const readExpanded = (): number[] => {
    try {
        const parsed: unknown = JSON.parse(localStorage.getItem(EXPANDED_KEY) ?? "[]");
        return Array.isArray(parsed) ? parsed.filter(value => typeof value === "number") : [];
    } catch {
        return [];
    }
};

const saveExpanded = (ids: number[]) => {
    try {
        localStorage.setItem(EXPANDED_KEY, JSON.stringify(ids));
    } catch {
        // no-op
    }
};

const FolderRow = ({icon, label, count, active, onClick, indent = 0, dropRef, dropActive, dimmed, end}: {
    icon: ReactNode;
    label: ReactNode;
    count?: number;
    active: boolean;
    onClick: () => void;
    indent?: number;
    dropRef?: (element: HTMLElement | null) => void;
    dropActive?: boolean;
    dimmed?: boolean;
    end?: ReactNode;
}) => (
    <HStack ref={dropRef} className="group" gap="2" ps={2 + indent * 4} pe="1" py="1" borderRadius="md" cursor="pointer"
            bg={dropActive ? "brand.muted" : active ? "brand.subtle" : undefined}
            outline={dropActive ? "2px dashed" : undefined} outlineColor="brand.solid"
            color={active ? "brand.fg" : undefined} fontWeight={active ? "semibold" : undefined}
            _hover={{bg: dropActive ? "brand.muted" : active ? "brand.subtle" : "bg.muted"}}
            onClick={onClick} role="button" aria-current={active ? "true" : undefined}
            opacity={dimmed ? 0.4 : undefined}>
        <Box color={active ? "brand.fg" : "fg.muted"} flexShrink={0}>{icon}</Box>
        <Text flex="1" truncate fontSize="sm">{label}</Text>
        {count !== undefined && <Text fontSize="xs" color="fg.muted">{count}</Text>}
        {end}
    </HStack>
);

const GroupRow = ({group, active, onOpen, onDeleted, dragGameIds}: {
    group: Collection;
    active: boolean;
    onOpen: () => void;
    onDeleted: () => void;
    dragGameIds: Set<number> | null | undefined;
}) => {
    const canWrite = usePermissions()("ITEMS_WRITE");
    const [editing, setEditing] = useState(false);
    const [name, setName] = useState(group.name);
    const [confirm, setConfirm] = useState(false);
    const rename = useRenameCollection("groups", group.id);
    const remove = useDeleteCollection("groups", group.id);
    const accepts = dragGameIds == null || dragGameIds.has(group.game_id);
    const {setNodeRef, isOver} = useDroppable({
        id: `group-${group.id}`, data: {group}, disabled: !canWrite || !accepts,
    });
    const saving = useRef(false);
    const save = () => {
        if (saving.current) return;
        if (!name.trim() || name.trim() === group.name) {
            setEditing(false);
            return;
        }
        saving.current = true;
        rename.mutate(name.trim(), {
            onSuccess: () => setEditing(false),
            onSettled: () => {
                saving.current = false;
            },
        });
    };

    if (editing) {
        return (
            <Box ps="6" pe="1" py="0.5">
                <Input size="xs" value={name} autoFocus maxLength={100} onChange={event => setName(event.target.value)}
                       onBlur={save}
                       onKeyDown={event => {
                           if (event.key === "Enter") save();
                           if (event.key === "Escape") setEditing(false);
                       }}/>
            </Box>
        );
    }
    return (
        <>
            <FolderRow icon={<FiFolder/>} label={group.name} count={group.item_count} active={active} indent={1}
                       onClick={onOpen} dropRef={setNodeRef} dropActive={isOver && accepts}
                       dimmed={dragGameIds !== undefined && !accepts}
                       end={canWrite && (
                           <Menu.Root positioning={{placement: "bottom-end"}}>
                               <Menu.Trigger asChild>
                                   <IconButton aria-label={`Actions for ${group.name}`} size="2xs" variant="ghost"
                                               opacity={0} _groupHover={{opacity: 1}} _focusVisible={{opacity: 1}}
                                               _expanded={{opacity: 1}} onClick={event => event.stopPropagation()}>
                                       <FiMoreHorizontal/>
                                   </IconButton>
                               </Menu.Trigger>
                               <Portal>
                                   <Menu.Positioner>
                                       <Menu.Content>
                                           <Menu.Item value="rename" onClick={() => {
                                               setName(group.name);
                                               setEditing(true);
                                           }}>Rename</Menu.Item>
                                           <Menu.Item value="delete" color="fg.error" onClick={() => setConfirm(true)}>
                                               Delete
                                           </Menu.Item>
                                       </Menu.Content>
                                   </Menu.Positioner>
                               </Portal>
                           </Menu.Root>
                       )}/>
            <ConfirmDialog open={confirm} onOpenChange={setConfirm} destructive title={`Delete "${group.name}"?`}
                           confirmLabel="Delete" loading={remove.isPending}
                           onConfirm={() => remove.mutate(undefined, {
                               onSuccess: () => {
                                   setConfirm(false);
                                   onDeleted();
                               },
                           })}>
                The items stay in your library and in their other groups.
            </ConfirmDialog>
        </>
    );
};

const NewGroupInput = ({game, onDone}: { game: Game; onDone: () => void }) => {
    const [name, setName] = useState("");
    const create = useCreateCollection("groups");
    const submitting = useRef(false);
    const submit = () => {
        if (submitting.current) return;
        if (!name.trim()) {
            onDone();
            return;
        }
        submitting.current = true;
        create.mutate({name: name.trim(), gameId: game.id}, {
            onSuccess: onDone,
            onError: () => {
                submitting.current = false;
            },
        });
    };
    return (
        <Box ps="6" pe="1" py="0.5">
            <Input size="xs" placeholder="Group name" value={name} autoFocus maxLength={100}
                   disabled={create.isPending} onChange={event => setName(event.target.value)} onBlur={submit}
                   onKeyDown={event => {
                       if (event.key === "Enter") submit();
                       if (event.key === "Escape") onDone();
                   }}/>
        </Box>
    );
};

interface LibraryPanelProps {
    scope: LibraryScope;
    onScope: (scope: LibraryScope) => void;
    onTag: (filter: string) => void;
    // undefined = no drag, null = unknown (all matching selected)
    dragGameIds: Set<number> | null | undefined;
}

export const LibraryPanel = ({scope, onScope, onTag, dragGameIds}: LibraryPanelProps) => {
    const canWrite = usePermissions()("ITEMS_WRITE");
    const {data: games} = useGames();
    const {data: groups} = useAllGroups();
    const organizable = scope.gameId !== null && scope.gameId !== UNKNOWN_GAME_ID;
    const {data: tags} = useCollections("tags", scope.gameId, organizable);
    const [expanded, setExpanded] = useState<number[]>(readExpanded);
    const [creatingIn, setCreatingIn] = useState<number | null>(null);

    const gamesWithItems = games?.filter(game => game.item_count > 0 && game.id !== UNKNOWN_GAME_ID) ?? [];
    const unknownCount = games?.find(game => game.id === UNKNOWN_GAME_ID)?.item_count ?? 0;
    const total = (games ?? []).reduce((sum, game) => sum + game.item_count, 0);
    const isExpanded = (gameId: number) => expanded.includes(gameId) || scope.gameId === gameId;
    const toggleExpanded = (gameId: number) => {
        const next = isExpanded(gameId) ? expanded.filter(id => id !== gameId) : [...expanded, gameId];
        setExpanded(next);
        saveExpanded(next);
    };

    return (
        <Stack gap="0.5">
            <FolderRow icon={<FiGrid/>} label="All items" count={total} active={sameScope(scope, allItemsScope)}
                       onClick={() => onScope(allItemsScope)}/>
            {gamesWithItems.map(game => {
                const gameGroups = groups?.filter(group => group.game_id === game.id) ?? [];
                const open = isExpanded(game.id);
                return (
                    <Collapsible.Root key={game.id} open={open} lazyMount unmountOnExit>
                        <FolderRow
                            icon={
                                <Box as="span" display="inline-flex" onClick={event => {
                                    event.stopPropagation();
                                    toggleExpanded(game.id);
                                }} aria-label={open ? "Collapse" : "Expand"}>
                                    {open ? <FiChevronDown/> : <FiChevronRight/>}
                                </Box>
                            }
                            label={game.name} count={game.item_count}
                            active={sameScope(scope, {gameId: game.id, groupId: null, ungrouped: false})}
                            onClick={() => onScope({gameId: game.id, groupId: null, ungrouped: false})}/>
                        <Collapsible.Content>
                            <Stack gap="0.5" mt="0.5">
                                <FolderRow icon={<FiInbox/>} label="No group" indent={1}
                                           active={sameScope(scope, {gameId: game.id, groupId: null, ungrouped: true})}
                                           onClick={() => onScope({gameId: game.id, groupId: null, ungrouped: true})}/>
                                {gameGroups.map(group => (
                                    <GroupRow key={group.id} group={group} dragGameIds={dragGameIds}
                                              active={scope.groupId === group.id}
                                              onOpen={() => onScope({gameId: game.id, groupId: group.id, ungrouped: false})}
                                              onDeleted={() => {
                                                  if (scope.groupId === group.id) {
                                                      onScope({gameId: game.id, groupId: null, ungrouped: false});
                                                  }
                                              }}/>
                                ))}
                                {canWrite && (creatingIn === game.id ? (
                                    <NewGroupInput game={game} onDone={() => setCreatingIn(null)}/>
                                ) : (
                                    <Button size="xs" variant="ghost" justifyContent="start" ps="6" color="fg.muted"
                                            onClick={() => setCreatingIn(game.id)}>
                                        <FiPlus/> New group
                                    </Button>
                                ))}
                            </Stack>
                        </Collapsible.Content>
                    </Collapsible.Root>
                );
            })}
            {unknownCount > 0 && (
                <FolderRow icon={<FiHelpCircle/>} label="Unknown game" count={unknownCount}
                           active={scope.gameId === UNKNOWN_GAME_ID}
                           onClick={() => onScope({gameId: UNKNOWN_GAME_ID, groupId: null, ungrouped: false})}/>
            )}
            {organizable && tags && tags.length > 0 && (
                <>
                    <Separator my="3"/>
                    <Text fontSize="xs" fontWeight="semibold" color="fg.muted" px="2" mb="1">TAGS</Text>
                    <Wrap gap="1" px="2">
                        {tags.map(tag => (
                            <TagBadge key={tag.id} name={tag.name} tagColor={tag.color} cursor="pointer"
                                      title={`Search tag:${quoteSearchValue(tag.name)}`}
                                      onClick={() => onTag(`tag:${quoteSearchValue(tag.name)}`)}/>
                        ))}
                    </Wrap>
                </>
            )}
        </Stack>
    );
};

export default LibraryPanel;
