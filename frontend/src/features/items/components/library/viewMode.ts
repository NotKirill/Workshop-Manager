export type LibraryView = "cards" | "list";

const VIEW_KEY = "library.view";

export const readView = (): LibraryView => {
    try {
        return localStorage.getItem(VIEW_KEY) === "list" ? "list" : "cards";
    } catch {
        return "cards";
    }
};

export const saveView = (view: LibraryView) => {
    try {
        localStorage.setItem(VIEW_KEY, view);
    } catch {
        // no-op
    }
};
