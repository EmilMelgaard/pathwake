# Security policy

## Reporting a vulnerability

Please report security problems privately through
[GitHub's private vulnerability reporting](https://github.com/EmilMelgaard/pathwake/security/advisories/new),
not in a public issue. Pathwake is maintained in spare time, so a fix can take a little while; you'll get an answer.

Only the latest release gets fixes.

## Verifying a download

Releases are only published by the [release workflow](.github/workflows/release.yml), and their files can't be
changed afterwards. Every release is signed with the same key, whose certificate has this SHA-256 fingerprint:

```text
a05235f05bb59b779151800312113b453a02d375b565995a6751a87c50683b55
```

Android refuses to install an update signed with any other key over an installed Pathwake. To check that an APK was
built by this repository's release workflow, from the tagged source, use the [GitHub CLI](https://cli.github.com/):

```sh
gh attestation verify pathwake-X.Y.Z.apk --repo EmilMelgaard/pathwake
```

The release notes also list each APK's SHA-256 checksum.
