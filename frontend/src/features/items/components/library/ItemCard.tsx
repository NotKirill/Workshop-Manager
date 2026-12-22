import {Badge, Box, Card, Checkbox, Flex, HStack, Image, LinkBox, LinkOverlay, Text, Wrap} from "@chakra-ui/react";
import {memo} from "react";
import {Link as RouterLink} from "react-router";
import {useDraggable} from "@dnd-kit/core";
import {FiArchive, FiEdit2, FiHardDrive, FiLoader} from "react-icons/fi";
import {toPlainText} from "@/lib/markup.ts";
import {descriptionFormat} from "@/features/items/modspaceReferences.ts";
import {formatDate, formatShortDate} from "@/lib/format.ts";
import {RatingStars} from "@/features/shared/RatingStars.tsx";
import {TagBadge} from "@/features/organization/components/TagBadge.tsx";
import type {ItemSummary} from "@/features/items/types.ts";
import {ItemMenu} from "@/features/items/components/library/ItemMenu.tsx";
import {handleSelectionClick, itemDragListeners, preventShiftTextSelection} from "@/features/items/components/library/libraryEvents.ts";

interface ItemCardProps {
    item: ItemSummary;
    selected: boolean;
    selectionActive: boolean;
    onToggle: (id: number, range: boolean) => void;
}

const ItemCardContent = memo(function ItemCardContent({item, selected, selectionActive, onToggle}: {
    item: ItemSummary;
    selected: boolean;
    selectionActive: boolean;
    onToggle: (id: number, range: boolean) => void;
}) {
    const snippet = toPlainText(item.description_snippet, descriptionFormat(item.modspace));
    const title = item.title ?? `#${item.original_id}`;
    return (
        <>
        <Box position="relative" h="150px" bg="bg.muted">
            {item.preview_url ? (
                <Image src={item.preview_url} alt="" w="full" h="full" objectFit="cover" loading="lazy"
                       draggable={false}/>
            ) : (
                <Flex h="full" align="center" justify="center" color="fg.subtle">
                    <FiArchive size={40}/>
                </Flex>
            )}
            <Box data-no-select position="absolute" top="2" left="2" bg="bg.panel" borderRadius="sm" p="1"
                 zIndex="1" opacity={selectionActive ? 1 : 0}
                 _groupHover={{opacity: 1}} _focusWithin={{opacity: 1}}
                 // Touch screens have no hover to show it on
                 css={{"@media (hover: none)": {opacity: 1}}}
                 onClick={event => {
                     event.preventDefault();
                     onToggle(item.id, event.shiftKey);
                 }}>
                <Checkbox.Root checked={selected} colorPalette="brand" aria-label={`Select ${title}`}>
                    <Checkbox.HiddenInput/>
                    <Checkbox.Control/>
                </Checkbox.Root>
            </Box>
            <HStack position="absolute" top="2" right="2" gap="1">
                {item.source_status === "UNAVAILABLE" && <Badge colorPalette="red">Removed</Badge>}
                {item.source_status === "HIDDEN" && (
                    <Badge colorPalette="orange" title="Not publicly listed in its source; works by link">Hidden</Badge>
                )}
                {item.backup?.active_job && (
                    <Badge colorPalette="blue"><FiLoader/> {item.backup.active_job === "BACKUP" ? "Backing up" : "Deleting"}</Badge>
                )}
                {(item.backup?.revision_count ?? 0) > 0 && (
                    <Badge colorPalette="green" title="Backups stored"><FiHardDrive/> {item.backup?.revision_count}</Badge>
                )}
            </HStack>
        </Box>
        <Card.Body gap="1.5" p="3">
            <HStack gap="1" align="start">
                <Text fontWeight="semibold" lineClamp={2} flex="1">
                    <LinkOverlay asChild _focusVisible={{outline: "none"}}>
                        <RouterLink to={`/items/${item.id}`} draggable={false}>{title}</RouterLink>
                    </LinkOverlay>
                </Text>
                {item.title_overridden && item.modspace !== "LOCAL" && (
                    <Box color="fg.muted" pt="1" title="Title edited by you"><FiEdit2 size={12}/></Box>
                )}
                <Box data-no-select position="relative" zIndex="1" mt="-1" me="-1"><ItemMenu item={item}/></Box>
            </HStack>
            <HStack gap="1" wrap="wrap">
                <Badge variant="subtle">{item.game.name}</Badge>
                {item.modspace === "LOCAL" && <Badge variant="outline">Local</Badge>}
                {item.kind === "COLLECTION" && <Badge variant="outline">Collection</Badge>}
            </HStack>
            {snippet && <Text textStyle="hint" lineClamp={2}>{snippet}</Text>}
            <Flex justify="space-between" align="center" mt="auto" pt="1">
                <RatingStars value={item.rating} size={12}/>
                <Text fontSize="xs" color="fg.subtle" title={item.source_time_updated
                    ? `Original updated ${formatDate(item.source_time_updated)}` : undefined}>
                    {item.source_time_updated ? formatShortDate(item.source_time_updated) : ""}
                </Text>
            </Flex>
            {item.tags.length > 0 && (
                <Wrap gap="1">
                    {item.tags.map(tag => <TagBadge key={tag.id} size="sm" name={tag.name} tagColor={tag.color}/>)}
                </Wrap>
            )}
        </Card.Body>
        </>
    );
});

export const ItemCard = memo(function ItemCard({item, selected, selectionActive, onToggle}: ItemCardProps) {
    const {setNodeRef, listeners, isDragging} = useDraggable({id: `item-${item.id}`, data: {item}});
    return (
        <LinkBox asChild>
            <Card.Root
                ref={setNodeRef}
                {...itemDragListeners(listeners)}
                className="group"
                overflow="hidden"
                cursor="pointer"
                opacity={isDragging ? 0.5 : undefined}
                borderColor={selected ? "brand.solid" : undefined}
                outline={selected ? "1px solid" : undefined}
                outlineColor="brand.solid"
                transition="box-shadow 0.15s"
                _hover={{shadow: "md"}}
                css={{"&:has(a:focus-visible)": {outline: "2px solid", outlineColor: "brand.focusRing"}}}
                onClickCapture={event => handleSelectionClick(event, item.id, selectionActive, onToggle)}
                onMouseDownCapture={preventShiftTextSelection}
            >
                <ItemCardContent item={item} selected={selected} selectionActive={selectionActive} onToggle={onToggle}/>
            </Card.Root>
        </LinkBox>
    );
});

export default ItemCard;
