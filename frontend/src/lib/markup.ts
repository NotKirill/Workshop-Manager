import {bbcodeToPlainText} from "@/lib/bbcodeParser.ts";

export type MarkupFormat = "bbcode" | "markdown";

const markdownToPlainText = (text: string): string =>
    text
        .replace(/```[^\n]*\n?/g, " ")
        .replace(/!\[([^\]]*)]\([^)]*\)/g, "$1")
        .replace(/\[([^\]]*)]\([^)]*\)/g, "$1")
        .replace(/^\s{0,3}(?:#{1,6}\s+|>\s?|[-*+]\s+|\d+[.)]\s+)/gm, "")
        .replace(/[*_~`|]+/g, "")
        .replace(/\s+/g, " ")
        .trim();

const CUT_BBCODE_TAG = /\[[^\]]*$/;
const CUT_MARKDOWN_LINK = /!?\[[^\]]*(?:]\([^)]*)?$/;

export const toPlainText = (text: string | null | undefined, format: MarkupFormat): string => {
    if (!text) return "";
    return format === "bbcode" ? bbcodeToPlainText(text.replace(CUT_BBCODE_TAG, ""))
        : markdownToPlainText(text.replace(CUT_MARKDOWN_LINK, ""));
};

export const toSafeUrl = (url: string | null | undefined): string | null => {
    const trimmed = url?.trim();
    if (!trimmed) return null;
    const hasScheme = /^[a-z][a-z0-9+.-]*:/i.test(trimmed);
    try {
        const parsed = new URL(hasScheme ? trimmed : `https://${trimmed.replace(/^\/\//, "")}`);
        if (parsed.protocol !== "http:" && parsed.protocol !== "https:") return null;
        return hasScheme || parsed.hostname.includes(".") ? parsed.href : null;
    } catch {
        return null;
    }
};
