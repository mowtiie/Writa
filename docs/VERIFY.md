# Verifying a release

Only install Writa APKs that pass these checks. They confirm the file is a genuine, unmodified build.

## APK signature

Check the APK with [apksigner](https://developer.android.com/studio/command-line/apksigner.html#options-verify):

```
apksigner verify --print-certs writa-vX.X.apk
```

The output must start with `Verifies`, and the certificate's SHA-256 digest must match:

```
8b6751f3c33185635f989530b6c073a1397b3d412befae6906a2eb5845d2de63
```

## PGP signature

Each release also comes with a detached `.asc` signature. It confirms that I published the file, independent of GitHub.

Import my public key and check that GPG shows this fingerprint:

```
curl -O https://mowtiie.cc/PGP_PUBLIC_KEY.asc
gpg --import PGP_PUBLIC_KEY.asc
```

```
9EA2 8F46 7802 5092 7643 1B69 42B5 FA42 AA63 90E1
```

Then verify the download:

```
gpg --verify writa-vX.X.apk.asc writa-vX.X.apk
```

A valid signature looks like:

```
Good signature from "Mowtiie <mowtiie.dev@gmail.com>"
```
