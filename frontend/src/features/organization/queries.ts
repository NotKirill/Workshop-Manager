import {useQuery} from "@tanstack/react-query";
import organizersApi from "@/features/organization/api.ts";
import type {OrganizerKind} from "@/features/organization/types.ts";

export const organizersQueryKey = (kind: OrganizerKind) => [kind] as const;

export const useOrganizers = (kind: OrganizerKind, gameId: number | null | undefined, enabled = true) =>
    useQuery({
        queryKey: [...organizersQueryKey(kind), gameId],
        queryFn: () => organizersApi.list(kind, gameId ?? undefined),
        enabled: enabled && gameId != null,
    });

export const useAllTags = () =>
    useQuery({
        queryKey: [...organizersQueryKey("tags"), "all"],
        queryFn: () => organizersApi.list("tags"),
    });

export const useAllGroups = () =>
    useQuery({
        queryKey: [...organizersQueryKey("groups"), "all"],
        queryFn: () => organizersApi.list("groups"),
    });
