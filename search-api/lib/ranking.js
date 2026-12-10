const STOP_WORDS = new Set([
  "a", "an", "and", "at", "by", "for", "from", "in", "into", "is", "of",
  "on", "or", "the", "to", "with", "wallpaper", "wallpapers", "background",
  "backgrounds", "image", "images", "picture", "pictures", "photo", "photos",
  "hd", "uhd", "4k", "8k"
]);

export function tokenize(value = "") {
  return String(value)
    .toLocaleLowerCase()
    .normalize("NFKD")
    .replace(/[\u0300-\u036f]/g, "")
    .split(/[^\p{L}\p{N}]+/u)
    .filter((word) => word.length > 1 && !STOP_WORDS.has(word));
}

export function scoreResult(result, query) {
  const terms = [...new Set(tokenize(query))];
  if (terms.length === 0) return 0;

  const title = String(result.title ?? "").toLocaleLowerCase();
  const searchable = [
    title,
    ...(Array.isArray(result.tags) ? result.tags : []),
    result.description ?? "",
    result.creator ?? ""
  ].join(" ").toLocaleLowerCase();

  const matched = terms.filter((term) => searchable.includes(term));
  const titleMatches = terms.filter((term) => title.includes(term));
  const coverage = matched.length / terms.length;
  const titleCoverage = titleMatches.length / terms.length;
  const exactPhrase = title.includes(String(query).toLocaleLowerCase()) ? 2 : 0;

  const width = Number(result.width) || 0;
  const height = Number(result.height) || 0;
  const pixels = width * height;
  const resolutionBonus = pixels >= 3840 * 2160 ? 1.5
    : pixels >= 1920 * 1080 ? 1
    : pixels >= 1280 * 720 ? 0.5
    : 0;

  return coverage * 8 + titleCoverage * 5 + exactPhrase + resolutionBonus;
}

export function rankAndDedupe(results, query, limit = 40) {
  const unique = new Map();

  for (const result of results) {
    if (!result?.downloadUrl || !result?.previewUrl) continue;
    const key = String(result.downloadUrl).split("?")[0].replace(/\/$/, "");
    const current = unique.get(key);
    if (!current || scoreResult(result, query) > scoreResult(current, query)) {
      unique.set(key, result);
    }
  }

  return [...unique.values()]
    .map((result) => ({ ...result, score: scoreResult(result, query) }))
    .sort((a, b) => b.score - a.score)
    .slice(0, limit);
}
