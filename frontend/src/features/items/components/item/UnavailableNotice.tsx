import {Alert} from "@chakra-ui/react";
import {explainNotVisible, isNeverSeen, isUnavailable, type SourcedItem} from "@/features/items/sourceStatus.ts";
import {modspaceLabels} from "@/lib/format.ts";

export const UnavailableNotice = ({item}: { item: SourcedItem }) => {
    if (!isUnavailable(item)) return null;
    const source = modspaceLabels[item.modspace];
    const neverSeen = isNeverSeen(item);
    return (
        <Alert.Root status={neverSeen ? "warning" : "error"}>
            <Alert.Indicator/>
            <Alert.Content>
                <Alert.Title>
                    {neverSeen ? `${source} doesn't show this item` : `${source} stopped showing this item`}
                </Alert.Title>
                <Alert.Description>
                    {neverSeen
                        ? `${explainNotVisible(source)} If it's yours, make it public there, then refresh it here.`
                        : "It was deleted, banned or made private. Your saved details and backups stay."}
                </Alert.Description>
            </Alert.Content>
        </Alert.Root>
    );
};

export default UnavailableNotice;
