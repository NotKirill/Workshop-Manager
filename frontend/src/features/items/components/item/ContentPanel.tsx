import {
    Alert,
    Badge,
    Box,
    Button,
    Checkbox,
    HStack,
    IconButton,
    Input,
    NumberInput,
    Progress,
    Stack,
    Table,
    Text,
} from "@chakra-ui/react";
import {useRef, useState} from "react";
import {FiDownload, FiHardDrive, FiTrash2, FiUpload, FiX} from "react-icons/fi";
import {
    useDeleteAllContent,
    useDeleteRevision,
    useDownloadRevision,
    useRequestBackup,
    useSetKeepBackups,
    useSetMaxRevisions,
} from "@/features/items/mutations.ts";
import {cancelUpload, type RunningUpload, startUpload, useRunningUpload} from "@/features/items/content/uploads.ts";
import {useServerSettings} from "@/features/settings/queries.ts";
import {useMyStorage} from "@/features/users/queries.ts";
import {ConfirmDialog} from "@/features/shared/ConfirmDialog.tsx";
import {formatBytes, formatDate} from "@/lib/format.ts";
import {notifyInfo, notifySuccess} from "@/lib/notify.ts";
import {usePermissions} from "@/features/auth/queries.ts";
import type {ContentJobError, ItemDetail} from "@/features/items/types.ts";

const jobErrorMessages: Record<ContentJobError, string> = {
    DOWNLOAD_UNAVAILABLE: "downloading from the source is not set up on this server",
    NOT_DOWNLOADABLE: "the source does not allow downloading this item (e.g. the game must be owned)",
    DOWNLOAD_TIMEOUT: "the download took too long",
    DOWNLOAD_FAILED: "the download failed",
    BACKUP_TOO_LARGE: "the backup is larger than this server allows",
    QUOTA_EXCEEDED: "the storage of everyone keeping this item is full",
    INTERNAL_ERROR: "an internal error happened, an administrator can see the details",
};

const uploadText = ({fileName, progress}: RunningUpload, percent: number) => {
    if (!progress) return `Starting the upload of ${fileName}…`;
    switch (progress.phase) {
        case "uploading":
            return `Uploading ${fileName}: ${percent}%`;
        case "retrying":
            return `Upload interrupted, retrying ${fileName} (${percent}%)…`;
        case "storing":
            return `Saving ${fileName}…`;
    }
};

const UploadStatus = ({itemId, upload}: { itemId: number; upload: RunningUpload }) => {
    const percent = upload.progress ? Math.floor((upload.progress.sent / upload.progress.size) * 100) : 0;
    const storing = upload.progress?.phase === "storing";
    return (
        <Stack gap="1">
            <HStack justify="space-between" gap="2">
                <Text fontSize="sm" truncate>{uploadText(upload, percent)}</Text>
                {!storing && (
                    <Button size="2xs" variant="ghost" onClick={() => void cancelUpload(itemId)}>
                        <FiX/> Cancel
                    </Button>
                )}
            </HStack>
            <Progress.Root value={storing || !upload.progress ? null : percent} colorPalette="brand">
                <Progress.Track><Progress.Range/></Progress.Track>
            </Progress.Root>
        </Stack>
    );
};

export const ContentPanel = ({item}: { item: ItemDetail }) => {
    const fileInput = useRef<HTMLInputElement>(null);
    const [confirmDeleteAll, setConfirmDeleteAll] = useState(false);
    const [deletingRevision, setDeletingRevision] = useState<number | null>(null);
    const [confirmRetention, setConfirmRetention] = useState(false);
    const {summary, can_backup: canBackup, can_upload: canUpload, can_delete: canDelete} = item.content;
    const can = usePermissions();
    const mayImport = can("CONTENT_IMPORT");
    const mayWrite = can("ITEMS_WRITE");
    const mayDelete = canDelete && mayWrite;
    const [maxRevisions, setMaxRevisions] = useState(String(summary.max_revisions));

    const backup = useRequestBackup(item.id);
    const upload = useRunningUpload(item.id);
    const download = useDownloadRevision(item.id);
    const deleteRevision = useDeleteRevision(item.id);
    const deleteAll = useDeleteAllContent(item.id);
    const saveMax = useSetMaxRevisions(item.id);
    const keep = useSetKeepBackups(item.id);
    const storage = useMyStorage();
    const {data: settings} = useServerSettings();
    const autoBackupEnabled = settings?.auto_backup_enabled ?? false;
    const keepLast = Number(maxRevisions);
    const shared = summary.revisions.filter(revision => !revision.uploaded).length;
    const ownUploads = summary.revisions.length - shared;
    const surplus = Math.max(0, shared - keepLast) + Math.max(0, ownUploads - keepLast);
    const saveRetention = () => saveMax.mutate(keepLast, {
        onSuccess: () => {
            notifySuccess("Retention updated");
            setConfirmRetention(false);
        },
    });

    return (
        <Stack gap="4">
            <HStack justify="space-between" wrap="wrap" gap="2">
                {item.modspace === "LOCAL" ? (
                    <Text textStyle="hint">
                        Files you upload are kept as versions of this item and are visible only to you.
                    </Text>
                ) : (
                    <Text textStyle="hint">
                        {autoBackupEnabled && <>Automatic backups: <b>{item.personal.auto_backup ? "on" : "off"}</b>. </>}
                        Backups downloaded from the source are shared with everyone who has this item; your uploads
                        are visible only to you.
                    </Text>
                )}
                <HStack>
                    {canBackup && mayImport && (
                        <Button size="sm" colorPalette="brand" loading={backup.isPending}
                                disabled={!!summary.active_job} onClick={() => backup.mutate(undefined, {
                                    onSuccess: () => notifyInfo("Backup queued",
                                        "The download runs in the background; this page updates when it's done."),
                                })}>
                            <FiHardDrive/> Backup now
                        </Button>
                    )}
                    {canUpload && mayImport && (
                        <>
                            <Input ref={fileInput} type="file" display="none" onChange={event => {
                                const file = event.target.files?.[0];
                                if (file) startUpload(item.id, file);
                                event.target.value = "";
                            }}/>
                            <Button size="sm" variant="subtle" disabled={upload !== null}
                                    onClick={() => fileInput.current?.click()}>
                                <FiUpload/> Upload file
                            </Button>
                        </>
                    )}
                </HStack>
            </HStack>

            <HStack justify="space-between" wrap="wrap" gap="2">
                {item.modspace !== "LOCAL" && (
                    <Checkbox.Root size="sm" disabled={!mayWrite}
                                   checked={keep.isPending ? keep.variables : item.personal.keep_backups}
                                   onCheckedChange={event => !keep.isPending && keep.mutate(event.checked === true)}>
                        <Checkbox.HiddenInput/>
                        <Checkbox.Control/>
                        <Checkbox.Label>Keep the shared backups (they count towards your storage)</Checkbox.Label>
                    </Checkbox.Root>
                )}
                {storage.data && (
                    <Text textStyle="hint" color={storage.data.used_bytes >= storage.data.quota_bytes ? "fg.error" : undefined}>
                        Your storage: {formatBytes(storage.data.used_bytes)} of {formatBytes(storage.data.quota_bytes)}
                    </Text>
                )}
            </HStack>

            {!canBackup && item.modspace !== "LOCAL" && (
                <Alert.Root status="info" size="sm">
                    <Alert.Indicator/>
                    <Alert.Description>
                        {item.kind === "COLLECTION"
                            ? "A collection has no files to download; its items are backed up on their own."
                            : "Automatic downloads need SteamCMD on the server."}
                        {mayImport && " You can still upload files yourself."}
                    </Alert.Description>
                </Alert.Root>
            )}

            {upload && <UploadStatus itemId={item.id} upload={upload}/>}

            {summary.active_job && (
                <Alert.Root status="info">
                    <Alert.Indicator/>
                    <Alert.Description>
                        {summary.active_job.type === "BACKUP" ? "Backup" : "Deletion"} {summary.active_job.status.toLowerCase()}
                        {summary.active_job.attempts > 1 && ` (attempt ${summary.active_job.attempts})`}
                        {summary.active_job.error_code
                            && ` — last attempt failed: ${jobErrorMessages[summary.active_job.error_code]}`}
                    </Alert.Description>
                </Alert.Root>
            )}
            {summary.last_failed_job && !summary.active_job && (
                <Alert.Root status="warning">
                    <Alert.Indicator/>
                    <Alert.Description>
                        Last {summary.last_failed_job.type.toLowerCase().replace("_", " ")} failed
                        after {summary.last_failed_job.attempts} attempt(s)
                        {summary.last_failed_job.error_code && `: ${jobErrorMessages[summary.last_failed_job.error_code]}`}
                    </Alert.Description>
                </Alert.Root>
            )}

            {summary.revisions.length === 0 ? (
                <Box borderWidth="1px" borderStyle="dashed" borderRadius="md" p="6" textAlign="center" color="fg.muted">
                    No backups stored yet.
                </Box>
            ) : (
                <Table.ScrollArea maxW="full" bg="bg.panel" borderRadius="l3">
                    <Table.Root>
                        <Table.Header>
                            <Table.Row>
                                <Table.ColumnHeader>Rev.</Table.ColumnHeader>
                                <Table.ColumnHeader>File</Table.ColumnHeader>
                                <Table.ColumnHeader>Size</Table.ColumnHeader>
                                <Table.ColumnHeader>Stored</Table.ColumnHeader>
                                <Table.ColumnHeader textAlign="end">Actions</Table.ColumnHeader>
                            </Table.Row>
                        </Table.Header>
                        <Table.Body>
                            {summary.revisions.map((revision, index) => (
                                <Table.Row key={revision.revision}>
                                    <Table.Cell>
                                        {revision.revision} {index === 0 && <Badge colorPalette="green" size="sm">latest</Badge>}
                                        {revision.uploaded && <Badge colorPalette="purple" size="sm" ms="1">your upload</Badge>}
                                    </Table.Cell>
                                    <Table.Cell maxW={{base: "40", md: "xs"}} truncate
                                                title={revision.sha256
                                                    ? `${revision.file_name}\nSHA-256 ${revision.sha256}`
                                                    : revision.file_name}>
                                        {revision.file_name}
                                    </Table.Cell>
                                    <Table.Cell>{formatBytes(revision.file_size)}</Table.Cell>
                                    <Table.Cell>{formatDate(revision.time_created)}</Table.Cell>
                                    <Table.Cell textAlign="end">
                                        <HStack justify="flex-end" gap="1">
                                            <IconButton aria-label="Download" size="xs" variant="ghost"
                                                        onClick={() => download.mutate(revision.revision)}>
                                                <FiDownload/>
                                            </IconButton>
                                            {(mayDelete || (mayWrite && revision.uploaded)) && (
                                                <IconButton aria-label="Delete revision" size="xs" variant="ghost"
                                                            colorPalette="red"
                                                            onClick={() => setDeletingRevision(revision.revision)}>
                                                    <FiTrash2/>
                                                </IconButton>
                                            )}
                                        </HStack>
                                    </Table.Cell>
                                </Table.Row>
                            ))}
                        </Table.Body>
                    </Table.Root>
                </Table.ScrollArea>
            )}

            {mayDelete && (
                <HStack justify="space-between" wrap="wrap" gap="3">
                    <HStack>
                        <Text fontSize="sm">Keep last</Text>
                        <NumberInput.Root size="xs" w="20" min={1} max={settings?.max_revisions_limit} value={maxRevisions}
                                          onValueChange={event => setMaxRevisions(event.value)}>
                            <NumberInput.Control/>
                            <NumberInput.Input/>
                        </NumberInput.Root>
                        <Text fontSize="sm" title="Shared backups and each user's uploads are counted separately">
                            revisions
                        </Text>
                        <Button size="xs" variant="subtle" loading={saveMax.isPending}
                                disabled={Number(maxRevisions) === summary.max_revisions}
                                onClick={() => surplus > 0 ? setConfirmRetention(true) : saveRetention()}>Save</Button>
                    </HStack>
                    {summary.revisions.length > 0 && (
                        <Button size="xs" colorPalette="red" variant="subtle" onClick={() => setConfirmDeleteAll(true)}>
                            <FiTrash2/> Delete all backups
                        </Button>
                    )}
                </HStack>
            )}

            <ConfirmDialog open={deletingRevision !== null} onOpenChange={open => !open && setDeletingRevision(null)}
                           destructive title={`Delete revision ${deletingRevision}?`} confirmLabel="Delete"
                           loading={deleteRevision.isPending}
                           onConfirm={() => deletingRevision !== null && deleteRevision.mutate(deletingRevision, {
                               onSuccess: () => {
                                   notifyInfo("Deletion queued");
                                   setDeletingRevision(null);
                               },
                           })}>
                The file is deleted from storage. This cannot be undone.
            </ConfirmDialog>
            <ConfirmDialog open={confirmRetention} onOpenChange={setConfirmRetention} destructive
                           title={`Keep only the last ${maxRevisions}?`} confirmLabel="Delete older revisions"
                           loading={saveMax.isPending} onConfirm={saveRetention}>
                {`${surplus} older revision(s) shown here will be deleted from storage right away. This cannot be undone.`}
            </ConfirmDialog>
            <ConfirmDialog open={confirmDeleteAll} onOpenChange={setConfirmDeleteAll} destructive
                           title="Delete all backups?" confirmLabel="Delete" loading={deleteAll.isPending}
                           onConfirm={() => deleteAll.mutate(undefined, {
                               onSuccess: () => {
                                   notifyInfo("All backups will be deleted");
                                   setConfirmDeleteAll(false);
                               },
                           })}>
                Every stored revision of this item, including other users' uploads, will be deleted from storage. This
                cannot be undone.
            </ConfirmDialog>
        </Stack>
    );
};

export default ContentPanel;
