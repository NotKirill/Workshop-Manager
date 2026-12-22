import {explainNotVisible} from "@/features/items/sourceStatus.ts";
import {AppAlert} from "@/features/shared/AppAlert.tsx";

export const UnknownGameNotice = () => (
    <AppAlert status="info" size="sm" title="Items with unknown game"
              description={`${explainNotVisible("the source")} They move to their game automatically once the source shows them.`}/>
);

export default UnknownGameNotice;
