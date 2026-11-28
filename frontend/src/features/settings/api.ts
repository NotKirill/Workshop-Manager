import {privateApi} from "@/app/axios.ts";
import type {ServerSettings} from "@/features/settings/types.ts";

export const settingsApi = {
    get: async (): Promise<ServerSettings> => (await privateApi.get<ServerSettings>("/settings")).data,
};
