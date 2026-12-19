import {
    Badge,
    Button,
    Card,
    Container,
    Heading,
    HStack,
    Image,
    Input,
    Link,
    Stack,
    Text,
} from "@chakra-ui/react";
import {useState} from "react";
import {useSearchParams} from "react-router";
import {useMe} from "@/features/auth/queries.ts";
import {
    useRemoveIdentity,
    useRenameProfile,
    useSetIdentity,
    useStartSteamLink
} from "@/features/users/mutations.ts";
import SteamIcon from "@/assets/steam.svg";
import {formatDate} from "@/lib/format.ts";
import {notifySuccess} from "@/lib/notify.ts";
import type {AuthSource, Permission, Profile} from "@/features/users/types.ts";
import {ErrorAlert} from "@/features/shared/ErrorAlert.tsx";
import {redirectErrorMessage} from "@/features/auth/redirectErrors.ts";
import {Field} from "@/features/shared/Field.tsx";
import {PasswordCard} from "@/features/users/components/PasswordCard.tsx";
import {StorageCard} from "@/features/users/components/StorageCard.tsx";
import {DeleteAccountCard} from "@/features/users/components/DeleteAccountCard.tsx";
import {ConfirmDialog} from "@/features/shared/ConfirmDialog.tsx";
import {DEFAULT_PERMISSIONS} from "@/features/users/permissions.ts";

// Long TODO: email disabled for now
const DEFAULT_PERMISSION_SET = new Set<Permission>(DEFAULT_PERMISSIONS);

const IdentityRow = ({profile, provider, label, removeOnly = false}: {
    profile: Profile;
    provider: AuthSource;
    label: string;
    removeOnly?: boolean
}) => {
    const current = profile.identities.find(identity => identity.provider === provider);
    const [value, setValue] = useState(current?.key ?? "");
    const save = useSetIdentity();
    const remove = useRemoveIdentity();
    const [confirmRemove, setConfirmRemove] = useState(false);
    return (
        <Field label={label} helperText={removeOnly ? "Email sign-in is turned off for now; you can only remove it." : undefined}>
            <HStack w="full">
                <Input value={value} readOnly={removeOnly} onChange={event => setValue(event.target.value)}/>
                {!removeOnly && (
                    <Button variant="outline" disabled={!value.trim() || value === current?.key} loading={save.isPending}
                            onClick={() => save.mutate({provider, key: value},
                                {onSuccess: () => notifySuccess(`${label} saved`)})}>Save</Button>
                )}
                {current && (
                    <Button variant="ghost" colorPalette="red" onClick={() => setConfirmRemove(true)}>Remove</Button>
                )}
            </HStack>
            <ConfirmDialog open={confirmRemove} onOpenChange={setConfirmRemove} destructive
                           title={`Remove the ${label.toLowerCase()} sign-in?`} confirmLabel="Remove"
                           loading={remove.isPending}
                           onConfirm={() => remove.mutate(provider, {
                               onSuccess: () => {
                                   setValue("");
                                   setConfirmRemove(false);
                               },
                           })}>
                You can no longer sign in with it. Your other sign-in methods keep working.
            </ConfirmDialog>
        </Field>
    );
};

export const ProfilePage = () => {
    const [searchParams] = useSearchParams();
    const {data: profile} = useMe();
    const [name, setName] = useState<string | null>(null);

    const rename = useRenameProfile();
    const linkSteam = useStartSteamLink();
    const removeIdentity = useRemoveIdentity();
    const [confirmUnlink, setConfirmUnlink] = useState(false);

    if (!profile) return null;
    const steam = profile.identities.find(identity => identity.provider === "STEAM");
    const storedKey = (provider: AuthSource) =>
        profile.identities.find(identity => identity.provider === provider)?.key ?? "none";
    const error = searchParams.get("error");
    const isAdmin = profile.permissions.some(info => info.permission === "USERS_MANAGE");
    const extraPermissions = profile.permissions.filter(info => !DEFAULT_PERMISSION_SET.has(info.permission));

    return (
        <Container maxW="3xl" py="6">
            <Stack gap="6">
                <Heading size="xl">Profile</Heading>
                {error && (
                    <ErrorAlert title={redirectErrorMessage(error, "Steam account could not be linked.")}/>
                )}
                <Card.Root>
                    <Card.Body gap="4">
                        <Stack gap="2">
                            <Text color="fg.muted">Member since {formatDate(profile.time_created)} · {profile.item_count} item(s)</Text>
                            {extraPermissions.length > 0 && (
                                <HStack wrap="wrap">{extraPermissions.map(info => (
                                    <Badge key={info.permission} colorPalette="purple" title={info.description ?? undefined}>
                                        {info.name}
                                    </Badge>
                                ))}</HStack>
                            )}
                        </Stack>
                        <Field label="Display name">
                            <HStack w="full">
                                <Input value={name ?? profile.name} onChange={event => setName(event.target.value)}/>
                                <Button variant="outline" disabled={!name || name === profile.name}
                                        loading={rename.isPending} onClick={() => rename.mutate(name ?? "", {
                                            onSuccess: () => {
                                                setName(null);
                                                notifySuccess("Name updated");
                                            },
                                        })}>Save</Button>
                            </HStack>
                        </Field>
                    </Card.Body>
                </Card.Root>

                <Card.Root>
                    <Card.Body gap="4">
                        <Heading size="md">Sign-in methods</Heading>
                        <IdentityRow key={storedKey("LOCAL_USERNAME")} profile={profile} provider="LOCAL_USERNAME" label="Username"/>
                        {storedKey("LOCAL_EMAIL") !== "none" && (
                            <IdentityRow key={storedKey("LOCAL_EMAIL")} profile={profile} provider="LOCAL_EMAIL" label="Email" removeOnly/>
                        )}
                        <HStack justify="space-between" borderWidth="1px" borderRadius="md" p="3">
                            <HStack>
                                <Image src={SteamIcon} alt="" boxSize="24px"/>
                                {steam ? (
                                    <Link href={`https://steamcommunity.com/profiles/${steam.key}`} target="_blank"
                                          rel="noopener noreferrer">Steam account {steam.key}</Link>
                                ) : <Text>No Steam account linked</Text>}
                            </HStack>
                            {steam ? (
                                <Button size="sm" variant="ghost" colorPalette="red"
                                        onClick={() => setConfirmUnlink(true)}>Unlink</Button>
                            ) : (
                                <Button size="sm" variant="outline" loading={linkSteam.isPending}
                                        onClick={() => linkSteam.mutate()}>Link Steam account</Button>
                            )}
                        </HStack>
                    </Card.Body>
                </Card.Root>

                <ConfirmDialog open={confirmUnlink} onOpenChange={setConfirmUnlink} destructive
                               title="Unlink the Steam account?" confirmLabel="Unlink" loading={removeIdentity.isPending}
                               onConfirm={() => removeIdentity.mutate("STEAM", {onSuccess: () => setConfirmUnlink(false)})}>
                    You can no longer sign in with Steam. Your other sign-in methods keep working.
                </ConfirmDialog>
                <StorageCard/>

                <PasswordCard key={String(profile.has_password)} hasPassword={profile.has_password}/>

                {!isAdmin && <DeleteAccountCard hasPassword={profile.has_password}/>}
            </Stack>
        </Container>
    );
};

export default ProfilePage;
