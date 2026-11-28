import {Button, Checkbox, HStack, Input, NativeSelect, SimpleGrid, Stack, Text} from "@chakra-ui/react";
import {useState} from "react";
import {useGameStorage, useUserStorage} from "@/features/storage/queries.ts";
import {usePreviewCleanup, useRunCleanup} from "@/features/storage/mutations.ts";
import type {CleanupKind, StorageCleanupRequest, StorageCleanupResult} from "@/features/storage/types.ts";
import {formatBytes} from "@/lib/format.ts";
import {notifySuccess} from "@/lib/notify.ts";
import {ConfirmDialog} from "@/features/shared/ConfirmDialog.tsx";
import {Field} from "@/features/shared/Field.tsx";

const MB = 1024 ** 2;

const describeResult = (result: StorageCleanupResult) =>
    `${result.revisions} revision(s) of ${result.items} item(s), ${formatBytes(result.bytes)}`;

export const CleanupPanel = () => {
    const users = useUserStorage().data ?? [];
    const games = useGameStorage().data ?? [];
    const preview = usePreviewCleanup();
    const runCleanup = useRunCleanup();
    const [kind, setKind] = useState<CleanupKind>("SHARED");
    const [gameId, setGameId] = useState("");
    const [userId, setUserId] = useState("");
    const [olderThanDays, setOlderThanDays] = useState("");
    const [largerThanMb, setLargerThanMb] = useState("");
    const [unkeptOnly, setUnkeptOnly] = useState(false);
    const [keepLatest, setKeepLatest] = useState("");
    const [asking, setAsking] = useState(false);

    const request: StorageCleanupRequest = {
        kind,
        game_id: gameId ? Number(gameId) : undefined,
        user_id: kind === "UPLOADS" && userId ? Number(userId) : undefined,
        older_than_days: olderThanDays ? Number(olderThanDays) : undefined,
        larger_than_bytes: largerThanMb ? Math.round(Number(largerThanMb) * MB) : undefined,
        unkept_only: kind === "SHARED" && unkeptOnly ? true : undefined,
        keep_latest: keepLatest ? Number(keepLatest) : undefined,
    };
    const filtered = request.game_id !== undefined || request.user_id !== undefined
        || request.older_than_days !== undefined || request.larger_than_bytes !== undefined
        || request.unkept_only !== undefined || request.keep_latest !== undefined;
    const reset = () => preview.reset();

    return (
        <Stack gap="3" borderWidth="1px" borderRadius="md" p="4">
            <Text textStyle="hint">
                Every filter you set must match. Check the result first, then delete: deletions run as content jobs.
            </Text>
            <SimpleGrid columns={{base: 1, md: 3}} gap="3">
                <Field label="Backups">
                    <NativeSelect.Root size="sm">
                        <NativeSelect.Field value={kind} onChange={event => {
                            setKind(event.target.value as CleanupKind);
                            reset();
                        }}>
                            <option value="SHARED">Shared backups (from the source)</option>
                            <option value="UPLOADS">Users' uploads</option>
                        </NativeSelect.Field>
                        <NativeSelect.Indicator/>
                    </NativeSelect.Root>
                </Field>
                <Field label="Game">
                    <NativeSelect.Root size="sm">
                        <NativeSelect.Field value={gameId} onChange={event => {
                            setGameId(event.target.value);
                            reset();
                        }}>
                            <option value="">Any game</option>
                            {games.map(game => <option key={game.game_id} value={game.game_id}>{game.name ?? `#${game.game_id}`}</option>)}
                        </NativeSelect.Field>
                        <NativeSelect.Indicator/>
                    </NativeSelect.Root>
                </Field>
                {kind === "UPLOADS" ? (
                    <Field label="Uploaded by">
                        <NativeSelect.Root size="sm">
                            <NativeSelect.Field value={userId} onChange={event => {
                                setUserId(event.target.value);
                                reset();
                            }}>
                                <option value="">Any user</option>
                                {users.map(user => <option key={user.user_id} value={user.user_id}>{user.name}</option>)}
                            </NativeSelect.Field>
                            <NativeSelect.Indicator/>
                        </NativeSelect.Root>
                    </Field>
                ) : (
                    <Field label="Kept by">
                        <Checkbox.Root checked={unkeptOnly} mt="2" onCheckedChange={event => {
                            setUnkeptOnly(event.checked === true);
                            reset();
                        }}>
                            <Checkbox.HiddenInput/>
                            <Checkbox.Control/>
                            <Checkbox.Label>Only items nobody keeps</Checkbox.Label>
                        </Checkbox.Root>
                    </Field>
                )}
                <Field label="Older than (days)">
                    <Input size="sm" type="number" min={1} value={olderThanDays} onChange={event => {
                        setOlderThanDays(event.target.value);
                        reset();
                    }}/>
                </Field>
                <Field label="Larger than (MB)">
                    <Input size="sm" type="number" min={0} step="any" value={largerThanMb} onChange={event => {
                        setLargerThanMb(event.target.value);
                        reset();
                    }}/>
                </Field>
                <Field label="Spare the newest" helperText="Revisions per item that stay">
                    <Input size="sm" type="number" min={0} value={keepLatest} onChange={event => {
                        setKeepLatest(event.target.value);
                        reset();
                    }}/>
                </Field>
            </SimpleGrid>
            <HStack wrap="wrap">
                <Button size="sm" variant="outline" disabled={!filtered} loading={preview.isPending}
                        onClick={() => preview.mutate(request)}>Check</Button>
                {preview.data && <Text fontSize="sm">Matches {describeResult(preview.data)}</Text>}
                {preview.data && preview.data.revisions > 0 && (
                    <Button size="sm" colorPalette="red" onClick={() => setAsking(true)}>Delete</Button>
                )}
            </HStack>
            {!filtered && <Text textStyle="hint">Set at least one filter.</Text>}
            <ConfirmDialog open={asking} onOpenChange={setAsking} destructive title="Delete these backups?"
                           confirmLabel="Delete" loading={runCleanup.isPending}
                           onConfirm={() => runCleanup.mutate(request, {
                               onSuccess: result => {
                                   notifySuccess(`Deleting ${describeResult(result)}`);
                                   setAsking(false);
                                   reset();
                               },
                           })}>
                {preview.data ? `${describeResult(preview.data)} will be deleted. This cannot be undone.` : ""}
            </ConfirmDialog>
        </Stack>
    );
};

export default CleanupPanel;
