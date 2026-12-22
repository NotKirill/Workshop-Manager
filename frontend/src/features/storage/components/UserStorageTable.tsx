import {Badge, HStack, IconButton, Progress, Stack, Table, Text} from "@chakra-ui/react";
import {FiEdit2} from "react-icons/fi";
import {useState} from "react";
import {useUserStorage} from "@/features/storage/queries.ts";
import type {UserStorage} from "@/features/storage/types.ts";
import {formatBytes} from "@/lib/format.ts";
import {QuotaDialog} from "@/features/storage/components/QuotaDialog.tsx";
import {SectionSpinner} from "@/features/shared/PageSpinner.tsx";

const UsageBar = ({used, quota}: { used: number; quota: number }) => {
    const percent = quota > 0 ? Math.min(100, Math.round(used / quota * 100)) : 100;
    return (
        <Stack gap="1" minW="40">
            <Text fontSize="xs">{formatBytes(used)} of {formatBytes(quota)}</Text>
            <Progress.Root size="xs" value={percent} colorPalette={percent >= 100 ? "red" : percent >= 80 ? "orange" : "brand"}>
                <Progress.Track><Progress.Range/></Progress.Track>
            </Progress.Root>
        </Stack>
    );
};

export const UserStorageTable = ({defaultQuota}: { defaultQuota: number }) => {
    const {data: users} = useUserStorage();
    const [editing, setEditing] = useState<UserStorage | null>(null);
    return (
        <Stack gap="2">
            <Text textStyle="hint">
                A shared backup counts in full for every user who keeps the item, and for the last user who dropped it
                until it is deleted. Uploaded images count too.
            </Text>
            {!users ? <SectionSpinner/> : (
                <Table.ScrollArea maxW="full" bg="bg.panel" borderRadius="l3">
                    <Table.Root size="sm">
                        <Table.Header>
                            <Table.Row>
                                <Table.ColumnHeader>User</Table.ColumnHeader>
                                <Table.ColumnHeader>Uploads</Table.ColumnHeader>
                                <Table.ColumnHeader>Kept backups</Table.ColumnHeader>
                                <Table.ColumnHeader title="Backups the user stopped keeping last; they count until deleted">
                                    Dropped
                                </Table.ColumnHeader>
                                <Table.ColumnHeader>Images</Table.ColumnHeader>
                                <Table.ColumnHeader>Quota</Table.ColumnHeader>
                                <Table.ColumnHeader/>
                            </Table.Row>
                        </Table.Header>
                        <Table.Body>
                            {users?.map(user => (
                                <Table.Row key={user.user_id}>
                                    <Table.Cell>{user.name}</Table.Cell>
                                    <Table.Cell>{formatBytes(user.upload_bytes)}</Table.Cell>
                                    <Table.Cell>{formatBytes(user.kept_bytes)}</Table.Cell>
                                    <Table.Cell>{formatBytes(user.dropped_bytes)}</Table.Cell>
                                    <Table.Cell>{formatBytes(user.media_bytes)}</Table.Cell>
                                    <Table.Cell>
                                        <HStack>
                                            <UsageBar used={user.upload_bytes + user.kept_bytes + user.dropped_bytes
                                                + user.media_bytes}
                                                      quota={user.quota_bytes}/>
                                            {user.custom_quota && <Badge size="sm">custom</Badge>}
                                        </HStack>
                                    </Table.Cell>
                                    <Table.Cell textAlign="end">
                                        <IconButton aria-label="Edit quota" size="xs" variant="ghost"
                                                    onClick={() => setEditing(user)}><FiEdit2/></IconButton>
                                    </Table.Cell>
                                </Table.Row>
                            ))}
                        </Table.Body>
                    </Table.Root>
                </Table.ScrollArea>
            )}
            {editing && <QuotaDialog user={editing} defaultQuota={defaultQuota} onClose={() => setEditing(null)}/>}
        </Stack>
    );
};

export default UserStorageTable;
