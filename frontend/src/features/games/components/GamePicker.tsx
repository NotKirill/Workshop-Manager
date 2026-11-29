import {Combobox, createListCollection, useFilter} from "@chakra-ui/react";
import {useMemo, useState} from "react";
import {UNKNOWN_GAME_ID, useGames} from "@/features/games/queries.ts";

export type PickedGame = { id: number } | { name: string };

const NEW_GAME = "new";

interface GamePickerProps {
    onChange: (game: PickedGame | null) => void;
}

export const GamePicker = ({onChange}: GamePickerProps) => {
    const {data: games} = useGames();
    const filter = useFilter({sensitivity: "base"});
    const [query, setQuery] = useState("");

    const collection = useMemo(() => {
        const known = (games ?? []).filter(game => game.id !== UNKNOWN_GAME_ID);
        const name = query.trim();
        const items = known
            .filter(game => filter.contains(game.name, name))
            .map(game => ({value: String(game.id), label: game.name, isNew: false}));
        const exists = known.some(game => game.name.localeCompare(name, undefined, {sensitivity: "base"}) === 0);
        if (name && !exists) {
            items.push({value: NEW_GAME, label: name, isNew: true});
        }
        return createListCollection({items});
    }, [games, query, filter]);

    return (
        <Combobox.Root collection={collection} openOnClick
                       onInputValueChange={event => setQuery(event.inputValue)}
                       onValueChange={event => {
                           const item = event.items[0];
                           if (!item) onChange(null);
                           else onChange(item.isNew ? {name: item.label} : {id: Number(item.value)});
                       }}>
            <Combobox.Control>
                <Combobox.Input placeholder="Search or type a new game…"/>
                <Combobox.IndicatorGroup>
                    <Combobox.ClearTrigger/>
                    <Combobox.Trigger/>
                </Combobox.IndicatorGroup>
            </Combobox.Control>
            <Combobox.Positioner>
                <Combobox.Content>
                    <Combobox.Empty>Type a name to create a game</Combobox.Empty>
                    {collection.items.map(item => (
                        <Combobox.Item key={item.value} item={item}>
                            {item.isNew ? `Create game “${item.label}”` : item.label}
                            <Combobox.ItemIndicator/>
                        </Combobox.Item>
                    ))}
                </Combobox.Content>
            </Combobox.Positioner>
        </Combobox.Root>
    );
};

export default GamePicker;
