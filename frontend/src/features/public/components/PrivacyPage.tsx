import {Box, Container, Heading, HStack, Link as ChakraLink, List, Stack, Text} from "@chakra-ui/react";
import {Link as RouterLink} from "react-router";
import {FiArchive} from "react-icons/fi";
import type {ReactNode} from "react";

const Section = ({title, children}: { title: string; children: ReactNode }) => (
    <Stack gap="2">
        <Heading size="md">{title}</Heading>
        {children}
    </Stack>
);

export const PrivacyPage = () => (
    <Box minH="100vh" bg="bg.subtle" py={{base: "6", md: "12"}} px="4">
        <Container maxW="2xl" bg="bg.panel" boxShadow="md" rounded="lg" p={{base: "6", md: "10"}}>
            <Stack gap="6">
                <HStack color="brand.fg"><FiArchive size={26}/><Heading>Privacy</Heading></HStack>

                <Section title="What is stored about you">
                    <List.Root ps="5" gap="1">
                        <List.Item>
                            Your display name and the ways you sign in: a username and a Steam ID, whichever you
                            add.
                        </List.Item>
                        <List.Item>Your password as a one-way hash. Nobody can read the password itself.</List.Item>
                        <List.Item>
                            Your library: the items you add, your notes, titles, tags, groups, ratings and links between
                            items, and the files and images you upload.
                        </List.Item>
                        <List.Item>
                            For every signed-in device: the IP address and the browser name it signed in from. They are
                            kept until 30 days after that session ends.
                        </List.Item>
                    </List.Root>
                </Section>

                <Section title="What is not stored">
                    <Text>
                        No real name or payment details. There is no tracking, no advertising and no analytics
                        service. Item details come from the public Steam Workshop.
                    </Text>
                </Section>

                <Section title="Who can see it">
                    <Text>
                        Your library is visible only to you. Administrators of this server can see your account (name,
                        sign-in methods, permissions, number of items) to manage it. Backups of Steam items are shared
                        between the users who keep the same item; your own uploads are not.
                    </Text>
                </Section>

                <Section title="Deleting your data">
                    <Text>
                        Delete your account in your profile at any time. This removes your account, your library, your
                        uploads and your sessions (with their IP addresses). Shared backups of Steam items stay while
                        other users still keep them. Administrators' accounts are deleted by another administrator.
                    </Text>
                </Section>

                <ChakraLink asChild alignSelf="start" colorPalette="brand">
                    <RouterLink to="/">Home</RouterLink>
                </ChakraLink>
            </Stack>
        </Container>
    </Box>
);

export default PrivacyPage;
