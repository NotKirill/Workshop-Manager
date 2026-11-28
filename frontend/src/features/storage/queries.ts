import {useQuery} from "@tanstack/react-query";
import {storageApi} from "@/features/storage/api.ts";

export const storageQueryKey = ["admin", "storage"] as const;

export const useStorageOverview = () =>
    useQuery({queryKey: [...storageQueryKey, "overview"], queryFn: storageApi.overview});

export const useUserStorage = () =>
    useQuery({queryKey: [...storageQueryKey, "users"], queryFn: storageApi.users});

export const useItemStorage = () =>
    useQuery({queryKey: [...storageQueryKey, "items"], queryFn: storageApi.items});

export const useGameStorage = () =>
    useQuery({queryKey: [...storageQueryKey, "games"], queryFn: storageApi.games});
