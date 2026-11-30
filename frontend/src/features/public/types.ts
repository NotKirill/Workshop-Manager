export type RegistrationMode = "CLOSED" | "APPROVAL" | "OPEN";

export interface PublicInfo {
    registration: RegistrationMode;
}
