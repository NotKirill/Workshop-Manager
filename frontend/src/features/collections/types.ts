import type {TagColor} from "@/lib/tagColors.ts";

export interface Collection {
    id: number;
    name: string;
    game_id: number;
    item_count: number;
    color: TagColor | null;
}

export type CollectionKind = "tags" | "groups";
