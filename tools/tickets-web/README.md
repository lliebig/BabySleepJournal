# Tickets board

A small local Kanban board for the Markdown tickets in `.tickets/`. Plain HTML, CSS and JS, plus a tiny Python server (standard library only) that reads and writes the ticket files.

```sh
python3 tools/tickets-web/server.py
# open http://localhost:8765
```

Options: `--port 9000` and `--dir path/to/.tickets`.

- The board's title is the name of the folder that contains `.tickets` (the project name).
- The ☾/☀︎ button switches between light and dark mode. The choice is remembered; without one the board follows the system setting.
- Lanes come from the `status` values listed in `template.md` (`backlog | in_progress | ...`). Drag a card to another lane to change its status.
- Click a card for its details, then **Edit** to change the fields or the Markdown body.
- Filter by type, priority and created date in the top bar.
- **New ticket** starts from `template.md` with the next free ID and today's date, and saves it as `tkt-NNN-title-slug.md`. `template.md` itself is not shown on the board.
- Saving keeps the front matter's key order and the `# a | b` comments. The board reloads when the window regains focus, so edits made in an editor show up.

The server only listens on `127.0.0.1` and only touches `*.md` files directly inside the tickets folder.
