import {Alert} from "@chakra-ui/react";
import {explainNotVisible} from "@/features/items/sourceStatus.ts";

export const UnknownGameNotice = () => (
    <Alert.Root status="info" size="sm">
        <Alert.Indicator/>
        <Alert.Content>
            <Alert.Title>Items with unknown game</Alert.Title>
            <Alert.Description>
                {explainNotVisible("the source")} They move to their game automatically once the source shows them.
            </Alert.Description>
        </Alert.Content>
    </Alert.Root>
);

export default UnknownGameNotice;
