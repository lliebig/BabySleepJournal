# Tickets board

A small local Kanban board for the Markdown tickets in `.tickets/`. Plain HTML, CSS and JS, plus a tiny Python server (standard library only) that reads and writes the ticket files.

```sh
python3 tools/tickets-web/server.py
# open http://localhost:8765
```

Options: `--port 9000`, `--dir path/to/.tickets` and `--config path/to/board.json` (for example, one settings file per project when you point `--dir` at another project's tickets).

- The board's title defaults to the name of the folder that contains `.tickets` (the project name). Click the title to rename it in place (Enter saves, Esc cancels, an empty title goes back to the folder name).
- The pen button next to the title opens the board settings: title and an icon. The icon is a path to an image (PNG, JPG, SVG, GIF, WebP or ICO), relative to the project folder or absolute, e.g. `assets/icon.jpeg`. It shows next to the title and as the tab's favicon.
- Both are stored in `tools/tickets-web/board.json`, next to the web GUI and outside `.tickets`, so the settings don't get mixed in with the tickets. You can also edit it by hand:

  ```json
  { "title": "Baby Sleep Journal", "icon": "assets/icon.jpeg" }
  ```
- The ☾/☀︎ button switches between light and dark mode. The choice is remembered; without one the board follows the system setting.
- Lanes come from the `status` values listed in `template.md` (`backlog | in_progress | ...`). Drag a card to another lane to change its status.
- Click a card for its details, then **Edit** to change the fields or the Markdown body.
- Filter by type, priority and created date in the top bar.
- **New ticket** starts from `template.md` with the next free ID and today's date, and saves it as `tkt-NNN-title-slug.md`. `template.md` itself is not shown on the board.
- Saving keeps the front matter's key order and the `# a | b` comments. The board reloads when the window regains focus, so edits made in an editor show up.

The server only listens on `127.0.0.1` and only writes `*.md` files directly inside the tickets folder, plus its `board.json` settings file.
