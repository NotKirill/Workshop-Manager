import {Table, Text} from "@chakra-ui/react";
import {SectionSpinner} from "@/features/shared/PageSpinner.tsx";
import {useGameStorage} from "@/features/storage/queries.ts";
import {formatBytes} from "@/lib/format.ts";

export const GameStorageTable = () => {
    const {data: games} = useGameStorage();
    if (!games) return <SectionSpinner/>;
    if (games.length === 0) return <Text textStyle="hint">No backups yet.</Text>;
    return (
        <Table.ScrollArea maxW="full" bg="bg.panel" borderRadius="l3">
            <Table.Root size="sm">
                <Table.Body>
                    {games.map(game => (
                        <Table.Row key={game.game_id}>
                            <Table.Cell>{game.name ?? `#${game.game_id}`}</Table.Cell>
                            <Table.Cell>{formatBytes(game.bytes)}</Table.Cell>
                            <Table.Cell>{game.items} item(s)</Table.Cell>
                        </Table.Row>
                    ))}
                </Table.Body>
            </Table.Root>
        </Table.ScrollArea>
    );
};

export default GameStorageTable;
