import {publicApi} from "@/app/axios.ts";
import type {PublicInfo, PublicStats} from "@/features/public/types.ts";

export const publicPageApi = {
    info: async (): Promise<PublicInfo> => (await publicApi.get<PublicInfo>("/public/info")).data,

    // null: not counted yet (204)
    stats: async (): Promise<PublicStats | null> => {
        const response = await publicApi.get<PublicStats>("/public/stats");
        return response.status === 204 ? null : response.data;
    },
};
