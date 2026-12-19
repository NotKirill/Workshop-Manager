import {Heading, Stack, Tabs} from "@chakra-ui/react";
import type {ReactNode} from "react";
import {useStorageOverview} from "@/features/storage/queries.ts";
import {StorageSummary} from "@/features/storage/components/StorageSummary.tsx";
import {UserStorageTable} from "@/features/storage/components/UserStorageTable.tsx";
import {BiggestItemsTable} from "@/features/storage/components/BiggestItemsTable.tsx";
import {GameStorageTable} from "@/features/storage/components/GameStorageTable.tsx";
import {CleanupPanel} from "@/features/storage/components/CleanupPanel.tsx";
import {SectionSpinner} from "@/features/shared/PageSpinner.tsx";

const Section = ({title, children}: { title: string; children: ReactNode }) => (
    <Stack gap="2">
        <Heading size="sm">{title}</Heading>
        {children}
    </Stack>
);

export const AdminStoragePage = () => {
    const {data: overview} = useStorageOverview();
    return (
        <Stack gap="4">
            <Heading size="lg">Storage</Heading>
            <Tabs.Root defaultValue="overview" variant="line" lazyMount>
                <Tabs.List>
                    <Tabs.Trigger value="overview">Overview</Tabs.Trigger>
                    <Tabs.Trigger value="cleanup">Clean up</Tabs.Trigger>
                </Tabs.List>
                <Tabs.Content value="overview">
                    {!overview ? <SectionSpinner/> : (
                        <Stack gap="6">
                            <StorageSummary overview={overview}/>
                            <Section title="Users">
                                <UserStorageTable defaultQuota={overview.default_quota_bytes}/>
                            </Section>
                            <Section title="Biggest items"><BiggestItemsTable/></Section>
                            <Section title="Games"><GameStorageTable/></Section>
                        </Stack>
                    )}
                </Tabs.Content>
                <Tabs.Content value="cleanup">
                    <Section title="Delete backups by filter"><CleanupPanel/></Section>
                </Tabs.Content>
            </Tabs.Root>
        </Stack>
    );
};

export default AdminStoragePage;
