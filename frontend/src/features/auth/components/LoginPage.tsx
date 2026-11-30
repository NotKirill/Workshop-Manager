import {Box, HStack, Link as ChakraLink, Separator, Text} from "@chakra-ui/react";
import {Link as RouterLink, useSearchParams} from "react-router";
import {AuthenticationSection} from "@/features/auth/components/AuthenticationSection.tsx";
import {AuthCard} from "@/features/auth/components/AuthCard.tsx";
import {providers} from "@/features/auth/constants.ts";
import ExternalAuthSection from "@/features/auth/components/ExternalAuthSection.tsx";
import {ErrorAlert} from "@/features/shared/ErrorAlert.tsx";
import {redirectErrorMessage} from "@/features/auth/redirectErrors.ts";
import {usePublicInfo} from "@/features/public/queries.ts";

const LoginPage = () => {
    const [searchParams] = useSearchParams();
    const error = searchParams.get("error");
    const {data: info} = usePublicInfo();
    const canSignUp = !!info && info.registration !== "CLOSED";

    return (
        <AuthCard title="Workshop Manager"
                  description={<>
                      Sign in to your mod library.{info?.registration === "CLOSED" && " Accounts are created by an administrator."}
                  </>}>
            {error && (
                <ErrorAlert description={redirectErrorMessage(error, "Sign-in failed.")}/>
            )}

            <AuthenticationSection/>

            <HStack>
                <Separator flex="1"/>
                <Text color="fg.muted">or</Text>
                <Separator flex="1"/>
            </HStack>

            <Box>
                <ExternalAuthSection providers={providers}/>
            </Box>

            {canSignUp && (
                <ChakraLink asChild fontSize="sm" alignSelf="center">
                    <RouterLink to="/register">No account yet? Create one</RouterLink>
                </ChakraLink>
            )}
        </AuthCard>
    );
};

export default LoginPage;
