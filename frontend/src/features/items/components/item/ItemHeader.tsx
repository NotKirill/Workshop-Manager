import {
    Avatar,
    Badge,
    Box,
    Button,
    Card,
    Center,
    Flex,
    Heading,
    HStack,
    IconButton,
    Image,
    Menu,
    Portal,
    Text,
} from "@chakra-ui/react";
import {FiArchive, FiEdit2, FiExternalLink, FiMoreHorizontal, FiRefreshCw, FiTrash2} from "react-icons/fi";
import {useRefreshItem} from "@/features/items/mutations.ts";
import {formatBytes, formatRelative, modspaceLabels} from "@/lib/format.ts";
import {itemUrl} from "@/features/items/modspaceReferences.ts";
import {MEDIA_PURPOSES} from "@/features/items/components/item/mediaPurposes.ts";
import {notifySuccess} from "@/lib/notify.ts";
import {usePermissions} from "@/features/auth/queries.ts";
import type {ItemDetail} from "@/features/items/types.ts";

interface ItemHeaderProps {
    item: ItemDetail;
    onEdit: () => void;
    onRemove: () => void;
}

export const ItemHeader = ({item, onEdit, onRemove}: ItemHeaderProps) => {
    const can = usePermissions();
    const refresh = useRefreshItem(item.id);
    const isLocal = item.modspace === "LOCAL";
    const sourceUrl = itemUrl(item.modspace, item.original_id);
    const backupCount = item.content.summary.revisions.length;
    const mayRefresh = !isLocal && can("ITEMS_REGISTER");
    const mayRemove = can("ITEMS_WRITE");
    const preview = item.media.find(media => media.purpose === MEDIA_PURPOSES.PREVIEW && !media.hidden
        && !media.shadowed && media.type === "FILE");

    return (
        <Card.Root overflow="hidden">
            <Flex direction={{base: "column", md: "row"}}>
                <Box w={{base: "full", md: "320px"}} h={{base: "180px", md: "auto"}} minH={{md: "200px"}}
                     flexShrink={0} bg="bg.muted">
                    {preview?.url ? (
                        <Image src={preview.url} alt="" w="full" h="full" objectFit="cover"/>
                    ) : (
                        <Center h="full" color="fg.subtle"><FiArchive size={64}/></Center>
                    )}
                </Box>
                <Card.Body gap="3">
                    <HStack gap="2" wrap="wrap">
                        <Badge variant="subtle">{item.game.name}</Badge>
                        <Badge variant="outline">{modspaceLabels[item.modspace]}</Badge>
                        {item.kind === "COLLECTION" && <Badge variant="outline">Collection</Badge>}
                        {item.source_status === "UNAVAILABLE" && (
                            <Badge colorPalette="red">Removed from {modspaceLabels[item.modspace]}</Badge>
                        )}
                        {item.source_status === "HIDDEN" && (
                            <Badge colorPalette="orange" title="Not publicly listed; works by link">
                                Hidden on {modspaceLabels[item.modspace]}
                            </Badge>
                        )}
                        {backupCount > 0 && <Badge colorPalette="green">{backupCount} backup(s)</Badge>}
                    </HStack>
                    <HStack align="start" gap="2">
                        <Heading size="2xl" flex="1">{item.title ?? `#${item.original_id}`}</Heading>
                    </HStack>
                    {item.title_overridden && item.original?.title && (
                        <Text textStyle="hint">Original title: {item.original.title}</Text>
                    )}
                    {item.author && (
                        <HStack gap="2">
                            <Avatar.Root size="xs">
                                <Avatar.Fallback name={item.author.name}/>
                            </Avatar.Root>
                            <Text fontSize="sm">{item.author.name}</Text>
                        </HStack>
                    )}
                    <HStack gap="4" fontSize="sm" color="fg.muted" wrap="wrap">
                        {item.source_time_updated && <Text>Updated {formatRelative(item.source_time_updated)}</Text>}
                        {item.file_size !== null && <Text>{formatBytes(item.file_size)}</Text>}
                        <Text>Added {formatRelative(item.personal.time_registered)}</Text>
                        {!isLocal && <Text>Synced {formatRelative(item.time_synced)}</Text>}
                    </HStack>
                    <HStack gap="2" wrap="wrap" mt="auto">
                        {can("ITEMS_WRITE") && (
                            <Button size="sm" colorPalette="brand" onClick={onEdit}>
                                <FiEdit2/> Edit
                            </Button>
                        )}
                        {sourceUrl && (
                            <Button size="sm" variant="outline" asChild>
                                <a href={sourceUrl} target="_blank" rel="noopener noreferrer">
                                    <FiExternalLink/> Open in {modspaceLabels[item.modspace]}
                                </a>
                            </Button>
                        )}
                        {(mayRefresh || mayRemove) && (
                            <Menu.Root positioning={{placement: "bottom-end"}}>
                                <Menu.Trigger asChild>
                                    <IconButton aria-label="More actions" size="sm" variant="ghost"
                                                loading={refresh.isPending}>
                                        <FiMoreHorizontal/>
                                    </IconButton>
                                </Menu.Trigger>
                                <Portal>
                                    <Menu.Positioner>
                                        <Menu.Content>
                                            {mayRefresh && (
                                                <Menu.Item value="refresh" disabled={refresh.isPending}
                                                           onClick={() => refresh.mutate(undefined, {
                                                               onSuccess: () => notifySuccess("Metadata refreshed"),
                                                           })}>
                                                    <FiRefreshCw/> Refresh metadata
                                                </Menu.Item>
                                            )}
                                            {mayRemove && (
                                                <Menu.Item value="remove" color="fg.error"
                                                           _hover={{bg: "bg.error", color: "fg.error"}}
                                                           onClick={onRemove}>
                                                    <FiTrash2/> Remove from library
                                                </Menu.Item>
                                            )}
                                        </Menu.Content>
                                    </Menu.Positioner>
                                </Portal>
                            </Menu.Root>
                        )}
                    </HStack>
                </Card.Body>
            </Flex>
        </Card.Root>
    );
};

export default ItemHeader;
