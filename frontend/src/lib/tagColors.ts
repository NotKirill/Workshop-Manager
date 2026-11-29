export const TAG_COLORS = ["GRAY", "RED", "ORANGE", "YELLOW", "GREEN", "TEAL", "BLUE", "CYAN", "PURPLE", "PINK"] as const;

export type TagColor = typeof TAG_COLORS[number];

export const tagPalette = (color: TagColor | null | undefined): string => (color ?? "PURPLE").toLowerCase();
