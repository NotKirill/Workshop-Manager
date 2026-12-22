import {Badge, Table, Text} from "@chakra-ui/react";
import {SectionSpinner} from "@/features/shared/PageSpinner.tsx";
import {useItemStorage} from "@/features/storage/queries.ts";
import {formatBytes} from "@/lib/format.ts";
import {ItemStorageActions} from "@/features/storage/components/ItemStorageActions.tsx";

export const BiggestItemsTable = () => {
    const {data: items} = useItemStorage();
    if (!items) return <SectionSpinner/>;
    if (items.length === 0) return <Text textStyle="hint">No backups yet.</Text>;
    return (
        <Table.ScrollArea maxW="full" bg="bg.panel" borderRadius="l3">
            <Table.Root size="sm">
                <Table.Header>
                    <Table.Row>
                        <Table.ColumnHeader>Item</Table.ColumnHeader>
                        <Table.ColumnHeader>Game</Table.ColumnHeader>
                        <Table.ColumnHeader>Backups</Table.ColumnHeader>
                        <Table.ColumnHeader>Revisions</Table.ColumnHeader>
                        <Table.ColumnHeader>Users (keeping)</Table.ColumnHeader>
                        <Table.ColumnHeader/>
                    </Table.Row>
                </Table.Header>
                <Table.Body>
                    {items?.map(item => (
                        <Table.Row key={item.internal_id}>
                            <Table.Cell maxW="xs" truncate title={item.title ?? ""}>
                                {item.title ?? `${item.modspace}:${item.original_id}`}
                            </Table.Cell>
                            <Table.Cell>{item.game_name ?? `#${item.game_id}`}</Table.Cell>
                            <Table.Cell>{formatBytes(item.bytes)}</Table.Cell>
                            <Table.Cell>{item.revisions}</Table.Cell>
                            <Table.Cell>
                                {item.users} ({item.keepers}){item.keepers === 0 && item.modspace !== "LOCAL" &&
                                <Badge ml="2" size="sm" colorPalette="orange"
                                       title="Deleted after the grace period unless someone keeps it again">nobody keeps</Badge>}
                            </Table.Cell>
                            <Table.Cell textAlign="end"><ItemStorageActions item={item}/></Table.Cell>
                        </Table.Row>
                    ))}
                </Table.Body>
            </Table.Root>
        </Table.ScrollArea>
    );
};

export default BiggestItemsTable;
