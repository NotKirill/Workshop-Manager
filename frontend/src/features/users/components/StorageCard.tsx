import {Card, Heading, Progress, Stack, Text} from "@chakra-ui/react";
import {useMyStorage} from "@/features/users/queries.ts";
import {formatBytes} from "@/lib/format.ts";

export const StorageCard = () => {
    const {data} = useMyStorage();
    if (!data) return null;
    const percent = data.quota_bytes > 0 ? Math.min(100, Math.round(data.used_bytes / data.quota_bytes * 100)) : 100;
    return (
        <Card.Root>
            <Card.Body gap="3">
                <Heading size="md">Storage</Heading>
                <Stack gap="1">
                    <Text>{formatBytes(data.used_bytes)} of {formatBytes(data.quota_bytes)} used</Text>
                    <Progress.Root value={percent} colorPalette={percent >= 100 ? "red" : percent >= 80 ? "orange" : "brand"}>
                        <Progress.Track><Progress.Range/></Progress.Track>
                    </Progress.Root>
                </Stack>
                <Text textStyle="hint">
                    Your uploaded backups: {formatBytes(data.upload_bytes)}. Your images:{" "}
                    {formatBytes(data.media_bytes)}. Shared backups of the items you keep:{" "}
                    {formatBytes(data.kept_bytes)} (a shared backup counts in full for everyone who keeps it).
                    {data.dropped_bytes > 0 && <> Backups you stopped keeping, until they are deleted:{" "}
                        {formatBytes(data.dropped_bytes)}.</>}
                    {" "}When the storage is full, new backups and images are refused; nothing is deleted.
                </Text>
            </Card.Body>
        </Card.Root>
    );
};

export default StorageCard;
