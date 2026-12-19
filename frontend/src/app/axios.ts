import axios, {type InternalAxiosRequestConfig} from "axios";
import tokenStorage from "@/app/tokenStorage.ts";
import type {AuthResponse} from "@/features/auth/types.ts";
import authApi from "@/features/auth/api.ts";
import authService from "@/features/auth/service.ts";
import {getErrorCode, REAUTHENTICATION_REQUIRED} from "@/lib/errors.ts";

interface CustomRequestConfig extends InternalAxiosRequestConfig {
    _retry?: boolean;
}

export const publicApi = axios.create({
    baseURL: "/api",
    timeout: 10000,
    headers: {
        "Content-Type": "application/json",
    },
});

export const privateApi = axios.create({
    baseURL: "/api",
    timeout: 10000,
    headers: {
        "Content-Type": "application/json",
    },
});

privateApi.interceptors.request.use(
    config => {
        const token = tokenStorage.getAccessToken();
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
    },
    error => {
        const rejectError = error instanceof Error ? error : new Error(String(error));
        return Promise.reject(rejectError);
    }
);

let refreshPromise: Promise<AuthResponse> | null = null;

const refreshTokens = async (refreshToken: string): Promise<AuthResponse> => {
    refreshPromise ??= authApi.refresh({refresh_token: refreshToken}).finally(() => {
        refreshPromise = null;
    });
    const tokens = await refreshPromise;
    authService.saveAuth(tokens);
    return tokens;
};

const expiresAt = (token: string): number | null => {
    try {
        const payload = JSON.parse(atob(token.split(".")[1].replaceAll("-", "+").replaceAll("_", "/"))) as {
            exp?: number
        };
        return payload.exp === undefined ? null : payload.exp * 1000;
    } catch {
        return null;
    }
};

export const ensureFreshAccessToken = async (minValidityMs = 60_000): Promise<void> => {
    const token = tokenStorage.getAccessToken();
    const refreshToken = tokenStorage.getRefreshToken();
    if (!token || !refreshToken) return;
    const expiry = expiresAt(token);
    if (expiry !== null && expiry - Date.now() < minValidityMs) await refreshTokens(refreshToken);
};

privateApi.interceptors.response.use(
    response => response,
    async (error: unknown) => {
        if (!axios.isAxiosError(error)) {
            throw error instanceof Error ? error : new Error(String(error));
        }

        const originalRequest = error.config as CustomRequestConfig | undefined;

        if (error.response?.status === 401 && originalRequest && !originalRequest._retry) {
            originalRequest._retry = true;

            const refreshToken = tokenStorage.getRefreshToken();
            if (!refreshToken) throw error;

            try {
                const tokens = await refreshTokens(refreshToken);
                originalRequest.headers.Authorization = `Bearer ${tokens.access_token}`;

                return privateApi(originalRequest);
            } catch (refreshError) {
                if (axios.isAxiosError(refreshError) && refreshError.response?.status === 401) {
                    authService.clearAuth();
                }
                throw error;
            }
        }

        if (error.response?.status === 403 && getErrorCode(error) === REAUTHENTICATION_REQUIRED) {
            authService.requestReauthentication();
        }

        throw error;
    }
);