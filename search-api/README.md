# Arka Search Core — v1

A serverless image-search API for Arka. It runs as a Vercel Node.js Function and does not require a database, API key, or always-on worker.

## v1 providers

- **Openverse** — openly licensed image results.
- **Wikimedia Commons** — public media with source and licence metadata.
- **Danbooru** — optional anime-only provider when the query explicitly mentions anime, manga, waifu, husbando, or cosplay. Only the provider's safe-rated (`rating:s`) posts are accepted; cosplay and photo-style tags are excluded.

The engine merges provider results, validates HTTPS image URLs and supported formats, scores title/tag matches, gives a small boost to higher-resolution images, and removes duplicate download URLs.

## Deploy to Vercel

1. Import this GitHub repository into Vercel (or add a new Vercel project).
2. Set **Root Directory** to `search-api`.
3. Use the Node.js runtime (Node 20 or newer).
4. Deploy. No environment variables are required for v1.

The Android app repository remains an Android project; keeping the API in its own subdirectory lets Vercel deploy only this folder without changing the app build.

## API

`POST /api/search`

Request:

```json
{
  "query": "rainy Tokyo street neon at night",
  "page": 1
}
```

Response:

```json
{
  "query": "rainy Tokyo street neon at night",
  "page": 1,
  "count": 1,
  "results": [
    {
      "id": "openverse-example",
      "title": "Tokyo street at night",
      "previewUrl": "https://...",
      "downloadUrl": "https://...",
      "fileExtension": "jpg",
      "creator": "Contributor",
      "license": "CC BY 4.0",
      "source": "Openverse",
      "sourceUrl": "https://...",
      "width": 1920,
      "height": 1080,
      "tags": ["Tokyo", "night"],
      "description": "",
      "score": 18
    }
  ],
  "providerStatus": {
    "openverse": "ok",
    "wikimedia": "ok"
  },
  "engine": "arka-search-core",
  "version": "0.1.0"
}
```

- Query length is limited to 160 characters.
- Page numbers are clamped to 1–25.
- Each provider request has a 7.5-second timeout and providers are queried in parallel.
- Partial provider failure does not fail the whole search.
- Responses are cached at the Vercel edge for 2 minutes, with stale-while-revalidate for 5 minutes.
- The API accepts POST from the Android app; CORS is enabled for native/mobile clients.

## Local tests

From this directory:

```sh
npm test
```

## Current limitations

This is the first retrieval/ranking layer, not a fully independent image index. It queries upstream providers per request. No AI model or semantic embedding service is used yet, and Vercel serverless functions do not run persistent crawlers. Future versions can add query expansion, an indexed metadata store, semantic retrieval, and feedback signals without changing the response contract.
