import {
    Badge,
    Box,
    Button,
    Grid,
    HStack,
    IconButton,
    Image,
    Input,
    Menu,
    Portal,
    Stack,
    Text
} from "@chakra-ui/react";
import {type ReactNode, useRef, useState} from "react";
import {FiExternalLink, FiEye, FiEyeOff, FiImage, FiLink, FiMoreHorizontal, FiTrash2} from "react-icons/fi";
import {
    useAddEmbed,
    useAddMediaLink,
    useDeleteMedia,
    useSetMediaHidden,
    useUploadMedia
} from "@/features/items/mutations.ts";
import {notifySuccess} from "@/lib/notify.ts";
import {usePermissions} from "@/features/auth/queries.ts";
import {IMAGE_FILE_TYPES, MEDIA_PURPOSES} from "@/features/items/components/item/mediaPurposes.ts";
import {PreviewPicker} from "@/features/items/components/item/PreviewPicker.tsx";
import type {ItemDetail, MediaEntry} from "@/features/items/types.ts";
import {ConfirmDialog} from "@/features/shared/ConfirmDialog.tsx";
import {EmbedFrame} from "@/features/shared/EmbedFrame.tsx";

const providerName = (provider: string | null) =>
    provider === "YOUTUBE" ? "YouTube video" : provider === "SKETCHFAB" ? "Sketchfab model" : "embed";

const MediaTile = ({media, badges, actions}: { media: MediaEntry; badges: ReactNode; actions?: ReactNode }) => (
    <Box position="relative" opacity={media.hidden ? 0.5 : 1}>
        {media.type === "FILE" && media.url ? (
            <a href={media.url} target="_blank" rel="noopener noreferrer">
                <Image src={media.thumbnail_url ?? media.url} alt={media.file_name ?? ""} borderRadius="md" w="full" h="160px"
                       objectFit="cover"/>
            </a>
        ) : media.url ? (
            <EmbedFrame url={media.url} title={providerName(media.provider)}/>
        ) : null}
        <HStack position="absolute" top="2" left="2" gap="1">{badges}</HStack>
        {actions && <HStack position="absolute" top="2" right="2" gap="1">{actions}</HStack>}
    </Box>
);

const OwnerBadge = ({media}: { media: MediaEntry }) => (
    <Badge variant="solid" colorPalette={media.owned ? "blue" : "gray"}>{media.owned ? "Yours" : "Source"}</Badge>
);

const MediaGrid = ({children}: { children: ReactNode }) => (
    <Grid templateColumns="repeat(auto-fill, minmax(260px, 1fr))" gap="3">{children}</Grid>
);

const TileMenu = ({media, canSetPreview, onSetPreview, onRemoveOrHide}: {
    media: MediaEntry;
    canSetPreview: boolean;
    onSetPreview: () => void;
    onRemoveOrHide: () => void;
}) => (
    <Menu.Root positioning={{placement: "bottom-end"}}>
        <Menu.Trigger asChild>
            <IconButton aria-label="Media actions" size="xs" variant="solid"><FiMoreHorizontal/></IconButton>
        </Menu.Trigger>
        <Portal>
            <Menu.Positioner>
                <Menu.Content>
                    {canSetPreview && (
                        <Menu.Item value="preview" onClick={onSetPreview}><FiImage/> Set as preview</Menu.Item>
                    )}
                    {media.type === "FILE" && media.url && (
                        <Menu.Item value="open" asChild>
                            <a href={media.url} target="_blank" rel="noopener noreferrer">
                                <FiExternalLink/> Open full size
                            </a>
                        </Menu.Item>
                    )}
                    {media.owned ? (
                        <Menu.Item value="remove" color="fg.error" onClick={onRemoveOrHide}>
                            <FiTrash2/> Remove
                        </Menu.Item>
                    ) : (
                        <Menu.Item value="hide" onClick={onRemoveOrHide}><FiEyeOff/> Hide for me</Menu.Item>
                    )}
                </Menu.Content>
            </Menu.Positioner>
        </Portal>
    </Menu.Root>
);

export const MediaPanel = ({item}: { item: ItemDetail }) => {
    const fileInput = useRef<HTMLInputElement>(null);
    const [embedUrl, setEmbedUrl] = useState("");
    const [picking, setPicking] = useState(false);
    const [removing, setRemoving] = useState<MediaEntry | null>(null);
    const can = usePermissions();
    const canWrite = can("ITEMS_WRITE");

    const upload = useUploadMedia(item.id);
    const embed = useAddEmbed(item.id);
    const makePreview = useAddMediaLink(item.id);
    const setHidden = useSetMediaHidden(item.id);
    const remove = useDeleteMedia(item.id);

    const ownPreview = item.media.find(media => media.purpose === MEDIA_PURPOSES.PREVIEW && media.owned);
    const sourcePreview = item.media.find(media => media.purpose === MEDIA_PURPOSES.PREVIEW && !media.owned);
    const preview = ownPreview ?? (sourcePreview && !sourcePreview.hidden ? sourcePreview : undefined);
    const showcase = item.media.filter(media => media.purpose === MEDIA_PURPOSES.SHOWCASE && !media.hidden);
    const hidden = item.media.filter(media => media.hidden && !media.shadowed);
    const candidates = [sourcePreview, ownPreview, ...showcase]
        .filter((media): media is MediaEntry => media?.type === "FILE" && !!media.url)
        .filter((media, index, all) => all.findIndex(other => other.media_item_id === media.media_item_id) === index);

    const removeOrHide = (media: MediaEntry) => media.owned
        ? setRemoving(media)
        : setHidden.mutate({linkId: media.id, hidden: true});

    const restoreSourcePreview = () => {
        if (!sourcePreview) return;
        const unhide = () => {
            if (sourcePreview.hidden) setHidden.mutate({linkId: sourcePreview.id, hidden: false});
        };
        if (ownPreview) remove.mutate(ownPreview.id, {onSuccess: unhide});
        else unhide();
    };

    return (
        <Stack gap="6">
            <Box>
                <Text fontWeight="semibold" mb="2">Preview</Text>
                {preview ? (
                    <MediaGrid>
                        <MediaTile media={preview} badges={
                            <Badge variant="solid" colorPalette={preview.owned ? "blue" : "gray"}>
                                {preview.owned ? "Your choice" : "From modspace"}
                            </Badge>
                        }/>
                    </MediaGrid>
                ) : (
                    <Text textStyle="hint">No preview.</Text>
                )}
                {canWrite && (
                    <HStack mt="2" gap="2" wrap="wrap">
                        <Button size="xs" variant="outline" onClick={() => setPicking(true)}>
                            <FiImage/> {preview ? "Change…" : "Choose…"}
                        </Button>
                        {sourcePreview && (ownPreview !== undefined || sourcePreview.hidden) && (
                            <Button size="xs" variant="ghost" loading={remove.isPending || setHidden.isPending}
                                    onClick={restoreSourcePreview}>
                                Use modspace preview
                            </Button>
                        )}
                        {preview && !preview.owned && (
                            <Button size="xs" variant="ghost" loading={setHidden.isPending}
                                    onClick={() => setHidden.mutate({linkId: preview.id, hidden: true})}>
                                <FiEyeOff/> Hide preview
                            </Button>
                        )}
                    </HStack>
                )}
            </Box>

            <Box>
                <HStack justify="space-between" mb="2" wrap="wrap" gap="2">
                    <Text fontWeight="semibold">Showcase</Text>
                    {can("MEDIA_UPLOAD") && (
                        <HStack>
                            <Input ref={fileInput} type="file" display="none"
                                   accept={IMAGE_FILE_TYPES} onChange={event => {
                                const file = event.target.files?.[0];
                                if (file) upload.mutate({file, purpose: MEDIA_PURPOSES.SHOWCASE},
                                    {onSuccess: () => notifySuccess("Image added")});
                                event.target.value = "";
                            }}/>
                            <Button size="xs" variant="outline" loading={upload.isPending}
                                    onClick={() => fileInput.current?.click()}>
                                <FiImage/> Upload image
                            </Button>
                        </HStack>
                    )}
                </HStack>
                {canWrite && <HStack mb="3">
                    <Input size="sm" placeholder="YouTube or Sketchfab link" value={embedUrl}
                           onChange={event => setEmbedUrl(event.target.value)}/>
                    <Button size="sm" variant="outline" disabled={!embedUrl.trim()} loading={embed.isPending}
                            onClick={() => embed.mutate({url: embedUrl.trim(), purpose: MEDIA_PURPOSES.SHOWCASE},
                                {onSuccess: () => setEmbedUrl("")})}>
                        <FiLink/> Embed
                    </Button>
                </HStack>}
                {showcase.length === 0 && <Text textStyle="hint">No media added yet.</Text>}
                <MediaGrid>
                    {showcase.map(media => {
                        const isPreview = preview?.media_item_id === media.media_item_id;
                        return (
                            <MediaTile key={media.id} media={media} badges={<>
                                <OwnerBadge media={media}/>
                                {isPreview && <Badge variant="solid" colorPalette="green">Preview</Badge>}
                            </>} actions={canWrite && (
                                <TileMenu media={media} canSetPreview={media.type === "FILE" && !isPreview}
                                          onSetPreview={() => makePreview.mutate(
                                              {mediaItemId: media.media_item_id, purpose: MEDIA_PURPOSES.PREVIEW})}
                                          onRemoveOrHide={() => removeOrHide(media)}/>
                            )}/>
                        );
                    })}
                </MediaGrid>
            </Box>

            {hidden.length > 0 && (
                <Box>
                    <Text fontWeight="semibold" mb="2">Hidden for me</Text>
                    <MediaGrid>
                        {hidden.map(media => (
                            <MediaTile key={media.id} media={media} badges={<OwnerBadge media={media}/>}
                                       actions={canWrite && (
                                           <IconButton aria-label="Show again" size="xs" variant="solid"
                                                       onClick={() => setHidden.mutate({linkId: media.id, hidden: false})}>
                                               <FiEye/>
                                           </IconButton>
                                       )}/>
                        ))}
                    </MediaGrid>
                </Box>
            )}

            <ConfirmDialog open={removing !== null} onOpenChange={open => !open && setRemoving(null)} destructive
                           title="Remove this media?" confirmLabel="Remove" loading={remove.isPending}
                           onConfirm={() => removing && remove.mutate(removing.id, {onSuccess: () => setRemoving(null)})}>
                {removing?.type === "FILE"
                    ? "The image is deleted from storage unless it is used elsewhere. This cannot be undone."
                    : "The embed is removed from this item."}
            </ConfirmDialog>
            {picking && (
                <PreviewPicker item={item} open={picking} onOpenChange={setPicking} candidates={candidates}
                               currentId={preview?.media_item_id} sourcePreview={sourcePreview}
                               onUseSource={restoreSourcePreview}/>
            )}
        </Stack>
    );
};

export default MediaPanel;
