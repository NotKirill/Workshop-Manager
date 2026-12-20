import {keepPreviousData, useQuery} from "@tanstack/react-query";
import gamesApi from "@/features/games/api.ts";

export const gamesQueryKey = ["games"] as const;

export const UNKNOWN_GAME_ID = -1;

export const useGames = () => useQuery({queryKey: gamesQueryKey, queryFn: gamesApi.list, staleTime: 30_000});

export const useAllGames = () => useQuery({queryKey: [...gamesQueryKey, "all"], queryFn: gamesApi.listAll});

export const useGameSearch = (query: string) => useQuery({
    queryKey: [...gamesQueryKey, "search", query],
    queryFn: () => gamesApi.search(query),
    staleTime: 30_000,
    placeholderData: keepPreviousData,
});
