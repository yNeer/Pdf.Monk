#!/usr/bin/env python3
"""
PDF Monk Telegram Group & Bug Report Bot (zero external dependencies).

Handles:
  /bug <description>   Submit a bug report with optional photo, video, screen
                       recording, or by replying to an older message/media.
                       Creates a GitHub Issue when GITHUB_TOKEN is provided and
                       logs every report locally to bug_reports.jsonl.
  /latest              Reply with the latest PDF Monk GitHub Release & APK link.
  /help, /start        Show usage instructions.

Environment variables (NEVER hardcode secrets):
  TELEGRAM_BOT_TOKEN   Required. Bot token from @BotFather.
  GITHUB_TOKEN         Optional. GitHub token with `issues:write` to open issues.
  GITHUB_REPO          Optional. Defaults to "yNeer/Pdf.Monk".
  BUG_LOG_PATH         Optional. Defaults to "bug_reports.jsonl".
  OFFSET_PATH          Optional. Defaults to ".telegram_bot_offset".

Usage:
  python3 scripts/pdf_monk_telegram_bot.py         # long-polling daemon
  python3 scripts/pdf_monk_telegram_bot.py --once  # drain pending backlog & exit
"""

from __future__ import annotations

import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

BOT_TOKEN = os.environ.get("TELEGRAM_BOT_TOKEN", "").strip()
GITHUB_TOKEN = os.environ.get("GITHUB_TOKEN", "").strip()
GITHUB_REPO = os.environ.get("GITHUB_REPO", "yNeer/Pdf.Monk").strip()
BUG_LOG_PATH = Path(os.environ.get("BUG_LOG_PATH", "bug_reports.jsonl"))
OFFSET_PATH = Path(os.environ.get("OFFSET_PATH", ".telegram_bot_offset"))


def tg_request(method: str, payload: dict[str, Any] | None = None, timeout: int = 35) -> dict[str, Any]:
    url = f"https://api.telegram.org/bot{BOT_TOKEN}/{method}"
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    headers = {"Content-Type": "application/json"} if data is not None else {}
    req = urllib.request.Request(url, data=data, headers=headers, method="POST" if data else "GET")
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        body = exc.read().decode("utf-8", errors="replace")
        print(f"[telegram] {method} HTTP {exc.code}: {body[:240]}", file=sys.stderr)
        return {"ok": False, "error_code": exc.code, "description": body[:240]}
    except Exception as exc:
        print(f"[telegram] {method} error: {exc}", file=sys.stderr)
        return {"ok": False, "description": str(exc)}


def gh_request(path: str, payload: dict[str, Any] | None = None) -> dict[str, Any]:
    url = f"https://api.github.com{path}"
    headers = {
        "Accept": "application/vnd.github+json",
        "User-Agent": "PDF-Monk-Telegram-Bot",
    }
    if GITHUB_TOKEN:
        headers["Authorization"] = f"Bearer {GITHUB_TOKEN}"
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    if data is not None:
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=data, headers=headers, method="POST" if data else "GET")
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            return json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        body = exc.read().decode("utf-8", errors="replace")
        print(f"[github] {path} HTTP {exc.code}: {body[:240]}", file=sys.stderr)
        return {"_error": f"HTTP {exc.code}: {body[:240]}"}
    except Exception as exc:
        print(f"[github] {path} error: {exc}", file=sys.stderr)
        return {"_error": str(exc)}


def load_offset() -> int:
    if OFFSET_PATH.exists():
        try:
            return int(OFFSET_PATH.read_text(encoding="utf-8").strip())
        except ValueError:
            return 0
    return 0


def save_offset(offset: int) -> None:
    OFFSET_PATH.write_text(str(offset), encoding="utf-8")


def extract_media_info(msg: dict[str, Any]) -> list[dict[str, Any]]:
    """Collect attachment metadata from a Telegram message (photo, video, doc, animation)."""
    items: list[dict[str, Any]] = []
    if msg.get("photo"):
        largest = max(msg["photo"], key=lambda p: p.get("file_size", 0))
        items.append({
            "type": "screenshot (photo)",
            "file_id": largest.get("file_id"),
            "file_unique_id": largest.get("file_unique_id"),
            "width": largest.get("width"),
            "height": largest.get("height"),
            "size_bytes": largest.get("file_size"),
        })
    if msg.get("video"):
        v = msg["video"]
        items.append({
            "type": "screen video",
            "file_id": v.get("file_id"),
            "file_unique_id": v.get("file_unique_id"),
            "file_name": v.get("file_name"),
            "mime_type": v.get("mime_type"),
            "width": v.get("width"),
            "height": v.get("height"),
            "duration_sec": v.get("duration"),
            "size_bytes": v.get("file_size"),
        })
    if msg.get("video_note"):
        vn = msg["video_note"]
        items.append({
            "type": "video note",
            "file_id": vn.get("file_id"),
            "file_unique_id": vn.get("file_unique_id"),
            "duration_sec": vn.get("duration"),
            "size_bytes": vn.get("file_size"),
        })
    if msg.get("animation"):
        a = msg["animation"]
        items.append({
            "type": "animation/gif",
            "file_id": a.get("file_id"),
            "file_name": a.get("file_name"),
            "mime_type": a.get("mime_type"),
            "duration_sec": a.get("duration"),
            "size_bytes": a.get("file_size"),
        })
    if msg.get("document"):
        d = msg["document"]
        items.append({
            "type": "document/attachment",
            "file_id": d.get("file_id"),
            "file_unique_id": d.get("file_unique_id"),
            "file_name": d.get("file_name"),
            "mime_type": d.get("mime_type"),
            "size_bytes": d.get("file_size"),
        })
    return items


def build_message_link(chat: dict[str, Any], message_id: int | None) -> str | None:
    if not message_id:
        return None
    username = chat.get("username")
    if username:
        return f"https://t.me/{username}/{message_id}"
    chat_id = str(chat.get("id", ""))
    if chat_id.startswith("-100"):
        return f"https://t.me/c/{chat_id[4:]}/{message_id}"
    return None


def parse_command(text: str) -> tuple[str | None, str]:
    text = text.strip()
    if not text.startswith("/"):
        return None, ""
    parts = text.split(maxsplit=1)
    cmd_token = parts[0][1:].split("@", 1)[0].lower()
    args = parts[1].strip() if len(parts) > 1 else ""
    return cmd_token, args


def reply(chat_id: int, reply_to_message_id: int | None, text: str, reply_markup: dict[str, Any] | None = None) -> None:
    payload: dict[str, Any] = {
        "chat_id": chat_id,
        "text": text,
        "parse_mode": "HTML",
        "disable_web_page_preview": True,
    }
    if reply_to_message_id:
        payload["reply_parameters"] = {"message_id": reply_to_message_id, "allow_sending_without_reply": True}
    if reply_markup:
        payload["reply_markup"] = reply_markup
    tg_request("sendMessage", payload)


def escape_html(s: str) -> str:
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def format_size(num: int | None) -> str:
    if not num:
        return "unknown size"
    if num < 1024:
        return f"{num} B"
    if num < 1024 * 1024:
        return f"{num / 1024:.1f} KB"
    return f"{num / (1024 * 1024):.1f} MB"


def handle_report(msg: dict[str, Any], args: str, kind: str = "bug") -> None:
    is_feature = (kind == "feature")
    chat = msg.get("chat", {})
    chat_id = chat["id"]
    msg_id = msg.get("message_id")
    sender = msg.get("from", {})
    reporter_name = sender.get("username")
    reporter = f"@{reporter_name}" if reporter_name else sender.get("first_name", "Unknown user")
    replied = msg.get("reply_to_message") or {}

    description = args
    if not description and replied:
        description = (replied.get("text") or replied.get("caption") or "").strip()

    media = extract_media_info(msg)
    replied_media = extract_media_info(replied) if replied else []
    all_media = media + replied_media

    if not description and not all_media:
        if is_feature:
            reply(
                chat_id,
                msg_id,
                "<b>How to request a feature:</b>\n"
                "• Send <code>/feature Describe your idea</code>\n"
                "• Or attach a <b>screenshot / mockup / video</b> with caption <code>/feature Your idea</code>\n"
                "• Or <b>reply</b> to an older message/media with <code>/feature Your note</code>",
            )
        else:
            reply(
                chat_id,
                msg_id,
                "<b>How to report a bug:</b>\n"
                "• Send <code>/bug Describe the issue</code>\n"
                "• Or attach a <b>screenshot / screen video</b> with caption <code>/bug What went wrong</code>\n"
                "• Or <b>reply</b> to an older screenshot/video/message with <code>/bug Your note</code>",
            )
        return

    default_title = "Feature request with media attachment" if is_feature else "Bug report with media attachment"
    title_text = (description or default_title).splitlines()[0][:80]
    issue_prefix = "[Telegram Feature]" if is_feature else "[Telegram Bug]"
    issue_label = "enhancement" if is_feature else "bug"
    heading = "### Feature Request from Telegram" if is_feature else "### Bug Report from Telegram"
    reply_noun = "Feature request" if is_feature else "Bug report"
    issue_title = f"{issue_prefix} {title_text}"
    msg_link = build_message_link(chat, msg_id)
    replied_link = build_message_link(chat, replied.get("message_id")) if replied else None
    timestamp = datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M UTC")

    body_lines = [
        heading,
        f"- **Reporter:** {reporter}",
        f"- **Chat:** {chat.get('title') or chat.get('type', 'private')}",
        f"- **Submitted:** {timestamp}",
    ]
    if msg_link:
        body_lines.append(f"- **Message Link:** {msg_link}")
    if replied_link:
        body_lines.append(f"- **Original Media / Message:** {replied_link}")

    body_lines.append("")
    body_lines.append("### Description")
    body_lines.append(description or "_No text description provided (see attached media in Telegram)._")

    if all_media:
        body_lines.append("")
        body_lines.append("### Attached Screenshots / Screen Videos")
        for idx, item in enumerate(all_media, start=1):
            meta_parts = [item["type"], format_size(item.get("size_bytes"))]
            if item.get("width") and item.get("height"):
                meta_parts.append(f"{item['width']}x{item['height']}")
            if item.get("duration_sec"):
                meta_parts.append(f"{item['duration_sec']}s")
            if item.get("file_name"):
                meta_parts.append(str(item["file_name"]))
            body_lines.append(f"{idx}. **{' · '.join(meta_parts)}** (Telegram `file_unique_id`: `{item.get('file_unique_id', 'n/a')}`)")

    issue_body = "\n".join(body_lines)

    record = {
        "kind": kind,
        "timestamp": timestamp,
        "chat_id": chat_id,
        "chat_title": chat.get("title"),
        "message_id": msg_id,
        "message_link": msg_link,
        "replied_link": replied_link,
        "reporter": reporter,
        "description": description,
        "media": all_media,
        "github_issue_url": None,
    }

    issue_url = None
    if GITHUB_TOKEN:
        gh_resp = gh_request(
            f"/repos/{GITHUB_REPO}/issues",
            {
                "title": issue_title,
                "body": issue_body,
                "labels": [issue_label],
            },
        )
        if gh_resp.get("html_url"):
            issue_url = gh_resp["html_url"]
            record["github_issue_url"] = issue_url

    with BUG_LOG_PATH.open("a", encoding="utf-8") as fh:
        fh.write(json.dumps(record, ensure_ascii=False) + "\n")

    media_summary = f"\n<b>Attachments captured:</b> {len(all_media)}" if all_media else ""
    if issue_url:
        reply(
            chat_id,
            msg_id,
            f"<b>{reply_noun} logged!</b>{media_summary}\n"
            f"Reporter: {escape_html(reporter)}\n"
            f"Issue: <a href=\"{escape_html(issue_url)}\">{escape_html(issue_url)}</a>",
        )
    else:
        reply(
            chat_id,
            msg_id,
            f"<b>{reply_noun} received!</b>{media_summary}\n"
            f"Reporter: {escape_html(reporter)}\n"
            f"Saved for triage in PDF Monk.",
            reply_markup={
                "inline_keyboard": [[{
                    "text": "Open GitHub Issues",
                    "url": f"https://github.com/{GITHUB_REPO}/issues",
                }]]
            },
        )


def handle_latest(msg: dict[str, Any]) -> None:
    chat_id = msg["chat"]["id"]
    msg_id = msg.get("message_id")
    rel = gh_request(f"/repos/{GITHUB_REPO}/releases/latest")
    if rel.get("_error") or not rel.get("tag_name"):
        reply(
            chat_id,
            msg_id,
            f"View the latest releases at <a href=\"https://github.com/{GITHUB_REPO}/releases\">GitHub Releases</a>.",
        )
        return

    tag = rel["tag_name"]
    rel_url = rel.get("html_url", f"https://github.com/{GITHUB_REPO}/releases/tag/{tag}")
    assets = rel.get("assets", [])
    arm64 = next((a for a in assets if "arm64-v8a" in a.get("name", "") and a.get("name", "").endswith(".apk")), None)

    buttons = [[{"text": "Release Page", "url": rel_url}]]
    if arm64 and arm64.get("browser_download_url"):
        buttons.append([{"text": "Download arm64-v8a APK", "url": arm64["browser_download_url"]}])

    reply(
        chat_id,
        msg_id,
        f"<b>Latest PDF Monk Release:</b> <code>{escape_html(tag)}</code>\n"
        "100% Free · Open Source · Offline-first Rust core",
        reply_markup={"inline_keyboard": buttons},
    )


def handle_help(msg: dict[str, Any]) -> None:
    chat_id = msg["chat"]["id"]
    msg_id = msg.get("message_id")
    reply(
        chat_id,
        msg_id,
        "<b>PDF Monk Bot Commands</b>\n\n"
        "• <code>/bug &lt;description&gt;</code> — Report a bug (attach or reply to screenshot/screen video)\n"
        "• <code>/feature &lt;description&gt;</code> — Request a new feature or improvement\n"
        "• <code>/latest</code> — Get the latest PDF Monk APK download link\n"
        "• <code>/help</code> — Show this help message\n\n"
        "<i>Tip: In groups, make sure @Pdfmonkbot is an Admin or Privacy Mode is off in @BotFather so it can read replied screenshots and videos.</i>",
        reply_markup={
            "inline_keyboard": [
                [{"text": "Updates Channel (@PDFmonk)", "url": "https://t.me/PDFmonk"}],
                [{"text": "GitHub Issues", "url": f"https://github.com/{GITHUB_REPO}/issues"}],
            ]
        },
    )


def process_update(update: dict[str, Any]) -> None:
    msg = update.get("message") or update.get("edited_message")
    if not msg:
        return
    raw_text = (msg.get("text") or msg.get("caption") or "").strip()
    cmd, args = parse_command(raw_text)
    if cmd == "bug":
        handle_report(msg, args, kind="bug")
    elif cmd == "feature":
        handle_report(msg, args, kind="feature")
    elif cmd == "latest":
        handle_latest(msg)
    elif cmd in ("help", "start"):
        handle_help(msg)


def poll(once: bool = False) -> None:
    if not BOT_TOKEN:
        print("ERROR: TELEGRAM_BOT_TOKEN environment variable is required.", file=sys.stderr)
        sys.exit(1)

    offset = load_offset()
    while True:
        res = tg_request(
            "getUpdates",
            {
                "offset": offset,
                "timeout": 0 if once else 25,
                "allowed_updates": ["message", "edited_message"],
            },
            timeout=15 if once else 35,
        )
        if not res.get("ok"):
            if once:
                break
            time.sleep(3)
            continue

        updates = res.get("result", [])
        for upd in updates:
            try:
                process_update(upd)
            except Exception as exc:
                print(f"[bot] failed update {upd.get('update_id')}: {exc}", file=sys.stderr)
            offset = max(offset, upd["update_id"] + 1)
            save_offset(offset)

        if once:
            break


if __name__ == "__main__":
    poll(once="--once" in sys.argv[1:])
