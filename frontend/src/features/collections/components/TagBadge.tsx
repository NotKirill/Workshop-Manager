import {Badge, type BadgeProps} from "@chakra-ui/react";
import {type TagColor, tagPalette} from "@/lib/tagColors.ts";

interface TagBadgeProps extends Omit<BadgeProps, "colorPalette" | "color"> {
    name: string;
    tagColor: TagColor | null | undefined;
}

export const TagBadge = ({name, tagColor, ...rest}: TagBadgeProps) => (
    <Badge colorPalette={tagPalette(tagColor)} variant="surface" {...rest}>{name}</Badge>
);

export default TagBadge;
