import {useMutation} from "@tanstack/react-query";
import queryClient from "@/app/queryClient.ts";
import organizersApi from "@/features/organization/api.ts";
import {organizersQueryKey} from "@/features/organization/queries.ts";
import type {OrganizerKind} from "@/features/organization/types.ts";
import {itemsQueryKey} from "@/features/items/queries.ts";
import {notifyError} from "@/lib/notify.ts";
import type {TagColor} from "@/lib/tagColors.ts";

const invalidateOrganizers = (kind: OrganizerKind) =>
    void queryClient.invalidateQueries({queryKey: organizersQueryKey(kind)});

const invalidateOrganizersAndItems = (kind: OrganizerKind) => {
    invalidateOrganizers(kind);
    void queryClient.invalidateQueries({queryKey: itemsQueryKey});
};

export const useCreateOrganizer = (kind: OrganizerKind) =>
    useMutation({
        mutationFn: ({name, gameId}: { name: string; gameId: number }) => organizersApi.create(kind, name, gameId),
        onSuccess: () => invalidateOrganizers(kind),
        onError: error => notifyError(error),
    });

export const useRenameOrganizer = (kind: OrganizerKind, id: number) =>
    useMutation({
        mutationFn: (name: string) => organizersApi.rename(kind, id, name),
        onSuccess: () => invalidateOrganizersAndItems(kind),
        onError: error => notifyError(error),
    });

export const useSetTagColor = (id: number) =>
    useMutation({
        mutationFn: (color: TagColor) => organizersApi.setTagColor(id, color),
        onSuccess: () => invalidateOrganizersAndItems("tags"),
        onError: error => notifyError(error),
    });

export const useDeleteOrganizer = (kind: OrganizerKind, id: number) =>
    useMutation({
        mutationFn: () => organizersApi.remove(kind, id),
        onSuccess: () => invalidateOrganizersAndItems(kind),
        onError: error => notifyError(error),
    });

export const useChangeOrganizerItems = (kind: OrganizerKind) =>
    useMutation({
        mutationFn: async ({target, itemIds, mode}: {
            target: number | { name: string; gameId: number };
            itemIds: number[];
            mode: "add" | "remove";
        }) => {
            const id = typeof target === "number"
                ? target
                : (await organizersApi.create(kind, target.name, target.gameId)).id;
            return mode === "add"
                ? organizersApi.addItems(kind, id, itemIds)
                : organizersApi.removeItems(kind, id, itemIds);
        },
        onSuccess: () => invalidateOrganizersAndItems(kind),
        onError: error => notifyError(error),
    });
