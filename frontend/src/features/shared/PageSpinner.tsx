import {Center, Spinner, Text, VStack} from "@chakra-ui/react";

export const PageSpinner = ({text}: { text?: string }) => (
    <Center minH="100vh" bg="bg.subtle">
        <VStack><Spinner/>{text && <Text>{text}</Text>}</VStack>
    </Center>
);

export const SectionSpinner = () => (
    <Center py="10"><Spinner/></Center>
);

export default PageSpinner;
