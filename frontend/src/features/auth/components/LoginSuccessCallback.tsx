import {useEffect, useRef} from "react";
import {useLocation, useNavigate, useSearchParams} from "react-router";
import {useLoginSuccess} from "@/features/auth/mutations.ts";
import {getErrorCode} from "@/lib/errors.ts";
import steamOpenIdService from "@/features/auth/providers/steam/service.ts";
import {PageSpinner} from "@/features/shared/PageSpinner.tsx";

function LoginSuccessCallback() {
    const navigate = useNavigate();
    const location = useLocation();
    const [searchParams] = useSearchParams();
    const {mutate: loginSuccess} = useLoginSuccess();
    const consumed = useRef(false);

    useEffect(() => {
        if (consumed.current) {
            return;
        }
        const token = searchParams.get("ott");
        if (!token) {
            void navigate("/login?error=missing_token", {replace: true});
            return;
        }
        if (!steamOpenIdService.consumeLoginState(searchParams.get("state"))) {
            void navigate("/login?error=foreign_flow", {replace: true});
            return;
        }
        consumed.current = true;
        void navigate(location.pathname, {replace: true, state: {from: steamOpenIdService.consumeReturnPath()}});
        loginSuccess({ott: token}, {
            onError: error => {
                const code = getErrorCode(error);
                const reason = code === "ACCOUNT_NOT_LINKED" ? "not_linked"
                    : code === "ACCOUNT_PENDING" ? "pending"
                        : code === "ACCOUNT_DISABLED" || code === "ACCOUNT_LOCKED" ? "disabled" : "steam_failed";
                void navigate(`/login?error=${reason}`, {replace: true});
            },
        });
    }, [navigate, searchParams, loginSuccess, location.pathname]);

    return <PageSpinner text="Signing you in…"/>;
}

export default LoginSuccessCallback;
