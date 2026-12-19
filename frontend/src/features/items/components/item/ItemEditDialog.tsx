import {Button, HStack, Input, Stack, Text} from "@chakra-ui/react";
import {useState} from "react";
import {useUpdateItem} from "@/features/items/mutations.ts";
import {AutoBackupCheckbox} from "@/features/items/components/AutoBackupCheckbox.tsx";
import {notifySuccess} from "@/lib/notify.ts";
import type {ItemDetail} from "@/features/items/types.ts";
import {AppDialog} from "@/features/shared/AppDialog.tsx";
import {Field} from "@/features/shared/Field.tsx";
import {MarkupEditor} from "@/features/shared/markup/MarkupEditor.tsx";
import {descriptionFormat, descriptionImageHosts} from "@/features/items/modspaceReferences.ts";
import {ConfirmDialog} from "@/features/shared/ConfirmDialog.tsx";

interface ItemEditDialogProps {
    item: ItemDetail;
    open: boolean;
    onOpenChange: (open: boolean) => void;
}

export const ItemEditDialog = ({item, open, onOpenChange}: ItemEditDialogProps) => {
    const isLocal = item.modspace === "LOCAL";
    const originalDescription = item.original?.description ?? null;
    const [title, setTitle] = useState(item.personal.title ?? "");
    const [description, setDescription] = useState(item.personal.description ?? "");
    const [commentary, setCommentary] = useState(item.personal.user_commentary ?? "");
    const [autoBackup, setAutoBackup] = useState(item.personal.auto_backup);

    const mutation = useUpdateItem(item.id);
    const [confirmDiscard, setConfirmDiscard] = useState(false);
    const dirty = title !== (item.personal.title ?? "") || description !== (item.personal.description ?? "")
        || commentary !== (item.personal.user_commentary ?? "") || autoBackup !== item.personal.auto_backup;
    const requestClose = () => {
        if (dirty) setConfirmDiscard(true);
        else onOpenChange(false);
    };
    const save = () => mutation.mutate({
        title: title.trim() || null,
        description: description.trim() || null,
        user_commentary: commentary.trim() || null,
        auto_backup: autoBackup,
    }, {
        onSuccess: () => {
            notifySuccess("Saved");
            onOpenChange(false);
        },
    });

    return (
        <AppDialog open={open} onOpenChange={next => (next ? onOpenChange(true) : requestClose())} title="Edit item" size="xl" closeButton footer={<>
            <HStack>
                <Button variant="outline" onClick={requestClose}>Cancel</Button>
                <Button colorPalette="brand" loading={mutation.isPending}
                        disabled={isLocal && title.trim().length === 0}
                        onClick={save}>
                    Save
                </Button>
            </HStack>
        </>}>
            <Stack gap="4">
                {!isLocal && (
                    <Text textStyle="hint">
                        Leave title or description empty to show the original from the modspace.
                        Your values replace the original only for you.
                    </Text>
                )}
                <Field required={isLocal} label="Title">
                    <Input value={title} onChange={event => setTitle(event.target.value)}
                           placeholder={item.original?.title ?? ""}/>
                </Field>
                <Field label="Description">
                    {originalDescription && description.trim().length === 0 && (
                        <Button size="xs" variant="outline" alignSelf="flex-start"
                                onClick={() => setDescription(originalDescription)}>
                            Start from the original text
                        </Button>
                    )}
                    <MarkupEditor value={description} onChange={setDescription}
                                  format={descriptionFormat(item.modspace)}
                                  imageHosts={descriptionImageHosts(item.modspace)} rows={10}
                                  placeholder={isLocal ? "" : "Original description is used"}/>
                </Field>
                <Field label="Your notes">
                    <MarkupEditor value={commentary} onChange={setCommentary} format="markdown" rows={3}
                                  placeholder="Shown next to the description, only for you"/>
                </Field>
                {!isLocal && item.kind !== "COLLECTION" && <AutoBackupCheckbox checked={autoBackup} onChange={setAutoBackup}/>}
            </Stack>
            <ConfirmDialog open={confirmDiscard} onOpenChange={setConfirmDiscard} destructive title="Discard changes?"
                           confirmLabel="Discard" onConfirm={() => {
                setConfirmDiscard(false);
                onOpenChange(false);
            }}>
                Your edits to this item are not saved.
            </ConfirmDialog>
        </AppDialog>
    );
};

export default ItemEditDialog;
