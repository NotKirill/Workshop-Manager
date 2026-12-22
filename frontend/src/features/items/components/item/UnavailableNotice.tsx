import {explainNotVisible, isNeverSeen, isUnavailable, type SourcedItem} from "@/features/items/sourceStatus.ts";
import {AppAlert} from "@/features/shared/AppAlert.tsx";
import {modspaceLabels} from "@/lib/format.ts";

export const UnavailableNotice = ({item}: { item: SourcedItem }) => {
    if (!isUnavailable(item)) return null;
    const source = modspaceLabels[item.modspace];
    return isNeverSeen(item) ? (
        <AppAlert status="warning" title={`${source} doesn't show this item`}
                  description={`${explainNotVisible(source)} If it's yours, make it public there, then refresh it here.`}/>
    ) : (
        <AppAlert status="error" title={`${source} stopped showing this item`}
                  description="It was deleted, banned or made private. Your saved details and backups stay."/>
    );
};

export default UnavailableNotice;
