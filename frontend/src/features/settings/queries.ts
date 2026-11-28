import {useQuery} from "@tanstack/react-query";
import {settingsApi} from "@/features/settings/api.ts";

export const serverSettingsQueryKey = ["settings"] as const;

export const useServerSettings = () =>
    useQuery({queryKey: serverSettingsQueryKey, queryFn: settingsApi.get, staleTime: Infinity});

export const useAutoBackupEnabled = () => useServerSettings().data?.auto_backup_enabled ?? false;
