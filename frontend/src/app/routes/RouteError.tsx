import {useEffect, useState} from "react";
import {Button, Center} from "@chakra-ui/react";
import {useRouteError} from "react-router";
import {isNewVersionOut, PageLoadError} from "@/app/routes/lazyPage.ts";
import {ErrorAlert} from "@/features/shared/ErrorAlert.tsx";
import {PageSpinner} from "@/features/shared/PageSpinner.tsx";

export const RouteError = () => {
    const error = useRouteError();
    const [checking, setChecking] = useState(error instanceof PageLoadError);

    useEffect(() => {
        if (!checking) return;
        void isNewVersionOut().then(newVersion => {
            if (newVersion) window.location.reload();
            else setChecking(false);
        });
    }, [checking]);

    if (checking) return <PageSpinner/>;
    return (
        <Center minH="100vh" bg="bg.subtle" p="4">
            <ErrorAlert maxW="xl" alignItems="center" title="This page couldn't be opened"
                        description="Reload it, or try again in a few minutes.">
                <Button size="sm" variant="subtle" colorPalette="gray"
                        onClick={() => window.location.reload()}>Reload</Button>
            </ErrorAlert>
        </Center>
    );
};
