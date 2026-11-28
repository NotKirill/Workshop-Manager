import type {ModspaceType} from "@/lib/apiTypes.ts";

export interface StorageOverview {
    shared_backup_bytes: number;
    upload_bytes: number;
    source_media_bytes: number;
    own_media_bytes: number;
    default_quota_bytes: number;
    max_backup_size_bytes: number;
    auto_backup_enabled: boolean;
    orphaned_items: number;
    orphan_grace_days: number;
}

export interface UserStorage {
    user_id: number;
    name: string;
    upload_bytes: number;
    kept_bytes: number;
    dropped_bytes: number;
    media_bytes: number;
    quota_bytes: number;
    custom_quota: boolean;
}

export interface ItemStorage {
    internal_id: number;
    modspace: ModspaceType;
    original_id: string;
    title: string | null;
    game_id: number;
    game_name: string | null;
    bytes: number;
    revisions: number;
    users: number;
    keepers: number;
}

export interface GameStorage {
    game_id: number;
    name: string | null;
    bytes: number;
    items: number;
}

export type CleanupKind = "SHARED" | "UPLOADS";

export interface StorageCleanupRequest {
    kind: CleanupKind;
    internal_id?: number;
    game_id?: number;
    user_id?: number;
    older_than_days?: number;
    larger_than_bytes?: number;
    unkept_only?: boolean;
    keep_latest?: number;
}

export interface StorageCleanupResult {
    revisions: number;
    items: number;
    bytes: number;
}
