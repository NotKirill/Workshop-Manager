import {Button} from "@chakra-ui/react";
import {Link as RouterLink} from "react-router";
import {AppAlert} from "@/features/shared/AppAlert.tsx";

export const RegistrationPendingNotice = () => (
    <>
        <AppAlert status="success" title="Account created"
                  description="An administrator has to approve it before you can sign in. Try signing in again later."/>
        <Button asChild variant="subtle">
            <RouterLink to="/login">Back to sign in</RouterLink>
        </Button>
    </>
);
