import {AppAlert, type AppAlertProps} from "@/features/shared/AppAlert.tsx";

export const ErrorAlert = (props: Omit<AppAlertProps, "status">) => <AppAlert status="error" {...props}/>;
