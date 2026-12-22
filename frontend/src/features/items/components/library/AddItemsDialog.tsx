import {
    Alert,
    Badge,
    Box,
    Button,
    Checkbox,
    FileUpload,
    HStack,
    Icon,
    Input,
    Link,
    NativeSelect,
    Progress,
    Stack,
    Tabs,
    Text,
    Textarea,
} from "@chakra-ui/react";
import {useRef, useState} from "react";
import {Link as RouterLink, useNavigate} from "react-router";
import {LuUpload} from "react-icons/lu";
import {useRegisterExternalItems, useRegisterLocalItem, useUploadVersions} from "@/features/items/mutations.ts";
import {AutoBackupCheckbox} from "@/features/items/components/AutoBackupCheckbox.tsx";
import {GamePicker, type PickedGame} from "@/features/games/components/GamePicker.tsx";
import {MarkupEditor} from "@/features/shared/markup/MarkupEditor.tsx";
import {notifySuccess} from "@/lib/notify.ts";
import {getCodeMessage} from "@/lib/errors.ts";
import {modspaceLabels} from "@/lib/format.ts";
import {usePermissions} from "@/features/auth/queries.ts";
import {useServerSettings} from "@/features/settings/queries.ts";
import {externalModspaces, parseReferences} from "@/features/items/modspaceReferences.ts";
import {explainNotVisible, NOT_VISIBLE_REASONS} from "@/features/items/sourceStatus.ts";
import type {ModspaceType} from "@/lib/apiTypes.ts";
import type {RegistrationResult, RegistrationStatus} from "@/features/items/types.ts";
import {AppDialog} from "@/features/shared/AppDialog.tsx";
import {Field} from "@/features/shared/Field.tsx";

const statusColors: Record<RegistrationStatus, string> = {
    REGISTERED: "green",
    ALREADY_REGISTERED: "blue",
    INVALID: "red",
    FAILED: "red",
};

const REASON_TEXTS: Record<string, string> = {
    INVALID_ID: "Not a valid id for this modspace",
    SOURCE_UNAVAILABLE: "No longer available at its source; the details saved here are used",
    SOURCE_UNKNOWN: NOT_VISIBLE_REASONS,
    CONCURRENT_CHANGE: "Changed at the same time, please retry",
    NOT_RETURNED_BY_SOURCE: "The modspace did not answer for this item, please retry",
};

const registrationReasonText = (reason: string): string =>
    REASON_TEXTS[reason] ?? getCodeMessage(reason) ?? "Could not be registered";

const isNotVisible = (result: RegistrationResult) => result.reason === "SOURCE_UNKNOWN";

const countItems = (results: RegistrationResult[]) =>
    new Set(results.map(result => `${result.modspace}-${result.original_id}`)).size;

const NotVisibleWarning = ({results}: { results: RegistrationResult[] }) => {
    const hidden = results.filter(isNotVisible);
    if (hidden.length === 0) return null;
    const count = countItems(hidden);
    const total = countItems(results);
    const source = [...new Set(hidden.map(result => modspaceLabels[result.modspace]))].join(", ");
    return (
        <Alert.Root status="warning">
            <Alert.Indicator/>
            <Alert.Content>
                <Alert.Title>
                    {total === 1 ? "This item isn't" : `${count} of ${total} items ${count === 1 ? "isn't" : "aren't"}`} visible
                    on {source}
                </Alert.Title>
                <Alert.Description>
                    {explainNotVisible(source)} You'll find what was added under “Unknown game”; the details fill in by
                    themselves once {source} shows them.
                </Alert.Description>
            </Alert.Content>
        </Alert.Root>
    );
};

const ResultsList = ({results}: { results: RegistrationResult[] }) => (
    <Stack gap="1" maxH="260px" overflowY="auto" bg="bg.subtle" borderRadius="l2" p="2">
        {results.map(result => (
            <HStack key={`${result.modspace}-${result.original_id}-${result.dependency_of ?? ""}`}
                    justify="space-between" gap="2" fontSize="sm">
                <Box minW="0" flex="1">
                    {result.personal_id ? (
                        <Link asChild color="brand.fg">
                            <RouterLink to={`/items/${result.personal_id}`}>
                                {result.title ?? result.original_id}
                            </RouterLink>
                        </Link>
                    ) : (
                        <Text truncate>{result.original_id}</Text>
                    )}
                    {result.dependency_of && <Text as="span" color="fg.muted"> (dependency)</Text>}
                    {result.reason && (
                        <Text color="fg.muted" fontSize="xs">{registrationReasonText(result.reason)}</Text>
                    )}
                </Box>
                {isNotVisible(result) ? <Badge colorPalette="orange">NOT VISIBLE</Badge>
                    : <Badge colorPalette={statusColors[result.status]}>{result.status.replace("_", " ")}</Badge>}
            </HStack>
        ))}
    </Stack>
);

const ExternalForm = ({onDone}: { onDone: () => void }) => {
    const [references, setReferences] = useState("");
    const [idsModspace, setIdsModspace] = useState<ModspaceType>(externalModspaces[0].type);
    const [autoBackup, setAutoBackup] = useState(false);
    const [includeDependencies, setIncludeDependencies] = useState(false);
    const [results, setResults] = useState<RegistrationResult[] | null>(null);

    const parsed = parseReferences(references, idsModspace);

    const mutation = useRegisterExternalItems();
    const register = () => mutation.mutate({items: parsed.items, autoBackup, includeDependencies}, {
        onSuccess: data => {
            setResults(data.results);
            setReferences("");
            const added = data.results.filter(r => r.status === "REGISTERED").length;
            notifySuccess(`${added} item(s) added`);
        },
    });

    const count = parsed.count;
    return (
            <Stack gap="4">
                <Field invalid={parsed.unrecognized.length > 0} label="Links or ids" helperText={<>One per line (or separated by spaces/commas). {count > 0 && `${count} item(s).`}</>} errorText={<>Not recognized, will be skipped: {parsed.unrecognized.join(", ")}</>}>
                    <Textarea rows={6} value={references} onChange={event => setReferences(event.target.value)}
                              placeholder={"https://steamcommunity.com/sharedfiles/filedetails/?id=105982362\n180925247"}/>
                </Field>
                <Field label="Plain ids are from" helperText="Links are recognized by their address.">
                    <NativeSelect.Root>
                        <NativeSelect.Field value={idsModspace}
                                            onChange={event => setIdsModspace(event.target.value as ModspaceType)}>
                            {externalModspaces.map(modspace => (
                                <option key={modspace.type} value={modspace.type}>{modspace.label}</option>
                            ))}
                        </NativeSelect.Field>
                        <NativeSelect.Indicator/>
                    </NativeSelect.Root>
                </Field>
                <AutoBackupCheckbox checked={autoBackup} onChange={setAutoBackup}/>
                <Checkbox.Root checked={includeDependencies}
                               onCheckedChange={event => setIncludeDependencies(event.checked === true)}>
                    <Checkbox.HiddenInput/>
                    <Checkbox.Control/>
                    <Checkbox.Label>Also add required items (dependencies) and items of collections</Checkbox.Label>
                </Checkbox.Root>
                {results && <NotVisibleWarning results={results}/>}
                {results && <ResultsList results={results}/>}
                <HStack justify="flex-end">
                    {results && <Button variant="ghost" onClick={onDone}>Close</Button>}
                    <Button colorPalette="brand" loading={mutation.isPending} disabled={count === 0}
                            onClick={register}>
                        Add {count > 0 ? count : ""} item(s)
                    </Button>
                </HStack>
            </Stack>
    );
};

const titleFromFile = (file: File) => file.name.replace(/\.[^.]+$/, "").replace(/_+/g, " ").trim();

const LocalForm = ({onDone}: { onDone: () => void }) => {
    const can = usePermissions();
    const mayUpload = can("CONTENT_IMPORT");
    const navigate = useNavigate();
    const [game, setGame] = useState<PickedGame | null>(null);
    const [title, setTitle] = useState("");
    const [description, setDescription] = useState("");
    const [commentary, setCommentary] = useState("");
    const [files, setFiles] = useState<File[]>([]);
    const [progress, setProgress] = useState<{ index: number; percent: number; storing: boolean } | null>(null);
    const uploadAbort = useRef<AbortController | null>(null);
    const maxFiles = useServerSettings().data?.max_revisions_limit ?? 1;

    const register = useRegisterLocalItem();
    const upload = useUploadVersions();
    const busy = register.isPending || upload.isPending;

    const openItem = (id: number) => {
        onDone();
        void navigate(`/items/${id}`);
    };

    const create = () => register.mutate({
        game_id: game && "id" in game ? game.id : null,
        game_name: game && "name" in game ? game.name : null,
        title: title.trim(),
        description: description.trim() || null,
        user_commentary: commentary.trim() || null,
    }, {
        onSuccess: data => {
            const id = data.results[0]?.personal_id;
            if (!id) {
                onDone();
                return;
            }
            if (files.length === 0) {
                notifySuccess("Local item created");
                openItem(id);
                return;
            }
            uploadAbort.current = new AbortController();
            upload.mutate({
                id, files, signal: uploadAbort.current.signal,
                onProgress: (index, percent, storing) => setProgress({index, percent, storing}),
            }, {
                onSuccess: () => notifySuccess("Local item created", `${files.length} file(s) stored`),
                onSettled: () => openItem(id),
            });
        },
    });

    const valid = title.trim().length > 0 && game !== null;
    return (
        <Stack gap="4">
            <Field required label="Game">
                <GamePicker onChange={setGame}/>
            </Field>
            {mayUpload && (
                <Field label="Files"
                       helperText={`Optional, you can add files later too. Each file is kept as a version of this item, oldest first (up to ${maxFiles}). Zip folders before adding them.`}>
                    <FileUpload.Root maxFiles={maxFiles} disabled={busy} onFileChange={details => {
                        setFiles(details.acceptedFiles);
                        const first = details.acceptedFiles[0];
                        if (first && title.trim().length === 0) setTitle(titleFromFile(first));
                    }}>
                        <FileUpload.HiddenInput/>
                        <FileUpload.Dropzone w="full" minH="20">
                            <Icon size="lg" color="fg.muted"><LuUpload/></Icon>
                            <FileUpload.DropzoneContent>
                                <Box>Drop files here or click to choose</Box>
                            </FileUpload.DropzoneContent>
                        </FileUpload.Dropzone>
                        <FileUpload.List showSize clearable/>
                    </FileUpload.Root>
                </Field>
            )}
            <Field required label="Title">
                <Input value={title} onChange={event => setTitle(event.target.value)}/>
            </Field>
            <Field label="Description">
                <MarkupEditor value={description} onChange={setDescription} format="markdown" rows={4}/>
            </Field>
            <Field label="Your notes">
                <MarkupEditor value={commentary} onChange={setCommentary} format="markdown" rows={2}/>
            </Field>
            {upload.isPending && progress && (
                <Stack gap="1">
                    <HStack justify="space-between" gap="2">
                        <Text fontSize="sm">
                            {progress.storing
                                ? `Saving file ${progress.index + 1} of ${files.length}…`
                                : `Uploading file ${progress.index + 1} of ${files.length}: ${progress.percent}%.`}
                            {" "}Keep this window open until it finishes.
                        </Text>
                        <Button size="2xs" variant="ghost" disabled={progress.storing}
                                onClick={() => uploadAbort.current?.abort()}>
                            Cancel
                        </Button>
                    </HStack>
                    <Progress.Root value={progress.storing ? null : progress.percent} size="sm" colorPalette="brand">
                        <Progress.Track><Progress.Range/></Progress.Track>
                    </Progress.Root>
                </Stack>
            )}
            <HStack justify="flex-end">
                <Button colorPalette="brand" loading={busy} disabled={!valid} onClick={create}>
                    Create local item
                </Button>
            </HStack>
        </Stack>
    );
};

export const AddItemsDialog = ({open, onOpenChange}: { open: boolean; onOpenChange: (open: boolean) => void }) => {
    const can = usePermissions();
    const canRegister = can("ITEMS_REGISTER");
    const canWrite = can("ITEMS_WRITE");
    return (
    <AppDialog open={open} onOpenChange={onOpenChange} title="Add items" size="lg" lazy closeButton>
        <Tabs.Root defaultValue={canRegister ? "steam" : "local"} variant="enclosed">
            <Tabs.List mb="4">
                {canRegister && <Tabs.Trigger value="steam">By link or ID</Tabs.Trigger>}
                {canWrite && <Tabs.Trigger value="local">Local item</Tabs.Trigger>}
            </Tabs.List>
            <Tabs.Content value="steam">
                <ExternalForm onDone={() => onOpenChange(false)}/>
            </Tabs.Content>
            <Tabs.Content value="local">
                <LocalForm onDone={() => onOpenChange(false)}/>
            </Tabs.Content>
        </Tabs.Root>
    </AppDialog>
    );
};

export default AddItemsDialog;
