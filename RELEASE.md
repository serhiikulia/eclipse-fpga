# Release checklist

1. Check the symbolic name, contributor attribution, Apache-2.0 license, and rights to all template files. Keep user settings, workspaces, tool installations and private paths out of the source archive.
2. Update the bundle, feature, category, build and test versions together. Use a new version for any changed public artifact.
3. Run the build, smoke and UI checks from the README. Inspect the generated p2 metadata and verify the archive with the Eclipse p2 director. Check installation, upgrades and removal in a disposable Eclipse instance with the declared dependencies.
4. Check one real board with the owner's approval before making hardware compatibility claims. Document board revisions, pin mappings and any untested functions.
5. Review the unsigned development build policy. Arrange release signing before wider distribution, publish checksums and release notes, and host the contents of the p2 ZIP at a stable HTTPS URL. Confirm the site works from a clean workspace before announcing it.
