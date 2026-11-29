import {quoteSearchValue} from "@/lib/search.ts";

export interface LibraryScope {
    gameId: number | null;
    groupId: number | null;
    ungrouped: boolean;
}

export const allItemsScope: LibraryScope = {gameId: null, groupId: null, ungrouped: false};

export const sameScope = (a: LibraryScope, b: LibraryScope) =>
    a.gameId === b.gameId && a.groupId === b.groupId && a.ungrouped === b.ungrouped;

export const SORT_OPTIONS = [
    {value: "", label: "Recently added"},
    {value: "registered_asc", label: "Oldest added"},
    {value: "updated", label: "Recently updated"},
    {value: "created", label: "Newest originals"},
    {value: "rating", label: "Best rated"},
    {value: "title", label: "Title A–Z"},
] as const;

export const buildQuery = (text: string, scope: LibraryScope, groupName: string | null, sort: string): string => {
    const parts: string[] = [];
    const trimmed = text.trim();
    const hasDirective = /\b(order|size):/i.test(trimmed);
    if (trimmed) {
        // A top-level OR would otherwise swallow the scope into its last branch
        parts.push(/\bOR\b|\|\|/.test(trimmed) && !hasDirective ? `(${trimmed})` : trimmed);
    }
    if (scope.gameId !== null) parts.push(`game:${quoteSearchValue(String(scope.gameId))}`);
    if (groupName !== null) parts.push(`group:${quoteSearchValue(groupName)}`);
    if (scope.ungrouped) parts.push("grouped:no");
    if (sort && !hasDirective) parts.push(`order:${sort}`);
    return parts.join(" ");
};

export const addToSearch = (text: string, filter: string): string => {
    const trimmed = text.trim();
    if (trimmed.split(/\s+/).includes(filter)) return trimmed;
    return trimmed ? `${trimmed} ${filter}` : filter;
};
