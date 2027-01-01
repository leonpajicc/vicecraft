# Baseline artifact

Place the unchanged uploaded file here as:

`vice-beta-0.7.2-auth-callback-fix.jar`

The JAR is intentionally ignored by Git until it is explicitly added. This avoids accidentally committing binaries or changing the baseline while source recovery is in progress.

Once the file is present:
- Run `./scripts/decompile-0.7.2.sh` locally, or
- Push the JAR to this path and run the **Recover ViceCraft 0.7.2 Java sources** GitHub Actions workflow.

Expected SHA-256:

`6150dc0912c5f122b47735d0f2683dfa62e1a9e722bd5c7af56ffd592955fcde`
