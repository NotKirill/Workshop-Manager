import {Button, HStack, Input, Text} from "@chakra-ui/react";
import {useState} from "react";
import {useChangeOrganizerItems, useCreateOrganizer} from "@/features/organization/mutations.ts";
import type {OrganizerKind} from "@/features/organization/types.ts";
import {AppDialog} from "@/features/shared/AppDialog.tsx";
import {Field} from "@/features/shared/Field.tsx";
import {notifySuccess} from "@/lib/notify.ts";

interface NewOrganizerDialogProps {
    open: boolean;
    onOpenChange: (open: boolean) => void;
    kind: OrganizerKind;
    gameId: number;
    gameName: string;
    itemIds?: number[];
}

export const NewOrganizerDialog = ({open, onOpenChange, kind, gameId, gameName, itemIds = []}: NewOrganizerDialogProps) => {
    const [name, setName] = useState("");
    const create = useCreateOrganizer(kind);
    const createWithItems = useChangeOrganizerItems(kind);
    const label = kind === "tags" ? "tag" : "group";
    const pending = create.isPending || createWithItems.isPending;

    const done = () => {
        notifySuccess(`${label[0].toUpperCase()}${label.slice(1)} "${name.trim()}" created`);
        setName("");
        onOpenChange(false);
    };
    const submit = () => {
        if (!name.trim()) return;
        if (itemIds.length > 0) {
            createWithItems.mutate({target: {name: name.trim(), gameId}, itemIds, mode: "add"}, {onSuccess: done});
        } else {
            create.mutate({name: name.trim(), gameId}, {onSuccess: done});
        }
    };

    return (
        <AppDialog open={open} onOpenChange={onOpenChange} title={`New ${label}`} lazy footer={
            <HStack>
                <Button variant="outline" onClick={() => onOpenChange(false)}>Cancel</Button>
                <Button colorPalette="brand" disabled={!name.trim()} loading={pending} onClick={submit}>Create</Button>
            </HStack>
        }>
            <Field label="Name">
                <Input value={name} autoFocus maxLength={100} onChange={event => setName(event.target.value)}
                       onKeyDown={event => {
                           if (event.key === "Enter") submit();
                       }}/>
            </Field>
            <Text textStyle="hint" mt="2">
                For {gameName}.{itemIds.length > 0 ? ` ${itemIds.length} item(s) will be added.` : ""}
            </Text>
        </AppDialog>
    );
};

export default NewOrganizerDialog;
