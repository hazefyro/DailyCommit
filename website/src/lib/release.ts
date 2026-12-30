import { get } from "node:https";
import { json } from "node:stream/consumers";

const REPOSITORY = "hazefyro/DailyCommit";

export const SOURCE_URL = `https://github.com/${REPOSITORY}`;
export const RELEASES_URL = `${SOURCE_URL}/releases`;

export interface Release {
    /** Missing when GitHub did not answer during the build. */
    version?: string;
    size?: string;
    downloadUrl: string;
}

interface GitHubRelease {
    tag_name: string;
    assets: { name: string; size: number; browser_download_url: string }[];
}

/** Uses node:https because on Windows Node can crash when Astro exits soon after a fetch(). */
function readLatestRelease(): Promise<GitHubRelease> {
    const token = process.env.GITHUB_TOKEN;
    const headers = {
        "User-Agent": "website-build",
        ...(token && { Authorization: `Bearer ${token}` }),
    };
    return new Promise((resolve, reject) => {
        const url = `https://api.github.com/repos/${REPOSITORY}/releases/latest`;
        get(url, { headers, signal: AbortSignal.timeout(10_000) }, (response) => {
            if (response.statusCode !== 200) {
                response.resume();
                reject(new Error(`GitHub answered ${response.statusCode}`));
                return;
            }
            (json(response) as Promise<GitHubRelease>).then(resolve, reject);
        }).on("error", reject);
    });
}

/** Reads the newest release while the site is built. The deployment runs again after every release. */
async function loadRelease(): Promise<Release> {
    try {
        const release = await readLatestRelease();
        const apk = release.assets.find((asset) => asset.name === `DailyCommit-${release.tag_name}.apk`);
        if (!apk) throw new Error(`${release.tag_name} has no DailyCommit-${release.tag_name}.apk`);
        return {
            version: release.tag_name.replace(/^v/, ""),
            size: `${(apk.size / 1_000_000).toFixed(1)} MB`,
            downloadUrl: apk.browser_download_url,
        };
    } catch (error) {
        console.warn("The download button will open the release page.", error);
        return { downloadUrl: `${RELEASES_URL}/latest` };
    }
}

export const release = await loadRelease();

/** Whether the newest release came out after the given one, for features that are not released yet. */
export function isNewerThan(version: string): boolean {
    return release.version?.localeCompare(version, "en", { numeric: true }) === 1;
}
