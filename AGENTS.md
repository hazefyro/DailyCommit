# Agent guide

DailyCommit is a Kotlin Multiplatform habit tracker. Planned work and the roadmap are tracked in
[GitHub Issues](https://github.com/hazefyro/DailyCommit/issues), including the current milestone
[Android offline v0.1](https://github.com/hazefyro/DailyCommit/issues/11).

Read [CONTRIBUTING.md](./CONTRIBUTING.md) for project structure, build and test commands, database
schema rules, and pull request conventions, and read the [UI guide](./docs/design/README.md)
before changing the interface.

## Guidelines

- Keep changes focused and scoped to the request or issue (one feature or fix per pull request).
- If you run into ambiguity or a product decision, ask before widening the scope.
- Run `just lint` and `just test`, plus the checks for every platform you touched.
- For interface changes, check the affected layouts in True Black and White, and say in the pull
  request what you checked. Screenshots are optional.
- Link the relevant issue in the pull request description (e.g. `Closes #<number>`), and do not
  merge unless asked.
