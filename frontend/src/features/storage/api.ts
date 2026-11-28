import {privateApi} from "@/app/axios.ts";
import type {
    GameStorage,
    ItemStorage,
    StorageCleanupRequest,
    StorageCleanupResult,
    StorageOverview,
    UserStorage
} from "@/features/storage/types.ts";

export const storageApi = {
    overview: async (): Promise<StorageOverview> =>
        (await privateApi.get<StorageOverview>("/admin/storage")).data,

    users: async (): Promise<UserStorage[]> =>
        (await privateApi.get<UserStorage[]>("/admin/storage/users")).data,

    setQuota: async ({userId, maxBytes}: { userId: number; maxBytes: number | null }): Promise<void> => {
        await privateApi.put(`/admin/storage/users/${userId}/quota`, {max_bytes: maxBytes});
    },

    items: async (): Promise<ItemStorage[]> =>
        (await privateApi.get<ItemStorage[]>("/admin/storage/items")).data,

    games: async (): Promise<GameStorage[]> =>
        (await privateApi.get<GameStorage[]>("/admin/storage/games")).data,

    previewCleanup: async (request: StorageCleanupRequest): Promise<StorageCleanupResult> =>
        (await privateApi.post<StorageCleanupResult>("/admin/storage/cleanup/preview", request)).data,

    runCleanup: async (request: StorageCleanupRequest): Promise<StorageCleanupResult> =>
        (await privateApi.post<StorageCleanupResult>("/admin/storage/cleanup", request)).data,

    disableAutoBackup: async (internalId: number): Promise<{ updated: number }> =>
        (await privateApi.post<{ updated: number }>(`/admin/storage/items/${internalId}/auto-backup/disable`)).data,
};
