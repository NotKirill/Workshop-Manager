import {Badge, Box, Button, chakra, Grid, HStack, Image, Input, Text} from "@chakra-ui/react";
import {useRef, useState} from "react";
import {FiCheck, FiImage} from "react-icons/fi";
import {useAddMediaLink, useUploadMedia} from "@/features/items/mutations.ts";
import {notifySuccess} from "@/lib/notify.ts";
import {usePermissions} from "@/features/auth/queries.ts";
import {AppDialog} from "@/features/shared/AppDialog.tsx";
import {IMAGE_FILE_TYPES, MEDIA_PURPOSES} from "@/features/items/components/item/mediaPurposes.ts";
import type {ItemDetail, MediaEntry} from "@/features/items/types.ts";

export const PreviewPicker = ({item, open, onOpenChange, candidates, currentId, sourcePreview, onUseSource}: {
    item: ItemDetail;
    open: boolean;
    onOpenChange: (open: boolean) => void;
    candidates: MediaEntry[];
    currentId: number | undefined;
    sourcePreview: MediaEntry | undefined;
    onUseSource: () => void;
}) => {
    const fileInput = useRef<HTMLInputElement>(null);
    const [selected, setSelected] = useState(currentId);
    const can = usePermissions();
    const setPreview = useAddMediaLink(item.id);
    const upload = useUploadMedia(item.id);
    const close = () => onOpenChange(false);

    const apply = () => {
        if (selected === undefined) return;
        if (selected === sourcePreview?.media_item_id) {
            onUseSource();
            close();
        } else {
            setPreview.mutate({mediaItemId: selected, purpose: MEDIA_PURPOSES.PREVIEW}, {onSuccess: close});
        }
    };

    return (
        <AppDialog open={open} onOpenChange={onOpenChange} title="Choose the preview" size="xl" lazy closeButton
                   footer={<>
                       {can("MEDIA_UPLOAD") && <>
                           <Input ref={fileInput} type="file" display="none"
                                  accept={IMAGE_FILE_TYPES}
                                  onChange={event => {
                                      const file = event.target.files?.[0];
                                      if (file) upload.mutate({file, purpose: MEDIA_PURPOSES.PREVIEW}, {
                                          onSuccess: () => {
                                              notifySuccess("Preview uploaded");
                                              close();
                                          },
                                      });
                                      event.target.value = "";
                                  }}/>
                           <Button variant="outline" me="auto" loading={upload.isPending}
                                   onClick={() => fileInput.current?.click()}>
                               <FiImage/> Upload image
                           </Button>
                       </>}
                       <Button variant="ghost" onClick={close}>Cancel</Button>
                       <Button colorPalette="brand" disabled={selected === undefined || selected === currentId}
                               loading={setPreview.isPending} onClick={apply}>
                           Use as preview
                       </Button>
                   </>}>
            {candidates.length === 0 ? (
                <Text textStyle="hint">This item has no images yet. Upload one to use it as the preview.</Text>
            ) : (
                <Grid templateColumns="repeat(auto-fill, minmax(180px, 1fr))" gap="3">
                    {candidates.map(media => {
                        const isSelected = media.media_item_id === selected;
                        return (
                            <chakra.button key={media.media_item_id} type="button" position="relative"
                                           display="flex" flexDirection="column" textAlign="start"
                                           borderRadius="md" overflow="hidden" outlineOffset="2px"
                                           outline={isSelected ? "3px solid" : "1px solid"}
                                           outlineColor={isSelected ? "colorPalette.solid" : "border"}
                                           colorPalette="brand" onClick={() => setSelected(media.media_item_id)}>
                                <Image src={media.thumbnail_url ?? media.url ?? ""} alt={media.file_name ?? ""} w="full" h="120px"
                                       objectFit="cover"/>
                                <HStack gap="1" p="1.5" minH="8" wrap="wrap" bg="bg.subtle">
                                    {media.media_item_id === sourcePreview?.media_item_id && (
                                        <Badge size="sm" colorPalette="gray">From modspace</Badge>
                                    )}
                                    {media.media_item_id === currentId && (
                                        <Badge size="sm" colorPalette="green">Current</Badge>
                                    )}
                                </HStack>
                                {isSelected && (
                                    <Box position="absolute" top="2" right="2" bg="colorPalette.solid"
                                         color="colorPalette.contrast" borderRadius="full" p="1">
                                        <FiCheck/>
                                    </Box>
                                )}
                            </chakra.button>
                        );
                    })}
                </Grid>
            )}
        </AppDialog>
    );
};

export default PreviewPicker;
