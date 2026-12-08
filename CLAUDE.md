# Rules

## Never commit or develop directly on `main`

All development work (implementation, fixes, scaffolding, plan execution) must happen on a feature branch or isolated git worktree — never directly on `main`.

- Before making any code change or commit, check the current branch (`git branch --show-current`).
- If it's `main`, create a feature branch or worktree first (e.g. via `EnterWorktree`) without asking — this is a standing rule, not a per-task decision.
- Never run `git commit` while `main` is checked out.
- It's still fine to ask about *where* a worktree should live or how to name the branch if that's genuinely unclear.
