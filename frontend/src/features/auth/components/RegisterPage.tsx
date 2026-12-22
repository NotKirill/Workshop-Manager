import {Box, Button, HStack, Input, Link as ChakraLink, Separator, Spinner, Text, VStack} from "@chakra-ui/react";
import {z} from "zod";
import {Controller, useForm, useWatch} from "react-hook-form";
import {zodResolver} from "@hookform/resolvers/zod";
import {Link as RouterLink, useNavigate} from "react-router";
import {registerSchema} from "@/features/auth/schemas.ts";
import {useRegister} from "@/features/auth/mutations.ts";
import {providers} from "@/features/auth/constants.ts";
import {AuthCard} from "@/features/auth/components/AuthCard.tsx";
import {PasswordRules} from "@/features/auth/components/PasswordRules.tsx";
import {PrivacyCheckbox} from "@/features/auth/components/PrivacyCheckbox.tsx";
import {RegistrationPendingNotice} from "@/features/auth/components/RegistrationPendingNotice.tsx";
import ExternalAuthSection from "@/features/auth/components/ExternalAuthSection.tsx";
import {usePublicInfo} from "@/features/public/queries.ts";
import {ErrorAlert} from "@/features/shared/ErrorAlert.tsx";
import {Field} from "@/features/shared/Field.tsx";
import {getErrorCode, getErrorMessage} from "@/lib/errors.ts";

type FormInput = z.input<typeof registerSchema>;
type FormOutput = z.output<typeof registerSchema>;

const SignInLink = () => (
    <ChakraLink asChild fontSize="sm" alignSelf="center">
        <RouterLink to="/login">Already have an account? Sign in</RouterLink>
    </ChakraLink>
);

export const RegisterPage = () => {
    const navigate = useNavigate();
    const {data: info, isPending: infoPending} = usePublicInfo();
    const {register, handleSubmit, control, formState: {errors}} = useForm<FormInput, unknown, FormOutput>({
        defaultValues: {username: "", password: "", repeatPassword: "", acceptPrivacy: false},
        resolver: zodResolver(registerSchema),
    });
    const watchedPassword = useWatch({control, name: "password"});
    const password = typeof watchedPassword === "string" ? watchedPassword : "";
    const {mutate: signUp, isPending, error, data: result} = useRegister();

    if (infoPending) {
        return <AuthCard title="Create account"><Spinner alignSelf="center"/></AuthCard>;
    }
    if (!info || info.registration === "CLOSED") {
        return (
            <AuthCard title="Create account" description="Registration is closed. Accounts are created by an administrator.">
                <SignInLink/>
            </AuthCard>
        );
    }
    if (result?.status === "PENDING") {
        return <AuthCard title="Create account"><RegistrationPendingNotice/></AuthCard>;
    }

    const onSubmit = (data: FormOutput) => {
        signUp({username: data.username, password: data.password, accept_privacy: data.acceptPrivacy}, {
            onSuccess: response => {
                if (response.status === "ACTIVE") {
                    void navigate("/library", {replace: true});
                }
            },
        });
    };
    const errorMessage = getErrorCode(error) === "IDENTITY_TAKEN"
        ? "This username is taken"
        : getErrorMessage(error, "Could not create the account");

    return (
        <AuthCard title="Create account" maxW="xl"
                  description={info.registration === "APPROVAL"
                      ? "An administrator approves new accounts. You can sign in after that."
                      : "Sign up with a username and a password, or with Steam."}>
            <VStack align="stretch" as="form" onSubmit={handleSubmit(onSubmit)} gap="3">
                <Field invalid={!!errors.username} label="Username" errorText={errors.username?.message}
                       helperText="3-50 letters, digits or single hyphens. You sign in with it.">
                    <Input autoComplete="username" {...register("username")}/>
                </Field>

                <Field invalid={!!errors.password} label="Password"
                       helperText={<PasswordRules password={password}/>} errorText={errors.password?.message}>
                    <Input type="password" autoComplete="new-password" {...register("password")}/>
                </Field>

                <Field invalid={!!errors.repeatPassword} label="Repeat password" errorText={errors.repeatPassword?.message}>
                    <Input type="password" autoComplete="new-password" {...register("repeatPassword")}/>
                </Field>

                <Controller control={control} name="acceptPrivacy" render={({field}) => (
                    <PrivacyCheckbox checked={field.value === true} onChange={field.onChange}
                                     errorText={errors.acceptPrivacy?.message}/>
                )}/>

                <Text textStyle="hint">
                    There is no email address, so a forgotten password can only be reset by an administrator.
                </Text>

                {!!error && <ErrorAlert size="sm" description={errorMessage}/>}

                <Button type="submit" loading={isPending} disabled={isPending} colorPalette="brand" mt="2">
                    Create account
                </Button>
            </VStack>

            <HStack>
                <Separator flex="1"/>
                <Text color="fg.muted">or</Text>
                <Separator flex="1"/>
            </HStack>

            <Box>
                <ExternalAuthSection providers={providers}/>
            </Box>

            <SignInLink/>
        </AuthCard>
    );
};

export default RegisterPage;
