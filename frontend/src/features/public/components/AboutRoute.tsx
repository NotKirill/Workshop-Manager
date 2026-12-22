import {Navigate} from "react-router";
import {usePublicInfo} from "@/features/public/queries.ts";
import {LandingPage} from "@/features/public/components/LandingPage.tsx";
import {PageSpinner} from "@/features/shared/PageSpinner.tsx";

export const AboutRoute = () => {
    const {data: info, isPending, isError} = usePublicInfo();
    if (isPending) {
        return <PageSpinner/>;
    }
    if (isError || !info.public_page) {
        return <Navigate to="/library" replace/>;
    }
    return <LandingPage info={info}/>;
};

export default AboutRoute;
