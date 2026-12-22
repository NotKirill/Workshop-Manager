import type {ComponentType} from "react";
import {createBrowserRouter, Navigate} from "react-router";
import PublicLayout from "@/app/routes/PublicLayout.tsx";
import ProtectedLayout from "@/app/routes/ProtectedLayout.tsx";
import LoginPage from "@/features/auth/components/LoginPage.tsx";
import LoginSuccessCallback from "@/features/auth/components/LoginSuccessCallback.tsx";
import {AboutRoute} from "@/features/public/components/AboutRoute.tsx";
import {HomeRoute} from "@/features/public/components/HomeRoute.tsx";
import {AppShell} from "@/features/layout/AppShell.tsx";
import {AdminLayout} from "@/features/layout/AdminLayout.tsx";
import {PageSpinner} from "@/features/shared/PageSpinner.tsx";

const lazyPage = <T, >(load: () => Promise<T>, pick: (module: T) => ComponentType) =>
    async () => ({Component: pick(await load())});

export const router = createBrowserRouter([
    {
        hydrateFallbackElement: <PageSpinner/>,
        children: [
            {path: "/", element: <HomeRoute/>},
            {path: "/about", element: <AboutRoute/>},
            {
                path: "/privacy",
                lazy: lazyPage(() => import("@/features/public/components/PrivacyPage.tsx"), m => m.PrivacyPage),
            },
            {
                element: <PublicLayout/>,
                children: [
                    {path: "/login", element: <LoginPage/>},
                    {path: "/login-success", element: <LoginSuccessCallback/>},
                    {
                        path: "/change-password",
                        lazy: lazyPage(() => import("@/features/auth/components/ChangePasswordPage.tsx"), m => m.default),
                    },
                    {
                        path: "/register",
                        lazy: lazyPage(() => import("@/features/auth/components/RegisterPage.tsx"), m => m.RegisterPage),
                    },
                    {
                        path: "/register/steam",
                        lazy: lazyPage(() => import("@/features/auth/components/SteamRegisterPage.tsx"),
                                       m => m.SteamRegisterPage),
                    },
                ],
            },
            {
                element: <ProtectedLayout/>,
                children: [
                    {
                        element: <AppShell/>,
                        children: [
                            {
                                path: "/library",
                                lazy: lazyPage(() => import("@/features/items/components/library/LibraryPage.tsx"),
                                               m => m.LibraryPage),
                            },
                            {
                                path: "/items/:id",
                                lazy: lazyPage(() => import("@/features/items/components/item/ItemPage.tsx"),
                                               m => m.ItemPage),
                            },
                            {
                                path: "/organize",
                                lazy: lazyPage(() => import("@/features/organization/components/OrganizePage.tsx"),
                                               m => m.OrganizePage),
                            },
                            {
                                path: "/profile",
                                lazy: lazyPage(() => import("@/features/users/components/ProfilePage.tsx"),
                                               m => m.ProfilePage),
                            },
                            {
                                path: "/profile/link-steam",
                                lazy: lazyPage(() => import("@/features/users/components/LinkSteamCallback.tsx"),
                                               m => m.LinkSteamCallback),
                            },
                            {
                                path: "/admin",
                                element: <AdminLayout/>,
                                children: [
                                    {
                                        path: "users",
                                        lazy: lazyPage(() => import("@/features/users/components/AdminUsersPage.tsx"),
                                                       m => m.AdminUsersPage),
                                    },
                                    {
                                        path: "games",
                                        lazy: lazyPage(() => import("@/features/games/components/AdminGamesPage.tsx"),
                                                       m => m.AdminGamesPage),
                                    },
                                    {
                                        path: "storage",
                                        lazy: lazyPage(() => import("@/features/storage/components/AdminStoragePage.tsx"),
                                                       m => m.AdminStoragePage),
                                    },
                                    {
                                        path: "maintenance",
                                        lazy: lazyPage(
                                            () => import("@/features/maintenance/components/AdminMaintenancePage.tsx"),
                                            m => m.AdminMaintenancePage),
                                    },
                                ],
                            },
                            {path: "/dashboard", element: <Navigate to="/library" replace/>},
                        ],
                    },
                ],
            },
            {path: "*", element: <Navigate to="/" replace/>},
        ],
    },
]);

export default router;
