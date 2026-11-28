import {Badge, Box, HStack, SimpleGrid, Text} from "@chakra-ui/react";
import type {StorageOverview} from "@/features/storage/types.ts";
import {formatBytes} from "@/lib/format.ts";

const StatBox = ({label, bytes, hint}: { label: string; bytes: number; hint: string }) => (
    <Box borderWidth="1px" borderRadius="md" p="3">
        <Text textStyle="hint">{label}</Text>
        <Text fontSize="xl" fontWeight="semibold">{formatBytes(bytes)}</Text>
        <Text textStyle="hint" fontSize="xs">{hint}</Text>
    </Box>
);

export const StorageSummary = ({overview}: { overview: StorageOverview }) => (
    <>
        <SimpleGrid columns={{base: 2, md: 4}} gap="3">
            <StatBox label="Shared backups" bytes={overview.shared_backup_bytes} hint="Downloaded from the source"/>
            <StatBox label="Uploaded backups" bytes={overview.upload_bytes} hint="Files users uploaded"/>
            <StatBox label="Source images" bytes={overview.source_media_bytes} hint="Previews copied from the source"/>
            <StatBox label="Own images" bytes={overview.own_media_bytes} hint="Images users uploaded"/>
        </SimpleGrid>
        <HStack fontSize="sm" gap="4" wrap="wrap">
            <HStack>Automatic backups {overview.auto_backup_enabled
                ? <Badge colorPalette="green">on</Badge> : <Badge colorPalette="orange">off</Badge>}</HStack>
            <Text>Largest backup: {formatBytes(overview.max_backup_size_bytes)}</Text>
            <Text>Default quota: {formatBytes(overview.default_quota_bytes)}</Text>
            <Text>
                Waiting for deletion: {overview.orphaned_items} item(s) nobody keeps (deleted {overview.orphan_grace_days} days
                after the last user stopped keeping them)
            </Text>
            <Text color="fg.muted">Trends are in Grafana. Settings live in application.content.</Text>
        </HStack>
    </>
);

export default StorageSummary;
