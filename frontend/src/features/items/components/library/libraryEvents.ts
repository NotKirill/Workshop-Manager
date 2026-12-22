import type {MouseEvent as ReactMouseEvent, SyntheticEvent} from "react";
import type {DraggableSyntheticListeners, Modifier} from "@dnd-kit/core";

// Events from portals opened inside the item (menus, dialogs) and from data-no-select parts don't count
const fromItemItself = (event: SyntheticEvent) => {
    const target = event.target as Element;
    return event.currentTarget.contains(target) && !target.closest("[data-no-select]");
};

// While selecting, or with Ctrl/Cmd/Shift held, a click selects the item instead of opening it
export const handleSelectionClick = (event: ReactMouseEvent, id: number, selectionActive: boolean,
                                     onToggle: (id: number, range: boolean) => void) => {
    const selecting = selectionActive || event.shiftKey || event.ctrlKey || event.metaKey;
    if (!selecting || !fromItemItself(event)) return;
    event.preventDefault();
    onToggle(id, event.shiftKey);
};

// Stops the clicks made with Space from bubble up
export const handleCheckboxClick = (event: ReactMouseEvent, id: number,
                                    onToggle: (id: number, range: boolean) => void) => {
    if (!(event.target instanceof HTMLInputElement)) event.preventDefault();
    onToggle(id, event.shiftKey);
};

// Shift-click must not select page text
export const preventShiftTextSelection = (event: ReactMouseEvent) => {
    if (event.shiftKey) event.preventDefault();
};

export const itemDragListeners = (listeners: DraggableSyntheticListeners) =>
    Object.fromEntries(Object.entries(listeners ?? {}).map(([name, handler]) => [
        name, (event: SyntheticEvent) => {
            if (fromItemItself(event)) (handler as (event: SyntheticEvent) => void)(event);
        },
    ]));

// Keeps the drag overlay next to the cursor instead of at the dragged item's corner
export const besideCursor: Modifier = ({activatorEvent, draggingNodeRect, transform}) => {
    const point = activatorEvent instanceof MouseEvent ? activatorEvent
        : typeof TouchEvent !== "undefined" && activatorEvent instanceof TouchEvent ? activatorEvent.touches[0]
            : undefined;
    if (!point || !draggingNodeRect) return transform;
    return {
        ...transform,
        x: transform.x + point.clientX - draggingNodeRect.left + 12,
        y: transform.y + point.clientY - draggingNodeRect.top + 12,
    };
};
