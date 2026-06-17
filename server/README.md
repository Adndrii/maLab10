# Lab9 mock REST API

Local `json-server` instance providing the four endpoints required by Lab9:

- `GET /items` — list of all finance items
- `GET /items/:id` — single item by id
- `POST /items` — create a new item
- `DELETE /items/:id` — delete an item

## Run it

Requires Node.js. From this folder:

```
npx json-server@0.17.4 --watch db.json --port 3000
```

Pinned to `0.17.4` (not the v1 beta) because that version keeps numeric ids
exactly as written in `db.json` — newer json-server betas return ids as
strings, which doesn't match the app's `Int` id field.

The server listens on `http://localhost:3000`.

## Connecting from the app

- Android **emulator**: the app is configured to call `http://10.0.2.2:3000/`,
  which is the special alias the emulator uses to reach `localhost` on the
  host machine. Keep the server running on port 3000 while using the app.
- Physical device on the same Wi-Fi: replace `10.0.2.2` with your PC's LAN IP
  in `NetworkModule.kt` (`BASE_URL`).

## Resetting data

Stop the server and restore `db.json` from git/this folder to reset the
dataset (json-server writes additions/deletions straight back into the file).
