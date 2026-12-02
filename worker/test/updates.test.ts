import { beforeEach, describe, expect, it } from "vitest";
import { handle, resetMemoryForTests } from "../src/api";
import { resetUpdateCacheForTests } from "../src/updates";
import { makeDeps } from "./helpers";

const GH = "https://api.github.com/repos/TornadoTheQT/GolemAddons";
const BASE = "https://w.example";
const release = {
	tag_name: "v0.1.16",
	name: "GolemAddons 0.1.16",
	body: "notes",
	draft: false,
	prerelease: false,
	html_url: "https://github.com/TornadoTheQT/GolemAddons/releases/tag/v0.1.16",
	assets: [
		{ id: 7, name: "golemaddons-0.1.16.jar", size: 4, state: "uploaded", digest: "sha256:" + "ab".repeat(32) },
		{ id: 8, name: "notes.txt", size: 4, state: "uploaded" },
	],
};

function setup(token: string | undefined = "ghp_test") {
	const seen: { url: string; auth: string | null }[] = [];
	const t = makeDeps({
		[`${GH}/releases/latest`]: (_u, init) => {
			seen.push({ url: "latest", auth: new Headers(init?.headers).get("Authorization") });
			return Response.json(release);
		},
		[`${GH}/releases/tags/v0.1.16`]: () => Response.json(release),
		[`${GH}/releases/assets/7`]: (_u, init) => {
			seen.push({ url: "asset", auth: new Headers(init?.headers).get("Authorization") });
			return new Response(null, { status: 302, headers: { Location: "https://objects.example/signed" } });
		},
		["https://objects.example/signed"]: (_u, init) => {
			seen.push({ url: "signed", auth: new Headers(init?.headers).get("Authorization") });
			return new Response(new Uint8Array([1, 2, 3, 4]));
		},
	});
	t.deps.env.GITHUB_TOKEN = token;
	return { ...t, seen };
}

beforeEach(() => {
	resetMemoryForTests();
	resetUpdateCacheForTests();
});

describe("updates proxy", () => {
	it("serves the latest release with jar assets downloading from the worker", async () => {
		const { deps, seen } = setup();
		const res = await handle(new Request(`${BASE}/v1/updates/latest`), deps);
		expect(res.status).toBe(200);
		const body = await res.json() as { tag_name: string; assets: { name: string; browser_download_url: string }[] };
		expect(body.tag_name).toBe("v0.1.16");
		expect(body.assets).toEqual([expect.objectContaining({
			name: "golemaddons-0.1.16.jar",
			digest: "sha256:" + "ab".repeat(32),
			browser_download_url: `${BASE}/v1/updates/download/v0.1.16/golemaddons-0.1.16.jar`,
		})]);
		expect(seen[0].auth).toBe("Bearer ghp_test");
	});

	it("caches GitHub answers for a few minutes", async () => {
		const { deps, seen } = setup();
		await handle(new Request(`${BASE}/v1/updates/latest`), deps);
		await handle(new Request(`${BASE}/v1/updates/latest`), deps);
		expect(seen.filter((s) => s.url === "latest")).toHaveLength(1);
	});

	it("streams the jar and doesn't send the token to the signed URL", async () => {
		const { deps, seen } = setup();
		const res = await handle(new Request(`${BASE}/v1/updates/download/v0.1.16/golemaddons-0.1.16.jar`), deps);
		expect(res.status).toBe(200);
		expect(new Uint8Array(await res.arrayBuffer())).toEqual(new Uint8Array([1, 2, 3, 4]));
		expect(res.headers.get("Content-Length")).toBe("4");
		expect(seen.find((s) => s.url === "asset")?.auth).toBe("Bearer ghp_test");
		expect(seen.find((s) => s.url === "signed")?.auth).toBeNull();
	});

	it("refuses non-jar assets, bad names and unknown assets", async () => {
		const { deps } = setup();
		expect((await handle(new Request(`${BASE}/v1/updates/download/v0.1.16/notes.txt`), deps)).status).toBe(400);
		expect((await handle(new Request(`${BASE}/v1/updates/download/v0.1.16/..%2Fx.jar`), deps)).status).toBe(400);
		expect((await handle(new Request(`${BASE}/v1/updates/download/v0.1.16/other.jar`), deps)).status).toBe(404);
	});

	it("answers 503 when no token is set, and only GET", async () => {
		const { deps } = setup("");
		expect((await handle(new Request(`${BASE}/v1/updates/latest`), deps)).status).toBe(503);
		const { deps: d2 } = setup();
		expect((await handle(new Request(`${BASE}/v1/updates/latest`, { method: "POST" }), d2)).status).toBe(405);
	});
});
