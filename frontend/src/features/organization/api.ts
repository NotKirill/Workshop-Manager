import {privateApi} from "@/app/axios.ts";
import type {BulkResult} from "@/lib/apiTypes.ts";
import type {TagColor} from "@/lib/tagColors.ts";
import {inChunks} from "@/lib/chunks.ts";
import type {Organizer, OrganizerKind} from "@/features/organization/types.ts";

export const organizersApi = {
    list: async (kind: OrganizerKind, gameId?: number): Promise<Organizer[]> =>
        (await privateApi.get<Organizer[]>(`/${kind}`, {params: gameId ? {game_id: gameId} : {}})).data,

    create: async (kind: OrganizerKind, name: string, gameId: number): Promise<Organizer> =>
        (await privateApi.post<Organizer>(`/${kind}`, {name, game_id: gameId})).data,

    rename: async (kind: OrganizerKind, id: number, name: string): Promise<Organizer> =>
        (await privateApi.patch<Organizer>(`/${kind}/${id}`, {name})).data,

    setTagColor: async (id: number, color: TagColor): Promise<Organizer> =>
        (await privateApi.patch<Organizer>(`/tags/${id}`, {color})).data,

    remove: async (kind: OrganizerKind, id: number): Promise<void> => {
        await privateApi.delete(`/${kind}/${id}`);
    },

    addItems: (kind: OrganizerKind, id: number, itemIds: number[]): Promise<BulkResult> => inChunks(itemIds, async chunk =>
        (await privateApi.post<BulkResult>(`/${kind}/${id}/items`, {item_ids: chunk})).data),

    removeItems: (kind: OrganizerKind, id: number, itemIds: number[]): Promise<BulkResult> => inChunks(itemIds, async chunk =>
        (await privateApi.post<BulkResult>(`/${kind}/${id}/items/remove`, {item_ids: chunk})).data),
};

export default organizersApi;
