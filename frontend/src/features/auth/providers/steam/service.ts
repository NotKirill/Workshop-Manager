const LOGIN_STATE_KEY = "steam_login_state";
const RETURN_PATH_KEY = "steam_login_return";

export const steamOpenIdService = {
    saveLoginState: (state: string, returnPath: string | null) => {
        sessionStorage.setItem(LOGIN_STATE_KEY, state);
        if (returnPath) sessionStorage.setItem(RETURN_PATH_KEY, returnPath);
        else sessionStorage.removeItem(RETURN_PATH_KEY);
    },

    consumeReturnPath: (): string | null => {
        const path = sessionStorage.getItem(RETURN_PATH_KEY);
        sessionStorage.removeItem(RETURN_PATH_KEY);
        return path;
    },

    consumeLoginState: (state: string | null): boolean => {
        const expected = sessionStorage.getItem(LOGIN_STATE_KEY);
        sessionStorage.removeItem(LOGIN_STATE_KEY);
        return expected !== null && state === expected;
    },

    redirectToSteamLogin: (url: string) => {
        const isValidSteamUrl = (urlToCheck: string) => {
            try {
                const url = new URL(urlToCheck);
                return url.origin === 'https://steamcommunity.com' && url.pathname.startsWith('/openid');
            } catch {
                return false;
            }
        }

        if (!isValidSteamUrl(url)) {
            throw new Error("Invalid Steam OpenID URL provided");
        }

        globalThis.location.href = url;
    },
};
export default steamOpenIdService;