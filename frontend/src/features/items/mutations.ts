import {type InfiniteData, useMutation} from "@tanstack/react-query";
import queryClient from "@/app/queryClient.ts";
import {organizersQueryKey} from "@/features/organization/queries.ts";
import type {OrganizerKind} from "@/features/organization/types.ts";
import {gamesQueryKey} from "@/features/games/queries.ts";
import itemsApi from "@/features/items/api.ts";
import {itemQueryKey, itemsQueryKey} from "@/features/items/queries.ts";
import {uploadResumable} from "@/features/items/content/resumableUpload.ts";
import {discardUpload} from "@/features/items/content/uploads.ts";
import type {
    ItemDetail,
    ItemPage,
    ItemSummary,
    LocalItemRequest,
    RelationType,
    UpdateItemRequest
} from "@/features/items/types.ts";
import type {ModspaceType} from "@/lib/apiTypes.ts";
import {myStorageQueryKey} from "@/features/users/queries.ts";
import {notifyError, notifyInfo} from "@/lib/notify.ts";

const invalidateItem = (id: number) => void queryClient.invalidateQueries({queryKey: itemQueryKey(id)});

const invalidateItemLists = () => void queryClient.invalidateQueries({queryKey: itemsQueryKey});

const patchItemInLists = (id: number, patch: (item: ItemSummary) => ItemSummary) => {
    const patchPage = (page: ItemPage): ItemPage =>
        ({...page, items: page.items.map(item => (item.id === id ? patch(item) : item))});
    queryClient.setQueriesData<InfiniteData<ItemPage> | ItemPage>({queryKey: itemsQueryKey}, data => {
        if (!data) return data;
        return "pages" in data ? {...data, pages: data.pages.map(patchPage)} : patchPage(data);
    });
    void queryClient.invalidateQueries({queryKey: itemsQueryKey, refetchType: "none"});
};

const invalidateItemAndLists = (id: number) => {
    invalidateItem(id);
    invalidateItemLists();
};

// Registering and unregistering can create games or change their item counts
const invalidateItemListsAndGames = () => {
    invalidateItemLists();
    void queryClient.invalidateQueries({queryKey: gamesQueryKey});
};

// The server answers with the changed item: show it at once, refresh the lists
const showItem = (item: ItemDetail) => {
    queryClient.setQueryData(itemQueryKey(item.id), item);
    invalidateItemLists();
};

// One item

export const useUpdateItem = (id: number) =>
    useMutation({
        mutationFn: (request: UpdateItemRequest) => itemsApi.update(id, request),
        onSuccess: showItem,
        onError: error => notifyError(error, "Could not save"),
    });

export const useRefreshItem = (id: number) =>
    useMutation({
        mutationFn: () => itemsApi.refresh(id),
        onSuccess: showItem,
        onError: error => notifyError(error, "Refresh failed"),
    });

export const useUnregisterItem = (id: number) =>
    useMutation({
        mutationFn: () => itemsApi.unregister(id),
        onSuccess: invalidateItemListsAndGames,
        onError: error => notifyError(error),
    });

export const useRateItem = (id: number) =>
    useMutation({
        mutationFn: (score: number | null) => score === null ? itemsApi.clearRating(id) : itemsApi.rate(id, score),
        onSuccess: (_, score) => {
            invalidateItem(id);
            patchItemInLists(id, item => ({...item, rating: score}));
        },
        onError: error => notifyError(error),
    });

export const useSetItemOrganizers = (id: number, kind: OrganizerKind) =>
    useMutation({
        mutationFn: (ids: number[]) => kind === "tags" ? itemsApi.setTags(id, ids) : itemsApi.setGroups(id, ids),
        onSuccess: refs => {
            queryClient.setQueryData<ItemDetail>(itemQueryKey(id), item => item && {...item, [kind]: refs});
            patchItemInLists(id, item => ({...item, [kind]: refs}));
            void queryClient.invalidateQueries({queryKey: organizersQueryKey(kind)});
        },
        onError: error => notifyError(error),
    });

// Registration

export const useRegisterExternalItems = () =>
    useMutation({
        mutationFn: ({items, autoBackup, includeDependencies}: {
            items: { modspace: ModspaceType; original_ids: string[] }[];
            autoBackup: boolean;
            includeDependencies: boolean;
        }) => itemsApi.registerExternal(items, autoBackup, includeDependencies),
        onSuccess: invalidateItemListsAndGames,
        onError: error => notifyError(error, "Registration failed"),
    });

export const useRegisterLocalItem = () =>
    useMutation({
        mutationFn: (request: LocalItemRequest) => itemsApi.registerLocal(request),
        onSuccess: invalidateItemListsAndGames,
        onError: error => notifyError(error, "Could not create item"),
    });

// Relations and dependencies

export const useAddRelation = (id: number) =>
    useMutation({
        mutationFn: ({targetId, relation}: { targetId: number; relation: RelationType }) =>
            itemsApi.addRelation(id, targetId, relation),
        onSuccess: () => invalidateItem(id),
        onError: error => notifyError(error),
    });

export const useRemoveRelation = (id: number) =>
    useMutation({
        mutationFn: ({targetId, relation}: { targetId: number; relation: RelationType }) =>
            itemsApi.removeRelation(id, targetId, relation),
        onSuccess: () => invalidateItem(id),
        onError: error => notifyError(error),
    });

export const useRegisterDependencies = (id: number) =>
    useMutation({
        mutationFn: () => itemsApi.registerDependencies(id),
        onSuccess: () => invalidateItemAndLists(id),
        onError: error => notifyError(error),
    });

export const useReviewDependencies = (id: number) =>
    useMutation({
        mutationFn: ({add, remove}: { add: string[]; remove: number[] }) => itemsApi.reviewDependencies(id, add, remove),
        onSuccess: () => invalidateItemAndLists(id),
        onError: error => notifyError(error),
    });

// Backups

export const useRequestBackup = (id: number) =>
    useMutation({
        mutationFn: () => itemsApi.requestBackup(id),
        onSuccess: () => invalidateItemAndLists(id),
        onError: error => notifyError(error),
    });

export const useUploadVersions = () =>
    useMutation({
        mutationFn: async ({id, files, onProgress, signal}: {
            id: number;
            files: File[];
            onProgress: (fileIndex: number, percent: number, storing: boolean) => void;
            signal: AbortSignal;
        }) => {
            const ordered = [...files].sort((a, b) => a.lastModified - b.lastModified);
            const summary = await itemsApi.content(id);
            if (ordered.length > summary.max_revisions) {
                await itemsApi.setMaxRevisions(id, ordered.length);
            }
            for (const [index, file] of ordered.entries()) {
                let uploadId: number | null = null;
                try {
                    await uploadResumable(id, file, progress => {
                        uploadId = progress.uploadId;
                        onProgress(
                            index, progress.size === 0 ? 100 : Math.round(progress.sent / progress.size * 100),
                            progress.phase === "storing"
                        );
                    }, signal);
                } catch (error) {
                    if (signal.aborted) await discardUpload(id, file, uploadId);
                    throw error;
                }
            }
        },
        onSettled: (_data, _error, {id}) => invalidateItemAndLists(id),
        onError: (error, {signal}) => {
            if (signal.aborted) notifyInfo("Upload cancelled");
            else notifyError(error, "Upload failed");
        },
    });

export const useDownloadRevision = (id: number) =>
    useMutation({
        mutationFn: (revision: number) => itemsApi.downloadLink(id, revision),
        onSuccess: link => {
            globalThis.location.href = link.url;
        },
        onError: error => notifyError(error),
    });

export const useDeleteRevision = (id: number) =>
    useMutation({
        mutationFn: (revision: number) => itemsApi.deleteRevision(id, revision),
        onSuccess: () => invalidateItemAndLists(id),
        onError: error => notifyError(error),
    });

export const useDeleteAllContent = (id: number) =>
    useMutation({
        mutationFn: () => itemsApi.deleteAllContent(id),
        onSuccess: () => invalidateItemAndLists(id),
        onError: error => notifyError(error),
    });

export const useSetKeepBackups = (id: number) =>
    useMutation({
        mutationFn: (keepBackups: boolean) => itemsApi.setKeepBackups(id, keepBackups),
        onSuccess: (_, keepBackups) => {
            queryClient.setQueryData<ItemDetail>(itemQueryKey(id), item => item && {
                ...item,
                personal: {
                    ...item.personal,
                    keep_backups: keepBackups,
                    auto_backup: keepBackups && item.personal.auto_backup,
                },
            });
            invalidateItemLists();
            void queryClient.invalidateQueries({queryKey: myStorageQueryKey});
        },
        onError: error => notifyError(error),
    });

export const useSetMaxRevisions = (id: number) =>
    useMutation({
        mutationFn: (maxRevisions: number) => itemsApi.setMaxRevisions(id, maxRevisions),
        onSuccess: () => invalidateItemAndLists(id),
        onError: error => notifyError(error),
    });

// Media

export const useUploadMedia = (id: number) =>
    useMutation({
        mutationFn: ({file, purpose}: { file: File; purpose: string }) => itemsApi.uploadMedia(id, file, purpose),
        onSuccess: () => invalidateItem(id),
        onError: error => notifyError(error, "Upload failed"),
    });

export const useAddEmbed = (id: number) =>
    useMutation({
        mutationFn: ({url, purpose}: { url: string; purpose: string }) => itemsApi.addEmbed(id, url, purpose),
        onSuccess: () => invalidateItem(id),
        onError: error => notifyError(error),
    });

export const useAddMediaLink = (id: number) =>
    useMutation({
        mutationFn: ({mediaItemId, purpose}: { mediaItemId: number; purpose: string }) =>
            itemsApi.addMediaLink(id, mediaItemId, purpose),
        onSuccess: () => invalidateItem(id),
        onError: error => notifyError(error),
    });

export const useSetMediaHidden = (id: number) =>
    useMutation({
        mutationFn: ({linkId, hidden}: { linkId: number; hidden: boolean }) =>
            itemsApi.updateMedia(id, linkId, {hidden}),
        onSuccess: () => invalidateItem(id),
        onError: error => notifyError(error),
    });

export const useDeleteMedia = (id: number) =>
    useMutation({
        mutationFn: (linkId: number) => itemsApi.deleteMedia(id, linkId),
        onSuccess: () => invalidateItem(id),
        onError: error => notifyError(error),
    });

// Many items (library selection)

export const useBulkUnregister = () =>
    useMutation({
        mutationFn: (ids: number[]) => itemsApi.bulkUnregister(ids),
        onSuccess: invalidateItemListsAndGames,
        onError: error => notifyError(error),
    });

export const useBulkAutoBackup = () =>
    useMutation({
        mutationFn: ({ids, enabled}: { ids: number[]; enabled: boolean }) => itemsApi.bulkAutoBackup(ids, enabled),
        onSuccess: invalidateItemListsAndGames,
        onError: error => notifyError(error),
    });

export const useBulkRefresh = () =>
    useMutation({
        mutationFn: (ids: number[]) => itemsApi.bulkRefresh(ids),
        onSuccess: invalidateItemListsAndGames,
        onError: error => notifyError(error),
    });

export const useBulkBackup = () =>
    useMutation({
        mutationFn: (ids: number[]) => itemsApi.bulkBackup(ids),
        onSuccess: invalidateItemListsAndGames,
        onError: error => notifyError(error),
    });
