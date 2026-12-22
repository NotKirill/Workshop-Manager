import {Box, Code, Heading, Link, List, Separator, Table, Text} from "@chakra-ui/react";
import Markdown, {type Components} from "react-markdown";
import remarkGfm from "remark-gfm";
import {toSafeUrl} from "@/lib/markup.ts";
import {ExternalImage} from "@/features/shared/markup/ExternalImage.tsx";

// react-markdown ignores html
const components = (imageHosts: string[]): Components => ({
    h1: ({children}) => <Heading as="h3" size="xl" mt="4" mb="2">{children}</Heading>,
    h2: ({children}) => <Heading as="h4" size="lg" mt="3" mb="2">{children}</Heading>,
    h3: ({children}) => <Heading as="h5" size="md" mt="3" mb="1">{children}</Heading>,
    h4: ({children}) => <Heading as="h6" size="sm" mt="3" mb="1">{children}</Heading>,
    h5: ({children}) => <Heading as="h6" size="sm" mt="2" mb="1">{children}</Heading>,
    h6: ({children}) => <Heading as="h6" size="xs" mt="2" mb="1">{children}</Heading>,
    p: ({children}) => <Text mb="2">{children}</Text>,
    a: ({href, children}) => {
        const safe = toSafeUrl(href);
        if (!safe) return <span>{children}</span>;
        return (
            <Link href={safe} target="_blank" rel="noopener noreferrer nofollow" display="inline" color="brand.fg"
                  textDecoration="underline">
                {children}
            </Link>
        );
    },
    img: ({src, alt}) => {
        const safe = typeof src === "string" ? toSafeUrl(src) : null;
        return safe ? <ExternalImage src={safe} alt={alt} trustedHosts={imageHosts}/> : null;
    },
    ul: ({children}) => <List.Root ps="5" my="2">{children}</List.Root>,
    ol: ({children, start}) => (
        <List.Root as="ol" ps="5" my="2" listStyleType="decimal" {...(start ? {start} : {})}>{children}</List.Root>
    ),
    li: ({children}) => <List.Item>{children}</List.Item>,
    blockquote: ({children}) => (
        <Box borderStartWidth="3px" borderColor="border.emphasized" ps="3" my="2" color="fg.muted">{children}</Box>
    ),
    pre: ({children}) => (
        <Box as="pre" bg="bg.muted" p="2" my="2" borderRadius="md" fontSize="sm" whiteSpace="pre-wrap"
             css={{"& code": {bg: "transparent", p: 0}}}>
            {children}
        </Box>
    ),
    code: ({children}) => <Code>{children}</Code>,
    hr: () => <Separator my="3"/>,
    table: ({children}) => (
        <Table.ScrollArea maxW="full" my="2">
            <Table.Root size="sm" variant="outline">{children}</Table.Root>
        </Table.ScrollArea>
    ),
    thead: ({children}) => <Table.Header>{children}</Table.Header>,
    tbody: ({children}) => <Table.Body>{children}</Table.Body>,
    tr: ({children}) => <Table.Row>{children}</Table.Row>,
    th: ({children}) => <Table.ColumnHeader>{children}</Table.ColumnHeader>,
    td: ({children}) => <Table.Cell>{children}</Table.Cell>,
});

export const MarkdownView = ({text, imageHosts}: { text: string; imageHosts: string[] }) => (
    <Box lineHeight="tall" wordBreak="break-word">
        <Markdown remarkPlugins={[remarkGfm]} components={components(imageHosts)}>{text}</Markdown>
    </Box>
);

export default MarkdownView;
