# Security Policy

## Reporting a Vulnerability
Please report security issues privately by opening a security advisory in the repository or contacting the maintainers directly before public disclosure.

## Security Guarantees
- Credentials (Git HTTPS tokens) are encrypted using Android Keystore (`AES/GCM/NoPadding`) and never stored in plain text.
- Extensions run strictly as declarative JSON theme/snippet manifests with explicit user permission approval—no dynamic `.dex`/`.jar`/`.so` code loading.
- Source code stays local unless explicitly pushed by the user to a configured Git remote.
