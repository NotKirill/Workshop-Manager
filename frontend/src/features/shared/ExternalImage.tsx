import {Button, Image} from "@chakra-ui/react";
import {useState} from "react";
import {FiImage} from "react-icons/fi";

interface ExternalImageProps {
    src: string;
    alt?: string;
    trustedHosts: string[];
}

export const ExternalImage = ({src, alt, trustedHosts}: ExternalImageProps) => {
    const [shown, setShown] = useState(false);
    const host = new URL(src).hostname;
    if (shown || trustedHosts.includes(host)) {
        return <Image src={src} alt={alt ?? ""} maxW="100%" my="2" borderRadius="md" loading="lazy"/>;
    }
    return (
        // ([url][img]…[/img][/url]): the click only reveals
        <Button size="xs" variant="outline" my="1" title={src} onClick={event => {
            event.preventDefault();
            event.stopPropagation();
            setShown(true);
        }}>
            <FiImage/> Show image from {host}
        </Button>
    );
};

export default ExternalImage;
