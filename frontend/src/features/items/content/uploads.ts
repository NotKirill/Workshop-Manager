import {useSyncExternalStore} from "react";
import queryClient from "@/app/queryClient.ts";
import itemsApi from "@/features/items/api.ts";
import {itemQueryKey, itemsQueryKey} from "@/features/items/queries.ts";
import {forgetUpload, uploadResumable, type UploadProgress} from "@/features/items/content/resumableUpload.ts";
import {getErrorCode} from "@/lib/errors.ts";
import {notifyError, notifyInfo, notifySuccess} from "@/lib/notify.ts";

export interface RunningUpload {
    fileName: string;
    progress: UploadProgress | null;
}

interface Control {
    file: File;
    controller: AbortController;
    uploadId: number | null;
}

let uploads: ReadonlyMap<number, RunningUpload> = new Map();
const controls = new Map<number, Control>();
const listeners = new Set<() => void>();

const warnBeforeLeaving = (event: BeforeUnloadEvent) => event.preventDefault();

const publish = (itemId: number, upload: RunningUpload | null) => {
    const next = new Map(uploads);
    if (upload) next.set(itemId, upload);
    else next.delete(itemId);
    uploads = next;
    if (uploads.size > 0) globalThis.addEventListener("beforeunload", warnBeforeLeaving);
    else globalThis.removeEventListener("beforeunload", warnBeforeLeaving);
    listeners.forEach(listener => listener());
};

const subscribe = (listener: () => void) => {
    listeners.add(listener);
    return () => {
        listeners.delete(listener);
    };
};

export const useRunningUpload = (itemId: number): RunningUpload | null =>
    useSyncExternalStore(subscribe, () => uploads.get(itemId) ?? null);

const refreshItem = (itemId: number) => {
    void queryClient.invalidateQueries({queryKey: itemQueryKey(itemId)});
    void queryClient.invalidateQueries({queryKey: itemsQueryKey});
};

export const startUpload = (itemId: number, file: File) => {
    if (controls.has(itemId)) return;
    const control: Control = {file, controller: new AbortController(), uploadId: null};
    controls.set(itemId, control);
    publish(itemId, {fileName: file.name, progress: null});

    uploadResumable(itemId, file, progress => {
        control.uploadId = progress.uploadId;
        publish(itemId, {fileName: file.name, progress});
    }, control.controller.signal)
        .then(revision => notifySuccess(`Revision ${revision.revision} stored`, file.name))
        .catch((error: unknown) => {
            if (!control.controller.signal.aborted) notifyError(error, "Upload failed");
        })
        .finally(() => {
            controls.delete(itemId);
            publish(itemId, null);
            refreshItem(itemId);
        });
};

export const cancelUpload = async (itemId: number) => {
    const control = controls.get(itemId);
    if (!control) return;
    control.controller.abort();
    notifyInfo("Upload cancelled", control.file.name);
    await discardUpload(itemId, control.file, control.uploadId);
};

export const discardUpload = async (itemId: number, file: File, uploadId: number | null) => {
    forgetUpload(itemId, file);
    if (uploadId === null) return;
    try {
        await itemsApi.cancelContentUpload(itemId, uploadId);
    } catch (error) {
        // The housekeeping job deletes unfinished uploads after a day
        if (getErrorCode(error) !== "UPLOAD_BUSY" && getErrorCode(error) !== "UPLOAD_NOT_FOUND") {
            notifyError(error, "Could not remove the cancelled upload");
        }
    }
};
