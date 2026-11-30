import type {TagColor} from "@/lib/tagColors.ts";

export interface Organizer {
    id: number;
    name: string;
    game_id: number;
    item_count: number;
    color: TagColor | null;
}

export type OrganizerKind = "tags" | "groups";
