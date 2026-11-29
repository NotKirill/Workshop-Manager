import {useCallback, useLayoutEffect, useRef, useState} from "react";
import itemsApi from "@/features/items/api.ts";
import type {ItemSummary} from "@/features/items/types.ts";
import {notifyError} from "@/lib/notify.ts";

interface SelectionState {
    // The selection belongs to one query
    query: string;
    ids: Set<number>;
    matchingTotal: number | null;
    lastClicked: number | null;
}

const empty = (query: string): SelectionState => ({query, ids: new Set(), matchingTotal: null, lastClicked: null});

export const useLibrarySelection = (items: ItemSummary[], query: string) => {
    const [stored, setStored] = useState<SelectionState>(() => empty(query));
    const [loadingAll, setLoadingAll] = useState(false);
    const state = stored.query === query ? stored : empty(query);
    const latest = useRef({items, query});
    useLayoutEffect(() => {
        latest.current = {items, query};
    }, [items, query]);

    const update = useCallback((change: (current: SelectionState) => SelectionState) => setStored(previous => {
        const {query: current} = latest.current;
        return change(previous.query === current ? previous : empty(current));
    }), []);

    // Shift selects the range from the last clicked item
    const toggle = useCallback((id: number, range = false) => update(current => {
        const shown = latest.current.items;
        const ids = new Set(current.ids);
        const from = shown.findIndex(item => item.id === current.lastClicked);
        const to = shown.findIndex(item => item.id === id);
        if (range && from >= 0 && to >= 0) {
            shown.slice(Math.min(from, to), Math.max(from, to) + 1).forEach(item => ids.add(item.id));
        } else if (ids.has(id)) {
            ids.delete(id);
        } else {
            ids.add(id);
        }
        return {...current, ids, matchingTotal: null, lastClicked: id};
    }), [update]);

    const selectLoaded = useCallback(() => update(current => ({
        ...current, ids: new Set(latest.current.items.map(item => item.id)), matchingTotal: null,
    })), [update]);

    const selectAllMatching = useCallback(async () => {
        setLoadingAll(true);
        const asked = latest.current.query;
        try {
            const result = await itemsApi.searchIds(asked);
            // Another search or folder opened meanwhile: these ids belong to the old one
            update(current => current.query !== asked ? current
                : {...current, ids: new Set(result.ids), matchingTotal: result.total});
        } catch (error) {
            notifyError(error, "Could not select the items");
        } finally {
            setLoadingAll(false);
        }
    }, [update]);

    const clear = useCallback(() => update(current => ({...current, ids: new Set(), matchingTotal: null})), [update]);

    return {
        ids: state.ids,
        count: state.ids.size,
        matchingTotal: state.matchingTotal,
        loadedItems: items.filter(item => state.ids.has(item.id)),
        isSelected: (id: number) => state.ids.has(id),
        loadingAll,
        toggle,
        selectLoaded,
        selectAllMatching,
        clear,
    };
};

export type LibrarySelection = ReturnType<typeof useLibrarySelection>;
