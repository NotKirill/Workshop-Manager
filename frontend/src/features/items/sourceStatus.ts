import {UNKNOWN_GAME_ID} from "@/features/games/queries.ts";
import type {ItemSummary} from "@/features/items/types.ts";

export const NOT_VISIBLE_REASONS = "Not public, deleted, banned or a wrong id";

export const explainNotVisible = (source: string) =>
    `${NOT_VISIBLE_REASONS}: ${source} gives the same answer for all of these.`;

export const explainHidden = (source: string) => `Not publicly listed on ${source}; works by link`;

export type SourcedItem = Pick<ItemSummary, "modspace" | "source_status" | "game">;

export const isUnavailable = (item: SourcedItem) => item.source_status === "UNAVAILABLE";

export const isNeverSeen = (item: SourcedItem) => isUnavailable(item) && item.game.id === UNKNOWN_GAME_ID;

export const isHidden = (item: SourcedItem) => item.source_status === "HIDDEN";
