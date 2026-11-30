import {publicApi} from "@/app/axios.ts";
import type {PublicInfo} from "@/features/public/types.ts";

export const publicPageApi = {
    info: async (): Promise<PublicInfo> => (await publicApi.get<PublicInfo>("/public/info")).data,
};
