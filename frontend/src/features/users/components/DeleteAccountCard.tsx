import {Button, Card, Heading, Input, Stack, Text} from "@chakra-ui/react";
import {useState} from "react";
import {useNavigate} from "react-router";
import {useDeleteAccount} from "@/features/users/mutations.ts";
import {ConfirmDialog} from "@/features/shared/ConfirmDialog.tsx";
import {ErrorAlert} from "@/features/shared/ErrorAlert.tsx";
import {Field} from "@/features/shared/Field.tsx";
import {getErrorCode, getErrorMessage, REAUTHENTICATION_REQUIRED} from "@/lib/errors.ts";
import {notifySuccess} from "@/lib/notify.ts";

// Steam-only accounts have no password
const CONFIRM_WORD = "delete";

export const DeleteAccountCard = ({hasPassword}: { hasPassword: boolean }) => {
    const navigate = useNavigate();
    const [open, setOpen] = useState(false);
    const [value, setValue] = useState("");
    const remove = useDeleteAccount();

    const openDialog = (next: boolean) => {
        setOpen(next);
        setValue("");
        remove.reset();
    };
    const ready = hasPassword ? value !== "" : value.trim().toLowerCase() === CONFIRM_WORD;

    return (
        <Card.Root borderColor="border.error">
            <Card.Body gap="3">
                <Heading size="md">Delete account</Heading>
                <Text textStyle="hint">
                    Deletes your account, your library (notes, tags, groups, ratings, relations), your uploaded backups
                    and images, and your sessions. Shared backups of Steam items stay while other users keep them. This
                    can't be undone.
                </Text>
                <Button alignSelf="start" variant="outline" colorPalette="red" onClick={() => openDialog(true)}>
                    Delete account
                </Button>
            </Card.Body>
            <ConfirmDialog open={open} onOpenChange={openDialog} destructive title="Delete your account?"
                           confirmLabel="Delete account" loading={remove.isPending} confirmDisabled={!ready}
                           onConfirm={() => remove.mutate(hasPassword ? value : null, {
                               onSuccess: () => {
                                   notifySuccess("Account deleted");
                                   void navigate("/login", {replace: true});
                               },
                               onError: error => {
                                   if (getErrorCode(error) === REAUTHENTICATION_REQUIRED) {
                                       openDialog(false);
                                   }
                               },
                           })}>
                <Stack gap="3">
                    <Text>Everything listed on the card is deleted right away. This can't be undone.</Text>
                    {hasPassword ? (
                        <Field label="Current password">
                            <Input type="password" autoComplete="current-password" value={value}
                                   onChange={event => setValue(event.target.value)}/>
                        </Field>
                    ) : (
                        <Field label={`Type "${CONFIRM_WORD}" to confirm`}>
                            <Input value={value} onChange={event => setValue(event.target.value)}/>
                        </Field>
                    )}
                    {remove.isError && (
                        <ErrorAlert size="sm" description={getErrorMessage(remove.error, "Could not delete the account")}/>
                    )}
                </Stack>
            </ConfirmDialog>
        </Card.Root>
    );
};

export default DeleteAccountCard;
