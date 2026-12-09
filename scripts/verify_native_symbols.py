"""Report native library and native debug metadata coverage in an Android App Bundle."""
import pathlib
import sys
import zipfile


def coverage(bundle):
    with zipfile.ZipFile(bundle) as archive:
        entries = archive.namelist()
        libraries = {
            tuple(name.split("/")[-2:])
            for name in entries
            if "/lib/" in name and name.endswith(".so")
        }
        symbols = {
            (parts[-2], parts[-1].removesuffix(".sym").removesuffix(".dbg"))
            for name in entries
            if name.startswith("BUNDLE-METADATA/com.android.tools.build.debugsymbols/")
            and name.endswith((".sym", ".dbg"))
            for parts in [name.split("/")]
            if archive.getinfo(name).file_size > 0
        }
    return libraries, symbols


def main():
    if len(sys.argv) != 2:
        raise SystemExit("Usage: verify_native_symbols.py RELEASE.aab")
    bundle = pathlib.Path(sys.argv[1])
    libraries, symbols = coverage(bundle)
    print(f"{bundle.name}: {len(libraries)} native ABI/library pairs; "
          f"{len(libraries & symbols)} with embedded symbol metadata.")
    for abi, library in sorted(libraries - symbols):
        print(f"::warning::No embedded native symbols for {abi}/{library}; "
              "dependency may already be stripped.")
    if not libraries:
        print("No native libraries in bundle.")
    # Missing upstream symbols are not a build failure; never invent debug data.


if __name__ == "__main__":
    main()
