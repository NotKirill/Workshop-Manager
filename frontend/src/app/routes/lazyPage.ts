import type {ComponentType} from "react";

export class PageLoadError extends Error {
}

export const lazyPage = <T, >(load: () => Promise<T>, pick: (module: T) => ComponentType) =>
    async () => {
        try {
            return {Component: pick(await load())};
        } catch (error) {
            throw new PageLoadError("The page's file didn't load", {cause: error});
        }
    };

// index.html names the entry file, and its name changes with every new frontend build
export const isNewVersionOut = async () => {
    const entryFile = document.querySelector("script[type=module]")?.getAttribute("src");
    if (!entryFile) return false;
    try {
        const response = await fetch("/");
        return response.ok && !(await response.text()).includes(entryFile);
    } catch {
        return false;
    }
};
