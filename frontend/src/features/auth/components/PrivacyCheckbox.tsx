import {Checkbox, Field as ChakraField, Link as ChakraLink} from "@chakra-ui/react";
import {Link as RouterLink} from "react-router";

export const PrivacyCheckbox = ({checked, onChange, errorText}: {
    checked: boolean;
    onChange: (checked: boolean) => void;
    errorText?: string;
}) => (
    <ChakraField.Root invalid={!!errorText}>
        <Checkbox.Root checked={checked} onCheckedChange={event => onChange(event.checked === true)}>
            <Checkbox.HiddenInput/>
            <Checkbox.Control/>
            <Checkbox.Label>
                I have read the{" "}
                <ChakraLink asChild colorPalette="brand">
                    <RouterLink to="/privacy" target="_blank">privacy note</RouterLink>
                </ChakraLink>
            </Checkbox.Label>
        </Checkbox.Root>
        {errorText && <ChakraField.ErrorText>{errorText}</ChakraField.ErrorText>}
    </ChakraField.Root>
);
