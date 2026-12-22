import {Center, Heading, HStack, Link as ChakraLink, Stack, Text, VStack} from "@chakra-ui/react";
import {Link as RouterLink} from "react-router";
import {FiArchive} from "react-icons/fi";
import type {ReactNode} from "react";

export const AuthCard = ({title, description, maxW = "md", children}: {
    title: string;
    description?: ReactNode;
    maxW?: "md" | "xl";
    children: ReactNode;
}) => (
    <Center minH="100vh" bg="bg.subtle" p="4">
        <Stack boxShadow="md" maxW={maxW} w="full" p={{base: "6", md: "12"}} rounded="lg" bg="bg.panel">
            <VStack gap="4" align="stretch">
                <VStack align="stretch" textAlign="left" gap="1">
                    <HStack color="brand.fg">
                        <ChakraLink asChild color="brand.fg" aria-label="Workshop Manager start page">
                            <RouterLink to="/"><FiArchive size={26}/></RouterLink>
                        </ChakraLink>
                        <Heading>{title}</Heading>
                    </HStack>
                    {description && <Text color="fg.muted">{description}</Text>}
                </VStack>
                {children}
            </VStack>
        </Stack>
    </Center>
);
