import {Heading, SimpleGrid, Stack, Text} from "@chakra-ui/react";
import type {PublicStats} from "@/features/public/types.ts";
import {formatBytes, formatNumber} from "@/lib/format.ts";

const MIN_TILES = 3;

// The server rounds down and sends null below 10
const countText = (value: number) => value < 100 ? formatNumber(value) : `${formatNumber(value)}+`;

const Tile = ({label, value}: { label: string; value: string }) => (
    <Stack gap="0" p="4" rounded="lg" bg="bg.panel" borderWidth="1px">
        <Text fontSize="2xl" fontWeight="bold">{value}</Text>
        <Text color="fg.muted" fontSize="sm">{label}</Text>
    </Stack>
);

export const LandingStats = ({stats}: { stats: PublicStats }) => {
    const tiles = [
        {label: "Users", value: stats.users === null ? null : countText(stats.users)},
        {label: "Mods tracked", value: stats.items === null ? null : countText(stats.items)},
        {label: "Mods in libraries", value: stats.library_entries === null ? null : countText(stats.library_entries)},
        {label: "Games", value: stats.games === null ? null : countText(stats.games)},
        {label: "Backups stored", value: stats.backup_bytes === null ? null : `${formatBytes(stats.backup_bytes)}+`},
    ].filter((tile): tile is { label: string; value: string } => tile.value !== null);
    if (tiles.length < MIN_TILES) {
        return null;
    }
    return (
        <Stack gap="4">
            <Heading as="h2" size="lg">This server</Heading>
            <SimpleGrid columns={{base: 2, md: tiles.length}} gap="3">
                {tiles.map(tile => <Tile key={tile.label} label={tile.label} value={tile.value}/>)}
            </SimpleGrid>
            <Text textStyle="hint">Counted once an hour</Text>
        </Stack>
    );
};
