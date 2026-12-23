import {Text} from "@chakra-ui/react";
import {lazy, Suspense} from "react";
import type {MarkupFormat} from "@/lib/markup.ts";
import {BBCodeView} from "@/features/shared/markup/BBCodeView.tsx";

const PlainText = ({text}: { text: string }) => <Text whiteSpace="pre-wrap">{text}</Text>;

// Markdown parsing is the bigger part of the bundle
const MarkdownView = lazy(() => import("@/features/shared/markup/MarkdownView.tsx")
    .catch(() => ({default: PlainText})));

interface MarkupViewProps {
    text: string | null | undefined;
    format: MarkupFormat;
    imageHosts?: string[];
    emptyText?: string;
}

export const MarkupView = ({text, format, imageHosts = [], emptyText = "No description"}: MarkupViewProps) => {
    if (!text) {
        return <Text color="fg.muted">{emptyText}</Text>;
    }
    if (format === "bbcode") {
        return <BBCodeView text={text} imageHosts={imageHosts}/>;
    }
    return (
        <Suspense fallback={<PlainText text={text}/>}>
            <MarkdownView text={text} imageHosts={imageHosts}/>
        </Suspense>
    );
};

export default MarkupView;
