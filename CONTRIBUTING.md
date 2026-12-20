# Contributing

`poop` is an Android-only, WHOOP-only fork of NOOP.

- Full guide: [docs/CONTRIBUTING.md](docs/CONTRIBUTING.md)
- Scope: [docs/SCOPE.md](docs/SCOPE.md)
- Build and test: [docs/BUILD.md](docs/BUILD.md), [docs/ANDROID.md](docs/ANDROID.md)
- Agent guidance: [AGENTS.md](AGENTS.md)

Quick checks before a PR:

```bash
cd android && ./gradlew testDebugUnitTest
cd ..
python3 -m unittest discover -s Tools -p 'test_*.py'
python3 Tools/doc_comment_lint.py
python3 Tools/i18n_audit.py --ci HEAD
```

By opening a PR you agree your contribution is licensed under the
[PolyForm Noncommercial 1.0.0](LICENSE).
