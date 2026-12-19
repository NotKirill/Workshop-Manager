import {Badge, Box, Button, Center, CloseButton, Container, Drawer, Flex, Grid, HStack, Portal, Spinner, Stack, Text} from "@chakra-ui/react";
import {useEffect, useMemo, useState} from "react";
import {DndContext, DragOverlay} from "@dnd-kit/core";
import {useItemSearch} from "@/features/items/queries.ts";
import {ItemCard} from "@/features/items/components/library/ItemCard.tsx";
import {AddItemsDialog} from "@/features/items/components/library/AddItemsDialog.tsx";
import {BulkActionsBar} from "@/features/items/components/library/BulkActionsBar.tsx";
import {UNKNOWN_GAME_ID, useGames} from "@/features/games/queries.ts";
import {useAllGroups} from "@/features/organization/queries.ts";
import type {Organizer} from "@/features/organization/types.ts";
import {getErrorMessage} from "@/lib/errors.ts";
import {usePermissions} from "@/features/auth/queries.ts";
import {ErrorAlert} from "@/features/shared/ErrorAlert.tsx";
import {
    addToSearch,
    allItemsScope,
    buildQuery,
    type LibraryScope,
    sameScope,
} from "@/features/items/components/library/libraryQuery.ts";
import {LibraryPanel} from "@/features/items/components/library/LibraryPanel.tsx";
import {LibraryToolbar} from "@/features/items/components/library/LibraryToolbar.tsx";
import {ItemList} from "@/features/items/components/library/ItemList.tsx";
import {UnknownGameNotice} from "@/features/items/components/library/UnknownGameNotice.tsx";
import {LibraryEmptyState} from "@/features/items/components/library/LibraryEmptyState.tsx";
import {type LibraryView, readView, saveView} from "@/features/items/components/library/viewMode.ts";
import {useLibrarySelection} from "@/features/items/components/library/useLibrarySelection.ts";
import {useLibraryParams} from "@/features/items/components/library/useLibraryParams.ts";
import {DRAG_OVERLAY_MODIFIERS, useGroupDrop} from "@/features/items/components/library/useGroupDrop.ts";

const PANEL_SCROLL = {
    scrollbarWidth: "thin",
    scrollbarColor: "transparent transparent",
    "&:hover": {scrollbarColor: "var(--chakra-colors-border-emphasized) transparent"},
};

export const LibraryPage = () => {
    const {text, sort, scope, submitText, changeSort, changeScope} = useLibraryParams();
    const [view, setView] = useState<LibraryView>(readView);
    const [selectMode, setSelectMode] = useState(false);
    const [panelOpen, setPanelOpen] = useState(false);
    const [addOpen, setAddOpen] = useState(false);
    const can = usePermissions();
    const canAdd = can("ITEMS_REGISTER") || can("ITEMS_WRITE");

    const {data: games} = useGames();
    const groups = useAllGroups();
    const group: Organizer | null = scope.groupId === null ? null
        : groups.data?.find(candidate => candidate.id === scope.groupId) ?? null;
    const groupPending = scope.groupId !== null && groups.isPending;

    const query = buildQuery(text, scope, group?.name ?? null, sort);
    const items = useItemSearch(query, !groupPending);
    const allItems = useMemo(() => items.data?.pages.flatMap(page => page.items) ?? [], [items.data]);
    const total = items.data?.pages[0]?.total_elements ?? 0;
    const selection = useLibrarySelection(allItems, query);
    const selectionActive = selection.count > 0;
    const {drag, dndProps} = useGroupDrop(selection);

    const openScope = (next: LibraryScope) => {
        changeScope(next);
        setPanelOpen(false);
    };
    const changeView = (next: LibraryView) => {
        setView(next);
        saveView(next);
    };

    const {selectLoaded, clear: clearSelection} = selection;
    useEffect(() => {
        const onKey = (event: KeyboardEvent) => {
            const target = event.target;
            if (target instanceof Element
                && target.closest("input, textarea, select, [contenteditable], [role=dialog], [role=menu]")) return;
            if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "a") {
                event.preventDefault();
                selectLoaded();
            } else if (event.key === "Escape") {
                clearSelection();
                setSelectMode(false);
            }
        };
        window.addEventListener("keydown", onKey);
        return () => window.removeEventListener("keydown", onKey);
    }, [selectLoaded, clearSelection]);

    const selectionGames = new Set(selection.loadedItems.map(item => item.game.id));
    const knownGame = scope.gameId !== null && scope.gameId !== UNKNOWN_GAME_ID ? scope.gameId
        : selection.loadedItems.length === selection.count && selectionGames.size === 1 ? [...selectionGames][0]
            : null;
    const scoped = !sameScope(scope, allItemsScope);
    const searchText = text.trim();
    const scopeLabel = scope.gameId === null ? "All items"
        : scope.gameId === UNKNOWN_GAME_ID ? "Unknown game"
            : [games?.find(game => game.id === scope.gameId)?.name ?? "…",
                group?.name ?? (scope.ungrouped ? "No group" : null)].filter(Boolean).join(" › ");

    const panel = (
        <LibraryPanel scope={scope} onScope={openScope} dragGameIds={drag ? drag.gameIds : undefined}
                      onTag={filter => submitText(addToSearch(text, filter))}/>
    );

    return (
        <DndContext {...dndProps}>
            <Container maxW="8xl" py="6">
                <Flex gap="6" align="start">
                    <Box w="240px" flexShrink={0} hideBelow="md" position="sticky"
                         top="calc({sizes.header} + {spacing.6})" maxH="calc(100vh - {sizes.header} - {spacing.12})"
                         overflowY="auto" overscrollBehavior="contain" bg="bg.panel" borderWidth="1px"
                         borderRadius="lg" p="2" css={PANEL_SCROLL}>
                        {panel}
                    </Box>

                    <Box flex="1" minW="0">
                        <Stack gap="4">
                            <LibraryToolbar text={text} onSubmitText={submitText} sort={sort} onSort={changeSort}
                                            view={view} onView={changeView} selectMode={selectMode}
                                            onToggleSelectMode={() => {
                                                setSelectMode(value => !value);
                                                selection.clear();
                                            }}
                                            canAdd={canAdd} onAdd={() => setAddOpen(true)}
                                            onOpenFolders={() => setPanelOpen(true)}/>

                            {scope.gameId === UNKNOWN_GAME_ID && <UnknownGameNotice/>}

                            <HStack justify="space-between" color="fg.muted" fontSize="sm" gap="4"
                                    hideFrom={scoped || searchText ? undefined : "md"}>
                                <HStack gap="2" minW="0">
                                    <Text fontWeight="semibold" color="fg" truncate>{scopeLabel}</Text>
                                    {items.isSuccess && <Badge variant="subtle">{total}</Badge>}
                                </HStack>
                                {searchText && <Text truncate maxW="60%" title={searchText}>Search: {searchText}</Text>}
                            </HStack>

                            {items.isError && (
                                <ErrorAlert title="Search failed" description={getErrorMessage(items.error)}/>
                            )}

                            {(items.isLoading || groupPending) && <Center py="20"><Spinner size="lg"/></Center>}

                            {items.isSuccess && allItems.length === 0 && (
                                <LibraryEmptyState hasQuery={!!query} canAdd={canAdd} onAdd={() => setAddOpen(true)}/>
                            )}

                            {allItems.length > 0 && (view === "cards" ? (
                                <Grid templateColumns="repeat(auto-fill, minmax(230px, 1fr))" gap="4">
                                    {allItems.map(item => (
                                        <ItemCard key={item.id} item={item} selected={selection.isSelected(item.id)}
                                                  showCheckbox={selectMode || selectionActive}
                                                  selectionActive={selectMode || selectionActive}
                                                  onToggle={selection.toggle}/>
                                    ))}
                                </Grid>
                            ) : (
                                <ItemList items={allItems} isSelected={selection.isSelected}
                                          selectionActive={selectionActive}
                                          allLoadedSelected={selection.count >= allItems.length
                                              && allItems.every(item => selection.isSelected(item.id))}
                                          onToggle={selection.toggle}
                                          onToggleAllLoaded={() => selectionActive ? selection.clear() : selection.selectLoaded()}
                                          sort={sort} onSort={changeSort}/>
                            ))}

                            {items.hasNextPage && (
                                <Center>
                                    <Button variant="outline" loading={items.isFetchingNextPage}
                                            onClick={() => void items.fetchNextPage()}>
                                        Load more
                                    </Button>
                                </Center>
                            )}
                        </Stack>
                    </Box>
                </Flex>

                {selectionActive && (
                    <BulkActionsBar selection={selection} loadedCount={allItems.length} total={total}
                                    gameId={knownGame} group={group ? {id: group.id, name: group.name} : null}/>
                )}

                <AddItemsDialog open={addOpen} onOpenChange={setAddOpen}/>

                <Drawer.Root open={panelOpen} onOpenChange={details => setPanelOpen(details.open)} placement="start">
                    <Portal>
                        <Drawer.Backdrop/>
                        <Drawer.Positioner>
                            <Drawer.Content>
                                <Drawer.Header>
                                    <Drawer.Title>Folders</Drawer.Title>
                                </Drawer.Header>
                                <Drawer.Body>{panel}</Drawer.Body>
                                <Drawer.CloseTrigger asChild>
                                    <CloseButton size="sm"/>
                                </Drawer.CloseTrigger>
                            </Drawer.Content>
                        </Drawer.Positioner>
                    </Portal>
                </Drawer.Root>
            </Container>
            <DragOverlay dropAnimation={null} modifiers={DRAG_OVERLAY_MODIFIERS}>
                {drag && (
                    <Badge colorPalette="brand" variant="solid" size="lg" shadow="lg" pointerEvents="none">
                        {drag.ids.length} item{drag.ids.length === 1 ? "" : "s"}
                    </Badge>
                )}
            </DragOverlay>
        </DndContext>
    );
};

export default LibraryPage;
