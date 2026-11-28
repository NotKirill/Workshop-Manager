import {Heading, Stack} from "@chakra-ui/react";
import type {ReactNode} from "react";
import {useStorageOverview} from "@/features/storage/queries.ts";
import {StorageSummary} from "@/features/storage/components/StorageSummary.tsx";
import {UserStorageTable} from "@/features/storage/components/UserStorageTable.tsx";
import {BiggestItemsTable} from "@/features/storage/components/BiggestItemsTable.tsx";
import {GameStorageTable} from "@/features/storage/components/GameStorageTable.tsx";
import {CleanupPanel} from "@/features/storage/components/CleanupPanel.tsx";

const Section = ({title, children}: { title: string; children: ReactNode }) => (
    <Stack gap="2">
        <Heading size="sm">{title}</Heading>
        {children}
    </Stack>
);

export const AdminStoragePage = () => {
    const {data: overview} = useStorageOverview();
    return (
        <Stack gap="6">
            <Heading size="lg">Storage</Heading>
            {overview && <StorageSummary overview={overview}/>}
            {overview && (
                <Section title="Users">
                    <UserStorageTable defaultQuota={overview.default_quota_bytes}/>
                </Section>
            )}
            <Section title="Biggest items"><BiggestItemsTable/></Section>
            <Section title="Games"><GameStorageTable/></Section>
            <Section title="Delete backups by filter"><CleanupPanel/></Section>
        </Stack>
    );
};

export default AdminStoragePage;
