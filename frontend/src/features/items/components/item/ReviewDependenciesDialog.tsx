import {Button, Checkbox, HStack, Stack, Text} from "@chakra-ui/react";
import {useState} from "react";
import {useReviewDependencies} from "@/features/items/mutations.ts";
import {notifySuccess} from "@/lib/notify.ts";
import type {ItemDetail} from "@/features/items/types.ts";
import {AppDialog} from "@/features/shared/AppDialog.tsx";

const AllOrNone = ({onAll, onNone}: { onAll: () => void; onNone: () => void }) => (
    <HStack gap="1">
        <Button size="2xs" variant="ghost" onClick={onAll}>All</Button>
        <Button size="2xs" variant="ghost" onClick={onNone}>None</Button>
    </HStack>
);

export const ReviewDependenciesDialog = ({item, open, onOpenChange}: { item: ItemDetail; open: boolean; onOpenChange: (o: boolean) => void }) => {
    // Items of a collection aren't linked to it
    const collection = item.kind === "COLLECTION";
    const linked = collection ? [] : item.relations.filter(r => r.direction === "OUTGOING" && r.relation === "DEPENDENCY");
    const linkedIds = new Set(linked.map(r => r.item_id));
    const declaredIds = new Set(item.dependencies.flatMap(dep => (dep.personal_id === null ? [] : [dep.personal_id])));
    const declaredNew = item.dependencies.filter(dep => dep.personal_id === null || (!collection && !linkedIds.has(dep.personal_id)));
    const dropped = linked.filter(r => !declaredIds.has(r.item_id));
    // Following the source is preselected
    const [add, setAdd] = useState(() => new Set(declaredNew.map(dep => dep.original_id)));
    const [remove, setRemove] = useState(() => new Set(dropped.map(r => r.item_id)));

    const toggle = <T, >(set: Set<T>, value: T) => {
        const next = new Set(set);
        if (next.has(value)) next.delete(value); else next.add(value);
        return next;
    };
    const review = useReviewDependencies(item.id);

    return (
        <AppDialog open={open} onOpenChange={onOpenChange} title={collection ? "Review collection" : "Review dependencies"} lazy footer={<>
            <Button variant="outline" onClick={() => onOpenChange(false)}>Later</Button>
            <Button colorPalette="brand" loading={review.isPending} onClick={() => review.mutate({add: [...add], remove: [...remove]}, {
                onSuccess: () => {
                    notifySuccess(collection ? "Collection reviewed" : "Dependencies reviewed");
                    onOpenChange(false);
                },
            })}>Done</Button>
        </>}>
            <Stack gap="4">
                {declaredNew.length === 0 && dropped.length === 0 && (
                    <Text textStyle="hint">
                        {collection ? "Your library has all items of the collection." : "Your dependencies already match the source."}
                    </Text>
                )}
                {declaredNew.length > 0 && (
                    <Stack gap="1">
                        <HStack justify="space-between">
                            <Text textStyle="sectionTitle">
                                {collection ? "In the collection, not in your library" : "Declared by the source, not in your list"}
                            </Text>
                            <AllOrNone onAll={() => setAdd(new Set(declaredNew.map(dep => dep.original_id)))}
                                       onNone={() => setAdd(new Set())}/>
                        </HStack>
                        <Stack gap="1" maxH="64" overflowY="auto">
                        {declaredNew.map(dep => (
                            <Checkbox.Root key={dep.original_id} size="sm" checked={add.has(dep.original_id)}
                                           onCheckedChange={() => setAdd(set => toggle(set, dep.original_id))}>
                                <Checkbox.HiddenInput/>
                                <Checkbox.Control/>
                                <Checkbox.Label>Add {dep.title ?? dep.original_id}</Checkbox.Label>
                            </Checkbox.Root>
                        ))}
                        </Stack>
                    </Stack>
                )}
                {dropped.length > 0 && (
                    <Stack gap="1">
                        <HStack justify="space-between">
                            <Text textStyle="sectionTitle">In your list, no longer declared by the source</Text>
                            <AllOrNone onAll={() => setRemove(new Set(dropped.map(r => r.item_id)))}
                                       onNone={() => setRemove(new Set())}/>
                        </HStack>
                        <Stack gap="1" maxH="64" overflowY="auto">
                        {dropped.map(r => (
                            <Checkbox.Root key={r.item_id} size="sm" checked={remove.has(r.item_id)}
                                           onCheckedChange={() => setRemove(set => toggle(set, r.item_id))}>
                                <Checkbox.HiddenInput/>
                                <Checkbox.Control/>
                                <Checkbox.Label>Remove {r.title ?? `#${r.item_id}`}</Checkbox.Label>
                            </Checkbox.Root>
                        ))}
                        </Stack>
                        <Text fontSize="xs" color="fg.muted">Removed items stay in your library.</Text>
                    </Stack>
                )}
            </Stack>
        </AppDialog>
    );
};

export default ReviewDependenciesDialog;
