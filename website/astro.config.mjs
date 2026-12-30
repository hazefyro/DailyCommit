import { defineConfig, fontProviders } from "astro/config";

const variable = (name, cssVariable, file, fallbacks) => ({
    provider: fontProviders.local(),
    name,
    cssVariable,
    fallbacks,
    options: { variants: [{ weight: "100 900", style: "normal", src: [`./node_modules/${file}`] }] },
});

export default defineConfig({
    site: "https://dailycommit.fyro.dev",
    fonts: [
        variable("Geist", "--font-sans", "@fontsource-variable/geist/files/geist-latin-wght-normal.woff2", [
            "system-ui",
            "sans-serif",
        ]),
        variable(
            "Geist Mono",
            "--font-mono",
            "@fontsource-variable/geist-mono/files/geist-mono-latin-wght-normal.woff2",
            ["ui-monospace", "monospace"],
        ),
    ],
    // Colors come from docs/design, so that there is one copy of them.
    vite: { server: { fs: { allow: [".."] } } },
});
