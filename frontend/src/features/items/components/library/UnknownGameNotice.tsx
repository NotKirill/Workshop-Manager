import {Alert} from "@chakra-ui/react";

export const UnknownGameNotice = () => (
    <Alert.Root status="info" size="sm">
        <Alert.Indicator/>
        <Alert.Content>
            <Alert.Title>Items with unknown game</Alert.Title>
            <Alert.Description>
                Their source doesn't show them right now. They move to their game automatically once it does.
            </Alert.Description>
        </Alert.Content>
    </Alert.Root>
);

export default UnknownGameNotice;
