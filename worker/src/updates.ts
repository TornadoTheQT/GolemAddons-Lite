// Mod updates for a private GitHub repository. The mod can't read a private repo's releases, so the Worker reads
// them with a read-only token (secret GITHUB_TOKEN) and serves the release list and the jars itself.
//   GET /v1/updates/latest                  -> GitHub's latest release JSON (asset URLs rewritten to us)
//   GET /v1/updates/releases                -> the newest 20 releases, same shape
//   GET /v1/updates/download/<tag>/<name>   -> the release asset's bytes
// Only release metadata and .jar assets are exposed; the source code stays private.

import { ApiError } from "./cape";

export const DEFAULT_UPDATE_REPO = "TornadoTheQT/GolemAddons";
const LIST_TTL_MS = 5 * 60_000;
const MAX_JAR_BYTES = 20 * 1024 * 1024;
const TAG = /^[0-9A-Za-z._+-]{1,40}$/;
const ASSET = /^[0-9A-Za-z._+-]{1,100}\.jar$/;
const REPO = /^[0-9A-Za-z_.-]{1,39}\/[0-9A-Za-z_.-]{1,100}$/;

export interface UpdateEnv {
	GITHUB_TOKEN?: string;
	UPDATE_REPO?: string;
}

interface GhAsset {
	id: number;
	name: string;
	size: number;
	content_type?: string;
	state?: string;
	digest?: string | null;
}

interface GhRelease {
	tag_name: string;
	name?: string | null;
	body?: string | null;
	draft?: boolean;
	prerelease?: boolean;
	html_url?: string;
	published_at?: string | null;
	assets?: GhAsset[];
}

/** Per-isolate cache of GitHub answers, so a burst of game starts costs one GitHub call. */
const ghCache = new Map<string, { body: unknown; expires: number }>();

export function resetUpdateCacheForTests(): void {
	ghCache.clear();
}

type Fetch = typeof fetch;

function repo(env: UpdateEnv): string {
	const r = env.UPDATE_REPO?.trim() || DEFAULT_UPDATE_REPO;
	if (!REPO.test(r)) throw new ApiError(503, "updates_unconfigured");
	return r;
}

function token(env: UpdateEnv): string {
	const t = env.GITHUB_TOKEN?.trim();
	if (!t) throw new ApiError(503, "updates_unconfigured");
	return t;
}

async function github(env: UpdateEnv, f: Fetch, now: number, path: string): Promise<unknown> {
	const auth = `Bearer ${token(env)}`;
	const url = `https://api.github.com/repos/${repo(env)}${path}`;
	const hit = ghCache.get(url);
	if (hit && hit.expires > now) return hit.body;
	const res = await f(url, {
		headers: {
			Authorization: auth,
			Accept: "application/vnd.github+json",
			"X-GitHub-Api-Version": "2022-11-28",
			"User-Agent": "golemaddons-worker",
		},
	});
	if (res.status === 404) throw new ApiError(404, "not_found");
	if (res.status === 401) throw new ApiError(503, "updates_unconfigured");
	if (res.status === 403 || res.status === 429) throw new ApiError(503, "rate_limited", 60);
	if (!res.ok) throw new ApiError(502, "upstream");
	const body = await res.json();
	if (ghCache.size > 100) ghCache.clear();
	ghCache.set(url, { body, expires: now + LIST_TTL_MS });
	return body;
}

/** The release as the mod expects it from GitHub, with only jar assets, downloading from this Worker. */
export function rewriteRelease(r: GhRelease, origin: string): Record<string, unknown> | null {
	if (!r || typeof r.tag_name !== "string" || !TAG.test(r.tag_name) || r.draft) return null;
	const assets = (r.assets ?? [])
		.filter((a) => a && typeof a.name === "string" && ASSET.test(a.name) && (a.state ?? "uploaded") === "uploaded")
		.map((a) => ({
			name: a.name,
			size: a.size,
			content_type: "application/java-archive",
			// The mod checks the downloaded jar against GitHub's SHA-256.
			...(typeof a.digest === "string" && /^sha256:[0-9a-f]{64}$/i.test(a.digest) ? { digest: a.digest } : {}),
			browser_download_url: `${origin}/v1/updates/download/${encodeURIComponent(r.tag_name)}/${encodeURIComponent(a.name)}`,
		}));
	return {
		tag_name: r.tag_name,
		name: r.name ?? r.tag_name,
		body: r.body ?? "",
		draft: false,
		prerelease: !!r.prerelease,
		html_url: r.html_url ?? "",
		published_at: r.published_at ?? null,
		assets,
	};
}

const JSON_HEADERS = { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "public, max-age=60" };

export async function updates(request: Request, env: UpdateEnv, f: Fetch, now: number, path: string): Promise<Response | null> {
	if (!path.startsWith("/v1/updates/")) return null;
	if (request.method !== "GET") throw new ApiError(405, "method_not_allowed");
	const origin = new URL(request.url).origin;
	if (path === "/v1/updates/latest") {
		const out = rewriteRelease((await github(env, f, now, "/releases/latest")) as GhRelease, origin);
		if (!out) throw new ApiError(404, "not_found");
		return new Response(JSON.stringify(out), { headers: JSON_HEADERS });
	}
	if (path === "/v1/updates/releases") {
		const list = await github(env, f, now, "/releases?per_page=20");
		if (!Array.isArray(list)) throw new ApiError(502, "upstream");
		const out = (list as GhRelease[]).map((r) => rewriteRelease(r, origin)).filter((r) => r !== null);
		return new Response(JSON.stringify(out), { headers: JSON_HEADERS });
	}
	const m = /^\/v1\/updates\/download\/([^/]+)\/([^/]+)$/.exec(path);
	if (!m) throw new ApiError(404, "not_found");
	let tag: string;
	let name: string;
	try {
		tag = decodeURIComponent(m[1]);
		name = decodeURIComponent(m[2]);
	} catch {
		throw new ApiError(400, "bad_request");
	}
	if (!TAG.test(tag) || !ASSET.test(name)) throw new ApiError(400, "bad_request");
	const release = (await github(env, f, now, `/releases/tags/${encodeURIComponent(tag)}`)) as GhRelease;
	if (release.draft) throw new ApiError(404, "not_found");
	const asset = (release.assets ?? []).find((a) => a.name === name);
	if (!asset || !(asset.size > 0) || asset.size > MAX_JAR_BYTES) throw new ApiError(404, "not_found");
	// GitHub answers with a redirect to a short-lived signed URL; follow it without our token.
	let res = await f(`https://api.github.com/repos/${repo(env)}/releases/assets/${asset.id}`, {
		redirect: "manual",
		headers: {
			Authorization: `Bearer ${token(env)}`,
			Accept: "application/octet-stream",
			"X-GitHub-Api-Version": "2022-11-28",
			"User-Agent": "golemaddons-worker",
		},
	});
	if (res.status >= 300 && res.status < 400) {
		const location = res.headers.get("Location");
		if (!location || !location.startsWith("https://")) throw new ApiError(502, "upstream");
		res = await f(location, { headers: { "User-Agent": "golemaddons-worker" } });
	}
	if (!res.ok || !res.body) throw new ApiError(502, "upstream");
	return new Response(res.body, {
		headers: {
			"Content-Type": "application/java-archive",
			"Content-Length": String(asset.size),
			"Content-Disposition": `attachment; filename="${name}"`,
			"Cache-Control": "public, max-age=86400",
			"X-Content-Type-Options": "nosniff",
		},
	});
}
