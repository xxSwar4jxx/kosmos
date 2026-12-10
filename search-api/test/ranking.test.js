import test from "node:test";
import assert from "node:assert/strict";
import { rankAndDedupe, scoreResult, tokenize } from "../lib/ranking.js";

test("tokenize removes generic wallpaper words and punctuation", () => {
  assert.deepEqual(tokenize("Rainy Tokyo street wallpaper 4K!"), ["rainy", "tokyo", "street"]);
});

test("ranking prefers title and tag matches", () => {
  const relevant = { id: "a", title: "Rainy Tokyo street at night", tags: ["neon"] };
  const irrelevant = { id: "b", title: "Sunny beach", tags: ["ocean"] };
  assert.ok(scoreResult(relevant, "rainy Tokyo neon") > scoreResult(irrelevant, "rainy Tokyo neon"));
});

test("deduplication keeps one result for the same original image URL", () => {
  const results = [
    { id: "a", title: "City", previewUrl: "https://img.test/a.jpg", downloadUrl: "https://img.test/a.jpg?size=small" },
    { id: "b", title: "Tokyo city at night", previewUrl: "https://img.test/b.jpg", downloadUrl: "https://img.test/a.jpg?size=large" }
  ];
  const ranked = rankAndDedupe(results, "Tokyo city at night");
  assert.equal(ranked.length, 1);
  assert.equal(ranked[0].id, "b");
});
