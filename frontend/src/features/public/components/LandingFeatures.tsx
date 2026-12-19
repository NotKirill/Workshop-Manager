import {Box, Code, Heading, HStack, SimpleGrid, Stack, Text} from "@chakra-ui/react";
import {FiEdit, FiHardDrive, FiLink, FiPlus, FiSearch, FiUpload} from "react-icons/fi";
import type {ReactNode} from "react";

const FEATURES: { icon: ReactNode; title: string; text: ReactNode }[] = [
    {
        icon: <FiPlus/>,
        title: "Add from the Steam Workshop",
        text: "Paste links or IDs, up to 500 at once. The mods they need can come along in the same step.",
    },
    {
        icon: <FiEdit/>,
        title: "Your own notes",
        text: "Rename mods, rewrite descriptions, write notes, rate them and sort them with tags and groups per game.",
    },
    {
        icon: <FiLink/>,
        title: "How mods relate",
        text: "Mark what a mod needs, what it belongs to and what it can replace.",
    },
    {
        icon: <FiHardDrive/>,
        title: "Copies of the files",
        text: "Back up mod files, also after each update, and go back to the version that worked. Details and " +
            "pictures stay even if the author removes the mod.",
    },
    {
        icon: <FiUpload/>,
        title: "Mods from anywhere",
        text: "Upload mods that aren't published anywhere and keep them next to the rest.",
    },
    {
        icon: <FiSearch/>,
        title: "Find things quickly",
        text: <>Search with short filters, for example <Code size="sm">tag:maps rating:&gt;=8</Code>.</>,
    },
];

export const LandingFeatures = () => (
    <SimpleGrid columns={{base: 1, sm: 2, lg: 3}} gap="4">
        {FEATURES.map(feature => (
            <Stack key={feature.title} gap="2" p="5" rounded="lg" bg="bg.panel" borderWidth="1px">
                <HStack gap="3">
                    <Box color="brand.fg" fontSize="xl">{feature.icon}</Box>
                    <Heading as="h3" size="sm">{feature.title}</Heading>
                </HStack>
                <Text color="fg.muted" fontSize="sm">{feature.text}</Text>
            </Stack>
        ))}
    </SimpleGrid>
);
