import type {BulkResult} from "@/lib/apiTypes.ts";

const BULK_CHUNK_SIZE = 1000;

export const inChunks = async (ids: number[], call: (chunk: number[]) => Promise<BulkResult>): Promise<BulkResult> => {
    let affected = 0;
    for (let start = 0; start < ids.length; start += BULK_CHUNK_SIZE) {
        affected += (await call(ids.slice(start, start + BULK_CHUNK_SIZE))).affected;
    }
    return {affected};
};
