import {Navigate} from "react-router";
import {useAppSelector} from "@/app/hooks.ts";
import {AboutRoute} from "@/features/public/components/AboutRoute.tsx";

export const HomeRoute = () => {
    const signedIn = useAppSelector(state => state.auth.isAuthenticated);
    return signedIn ? <Navigate to="/library" replace/> : <AboutRoute/>;
};

export default HomeRoute;
