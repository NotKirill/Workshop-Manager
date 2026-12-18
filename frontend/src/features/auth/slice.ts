import {createSlice} from "@reduxjs/toolkit";
import tokenStorage from "@/app/tokenStorage.ts";

interface AuthState {
    // user: User | null;
    isAuthenticated: boolean;
    reauthenticationRequested: boolean;
}

const initialState: AuthState = {
    isAuthenticated: !!tokenStorage.getAccessToken(),
    reauthenticationRequested: false,
};

const authSlice = createSlice({
    name: "auth",
    initialState,
    reducers: {
        setAuthenticated: (state) => {
            state.isAuthenticated = true;
        },
        unsetAuthenticated: (state) => {
            state.isAuthenticated = false;
        },
        requestReauthentication: (state) => {
            state.reauthenticationRequested = true;
        },
        dismissReauthentication: (state) => {
            state.reauthenticationRequested = false;
        },
    },
});

export const {
    setAuthenticated,
    unsetAuthenticated,
    requestReauthentication,
    dismissReauthentication,
} = authSlice.actions;

export default authSlice.reducer;