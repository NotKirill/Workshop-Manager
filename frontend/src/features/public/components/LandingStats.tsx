import {SimpleGrid, Stack, Text} from "@chakra-ui/react";
import type {PublicStats} from "@/features/public/types.ts";
import {formatBytes, formatNumber} from "@/lib/format.ts";

const countText = (value: number | null) => {
    if (value === null) {
        return "under 10";
    }
    return value < 100 ? formatNumber(value) : `${formatNumber(value)}+`;
};
const bytesText = (value: number | null) => value === null ? "none" : `${formatBytes(value)}+`;

const Tile = ({label, value}: { label: string; value: string }) => (
    <Stack gap="0" p="4" rounded="lg" bg="bg.panel" borderWidth="1px">
        <Text fontSize="2xl" fontWeight="bold">{value}</Text>
        <Text color="fg.muted" fontSize="sm">{label}</Text>
    </Stack>
);

export const LandingStats = ({stats}: { stats: PublicStats }) => {
    return (
        <Stack gap="3">
            <SimpleGrid columns={{base: 2, md: 5}} gap="3">
                <Tile label="Users" value={countText(stats.users)}/>
                <Tile label="Mods tracked" value={countText(stats.items)}/>
                <Tile label="Mods in libraries" value={countText(stats.library_entries)}/>
                <Tile label="Games" value={countText(stats.games)}/>
                <Tile label="Backups stored" value={bytesText(stats.backup_bytes)}/>
            </SimpleGrid>
            <Text textStyle="hint">On this server. Counted once an hour</Text>
        </Stack>
    );
};
