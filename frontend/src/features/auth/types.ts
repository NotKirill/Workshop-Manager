import type {UseMutationResult} from "@tanstack/react-query";

export interface AuthResponse {
    access_token: string;
    refresh_token: string;
}

export interface AuthRequest {
    login: string;
    password: string;
}

export interface AuthSuccessRequest {
    ott: string;
}

export interface RefreshRequest {
    refresh_token: string;
}

export interface PasswordChangeRequest {
    login: string;
    current_password: string;
    new_password: string;
}

export interface LogoutRequest {
    refresh_token: string;
}

export interface AuthProvider {
    id: string;
    name: string;
    icon: string;
    redirectHook: () => UseMutationResult<{ url: string }, Error, void, unknown>;
}

export interface SteamLoginStart {
    url: string;
    state: string;
}
export interface RegisterRequest {
    username: string;
    password: string;
    accept_privacy: boolean;
}

export interface SteamRegisterRequest {
    ott: string;
    name?: string;
    accept_privacy: boolean;
}

export interface RegistrationResponse {
    status: "ACTIVE" | "PENDING";
    access_token: string | null;
    refresh_token: string | null;
}
