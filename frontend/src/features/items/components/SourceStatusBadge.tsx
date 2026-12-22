import {Badge, type BadgeProps} from "@chakra-ui/react";
import {explainHidden, isHidden, isNeverSeen, isUnavailable, type SourcedItem} from "@/features/items/sourceStatus.ts";
import {modspaceLabels} from "@/lib/format.ts";

export const SourceStatusBadge = ({item, ...props}: { item: SourcedItem } & BadgeProps) => {
    const source = modspaceLabels[item.modspace];
    if (isNeverSeen(item)) {
        return <Badge colorPalette="orange" title={`${source} doesn't show this item`} {...props}>Not visible</Badge>;
    }
    if (isUnavailable(item)) {
        return (
            <Badge colorPalette="red" title={`${source} stopped showing this item`} {...props}>No longer available</Badge>
        );
    }
    if (isHidden(item)) {
        return <Badge colorPalette="orange" title={explainHidden(source)} {...props}>Hidden</Badge>;
    }
    return null;
};

export default SourceStatusBadge;
