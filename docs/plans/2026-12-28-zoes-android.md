# Zoes for Android

The first Android app: the part of the iPhone app that needs no new pocketd verb and no Google account. Its shape is [ADR 0009](../adr/0009-native-android-app.md).

## What ships, and what waits

| Area | Ships | Waits |
|---|---|---|
| Pairing | Pairing link from the camera or pasted, the confirm step, every refusal's own message | In-app QR scanner, cloud sign-in |
| Connection | Connect, redial with backoff, redial on foreground, removed device, version too old on either side | |
| Home | Machine switcher, sessions grouped Up next, Working and Recent, search, project filter | Pin, rename, close, swipe actions |
| Chat | Prompts, replies in markdown, the steps of the work and each step's detail, todos, plans, notices, errors, copy a reply, older pages, send, send again, stop | Attachments, slash commands, model and access pickers, diffs, answering AskUserQuestion |
| Asks | Allow once, the ask's own options, Deny | Deny with a message |
| New session | Project, an existing checkout, agent, first message | New worktree, branch and PR pickers, model, effort, access |
| Settings | Paired machines, forget, pair another, version | Appearance, notifications |
| Elsewhere | | Terminal, git, GitHub, files, push notifications, widgets, tablet layout |

## Done when

Each line is a step of the emulator journey against a pocketd built from the tree, with the fake claude of `packages/pocketd/e2e/fakeclaude`:

1. An unpaired app opens on pairing.
2. Pasted text with no pairing link in it is refused, and says so.
3. A link with a code the machine never made is refused with "This code doesn't match".
4. The machine's own pairing link shows "Pair with <machine>?" and pairs; Home shows the machine connected and no sessions.
5. New session starts a session in a project's checkout with a first message, and opens its chat with the reply.
6. A prompt sent from the chat shows at once and is answered.
7. A command that needs approval shows the ask with the command; Allow once runs it and the reply follows.
8. Deny refuses it, and the ask goes.
9. Home lists the session under Recent.
10. With the machine stopped, Home says it is reconnecting; with it back, the app reconnects by itself.
11. Dark appearance follows the system.
12. Settings lists the machine with its state.
13. A phone removed on the machine is told so and offered to pair again.

And: `./gradlew test :app:assembleDebug` passes with warnings as errors, and CI runs it on every PR that touches `packages/android` or pocketd's golden frames.
