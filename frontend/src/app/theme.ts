import {createSystem, defaultConfig, defineConfig} from "@chakra-ui/react";
import {
    cardAnatomy,
    comboboxAnatomy,
    nativeSelectAnatomy,
    numberInputAnatomy,
    tableAnatomy,
    toastAnatomy,
} from "@chakra-ui/react/anatomy";

const BRAND = "teal";
const shade = (light: number, dark: number) =>
    ({value: {_light: `{colors.${BRAND}.${light}}`, _dark: `{colors.${BRAND}.${dark}}`}});

const TABLE_EDGES = {"&:first-of-type": {ps: "4"}, "&:last-of-type": {pe: "4"}};

const config = defineConfig({
    theme: {
        tokens: {
            sizes: {
                header: {value: "53px"},
            },
        },
        semanticTokens: {
            radii: {
                l1: {value: "{radii.sm}"},
                l2: {value: "{radii.lg}"},
                l3: {value: "{radii.xl}"},
            },
            colors: {
                bg: {
                    subtle: {value: {_light: "{colors.gray.100}", _dark: "#0C0C0E"}},
                    panel: {value: {_light: "{colors.white}", _dark: "#1C1C20"}},
                    muted: {value: {_light: "{colors.gray.200}", _dark: "{colors.gray.800}"}},
                    emphasized: {value: {_light: "{colors.gray.300}", _dark: "{colors.gray.700}"}},
                },
                gray: {
                    subtle: {value: {_light: "{colors.gray.200}", _dark: "{colors.gray.800}"}},
                    muted: {value: {_light: "{colors.gray.300}", _dark: "{colors.gray.700}"}},
                },
                brand: {
                    contrast: {value: {_light: "white", _dark: "white"}},
                    fg: shade(700, 300),
                    subtle: shade(100, 900),
                    muted: shade(200, 800),
                    emphasized: shade(300, 700),
                    solid: shade(600, 600),
                    focusRing: shade(500, 500),
                    border: shade(500, 400),
                },
            },
        },
        textStyles: {
            hint: {value: {fontSize: "sm", color: "fg.muted"}},
            sectionTitle: {value: {fontSize: "sm", fontWeight: "semibold"}},
        },
        recipes: {
            input: {defaultVariants: {variant: "subtle"}},
            textarea: {defaultVariants: {variant: "subtle"}},
            badge: {base: {borderRadius: "md"}},
        },
        slotRecipes: {
            nativeSelect: {slots: nativeSelectAnatomy.keys(), defaultVariants: {variant: "subtle"}},
            numberInput: {slots: numberInputAnatomy.keys(), defaultVariants: {variant: "subtle"}},
            combobox: {slots: comboboxAnatomy.keys(), defaultVariants: {variant: "subtle"}},
            card: {
                slots: cardAnatomy.keys(),
                variants: {variant: {filled: {root: {bg: "bg.panel"}}}},
                defaultVariants: {variant: "filled"},
            },
            table: {
                slots: tableAnatomy.keys(),
                variants: {
                    variant: {
                        plain: {
                            columnHeader: {color: "fg.muted", fontSize: "xs", ...TABLE_EDGES},
                            cell: TABLE_EDGES,
                        },
                    },
                },
                defaultVariants: {size: "sm", variant: "plain"},
            },
            toast: {
                slots: toastAnatomy.keys(),
                base: {
                    root: {pe: "4"},
                    closeTrigger: {
                        position: "static",
                        alignSelf: "flex-start",
                        mt: "-0.5",
                        color: "currentColor",
                        opacity: 0.8,
                        _hover: {opacity: 1, bg: "blackAlpha.200"},
                    },
                },
            },
        },
    },
});

export const system = createSystem(defaultConfig, config);
