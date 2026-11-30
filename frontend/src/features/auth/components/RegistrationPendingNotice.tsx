import {Alert, Button} from "@chakra-ui/react";
import {Link as RouterLink} from "react-router";

export const RegistrationPendingNotice = () => (
    <>
        <Alert.Root status="success">
            <Alert.Indicator/>
            <Alert.Content>
                <Alert.Title>Account created</Alert.Title>
                <Alert.Description>
                    An administrator has to approve it before you can sign in. Try signing in again later.
                </Alert.Description>
            </Alert.Content>
        </Alert.Root>
        <Button asChild variant="outline">
            <RouterLink to="/login">Back to sign in</RouterLink>
        </Button>
    </>
);
