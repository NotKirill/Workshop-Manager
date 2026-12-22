import {
    Badge,
    Box,
    Button,
    Card,
    type CardRootProps,
    Center,
    Container,
    Grid,
    Heading,
    HStack,
    Spinner,
    Stack,
    Tabs,
    Text,
} from "@chakra-ui/react";
import {type ReactNode, useEffect, useRef, useState} from "react";
import {Link as RouterLink, useNavigate, useParams} from "react-router";
import {FiArrowLeft} from "react-icons/fi";
import {useItem} from "@/features/items/queries.ts";
import {useUnregisterItem} from "@/features/items/mutations.ts";
import {MarkupView} from "@/features/shared/markup/MarkupView.tsx";
import {descriptionFormat, descriptionImageHosts} from "@/features/items/modspaceReferences.ts";
import {formatDate} from "@/lib/format.ts";
import {getErrorMessage} from "@/lib/errors.ts";
import {notifySuccess} from "@/lib/notify.ts";
import {ConfirmDialog} from "@/features/shared/ConfirmDialog.tsx";
import {ItemEditDialog} from "@/features/items/components/item/ItemEditDialog.tsx";
import {OrganizePanel} from "@/features/items/components/item/OrganizePanel.tsx";
import {RelationsPanel} from "@/features/items/components/item/RelationsPanel.tsx";
import {DependenciesPanel} from "@/features/items/components/item/DependenciesPanel.tsx";
import {ContentPanel} from "@/features/items/components/item/ContentPanel.tsx";
import {MediaPanel} from "@/features/items/components/item/MediaPanel.tsx";
import {ItemHeader} from "@/features/items/components/item/ItemHeader.tsx";
import {UnavailableNotice} from "@/features/items/components/item/UnavailableNotice.tsx";
import {SteamStats} from "@/features/items/components/item/SteamStats.tsx";
import {ErrorAlert} from "@/features/shared/ErrorAlert.tsx";
import type {ItemDetail} from "@/features/items/types.ts";

const COLLAPSED_HEIGHT = 400;
const COLLAPSE_SLACK = 120;

const CollapsedBlock = ({children}: { children: ReactNode }) => {
    const outer = useRef<HTMLDivElement>(null);
    const inner = useRef<HTMLDivElement>(null);
    const [overflows, setOverflows] = useState<boolean | null>(null);
    const [expanded, setExpanded] = useState(false);

    useEffect(() => {
        const element = inner.current;
        if (!element) return;
        const observer = new ResizeObserver(() =>
            setOverflows(element.offsetHeight > COLLAPSED_HEIGHT + COLLAPSE_SLACK));
        observer.observe(element);
        return () => observer.disconnect();
    }, []);

    const collapsed = overflows === true && !expanded;
    const maxH = overflows === null ? COLLAPSED_HEIGHT + COLLAPSE_SLACK : collapsed ? COLLAPSED_HEIGHT : undefined;
    const toggle = () => {
        if (expanded) outer.current?.scrollIntoView({block: "nearest"});
        setExpanded(!expanded);
    };
    return (
        <Box ref={outer}>
            <Box position="relative" maxH={maxH && `${maxH}px`}
                 overflow={maxH === undefined ? undefined : "hidden"}>
                <Box ref={inner}>{children}</Box>
                {collapsed && (
                    <Box position="absolute" insetX="0" bottom="0" h="24" pointerEvents="none"
                         bgGradient="to-b" gradientFrom="transparent" gradientTo="bg"/>
                )}
            </Box>
            {overflows && (
                <Button size="sm" variant="ghost" mt="2" aria-expanded={expanded} onClick={toggle}>
                    {expanded ? "Show less" : "Show more"}
                </Button>
            )}
        </Box>
    );
};

const SteamCard = ({item, ...props}: { item: ItemDetail } & CardRootProps) => (
    <Card.Root {...props}>
        <Card.Body>
            <Heading size="sm" mb="3">Steam Workshop</Heading>
            <SteamStats item={item}/>
            <Text fontSize="xs" color="fg.muted" mt="3">
                Created {formatDate(item.source_time_created)}
            </Text>
        </Card.Body>
    </Card.Root>
);

export const ItemPage = () => {
    const {id} = useParams();
    const itemId = Number(id);
    const navigate = useNavigate();
    const [editing, setEditing] = useState(false);
    const [confirmRemove, setConfirmRemove] = useState(false);

    const {data: item, isLoading, error} = useItem(itemId);

    const remove = useUnregisterItem(itemId);

    if (isLoading) {
        return <Center py="24"><Spinner size="xl"/></Center>;
    }
    if (error || !item) {
        return (
            <Container maxW="3xl" py="10">
                <ErrorAlert title={getErrorMessage(error, "Item not found")}/>
                <Button mt="4" variant="subtle" asChild><RouterLink to="/library"><FiArrowLeft/> Back</RouterLink></Button>
            </Container>
        );
    }

    const isLocal = item.modspace === "LOCAL";
    const backupCount = item.content.summary.revisions.length;
    const mediaCount = item.media.filter(media => !media.hidden && !media.shadowed).length;

    return (
        <Container maxW="7xl" py="6">
            <Stack gap="6">
                <HStack>
                    <Button size="sm" variant="ghost" asChild>
                        <RouterLink to="/library"><FiArrowLeft/> Library</RouterLink>
                    </Button>
                </HStack>

                <ItemHeader item={item} onEdit={() => setEditing(true)} onRemove={() => setConfirmRemove(true)}/>

                <UnavailableNotice item={item}/>

                <Tabs.Root defaultValue="overview" variant="line" lazyMount>
                    <Tabs.List>
                        <Tabs.Trigger value="overview">Overview</Tabs.Trigger>
                        <Tabs.Trigger value="backups">Backups {backupCount > 0 && `(${backupCount})`}</Tabs.Trigger>
                        <Tabs.Trigger value="media">Media {mediaCount > 0 && `(${mediaCount})`}</Tabs.Trigger>
                    </Tabs.List>
                    <Tabs.Content value="overview">
                        {/* long content wraps inside its column instead of widening it */}
                        <Grid templateColumns={{base: "minmax(0, 1fr)", lg: "minmax(0, 2fr) minmax(0, 1fr)"}}
                              gap="6" alignItems="start">
                            <Stack gap="6" gridColumn={{lg: "2"}} gridRow={{lg: "1"}}
                                   position={{lg: "sticky"}} top="calc({sizes.header} + {spacing.4})"
                                   maxH={{lg: "calc(100vh - {sizes.header} - {spacing.8})"}}
                                   overflowY={{lg: "auto"}}>
                                <Card.Root>
                                    <Card.Body><OrganizePanel item={item}/></Card.Body>
                                </Card.Root>
                                {item.source_details && (
                                    <SteamCard item={item} hideBelow="lg"/>
                                )}
                            </Stack>
                            <Stack gap="6" minW="0" gridColumn={{lg: "1"}} gridRow={{lg: "1"}}>
                                {item.personal.user_commentary && (
                                    <Card.Root variant="subtle">
                                        <Card.Body>
                                            <Text textStyle="sectionTitle" mb="1">Your notes</Text>
                                            <MarkupView text={item.personal.user_commentary} format="markdown"/>
                                        </Card.Body>
                                    </Card.Root>
                                )}
                                <Stack gap="4">
                                    <RelationsPanel item={item}/>
                                    <DependenciesPanel item={item}/>
                                </Stack>
                                <Box maxW="75ch">
                                    <HStack mb="2" gap="2">
                                        <Heading size="md">Description</Heading>
                                        {item.description_overridden && !isLocal && <Badge size="sm">edited by you</Badge>}
                                    </HStack>
                                    <CollapsedBlock>
                                        <MarkupView text={item.description} format={descriptionFormat(item.modspace)}
                                                    imageHosts={descriptionImageHosts(item.modspace)}/>
                                    </CollapsedBlock>
                                </Box>
                                {item.source_details && (
                                    <SteamCard item={item} hideFrom="lg"/>
                                )}
                            </Stack>
                        </Grid>
                    </Tabs.Content>
                    <Tabs.Content value="backups">
                        <ContentPanel item={item}/>
                    </Tabs.Content>
                    <Tabs.Content value="media">
                        <MediaPanel item={item}/>
                    </Tabs.Content>
                </Tabs.Root>
            </Stack>

            {editing && <ItemEditDialog item={item} open={editing} onOpenChange={setEditing}/>}
            <ConfirmDialog open={confirmRemove} onOpenChange={setConfirmRemove} destructive
                           title="Remove from library?" confirmLabel="Remove" loading={remove.isPending}
                           onConfirm={() => remove.mutate(undefined, {
                               onSuccess: () => {
                                   notifySuccess("Removed from your library");
                                   void navigate("/library", {replace: true});
                               },
                           })}>
                Your notes, tags, groups, rating and media of this item will be removed. Shared metadata and backups
                stay for other users (and for you, if you add the item again soon).
            </ConfirmDialog>
        </Container>
    );
};

export default ItemPage;
