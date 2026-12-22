import {Box, Button, Input, Link as ChakraLink, Text, VStack} from "@chakra-ui/react";
import {useEffect, useRef, useState} from "react";
import {z} from "zod";
import {Controller, useForm} from "react-hook-form";
import {zodResolver} from "@hookform/resolvers/zod";
import {Link as RouterLink, useLocation, useNavigate, useSearchParams} from "react-router";
import {steamRegisterSchema} from "@/features/auth/schemas.ts";
import {useRegisterBySteam} from "@/features/auth/mutations.ts";
import {providers} from "@/features/auth/constants.ts";
import steamOpenIdService from "@/features/auth/providers/steam/service.ts";
import {AuthCard} from "@/features/auth/components/AuthCard.tsx";
import {PrivacyCheckbox} from "@/features/auth/components/PrivacyCheckbox.tsx";
import {RegistrationPendingNotice} from "@/features/auth/components/RegistrationPendingNotice.tsx";
import ExternalAuthSection from "@/features/auth/components/ExternalAuthSection.tsx";
import {ErrorAlert} from "@/features/shared/ErrorAlert.tsx";
import {Field} from "@/features/shared/Field.tsx";
import {getErrorCode, getErrorMessage} from "@/lib/errors.ts";

type FormInput = z.input<typeof steamRegisterSchema>;
type FormOutput = z.output<typeof steamRegisterSchema>;

const ERROR_TEXTS: Record<string, string> = {
    INVALID_ONE_TIME_TOKEN: "The sign-up form expired. Continue with Steam again to start over.",
    IDENTITY_TAKEN: "This Steam account already belongs to a user. Sign in instead.",
};

export const SteamRegisterPage = () => {
    const navigate = useNavigate();
    const location = useLocation();
    const [searchParams] = useSearchParams();
    const [ott] = useState(() => searchParams.get("ott"));
    const [askName] = useState(() => searchParams.get("ask_name") === "true");
    const checked = useRef(false);
    const {register, handleSubmit, control, formState: {errors}} = useForm<FormInput, unknown, FormOutput>({
        defaultValues: {name: askName ? "" : undefined, acceptPrivacy: false},
        resolver: zodResolver(steamRegisterSchema),
    });
    const {mutate: signUp, isPending, error, data: result} = useRegisterBySteam();

    useEffect(() => {
        if (checked.current) {
            return;
        }
        checked.current = true;
        if (!ott) {
            void navigate("/login?error=missing_token", {replace: true});
            return;
        }
        if (!steamOpenIdService.consumeLoginState(searchParams.get("state"))) {
            void navigate("/login?error=foreign_flow", {replace: true});
            return;
        }
        // Keeps the one-time token out of the address bar and the history
        void navigate(location.pathname, {replace: true});
    }, [navigate, location.pathname, searchParams, ott]);

    if (result?.status === "PENDING") {
        return <AuthCard title="Create account"><RegistrationPendingNotice/></AuthCard>;
    }

    const onSubmit = (data: FormOutput) => {
        if (!ott) {
            return;
        }
        signUp({ott, name: data.name, accept_privacy: data.acceptPrivacy}, {
            onSuccess: response => {
                if (response.status === "ACTIVE") {
                    void navigate("/library", {replace: true});
                }
            },
        });
    };
    const code = getErrorCode(error);
    const expired = code === "INVALID_ONE_TIME_TOKEN";

    return (
        <AuthCard title="Create account"
                  description={askName
                      ? "Steam confirmed your account. Choose how your name is shown to administrators."
                      : "Steam confirmed your account. Your Steam name will be used as your display name; you can change it later in your profile."}>
            <VStack align="stretch" as="form" onSubmit={handleSubmit(onSubmit)} gap="3">
                {askName && (
                    <Field invalid={!!errors.name} label="Display name" errorText={errors.name?.message}>
                        <Input autoComplete="nickname" {...register("name")}/>
                    </Field>
                )}

                <Controller control={control} name="acceptPrivacy" render={({field}) => (
                    <PrivacyCheckbox checked={field.value === true} onChange={field.onChange}
                                     errorText={errors.acceptPrivacy?.message}/>
                )}/>

                {!!error && (
                    <ErrorAlert size="sm" description={(code && ERROR_TEXTS[code])
                        ?? getErrorMessage(error, "Could not create the account")}/>
                )}

                {!expired && (
                    <Button type="submit" loading={isPending} disabled={isPending || !ott} colorPalette="brand" mt="2">
                        Create account
                    </Button>
                )}
            </VStack>

            {expired && <Box><ExternalAuthSection providers={providers}/></Box>}

            <Text textStyle="hint">
                Already have an account? Sign in with it and link Steam in your profile.
            </Text>
            <ChakraLink asChild fontSize="sm" alignSelf="center">
                <RouterLink to="/login">Back to sign in</RouterLink>
            </ChakraLink>
        </AuthCard>
    );
};

export default SteamRegisterPage;
