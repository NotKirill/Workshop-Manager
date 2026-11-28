import {Box, Button, Flex, HStack, Input, Menu, Portal, Text} from "@chakra-ui/react";
import {useState} from "react";
import {FiChevronDown, FiFolderMinus, FiFolderPlus, FiHardDrive, FiRefreshCw, FiTag, FiTrash2, FiX} from "react-icons/fi";
import {useBulkAutoBackup, useBulkBackup, useBulkRefresh, useBulkUnregister} from "@/features/items/mutations.ts";
import {useChangeCollectionItems} from "@/features/collections/mutations.ts";
import {ConfirmDialog} from "@/features/shared/ConfirmDialog.tsx";
import {CollectionPickerDialog} from "@/features/collections/components/CollectionPickerDialog.tsx";
import {formatNumber} from "@/lib/format.ts";
import {notifySuccess} from "@/lib/notify.ts";
import type {CollectionKind} from "@/features/collections/types.ts";
import {usePermissions} from "@/features/auth/queries.ts";
import {useAutoBackupEnabled} from "@/features/settings/queries.ts";
import type {LibrarySelection} from "@/features/items/components/library/useLibrarySelection.ts";

// Removing more items than this asks confirmation
const TYPED_CONFIRM_FROM = 50;

// Button labels give way to icons on narrower screens
const Label = ({children}: { children: string }) => <Text as="span" hideBelow="lg">{children}</Text>;

interface BulkActionsBarProps {
    selection: LibrarySelection;
    loadedCount: number;
    total: number;
    gameId: number | null;
    group: { id: number; name: string } | null;
}

export const BulkActionsBar = ({selection, loadedCount, total, gameId, group}: BulkActionsBarProps) => {
    const ids = [...selection.ids];
    const [confirmUnregister, setConfirmUnregister] = useState(false);
    const [typed, setTyped] = useState("");
    const can = usePermissions();
    const canWrite = can("ITEMS_WRITE");
    const canImport = can("CONTENT_IMPORT");
    const autoBackupEnabled = useAutoBackupEnabled();
    const [picker, setPicker] = useState<{ kind: CollectionKind; mode: "add" | "remove" } | null>(null);

    const unregister = useBulkUnregister();
    const autoBackup = useBulkAutoBackup();
    const refresh = useBulkRefresh();
    const backup = useBulkBackup();
    const groupItems = useChangeCollectionItems("groups");
    const changeAutoBackup = (enabled: boolean) => autoBackup.mutate({ids, enabled}, {
        onSuccess: result => notifySuccess(`Automatic backups changed for ${result.affected} item(s)`),
    });
    const typedOk = ids.length <= TYPED_CONFIRM_FROM || typed.trim() === String(ids.length);
    const offerAllMatching = selection.matchingTotal === null && ids.length >= loadedCount && total > loadedCount;
    const capped = selection.matchingTotal !== null && selection.matchingTotal > ids.length;

    return (
        <Box position="sticky" bottom="4" zIndex="sticky" px="4">
            <Flex bg="bg.panel" borderWidth="1px" shadow="lg" borderRadius="xl" p="3" align="center" gap="3" wrap="wrap"
                  maxW="5xl" mx="auto">
                <Text fontWeight="semibold">
                    {capped ? `First ${formatNumber(ids.length)} of ${formatNumber(selection.matchingTotal)} selected`
                        : `${formatNumber(ids.length)} selected`}
                </Text>
                {offerAllMatching ? (
                    <Button size="xs" variant="ghost" colorPalette="brand" loading={selection.loadingAll}
                            onClick={() => void selection.selectAllMatching()}>
                        Select all {formatNumber(total)} matching
                    </Button>
                ) : ids.length < loadedCount && (
                    <Button size="xs" variant="ghost" onClick={selection.selectLoaded}>Select loaded</Button>
                )}
                <Button size="xs" variant="ghost" onClick={selection.clear}><FiX/> Clear</Button>
                <Box flex="1"/>
                <HStack gap="2" wrap="wrap">
                    {canWrite && <Menu.Root>
                        <Menu.Trigger asChild>
                            <Button size="sm" variant="outline" loading={groupItems.isPending} aria-label="Organize"
                                    title="Organize">
                                <FiTag/> <Label>Organize</Label> <FiChevronDown/>
                            </Button>
                        </Menu.Trigger>
                        <Portal>
                            <Menu.Positioner>
                                <Menu.Content>
                                    {group && (
                                        <>
                                            <Menu.Item value="open-group-remove" onClick={() => groupItems.mutate(
                                                {target: group.id, itemIds: ids, mode: "remove"}, {
                                                    onSuccess: result => {
                                                        notifySuccess(`${result.affected} item(s) removed from "${group.name}"`);
                                                        selection.clear();
                                                    },
                                                })}>
                                                <FiFolderMinus/> Remove from “{group.name}”
                                            </Menu.Item>
                                            <Menu.Separator/>
                                        </>
                                    )}
                                    <Menu.Item value="group-add"
                                               onClick={() => setPicker({kind: "groups", mode: "add"})}>
                                        <FiFolderPlus/> Add to group
                                    </Menu.Item>
                                    <Menu.Item value="group-remove"
                                               onClick={() => setPicker({kind: "groups", mode: "remove"})}>
                                        <FiFolderMinus/> Remove from group
                                    </Menu.Item>
                                    <Menu.Item value="tag-add" onClick={() => setPicker({kind: "tags", mode: "add"})}>
                                        <FiTag/> Add tag
                                    </Menu.Item>
                                    <Menu.Item value="tag-remove"
                                               onClick={() => setPicker({kind: "tags", mode: "remove"})}>
                                        <FiTag/> Remove tag
                                    </Menu.Item>
                                </Menu.Content>
                            </Menu.Positioner>
                        </Portal>
                    </Menu.Root>}
                    {(canImport || (canWrite && autoBackupEnabled)) && <Menu.Root>
                        <Menu.Trigger asChild>
                            <Button size="sm" variant="outline" loading={autoBackup.isPending || backup.isPending}
                                    aria-label="Backups" title="Backups">
                                <FiHardDrive/> <Label>Backups</Label> <FiChevronDown/>
                            </Button>
                        </Menu.Trigger>
                        <Portal>
                            <Menu.Positioner>
                                <Menu.Content>
                                    {canImport && (
                                        <>
                                            <Menu.Item value="backup-now" onClick={() => backup.mutate(ids, {
                                                onSuccess: result => notifySuccess(`Backup queued for ${result.affected} item(s)`),
                                            })}>
                                                Back up now
                                            </Menu.Item>
                                            {canWrite && autoBackupEnabled && <Menu.Separator/>}
                                        </>
                                    )}
                                    {canWrite && canImport && autoBackupEnabled && (
                                        <Menu.Item value="auto-on" onClick={() => changeAutoBackup(true)}>
                                            Turn on automatic backups (local items are skipped)
                                        </Menu.Item>
                                    )}
                                    {canWrite && autoBackupEnabled && (
                                        <Menu.Item value="auto-off" onClick={() => changeAutoBackup(false)}>
                                            Turn off automatic backups
                                        </Menu.Item>
                                    )}
                                </Menu.Content>
                            </Menu.Positioner>
                        </Portal>
                    </Menu.Root>}
                    {can("ITEMS_REGISTER") && (
                        <Button size="sm" variant="outline" loading={refresh.isPending} aria-label="Refresh"
                                title="Refresh from the source"
                                onClick={() => refresh.mutate(ids, {
                                    onSuccess: result => notifySuccess(result.affected > 0
                                        ? `Refresh queued for ${result.affected} item(s); they update within a few minutes`
                                        : "Nothing to refresh: local items, or a refresh is already queued"),
                                })}>
                            <FiRefreshCw/> <Label>Refresh</Label>
                        </Button>
                    )}
                    {canWrite && (
                        <Button size="sm" colorPalette="red" variant="subtle" aria-label="Remove"
                                title="Remove from library" onClick={() => {
                            setTyped("");
                            setConfirmUnregister(true);
                        }}>
                            <FiTrash2/> <Label>Remove</Label>
                        </Button>
                    )}
                </HStack>
            </Flex>
            <ConfirmDialog open={confirmUnregister} onOpenChange={setConfirmUnregister} destructive
                           title="Remove from library?" confirmLabel="Remove" loading={unregister.isPending}
                           confirmDisabled={!typedOk}
                           onConfirm={() => unregister.mutate(ids, {
                               onSuccess: result => {
                                   notifySuccess(`${result.affected} item(s) removed from your library`);
                                   setConfirmUnregister(false);
                                   selection.clear();
                               },
                           })}>
                <Text>
                    {`${formatNumber(ids.length)} item(s) will be removed from your library together with your notes, tags, groups and ratings of them. Shared backups are kept for other users.`}
                </Text>
                {ids.length > TYPED_CONFIRM_FROM && (
                    <Box mt="3">
                        <Text mb="1" fontSize="sm">Type <b>{ids.length}</b> to confirm.</Text>
                        <Input value={typed} inputMode="numeric" onChange={event => setTyped(event.target.value)}
                               aria-label="Number of items to remove"/>
                    </Box>
                )}
            </ConfirmDialog>
            {picker && (
                <CollectionPickerDialog open onOpenChange={open => !open && setPicker(null)} kind={picker.kind}
                                        mode={picker.mode} gameId={gameId} itemIds={ids}/>
            )}
        </Box>
    );
};

export default BulkActionsBar;
