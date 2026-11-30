export type RegistrationMode = "CLOSED" | "APPROVAL" | "OPEN";

export interface PublicInfo {
    public_page: boolean;
    stats: boolean;
    registration: RegistrationMode;
    contact: string | null;
}

export interface PublicStats {
    users: number | null;
    items: number | null;
    steam_items: number | null;
    local_items: number | null;
    library_entries: number | null;
    games: number | null;
    backup_bytes: number | null;
    backup_revisions: number | null;
    computed_at: string;
}
