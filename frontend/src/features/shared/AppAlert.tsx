import {Alert, type AlertRootProps} from "@chakra-ui/react";
import type {ReactNode} from "react";

export interface AppAlertProps extends Omit<AlertRootProps, "title"> {
    title?: ReactNode;
    description?: ReactNode;
}

export const AppAlert = ({title, description, children, ...props}: AppAlertProps) => (
    <Alert.Root {...props}>
        <Alert.Indicator/>
        <Alert.Content>
            {title && <Alert.Title>{title}</Alert.Title>}
            {description && <Alert.Description>{description}</Alert.Description>}
        </Alert.Content>
        {children}
    </Alert.Root>
);
