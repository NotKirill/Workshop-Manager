import {HStack, IconButton, Stack, Tabs, Text, Textarea} from "@chakra-ui/react";
import {type KeyboardEvent, type ReactNode, useRef} from "react";
import {
    LuBold,
    LuCode,
    LuHeading,
    LuItalic,
    LuLink,
    LuList,
    LuListOrdered,
    LuQuote,
    LuStrikethrough,
} from "react-icons/lu";
import type {MarkupFormat} from "@/lib/markup.ts";
import {MarkupView} from "@/features/shared/markup/MarkupView.tsx";

interface Edit {
    from: number;
    to: number;
    text: string;
    selectFrom: number;
    selectTo: number;
}

type Transform = (value: string, start: number, end: number) => Edit;

const wrap = (before: string, after: string, placeholder: string): Transform => (value, start, end) => {
    const inner = value.slice(start, end) || placeholder;
    return {
        from: start, to: end, text: before + inner + after,
        selectFrom: before.length, selectTo: before.length + inner.length,
    };
};

const prefixLines = (prefix: (index: number) => string): Transform => (value, start, end) => {
    const from = value.lastIndexOf("\n", start - 1) + 1;
    const lines = value.slice(from, end).split("\n");
    const text = lines.map((line, index) => prefix(index) + line).join("\n");
    return {from, to: end, text, selectFrom: text.length, selectTo: text.length};
};

const bbList = (tag: string): Transform => (value, start, end) => {
    const entries = (value.slice(start, end) || "item").split("\n").map(line => `[*]${line}`).join("\n");
    const text = `[${tag}]\n${entries}\n[/${tag}]`;
    return {from: start, to: end, text, selectFrom: text.length, selectTo: text.length};
};

const markdownCode: Transform = (value, start, end) =>
    value.slice(start, end).includes("\n") ? wrap("```\n", "\n```", "")(value, start, end)
        : wrap("`", "`", "code")(value, start, end);

interface Action {
    label: string;
    icon: ReactNode;
    key?: string;
    transform: Transform;
}

const ACTIONS: Record<MarkupFormat, Action[]> = {
    markdown: [
        {label: "Bold", icon: <LuBold/>, key: "b", transform: wrap("**", "**", "bold text")},
        {label: "Italic", icon: <LuItalic/>, key: "i", transform: wrap("_", "_", "italic text")},
        {label: "Strikethrough", icon: <LuStrikethrough/>, transform: wrap("~~", "~~", "text")},
        {label: "Heading", icon: <LuHeading/>, transform: prefixLines(() => "## ")},
        {label: "Link", icon: <LuLink/>, key: "k", transform: wrap("[", "](https://)", "link text")},
        {label: "List", icon: <LuList/>, transform: prefixLines(() => "- ")},
        {label: "Numbered list", icon: <LuListOrdered/>, transform: prefixLines(index => `${index + 1}. `)},
        {label: "Quote", icon: <LuQuote/>, transform: prefixLines(() => "> ")},
        {label: "Code", icon: <LuCode/>, transform: markdownCode},
    ],
    bbcode: [
        {label: "Bold", icon: <LuBold/>, key: "b", transform: wrap("[b]", "[/b]", "bold text")},
        {label: "Italic", icon: <LuItalic/>, key: "i", transform: wrap("[i]", "[/i]", "italic text")},
        {label: "Strikethrough", icon: <LuStrikethrough/>, transform: wrap("[strike]", "[/strike]", "text")},
        {label: "Heading", icon: <LuHeading/>, transform: wrap("[h2]", "[/h2]", "Heading")},
        {label: "Link", icon: <LuLink/>, key: "k", transform: wrap("[url=https://]", "[/url]", "link text")},
        {label: "List", icon: <LuList/>, transform: bbList("list")},
        {label: "Numbered list", icon: <LuListOrdered/>, transform: bbList("olist")},
        {label: "Quote", icon: <LuQuote/>, transform: wrap("[quote]", "[/quote]", "quote")},
        {label: "Code", icon: <LuCode/>, transform: wrap("[code]", "[/code]", "code")},
    ],
};

const HINTS: Record<MarkupFormat, string> = {
    markdown: "Markdown: **bold**, _italic_, [link](https://…), - list, > quote",
    bbcode: "Steam BBCode: [b]bold[/b], [i]italic[/i], [url=https://…]link[/url], [list][*]item[/list]",
};

const modifierKey = (event: KeyboardEvent) => event.ctrlKey || event.metaKey;

interface MarkupEditorProps {
    value: string;
    onChange: (value: string) => void;
    format: MarkupFormat;
    rows?: number;
    placeholder?: string;
    imageHosts?: string[];
}

export const MarkupEditor = ({value, onChange, format, rows = 6, placeholder, imageHosts}: MarkupEditorProps) => {
    const textarea = useRef<HTMLTextAreaElement>(null);
    const actions = ACTIONS[format];

    const run = (transform: Transform) => {
        const element = textarea.current;
        if (!element) return;
        const edit = transform(element.value, element.selectionStart, element.selectionEnd);
        element.focus();
        element.setSelectionRange(edit.from, edit.to);
        const select = () => element.setSelectionRange(edit.from + edit.selectFrom, edit.from + edit.selectTo);
        if (document.execCommand("insertText", false, edit.text)) {
            select();
        } else {
            onChange(element.value.slice(0, edit.from) + edit.text + element.value.slice(edit.to));
            setTimeout(select);
        }
    };

    const onKeyDown = (event: KeyboardEvent<HTMLTextAreaElement>) => {
        if (!modifierKey(event) || event.shiftKey || event.altKey) return;
        const action = actions.find(candidate => candidate.key === event.key.toLowerCase());
        if (action) {
            event.preventDefault();
            run(action.transform);
        }
    };

    return (
        <Tabs.Root defaultValue="write" size="sm" variant="line" lazyMount unmountOnExit w="full">
            <Tabs.List>
                <Tabs.Trigger value="write">Write</Tabs.Trigger>
                <Tabs.Trigger value="preview">Preview</Tabs.Trigger>
            </Tabs.List>
            <Tabs.Content value="write" pt="1">
                <Stack gap="1">
                    <HStack gap="0" wrap="wrap" aria-label="Formatting" role="toolbar">
                        {actions.map(action => (
                            <IconButton key={action.label} size="xs" variant="ghost"
                                        aria-label={action.label}
                                        title={action.key ? `${action.label} (Ctrl+${action.key.toUpperCase()})` : action.label}
                                        onClick={() => run(action.transform)}>
                                {action.icon}
                            </IconButton>
                        ))}
                    </HStack>
                    <Textarea ref={textarea} rows={rows} value={value} placeholder={placeholder}
                              onChange={event => onChange(event.target.value)} onKeyDown={onKeyDown}
                              spellCheck fontFamily="mono" fontSize="sm" resize="vertical"/>
                    <Text fontSize="xs" color="fg.muted">{HINTS[format]}</Text>
                </Stack>
            </Tabs.Content>
            <Tabs.Content value="preview" pt="2">
                <Stack minH="24" borderWidth="1px" borderRadius="md" p="3">
                    <MarkupView text={value} format={format} imageHosts={imageHosts} emptyText="Nothing to preview"/>
                </Stack>
            </Tabs.Content>
        </Tabs.Root>
    );
};

export default MarkupEditor;
