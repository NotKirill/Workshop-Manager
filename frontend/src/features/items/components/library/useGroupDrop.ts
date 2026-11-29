import {useEffect, useRef, useState} from "react";
import {
    type DragEndEvent,
    type DragStartEvent,
    MeasuringStrategy,
    MouseSensor,
    pointerWithin,
    TouchSensor,
    useSensor,
    useSensors,
} from "@dnd-kit/core";
import {useChangeCollectionItems} from "@/features/collections/mutations.ts";
import type {Collection} from "@/features/collections/types.ts";
import type {ItemSummary} from "@/features/items/types.ts";
import {notifySuccess} from "@/lib/notify.ts";
import {besideCursor} from "@/features/items/components/library/libraryEvents.ts";
import type {LibrarySelection} from "@/features/items/components/library/useLibrarySelection.ts";

const MEASURING = {droppable: {strategy: MeasuringStrategy.Always}};
const MOUSE_SENSOR = {activationConstraint: {distance: 6}};
const TOUCH_SENSOR = {activationConstraint: {delay: 300, tolerance: 6}};
export const DRAG_OVERLAY_MODIFIERS = [besideCursor];

export interface GroupDrag {
    ids: number[];
    gameIds: Set<number> | null;
}

export const useGroupDrop = (selection: LibrarySelection) => {
    const [drag, setDrag] = useState<GroupDrag | null>(null);
    const addToGroup = useChangeCollectionItems("groups");
    const sensors = useSensors(useSensor(MouseSensor, MOUSE_SENSOR), useSensor(TouchSensor, TOUCH_SENSOR));

    const dragging = useRef(false);
    useEffect(() => {
        const onClick = (event: MouseEvent) => {
            if (!dragging.current) return;
            event.preventDefault();
            event.stopPropagation();
            dragging.current = false;
        };
        const onPointerDown = () => {
            dragging.current = false;
        };
        window.addEventListener("click", onClick, true);
        window.addEventListener("pointerdown", onPointerDown, true);
        return () => {
            window.removeEventListener("click", onClick, true);
            window.removeEventListener("pointerdown", onPointerDown, true);
        };
    }, []);

    const endDrag = () => {
        setDrag(null);
        setTimeout(() => {
            dragging.current = false;
        }, 0);
    };

    const onDragStart = (event: DragStartEvent) => {
        dragging.current = true;
        const item = event.active.data.current?.item as ItemSummary;
        if (!selection.isSelected(item.id)) {
            setDrag({ids: [item.id], gameIds: new Set([item.game.id])});
            return;
        }
        const allLoaded = selection.loadedItems.length === selection.count;
        setDrag({
            ids: [...selection.ids],
            gameIds: allLoaded ? new Set(selection.loadedItems.map(loaded => loaded.game.id)) : null,
        });
    };

    const onDragEnd = (event: DragEndEvent) => {
        const target = event.over?.data.current?.group as Collection | undefined;
        if (drag && target) {
            addToGroup.mutate({target: target.id, itemIds: drag.ids, mode: "add"}, {
                onSuccess: result => {
                    const skipped = drag.ids.length - result.affected;
                    notifySuccess(`${result.affected} item(s) added to "${target.name}"`
                        + (skipped > 0 ? ` (${skipped} skipped: already in it or other game)` : ""));
                    selection.clear();
                },
            });
        }
        endDrag();
    };

    return {
        drag,
        dndProps: {
            sensors,
            onDragStart,
            onDragEnd,
            onDragCancel: endDrag,
            collisionDetection: pointerWithin,
            measuring: MEASURING,
        },
    };
};
