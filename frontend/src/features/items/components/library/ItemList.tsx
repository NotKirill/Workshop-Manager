import {Badge, Box, Checkbox, Flex, HStack, Image, Link, Table, Text} from "@chakra-ui/react";
import {memo, type ReactNode} from "react";
import {Link as RouterLink} from "react-router";
import {useDraggable} from "@dnd-kit/core";
import {FiArchive, FiArrowDown, FiArrowUp, FiEdit2, FiLoader} from "react-icons/fi";
import {formatBytes, formatDate, formatShortDate} from "@/lib/format.ts";
import {RatingStars} from "@/features/shared/RatingStars.tsx";
import {TagBadge} from "@/features/organization/components/TagBadge.tsx";
import type {ItemSummary} from "@/features/items/types.ts";
import {ItemMenu} from "@/features/items/components/library/ItemMenu.tsx";
import {handleSelectionClick, itemDragListeners, preventShiftTextSelection} from "@/features/items/components/library/libraryEvents.ts";

const VISIBLE_TAGS = 2;

interface ItemRowProps {
    item: ItemSummary;
    selected: boolean;
    selectionActive: boolean;
    onToggle: (id: number, range: boolean) => void;
}

const ItemRowCells = memo(function ItemRowCells({item, selected, onToggle}: {
    item: ItemSummary;
    selected: boolean;
    onToggle: (id: number, range: boolean) => void;
}) {
    const title = item.title ?? `#${item.original_id}`;
    return (
        <>
        <Table.Cell w="1" data-no-select onClick={event => {
            event.preventDefault();
            onToggle(item.id, event.shiftKey);
        }}>
            <Checkbox.Root checked={selected} colorPalette="brand" aria-label={`Select ${title}`}>
                <Checkbox.HiddenInput/>
                <Checkbox.Control/>
            </Checkbox.Root>
        </Table.Cell>
        <Table.Cell w="1" py="1.5">
            <Box w="40px" h="40px" borderRadius="sm" overflow="hidden" bg="bg.muted" flexShrink={0}>
                {item.preview_url ? (
                    <Image src={item.preview_url} alt="" w="full" h="full" objectFit="cover" loading="lazy"
                           draggable={false}/>
                ) : (
                    <Flex h="full" align="center" justify="center" color="fg.subtle"><FiArchive/></Flex>
                )}
            </Box>
        </Table.Cell>
        <Table.Cell minW="200px">
            <HStack gap="1.5" wrap="wrap">
                <Link asChild fontWeight="semibold" lineClamp={2} draggable={false}>
                    <RouterLink to={`/items/${item.id}`} draggable={false}>{title}</RouterLink>
                </Link>
                {item.title_overridden && item.modspace !== "LOCAL" && (
                    <Box color="fg.muted" title="Title edited by you"><FiEdit2 size={12}/></Box>
                )}
                {item.modspace === "LOCAL" && <Badge size="sm" variant="outline">Local</Badge>}
                {item.kind === "COLLECTION" && <Badge size="sm" variant="outline">Collection</Badge>}
                {item.source_status === "UNAVAILABLE" && <Badge size="sm" colorPalette="red">Removed</Badge>}
                {item.source_status === "HIDDEN" && <Badge size="sm" colorPalette="orange">Hidden</Badge>}
            </HStack>
            <HStack hideFrom="lg" gap="2" mt="1" fontSize="xs" color="fg.muted">
                <Text>{item.game.name}</Text>
                <RatingStars value={item.rating} size={10}/>
            </HStack>
        </Table.Cell>
        <Table.Cell hideBelow="lg" color="fg.muted" fontSize="sm">{item.game.name}</Table.Cell>
        <Table.Cell hideBelow="xl">
            <HStack gap="1">
                {item.tags.slice(0, VISIBLE_TAGS).map(tag => (
                    <TagBadge key={tag.id} size="sm" name={tag.name} tagColor={tag.color}/>
                ))}
                {item.tags.length > VISIBLE_TAGS && (
                    <Text fontSize="xs" color="fg.muted" title={item.tags.slice(VISIBLE_TAGS).map(t => t.name).join(", ")}>
                        +{item.tags.length - VISIBLE_TAGS}
                    </Text>
                )}
            </HStack>
        </Table.Cell>
        <Table.Cell hideBelow="lg"><RatingStars value={item.rating} size={12}/></Table.Cell>
        <Table.Cell hideBelow="xl" fontSize="sm" color="fg.muted" whiteSpace="nowrap">
            {item.file_size ? formatBytes(item.file_size) : ""}
        </Table.Cell>
        <Table.Cell hideBelow="xl" fontSize="sm" whiteSpace="nowrap">
            {item.backup?.active_job ? (
                <Badge size="sm" colorPalette="blue"><FiLoader/> {item.backup.active_job === "BACKUP" ? "Backing up" : "Deleting"}</Badge>
            ) : (item.backup?.revision_count ?? 0) > 0 ? item.backup?.revision_count : ""}
        </Table.Cell>
        <Table.Cell hideBelow="lg" fontSize="sm" color="fg.muted" whiteSpace="nowrap"
                    title={item.source_time_updated
                        ? `Original updated ${formatDate(item.source_time_updated)}` : undefined}>
            {item.source_time_updated ? formatShortDate(item.source_time_updated) : ""}
        </Table.Cell>
        <Table.Cell hideBelow="2xl" fontSize="sm" color="fg.muted" whiteSpace="nowrap"
                    title={`Added ${formatDate(item.time_registered)}`}>
            {formatShortDate(item.time_registered)}
        </Table.Cell>
        <Table.Cell w="1" data-no-select><ItemMenu item={item}/></Table.Cell>
        </>
    );
});

const ItemRow = memo(function ItemRow({item, selected, selectionActive, onToggle}: ItemRowProps) {
    const {setNodeRef, listeners, isDragging} = useDraggable({id: `item-${item.id}`, data: {item}});
    return (
        <Table.Row ref={setNodeRef} {...itemDragListeners(listeners)} data-selected={selected ? "" : undefined}
                   opacity={isDragging ? 0.5 : undefined} bg={selected ? "brand.subtle" : undefined}
                   _hover={{bg: selected ? "brand.subtle" : "bg.muted"}}
                   onClickCapture={event => handleSelectionClick(event, item.id, selectionActive, onToggle)}
                   onMouseDownCapture={preventShiftTextSelection}>
            <ItemRowCells item={item} selected={selected} onToggle={onToggle}/>
        </Table.Row>
    );
});

const SortHeader = ({label, sorts, sort, onSort, ...rest}: {
    label: ReactNode;
    sorts: [string, "up" | "down"][];
    sort: string;
    onSort: (sort: string) => void;
} & Table.ColumnHeaderProps) => {
    const index = sorts.findIndex(([value]) => value === sort);
    const next = sorts[(index + 1) % sorts.length][0];
    return (
        <Table.ColumnHeader cursor="pointer" userSelect="none" whiteSpace="nowrap" onClick={() => onSort(next)}
                            aria-sort={index >= 0 ? (sorts[index][1] === "up" ? "ascending" : "descending") : undefined}
                            {...rest}>
            <HStack gap="1" display="inline-flex">
                {label}
                {index >= 0 && (sorts[index][1] === "up" ? <FiArrowUp/> : <FiArrowDown/>)}
            </HStack>
        </Table.ColumnHeader>
    );
};

interface ItemListProps {
    items: ItemSummary[];
    isSelected: (id: number) => boolean;
    selectionActive: boolean;
    allLoadedSelected: boolean;
    onToggle: (id: number, range: boolean) => void;
    onToggleAllLoaded: () => void;
    sort: string;
    onSort: (sort: string) => void;
}

export const ItemList = ({items, isSelected, selectionActive, allLoadedSelected, onToggle, onToggleAllLoaded, sort, onSort}: ItemListProps) => (
    <Table.ScrollArea borderWidth="1px" borderRadius="lg">
        <Table.Root size="sm" interactive={false}>
            <Table.Header>
                <Table.Row bg="bg.subtle">
                    <Table.ColumnHeader w="1">
                        <Checkbox.Root checked={allLoadedSelected ? true : selectionActive ? "indeterminate" : false}
                                       colorPalette="brand" aria-label="Select loaded items"
                                       onCheckedChange={onToggleAllLoaded}>
                            <Checkbox.HiddenInput/>
                            <Checkbox.Control/>
                        </Checkbox.Root>
                    </Table.ColumnHeader>
                    <Table.ColumnHeader w="1"/>
                    <SortHeader label="Title" sorts={[["title", "up"]]} sort={sort} onSort={onSort}/>
                    <Table.ColumnHeader hideBelow="lg">Game</Table.ColumnHeader>
                    <Table.ColumnHeader hideBelow="xl">Tags</Table.ColumnHeader>
                    <SortHeader label="Rating" sorts={[["rating", "down"]]} sort={sort} onSort={onSort} hideBelow="lg"/>
                    <Table.ColumnHeader hideBelow="xl">Size</Table.ColumnHeader>
                    <Table.ColumnHeader hideBelow="xl">Backups</Table.ColumnHeader>
                    <SortHeader label="Updated" sorts={[["updated", "down"]]} sort={sort} onSort={onSort} hideBelow="lg"/>
                    <SortHeader label="Added" sorts={[["", "down"], ["registered_asc", "up"]]} sort={sort}
                                onSort={onSort} hideBelow="2xl"/>
                    <Table.ColumnHeader w="1"/>
                </Table.Row>
            </Table.Header>
            <Table.Body>
                {items.map(item => (
                    <ItemRow key={item.id} item={item} selected={isSelected(item.id)}
                             selectionActive={selectionActive} onToggle={onToggle}/>
                ))}
            </Table.Body>
        </Table.Root>
    </Table.ScrollArea>
);

export default ItemList;
