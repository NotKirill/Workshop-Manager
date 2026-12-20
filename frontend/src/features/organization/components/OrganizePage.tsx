import {
    Badge,
    Box,
    Button,
    Card,
    Container,
    EmptyState,
    Grid,
    Heading,
    HStack,
    IconButton,
    Image,
    Input,
    Popover,
    Portal,
    SimpleGrid,
    Stack,
    Text,
    VStack,
} from "@chakra-ui/react";
import {useState} from "react";
import {Link as RouterLink} from "react-router";
import {FiCheck, FiEdit2, FiSearch, FiTag, FiTrash2, FiX} from "react-icons/fi";
import {useAllTags} from "@/features/organization/queries.ts";
import {useCreateOrganizer, useDeleteOrganizer, useRenameOrganizer, useSetTagColor} from "@/features/organization/mutations.ts";
import {UNKNOWN_GAME_ID, useGames} from "@/features/games/queries.ts";
import {ConfirmDialog} from "@/features/shared/ConfirmDialog.tsx";
import {usePermissions} from "@/features/auth/queries.ts";
import type {Organizer, OrganizerKind} from "@/features/organization/types.ts";
import type {Game} from "@/features/games/types.ts";
import {quoteSearchValue} from "@/lib/search.ts";
import {TAG_COLORS, tagPalette} from "@/lib/tagColors.ts";
import {TagBadge} from "@/features/organization/components/TagBadge.tsx";

const TagColorPicker = ({tag}: { tag: Organizer }) => {
    const setColor = useSetTagColor(tag.id);
    return (
        <Popover.Root positioning={{placement: "bottom-end"}} lazyMount unmountOnExit>
            <Popover.Trigger asChild>
                <IconButton aria-label={`Colour of ${tag.name}`} size="xs" variant="ghost">
                    <Box w="3" h="3" borderRadius="full" colorPalette={tagPalette(tag.color)} bg="colorPalette.solid"/>
                </IconButton>
            </Popover.Trigger>
            <Portal>
                <Popover.Positioner>
                    <Popover.Content w="auto">
                        <Popover.Body p="2">
                            <SimpleGrid columns={5} gap="1">
                                {TAG_COLORS.map(color => (
                                    <IconButton key={color} aria-label={color.toLowerCase()} size="xs"
                                                variant={tag.color === color ? "outline" : "ghost"}
                                                disabled={setColor.isPending}
                                                onClick={() => setColor.mutate(color)}>
                                        <Box w="4" h="4" borderRadius="full" colorPalette={tagPalette(color)}
                                             bg="colorPalette.solid"/>
                                    </IconButton>
                                ))}
                            </SimpleGrid>
                        </Popover.Body>
                    </Popover.Content>
                </Popover.Positioner>
            </Portal>
        </Popover.Root>
    );
};

const OrganizerRow = ({kind, organizer}: { kind: OrganizerKind; organizer: Organizer }) => {
    const [editing, setEditing] = useState(false);
    const [name, setName] = useState(organizer.name);
    const [confirm, setConfirm] = useState(false);
    const canWrite = usePermissions()("ITEMS_WRITE");
    const rename = useRenameOrganizer(kind, organizer.id);
    const remove = useDeleteOrganizer(kind, organizer.id);
    const searchTag = kind === "tags" ? "tag" : "group";
    const canSave = name.trim() !== "" && name.trim() !== organizer.name;
    const startEditing = () => {
        setName(organizer.name);
        setEditing(true);
    };
    const save = () => rename.mutate(name.trim(), {onSuccess: () => setEditing(false)});
    return (
        <HStack justify="space-between" py="1">
            {editing ? (
                <HStack flex="1">
                    <Input size="sm" value={name} autoFocus onChange={event => setName(event.target.value)}
                           onKeyDown={event => {
                               if (event.key === "Enter" && canSave) save();
                               if (event.key === "Escape") setEditing(false);
                           }}/>
                    <IconButton aria-label="Save" size="xs" disabled={!canSave} loading={rename.isPending}
                                onClick={save}>
                        <FiCheck/>
                    </IconButton>
                    <IconButton aria-label="Cancel" size="xs" variant="ghost" onClick={() => setEditing(false)}>
                        <FiX/>
                    </IconButton>
                </HStack>
            ) : (
                <HStack gap="2">
                    {kind === "tags" ? <TagBadge name={organizer.name} tagColor={organizer.color}/>
                        : <Text>{organizer.name}</Text>}
                    <Badge size="sm" variant="subtle">{organizer.item_count}</Badge>
                </HStack>
            )}
            {!editing && (
                <HStack gap="0">
                    <IconButton asChild aria-label="Show items" size="xs" variant="ghost">
                        <RouterLink to={`/library?q=${encodeURIComponent(`${searchTag}:${quoteSearchValue(organizer.name)}`)}`}>
                            <FiSearch/>
                        </RouterLink>
                    </IconButton>
                    {canWrite && (
                        <>
                            {kind === "tags" && <TagColorPicker tag={organizer}/>}
                            <IconButton aria-label="Rename" size="xs" variant="ghost" onClick={startEditing}>
                                <FiEdit2/>
                            </IconButton>
                            <IconButton aria-label="Delete" size="xs" variant="ghost" colorPalette="red"
                                        onClick={() => setConfirm(true)}>
                                <FiTrash2/>
                            </IconButton>
                        </>
                    )}
                </HStack>
            )}
            <ConfirmDialog open={confirm} onOpenChange={setConfirm} destructive title={`Delete "${organizer.name}"?`}
                           confirmLabel="Delete" loading={remove.isPending} onConfirm={() => remove.mutate(undefined, {onSuccess: () => setConfirm(false)})}>
                Items stay in your library; only this {kind === "tags" ? "tag" : "group"} is removed from them.
            </ConfirmDialog>
        </HStack>
    );
};

const OrganizerList = ({kind, game, data}: { kind: OrganizerKind; game: Game; data: Organizer[] | undefined }) => {
    const [newName, setNewName] = useState("");
    const canWrite = usePermissions()("ITEMS_WRITE");
    const create = useCreateOrganizer(kind);
    const submit = () => create.mutate({name: newName.trim(), gameId: game.id}, {onSuccess: () => setNewName("")});
    return (
        <Stack gap="1">
            {data?.length === 0 && <Text textStyle="hint">None yet.</Text>}
            {data?.map(organizer => <OrganizerRow key={organizer.id} kind={kind} organizer={organizer}/>)}
            {canWrite && <HStack mt="2">
                <Input size="sm" placeholder={kind === "tags" ? "New tag" : "New group"} value={newName}
                       onChange={event => setNewName(event.target.value)}
                       onKeyDown={event => {
                           if (event.key === "Enter" && newName.trim()) submit();
                       }}/>
                <Button size="sm" disabled={!newName.trim()} loading={create.isPending}
                        onClick={submit}>Add</Button>
            </HStack>}
        </Stack>
    );
};

export const OrganizePage = () => {
    const {data: games} = useGames();
    const {data: tags} = useAllTags();
    const tagsByGame = new Map<number, Organizer[]>();
    tags?.forEach(tag => tagsByGame.set(tag.game_id, [...(tagsByGame.get(tag.game_id) ?? []), tag]));
    const relevant = (games ?? []).filter(game => game.item_count > 0 && game.id !== UNKNOWN_GAME_ID);
    return (
        <Container maxW="7xl" py="6">
            <Stack gap="6">
                <Box>
                    <Heading size="xl">Tags</Heading>
                    <Text color="fg.muted">
                        Tags are personal and belong to one game. Groups are managed in the library's folder panel.
                    </Text>
                </Box>
                {relevant.length === 0 && (
                    <EmptyState.Root>
                        <EmptyState.Content>
                            <EmptyState.Indicator><FiTag/></EmptyState.Indicator>
                            <VStack textAlign="center">
                                <EmptyState.Title>No games yet</EmptyState.Title>
                                <EmptyState.Description>Add items to your library first.</EmptyState.Description>
                            </VStack>
                        </EmptyState.Content>
                    </EmptyState.Root>
                )}
                <Grid templateColumns={{base: "1fr", lg: "repeat(2, 1fr)"}} gap="4">
                    {relevant.map(game => (
                        <Card.Root key={game.id} overflow="hidden">
                            {game.cover_url && <Image src={game.cover_url} alt="" h="100px" objectFit="cover"/>}
                            <Card.Body gap="4">
                                <HStack justify="space-between">
                                    <HStack>
                                        <Heading size="md">{game.name}</Heading>
                                        {game.name_pending && <Badge variant="subtle">fetching name…</Badge>}
                                    </HStack>
                                    <Button asChild size="xs" variant="outline">
                                        <RouterLink to={`/library?game=${game.id}`}>{game.item_count} item(s)</RouterLink>
                                    </Button>
                                </HStack>
                                <OrganizerList kind="tags" game={game} data={tags && (tagsByGame.get(game.id) ?? [])}/>
                            </Card.Body>
                        </Card.Root>
                    ))}
                </Grid>
            </Stack>
        </Container>
    );
};

export default OrganizePage;
