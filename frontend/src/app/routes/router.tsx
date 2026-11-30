import {createBrowserRouter, Navigate} from "react-router";
import PublicLayout from "@/app/routes/PublicLayout.tsx";
import ProtectedLayout from "@/app/routes/ProtectedLayout.tsx";
import LoginPage from "@/features/auth/components/LoginPage.tsx";
import LoginSuccessCallback from "@/features/auth/components/LoginSuccessCallback.tsx";
import ChangePasswordPage from "@/features/auth/components/ChangePasswordPage.tsx";
import {RegisterPage} from "@/features/auth/components/RegisterPage.tsx";
import {SteamRegisterPage} from "@/features/auth/components/SteamRegisterPage.tsx";
import {PrivacyPage} from "@/features/public/components/PrivacyPage.tsx";
import {AppShell} from "@/features/layout/AppShell.tsx";
import {LibraryPage} from "@/features/items/components/library/LibraryPage.tsx";
import {ItemPage} from "@/features/items/components/item/ItemPage.tsx";
import {OrganizePage} from "@/features/organization/components/OrganizePage.tsx";
import {ProfilePage} from "@/features/users/components/ProfilePage.tsx";
import {LinkSteamCallback} from "@/features/users/components/LinkSteamCallback.tsx";
import {AdminLayout} from "@/features/layout/AdminLayout.tsx";
import {AdminUsersPage} from "@/features/users/components/AdminUsersPage.tsx";
import {AdminGamesPage} from "@/features/games/components/AdminGamesPage.tsx";
import {AdminMaintenancePage} from "@/features/maintenance/components/AdminMaintenancePage.tsx";
import {AdminStoragePage} from "@/features/storage/components/AdminStoragePage.tsx";

export const router = createBrowserRouter([
    {path: "/privacy", element: <PrivacyPage/>},
    {
        element: <PublicLayout/>,
        children: [
            {path: "/login", element: <LoginPage/>},
            {path: "/login-success", element: <LoginSuccessCallback/>},
            {path: "/change-password", element: <ChangePasswordPage/>},
            {path: "/register", element: <RegisterPage/>},
            {path: "/register/steam", element: <SteamRegisterPage/>},
        ],
    },
    {
        element: <ProtectedLayout/>,
        children: [
            {
                element: <AppShell/>,
                children: [
                    {path: "/library", element: <LibraryPage/>},
                    {path: "/items/:id", element: <ItemPage/>},
                    {path: "/organize", element: <OrganizePage/>},
                    {path: "/profile", element: <ProfilePage/>},
                    {path: "/profile/link-steam", element: <LinkSteamCallback/>},
                    {
                        path: "/admin",
                        element: <AdminLayout/>,
                        children: [
                            {path: "users", element: <AdminUsersPage/>},
                            {path: "games", element: <AdminGamesPage/>},
                            {path: "storage", element: <AdminStoragePage/>},
                            {path: "maintenance", element: <AdminMaintenancePage/>},
                        ],
                    },
                    {path: "/dashboard", element: <Navigate to="/library" replace/>},
                    {path: "/", element: <Navigate to="/library" replace/>},
                ],
            },
        ],
    },
    {
        path: "*",
        element: <Navigate to="/" replace/>,
    },
]);

export default router;
