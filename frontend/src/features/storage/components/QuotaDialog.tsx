import {Button, Input} from "@chakra-ui/react";
import {useState} from "react";
import {useSetQuota} from "@/features/storage/mutations.ts";
import type {UserStorage} from "@/features/storage/types.ts";
import {formatBytes} from "@/lib/format.ts";
import {notifySuccess} from "@/lib/notify.ts";
import {AppDialog} from "@/features/shared/AppDialog.tsx";
import {Field} from "@/features/shared/Field.tsx";

const GB = 1024 ** 3;

export const QuotaDialog = ({user, defaultQuota, onClose}: {
    user: UserStorage;
    defaultQuota: number;
    onClose: () => void;
}) => {
    const setQuota = useSetQuota();
    // Empty = the default quota
    const [value, setValue] = useState(user.custom_quota ? String(+(user.quota_bytes / GB).toFixed(2)) : "");
    const empty = value.trim() === "";
    const gigabytes = Number(value);
    const valid = empty || (Number.isFinite(gigabytes) && gigabytes >= 0);
    const save = () => {
        const maxBytes = empty ? null : Math.round(gigabytes * GB);
        setQuota.mutate({userId: user.user_id, maxBytes}, {
            onSuccess: () => {
                notifySuccess(maxBytes === null ? "Default quota restored" : "Quota saved");
                onClose();
            },
        });
    };
    return (
        <AppDialog open onOpenChange={open => !open && onClose()} title={`Storage of ${user.name}`} footer={<>
            <Button variant="outline" onClick={onClose}>Cancel</Button>
            <Button colorPalette="brand" disabled={!valid} loading={setQuota.isPending} onClick={save}>Save</Button>
        </>}>
            <Field label="Backup storage (GB)"
                   helperText={`Leave empty for the default (${formatBytes(defaultQuota)}). 0 means no backups. Counts own uploads plus the shared backups of the items the user keeps.`}>
                <Input type="number" min={0} step="any" value={value} placeholder={`Default: ${formatBytes(defaultQuota)}`}
                       onChange={event => setValue(event.target.value)}/>
            </Field>
        </AppDialog>
    );
};

export default QuotaDialog;
