import {Table} from "@chakra-ui/react";
import {useGameStorage} from "@/features/storage/queries.ts";
import {formatBytes} from "@/lib/format.ts";

export const GameStorageTable = () => {
    const {data: games} = useGameStorage();
    if (!games?.length) return null;
    return (
        <Table.ScrollArea maxW="full">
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
