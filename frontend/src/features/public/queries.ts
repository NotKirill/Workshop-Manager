import {useQuery} from "@tanstack/react-query";
import {publicPageApi} from "@/features/public/api.ts";

export const publicInfoQueryKey = ["public", "info"] as const;
export const publicStatsQueryKey = ["public", "stats"] as const;

export const usePublicInfo = () =>
    useQuery({queryKey: publicInfoQueryKey, queryFn: publicPageApi.info, staleTime: 5 * 60_000});

export const usePublicStats = (enabled: boolean) =>
    useQuery({queryKey: publicStatsQueryKey, queryFn: publicPageApi.stats, enabled, staleTime: 30 * 60_000});
