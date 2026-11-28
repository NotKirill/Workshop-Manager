import axios from "axios";
import {ensureFreshAccessToken} from "@/app/axios.ts";
import itemsApi from "@/features/items/api.ts";
import type {ApiError} from "@/lib/apiTypes.ts";
import type {ContentRevision, ContentUpload} from "@/features/items/types.ts";

const MAX_ATTEMPTS = 6;

export type UploadPhase = "uploading" | "storing" | "retrying";

export interface UploadProgress {
    uploadId: number;
    size: number;
    sent: number;
    phase: UploadPhase;
}

const storageKey = (itemId: number, file: File) =>
    `content-upload:${itemId}:${file.name}:${file.size}:${file.lastModified}`;

// Storage may be unavailable (private mode, blocked site data): the upload then just can't resume after a reload
const readUploadId = (key: string): number | null => {
    try {
        const value = localStorage.getItem(key);
        return value === null ? null : Number(value);
    } catch {
        return null;
    }
};

const writeUploadId = (key: string, uploadId: number | null) => {
    try {
        if (uploadId === null) localStorage.removeItem(key);
        else localStorage.setItem(key, String(uploadId));
    } catch {
        // see readUploadId
    }
};

export const forgetUpload = (itemId: number, file: File) => writeUploadId(storageKey(itemId, file), null);

const errorCode = (error: unknown) =>
    axios.isAxiosError<ApiError>(error) ? error.response?.data?.code : undefined;

class NoProgressError extends Error {
    constructor() {
        super("The server did not receive the upload, please try again later");
    }
}

const isTemporary = (error: unknown) => {
    if (error instanceof NoProgressError) return true;
    if (!axios.isAxiosError(error)) return false;
    const status = error.response?.status;
    return status === undefined || status >= 500 || status === 429 || errorCode(error) === "UPLOAD_BUSY";
};

const sleep = (ms: number, signal: AbortSignal) => new Promise<void>((resolve, reject) => {
    const timer = setTimeout(resolve, ms);
    signal.addEventListener("abort", () => {
        clearTimeout(timer);
        reject(signal.reason as Error);
    }, {once: true});
});

const startOrResume = async (itemId: number, file: File, key: string, signal: AbortSignal): Promise<ContentUpload> => {
    const uploadId = readUploadId(key);
    if (uploadId !== null) {
        try {
            return await itemsApi.contentUpload(itemId, uploadId, signal);
        } catch (error) {
            if (errorCode(error) !== "UPLOAD_NOT_FOUND") throw error;
        }
    }
    const upload = await itemsApi.startContentUpload(itemId, file.name, file.size, signal);
    writeUploadId(key, upload.upload_id);
    return upload;
};

export const uploadResumable = async (itemId: number, file: File, onProgress: (progress: UploadProgress) => void,
                                      signal: AbortSignal): Promise<ContentRevision> => {
    const key = storageKey(itemId, file);
    let upload = await startOrResume(itemId, file, key, signal);
    const {upload_id: uploadId, size} = upload;
    const report = (sent: number, phase: UploadPhase) => onProgress({uploadId, size, sent, phase});
    let failures = 0;
    let resync = false;

    for (;;) {
        try {
            if (resync) {
                upload = await itemsApi.contentUpload(itemId, uploadId, signal);
                resync = false;
            }
            await ensureFreshAccessToken();
            const offset = upload.received;
            const end = Math.min(offset + upload.chunk_size, size);
            // At the end the part is empty: that stores the file again if a previous attempt failed
            const part = file.slice(offset, end);
            const lastPart = end === size;
            report(offset, lastPart && part.size === 0 ? "storing" : "uploading");
            upload = await itemsApi.uploadContentPart(itemId, uploadId, offset, part,
                loaded => report(offset + loaded, lastPart && loaded >= part.size ? "storing" : "uploading"),
                signal);
            if (upload.revision) {
                writeUploadId(key, null);
                return upload.revision;
            }
            if (upload.received <= offset) throw new NoProgressError();
            failures = 0;
        } catch (error) {
            if (signal.aborted) throw error;
            if (errorCode(error) === "UPLOAD_OFFSET_MISMATCH") {
                resync = true;
                continue;
            }
            failures++;
            if (!isTemporary(error) || failures >= MAX_ATTEMPTS) throw error;
            report(upload.received, "retrying");
            await sleep(1000 * 2 ** (failures - 1), signal);
            resync = true;
        }
    }
};
