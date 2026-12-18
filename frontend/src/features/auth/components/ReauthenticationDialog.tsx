import {Text} from "@chakra-ui/react";
import {useLocation, useNavigate} from "react-router";
import {ConfirmDialog} from "@/features/shared/ConfirmDialog.tsx";
import {useLogout} from "@/features/auth/mutations.ts";
import {useAppDispatch, useAppSelector} from "@/app/hooks.ts";
import {dismissReauthentication} from "@/features/auth/slice.ts";

export const ReauthenticationDialog = () => {
    const open = useAppSelector(state => state.auth.reauthenticationRequested);
    const dispatch = useAppDispatch();
    const navigate = useNavigate();
    const location = useLocation();
    const logout = useLogout();
    const signInAgain = () => logout.mutate(undefined, {
        onSettled: () => {
            dispatch(dismissReauthentication());
            void navigate("/login", {replace: true, state: {from: location.pathname + location.search}});
        },
    });
    return (
        <ConfirmDialog open={open} onOpenChange={next => !next && dispatch(dismissReauthentication())} title="Sign in again"
                       confirmLabel="Sign in again" loading={logout.isPending} onConfirm={signInAgain}>
            <Text>
                To keep your account safe, changing sign-in methods or deleting the account needs a sign-in from the
                last few minutes. Sign in again, then repeat it.
            </Text>
        </ConfirmDialog>
    );
};

export default ReauthenticationDialog;
