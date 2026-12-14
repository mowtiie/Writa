# Markdown compatibility fixtures

One folder per source app, written by hand in the shape of that app's export. No real notes. The files are stored
byte for byte (`-text` in `.gitattributes`), so line endings and encodings survive a checkout.

| Folder | Stands for |
| --- | --- |
| `joplin-frontmatter` | Joplin, "MD + Front Matter" export: folders, dates, tags, folded titles |
| `joplin-markdown` | Joplin, plain "MD" export with `_resources/` |
| `obsidian` | An Obsidian vault: both `tags` forms, `[[links]]`, callouts, inline `#tags`, embeds |
| `bear` | Bear: title as the first heading, inline and multi-word tags |
| `notion` | Notion "Markdown & CSV" export, unzipped (tests zip it): id suffixes, relative links |
| `logseq` | Logseq: `key:: value` properties and outline bullets |
| `encodings` | CRLF, BOMs, UTF-16, a non-UTF-8 file and an empty one |

The Notion, Joplin and Logseq shapes follow those apps' documented formats, not a fresh export from each.
