import {Button, HStack, Input, NativeSelect, Stack, Text} from "@chakra-ui/react";
import {useState} from "react";
import {useCollections} from "@/features/collections/queries.ts";
import {useChangeCollectionItems} from "@/features/collections/mutations.ts";
import type {CollectionKind} from "@/features/collections/types.ts";
import {UNKNOWN_GAME_ID, useGames} from "@/features/games/queries.ts";
import {notifySuccess} from "@/lib/notify.ts";
import {AppDialog} from "@/features/shared/AppDialog.tsx";
import {Field} from "@/features/shared/Field.tsx";

interface CollectionPickerDialogProps {
    open: boolean;
    onOpenChange: (open: boolean) => void;
    kind: CollectionKind;
    gameId: number | null;
    itemIds: number[];
    mode: "add" | "remove";
}

export const CollectionPickerDialog = ({open, onOpenChange, kind, gameId, itemIds, mode}: CollectionPickerDialogProps) => {
    const [chosenGame, setChosenGame] = useState("");
    const [selected, setSelected] = useState("");
    const [newName, setNewName] = useState("");
    const label = kind === "tags" ? "tag" : "group";
    const {data: games} = useGames();
    const effectiveGame = gameId ?? (chosenGame ? Number(chosenGame) : null);

    const {data: collections} = useCollections(kind, effectiveGame, open);
    const mutation = useChangeCollectionItems(kind);
    const submit = () => {
        if (effectiveGame === null) return;
        mutation.mutate({
            target: selected === "new" ? {name: newName.trim(), gameId: effectiveGame} : Number(selected),
            itemIds,
            mode,
        }, {
            onSuccess: result => {
                const skipped = itemIds.length - result.affected;
                notifySuccess(`${result.affected} item(s) ${mode === "add" ? "added" : "removed"}`
                    + (skipped > 0 ? ` (${skipped} skipped: other game, or ${mode === "add" ? "already in it" : "not in it"})` : ""));
                onOpenChange(false);
            },
        });
    };

    const valid = effectiveGame !== null && selected !== "" && (selected !== "new" || newName.trim().length > 0);
    const gamesWithItems = games?.filter(game => game.item_count > 0 && game.id !== UNKNOWN_GAME_ID) ?? [];
    return (
        <AppDialog open={open} onOpenChange={onOpenChange} title={mode === "add" ? `Add to ${label}` : `Remove from ${label}`} lazy footer={<>
            <HStack>
                <Button variant="outline" onClick={() => onOpenChange(false)}>Cancel</Button>
                <Button colorPalette="brand" disabled={!valid} loading={mutation.isPending} onClick={submit}>
                    {mode === "add" ? "Add" : "Remove"}
                </Button>
            </HStack>
        </>}>
            <Stack gap="3">
                {gameId === null && (
                    <Field label="Game" helperText={`${label[0].toUpperCase()}${label.slice(1)}s belong to one game; selected items of other games are skipped.`}>
                        <NativeSelect.Root>
                            <NativeSelect.Field value={chosenGame} onChange={event => {
                                setChosenGame(event.target.value);
                                setSelected("");
                            }}>
                                <option value="">Choose…</option>
                                {gamesWithItems.map(game => <option key={game.id} value={game.id}>{game.name}</option>)}
                            </NativeSelect.Field>
                            <NativeSelect.Indicator/>
                        </NativeSelect.Root>
                    </Field>
                )}
                {effectiveGame !== null && (
                    <Field label={label[0].toUpperCase() + label.slice(1)}>
                        <NativeSelect.Root>
                            <NativeSelect.Field value={selected}
                                                onChange={event => setSelected(event.target.value)}>
                                <option value="">Choose…</option>
                                {collections?.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
                                {mode === "add" && <option value="new">+ New {label}…</option>}
                            </NativeSelect.Field>
                            <NativeSelect.Indicator/>
                        </NativeSelect.Root>
                    </Field>
                )}
                {selected === "new" && (
                    <Field label="Name">
                        <Input value={newName} maxLength={100} onChange={event => setNewName(event.target.value)}/>
                    </Field>
                )}
                <Text textStyle="hint">{itemIds.length} item(s) selected.</Text>
            </Stack>
        </AppDialog>
    );
};

export default CollectionPickerDialog;
