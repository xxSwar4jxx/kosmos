import { rankAndDedupe, tokenize } from "../lib/ranking.js";

const JSON_HEADERS = {
  "content-type": "application/json; charset=utf-8",
  "access-control-allow-origin": "*",
  "access-control-allow-methods": "POST, OPTIONS",
  "access-control-allow-headers": "content-type",
  "cache-control": "public, s-maxage=120, stale-while-revalidate=300"
};

const IMAGE_TYPES = new Set(["jpg", "jpeg", "png", "webp", "gif"]);
const PROVIDER_TIMEOUT_MS = 7500;
const USER_AGENT = "ArkaSearchCore/0.1 (wallpaper search; https://github.com/xxSwar4jxx/kosmos)";

function json(res, status, body) {
  for (const [name, value] of Object.entries(JSON_HEADERS)) res.setHeader(name, value);
  return res.status(status).json(body);
}

function secureImageUrl(value) {
  try {
    const url = new URL(value);
    return url.protocol === "https:" && Boolean(url.hostname) && !url.username && !url.password;
  } catch {
    return false;
  }
}

function extensionFrom(value, fallback = "") {
  const ext = String(value || "").toLowerCase().replace(/^image\//, "").split(";")[0];
  const normalized = ext === "jpeg" || ext === "pjpeg" ? "jpg" : ext;
  return IMAGE_TYPES.has(normalized) ? normalized : fallback;
}

async function fetchJson(url, referer) {
  const response = await fetch(url, {
    headers: {
      accept: "application/json",
      "user-agent": USER_AGENT,
      ...(referer ? { referer } : {})
    },
    signal: AbortSignal.timeout(PROVIDER_TIMEOUT_MS)
  });
  if (!response.ok) throw new Error(`Provider returned HTTP ${response.status}`);
  return response.json();
}

function cleanText(value, max = 160) {
  return String(value ?? "").replace(/<[^>]*>/g, " ").replace(/\s+/g, " ").trim().slice(0, max);
}

async function searchOpenverse(query, page) {
  const url = new URL("https://api.openverse.org/v1/images/");
  url.search = new URLSearchParams({
    q: query,
    page: String(page),
    page_size: "30",
    license_type: "all-cc",
    mature: "false"
  });
  const data = await fetchJson(url, "https://openverse.org/");
  return (data.results ?? []).flatMap((item) => {
    const id = String(item.id ?? "");
    const title = cleanText(item.title || query, 120);
    const fallbackExt = (() => { try { return new URL(item.url).pathname.split(".").pop(); } catch { return ""; } })();
    const ext = extensionFrom(item.mimetype || item.filetype || fallbackExt);
    const previewUrl = String(item.thumbnail ?? "").replace(/^http:\/\//i, "https://");
    if (!id || !IMAGE_TYPES.has(ext) || !secureImageUrl(previewUrl)) return [];

    return [{
      id: `openverse-${id}`,
      title,
      previewUrl,
      downloadUrl: `https://api.openverse.org/v1/images/${encodeURIComponent(id)}/thumb/?full_size=true`,
      fileExtension: ext,
      creator: cleanText(item.creator || "Openverse contributor", 100),
      license: cleanText([item.license, item.license_version].filter(Boolean).join(" ").toUpperCase() || "Creative Commons", 64),
      source: "Openverse",
      sourceUrl: item.foreign_landing_url || item.detail_url || "",
      width: Number(item.width) || 0,
      height: Number(item.height) || 0,
      tags: (item.tags ?? []).map((tag) => cleanText(tag.name || tag, 60)).filter(Boolean).slice(0, 20),
      description: cleanText(item.description || "", 300)
    }];
  });
}

async function searchWikimedia(query, page) {
  const params = new URLSearchParams({
    action: "query",
    generator: "search",
    gsrsearch: query,
    gsrnamespace: "6",
    gsrlimit: "30",
    gsroffset: String(Math.min((page - 1) * 30, 300)),
    prop: "imageinfo",
    iiprop: "url|extmetadata",
    iiurlwidth: "640",
    format: "json",
    origin: "*"
  });
  const data = await fetchJson(`https://commons.wikimedia.org/w/api.php?${params}`, "https://commons.wikimedia.org/");
  const pages = Object.values(data.query?.pages ?? {});

  return pages.flatMap((item) => {
    const info = item.imageinfo?.[0];
    if (!info) return [];
    const previewUrl = info.thumburl || info.url || "";
    const downloadUrl = info.url || "";
    let pathExt = "";
    try { pathExt = new URL(downloadUrl).pathname.split(".").pop(); } catch { return []; }
    const ext = extensionFrom(pathExt);
    if (!IMAGE_TYPES.has(ext) || !secureImageUrl(previewUrl) || !secureImageUrl(downloadUrl)) return [];

    const metadata = info.extmetadata ?? {};
    return [{
      id: `commons-${item.pageid}`,
      title: cleanText(item.title?.replace(/^File:/, "").replaceAll("_", " ").replace(new RegExp(`\\.${ext}$`, "i"), ""), 120),
      previewUrl,
      downloadUrl,
      fileExtension: ext,
      creator: cleanText(metadata.Artist?.value || "Wikimedia Commons contributor", 100),
      license: cleanText(metadata.LicenseShortName?.value || "See source license", 64),
      source: "Wikimedia Commons",
      sourceUrl: `https://commons.wikimedia.org/wiki/${encodeURIComponent(item.title || "")}`,
      width: Number(info.width) || 0,
      height: Number(info.height) || 0,
      tags: [],
      description: cleanText(metadata.ImageDescription?.value || "", 300)
    }];
  });
}

async function searchDanbooru(query, page) {
  const normalized = query.toLocaleLowerCase()
    .replace(/\b(wallpapers?|backgrounds?|images?|pictures?|photos?|anime|illustration|art|hd|uhd|4k)\b/g, " ")
    .trim()
    .split(/\s+/)
    .filter(Boolean)
    .map((tag) => tag.replace(/[^\p{L}\p{N}_]/gu, "_"))
    .filter(Boolean)
    .join(" ");

  if (!normalized) return [];
  const cosplayFilter = /\\bcosplay\\b/i.test(query) ? "" : " -cosplay";
  const tags = `${normalized} rating:s${cosplayFilter} -photo -photorealistic -realistic -3d -irl`;
  const params = new URLSearchParams({ limit: "20", page: String(page), tags });
  const data = await fetchJson(`https://danbooru.donmai.us/posts.json?${params}`, "https://danbooru.donmai.us/");

  return data.flatMap((item) => {
    if (item.rating !== "s") return [];
    const ext = extensionFrom(item.file_ext);
    const downloadUrl = item.large_file_url || item.file_url || "";
    const previewUrl = item.preview_file_url || downloadUrl;
    if (!IMAGE_TYPES.has(ext) || !secureImageUrl(downloadUrl) || !secureImageUrl(previewUrl)) return [];
    const tagsList = String(item.tag_string ?? "").split(" ").filter(Boolean);
    return [{
      id: `danbooru-${item.id}`,
      title: cleanText(tagsList.slice(0, 8).join(" ").replaceAll("_", " ") || `Anime illustration ${item.id}`, 120),
      previewUrl,
      downloadUrl,
      fileExtension: ext,
      creator: "Danbooru contributor",
      license: "See original artist/source",
      source: "Danbooru",
      sourceUrl: `https://danbooru.donmai.us/posts/${item.id}`,
      width: Number(item.image_width) || 0,
      height: Number(item.image_height) || 0,
      tags: tagsList.slice(0, 40).map((tag) => tag.replaceAll("_", " ")),
      description: ""
    }];
  });
}


async function searchAniList(query) {
  const animeSearch = query.replace(
    /\\b(wallpapers?|backgrounds?|images?|pictures?|photos?|4k|uhd|hd|anime|illustration|art)\\b/gi,
    " "
  ).replace(/\\s+/g, " ").trim() || query;

  const mediaQuery = `query ($search: String) {
    Page(perPage: 10) {
      media(search: $search, type: ANIME, isAdult: false) {
        title { romaji english }
        characters(perPage: 8, sort: ROLE) {
          nodes { name { full } image { large } }
        }
      }
    }
  }`;
  const characterQuery = `query ($search: String) {
    Page(perPage: 10) {
      characters(search: $search) {
        nodes {
          name { full }
          image { large }
          media(perPage: 5) { nodes { title { romaji english } } }
        }
      }
    }
  }`;

  async function execute(queryText) {
    const response = await fetch("https://graphql.anilist.co", {
      method: "POST",
      headers: { "content-type": "application/json", accept: "application/json", "user-agent": USER_AGENT },
      body: JSON.stringify({ query: queryText, variables: { search: animeSearch } }),
      signal: AbortSignal.timeout(PROVIDER_TIMEOUT_MS)
    });
    if (!response.ok) throw new Error(`AniList returned HTTP ${response.status}`);
    return response.json();
  }

  const [mediaRoot, characterRoot] = await Promise.all([
    execute(mediaQuery), execute(characterQuery)
  ]);
  const results = new Map();

  for (const media of mediaRoot.data?.Page?.media ?? []) {
    const title = media.title?.romaji || media.title?.english || "";
    for (const character of media.characters?.nodes ?? []) {
      const name = cleanText(character.name?.full, 100);
      const image = character.image?.large || "";
      if (!name || !secureImageUrl(image)) continue;
      results.set(name.toLowerCase(), {
        id: `anilist-${name.toLowerCase().replace(/[^a-z0-9]+/g, "-")}`,
        title: title ? `${name} • ${title}` : name,
        previewUrl: image,
        downloadUrl: image,
        fileExtension: "jpg",
        creator: "AniList character artwork",
        license: "See original AniList source",
        source: "AniList",
        sourceUrl: "https://anilist.co/",
        width: 0,
        height: 0,
        tags: [name, title].filter(Boolean),
        description: ""
      });
    }
  }

  for (const character of characterRoot.data?.Page?.characters?.nodes ?? []) {
    const name = cleanText(character.name?.full, 100);
    const image = character.image?.large || "";
    if (!name || !secureImageUrl(image)) continue;
    const title = character.media?.nodes?.[0]?.title;
    const series = title?.romaji || title?.english || "";
    results.set(name.toLowerCase(), {
      id: `anilist-${name.toLowerCase().replace(/[^a-z0-9]+/g, "-")}`,
      title: series ? `${name} • ${series}` : name,
      previewUrl: image,
      downloadUrl: image,
      fileExtension: "jpg",
      creator: "AniList character artwork",
      license: "See original AniList source",
      source: "AniList",
      sourceUrl: "https://anilist.co/",
      width: 0,
      height: 0,
      tags: [name, series].filter(Boolean),
      description: ""
    });
  }
  return [...results.values()].slice(0, 20);
}

function isAnimeQuery(query) {
  return /\b(anime|manga|waifu|husbando|cosplay|anime character)\b/i.test(query);
}

export default async function handler(req, res) {
  if (req.method === "OPTIONS") {
    res.setHeader("access-control-allow-origin", "*");
    res.setHeader("access-control-allow-methods", "POST, OPTIONS");
    res.setHeader("access-control-allow-headers", "content-type");
    return res.status(204).end();
  }
  if (req.method !== "POST") {
    res.setHeader("allow", "POST, OPTIONS");
    return json(res, 405, { error: "Method not allowed. Use POST." });
  }

  const query = typeof req.body?.query === "string" ? req.body.query.trim().replace(/\s+/g, " ") : "";
  const page = Number.isInteger(Number(req.body?.page)) ? Math.max(1, Math.min(25, Number(req.body.page))) : 1;

  if (!query) return json(res, 400, { error: "A non-empty query is required." });
  if (query.length > 160) return json(res, 400, { error: "Query must be 160 characters or fewer." });
  if (tokenize(query).length === 0) return json(res, 400, { error: "Query must contain searchable words." });

  const providers = [
    ["anilist", () => searchAniList(query)],
    ["openverse", () => searchOpenverse(query, page)],
    ["wikimedia", () => searchWikimedia(query, page)]
  ];
  if (isAnimeQuery(query)) providers.push(["danbooru", () => searchDanbooru(query, page)]);

  const settled = await Promise.allSettled(providers.map(([, run]) => run()));
  const results = [];
  const providerStatus = {};

  settled.forEach((result, index) => {
    const [name] = providers[index];
    if (result.status === "fulfilled") {
      providerStatus[name] = "ok";
      results.push(...result.value);
    } else {
      providerStatus[name] = "unavailable";
    }
  });

  if (Object.values(providerStatus).every((status) => status !== "ok")) {
    return json(res, 502, {
      error: "All image providers are temporarily unavailable.",
      providerStatus
    });
  }

  const aniListResults = results.filter((result) => result.source === "AniList");
  const ranked = rankAndDedupe(aniListResults.length ? aniListResults : results, query, 40);
  return json(res, 200, {
    query,
    page,
    count: ranked.length,
    results: ranked,
    providerStatus,
    engine: "arka-search-core",
    version: "0.1.0"
  });
}
