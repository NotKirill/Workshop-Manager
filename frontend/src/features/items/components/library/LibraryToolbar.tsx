import {Button, HStack, IconButton, NativeSelect, Text} from "@chakra-ui/react";
import {FiCheckSquare, FiFolder, FiGrid, FiList, FiPlus} from "react-icons/fi";
import {SORT_OPTIONS} from "@/features/items/components/library/libraryQuery.ts";
import {LibrarySearchBox} from "@/features/items/components/library/LibrarySearchBox.tsx";
import type {LibraryView} from "@/features/items/components/library/viewMode.ts";

interface LibraryToolbarProps {
    text: string;
    onSubmitText: (value: string) => void;
    sort: string;
    onSort: (sort: string) => void;
    view: LibraryView;
    onView: (view: LibraryView) => void;
    selectMode: boolean;
    onToggleSelectMode: () => void;
    canAdd: boolean;
    onAdd: () => void;
    onOpenFolders: () => void;
}

export const LibraryToolbar = ({
                                   text, onSubmitText, sort, onSort, view, onView, selectMode, onToggleSelectMode,
                                   canAdd, onAdd, onOpenFolders,
                               }: LibraryToolbarProps) => (
    <HStack gap="2" wrap="wrap">
        <IconButton aria-label="Folders" variant="outline" hideFrom="md" onClick={onOpenFolders}>
            <FiFolder/>
        </IconButton>
        <LibrarySearchBox key={text} initialValue={text} onSubmit={onSubmitText}/>
        <NativeSelect.Root w="auto" flexShrink={0} hideBelow="sm">
            <NativeSelect.Field value={sort} aria-label="Sort by" onChange={event => onSort(event.target.value)}>
                {SORT_OPTIONS.map(option => <option key={option.value} value={option.value}>{option.label}</option>)}
            </NativeSelect.Field>
            <NativeSelect.Indicator/>
        </NativeSelect.Root>
        {view === "cards" && (
            <Button variant={selectMode ? "solid" : "outline"} flexShrink={0} colorPalette={selectMode ? "brand" : "gray"}
                    aria-label="Select items" onClick={onToggleSelectMode}>
                <FiCheckSquare/> <Text hideBelow="xl">Select</Text>
            </Button>
        )}
        <HStack gap="0" flexShrink={0}>
            <IconButton aria-label="Cards" borderEndRadius="0" variant={view === "cards" ? "solid" : "outline"}
                        aria-pressed={view === "cards"} onClick={() => onView("cards")}>
                <FiGrid/>
            </IconButton>
            <IconButton aria-label="List" borderStartRadius="0" variant={view === "list" ? "solid" : "outline"}
                        aria-pressed={view === "list"} onClick={() => onView("list")}>
                <FiList/>
            </IconButton>
        </HStack>
        {canAdd && (
            <Button colorPalette="brand" aria-label="Add items" flexShrink={0} onClick={onAdd}>
                <FiPlus/> <Text hideBelow="sm">Add items</Text>
            </Button>
        )}
    </HStack>
);

export default LibraryToolbar;
