import {Box, Button, Container, Flex, Heading, HStack, Image, Link as ChakraLink, Stack, Text} from "@chakra-ui/react";
import {Link as RouterLink} from "react-router";
import {FiArchive} from "react-icons/fi";
import type {ReactNode} from "react";
import {ColorModeButton} from "@/components/ui/chakra/color-mode.tsx";
import {useAppSelector} from "@/app/hooks.ts";
import type {PublicInfo} from "@/features/public/types.ts";
import {LandingFeatures} from "@/features/public/components/LandingFeatures.tsx";
import {LandingStats} from "@/features/public/components/LandingStats.tsx";
import {usePublicStats} from "@/features/public/queries.ts";

const SOURCE_URL = "https://github.com/NotKirill/workshop-manager";

const STEPS = [
    {title: "Add", text: "Paste Workshop links or upload your own files."},
    {title: "Organize", text: "Tag, group, rate and describe them your way."},
    {title: "Keep", text: "Back up the files and keep every detail, whatever happens to the original."},
];

const Actions = ({info, size}: { info: PublicInfo; size: "sm" | "lg" }) => {
    const signedIn = useAppSelector(state => state.auth.isAuthenticated);
    if (signedIn) {
        return <Button asChild colorPalette="brand" size={size}><RouterLink to="/library">Open library</RouterLink></Button>;
    }
    const buttons = (
        <HStack gap="2">
            {info.registration !== "CLOSED" && (
                <Button asChild colorPalette="brand" size={size}><RouterLink to="/register">Create account</RouterLink></Button>
            )}
            <Button asChild variant="outline" size={size}><RouterLink to="/login">Sign in</RouterLink></Button>
        </HStack>
    );
    if (size === "sm" || info.registration !== "APPROVAL") {
        return buttons;
    }
    return (
        <Stack gap="3">
            <Text textStyle="hint">New accounts are approved by an administrator.</Text>
            {buttons}
        </Stack>
    );
};

const Section = ({title, children}: { title: string; children: ReactNode }) => (
    <Stack gap="4">
        <Heading size="lg">{title}</Heading>
        {children}
    </Stack>
);

export const LandingPage = ({info}: { info: PublicInfo }) => {
    const {data: stats} = usePublicStats(info.stats);
    return (
        <Flex direction="column" minH="100vh" bg="bg.subtle">
            <Box as="header" borderBottomWidth="1px" bg="bg.panel">
                <Container maxW="6xl" py="2">
                    <Flex align="center" justify="space-between" gap="2">
                        <HStack gap="2" color="brand.fg">
                            <FiArchive size={22}/>
                            <Text fontWeight="bold" fontSize="lg" color="fg" hideBelow="sm">Workshop Manager</Text>
                        </HStack>
                        <HStack gap="2">
                            <ColorModeButton/>
                            <Actions info={info} size="sm"/>
                        </HStack>
                    </Flex>
                </Container>
            </Box>

            <Box as="main" flex="1">
                <Container maxW="6xl" py={{base: "10", md: "16"}}>
                    <Stack gap={{base: "12", md: "16"}}>
                        <Stack gap="5" maxW="2xl">
                            <Heading size={{base: "3xl", md: "4xl"}}>A library for your game mods</Heading>
                            <Text fontSize="lg" color="fg.muted">
                                Workshop Manager keeps track of the mods you use, what you think of them and copies of
                                their files. Mods come from the Steam Workshop or from your own computer.
                            </Text>
                            <Box><Actions info={info} size="lg"/></Box>
                        </Stack>

                        <Section title="What you can do">
                            <LandingFeatures/>
                        </Section>

                        <Section title="How it works">
                            <Stack direction={{base: "column", md: "row"}} gap="4">
                                {STEPS.map((step, index) => (
                                    <HStack key={step.title} flex="1" align="start" gap="3">
                                        <Flex boxSize="8" flexShrink={0} align="center" justify="center" rounded="full"
                                              bg="brand.subtle" color="brand.fg" fontWeight="bold">{index + 1}</Flex>
                                        <Stack gap="0">
                                            <Text fontWeight="semibold">{step.title}</Text>
                                            <Text color="fg.muted" fontSize="sm">{step.text}</Text>
                                        </Stack>
                                    </HStack>
                                ))}
                            </Stack>
                        </Section>

                        <Section title="What it looks like">
                            <Stack as="figure" gap="2">
                                <Image src="/images/library.webp" htmlWidth="1440" htmlHeight="900" w="full" h="auto"
                                       loading="lazy" rounded="lg" borderWidth="1px" boxShadow="md"
                                       alt="The library with one game picked: its groups and tags next to the items"/>
                                <Text as="figcaption" textStyle="hint">
                                    One game picked in a library: its groups and tags on the left, the items with their
                                    ratings and tags on the right.
                                </Text>
                            </Stack>
                        </Section>

                        {stats && (

                            <Section title="This server">

                                <LandingStats stats={stats}/>

                            </Section>

                        )}
                    </Stack>
                </Container>
            </Box>

            <Box as="footer" borderTopWidth="1px" bg="bg.panel">
                <Container maxW="6xl" py="4">
                    <Flex gap="4" wrap="wrap" fontSize="sm" color="fg.muted" justify="space-between">
                        <HStack gap="4" wrap="wrap">
                            <ChakraLink href={SOURCE_URL} target="_blank" rel="noopener noreferrer">Source code</ChakraLink>
                            <Text>MIT license</Text>
                            <ChakraLink asChild><RouterLink to="/privacy">Privacy</RouterLink></ChakraLink>
                        </HStack>
                        {info.contact && <Text overflowWrap="anywhere">Contact: {info.contact}</Text>}
                    </Flex>
                </Container>
            </Box>
        </Flex>
    );
};

export default LandingPage;
