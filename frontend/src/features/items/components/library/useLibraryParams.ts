import {useSearchParams} from "react-router";
import type {LibraryScope} from "@/features/items/components/library/libraryQuery.ts";

const numberParam = (value: string | null): number | null =>
    value !== null && /^-?\d+$/.test(value) ? Number(value) : null;

const scopeFrom = (params: URLSearchParams): LibraryScope => {
    const gameId = numberParam(params.get("game"));
    return {
        gameId,
        groupId: gameId === null ? null : numberParam(params.get("group")),
        ungrouped: gameId !== null && params.get("ungrouped") === "1",
    };
};

export const useLibraryParams = () => {
    const [searchParams, setSearchParams] = useSearchParams();

    const update = (changes: Record<string, string | null>) => {
        const next = new URLSearchParams(searchParams);
        Object.entries(changes).forEach(([key, value]) => {
            if (value) next.set(key, value); else next.delete(key);
        });
        setSearchParams(next, {replace: true});
    };

    return {
        text: searchParams.get("q") ?? "",
        sort: searchParams.get("sort") ?? "",
        scope: scopeFrom(searchParams),
        submitText: (value: string) => update({q: value.trim()}),
        changeSort: (value: string) => update({sort: value}),
        changeScope: (scope: LibraryScope) => update({
            game: scope.gameId === null ? null : String(scope.gameId),
            group: scope.groupId === null ? null : String(scope.groupId),
            ungrouped: scope.ungrouped ? "1" : null,
        }),
    };
};
