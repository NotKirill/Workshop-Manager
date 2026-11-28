import {IconButton, Menu, Portal} from "@chakra-ui/react";
import {FiMoreVertical} from "react-icons/fi";
import {useState} from "react";
import {useDisableAutoBackup, useRunCleanup} from "@/features/storage/mutations.ts";
import type {ItemStorage, StorageCleanupRequest} from "@/features/storage/types.ts";
import {notifySuccess} from "@/lib/notify.ts";
import {ConfirmDialog} from "@/features/shared/ConfirmDialog.tsx";

export const ItemStorageActions = ({item}: { item: ItemStorage }) => {
    const runCleanup = useRunCleanup();
    const disableAutoBackup = useDisableAutoBackup();
    const [asking, setAsking] = useState<StorageCleanupRequest | null>(null);
    const confirmText = asking?.keep_latest === 1
        ? "Every backup of this item except the newest one is deleted (shared backups and each user's uploads)."
        : "All shared backups of this item are deleted. Users' own uploads stay.";
    return (
        <>
            <Menu.Root>
                <Menu.Trigger asChild>
                    <IconButton aria-label="Actions" size="xs" variant="ghost"><FiMoreVertical/></IconButton>
                </Menu.Trigger>
                <Portal>
                    <Menu.Positioner>
                        <Menu.Content>
                            <Menu.Item value="trim" onClick={() => setAsking({kind: "SHARED", internal_id: item.internal_id, keep_latest: 1})}>
                                Keep only the newest backup
                            </Menu.Item>
                            <Menu.Item value="delete" color="fg.error"
                                       onClick={() => setAsking({kind: "SHARED", internal_id: item.internal_id})}>
                                Delete shared backups
                            </Menu.Item>
                            <Menu.Item value="auto" onClick={() => disableAutoBackup.mutate(item.internal_id, {
                                onSuccess: result => notifySuccess(`Auto-backup turned off for ${result.updated} user(s)`),
                            })}>
                                Turn off auto-backup for everyone
                            </Menu.Item>
                        </Menu.Content>
                    </Menu.Positioner>
                </Portal>
            </Menu.Root>
            <ConfirmDialog open={asking !== null} onOpenChange={open => !open && setAsking(null)} destructive
                           title="Delete backups?" confirmLabel="Delete" loading={runCleanup.isPending}
                           onConfirm={() => {
                               if (!asking) return;
                               const requests: StorageCleanupRequest[] = asking.keep_latest === 1
                                   ? [asking, {kind: "UPLOADS", internal_id: item.internal_id, keep_latest: 1}]
                                   : [asking];
                               Promise.all(requests.map(request => runCleanup.mutateAsync(request)))
                                   .then(results => {
                                       notifySuccess(`Deleting ${results.reduce((sum, r) => sum + r.revisions, 0)} revision(s)`);
                                       setAsking(null);
                                   })
                                   .catch(() => undefined);
                           }}>
                {confirmText}
            </ConfirmDialog>
        </>
    );
};

export default ItemStorageActions;
