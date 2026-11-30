import {useQuery} from "@tanstack/react-query";
import {publicPageApi} from "@/features/public/api.ts";

export const publicInfoQueryKey = ["public", "info"] as const;

export const usePublicInfo = () =>
    useQuery({queryKey: publicInfoQueryKey, queryFn: publicPageApi.info, staleTime: 5 * 60_000});
