// Page background before the app renders, so a load or reload doesn't flash
try {
    const saved = localStorage.getItem("theme") || "system";
    const dark = saved === "dark"
        || (saved === "system" && window.matchMedia("(prefers-color-scheme: dark)").matches);
    document.documentElement.classList.add(dark ? "dark" : "light");
} catch {
    // no storage: the app decides once it renders
}
