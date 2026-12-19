import {AspectRatio, Button, chakra, Center, Text, VStack} from "@chakra-ui/react";
import {useState} from "react";
import {FiPlay} from "react-icons/fi";

export const EmbedFrame = ({url, title}: { url: string; title: string }) => {
    const [loaded, setLoaded] = useState(false);
    const host = new URL(url).hostname.replace(/^www\./, "");
    return (
        <AspectRatio ratio={16 / 9}>
            {loaded ? (
                <chakra.iframe src={url} title={title} allowFullScreen border="0" borderRadius="lg"/>
            ) : (
                <Center bg="bg.muted" borderRadius="lg" borderWidth="1px">
                    <VStack gap="2">
                        <Button size="sm" variant="solid" colorPalette="brand" onClick={() => setLoaded(true)}>
                            <FiPlay/> Play {title}
                        </Button>
                        <Text fontSize="xs" color="fg.muted">Loads the player from {host}</Text>
                    </VStack>
                </Center>
            )}
        </AspectRatio>
    );
};

export default EmbedFrame;
